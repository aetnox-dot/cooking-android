package com.aetnox.cooking.domain.translation

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.aetnox.cooking.data.remote.model.TranslationModelConfigDto
import com.aetnox.cooking.ui.util.AppLogger
import com.aetnox.cooking.ui.util.AppLocaleManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

enum class TranslationEngineMode {
    FAST_ML_KIT,
    QUALITY_HY_MT
}

sealed interface HyModelDownloadState {
    data object Idle : HyModelDownloadState
    data class Downloading(
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : HyModelDownloadState

    data object Verifying : HyModelDownloadState
    data object Completed : HyModelDownloadState
    data class Error(
        val message: String,
        val partialBytes: Long
    ) : HyModelDownloadState
}

/**
 * Управление локальной моделью перевода HY-MT (GGUF), её фоновой докачиваемой загрузкой,
 * проверкой SHA-256, размером на диске и кэшем переводов по content_hash.
 */
object HyTranslationModelManager {

    private const val PREFS_NAME = "translation_prefs"
    private const val KEY_ENGINE_MODE = "engine_mode"
    private const val KEY_MODEL_CONFIG = "hy_model_config_json"
    private const val MODEL_RELATIVE_PATH = "models/hy-mt-1.5-1.8b-q2_k.gguf"
    internal const val UNIQUE_WORK_NAME = "hy_mt_model_download"

    private val json = Json { ignoreUnknownKeys = true }

    val DEFAULT_MODEL_CONFIG = TranslationModelConfigDto(
        id = "hy-mt-1.8b-2bit",
        version = "1.5",
        downloadUrl = "https://huggingface.co/tencent/HY-MT1.5-1.8B-2bit-GGUF/resolve/main/Hy-MT1.5-1.8B-2bit.gguf",
        sizeBytes = 600_534_880L,
        sha256 = "2603ca8063c77328b544f8f6414b938d95893deafb60a9c1f11c2d2af4a20bfe",
        enabled = true
    )

    private val _downloadState = MutableStateFlow<HyModelDownloadState>(HyModelDownloadState.Idle)
    val downloadState: StateFlow<HyModelDownloadState> = _downloadState.asStateFlow()

    private val observerScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var workObserverJob: Job? = null

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    fun getModelFile(context: Context): File {
        return File(context.applicationContext.filesDir, MODEL_RELATIVE_PATH)
    }

    fun getTempModelFile(context: Context): File {
        val modelFile = getModelFile(context)
        return File(modelFile.parentFile, "${modelFile.name}.tmp")
    }

    fun getActualModelSize(context: Context): Long {
        val file = getModelFile(context)
        return if (file.exists()) file.length() else 0L
    }

    fun getPartialDownloadSize(context: Context): Long {
        val tmp = getTempModelFile(context)
        return if (tmp.exists()) tmp.length() else 0L
    }

    fun isModelDownloaded(context: Context): Boolean {
        val file = getModelFile(context)
        return file.exists() && file.length() > 1024L
    }

    fun deleteModel(context: Context): Boolean {
        cancelBackgroundDownload(context)
        val file = getModelFile(context)
        val tmp = getTempModelFile(context)
        if (tmp.exists()) tmp.delete()
        val deleted = if (file.exists()) file.delete() else false
        _downloadState.value = HyModelDownloadState.Idle
        return deleted
    }

    fun clearPartialDownload(context: Context) {
        val tmp = getTempModelFile(context)
        if (tmp.exists()) tmp.delete()
        if (_downloadState.value is HyModelDownloadState.Error) {
            _downloadState.value = HyModelDownloadState.Idle
        }
    }

    fun getEngineMode(context: Context): TranslationEngineMode {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ENGINE_MODE, TranslationEngineMode.FAST_ML_KIT.name)
        return runCatching { TranslationEngineMode.valueOf(raw ?: "") }
            .getOrDefault(TranslationEngineMode.FAST_ML_KIT)
    }

    fun setEngineMode(context: Context, mode: TranslationEngineMode) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ENGINE_MODE, mode.name)
            .apply()
    }

    fun saveRemoteModelConfig(context: Context, config: TranslationModelConfigDto) {
        if (config.downloadUrl.isBlank()) return
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MODEL_CONFIG, json.encodeToString(config))
            .apply()
    }

    fun getModelConfig(context: Context): TranslationModelConfigDto {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_MODEL_CONFIG, null)
            ?: return DEFAULT_MODEL_CONFIG
        val parsed = runCatching { json.decodeFromString<TranslationModelConfigDto>(raw) }
            .getOrDefault(DEFAULT_MODEL_CONFIG)
        return if (parsed.downloadUrl.isBlank()) DEFAULT_MODEL_CONFIG else parsed
    }

    /**
     * Запускает или продолжает фоновую загрузку модели через WorkManager + ForegroundService (dataSync).
     * Безопасно переживает закрытие экранов, смену конфигурации и временные разрывы сети.
     */
    fun startBackgroundDownload(context: Context) {
        val appContext = context.applicationContext
        if (isModelDownloaded(appContext)) {
            _downloadState.value = HyModelDownloadState.Completed
            return
        }
        val config = getModelConfig(appContext)
        val total = config.sizeBytes.takeIf { it > 0L } ?: DEFAULT_MODEL_CONFIG.sizeBytes
        val partial = getPartialDownloadSize(appContext)
        val initialProgress = if (total > 0L) (partial.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
        if (_downloadState.value !is HyModelDownloadState.Downloading &&
            _downloadState.value !is HyModelDownloadState.Verifying
        ) {
            _downloadState.value = HyModelDownloadState.Downloading(
                progress = initialProgress,
                downloadedBytes = partial,
                totalBytes = total
            )
        }

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<HyModelDownloadWorker>()
            .setConstraints(constraints)
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
            .build()

        val workManager = WorkManager.getInstance(appContext)
        workManager.enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )

        workObserverJob?.cancel()
        workObserverJob = observerScope.launch {
            workManager.getWorkInfoByIdFlow(request.id).collect { info ->
                if (info == null) return@collect
                when (info.state) {
                    WorkInfo.State.FAILED -> {
                        val current = _downloadState.value
                        if (current is HyModelDownloadState.Downloading || current is HyModelDownloadState.Verifying) {
                            _downloadState.value = HyModelDownloadState.Error(
                                message = AppLocaleManager.tr(
                                    "Не удалось запустить фоновую загрузку модели. Попробуйте ещё раз.",
                                    "Failed to run background model download. Please try again."
                                ),
                                partialBytes = getPartialDownloadSize(appContext)
                            )
                        }
                    }
                    WorkInfo.State.CANCELLED -> {
                        val current = _downloadState.value
                        if (current is HyModelDownloadState.Downloading || current is HyModelDownloadState.Verifying) {
                            _downloadState.value = HyModelDownloadState.Idle
                        }
                    }
                    else -> Unit
                }
            }
        }
        AppLogger.i("HyMtDownload", "Enqueued background download (partial=$partial bytes, id=${request.id})")
    }

    fun cancelBackgroundDownload(context: Context) {
        val appContext = context.applicationContext
        WorkManager.getInstance(appContext).cancelUniqueWork(UNIQUE_WORK_NAME)
        val current = _downloadState.value
        if (current is HyModelDownloadState.Downloading || current is HyModelDownloadState.Verifying) {
            _downloadState.value = HyModelDownloadState.Idle
        }
        AppLogger.i("HyMtDownload", "Cancelled background download (partial kept=${getPartialDownloadSize(appContext)} bytes)")
    }

    internal fun resetDownloadStateIfIdle() {
        if (_downloadState.value is HyModelDownloadState.Error || _downloadState.value is HyModelDownloadState.Completed) {
            _downloadState.value = HyModelDownloadState.Idle
        }
    }

    internal fun parseContentRangeTotal(header: String?): Long? {
        if (header.isNullOrBlank()) return null
        val slashIdx = header.lastIndexOf('/')
        if (slashIdx == -1 || slashIdx == header.lastIndex) return null
        val totalPart = header.substring(slashIdx + 1).trim()
        if (totalPart == "*") return null
        return totalPart.toLongOrNull()?.takeIf { it > 0L }
    }

    internal fun computeFileSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(256 * 1024)
        FileInputStream(file).use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    /**
     * Скачивает модель с поддержкой HTTP Range-докачки и автоповторов.
     * Частично скачанный .tmp файл сохраняется при сетевых сбоях и отмене.
     */
    suspend fun downloadModel(
        context: Context,
        configUrl: String,
        expectedSha256: String,
        expectedSizeBytes: Long = 0L,
        onProgress: (Float) -> Unit = {}
    ): Boolean = withContext(Dispatchers.IO) {
        if (configUrl.isBlank()) {
            _downloadState.value = HyModelDownloadState.Error(
                message = AppLocaleManager.tr("Не указан URL модели", "Model URL is missing"),
                partialBytes = 0L
            )
            return@withContext false
        }

        val appContext = context.applicationContext
        val targetFile = getModelFile(appContext)
        targetFile.parentFile?.mkdirs()
        val tempFile = getTempModelFile(appContext)
        val fallbackTotal = expectedSizeBytes.takeIf { it > 0L } ?: DEFAULT_MODEL_CONFIG.sizeBytes

        var lastError: Throwable? = null
        val maxAttempts = 3

        for (attempt in 1..maxAttempts) {
            try {
                var existingBytes = if (tempFile.exists()) tempFile.length() else 0L
                if (expectedSizeBytes > 0L && existingBytes > expectedSizeBytes) {
                    AppLogger.w("HyMtDownload", "Partial file larger than expected ($existingBytes > $expectedSizeBytes), resetting")
                    tempFile.delete()
                    existingBytes = 0L
                }

                if (expectedSizeBytes <= 0L || existingBytes < expectedSizeBytes) {
                    val reqBuilder = Request.Builder()
                        .url(configUrl)
                        .header("User-Agent", "Cookin/2.0 (Android)")
                        .header("Accept-Encoding", "identity")
                    if (existingBytes > 0L) {
                        reqBuilder.header("Range", "bytes=$existingBytes-")
                    }

                    httpClient.newCall(reqBuilder.build()).execute().use { response ->
                        if (response.code == 416) {
                            // Range не удовлетворён: проверяем, не скачан ли файл полностью, иначе сбрасываем
                            if (expectedSizeBytes > 0L && existingBytes >= expectedSizeBytes) {
                                AppLogger.i("HyMtDownload", "416 with complete partial file, proceeding to verify")
                            } else {
                                tempFile.delete()
                                throw IOException("HTTP 416 Range Not Satisfiable, reset partial file")
                            }
                        } else if (!response.isSuccessful) {
                            throw IOException("HTTP ${response.code}: ${response.message}")
                        } else {
                            val body = response.body ?: throw IOException("Empty response body")
                            val isPartial = response.code == 206
                            if (!isPartial && existingBytes > 0L) {
                                AppLogger.i("HyMtDownload", "Server returned 200 instead of 206, restarting from 0")
                                tempFile.delete()
                                existingBytes = 0L
                            }

                            val totalBytes = parseContentRangeTotal(response.header("Content-Range"))
                                ?: body.contentLength().takeIf { it > 0L }?.let { existingBytes + it }
                                ?: fallbackTotal

                            var bytesReadTotal = existingBytes
                            val initialP = if (totalBytes > 0L) (bytesReadTotal.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
                            _downloadState.value = HyModelDownloadState.Downloading(initialP, bytesReadTotal, totalBytes)
                            onProgress(initialP)

                            val buffer = ByteArray(128 * 1024)
                            var lastEmittedBytes = bytesReadTotal
                            body.byteStream().use { input ->
                                FileOutputStream(tempFile, isPartial).use { output ->
                                    while (true) {
                                        val read = input.read(buffer)
                                        if (read == -1) break
                                        output.write(buffer, 0, read)
                                        bytesReadTotal += read
                                        if (totalBytes > 0L && (bytesReadTotal - lastEmittedBytes >= 256 * 1024L || bytesReadTotal >= totalBytes)) {
                                            lastEmittedBytes = bytesReadTotal
                                            val p = (bytesReadTotal.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                            _downloadState.value = HyModelDownloadState.Downloading(p, bytesReadTotal, totalBytes)
                                            onProgress(p)
                                        }
                                    }
                                    output.flush()
                                }
                            }
                        }
                    }
                }

                // Проверяем размер и SHA-256 итогового файла
                _downloadState.value = HyModelDownloadState.Verifying
                val actualSha256 = computeFileSha256(tempFile)
                val emptyStringSha256 = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"
                val cleanExpected = expectedSha256.trim().lowercase()
                if (cleanExpected.isNotBlank() && cleanExpected != emptyStringSha256 && actualSha256 != cleanExpected) {
                    AppLogger.e("HyMtDownload", "SHA-256 mismatch: expected=$cleanExpected, actual=$actualSha256")
                    tempFile.delete()
                    targetFile.delete()
                    _downloadState.value = HyModelDownloadState.Error(
                        message = AppLocaleManager.tr(
                            "Файл модели повреждён (ошибка SHA-256). Попробуйте скачать снова.",
                            "Model file is corrupted (SHA-256 mismatch). Please try again."
                        ),
                        partialBytes = 0L
                    )
                    return@withContext false
                }

                if (targetFile.exists()) targetFile.delete()
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }
                _downloadState.value = HyModelDownloadState.Completed
                onProgress(1f)
                AppLogger.i("HyMtDownload", "Model downloaded and verified successfully (${targetFile.length()} bytes)")
                return@withContext true
            } catch (ce: CancellationException) {
                // При отмене не удаляем .tmp, чтобы можно было продолжить позже
                AppLogger.i("HyMtDownload", "Download cancelled/paused, kept partial=${getPartialDownloadSize(appContext)} bytes")
                if (_downloadState.value is HyModelDownloadState.Downloading || _downloadState.value is HyModelDownloadState.Verifying) {
                    _downloadState.value = HyModelDownloadState.Idle
                }
                throw ce
            } catch (e: Exception) {
                lastError = e
                AppLogger.w("HyMtDownload", "Download attempt $attempt/$maxAttempts failed (partial=${getPartialDownloadSize(appContext)} bytes)", e)
                if (attempt < maxAttempts) {
                    delay(1500L * attempt)
                }
            }
        }

        val partial = getPartialDownloadSize(appContext)
        val errMsg = lastError?.localizedMessage?.takeIf { it.isNotBlank() }
            ?: AppLocaleManager.tr("Сбой сети при загрузке модели", "Network error while downloading model")
        _downloadState.value = HyModelDownloadState.Error(
            message = errMsg,
            partialBytes = partial
        )
        false
    }

    // --- Кэш переводов по content_hash ---

    fun getCachedTranslation(context: Context, contentHash: String, targetLang: String): String? {
        if (contentHash.isBlank()) return null
        val file = File(context.applicationContext.filesDir, "hy_cache/v3_${contentHash}_$targetLang.json")
        return if (file.exists()) runCatching { file.readText() }.getOrNull() else null
    }

    fun putCachedTranslation(context: Context, contentHash: String, targetLang: String, jsonPayload: String) {
        if (contentHash.isBlank()) return
        val dir = File(context.applicationContext.filesDir, "hy_cache")
        dir.mkdirs()
        runCatching {
            File(dir, "v3_${contentHash}_$targetLang.json").writeText(jsonPayload)
        }
    }
}
