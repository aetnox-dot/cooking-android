package com.aetnox.cooking.ui.util

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.aetnox.cooking.R

/**
 * Foreground-сервис для удержания процесса в активном состоянии, пока идёт хотя бы один таймер готовки.
 * Предотвращает заморозку корутин системой (Cached App Freezer / Doze) при свёрнутом приложении.
 */
class TimerForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        isServiceRunning = true
        val appCtx = applicationContext
        ActiveCookingManager.ensureInitializedSync(appCtx)

        val runningEntry = findFirstRunningTimer()
        if (runningEntry == null) {
            // Если сервис запущен через startForegroundService(), Android требует вызвать startForeground
            // до stopSelf(), иначе бросит ForegroundServiceDidNotStartInTimeException.
            val fallbackNotif = NotificationCompat.Builder(appCtx, TimerNotificationManager.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(AppLocaleManager.tr("Таймер готовки", "Cooking timer"))
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build()
            TimerNotificationManager.createNotificationChannel(appCtx)
            startForegroundCompat(FALLBACK_NOTIFICATION_ID, fallbackNotif)
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val (session, timer) = runningEntry
        val notificationId = TimerNotificationManager.notificationId(session.recipeId, timer.stepNumber)
        val notification = TimerNotificationManager.buildOngoingTimerNotification(
            context = appCtx,
            recipeId = session.recipeId,
            recipeTitle = session.recipeTitle,
            stepNumber = timer.stepNumber,
            secondsRemaining = timer.secondsRemaining,
            timerLabel = timer.label,
            timer = timer.toRecipeTimer(),
            currentPhaseIndex = timer.currentPhaseIndex,
            temperature = timer.heatInfo(),
            isPaused = false
        )

        startForegroundCompat(notificationId, notification)
        return START_STICKY
    }

    override fun onDestroy() {
        isServiceRunning = false
        super.onDestroy()
    }

    private fun startForegroundCompat(notificationId: Int, notification: android.app.Notification) {
        val foregroundType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, notificationId, notification, foregroundType)
    }

    private fun findFirstRunningTimer(): Pair<ActiveCookingSession, ActiveTimerData>? {
        for (session in ActiveCookingManager.activeSessionsMap.value.values) {
            val running = session.activeTimers.values.firstOrNull {
                it.isRunning && !it.isFinished && it.secondsRemaining > 0
            }
            if (running != null) return session to running
        }
        return null
    }

    companion object {
        private const val FALLBACK_NOTIFICATION_ID = 900_001

        @Volatile
        private var isServiceRunning: Boolean = false

        /**
         * Синхронизирует состояние foreground-сервиса с текущими таймерами:
         * запускает при наличии хотя бы одного работающего таймера или останавливает, если все остановлены.
         */
        fun sync(context: Context) {
            val appCtx = context.applicationContext
            val hasRunningTimers = ActiveCookingManager.activeSessionsMap.value.values.any { session ->
                session.activeTimers.values.any { it.isRunning && !it.isFinished && it.secondsRemaining > 0 }
            }
            val serviceIntent = Intent(appCtx, TimerForegroundService::class.java)
            if (hasRunningTimers) {
                runCatching {
                    ContextCompat.startForegroundService(appCtx, serviceIntent)
                }.onFailure { err ->
                    AppLogger.e("TIMER", "Failed to start TimerForegroundService", err)
                }
            } else if (isServiceRunning) {
                runCatching {
                    appCtx.stopService(serviceIntent)
                }
            }
        }
    }
}
