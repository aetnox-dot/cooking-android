package com.aetnox.cooking.data.local

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

object TagTranslationCache {
    private const val FILE_NAME = "tag_translations.json"

    // en_tag_lowercase -> { "ru": "ru_tag", "es": "es_tag" }
    private var cache: MutableMap<String, MutableMap<String, String>> = mutableMapOf()
    private var isLoaded = false
    private val lock = Any()

    suspend fun load(context: Context) = withContext(Dispatchers.IO) {
        synchronized(lock) {
            if (isLoaded) return@synchronized
            val file = File(context.filesDir, FILE_NAME)
            if (file.exists()) {
                try {
                    val jsonStr = file.readText()
                    cache = Json.decodeFromString(jsonStr)
                } catch (e: Exception) {
                    e.printStackTrace()
                    cache = mutableMapOf()
                }
            }
            isLoaded = true
        }
    }

    suspend fun save(context: Context) = withContext(Dispatchers.IO) {
        synchronized(lock) {
            try {
                val file = File(context.filesDir, FILE_NAME)
                val jsonStr = Json.encodeToString(cache)
                file.writeText(jsonStr)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun getTranslation(enTag: String, targetLang: String): String? {
        synchronized(lock) {
            return cache[enTag.lowercase()]?.get(targetLang)
        }
    }

    fun getTranslationToEn(targetTag: String, sourceLang: String): String? {
        synchronized(lock) {
            for ((enTag, translations) in cache) {
                if (translations[sourceLang]?.lowercase() == targetTag.lowercase()) {
                    return enTag
                }
            }
            return null
        }
    }

    suspend fun addTranslation(context: Context, enTag: String, targetLang: String, translatedTag: String) {
        synchronized(lock) {
            val enLower = enTag.lowercase()
            val map = cache[enLower] ?: mutableMapOf()
            map[targetLang] = translatedTag
            cache[enLower] = map
        }
        save(context)
    }
}
