package com.aetnox.cooking.domain.translation

import android.content.Context
import com.aetnox.cooking.data.remote.model.TranslationModelConfigDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

enum class TranslationEngineMode {
    FAST_ML_KIT,
    QUALITY_HY_MT
}

/**
 * Управление локальной моделью перевода HY-MT (GGUF), её загрузкой,
 * проверкой SHA-256, размером на диске и кэшем переводов по content_hash.
 */
object HyTranslationModelManager {

    private const val PREFS_NAME = "translation_prefs"
    private const val KEY_ENGINE_MODE = "engine_mode"
    private const val KEY_MODEL_CONFIG = "hy_model_config_json"
    private const val MODEL_RELATIVE_PATH = "models/hy-mt-1.5-1.8b-q2_k.gguf"

    private val json = Json { ignoreUnknownKeys = true }

    val DEFAULT_MODEL_CONFIG = TranslationModelConfigDto(
        id = "hy-mt-1.8b-2bit",
        version = "1.5",
        downloadUrl = "https://huggingface.co/tencent/HY-MT1.5-1.8B-2bit-GGUF/resolve/main/Hy-MT1.5-1.8B-2bit.gguf",
        sizeBytes = 600_534_880L,
        sha256 = "2603ca8063c77328b544f8f6414b398d95893deafb60a9c1f11c2d2af4a20bfe",
        enabled = true
    )

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    fun getModelFile(context: Context): File {
        return File(context.applicationContext.filesDir, MODEL_RELATIVE_PATH)
    }

    fun getActualModelSize(context: Context): Long {
        val file = getModelFile(context)
        return if (file.exists()) file.length() else 0L
    }

    fun isModelDownloaded(context: Context): Boolean {
        val file = getModelFile(context)
        return file.exists() && file.length() > 1024L
    }

    fun deleteModel(context: Context): Boolean {
        val file = getModelFile(context)
        val tmp = File(file.parentFile, "${file.name}.tmp")
        if (tmp.exists()) tmp.delete()
        return if (file.exists()) file.delete() else false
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
        return runCatching { json.decodeFromString<TranslationModelConfigDto>(raw) }
            .getOrDefault(DEFAULT_MODEL_CONFIG)
    }

    suspend fun downloadModel(
        context: Context,
        configUrl: String,
        expectedSha256: String,
        expectedSizeBytes: Long = 0L,
        onProgress: (Float) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        if (configUrl.isBlank()) return@withContext false

        val targetFile = getModelFile(context)
        targetFile.parentFile?.mkdirs()
        val tempFile = File(targetFile.parentFile, "${targetFile.name}.tmp")
        if (tempFile.exists()) tempFile.delete()

        try {
            val request = Request.Builder().url(configUrl).build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext false
                val body = response.body ?: return@withContext false

                val totalBytes = body.contentLength().takeIf { it > 0L } ?: expectedSizeBytes
                val digest = MessageDigest.getInstance("SHA-256")
                var bytesReadTotal = 0L
                val buffer = ByteArray(64 * 1024)

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            bytesReadTotal += read
                            if (totalBytes > 0L) {
                                onProgress((bytesReadTotal.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                        output.flush()
                    }
                }

                val actualSha256 = digest.digest().joinToString("") { "%02x".format(it) }
                val emptyStringSha256 = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"
                val cleanExpected = expectedSha256.trim().lowercase()
                if (cleanExpected.isNotBlank() && cleanExpected != emptyStringSha256 && actualSha256 != cleanExpected) {
                    tempFile.delete()
                    targetFile.delete()
                    return@withContext false
                }

                if (targetFile.exists()) targetFile.delete()
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }
                onProgress(1f)
                true
            }
        } catch (_: Exception) {
            tempFile.delete()
            false
        }
    }

    // --- Кэш переводов по content_hash ---

    fun getCachedTranslation(context: Context, contentHash: String, targetLang: String): String? {
        if (contentHash.isBlank()) return null
        val file = File(context.applicationContext.filesDir, "hy_cache/v2_${contentHash}_$targetLang.json")
        return if (file.exists()) runCatching { file.readText() }.getOrNull() else null
    }

    fun putCachedTranslation(context: Context, contentHash: String, targetLang: String, jsonPayload: String) {
        if (contentHash.isBlank()) return
        val dir = File(context.applicationContext.filesDir, "hy_cache")
        dir.mkdirs()
        runCatching {
            File(dir, "v2_${contentHash}_$targetLang.json").writeText(jsonPayload)
        }
    }
}
