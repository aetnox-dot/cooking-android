package com.aetnox.cooking.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.aetnox.cooking.data.entity.IngredientEntity
import com.aetnox.cooking.data.entity.RecipeContentHasher
import com.aetnox.cooking.data.entity.RecipeEntity
import com.aetnox.cooking.data.entity.StepEntity
import com.aetnox.cooking.data.relation.RecipeWithDetails
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@Serializable
data class BackupManifestItem(
    val recipeId: String,
    val title: String,
    val updatedAt: Long,
    val contentHash: String
)

@Serializable
data class BackupManifest(
    val version: Int = 2,
    val createdAt: Long = System.currentTimeMillis(),
    val backupName: String,
    val mediaPreset: String,
    val recipes: List<BackupManifestItem>,
    val collectionsCount: Int = 0,
    val authorsCount: Int = 0,
    val hasSettings: Boolean = false,
    val customCartItemsCount: Int = 0
)

data class BackupCreateOptions(
    val includeRecipes: Boolean = true,
    val includeCollections: Boolean = true,
    val includeAuthors: Boolean = true,
    val includeSettings: Boolean = true,
    val includeCart: Boolean = true
) {
    val hasAnySelected: Boolean
        get() = includeRecipes || includeCollections || includeAuthors || includeSettings || includeCart
}

@Serializable
data class BackupCartDto(
    val customItems: List<com.aetnox.cooking.ui.util.CustomCartItem> = emptyList(),
    val checkedKeys: List<String> = emptyList()
)

@Serializable
data class BackupRecipeDto(
    val recipeId: String,
    val title: String,
    val description: String = "",
    val prepTimeMinutes: Int = 0,
    val cookTimeMinutes: Int = 0,
    val servingsEnabled: Boolean = true,
    val baseServings: Double = 4.0,
    val yieldUnit: String = "порций",
    val status: String = "PLANNED",
    val isFavorite: Boolean = false,
    val rating: Int = 0,
    val postCookNote: String = "",
    val chefHeatingType: String = "",
    val chefTemperature: String = "",
    val chefTiming: String = "",
    val chefReadinessSign: String = "",
    val notes: String = "",
    val rawNotes: String = "",
    val sourceUrl: String = "",
    val imageUris: List<String> = emptyList(),
    val calories: Double? = null,
    val protein: Double? = null,
    val fat: Double? = null,
    val carbs: Double? = null,
    val cloudId: String? = null,
    val cloudAccessCode: String? = null,
    val isInCart: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val contentHash: String = "",
    val ingredients: List<BackupIngredientDto> = emptyList(),
    val steps: List<BackupStepDto> = emptyList(),
    val tags: List<String> = emptyList()
)

@Serializable
data class BackupIngredientDto(
    val name: String,
    val amount: Double = 0.0,
    val unit: String = "г",
    val selectedUnit: String = "г",
    val gramsPerUnit: Double? = null,
    val note: String = "",
    val groupName: String = "",
    val orderIndex: Int = 0,
    val refId: Int = 0
)

@Serializable
data class BackupStepDto(
    val stepNumber: Int,
    val instructionText: String,
    val imageUris: List<String> = emptyList()
)

@Serializable
data class BackupCollectionDto(
    val collectionId: String,
    val title: String,
    val description: String = "",
    val slug: String = "",
    val isPublic: Boolean = true,
    val accessCode: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val coverUri: String? = null,
    val isCloud: Boolean = false,
    val recipeIds: List<String> = emptyList()
)

@Serializable
data class BackupAuthorDto(
    val authorSlug: String,
    val displayName: String,
    val addedAt: Long = System.currentTimeMillis(),
    val lastCheckedAt: Long = System.currentTimeMillis()
)

@Serializable
data class BackupSettingsDto(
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
    val appLanguage: String? = null,
    val viewMode: String? = null
)

enum class RecipeDiffGroup {
    NEW,        // Новые (нет в локальной базе)
    CHANGED,    // Изменённые (отличается contentHash или updatedAt)
    UP_TO_DATE  // Актуальные (полностью совпадают)
}

data class RecipeDiffItem(
    val manifestItem: BackupManifestItem,
    val group: RecipeDiffGroup,
    val localRecipe: RecipeEntity? = null
)

data class BackupDiffResult(
    val manifest: BackupManifest,
    val newRecipes: List<RecipeDiffItem>,
    val changedRecipes: List<RecipeDiffItem>,
    val upToDateRecipes: List<RecipeDiffItem>,
    val collections: List<BackupCollectionDto> = emptyList(),
    val authors: List<BackupAuthorDto> = emptyList(),
    val settings: BackupSettingsDto? = null,
    val cart: BackupCartDto? = null
)

data class BackupRestoreSelection(
    val recipeIds: Set<String> = emptySet(),
    val collectionIds: Set<String> = emptySet(),
    val authorSlugs: Set<String> = emptySet(),
    val restoreSettings: Boolean = false,
    val restoreCart: Boolean = false
) {
    val totalSelectedCount: Int
        get() = recipeIds.size + collectionIds.size + authorSlugs.size +
            (if (restoreSettings) 1 else 0) + (if (restoreCart) 1 else 0)

    val hasAnySelected: Boolean
        get() = totalSelectedCount > 0
}

object BackupArchiveManager {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    /**
     * Предрасчёт размера архива перед созданием бэкапа (в байтах).
     */
    fun estimateBackupSize(
        context: Context,
        recipes: List<RecipeWithDetails>,
        preset: MediaBackupPreset
    ): Long {
        var estimatedTextBytes = recipes.size * 900L // средний размер сжатого JSON рецепта
        if (estimatedTextBytes < 4096L) estimatedTextBytes = 4096L

        if (preset == MediaBackupPreset.NO_MEDIA) {
            return estimatedTextBytes
        }

        var imageCount = 0
        var originalTotalBytes = 0L

        recipes.forEach { item ->
            val uris = runCatching {
                Json.decodeFromString<List<String>>(item.recipe.imageUrisJson)
            }.getOrDefault(emptyList())

            imageCount += uris.size

            if (preset == MediaBackupPreset.ORIGINAL) {
                uris.forEach { u ->
                    val size = runCatching {
                        val uri = Uri.parse(u)
                        when {
                            uri.scheme == "file" -> File(uri.path ?: "").length()
                            uri.scheme == null && u.startsWith("/") -> File(u).length()
                            else -> context.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: 200_000L
                        }
                    }.getOrDefault(200_000L)
                    originalTotalBytes += if (size > 0) size else 200_000L
                }
            }
        }

        val estimatedMediaBytes = when (preset) {
            MediaBackupPreset.NO_MEDIA -> 0L
            MediaBackupPreset.ECO -> imageCount * 65_000L      // ~65 КБ для WebP 720p 65%
            MediaBackupPreset.BALANCE -> imageCount * 170_000L // ~170 КБ для WebP 1080p 80%
            MediaBackupPreset.ORIGINAL -> if (originalTotalBytes > 0) originalTotalBytes else imageCount * 500_000L
        }

        return estimatedTextBytes + estimatedMediaBytes
    }

    /**
     * Создание ZIP-архива бэкапа с максимальным сжатием (Deflater.BEST_COMPRESSION).
     * Первой записью (Entry #1) всегда записывается manifest.json, далее recipes.json и папка media/.
     */
    suspend fun createBackupZip(
        context: Context,
        backupName: String,
        preset: MediaBackupPreset,
        recipes: List<RecipeWithDetails>,
        outputStream: OutputStream,
        collections: List<BackupCollectionDto> = emptyList(),
        authors: List<BackupAuthorDto> = emptyList(),
        settings: BackupSettingsDto? = null,
        cart: BackupCartDto? = null,
        onProgress: ((Float, String) -> Unit)? = null
    ) = withContext(Dispatchers.IO) {
        val zipOut = ZipOutputStream(outputStream).apply {
            setLevel(Deflater.BEST_COMPRESSION)
        }

        // 1. Формируем элементы манифеста
        val manifestItems = recipes.map { rwd ->
            val r = rwd.recipe
            val rcpId = if (r.recipeId.isNotBlank()) r.recipeId else RecipeEntity.generateRecipeId(r.cloudId)
            val hash = if (r.contentHash.isNotBlank()) r.contentHash else RecipeContentHasher.computeHash(
                title = r.title,
                baseServings = r.baseServings,
                yieldUnit = r.yieldUnit,
                ingredients = rwd.ingredients,
                steps = rwd.steps,
                notes = r.notes,
                chefNotes = "${r.chefHeatingType} ${r.chefTemperature} ${r.chefTiming} ${r.chefReadinessSign} ${r.postCookNote}",
                description = r.description
            )
            BackupManifestItem(
                recipeId = rcpId,
                title = r.title,
                updatedAt = r.updatedAt,
                contentHash = hash
            )
        }

        val manifest = BackupManifest(
            version = 2,
            createdAt = System.currentTimeMillis(),
            backupName = backupName,
            mediaPreset = preset.name,
            recipes = manifestItems,
            collectionsCount = collections.size,
            authorsCount = authors.size,
            hasSettings = settings != null,
            customCartItemsCount = cart?.customItems?.size ?: 0
        )

        // Entry #1: manifest.json (всегда первый в архиве!)
        onProgress?.invoke(0.1f, "Запись манифеста...")
        val manifestJson = json.encodeToString(manifest)
        val manifestBytes = manifestJson.toByteArray(Charsets.UTF_8)
        val manifestEntry = ZipEntry("manifest.json")
        zipOut.putNextEntry(manifestEntry)
        zipOut.write(manifestBytes)
        zipOut.closeEntry()

        // 2. Обработка медиа и привязка к recipes.json и collections.json
        val mediaMap = mutableMapOf<String, String>() // localUri -> "media/hash.webp"
        val mediaFiles = mutableMapOf<String, ByteArray>() // "media/hash.webp" -> bytes

        if (preset != MediaBackupPreset.NO_MEDIA) {
            onProgress?.invoke(0.2f, "Сжатие медиа...")
            val recipeImages = recipes.flatMap { rwd ->
                val recipeImgs = runCatching { Json.decodeFromString<List<String>>(rwd.recipe.imageUrisJson) }.getOrDefault(emptyList())
                val stepImgs = rwd.steps.flatMap { s ->
                    runCatching { Json.decodeFromString<List<String>>(s.imageUrisJson) }.getOrDefault(emptyList())
                }
                recipeImgs + stepImgs
            }
            val collectionCoverImages = collections.mapNotNull { it.coverUri }
            val allImageUris = (recipeImages + collectionCoverImages).distinct()

            allImageUris.forEachIndexed { index, uriStr ->
                if (uriStr.isNotBlank()) {
                    runCatching {
                        val processed = processImagePreset(context, uriStr, preset)
                        if (processed != null) {
                            val hash = sha256Hex(processed.bytes).take(16)
                            val ext = if (preset == MediaBackupPreset.ORIGINAL) processed.ext else "webp"
                            val archivePath = "media/${hash}.$ext"
                            mediaMap[uriStr] = archivePath
                            mediaFiles[archivePath] = processed.bytes
                        } else {
                            com.aetnox.cooking.ui.util.AppLogger.w("BackupArchive", "Фото недоступно и пропущено при упаковке: $uriStr")
                        }
                    }.onFailure { err ->
                        com.aetnox.cooking.ui.util.AppLogger.w("BackupArchive", "Ошибка обработки фото ($uriStr): ${err.message}")
                    }
                }
                val p = 0.2f + (index.toFloat() / (allImageUris.size.coerceAtLeast(1))) * 0.5f
                onProgress?.invoke(p, "Обработка фото ${index + 1}/${allImageUris.size}...")
            }
        }

        // 3. Формируем recipes.json
        onProgress?.invoke(0.75f, "Сборка базы рецептов...")
        val dtos = recipes.map { rwd ->
            val r = rwd.recipe
            val recipeImgUris = runCatching { Json.decodeFromString<List<String>>(r.imageUrisJson) }
                .getOrDefault(emptyList())
                .map { orig -> mediaMap[orig] ?: orig }

            val stepDtos = rwd.steps.map { s ->
                val sImgUris = runCatching { Json.decodeFromString<List<String>>(s.imageUrisJson) }
                    .getOrDefault(emptyList())
                    .map { orig -> mediaMap[orig] ?: orig }
                BackupStepDto(
                    stepNumber = s.stepNumber,
                    instructionText = s.instructionText,
                    imageUris = sImgUris
                )
            }

            val ingDtos = rwd.ingredients.map { ing ->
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
            }

            val rcpId = if (r.recipeId.isNotBlank()) r.recipeId else RecipeEntity.generateRecipeId(r.cloudId)
            BackupRecipeDto(
                recipeId = rcpId,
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
                imageUris = recipeImgUris,
                calories = r.calories,
                protein = r.protein,
                fat = r.fat,
                carbs = r.carbs,
                cloudId = r.cloudId,
                cloudAccessCode = r.cloudAccessCode,
                isInCart = r.isInCart,
                createdAt = r.createdAt,
                updatedAt = r.updatedAt,
                contentHash = r.contentHash,
                ingredients = ingDtos,
                steps = stepDtos,
                tags = rwd.tags.map { it.name }
            )
        }

        val recipesJson = json.encodeToString(dtos)
        val recipesBytes = recipesJson.toByteArray(Charsets.UTF_8)
        val recipesEntry = ZipEntry("recipes.json")
        zipOut.putNextEntry(recipesEntry)
        zipOut.write(recipesBytes)
        zipOut.closeEntry()

        // 4. Формируем collections.json, authors.json, settings.json если имеются
        if (collections.isNotEmpty()) {
            val updatedCollections = collections.map { c ->
                val newCover = c.coverUri?.let { mediaMap[it] ?: it }
                c.copy(coverUri = newCover)
            }
            val collectionsJson = json.encodeToString(updatedCollections)
            val collectionsEntry = ZipEntry("collections.json")
            zipOut.putNextEntry(collectionsEntry)
            zipOut.write(collectionsJson.toByteArray(Charsets.UTF_8))
            zipOut.closeEntry()
        }

        if (authors.isNotEmpty()) {
            val authorsJson = json.encodeToString(authors)
            val authorsEntry = ZipEntry("authors.json")
            zipOut.putNextEntry(authorsEntry)
            zipOut.write(authorsJson.toByteArray(Charsets.UTF_8))
            zipOut.closeEntry()
        }

        if (settings != null) {
            val settingsJson = json.encodeToString(settings)
            val settingsEntry = ZipEntry("settings.json")
            zipOut.putNextEntry(settingsEntry)
            zipOut.write(settingsJson.toByteArray(Charsets.UTF_8))
            zipOut.closeEntry()
        }

        if (cart != null && (cart.customItems.isNotEmpty() || cart.checkedKeys.isNotEmpty())) {
            val cartJson = json.encodeToString(cart)
            val cartEntry = ZipEntry("cart.json")
            zipOut.putNextEntry(cartEntry)
            zipOut.write(cartJson.toByteArray(Charsets.UTF_8))
            zipOut.closeEntry()
        }

        // 5. Запись медиафайлов в архив
        mediaFiles.forEach { (path, bytes) ->
            val entry = ZipEntry(path)
            zipOut.putNextEntry(entry)
            zipOut.write(bytes)
            zipOut.closeEntry()
        }

        zipOut.finish()
        zipOut.flush()
        onProgress?.invoke(1.0f, "Бэкап успешно создан!")
    }

    /**
     * Быстрое считывание только первой записи manifest.json из ZIP без распаковки медиа.
     */
    fun readManifestOnly(inputStream: InputStream): BackupManifest {
        val zipIn = ZipInputStream(inputStream)
        var entry: ZipEntry? = zipIn.nextEntry
        while (entry != null) {
            if (entry.name == "manifest.json") {
                val bytes = zipIn.readBytes()
                val manifestStr = String(bytes, Charsets.UTF_8)
                zipIn.close()
                return json.decodeFromString<BackupManifest>(manifestStr)
            }
            entry = zipIn.nextEntry
        }
        zipIn.close()
        throw IllegalArgumentException("Архив не содержит manifest.json в первой записи")
    }

    /**
     * Полный анализ архива для предпросмотра: читает manifest.json, collections.json,
     * authors.json, settings.json и cart.json без распаковки медиа и recipes.json.
     */
    suspend fun inspectBackupArchive(
        zipFile: File,
        localRecipes: List<RecipeWithDetails>
    ): BackupDiffResult = withContext(Dispatchers.IO) {
        var manifest: BackupManifest? = null
        var collections: List<BackupCollectionDto> = emptyList()
        var authors: List<BackupAuthorDto> = emptyList()
        var settings: BackupSettingsDto? = null
        var cart: BackupCartDto? = null

        ZipInputStream(zipFile.inputStream().buffered()).use { zipIn ->
            var entry: ZipEntry? = zipIn.nextEntry
            while (entry != null) {
                when (entry.name) {
                    "manifest.json" -> {
                        val str = String(zipIn.readBytes(), Charsets.UTF_8)
                        manifest = json.decodeFromString<BackupManifest>(str)
                    }
                    "collections.json" -> {
                        runCatching {
                            val str = String(zipIn.readBytes(), Charsets.UTF_8)
                            collections = json.decodeFromString<List<BackupCollectionDto>>(str)
                        }
                    }
                    "authors.json" -> {
                        runCatching {
                            val str = String(zipIn.readBytes(), Charsets.UTF_8)
                            authors = json.decodeFromString<List<BackupAuthorDto>>(str)
                        }
                    }
                    "settings.json" -> {
                        runCatching {
                            val str = String(zipIn.readBytes(), Charsets.UTF_8)
                            settings = json.decodeFromString<BackupSettingsDto>(str)
                        }
                    }
                    "cart.json" -> {
                        runCatching {
                            val str = String(zipIn.readBytes(), Charsets.UTF_8)
                            cart = json.decodeFromString<BackupCartDto>(str)
                        }
                    }
                }
                entry = zipIn.nextEntry
            }
        }

        val resolvedManifest = manifest
            ?: throw IllegalArgumentException("Архив не содержит manifest.json")
        val baseDiff = diffWithLocalDatabase(resolvedManifest, localRecipes)
        baseDiff.copy(
            collections = collections,
            authors = authors,
            settings = settings,
            cart = cart
        )
    }

    /**
     * Сравнение manifest.json с текущей локальной базой Room по recipeId и нормализованному contentHash.
     */
    suspend fun diffWithLocalDatabase(
        manifest: BackupManifest,
        localRecipes: List<com.aetnox.cooking.data.relation.RecipeWithDetails>
    ): BackupDiffResult = withContext(Dispatchers.Default) {
        val localMap = localRecipes.associateBy {
            val r = it.recipe
            if (r.recipeId.isNotBlank()) r.recipeId else RecipeEntity.generateRecipeId(r.cloudId)
        }

        val newRecipes = mutableListOf<RecipeDiffItem>()
        val changedRecipes = mutableListOf<RecipeDiffItem>()
        val upToDateRecipes = mutableListOf<RecipeDiffItem>()

        com.aetnox.cooking.ui.util.AppLogger.i("BackupArchive", "Сравнение манифеста (${manifest.recipes.size} рецептов) с локальной базой (${localRecipes.size} рецептов)")

        manifest.recipes.forEach { item ->
            val localRwd = localMap[item.recipeId]
            if (localRwd == null) {
                com.aetnox.cooking.ui.util.AppLogger.i("BackupArchive", "Рецепт «${item.title}» (id: ${item.recipeId}): НОВЫЙ (отсутствует локально)")
                newRecipes.add(RecipeDiffItem(item, RecipeDiffGroup.NEW))
            } else {
                val r = localRwd.recipe
                val localHash = if (r.contentHash.isNotBlank()) r.contentHash else RecipeContentHasher.computeHash(
                    title = r.title,
                    baseServings = r.baseServings,
                    yieldUnit = r.yieldUnit,
                    ingredients = localRwd.ingredients,
                    steps = localRwd.steps,
                    notes = r.notes,
                    chefNotes = "${r.chefHeatingType} ${r.chefTemperature} ${r.chefTiming} ${r.chefReadinessSign} ${r.postCookNote}",
                    description = r.description
                )

                if (localHash == item.contentHash) {
                    com.aetnox.cooking.ui.util.AppLogger.d("BackupArchive", "Рецепт «${item.title}» (id: ${item.recipeId}): БЕЗ ИЗМЕНЕНИЙ (хеши совпадают: $localHash)")
                    upToDateRecipes.add(RecipeDiffItem(item, RecipeDiffGroup.UP_TO_DATE, r))
                } else {
                    com.aetnox.cooking.ui.util.AppLogger.i("BackupArchive", "Рецепт «${item.title}» (id: ${item.recipeId}): ИЗМЕНЁН (localHash=$localHash vs manifestHash=${item.contentHash})")
                    changedRecipes.add(RecipeDiffItem(item, RecipeDiffGroup.CHANGED, r))
                }
            }
        }

        BackupDiffResult(
            manifest = manifest,
            newRecipes = newRecipes,
            changedRecipes = changedRecipes,
            upToDateRecipes = upToDateRecipes
        )
    }

    /**
     * Выборочное восстановление рецептов из архива бэкапа.
     * Извлекает только нужные рецепты и только связанные с ними картинки.
     */
    suspend fun restoreSelectedRecipes(
        context: Context,
        zipFile: File,
        selectedRecipeIds: Set<String>?, // null = восстановить все, emptySet = пропустить рецепты
        recipeDao: com.aetnox.cooking.data.dao.RecipeDao,
        localCollectionDao: com.aetnox.cooking.data.dao.LocalCollectionDao? = null,
        favoriteAuthorDao: com.aetnox.cooking.data.dao.FavoriteAuthorDao? = null,
        selectedCollectionIds: Set<String>? = null, // null = восстановить все
        selectedAuthorSlugs: Set<String>? = null, // null = восстановить все
        restoreSettings: Boolean = false,
        restoreCart: Boolean = false,
        onProgress: ((Float, String) -> Unit)? = null
    ) = withContext(Dispatchers.IO) {
        val mediaDir = File(context.filesDir, "recipe_images").apply { mkdirs() }
        val neededMediaFiles = mutableSetOf<String>()
        val extractedRecipes = mutableListOf<BackupRecipeDto>()
        var extractedCollections = emptyList<BackupCollectionDto>()
        var extractedAuthors = emptyList<BackupAuthorDto>()
        var extractedSettings: BackupSettingsDto? = null
        var extractedCart: BackupCartDto? = null

        // Первый проход: читаем recipes.json, collections.json, authors.json, settings.json, cart.json и определяем медиа
        onProgress?.invoke(0.1f, "Анализ содержимого бэкапа...")
        ZipInputStream(zipFile.inputStream().buffered()).use { zipIn ->
            var entry = zipIn.nextEntry
            while (entry != null) {
                when (entry.name) {
                    "recipes.json" -> {
                        if (selectedRecipeIds == null || selectedRecipeIds.isNotEmpty()) {
                            val str = String(zipIn.readBytes(), Charsets.UTF_8)
                            val allDtos = json.decodeFromString<List<BackupRecipeDto>>(str)
                            val filtered = if (selectedRecipeIds != null) {
                                allDtos.filter { it.recipeId in selectedRecipeIds }
                            } else {
                                allDtos
                            }
                            extractedRecipes.addAll(filtered)
                            filtered.forEach { r ->
                                r.imageUris.filter { it.startsWith("media/") }.forEach { neededMediaFiles.add(it) }
                                r.steps.forEach { s ->
                                    s.imageUris.filter { it.startsWith("media/") }.forEach { neededMediaFiles.add(it) }
                                }
                            }
                        }
                    }
                    "collections.json" -> {
                        if (selectedCollectionIds == null || selectedCollectionIds.isNotEmpty()) {
                            runCatching {
                                val str = String(zipIn.readBytes(), Charsets.UTF_8)
                                val allCols = json.decodeFromString<List<BackupCollectionDto>>(str)
                                extractedCollections = if (selectedCollectionIds != null) {
                                    allCols.filter { it.collectionId in selectedCollectionIds }
                                } else {
                                    allCols
                                }
                                extractedCollections.mapNotNull { it.coverUri }
                                    .filter { it.startsWith("media/") }
                                    .forEach { neededMediaFiles.add(it) }
                            }
                        }
                    }
                    "authors.json" -> {
                        if (selectedAuthorSlugs == null || selectedAuthorSlugs.isNotEmpty()) {
                            runCatching {
                                val str = String(zipIn.readBytes(), Charsets.UTF_8)
                                val allAuthors = json.decodeFromString<List<BackupAuthorDto>>(str)
                                extractedAuthors = if (selectedAuthorSlugs != null) {
                                    allAuthors.filter { it.authorSlug in selectedAuthorSlugs }
                                } else {
                                    allAuthors
                                }
                            }
                        }
                    }
                    "settings.json" -> {
                        if (restoreSettings) {
                            runCatching {
                                val str = String(zipIn.readBytes(), Charsets.UTF_8)
                                extractedSettings = json.decodeFromString<BackupSettingsDto>(str)
                            }
                        }
                    }
                    "cart.json" -> {
                        if (restoreCart) {
                            runCatching {
                                val str = String(zipIn.readBytes(), Charsets.UTF_8)
                                extractedCart = json.decodeFromString<BackupCartDto>(str)
                            }
                        }
                    }
                }
                entry = zipIn.nextEntry
            }
        }

        // Второй проход: извлекаем только нужные медиафайлы
        val localMediaMap = mutableMapOf<String, String>() // "media/..." -> "file:///..."
        if (neededMediaFiles.isNotEmpty()) {
            onProgress?.invoke(0.3f, "Извлечение картинок...")
            ZipInputStream(zipFile.inputStream().buffered()).use { zipIn ->
                var entry = zipIn.nextEntry
                while (entry != null) {
                    if (entry.name in neededMediaFiles) {
                        val fileName = File(entry.name).name
                        val targetFile = File(mediaDir, fileName)
                        FileOutputStream(targetFile).use { out ->
                            zipIn.copyTo(out)
                        }
                        localMediaMap[entry.name] = Uri.fromFile(targetFile).toString()
                    }
                    entry = zipIn.nextEntry
                }
            }
        }

        // Третий проход: сохраняем выбранные рецепты в Room
        onProgress?.invoke(0.7f, "Сохранение в базу данных...")
        extractedRecipes.forEachIndexed { index, dto ->
            val finalImageUris = dto.imageUris.map { localMediaMap[it] ?: it }
            val existing = recipeDao.getRecipeWithDetailsByGlobalIdSync(dto.recipeId)

            val recipeEntity = RecipeEntity(
                id = existing?.recipe?.id ?: 0L,
                recipeId = dto.recipeId,
                title = dto.title,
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
                imageUrisJson = json.encodeToString(finalImageUris),
                calories = dto.calories,
                protein = dto.protein,
                fat = dto.fat,
                carbs = dto.carbs,
                cloudId = dto.cloudId,
                cloudAccessCode = dto.cloudAccessCode,
                isInCart = dto.isInCart,
                createdAt = dto.createdAt,
                updatedAt = dto.updatedAt,
                contentHash = dto.contentHash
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
                val stepImgs = step.imageUris.map { localMediaMap[it] ?: it }
                StepEntity(
                    recipeId = recipeEntity.id,
                    stepNumber = step.stepNumber.takeIf { it > 0 } ?: (idx + 1),
                    instructionText = step.instructionText,
                    imageUrisJson = json.encodeToString(stepImgs)
                )
            }

            recipeDao.saveFullRecipe(
                recipe = recipeEntity,
                ingredients = ingredients,
                steps = steps,
                tags = dto.tags
            )

            val p = 0.7f + (index.toFloat() / extractedRecipes.size) * 0.2f
            onProgress?.invoke(p, "Восстановление рецепта ${index + 1}/${extractedRecipes.size}...")
        }

        // Четвёртый проход: сохраняем подборки (collections) и любимых авторов (authors)
        if (extractedCollections.isNotEmpty() && localCollectionDao != null) {
            onProgress?.invoke(0.9f, "Восстановление подборок...")
            extractedCollections.forEach { colDto ->
                val finalCover = colDto.coverUri?.let { localMediaMap[it] ?: it }
                val colEntity = com.aetnox.cooking.data.entity.LocalCollectionEntity(
                    collectionId = colDto.collectionId,
                    title = colDto.title,
                    description = colDto.description,
                    slug = colDto.slug,
                    isPublic = colDto.isPublic,
                    accessCode = colDto.accessCode,
                    createdAt = colDto.createdAt,
                    updatedAt = colDto.updatedAt,
                    coverUri = finalCover,
                    isCloud = colDto.isCloud
                )
                localCollectionDao.saveCollectionWithRecipes(colEntity, colDto.recipeIds)
            }
        }

        if (extractedAuthors.isNotEmpty() && favoriteAuthorDao != null) {
            onProgress?.invoke(0.95f, "Восстановление авторов...")
            extractedAuthors.forEach { authorDto ->
                val authorEntity = com.aetnox.cooking.data.entity.FavoriteAuthorEntity(
                    authorSlug = authorDto.authorSlug,
                    displayName = authorDto.displayName,
                    addedAt = authorDto.addedAt,
                    lastCheckedAt = authorDto.lastCheckedAt
                )
                favoriteAuthorDao.insertFavoriteAuthor(authorEntity)
            }
        }

        extractedSettings?.let { sDto ->
            onProgress?.invoke(0.97f, "Восстановление настроек...")
            runCatching {
                AppSettingsManager.setThemeStyle(context, AppThemeStyle.valueOf(sDto.themeStyle))
                AppSettingsManager.setSyncMode(context, SyncMode.valueOf(sDto.syncMode))
                AppSettingsManager.setMaxBackupStorageMb(context, sDto.maxBackupStorageMb)
                AppSettingsManager.setMaxBackupCount(context, sDto.maxBackupCount)
                AppSettingsManager.setDefaultMediaPreset(context, MediaBackupPreset.valueOf(sDto.defaultMediaPreset))
                AppSettingsManager.setHandsFreeVoice(context, sDto.handsFreeVoiceEnabled)
                sDto.appFont?.let { fontName ->
                    runCatching { AppSettingsManager.setAppFont(context, AppFont.valueOf(fontName)) }
                }
                sDto.useCustomRecipeFont?.let { AppSettingsManager.setUseCustomRecipeFont(context, it) }
                sDto.defaultCookbookSection?.let { secName ->
                    runCatching { AppSettingsManager.setDefaultCookbookSection(context, DefaultCookbookSection.valueOf(secName)) }
                }
                sDto.readingLanguage?.let { AppSettingsManager.setReadingLanguage(context, it) }
                sDto.aiSearchMode?.let { AppSettingsManager.setAiSearchMode(context, it) }
                sDto.appTheme?.let { themeName ->
                    runCatching {
                        val theme = com.aetnox.cooking.ui.theme.AppTheme.valueOf(themeName)
                        com.aetnox.cooking.ui.theme.ThemeManager.setTheme(context, theme)
                    }
                }
                sDto.viewMode?.let { vmName ->
                    runCatching {
                        val vm = com.aetnox.cooking.ui.component.ViewMode.valueOf(vmName)
                        com.aetnox.cooking.ui.util.ViewModeManager.setViewMode(context, vm)
                    }
                }
                sDto.appLanguage?.let { langCode ->
                    val lang = com.aetnox.cooking.ui.util.AppLanguage.entries.find { it.code == langCode }
                    if (lang != null) {
                        context.getSharedPreferences("cooking_prefs", Context.MODE_PRIVATE)
                            .edit()
                            .putString("app_language", lang.code)
                            .apply()
                        com.aetnox.cooking.ui.util.AppLocaleManager.currentLanguage.value = lang
                        com.aetnox.cooking.ui.util.AppLocaleManager.applyLocale(context, lang.code)
                    }
                }
            }
        }

        extractedCart?.let { cDto ->
            onProgress?.invoke(0.99f, "Восстановление корзины...")
            com.aetnox.cooking.ui.util.CartManager.restoreFromBackup(
                context = context,
                items = cDto.customItems,
                checked = cDto.checkedKeys.toSet()
            )
        }

        onProgress?.invoke(1.0f, "Восстановление успешно завершено!")
    }

    private class ProcessedMedia(val bytes: ByteArray, val ext: String)

    private fun processImagePreset(
        context: Context,
        uriString: String,
        preset: MediaBackupPreset
    ): ProcessedMedia? {
        val uri = Uri.parse(uriString)
        val input = runCatching {
            when {
                uri.scheme == "file" -> File(uri.path ?: "").takeIf { it.exists() }?.inputStream()
                uri.scheme == null && uriString.startsWith("/") -> File(uriString).takeIf { it.exists() }?.inputStream()
                else -> context.contentResolver.openInputStream(uri)
            }
        }.getOrNull() ?: return null

        if (preset == MediaBackupPreset.ORIGINAL) {
            val bytes = input.use { it.readBytes() }
            return ProcessedMedia(bytes, "jpg")
        }

        val originalBitmap = input.use { BitmapFactory.decodeStream(it) } ?: return null

        val maxDimension = if (preset == MediaBackupPreset.ECO) 720 else 1080
        val quality = if (preset == MediaBackupPreset.ECO) 65 else 80

        val scaled = scaleDown(originalBitmap, maxDimension)
        val out = ByteArrayOutputStream()

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            scaled.compress(Bitmap.CompressFormat.WEBP_LOSSY, quality, out)
        } else {
            @Suppress("DEPRECATION")
            scaled.compress(Bitmap.CompressFormat.WEBP, quality, out)
        }

        return ProcessedMedia(out.toByteArray(), "webp")
    }

    private fun scaleDown(realImage: Bitmap, maxDimension: Int): Bitmap {
        val width = realImage.width
        val height = realImage.height
        if (width <= maxDimension && height <= maxDimension) {
            return realImage
        }
        val ratio = width.toFloat() / height.toFloat()
        val newWidth: Int
        val newHeight: Int
        if (width > height) {
            newWidth = maxDimension
            newHeight = (maxDimension / ratio).toInt()
        } else {
            newHeight = maxDimension
            newWidth = (maxDimension * ratio).toInt()
        }
        return Bitmap.createScaledBitmap(realImage, newWidth.coerceAtLeast(1), newHeight.coerceAtLeast(1), true)
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}
