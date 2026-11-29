package com.aetnox.cooking.domain.translation

import android.content.Context
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import kotlinx.coroutines.tasks.await

object TranslationManager {
    suspend fun isModelDownloaded(langCode: String): Boolean {
        if (langCode.isBlank()) return true
        val modelManager = RemoteModelManager.getInstance()
        val model = TranslateRemoteModel.Builder(langCode).build()
        return try {
            modelManager.isModelDownloaded(model).await()
        } catch (e: Exception) {
            false
        }
    }

    suspend fun downloadModel(langCode: String): Boolean {
        if (langCode.isBlank()) return true
        val modelManager = RemoteModelManager.getInstance()
        val model = TranslateRemoteModel.Builder(langCode).build()

        return try {
            if (modelManager.isModelDownloaded(model).await()) return true

            val conditions = DownloadConditions.Builder()
                .build()

            modelManager.download(model, conditions).await()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun deleteModel(langCode: String): Boolean {
        if (langCode == TranslateLanguage.ENGLISH || langCode.isBlank()) return true
        val modelManager = RemoteModelManager.getInstance()
        val model = TranslateRemoteModel.Builder(langCode).build()
        return try {
            modelManager.deleteDownloadedModel(model).await()
            true
        } catch (e: Exception) {
            false
        }
    }
}
