package com.aetnox.cooking.domain.translation

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import kotlinx.coroutines.tasks.await
import java.util.Locale

sealed class UploadLangStatus {
    object AllGood : UploadLangStatus()
    data class NeedsEnModel(val detectedLang: String) : UploadLangStatus()
}

object MlKitLanguageManager {

    private val modelManager by lazy { RemoteModelManager.getInstance() }

    suspend fun getDownloadedModels(): List<TranslateRemoteModel> {
        return try {
            val models = modelManager.getDownloadedModels(TranslateRemoteModel::class.java).await()
            models.filter { it.language != TranslateLanguage.ENGLISH }
                .sortedBy { getLanguageDisplayName(it.language) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun isModelDownloaded(langCode: String): Boolean {
        if (langCode == TranslateLanguage.ENGLISH) return true
        val model = TranslateRemoteModel.Builder(langCode).build()
        return try {
            modelManager.isModelDownloaded(model).await()
        } catch (e: Exception) {
            false
        }
    }

    suspend fun downloadModel(langCode: String): Result<Unit> {
        if (langCode == TranslateLanguage.ENGLISH) return Result.success(Unit)
        val model = TranslateRemoteModel.Builder(langCode).build()
        val conditions = DownloadConditions.Builder().build()
        return try {
            modelManager.download(model, conditions).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteModel(langCode: String): Result<Unit> {
        if (langCode == TranslateLanguage.ENGLISH) return Result.success(Unit)
        val model = TranslateRemoteModel.Builder(langCode).build()
        return try {
            modelManager.deleteDownloadedModel(model).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getAllSupportedLanguages(): List<String> {
        return TranslateLanguage.getAllLanguages()
            .sortedBy { getLanguageDisplayName(it) }
    }

    fun getLanguageDisplayName(langCode: String, isEnglish: Boolean = false): String {
        if (langCode == "system" || langCode.isEmpty()) {
            return if (isEnglish) "System (default)" else "Системный (по умолчанию)"
        }
        val locale = Locale.forLanguageTag(langCode)
        val display = if (isEnglish) {
            locale.getDisplayLanguage(Locale.ENGLISH)
        } else {
            locale.getDisplayLanguage(Locale.forLanguageTag("ru"))
        }
        return display.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
    }

    suspend fun checkRecipeUploadLanguageReady(
        context: android.content.Context,
        title: String,
        tags: List<String>,
        ingredientNames: List<String>
    ): UploadLangStatus {
        val nonEnglish = (listOf(title) + tags + ingredientNames)
            .filter { RecipeTranslator.hasNonEnglishLetters(it) }
        if (nonEnglish.isEmpty()) return UploadLangStatus.AllGood
        val useHyMt = HyTranslationModelManager.getEngineMode(context) == TranslationEngineMode.QUALITY_HY_MT &&
            HyTranslationModelManager.isModelDownloaded(context)
        if (useHyMt) return UploadLangStatus.AllGood
        return checkUploadLanguageReady(nonEnglish.joinToString(" ").take(500))
    }

    /**
     * Checks if the text requires translating to EN for upload and whether the required ML Kit EN model is downloaded.
     */
    suspend fun checkUploadLanguageReady(text: String): UploadLangStatus {
        val lang = RecipeTranslator.identifyLanguage(text) ?: return UploadLangStatus.AllGood
        if (lang == TranslateLanguage.ENGLISH) {
            return UploadLangStatus.AllGood
        }
        // Need to translate from `lang` to EN, check if `lang` model or EN model is downloaded
        val isLangDownloaded = isModelDownloaded(lang)
        val isEnDownloaded = isModelDownloaded(TranslateLanguage.ENGLISH)
        if (!isLangDownloaded || !isEnDownloaded) {
            return UploadLangStatus.NeedsEnModel(lang)
        }
        return UploadLangStatus.AllGood
    }
}
