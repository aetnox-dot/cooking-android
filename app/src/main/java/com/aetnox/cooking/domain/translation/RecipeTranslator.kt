package com.aetnox.cooking.domain.translation

import android.content.Context
import com.aetnox.cooking.data.local.TagTranslationCache
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.tasks.await

object RecipeTranslator {

    private val atRegex = Regex("""@\[(.*?)\]""")
    private val hashRegex = Regex("""#\[(.*?)\]""")
    private val ingGroupRegex = Regex("""^(.*?)\s*\((.*?)\)$""")

    suspend fun identifyLanguage(text: String): String? {
        val languageIdentifier = LanguageIdentification.getClient()
        return try {
            val lang = languageIdentifier.identifyLanguage(text).await()
            if (lang == "und") null else lang
        } catch (e: Exception) {
            null
        }
    }

    suspend fun translateText(text: String, sourceLang: String, targetLang: String): String {
        if (text.isBlank()) return text
        if (sourceLang == targetLang) return text

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(sourceLang)
            .setTargetLanguage(targetLang)
            .build()

        val translator = Translation.getClient(options)

        return try {
            translator.downloadModelIfNeeded().await()
            translator.translate(text).await()
        } catch (e: Exception) {
            e.printStackTrace()
            text // fallback
        } finally {
            translator.close()
        }
    }

    suspend fun translateStep(stepText: String, sourceLang: String, targetLang: String): String {
        if (stepText.isBlank() || sourceLang == targetLang) return stepText

        val atMatches = atRegex.findAll(stepText).toList()
        val hashMatch = hashRegex.find(stepText)

        var maskedText = stepText
        
        // 1. Process Timer
        var translatedTimer = ""
        var timerWasAtEnd = false
        var timerRelativePos = 1.0f
        
        if (hashMatch != null) {
            val inner = hashMatch.groupValues[1]
            translatedTimer = "#[${translateTimerMarker(inner, sourceLang, targetLang)}]"
            
            val textBefore = stepText.substring(0, hashMatch.range.first)
            val textAfter = stepText.substring(hashMatch.range.last + 1)
            
            timerWasAtEnd = textAfter.isBlank()
            
            if (!timerWasAtEnd) {
                val wordsBefore = textBefore.trim().split("\\s+".toRegex()).size
                val totalWords = stepText.replace(hashMatch.value, "").trim().split("\\s+".toRegex()).size
                timerRelativePos = if (totalWords > 0) wordsBefore.toFloat() / totalWords else 0f
            }
            
            maskedText = maskedText.replace(hashMatch.value, "")
        }

        // 2. Process Ingredients
        val atReplacements = mutableListOf<String>()
        atMatches.forEach { match ->
            val inner = match.groupValues[1]
            val translatedInner = translateIngredientMarker(inner, sourceLang, targetLang)
            atReplacements.add("@[${translatedInner}]")
            
            val groupMatch = ingGroupRegex.find(inner)
            val oldName = if (groupMatch != null) groupMatch.groupValues[1].trim() else inner.trim()
            maskedText = maskedText.replaceFirst(match.value, "[$oldName]")
        }

        // 3. Translate
        var translatedText = translateText(maskedText.replace("  ", " ").trim(), sourceLang, targetLang)

        // 4. Restore Ingredients
        val bracketRegex = Regex("""\[(.*?)\]""")
        val bracketMatches = bracketRegex.findAll(translatedText).toList()
        
        if (bracketMatches.size == atReplacements.size) {
            bracketMatches.forEachIndexed { index, match ->
                translatedText = translatedText.replaceFirst(match.value, atReplacements[index])
            }
        } else {
            var temp = translatedText
            bracketMatches.forEachIndexed { index, match ->
                if (index < atReplacements.size) {
                    temp = temp.replaceFirst(match.value, atReplacements[index])
                } else {
                    temp = temp.replaceFirst(match.value, "")
                }
            }
            if (atReplacements.size > bracketMatches.size) {
                for (i in bracketMatches.size until atReplacements.size) {
                    temp += " " + atReplacements[i]
                }
            }
            translatedText = temp
        }

        // 5. Restore Timer
        if (hashMatch != null) {
            if (timerWasAtEnd) {
                translatedText = "$translatedText $translatedTimer".trim()
            } else {
                val words = translatedText.split("\\s+".toRegex()).toMutableList()
                val insertIndex = (words.size * timerRelativePos).toInt().coerceIn(0, words.size)
                words.add(insertIndex, translatedTimer)
                translatedText = words.joinToString(" ")
            }
        }

        return translatedText
    }

    private suspend fun translateIngredientMarker(inner: String, sourceLang: String, targetLang: String): String {
        val groupMatch = ingGroupRegex.find(inner)
        return if (groupMatch != null) {
            val ingName = groupMatch.groupValues[1]
            val groupName = groupMatch.groupValues[2]
            val transIng = translateText(ingName.trim(), sourceLang, targetLang)
            val transGroup = translateText(groupName.trim(), sourceLang, targetLang)
            "$transIng ($transGroup)"
        } else {
            translateText(inner.trim(), sourceLang, targetLang)
        }
    }

    private suspend fun translateTimerMarker(inner: String, sourceLang: String, targetLang: String): String {
        // inner format: 18min|При 180°C/20min|при 200°C
        val phases = inner.split("/")
        val translatedPhases = phases.map { phase ->
            if (phase.contains("|")) {
                val parts = phase.split("|", limit = 2)
                val timePart = parts[0] // Don't translate
                val namePart = parts[1] // Translate
                val transName = translateText(namePart.trim(), sourceLang, targetLang)
                "$timePart|$transName"
            } else {
                phase // Just time, no name, no translation needed
            }
        }
        return translatedPhases.joinToString("/")
    }

    suspend fun translateTag(context: Context, tag: String, sourceLang: String, targetLang: String): String {
        if (tag.isBlank() || sourceLang == targetLang) return tag

        TagTranslationCache.load(context)

        // If we're translating to EN, check cache reverse
        if (targetLang == TranslateLanguage.ENGLISH) {
            val cachedEn = TagTranslationCache.getTranslationToEn(tag, sourceLang)
            if (cachedEn != null) return cachedEn
        } else if (sourceLang == TranslateLanguage.ENGLISH) {
            // If we're translating from EN, check cache direct
            val cachedTarget = TagTranslationCache.getTranslation(tag, targetLang)
            if (cachedTarget != null) return cachedTarget
        }

        val translated = translateText(tag, sourceLang, targetLang).lowercase().trim()

        // Save to cache
        if (targetLang == TranslateLanguage.ENGLISH) {
            TagTranslationCache.addTranslation(context, translated, sourceLang, tag.lowercase().trim())
        } else if (sourceLang == TranslateLanguage.ENGLISH) {
            TagTranslationCache.addTranslation(context, tag.lowercase().trim(), targetLang, translated)
        }

        return translated
    }
}
