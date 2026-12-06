package com.aetnox.cooking.domain.translation

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.aetnox.cooking.MainActivity
import com.aetnox.cooking.R
import com.aetnox.cooking.ui.util.AppLogger
import com.aetnox.cooking.ui.util.AppLocaleManager
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Фоновый WorkManager-воркер для надёжной загрузки и докачки локальной ИИ-модели HY-MT (GGUF).
 * Работает как ForegroundService (dataSync), переживает закрытие экранов и сворачивание приложения.
 */
class HyModelDownloadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    private val notificationManager =
        appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    override suspend fun doWork(): Result = coroutineScope {
        ensureChannel()
        val config = HyTranslationModelManager.getModelConfig(applicationContext)
        val totalBytes = config.sizeBytes.takeIf { it > 0L }
            ?: HyTranslationModelManager.DEFAULT_MODEL_CONFIG.sizeBytes

        runCatching {
            setForeground(
                createForegroundInfo(
                    progressPercent = 0,
                    downloadedBytes = HyTranslationModelManager.getPartialDownloadSize(applicationContext),
                    totalBytes = totalBytes,
                    verifying = false
                )
            )
        }

        var lastNotifiedAt = 0L
        val observerJob = launch {
            HyTranslationModelManager.downloadState.collectLatest { state ->
                val now = System.currentTimeMillis()
                when (state) {
                    is HyModelDownloadState.Downloading -> {
                        if (now - lastNotifiedAt >= 650L || state.progress >= 0.99f) {
                            lastNotifiedAt = now
                            runCatching {
                                setForeground(
                                    createForegroundInfo(
                                        progressPercent = (state.progress * 100).toInt().coerceIn(0, 100),
                                        downloadedBytes = state.downloadedBytes,
                                        totalBytes = state.totalBytes,
                                        verifying = false
                                    )
                                )
                            }
                        }
                    }

                    is HyModelDownloadState.Verifying -> {
                        runCatching {
                            setForeground(
                                createForegroundInfo(
                                    progressPercent = 100,
                                    downloadedBytes = totalBytes,
                                    totalBytes = totalBytes,
                                    verifying = true
                                )
                            )
                        }
                    }

                    else -> Unit
                }
            }
        }

        val success = try {
            HyTranslationModelManager.downloadModel(
                context = applicationContext,
                configUrl = config.downloadUrl,
                expectedSha256 = config.sha256,
                expectedSizeBytes = config.sizeBytes
            )
        } finally {
            observerJob.cancel()
        }

        if (success) {
            postCompletionNotification(success = true, errorMessage = null)
            return@coroutineScope Result.success()
        }

        val errState = HyTranslationModelManager.downloadState.value as? HyModelDownloadState.Error
        val isShaError = errState?.message?.contains("SHA-256", ignoreCase = true) == true
        if (!isShaError && runAttemptCount < 3) {
            AppLogger.w("HyMtDownload", "WorkManager scheduling retry (attempt=${runAttemptCount + 1})")
            return@coroutineScope Result.retry()
        }

        postCompletionNotification(success = false, errorMessage = errState?.message)
        Result.failure()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                AppLocaleManager.tr("Загрузка ИИ-модели", "AI Model Download"),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = AppLocaleManager.tr(
                    "Фоновая загрузка локальной модели перевода",
                    "Background download of the local translation model"
                )
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createOpenAppIntent(): PendingIntent {
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            applicationContext,
            1041,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createForegroundInfo(
        progressPercent: Int,
        downloadedBytes: Long,
        totalBytes: Long,
        verifying: Boolean
    ): ForegroundInfo {
        val cancelIntent = WorkManager.getInstance(applicationContext).createCancelPendingIntent(id)
        val title = if (verifying) {
            AppLocaleManager.tr("Проверка ИИ-модели…", "Verifying AI model…")
        } else {
            AppLocaleManager.tr("Загрузка ИИ-модели HY-MT", "Downloading HY-MT AI model")
        }
        val downloadedMb = (downloadedBytes / (1024.0 * 1024.0)).toInt()
        val totalMb = (totalBytes / (1024.0 * 1024.0)).toInt().coerceAtLeast(1)
        val text = if (verifying) {
            AppLocaleManager.tr("Проверка целостности SHA-256", "Checking SHA-256 integrity")
        } else {
            "$downloadedMb / $totalMb ${AppLocaleManager.tr("МБ", "MB")} • $progressPercent%"
        }

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(createOpenAppIntent())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, progressPercent, verifying)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                AppLocaleManager.tr("Отменить", "Cancel"),
                cancelIntent
            )
            .build()

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(NOTIFICATION_ID, notification)
        }
    }

    private fun postCompletionNotification(success: Boolean, errorMessage: String?) {
        val title = if (success) {
            AppLocaleManager.tr("ИИ-модель HY-MT скачана", "HY-MT AI model downloaded")
        } else {
            AppLocaleManager.tr("Не удалось скачать ИИ-модель", "AI model download failed")
        }
        val text = if (success) {
            AppLocaleManager.tr("Локальный ИИ-перевод готов к работе", "Local AI translation is ready")
        } else {
            errorMessage ?: AppLocaleManager.tr("Нажмите, чтобы повторить загрузку", "Tap to retry download")
        }
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(createOpenAppIntent())
            .setAutoCancel(true)
            .build()
        runCatching {
            notificationManager.notify(RESULT_NOTIFICATION_ID, notification)
        }
    }

    companion object {
        private const val CHANNEL_ID = "hy_model_download"
        private const val NOTIFICATION_ID = 4101
        private const val RESULT_NOTIFICATION_ID = 4102
    }
}
