package com.aetnox.cooking.data.local

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.aetnox.cooking.data.entity.IngredientEntity
import com.aetnox.cooking.data.entity.RecipeContentHasher
import com.aetnox.cooking.data.entity.RecipeEntity
import com.aetnox.cooking.data.entity.StepEntity
import com.aetnox.cooking.data.entity.SyncTombstoneEntity
import com.aetnox.cooking.data.remote.drive.DriveFileItem
import com.aetnox.cooking.data.remote.drive.GoogleDriveManager
import com.aetnox.cooking.data.repository.RecipeRepository
import com.aetnox.cooking.ui.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

@Serializable
data class SyncRecipeIndexItem(
    val recipeId: String,
    val title: String,
    val updatedAt: Long,
    val contentHash: String,
    val mediaHashes: List<String> = emptyList(),
    @SerialName("is_deleted") val isDeleted: Boolean = false
)

@Serializable
data class SyncIndex(
    val version: Int = 1,
    val lastSyncTime: Long = System.currentTimeMillis(),
    val recipes: Map<String, SyncRecipeIndexItem> = emptyMap()
)

@Serializable
data class SyncSettingsDto(
    val themeStyle: String,
    val syncMode: String,
    val maxBackupStorageMb: Int,
    val maxBackupCount: Int,
    val defaultMediaPreset: String,
    val handsFreeVoiceEnabled: Boolean,
    val updatedAt: Long = System.currentTimeMillis(),
    val appTheme: String? = null,
    val appFont: String? = null,
    val useCustomRecipeFont: Boolean? = null,
    val defaultCookbookSection: String? = null,
    val readingLanguage: String? = null,
    val aiSearchMode: String? = null,
    val viewMode: String? = null
)

data class SyncResult(
    val success: Boolean,
    val message: String,
    val recipesUploaded: Int = 0,
    val recipesDownloaded: Int = 0,
    val collectionsSynced: Boolean = false,
    val authorsSynced: Boolean = false,
    val settingsSynced: Boolean = false
)

object DriveSyncManager {

    private val syncMutex = Mutex()
    private const val TAG = "DriveSync"
    private const val PREFS_NAME = "cooking_drive_sync_prefs"
    private const val KEY_LAST_INDEX_MODIFIED = "last_cloud_index_modified"
    private const val KEY_LAST_SETTINGS_MODIFIED = "last_cloud_settings_modified"
    private const val KEY_LAST_SETTINGS_HASH = "last_local_settings_hash"
    private const val KEY_LAST_LOCAL_SYNC_TIME = "last_local_sync_time"

    private const val FILE_SYNC_INDEX = "sync_index.json.gz"
    private const val FILE_SYNC_SETTINGS = "settings.json.gz"
    private const val FILE_SYNC_COLLECTIONS = "collections.json.gz"
    private const val FILE_SYNC_AUTHORS = "authors.json.gz"
    private const val PREFIX_RECIPE = "sync_rcp_"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    private fun computeSha256(bytes: ByteArray): String {
        val md = java.security.MessageDigest.getInstance("SHA-256")
        val digest = md.digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    private suspend fun processImageForSyncUpload(
        context: Context,
        imageUriStr: String,
        driveFilesMap: MutableMap<String, DriveFileItem>,
        preset: MediaBackupPreset
    ): Pair<String, String?> {
        if (imageUriStr.isBlank()) return Pair("", null)
        if (imageUriStr.startsWith("sync_media/")) {
            val sha256 = imageUriStr.removePrefix("sync_media/").removeSuffix(".webp")
            return Pair(imageUriStr, sha256)
        }
        if (preset == MediaBackupPreset.NO_MEDIA) {
            return Pair(imageUriStr, null)
        }

        val imageBytes = runCatching {
            if (imageUriStr.startsWith("content://") || imageUriStr.startsWith("file://")) {
                val uri = android.net.Uri.parse(imageUriStr)
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            } else {
                val file = File(imageUriStr)
                if (file.exists()) file.readBytes() else null
            }
        }.onFailure { err ->
            AppLogger.w(TAG, "Не удалось прочитать фото для синка ($imageUriStr): ${err.message}")
        }.getOrNull() ?: return Pair(imageUriStr, null)

        if (imageBytes.isEmpty()) return Pair(imageUriStr, null)

        val webpBytes = runCatching {
            val bitmap = android.graphics.BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
                ?: return Pair(imageUriStr, null)

            val targetWidth = when (preset) {
                MediaBackupPreset.ORIGINAL -> 1920
                MediaBackupPreset.BALANCE -> 1280
                MediaBackupPreset.ECO -> 800
                MediaBackupPreset.NO_MEDIA -> 0
            }
            if (targetWidth == 0) return Pair(imageUriStr, null)

            val scaledBitmap = if (bitmap.width > targetWidth) {
                val h = (bitmap.height.toFloat() * targetWidth / bitmap.width).toInt().coerceAtLeast(1)
                android.graphics.Bitmap.createScaledBitmap(bitmap, targetWidth, h, true)
            } else {
                bitmap
            }

            val quality = when (preset) {
                MediaBackupPreset.ORIGINAL -> 90
                MediaBackupPreset.BALANCE -> 80
                else -> 65
            }

            val bos = ByteArrayOutputStream()
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                scaledBitmap.compress(android.graphics.Bitmap.CompressFormat.WEBP_LOSSY, quality, bos)
            } else {
                @Suppress("DEPRECATION")
                scaledBitmap.compress(android.graphics.Bitmap.CompressFormat.WEBP, quality, bos)
            }
            bos.toByteArray()
        }.onFailure { err ->
            AppLogger.w(TAG, "Не удалось сжать фото для синка ($imageUriStr): ${err.message}")
        }.getOrNull() ?: return Pair(imageUriStr, null)

        val sha256 = computeSha256(webpBytes)
        val mediaFileName = "sync_media_$sha256.webp"
        val marker = "sync_media/$sha256.webp"

        if (!driveFilesMap.containsKey(mediaFileName)) {
            val uploadRes = GoogleDriveManager.uploadFile(
                context = context,
                name = mediaFileName,
                mimeType = "image/webp",
                bytes = webpBytes,
                appProperties = mapOf("syncFile" to "true", "mediaHash" to sha256)
            )
            val uploadedItem = uploadRes.getOrNull()
            if (uploadedItem != null) {
                driveFilesMap[mediaFileName] = uploadedItem
            } else {
                AppLogger.w(TAG, "Не удалось выгрузить медиафайл $mediaFileName: ${uploadRes.exceptionOrNull()?.message}")
                // Не подменяем URI на sync_media/ если файл не долетел на Диск, иначе другие устройства получат битую ссылку
                return Pair(imageUriStr, null)
            }
        }

        return Pair(marker, sha256)
    }

    private suspend fun processImageForSyncDownload(
        context: Context,
        markerOrUri: String,
        driveFilesMap: Map<String, DriveFileItem>
    ): String {
        if (markerOrUri.isBlank()) return ""
        if (!markerOrUri.startsWith("sync_media/")) return markerOrUri

        val sha256 = markerOrUri.removePrefix("sync_media/").removeSuffix(".webp")
        val imagesDir = File(context.filesDir, "recipe_images")
        if (!imagesDir.exists()) imagesDir.mkdirs()

        val localFile = File(imagesDir, "sync_media_$sha256.webp")
        if (localFile.exists() && localFile.length() > 0) {
            return "file://${localFile.absolutePath}"
        }

        val mediaFileName = "sync_media_$sha256.webp"
        val driveFile = driveFilesMap[mediaFileName]
        if (driveFile != null) {
            val downRes = GoogleDriveManager.downloadFile(context, driveFile.id)
            if (downRes.isSuccess) {
                val bytes = downRes.getOrNull()!!
                localFile.writeBytes(bytes)
                return "file://${localFile.absolutePath}"
            } else {
                AppLogger.w(TAG, "Не удалось скачать медиафайл $mediaFileName: ${downRes.exceptionOrNull()?.message}")
            }
        } else {
            AppLogger.w(TAG, "Медиафайл $mediaFileName указан в рецепте, но отсутствует на Google Диске")
        }

        return markerOrUri
    }

    suspend fun performSync(
        context: Context,
        repository: RecipeRepository,
        onProgress: ((Float, String) -> Unit)? = null
    ): Result<SyncResult> = syncMutex.withLock {
        withContext(Dispatchers.IO) {
        val settings = AppSettingsManager.getSettings(context)
        if (!settings.syncEnabled) {
            AppLogger.i(TAG, "Синхронизация пропущена: отключена в настройках")
            return@withContext Result.success(SyncResult(true, "Синхронизация выключена в настройках"))
        }

        if (!GoogleDriveManager.isDriveAuthorized(context)) {
            AppLogger.w(TAG, "Ошибка синхронизации: Google Диск не авторизован")
            return@withContext Result.failure(IllegalStateException("Google Диск не авторизован"))
        }

        AppLogger.i(TAG, "═══ Запуск синхронизации с Google Диском (режим: ${settings.syncMode}) ═══")

        try {
            onProgress?.invoke(0.05f, "Проверка метаданных облака...")
            val filesRes = GoogleDriveManager.listFiles(context)
            if (filesRes.isFailure) {
                val err = filesRes.exceptionOrNull()
                AppLogger.e(TAG, "Не удалось получить список файлов Google Диска", err)
                return@withContext Result.failure(err!!)
            }

            val driveFiles = filesRes.getOrDefault(emptyList())
            val driveFilesMap = driveFiles.associateBy { it.name }.toMutableMap()
            AppLogger.i(TAG, "Найдено файлов в appDataFolder: ${driveFiles.size}")

            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val lastSavedSettingsModified = prefs.getString(KEY_LAST_SETTINGS_MODIFIED, "")

            val cloudIndexFile = driveFilesMap[FILE_SYNC_INDEX]
            val cloudSettingsFile = driveFilesMap[FILE_SYNC_SETTINGS]

            var settingsUpdated = false
            var recipesUploaded = 0
            var recipesDownloaded = 0
            var recipesUpToDate = 0

            // ─── 1. СИНХРОНИЗАЦИЯ НАСТРОЕК ───
            if (settings.syncMode == SyncMode.SETTINGS_ONLY || settings.syncMode == SyncMode.ALL) {
                onProgress?.invoke(0.15f, "Синхронизация настроек...")
                val cloudModified = cloudSettingsFile?.modifiedTime.orEmpty()
                val lastSavedSettingsHash = prefs.getString(KEY_LAST_SETTINGS_HASH, "")
                val currentDto = SyncSettingsDto(
                    themeStyle = settings.themeStyle.name,
                    syncMode = settings.syncMode.name,
                    maxBackupStorageMb = settings.maxBackupStorageMb,
                    maxBackupCount = settings.maxBackupCount,
                    defaultMediaPreset = settings.defaultMediaPreset.name,
                    handsFreeVoiceEnabled = settings.handsFreeVoiceEnabled,
                    appTheme = com.aetnox.cooking.ui.theme.ThemeManager.currentTheme.value.name,
                    appFont = settings.appFont.name,
                    useCustomRecipeFont = settings.useCustomRecipeFont,
                    defaultCookbookSection = settings.defaultCookbookSection.name,
                    readingLanguage = settings.readingLanguage,
                    aiSearchMode = settings.aiSearchMode,
                    viewMode = com.aetnox.cooking.ui.util.ViewModeManager.currentViewMode.value.name
                )
                val currentSettingsHash = computeSha256(
                    json.encodeToString(currentDto.copy(updatedAt = 0L)).toByteArray(Charsets.UTF_8)
                )

                if (cloudSettingsFile != null && cloudModified != lastSavedSettingsModified && cloudModified.isNotBlank()) {
                    AppLogger.i(TAG, "Скачиваем обновлённые настройки из облака (modifiedTime: $cloudModified)...")
                    val bytesRes = GoogleDriveManager.downloadFile(context, cloudSettingsFile.id)
                    if (bytesRes.isSuccess) {
                        val uncompressedStr = decompressGzip(bytesRes.getOrNull()!!)
                        val settingsDto = json.decodeFromString<SyncSettingsDto>(uncompressedStr)
                        runCatching {
                            AppSettingsManager.setThemeStyle(context, AppThemeStyle.valueOf(settingsDto.themeStyle))
                            AppSettingsManager.setMaxBackupStorageMb(context, settingsDto.maxBackupStorageMb)
                            AppSettingsManager.setMaxBackupCount(context, settingsDto.maxBackupCount)
                            AppSettingsManager.setDefaultMediaPreset(context, MediaBackupPreset.valueOf(settingsDto.defaultMediaPreset))
                            AppSettingsManager.setHandsFreeVoice(context, settingsDto.handsFreeVoiceEnabled)
                            settingsDto.appFont?.let { f ->
                                runCatching { AppSettingsManager.setAppFont(context, AppFont.valueOf(f)) }
                            }
                            settingsDto.useCustomRecipeFont?.let { AppSettingsManager.setUseCustomRecipeFont(context, it) }
                            settingsDto.defaultCookbookSection?.let { sec ->
                                runCatching { AppSettingsManager.setDefaultCookbookSection(context, DefaultCookbookSection.valueOf(sec)) }
                            }
                            settingsDto.readingLanguage?.let { AppSettingsManager.setReadingLanguage(context, it) }
                            settingsDto.aiSearchMode?.let { AppSettingsManager.setAiSearchMode(context, it) }
                            settingsDto.appTheme?.let { t ->
                                runCatching {
                                    com.aetnox.cooking.ui.theme.ThemeManager.setTheme(
                                        context,
                                        com.aetnox.cooking.ui.theme.AppTheme.valueOf(t)
                                    )
                                }
                            }
                            settingsDto.viewMode?.let { vm ->
                                runCatching {
                                    com.aetnox.cooking.ui.util.ViewModeManager.setViewMode(
                                        context,
                                        com.aetnox.cooking.ui.component.ViewMode.valueOf(vm)
                                    )
                                }
                            }
                        }
                        val appliedHash = computeSha256(
                            json.encodeToString(settingsDto.copy(updatedAt = 0L)).toByteArray(Charsets.UTF_8)
                        )
                        prefs.edit()
                            .putString(KEY_LAST_SETTINGS_MODIFIED, cloudModified)
                            .putString(KEY_LAST_SETTINGS_HASH, appliedHash)
                            .apply()
                        settingsUpdated = true
                        AppLogger.i(TAG, "Настройки успешно применены из облака")
                    } else {
                        AppLogger.w(TAG, "Ошибка скачивания файла настроек из облака: ${bytesRes.exceptionOrNull()?.message}")
                    }
                } else if (cloudSettingsFile == null || currentSettingsHash != lastSavedSettingsHash) {
                    AppLogger.i(TAG, "Выгружаем локальные настройки на Google Диск...")
                    val bytes = compressGzip(json.encodeToString(currentDto))
                    val uploadRes = GoogleDriveManager.uploadFile(
                        context = context,
                        name = FILE_SYNC_SETTINGS,
                        mimeType = "application/gzip",
                        bytes = bytes,
                        appProperties = mapOf("syncFile" to "true")
                    )
                    uploadRes.onSuccess { newFile ->
                        cloudSettingsFile?.let { oldFile ->
                            if (oldFile.id != newFile.id) GoogleDriveManager.deleteFile(context, oldFile.id)
                        }
                        prefs.edit()
                            .putString(KEY_LAST_SETTINGS_MODIFIED, newFile.modifiedTime)
                            .putString(KEY_LAST_SETTINGS_HASH, currentSettingsHash)
                            .apply()
                        settingsUpdated = true
                        AppLogger.i(TAG, "Локальные настройки успешно выгружены на Google Диск")
                    }.onFailure { err ->
                        AppLogger.e(TAG, "Ошибка выгрузки настроек на Google Диск", err)
                    }
                } else {
                    AppLogger.d(TAG, "Настройки на Google Диске актуальны (без изменений)")
                }
            }

            // ─── 2. ДЕЛЬТА-СИНХРОНИЗАЦИЯ РЕЦЕПТОВ ───
            if (settings.syncMode == SyncMode.RECIPES_ONLY || settings.syncMode == SyncMode.ALL) {
                onProgress?.invoke(0.3f, "Проверка индекса рецептов...")
                val localRecipes = repository.recipeDao.getAllRecipesWithDetailsSync()
                val localMap = localRecipes.associateBy {
                    if (it.recipe.recipeId.isNotBlank()) it.recipe.recipeId else RecipeEntity.generateRecipeId(it.recipe.cloudId)
                }
                val tombstonesMap = repository.syncTombstoneDao?.getAllTombstonesSync().orEmpty().associateBy { it.recipeId }

                AppLogger.i(TAG, "Локальная база содержит ${localMap.size} рецептов и ${tombstonesMap.size} tombstones")

                var cloudIndex = SyncIndex()
                if (cloudIndexFile != null) {
                    AppLogger.i(TAG, "Загрузка облачного индекса sync_index.json.gz...")
                    val indexBytesRes = GoogleDriveManager.downloadFile(context, cloudIndexFile.id)
                    if (indexBytesRes.isSuccess) {
                        val indexStr = decompressGzip(indexBytesRes.getOrNull()!!)
                        cloudIndex = json.decodeFromString<SyncIndex>(indexStr)
                        AppLogger.i(TAG, "Облачный индекс успешно прочитан. Рецептов в индексе: ${cloudIndex.recipes.size}")
                    } else {
                        AppLogger.w(TAG, "Не удалось скачать sync_index.json.gz: ${indexBytesRes.exceptionOrNull()?.message}")
                    }
                } else {
                    AppLogger.i(TAG, "Облачный индекс sync_index.json.gz отсутствует, будет создан новый")
                }

                val updatedCloudRecipes = cloudIndex.recipes.toMutableMap()
                // Индекс надо перезаписать при ЛЮБОМ его изменении (выгрузки,
                // tombstone-маркеры удалений), иначе удаления не долетят до других устройств.
                var cloudIndexDirty = cloudIndexFile == null

                // ─── 2A. Проверка локальных рецептов -> Облако ───
                onProgress?.invoke(0.45f, "Дельта-синхронизация локальных рецептов...")
                for ((recipeId, localRwd) in localMap) {
                    val r = localRwd.recipe
                    val hash = if (r.contentHash.isNotBlank()) r.contentHash else RecipeContentHasher.computeHash(
                        title = r.title,
                        baseServings = r.baseServings,
                        yieldUnit = r.yieldUnit,
                        ingredients = localRwd.ingredients,
                        steps = localRwd.steps,
                        notes = r.notes,
                        chefNotes = "${r.chefHeatingType} ${r.chefTemperature} ${r.chefTiming} ${r.chefReadinessSign} ${r.postCookNote}",
                        description = r.description
                    )

                    val tombstone = tombstonesMap[recipeId] ?: (if (!r.cloudId.isNullOrBlank()) tombstonesMap[r.cloudId] else null)
                    val cloudItem = cloudIndex.recipes[recipeId]

                    // Проверка на Tombstone (удаление локально)
                    if (tombstone != null && tombstone.deletedAt >= (cloudItem?.updatedAt ?: 0L)) {
                        AppLogger.i(TAG, "[SYNC TOMBSTONE] Рецепт «${r.title}» (id: $recipeId) помечен как удалённый локально.")
                        val fileName = "$PREFIX_RECIPE$recipeId.json.gz"
                        driveFilesMap[fileName]?.let { GoogleDriveManager.deleteFile(context, it.id) }
                        updatedCloudRecipes[recipeId] = SyncRecipeIndexItem(
                            recipeId = recipeId,
                            title = r.title,
                            updatedAt = tombstone.deletedAt,
                            contentHash = "",
                            isDeleted = true
                        )
                        cloudIndexDirty = true
                        continue
                    }

                    val localMediaCount = runCatching {
                        val mainCount = Json.decodeFromString<List<String>>(r.imageUrisJson).count { it.isNotBlank() }
                        val stepCount = localRwd.steps.sumOf { s ->
                            Json.decodeFromString<List<String>>(s.imageUrisJson).count { it.isNotBlank() }
                        }
                        mainCount + stepCount
                    }.getOrDefault(0)
                    val mediaChanged = cloudItem != null &&
                        r.updatedAt > cloudItem.updatedAt &&
                        settings.defaultMediaPreset != MediaBackupPreset.NO_MEDIA &&
                        localMediaCount != cloudItem.mediaHashes.size

                    val shouldUpload = when {
                        cloudItem == null || cloudItem.isDeleted -> {
                            AppLogger.i(TAG, "[SYNC CHECK] Рецепт «${r.title}» (id: $recipeId) — ВЫГРУЗКА: отсутствует или был удалён в облачном индексе")
                            true
                        }
                        mediaChanged -> {
                            AppLogger.i(TAG, "[SYNC CHECK] Рецепт «${r.title}» (id: $recipeId) — ВЫГРУЗКА: изменились фото ($localMediaCount vs ${cloudItem.mediaHashes.size})")
                            true
                        }
                        cloudItem.contentHash == hash && r.updatedAt <= cloudItem.updatedAt -> {
                            recipesUpToDate++
                            repository.recipeDao.updateLastSyncedHash(r.id, hash)
                            AppLogger.d(TAG, "[SYNC CHECK] Рецепт «${r.title}» (id: $recipeId) — АКТУАЛЕН: хеши совпадают ($hash), выгрузка не требуется")
                            false
                        }
                        r.updatedAt >= cloudItem.updatedAt -> {
                            AppLogger.i(
                                TAG,
                                "[SYNC CHECK] Рецепт «${r.title}» (id: $recipeId) — ВЫГРУЗКА: изменён локально (localHash=$hash vs cloudHash=${cloudItem.contentHash})"
                            )
                            true
                        }
                        else -> false
                    }

                    if (shouldUpload) {
                        val mediaHashes = mutableListOf<String>()
                        val rawImageUris = runCatching { Json.decodeFromString<List<String>>(r.imageUrisJson) }.getOrDefault(emptyList())
                        val processedMainImages = rawImageUris.map { uri ->
                            val (marker, sha) = processImageForSyncUpload(context, uri, driveFilesMap, settings.defaultMediaPreset)
                            sha?.let { mediaHashes.add(it) }
                            marker
                        }

                        val processedSteps = localRwd.steps.map { s ->
                            val rawStepUris = runCatching { Json.decodeFromString<List<String>>(s.imageUrisJson) }.getOrDefault(emptyList())
                            val procStepUris = rawStepUris.map { uri ->
                                val (marker, sha) = processImageForSyncUpload(context, uri, driveFilesMap, settings.defaultMediaPreset)
                                sha?.let { mediaHashes.add(it) }
                                marker
                            }
                            BackupStepDto(
                                stepNumber = s.stepNumber,
                                instructionText = s.instructionText,
                                imageUris = procStepUris
                            )
                        }

                        val dto = BackupRecipeDto(
                            recipeId = recipeId,
                            title = r.title,
                            description = r.description,
                            prepTimeMinutes = r.prepTimeMinutes,
                            cookTimeMinutes = r.cookTimeMinutes,
                            servingsEnabled = r.servingsEnabled,
                            baseServings = r.baseServings,
                            yieldUnit = r.yieldUnit,
                            status = r.status,
                            isFavorite = r.isFavorite,
                            rating = r.rating,
                            postCookNote = r.postCookNote,
                            chefHeatingType = r.chefHeatingType,
                            chefTemperature = r.chefTemperature,
                            chefTiming = r.chefTiming,
                            chefReadinessSign = r.chefReadinessSign,
                            notes = r.notes,
                            rawNotes = r.rawNotes,
                            sourceUrl = r.sourceUrl,
                            imageUris = processedMainImages,
                            calories = r.calories,
                            protein = r.protein,
                            fat = r.fat,
                            carbs = r.carbs,
                            cloudId = r.cloudId,
                            cloudAccessCode = r.cloudAccessCode,
                            isInCart = r.isInCart,
                            createdAt = r.createdAt,
                            updatedAt = r.updatedAt,
                            contentHash = hash,
                            ingredients = localRwd.ingredients.map { ing ->
                                BackupIngredientDto(
                                    name = ing.name,
                                    amount = ing.amount,
                                    unit = ing.unit,
                                    selectedUnit = ing.selectedUnit,
                                    gramsPerUnit = ing.gramsPerUnit,
                                    note = ing.note,
                                    groupName = ing.groupName,
                                    orderIndex = ing.orderIndex,
                                    refId = ing.refId
                                )
                            },
                            steps = processedSteps,
                            tags = localRwd.tags.map { it.name }
                        )

                        val recipeBytes = compressGzip(json.encodeToString(dto))
                        val fileName = "$PREFIX_RECIPE$recipeId.json.gz"

                        val oldFileId = driveFilesMap[fileName]?.id
                        val uploadRes = GoogleDriveManager.uploadFile(
                            context = context,
                            name = fileName,
                            mimeType = "application/gzip",
                            bytes = recipeBytes,
                            appProperties = mapOf("syncFile" to "true", "recipeId" to recipeId)
                        )

                        uploadRes.onSuccess { newFile ->
                            if (oldFileId != null && oldFileId != newFile.id) {
                                GoogleDriveManager.deleteFile(context, oldFileId)
                            }
                            repository.recipeDao.updateLastSyncedHash(r.id, hash)
                            updatedCloudRecipes[recipeId] = SyncRecipeIndexItem(
                                recipeId = recipeId,
                                title = r.title,
                                updatedAt = r.updatedAt,
                                contentHash = hash,
                                mediaHashes = mediaHashes.distinct(),
                                isDeleted = false
                            )
                            cloudIndexDirty = true
                            recipesUploaded++
                            AppLogger.i(TAG, "Успешно выгружен файл $fileName на Google Диск")
                        }.onFailure { err ->
                            AppLogger.e(TAG, "Ошибка выгрузки файла $fileName", err)
                        }
                    }
                }

                // ─── 2B. Проверка локальных Tombstones -> Удаление в облаке ───
                for ((recipeId, tombstone) in tombstonesMap) {
                    val cloudItem = cloudIndex.recipes[recipeId]
                    if (cloudItem != null && !cloudItem.isDeleted && tombstone.deletedAt >= cloudItem.updatedAt) {
                        AppLogger.i(TAG, "[SYNC TOMBSTONE] Удаление файла sync_rcp_$recipeId.json.gz с Google Диска...")
                        val fileName = "$PREFIX_RECIPE$recipeId.json.gz"
                        driveFilesMap[fileName]?.let { GoogleDriveManager.deleteFile(context, it.id) }
                        updatedCloudRecipes[recipeId] = SyncRecipeIndexItem(
                            recipeId = recipeId,
                            title = cloudItem.title,
                            updatedAt = tombstone.deletedAt,
                            contentHash = "",
                            isDeleted = true
                        )
                        cloudIndexDirty = true
                    }
                }

                // ─── 2C. Проверка облачных рецептов -> Локальная база (с обработкой Tombstones и Конфликтов) ───
                for ((recipeId, cloudItem) in cloudIndex.recipes) {
                    val local = localMap[recipeId]
                    val localHash = local?.recipe?.contentHash?.ifBlank { null }
                    val lastSyncedHash = local?.recipe?.lastSyncedHash

                    // Если в облаке удалено
                    if (cloudItem.isDeleted) {
                        if (local != null && cloudItem.updatedAt > local.recipe.updatedAt) {
                            AppLogger.i(TAG, "[SYNC TOMBSTONE] Облако содержит маркер удаления для «${local.recipe.title}». Удаляем локально.")
                            repository.recipeDao.deleteRecipeWithFts(local.recipe.id)
                            repository.syncTombstoneDao?.insertTombstone(SyncTombstoneEntity(recipeId = recipeId, deletedAt = cloudItem.updatedAt))
                        }
                        continue
                    }

                    // Проверка офлайн-конфликта 2 устройств (Item 7)
                    val isConflict = local != null &&
                            localHash != null &&
                            lastSyncedHash != null &&
                            localHash != lastSyncedHash &&
                            cloudItem.contentHash != lastSyncedHash &&
                            localHash != cloudItem.contentHash

                    val shouldDownload = when {
                        local == null -> true
                        isConflict -> true
                        cloudItem.contentHash != localHash && cloudItem.updatedAt > local.recipe.updatedAt -> true
                        else -> false
                    }

                    if (shouldDownload) {
                        val fileName = "$PREFIX_RECIPE$recipeId.json.gz"
                        val fileItem = driveFilesMap[fileName]
                        if (fileItem != null) {
                            val cardBytesRes = GoogleDriveManager.downloadFile(context, fileItem.id)
                            if (cardBytesRes.isSuccess) {
                                val uncompressedStr = decompressGzip(cardBytesRes.getOrNull()!!)
                                val dto = json.decodeFromString<BackupRecipeDto>(uncompressedStr)

                                val procMainUris = dto.imageUris.map { uri ->
                                    processImageForSyncDownload(context, uri, driveFilesMap)
                                }

                                val targetTitle = if (isConflict) "${dto.title} (конфликт)" else dto.title
                                val targetLocalId = if (isConflict) 0L else (local?.recipe?.id ?: 0L)
                                val targetRecipeId = if (isConflict) RecipeEntity.generateRecipeId() else dto.recipeId

                                val recipeEntity = RecipeEntity(
                                    id = targetLocalId,
                                    recipeId = targetRecipeId,
                                    title = targetTitle,
                                    description = dto.description,
                                    prepTimeMinutes = dto.prepTimeMinutes,
                                    cookTimeMinutes = dto.cookTimeMinutes,
                                    servingsEnabled = dto.servingsEnabled,
                                    baseServings = dto.baseServings,
                                    yieldUnit = dto.yieldUnit,
                                    status = dto.status,
                                    isFavorite = dto.isFavorite,
                                    rating = dto.rating,
                                    postCookNote = dto.postCookNote,
                                    chefHeatingType = dto.chefHeatingType,
                                    chefTemperature = dto.chefTemperature,
                                    chefTiming = dto.chefTiming,
                                    chefReadinessSign = dto.chefReadinessSign,
                                    notes = dto.notes,
                                    rawNotes = dto.rawNotes,
                                    sourceUrl = dto.sourceUrl,
                                    imageUrisJson = json.encodeToString(procMainUris),
                                    calories = dto.calories,
                                    protein = dto.protein,
                                    fat = dto.fat,
                                    carbs = dto.carbs,
                                    cloudId = dto.cloudId,
                                    cloudAccessCode = dto.cloudAccessCode,
                                    isInCart = dto.isInCart,
                                    createdAt = dto.createdAt,
                                    updatedAt = dto.updatedAt,
                                    contentHash = dto.contentHash,
                                    lastSyncedHash = dto.contentHash
                                )

                                val ingredients = dto.ingredients.mapIndexed { idx, ing ->
                                    IngredientEntity(
                                        recipeId = recipeEntity.id,
                                        name = ing.name,
                                        amount = ing.amount,
                                        unit = ing.unit,
                                        selectedUnit = ing.selectedUnit,
                                        gramsPerUnit = ing.gramsPerUnit,
                                        note = ing.note,
                                        groupName = ing.groupName,
                                        orderIndex = ing.orderIndex.takeIf { it > 0 } ?: idx,
                                        refId = ing.refId
                                    )
                                }

                                val steps = dto.steps.mapIndexed { idx, step ->
                                    val procStepUris = step.imageUris.map { uri ->
                                        processImageForSyncDownload(context, uri, driveFilesMap)
                                    }
                                    StepEntity(
                                        recipeId = recipeEntity.id,
                                        stepNumber = step.stepNumber.takeIf { it > 0 } ?: (idx + 1),
                                        instructionText = step.instructionText,
                                        imageUrisJson = json.encodeToString(procStepUris)
                                    )
                                }

                                val savedId = repository.recipeDao.saveFullRecipe(
                                    recipe = recipeEntity,
                                    ingredients = ingredients,
                                    steps = steps,
                                    tags = dto.tags,
                                    preserveUpdatedAt = true
                                )
                                repository.recipeDao.updateLastSyncedHash(savedId, dto.contentHash)

                                repository.removeTombstonesForRecipe(targetRecipeId, dto.cloudId)
                                if (isConflict && local != null) {
                                    // Поднимаем updatedAt локальной версии выше облачной, чтобы на следующем синке
                                    // она не была молча перезаписана, а уехала в облако как актуальная.
                                    val resolvedTs = maxOf(local.recipe.updatedAt, dto.updatedAt + 1000L)
                                    repository.recipeDao.updateRecipeTimestampAndHash(local.recipe.id, resolvedTs, localHash)
                                    repository.recipeDao.updateLastSyncedHash(local.recipe.id, localHash)
                                }

                                recipesDownloaded++
                                AppLogger.i(TAG, "Успешно скачан и сохранён рецепт «$targetTitle» из Google Диска")
                            } else {
                                AppLogger.e(TAG, "Ошибка скачивания карточки рецепта $fileName с Google Диска", cardBytesRes.exceptionOrNull())
                            }
                        } else {
                            AppLogger.w(TAG, "Файл $fileName указан в индексе, но не найден на Google Диске")
                        }
                    }
                }

                // ─── 2D. Сохранение обновлённого индекса (с гигиеной дубликатов) ───
                if (cloudIndexDirty) {
                    onProgress?.invoke(0.9f, "Обновление облачного индекса...")
                    val newIndex = SyncIndex(
                        version = 1,
                        lastSyncTime = System.currentTimeMillis(),
                        recipes = updatedCloudRecipes
                    )
                    val indexGzipBytes = compressGzip(json.encodeToString(newIndex))

                    val oldIndexFileId = cloudIndexFile?.id
                    val uploadIndexRes = GoogleDriveManager.uploadFile(
                        context = context,
                        name = FILE_SYNC_INDEX,
                        mimeType = "application/gzip",
                        bytes = indexGzipBytes,
                        appProperties = mapOf("syncFile" to "true")
                    )
                    uploadIndexRes.onSuccess { newFile ->
                        if (oldIndexFileId != null && oldIndexFileId != newFile.id) {
                            GoogleDriveManager.deleteFile(context, oldIndexFileId)
                        }
                        prefs.edit().putString(KEY_LAST_INDEX_MODIFIED, newFile.modifiedTime).apply()
                        AppLogger.i(TAG, "Облачный индекс sync_index.json.gz успешно обновлён на Google Диске")
                    }.onFailure { err ->
                        AppLogger.e(TAG, "Ошибка обновления облачного индекса sync_index.json.gz", err)
                    }
                }
            }

            var collectionsSynced = false
            var authorsSynced = false

            // ─── 3. СИНХРОНИЗАЦИЯ ПОДБОРОК ───
            val colDao = repository.localCollectionDao
            if (colDao != null && (settings.syncMode == SyncMode.ALL || settings.syncMode == SyncMode.RECIPES_ONLY)) {
                onProgress?.invoke(0.92f, "Синхронизация подборок...")
                val initialLocalCols = colDao.getAllCollectionsSync()
                val cloudColFile = driveFilesMap[FILE_SYNC_COLLECTIONS]

                if (cloudColFile != null) {
                    val bytesRes = GoogleDriveManager.downloadFile(context, cloudColFile.id)
                    if (bytesRes.isSuccess) {
                        val uncompressedStr = decompressGzip(bytesRes.getOrNull()!!)
                        val cloudColDtos = runCatching { json.decodeFromString<List<BackupCollectionDto>>(uncompressedStr) }.getOrDefault(emptyList())

                        val localColMap = initialLocalCols.associateBy { it.collectionId }
                        cloudColDtos.forEach { cDto ->
                            val local = localColMap[cDto.collectionId]
                            if (local == null || cDto.updatedAt > local.updatedAt) {
                                val resolvedCover = cDto.coverUri?.takeIf { it.isNotBlank() }?.let { uri ->
                                    processImageForSyncDownload(context, uri, driveFilesMap)
                                }
                                val entity = com.aetnox.cooking.data.entity.LocalCollectionEntity(
                                    collectionId = cDto.collectionId,
                                    title = cDto.title,
                                    description = cDto.description,
                                    slug = cDto.slug,
                                    isPublic = cDto.isPublic,
                                    accessCode = cDto.accessCode,
                                    createdAt = cDto.createdAt,
                                    updatedAt = cDto.updatedAt,
                                    coverUri = resolvedCover,
                                    isCloud = cDto.isCloud
                                )
                                colDao.saveCollectionWithRecipes(entity, cDto.recipeIds)
                            }
                        }
                        collectionsSynced = true
                    }
                }

                // Перечитываем уже объединённые подборки из Room перед выгрузкой
                val mergedCols = colDao.getAllCollectionsSync()
                val mergedColDtos = mergedCols.map { col ->
                    val rIds = colDao.getRecipeIdsForCollection(col.collectionId)
                    val uploadedCover = col.coverUri?.takeIf { it.isNotBlank() }?.let { uri ->
                        processImageForSyncUpload(context, uri, driveFilesMap, settings.defaultMediaPreset).first
                    }
                    BackupCollectionDto(
                        collectionId = col.collectionId,
                        title = col.title,
                        description = col.description,
                        slug = col.slug,
                        isPublic = col.isPublic,
                        accessCode = col.accessCode,
                        createdAt = col.createdAt,
                        updatedAt = col.updatedAt,
                        coverUri = uploadedCover,
                        isCloud = col.isCloud,
                        recipeIds = rIds
                    )
                }

                if (mergedColDtos.isNotEmpty() || cloudColFile != null) {
                    val bytes = compressGzip(json.encodeToString(mergedColDtos))
                    val oldColFileId = cloudColFile?.id
                    val uploadRes = GoogleDriveManager.uploadFile(
                        context = context,
                        name = FILE_SYNC_COLLECTIONS,
                        mimeType = "application/gzip",
                        bytes = bytes,
                        appProperties = mapOf("syncFile" to "true")
                    )
                    uploadRes.onSuccess { newFile ->
                        if (oldColFileId != null && oldColFileId != newFile.id) {
                            GoogleDriveManager.deleteFile(context, oldColFileId)
                        }
                        collectionsSynced = true
                    }
                }
            }

            // ─── 4. СИНХРОНИЗАЦИЯ ЛЮБИМЫХ АВТОРОВ ───
            val authorDao = repository.favoriteAuthorDao
            if (authorDao != null && (settings.syncMode == SyncMode.ALL || settings.syncMode == SyncMode.RECIPES_ONLY)) {
                onProgress?.invoke(0.96f, "Синхронизация любимых авторов...")
                val initialLocalAuthors = authorDao.getAllFavoriteAuthorsSync()
                val cloudAuthorFile = driveFilesMap[FILE_SYNC_AUTHORS]

                if (cloudAuthorFile != null) {
                    val bytesRes = GoogleDriveManager.downloadFile(context, cloudAuthorFile.id)
                    if (bytesRes.isSuccess) {
                        val uncompressedStr = decompressGzip(bytesRes.getOrNull()!!)
                        val cloudAuthorDtos = runCatching { json.decodeFromString<List<BackupAuthorDto>>(uncompressedStr) }.getOrDefault(emptyList())

                        val localAuthorSet = initialLocalAuthors.map { it.authorSlug }.toSet()
                        cloudAuthorDtos.forEach { aDto ->
                            if (!localAuthorSet.contains(aDto.authorSlug)) {
                                val entity = com.aetnox.cooking.data.entity.FavoriteAuthorEntity(
                                    authorSlug = aDto.authorSlug,
                                    displayName = aDto.displayName,
                                    addedAt = aDto.addedAt,
                                    lastCheckedAt = aDto.lastCheckedAt
                                )
                                authorDao.insertFavoriteAuthor(entity)
                            }
                        }
                        authorsSynced = true
                    }
                }

                // Перечитываем уже объединённый список авторов из Room перед выгрузкой
                val mergedAuthors = authorDao.getAllFavoriteAuthorsSync()
                val mergedAuthorDtos = mergedAuthors.map { a ->
                    BackupAuthorDto(
                        authorSlug = a.authorSlug,
                        displayName = a.displayName,
                        addedAt = a.addedAt,
                        lastCheckedAt = a.lastCheckedAt
                    )
                }

                if (mergedAuthorDtos.isNotEmpty() || cloudAuthorFile != null) {
                    val bytes = compressGzip(json.encodeToString(mergedAuthorDtos))
                    val oldAuthorFileId = cloudAuthorFile?.id
                    val uploadRes = GoogleDriveManager.uploadFile(
                        context = context,
                        name = FILE_SYNC_AUTHORS,
                        mimeType = "application/gzip",
                        bytes = bytes,
                        appProperties = mapOf("syncFile" to "true")
                    )
                    uploadRes.onSuccess { newFile ->
                        if (oldAuthorFileId != null && oldAuthorFileId != newFile.id) {
                            GoogleDriveManager.deleteFile(context, oldAuthorFileId)
                        }
                        authorsSynced = true
                    }
                }
            }

            prefs.edit().putLong(KEY_LAST_LOCAL_SYNC_TIME, System.currentTimeMillis()).apply()
            onProgress?.invoke(1.0f, "Синхронизация завершена")

            val summaryMsg = "Синхронизация с Google Диском завершена (выгружено: $recipesUploaded, скачано: $recipesDownloaded, подборки: ${if (collectionsSynced) "да" else "нет"}, авторы: ${if (authorsSynced) "да" else "нет"})"
            AppLogger.i(TAG, "═══ $summaryMsg ═══")

            Result.success(
                SyncResult(
                    success = true,
                    message = summaryMsg,
                    recipesUploaded = recipesUploaded,
                    recipesDownloaded = recipesDownloaded,
                    collectionsSynced = collectionsSynced,
                    authorsSynced = authorsSynced,
                    settingsSynced = settingsUpdated
                )
            )
        } catch (e: Exception) {
            // Отмену корутины не глотаем — воркер/скоп должны корректно прерваться
            if (e is kotlinx.coroutines.CancellationException) throw e
            AppLogger.e(TAG, "Фатальная ошибка при синхронизации с Google Диском", e)
            Result.failure(e)
        }
        }
    }

    private fun compressGzip(data: String): ByteArray {
        val bytes = data.toByteArray(Charsets.UTF_8)
        val byteStream = ByteArrayOutputStream()
        GZIPOutputStream(byteStream).use { it.write(bytes) }
        return byteStream.toByteArray()
    }

    private fun decompressGzip(compressed: ByteArray): String {
        return GZIPInputStream(ByteArrayInputStream(compressed)).bufferedReader(Charsets.UTF_8).use {
            it.readText()
        }
    }
}

/**
 * Фоновый воркер WorkManager для периодической и по-требованию облачной синхронизации.
 */
class DriveSyncWorker(
    private val appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val database = com.aetnox.cooking.data.database.AppDatabase.getInstance(appContext)
        val repository = RecipeRepository(
            recipeDao = database.recipeDao(),
            favoriteAuthorDao = database.favoriteAuthorDao(),
            localCollectionDao = database.localCollectionDao(),
            syncTombstoneDao = database.syncTombstoneDao()
        )
        val syncResult = DriveSyncManager.performSync(appContext, repository)
        return if (syncResult.isSuccess) Result.success() else Result.retry()
    }
}

