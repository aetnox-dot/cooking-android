package com.aetnox.cooking.domain.translation

/**
 * JNI-мост к нативному движку llama.cpp для локальной модели HY-MT (.gguf).
 */
object HyMtNativeEngine {

    private val isNativeLoaded: Boolean by lazy {
        try {
            System.loadLibrary("hy_mt_jni")
            true
        } catch (_: UnsatisfiedLinkError) {
            false
        }
    }

    fun isAvailable(): Boolean = isNativeLoaded

    fun translate(modelPath: String, prompt: String, maxNewTokens: Int): String? {
        if (!isNativeLoaded) return null
        return try {
            val raw = nativeTranslate(modelPath, prompt, maxNewTokens)
            raw.takeIf { it.isNotBlank() }
        } catch (_: Throwable) {
            null
        }
    }

    fun release() {
        if (isNativeLoaded) {
            runCatching { nativeRelease() }
        }
    }

    private external fun nativeTranslate(modelPath: String, prompt: String, maxNewTokens: Int): String
    private external fun nativeRelease()
}
