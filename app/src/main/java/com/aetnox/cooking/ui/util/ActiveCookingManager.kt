package com.aetnox.cooking.ui.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.runtime.mutableStateOf
import com.aetnox.cooking.data.remote.BackendClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer

@Serializable
data class ActiveTimerData(
    val stepNumber: Int,
    val totalSeconds: Int,
    val secondsRemaining: Int,
    val isRunning: Boolean = false,
    val isFinished: Boolean = false,
    val label: String = "",
    // Многофазовый таймер (шеф-формат #[...]): длительности и имена фаз
    val phaseMinutes: List<Int> = emptyList(),
    val phaseNames: List<String> = emptyList(),
    // Режим нагрева / температура из шеф-карточки
    val heatingType: String = "",
    val temperature: String = "",
    // Epoch-мс последнего сохранённого тика; позволяет учесть реальное время,
    // прошедшее пока приложение было убито системой
    val lastTickEpochMs: Long = 0L,
    // Целевое время завершения (System.currentTimeMillis() + remaining*1000);
    // гарантирует точный отсчёт независимо от задержек корутины в фоне
    val endEpochMs: Long = 0L
) {
    /** Индекс текущей фазы по прошедшему времени (для многофазовых таймеров). */
    val currentPhaseIndex: Int
        get() {
            if (phaseMinutes.size < 2) return 0
            val elapsed = (totalSeconds - secondsRemaining).coerceAtLeast(0)
            var acc = 0
            var idx = 0
            phaseMinutes.forEachIndexed { i, minutes ->
                val durationSec = minutes * 60
                if (i < phaseMinutes.lastIndex && elapsed >= acc + durationSec) {
                    acc += durationSec
                    idx = i + 1
                }
            }
            return idx
        }

    /** Собирает RecipeTimer из сохранённых фаз, либо null для простых таймеров. */
    fun toRecipeTimer(): com.aetnox.cooking.domain.timer.RecipeTimer? {
        if (phaseMinutes.isEmpty()) return null
        val phases = phaseMinutes.mapIndexed { i, minutes ->
            com.aetnox.cooking.domain.timer.TimerPhase(
                timeMinutes = minutes,
                name = phaseNames.getOrNull(i)?.ifBlank { null }
            )
        }
        return com.aetnox.cooking.domain.timer.RecipeTimer(phases)
    }

    /** Строка режима нагрева/температуры для уведомления. */
    fun heatInfo(): String? {
        val combined = listOf(heatingType, temperature).filter { it.isNotBlank() }.joinToString(" • ")
        return combined.ifBlank { null }
    }
}

@Serializable
data class ActiveCookingSession(
    val recipeId: Long,
    val recipeTitle: String,
    val activeStepIndex: Int,
    val totalSteps: Int,
    val checkedIngredients: Set<Long> = emptySet(),
    val stepCheckedTokens: Set<String> = emptySet(),
    val currentServings: Double = 4.0,
    val lastUpdatedTimestamp: Long = 0L,
    val activeTimers: Map<Int, ActiveTimerData> = emptyMap()
)

object ActiveCookingManager {
    private const val PREFS_NAME = "active_cooking_prefs"
    private const val KEY_ACTIVE_SESSIONS_MAP = "active_sessions_map_json"
    private const val KEY_ACTIVE_SESSION_LEGACY = "active_session_json"

    val activeSessionsMap = mutableStateOf<Map<Long, ActiveCookingSession>>(emptyMap())

    val activeSession get() = activeSessionsMap.value.values.maxByOrNull { it.lastUpdatedTimestamp }

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val timerJobs = mutableMapOf<String, Job>() // key = "${recipeId}_${stepNumber}"
    @Volatile
    private var appContext: Context? = null
    @Volatile
    private var isInitialized: Boolean = false
    private val initLock = Any()
    private val persistence = kotlinx.coroutines.channels.Channel<Pair<Context, Map<Long, ActiveCookingSession>>>(
        kotlinx.coroutines.channels.Channel.CONFLATED
    )
    init {
        scope.launch(Dispatchers.IO) {
            for ((context, sessions) in persistence) {
                try {
                    writeSessionsMap(context, sessions)
                } catch (error: Exception) {
                    android.util.Log.e("ActiveCooking", "Failed to persist cooking sessions", error)
                }
            }
        }
    }

    fun init(context: Context) {
        if (isInitialized) return
        val appCtx = context.applicationContext
        appContext = appCtx

        scope.launch(Dispatchers.IO) {
            TimerNotificationManager.createNotificationChannel(appCtx)
            val loadedMap = readSessionsMapFromPrefs(appCtx)
            if (loadedMap.isEmpty()) {
                synchronized(initLock) { isInitialized = true }
                return@launch
            }

            kotlinx.coroutines.withContext(Dispatchers.Main) {
                applyLoadedSessions(appCtx, loadedMap)
            }
        }
    }

    /**
     * Синхронная инициализация для точек входа без Activity (Service / BroadcastReceiver).
     * Если данные уже загружены — мгновенно возвращается.
     */
    fun ensureInitializedSync(context: Context) {
        val appCtx = context.applicationContext
        appContext = appCtx
        if (isInitialized) return
        TimerNotificationManager.createNotificationChannel(appCtx)
        val loadedMap = readSessionsMapFromPrefs(appCtx)
        applyLoadedSessions(appCtx, loadedMap)
    }

    private fun readSessionsMapFromPrefs(appCtx: Context): Map<Long, ActiveCookingSession> {
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val mapJson = prefs.getString(KEY_ACTIVE_SESSIONS_MAP, null)

        return if (!mapJson.isNullOrBlank() && mapJson != "{}") {
            runCatching {
                val mapSerializer = MapSerializer(Long.serializer(), ActiveCookingSession.serializer())
                BackendClient.json.decodeFromString(mapSerializer, mapJson)
            }.getOrDefault(emptyMap())
        } else {
            val legacyJson = prefs.getString(KEY_ACTIVE_SESSION_LEGACY, null)
            val legacySess = legacyJson?.takeIf { it.isNotBlank() }?.let {
                runCatching { BackendClient.json.decodeFromString(ActiveCookingSession.serializer(), it) }.getOrNull()
            }
            if (legacySess != null) mapOf(legacySess.recipeId to legacySess) else emptyMap()
        }
    }

    private fun applyLoadedSessions(appCtx: Context, loadedMap: Map<Long, ActiveCookingSession>) {
        synchronized(initLock) {
            if (isInitialized) return
            isInitialized = true
        }
        if (loadedMap.isEmpty()) return

        val nowMs = System.currentTimeMillis()
        val expiredWhileAway = mutableListOf<Triple<Long, Int, ActiveTimerData>>() // recipeId, step, timer
        val correctedMap = loadedMap.mapValues { (_, session) ->
            val correctedTimers = session.activeTimers.mapValues { (_, timer) ->
                if (timer.isRunning) {
                    val targetEndMs = when {
                        timer.endEpochMs > 0L -> timer.endEpochMs
                        timer.lastTickEpochMs > 0L -> timer.lastTickEpochMs + timer.secondsRemaining * 1000L
                        else -> nowMs + timer.secondsRemaining * 1000L
                    }
                    val rem = computeRemainingSeconds(targetEndMs, nowMs)
                    if (rem <= 0) {
                        expiredWhileAway.add(Triple(session.recipeId, timer.stepNumber, timer))
                        timer.copy(secondsRemaining = 0, isRunning = false, isFinished = true, lastTickEpochMs = 0L, endEpochMs = 0L)
                    } else {
                        timer.copy(secondsRemaining = rem, lastTickEpochMs = nowMs, endEpochMs = targetEndMs)
                    }
                } else timer
            }
            session.copy(activeTimers = correctedTimers)
        }

        // Уведомляем о таймерах, которые истекли, пока приложение не работало
        expiredWhileAway.forEach { (expRecipeId, expStep, expTimer) ->
            val title = correctedMap[expRecipeId]?.recipeTitle ?: AppLocaleManager.tr("Рецепт", "Recipe")
            cancelTimerAlarm(appCtx, expRecipeId, expStep)
            TimerNotificationManager.sendTimerCompletionNotification(
                appCtx,
                expRecipeId,
                title,
                expStep,
                expTimer.label,
                timer = expTimer.toRecipeTimer(),
                currentPhaseIndex = expTimer.currentPhaseIndex,
                temperature = expTimer.heatInfo()
            )
        }

        // При перезапуске приложения сессии без запущенных таймеров не сохраняются,
        // чтобы плашка «Продолжить готовку» автоматически снималась при холодном старте
        val activeSessionsWithRunningTimers = correctedMap.filterValues { session ->
            session.activeTimers.values.any { t -> t.isRunning && t.secondsRemaining > 0 }
        }

        activeSessionsMap.value = activeSessionsWithRunningTimers
        if (activeSessionsWithRunningTimers != loadedMap) {
            persistSessionsMap(appCtx, activeSessionsWithRunningTimers)
        }

        // Resume active running timers across sessions
        activeSessionsWithRunningTimers.values.forEach { session ->
            session.activeTimers.forEach { (stepNum, timer) ->
                if (timer.isRunning && timer.secondsRemaining > 0) {
                    if (timer.endEpochMs > 0L) {
                        scheduleTimerAlarm(appCtx, session.recipeId, stepNum, timer.endEpochMs)
                    }
                    launchTimerJob(session.recipeId, stepNum)
                }
            }
        }
        TimerForegroundService.sync(appCtx)
    }

    private fun computeRemainingSeconds(endEpochMs: Long, nowMs: Long = System.currentTimeMillis()): Int {
        val diff = endEpochMs - nowMs
        if (diff <= 0L) return 0
        return ((diff + 999L) / 1000L).toInt()
    }

    fun getSessionForRecipe(recipeId: Long): ActiveCookingSession? {
        return activeSessionsMap.value[recipeId]
    }

    fun saveProgress(
        context: Context,
        recipeId: Long,
        recipeTitle: String,
        activeStepIndex: Int,
        totalSteps: Int,
        checkedIngredients: Set<Long>,
        stepCheckedTokens: Set<String>,
        currentServings: Double
    ) {
        appContext = context.applicationContext
        val currentSessions = activeSessionsMap.value.toMutableMap()
        val existingSess = currentSessions[recipeId]
        val currentTimers = existingSess?.activeTimers ?: emptyMap()

        val updatedSession = ActiveCookingSession(
            recipeId = recipeId,
            recipeTitle = recipeTitle,
            activeStepIndex = activeStepIndex,
            totalSteps = totalSteps,
            checkedIngredients = checkedIngredients,
            stepCheckedTokens = stepCheckedTokens,
            currentServings = currentServings,
            lastUpdatedTimestamp = System.currentTimeMillis(),
            activeTimers = currentTimers
        )

        currentSessions[recipeId] = updatedSession
        persistSessionsMap(context, currentSessions)
        AppLogger.d("COOK", "Saved cooking session progress for recipe '$recipeTitle' (id=$recipeId, step=$activeStepIndex)")
    }

    fun startOrPauseTimer(
        context: Context,
        recipeId: Long,
        stepNumber: Int,
        durationSeconds: Int,
        label: String = "",
        phases: List<com.aetnox.cooking.domain.timer.TimerPhase>? = null,
        heatingType: String? = null,
        temperature: String? = null
    ) {
        appContext = context.applicationContext
        val currentSessions = activeSessionsMap.value.toMutableMap()
        val currentSess = currentSessions[recipeId] ?: return
        val currentTimers = currentSess.activeTimers.toMutableMap()

        val timer = currentTimers[stepNumber] ?: ActiveTimerData(
            stepNumber = stepNumber,
            totalSeconds = durationSeconds,
            secondsRemaining = durationSeconds,
            label = label,
            phaseMinutes = phases?.map { it.timeMinutes }.orEmpty(),
            phaseNames = phases?.map { it.name.orEmpty() }.orEmpty(),
            heatingType = heatingType.orEmpty(),
            temperature = temperature.orEmpty()
        )

        val jobKey = "${recipeId}_$stepNumber"

        if (timer.isRunning) {
            timerJobs[jobKey]?.cancel()
            cancelTimerAlarm(context, recipeId, stepNumber)
            val nowMs = System.currentTimeMillis()
            val exactRem = if (timer.endEpochMs > 0L) {
                computeRemainingSeconds(timer.endEpochMs, nowMs)
            } else {
                timer.secondsRemaining
            }
            val pausedTimer = timer.copy(
                secondsRemaining = exactRem,
                isRunning = false,
                lastTickEpochMs = 0L,
                endEpochMs = 0L
            )
            currentTimers[stepNumber] = pausedTimer
            currentSessions[recipeId] = currentSess.copy(activeTimers = currentTimers)
            persistSessionsMap(context, currentSessions)
            TimerForegroundService.sync(context)
            // Оставляем постоянное уведомление с кнопкой «Продолжить» вместо скрытия
            TimerNotificationManager.showOngoingTimerNotification(
                context,
                recipeId,
                currentSess.recipeTitle,
                stepNumber,
                pausedTimer.secondsRemaining,
                pausedTimer.label,
                timer = pausedTimer.toRecipeTimer(),
                currentPhaseIndex = pausedTimer.currentPhaseIndex,
                temperature = pausedTimer.heatInfo(),
                isPaused = true
            )
            AppLogger.d("TIMER", "Timer paused for recipeId=$recipeId, step=$stepNumber")
        } else {
            // Рестарт завершённого таймера — с НОВОЙ длительностью (durationSeconds),
            // а не со старым timer.totalSeconds: иначе рестарт после смены длительности
            // таймера запустит его на прежнее время.
            val nextSecs = if (timer.isFinished || timer.secondsRemaining <= 0) durationSeconds else timer.secondsRemaining
            val nowMs = System.currentTimeMillis()
            val targetEndMs = nowMs + nextSecs * 1000L
            currentTimers[stepNumber] = timer.copy(
                totalSeconds = durationSeconds,
                secondsRemaining = nextSecs,
                isRunning = true,
                isFinished = false,
                label = label,
                phaseMinutes = if (phases != null) phases.map { it.timeMinutes } else timer.phaseMinutes,
                phaseNames = if (phases != null) phases.map { it.name.orEmpty() } else timer.phaseNames,
                heatingType = heatingType ?: timer.heatingType,
                temperature = temperature ?: timer.temperature,
                lastTickEpochMs = nowMs,
                endEpochMs = targetEndMs
            )
            currentSessions[recipeId] = currentSess.copy(activeTimers = currentTimers)
            persistSessionsMap(context, currentSessions)
            scheduleTimerAlarm(context, recipeId, stepNumber, targetEndMs)
            launchTimerJob(recipeId, stepNumber)
            TimerForegroundService.sync(context)
            AppLogger.d("TIMER", "Timer started for recipeId=$recipeId, step=$stepNumber, duration=${durationSeconds}s")
        }
    }

    /** Переключает состояние запущен/пауза без изменения длительности (кнопка в уведомлении). */
    fun toggleTimerState(context: Context, recipeId: Long, stepNumber: Int) {
        ensureInitializedSync(context)
        val currentSessions = activeSessionsMap.value.toMutableMap()
        val currentSess = currentSessions[recipeId] ?: return
        val currentTimers = currentSess.activeTimers.toMutableMap()
        val timer = currentTimers[stepNumber] ?: return
        val jobKey = "${recipeId}_$stepNumber"

        if (timer.isRunning) {
            timerJobs[jobKey]?.cancel()
            cancelTimerAlarm(context, recipeId, stepNumber)
            val nowMs = System.currentTimeMillis()
            val exactRem = if (timer.endEpochMs > 0L) {
                computeRemainingSeconds(timer.endEpochMs, nowMs)
            } else {
                timer.secondsRemaining
            }
            val pausedTimer = timer.copy(
                secondsRemaining = exactRem,
                isRunning = false,
                lastTickEpochMs = 0L,
                endEpochMs = 0L
            )
            currentTimers[stepNumber] = pausedTimer
            currentSessions[recipeId] = currentSess.copy(activeTimers = currentTimers)
            persistSessionsMap(context, currentSessions)
            TimerForegroundService.sync(context)
            TimerNotificationManager.showOngoingTimerNotification(
                context,
                recipeId,
                currentSess.recipeTitle,
                stepNumber,
                pausedTimer.secondsRemaining,
                pausedTimer.label,
                timer = pausedTimer.toRecipeTimer(),
                currentPhaseIndex = pausedTimer.currentPhaseIndex,
                temperature = pausedTimer.heatInfo(),
                isPaused = true
            )
            AppLogger.d("TIMER", "Timer paused via notification for recipeId=$recipeId, step=$stepNumber")
        } else {
            val nextSecs = if (timer.isFinished || timer.secondsRemaining <= 0) timer.totalSeconds else timer.secondsRemaining
            val nowMs = System.currentTimeMillis()
            val targetEndMs = nowMs + nextSecs * 1000L
            val resumedTimer = timer.copy(
                isRunning = true,
                isFinished = false,
                secondsRemaining = nextSecs,
                lastTickEpochMs = nowMs,
                endEpochMs = targetEndMs
            )
            currentTimers[stepNumber] = resumedTimer
            currentSessions[recipeId] = currentSess.copy(activeTimers = currentTimers)
            persistSessionsMap(context, currentSessions)
            scheduleTimerAlarm(context, recipeId, stepNumber, targetEndMs)
            launchTimerJob(recipeId, stepNumber)
            TimerForegroundService.sync(context)
            AppLogger.d("TIMER", "Timer resumed via notification for recipeId=$recipeId, step=$stepNumber")
        }
    }

    fun ensureTimer(context: Context, recipeId: Long, stepNumber: Int, durationSeconds: Int) {
        val session = activeSessionsMap.value[recipeId] ?: return
        if (stepNumber in session.activeTimers) return
        val timer = ActiveTimerData(stepNumber, durationSeconds, durationSeconds)
        persistSessionsMap(context, activeSessionsMap.value +
            (recipeId to session.copy(activeTimers = session.activeTimers + (stepNumber to timer))))
    }

    /** Добавляет время к существующему таймеру, не меняя его состояние (запущен/пауза). */
    fun addSecondsToTimer(context: Context, recipeId: Long, stepNumber: Int, secondsToAdd: Int) {
        if (secondsToAdd <= 0) return
        ensureInitializedSync(context)
        val currentSessions = activeSessionsMap.value.toMutableMap()
        val currentSess = currentSessions[recipeId] ?: return
        val currentTimers = currentSess.activeTimers.toMutableMap()
        val timer = currentTimers[stepNumber] ?: return

        val wasFinished = timer.isFinished
        val nowMs = System.currentTimeMillis()
        val newEndMs = if (timer.isRunning) {
            val baseEnd = if (timer.endEpochMs > 0L) timer.endEpochMs else nowMs + timer.secondsRemaining * 1000L
            baseEnd + secondsToAdd * 1000L
        } else {
            0L
        }
        val newRem = if (timer.isRunning) {
            computeRemainingSeconds(newEndMs, nowMs)
        } else {
            timer.secondsRemaining + secondsToAdd
        }
        currentTimers[stepNumber] = timer.copy(
            totalSeconds = timer.totalSeconds + secondsToAdd,
            secondsRemaining = newRem,
            isFinished = false,
            lastTickEpochMs = if (timer.isRunning) nowMs else timer.lastTickEpochMs,
            endEpochMs = newEndMs
        )
        currentSessions[recipeId] = currentSess.copy(activeTimers = currentTimers)
        persistSessionsMap(context, currentSessions)
        if (timer.isRunning && newEndMs > 0L) {
            scheduleTimerAlarm(context, recipeId, stepNumber, newEndMs)
        }

        // Обновляем постоянное уведомление (запущен или на паузе)
        val updated = currentTimers[stepNumber]
        if (updated != null && !updated.isFinished) {
            TimerNotificationManager.showOngoingTimerNotification(
                context,
                recipeId,
                currentSess.recipeTitle,
                stepNumber,
                updated.secondsRemaining,
                updated.label,
                timer = updated.toRecipeTimer(),
                currentPhaseIndex = updated.currentPhaseIndex,
                temperature = updated.heatInfo(),
                isPaused = !updated.isRunning
            )
        }
        AppLogger.d("TIMER", "Added ${secondsToAdd}s to timer recipeId=$recipeId, step=$stepNumber (wasFinished=$wasFinished)")
    }

    fun resetTimer(context: Context, recipeId: Long, stepNumber: Int) {
        ensureInitializedSync(context)
        val jobKey = "${recipeId}_${stepNumber}"
        timerJobs[jobKey]?.cancel()
        cancelTimerAlarm(context, recipeId, stepNumber)

        TimerNotificationManager.cancelNotification(context, recipeId, stepNumber)

        val currentSessions = activeSessionsMap.value.toMutableMap()
        val currentSess = currentSessions[recipeId] ?: return
        val currentTimers = currentSess.activeTimers.toMutableMap()
        val timer = currentTimers[stepNumber] ?: return

        currentTimers[stepNumber] = timer.copy(
            secondsRemaining = timer.totalSeconds,
            isRunning = false,
            isFinished = false,
            lastTickEpochMs = 0L,
            endEpochMs = 0L
        )
        currentSessions[recipeId] = currentSess.copy(activeTimers = currentTimers)
        persistSessionsMap(context, currentSessions)
        TimerForegroundService.sync(context)
        AppLogger.d("TIMER", "Timer reset for recipeId=$recipeId, step=$stepNumber")
    }

    /**
     * Вызывается из TimerAlarmReceiver при срабатывании AlarmManager в фоне.
     */
    fun onAlarmTriggered(context: Context, recipeId: Long, stepNumber: Int) {
        ensureInitializedSync(context)
        val currentSessions = activeSessionsMap.value.toMutableMap()
        val currentSess = currentSessions[recipeId] ?: return
        val currentTimers = currentSess.activeTimers.toMutableMap()
        val timer = currentTimers[stepNumber] ?: return
        if (!timer.isRunning) return

        val nowMs = System.currentTimeMillis()
        if (timer.endEpochMs > 0L && timer.endEpochMs > nowMs + 500L) {
            // Будильник сработал раньше целевого времени (например, после +1 мин) — перепланируем
            scheduleTimerAlarm(context, recipeId, stepNumber, timer.endEpochMs)
            launchTimerJob(recipeId, stepNumber)
            TimerForegroundService.sync(context)
            return
        }

        val jobKey = "${recipeId}_${stepNumber}"
        timerJobs[jobKey]?.cancel()
        cancelTimerAlarm(context, recipeId, stepNumber)
        AppLogger.i("TIMER", "Alarm triggered for recipeId=$recipeId, step=$stepNumber. Posting completion notification!")

        currentTimers[stepNumber] = timer.copy(
            secondsRemaining = 0,
            isRunning = false,
            isFinished = true,
            lastTickEpochMs = 0L,
            endEpochMs = 0L
        )
        currentSessions[recipeId] = currentSess.copy(activeTimers = currentTimers)
        persistSessionsMap(context, currentSessions)
        TimerForegroundService.sync(context)
        TimerNotificationManager.sendTimerCompletionNotification(
            context,
            recipeId,
            currentSess.recipeTitle,
            stepNumber,
            timer.label,
            timer = timer.toRecipeTimer(),
            currentPhaseIndex = timer.currentPhaseIndex,
            temperature = timer.heatInfo()
        )
    }

    private fun launchTimerJob(recipeId: Long, stepNumber: Int) {
        val jobKey = "${recipeId}_${stepNumber}"
        timerJobs[jobKey]?.cancel()
        timerJobs[jobKey] = scope.launch {
            var ticksSincePersist = 0
            while (true) {
                val preTimer = activeSessionsMap.value[recipeId]?.activeTimers?.get(stepNumber) ?: break
                if (!preTimer.isRunning) break

                val msToWait = if (preTimer.endEpochMs > 0L) {
                    val remMs = preTimer.endEpochMs - System.currentTimeMillis()
                    if (remMs <= 0L) 0L else {
                        val mod = remMs % 1000L
                        if (mod in 1L..999L) mod else 1000L
                    }
                } else {
                    1000L
                }
                if (msToWait > 0L) delay(msToWait)

                val currentSessions = activeSessionsMap.value.toMutableMap()
                val currentSess = currentSessions[recipeId] ?: break
                val currentTimers = currentSess.activeTimers.toMutableMap()
                val timer = currentTimers[stepNumber] ?: break
                if (!timer.isRunning) break

                val nowMs = System.currentTimeMillis()
                val rem = if (timer.endEpochMs > 0L) {
                    computeRemainingSeconds(timer.endEpochMs, nowMs)
                } else {
                    timer.secondsRemaining - 1
                }
                if (rem <= 0) {
                    AppLogger.i("TIMER", "Timer reached 0s for recipeId=$recipeId, step=$stepNumber. Posting notification & audio alert!")
                    currentTimers[stepNumber] = timer.copy(
                        secondsRemaining = 0,
                        isRunning = false,
                        isFinished = true,
                        lastTickEpochMs = 0L,
                        endEpochMs = 0L
                    )
                    currentSessions[recipeId] = currentSess.copy(activeTimers = currentTimers)
                    activeSessionsMap.value = currentSessions
                    appContext?.let { ctx ->
                        cancelTimerAlarm(ctx, recipeId, stepNumber)
                        persistSessionsMap(ctx, currentSessions)
                        TimerForegroundService.sync(ctx)
                        TimerNotificationManager.sendTimerCompletionNotification(
                            ctx,
                            recipeId,
                            currentSess.recipeTitle,
                            stepNumber,
                            timer.label,
                            timer = timer.toRecipeTimer(),
                            currentPhaseIndex = timer.currentPhaseIndex,
                            temperature = timer.heatInfo()
                        )
                    }
                    break
                } else {
                    currentTimers[stepNumber] = timer.copy(secondsRemaining = rem, lastTickEpochMs = nowMs)
                    currentSessions[recipeId] = currentSess.copy(activeTimers = currentTimers)
                    activeSessionsMap.value = currentSessions
                    appContext?.let { ctx ->
                        val tickTimer = currentTimers[stepNumber] ?: timer
                        TimerNotificationManager.showOngoingTimerNotification(
                            ctx,
                            recipeId,
                            currentSess.recipeTitle,
                            stepNumber,
                            rem,
                            tickTimer.label,
                            timer = tickTimer.toRecipeTimer(),
                            currentPhaseIndex = tickTimer.currentPhaseIndex,
                            temperature = tickTimer.heatInfo()
                        )
                        // Не дёргаем диск каждую секунду: персистим раз в 10 секунд
                        ticksSincePersist++
                        if (ticksSincePersist >= 10) {
                            ticksSincePersist = 0
                            persistSessionsMap(ctx, currentSessions)
                        }
                    }
                }
            }
        }
    }

    private fun scheduleTimerAlarm(context: Context, recipeId: Long, stepNumber: Int, triggerAtEpochMs: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildAlarmPendingIntent(context, recipeId, stepNumber) ?: return
        runCatching {
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtEpochMs, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtEpochMs, pendingIntent)
            }
        }.onFailure { err ->
            AppLogger.e("TIMER", "Failed to schedule timer alarm", err)
        }
    }

    private fun cancelTimerAlarm(context: Context, recipeId: Long, stepNumber: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context.applicationContext, TimerAlarmReceiver::class.java).apply {
            action = TimerAlarmReceiver.ACTION_TIMER_ALARM
            putExtra(TimerAlarmReceiver.EXTRA_RECIPE_ID, recipeId)
            putExtra(TimerAlarmReceiver.EXTRA_STEP_NUMBER, stepNumber)
        }
        val requestCode = TimerNotificationManager.notificationId(recipeId, stepNumber)
        val pendingIntent = PendingIntent.getBroadcast(
            context.applicationContext,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        runCatching {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private fun buildAlarmPendingIntent(context: Context, recipeId: Long, stepNumber: Int): PendingIntent? {
        val intent = Intent(context.applicationContext, TimerAlarmReceiver::class.java).apply {
            action = TimerAlarmReceiver.ACTION_TIMER_ALARM
            putExtra(TimerAlarmReceiver.EXTRA_RECIPE_ID, recipeId)
            putExtra(TimerAlarmReceiver.EXTRA_STEP_NUMBER, stepNumber)
        }
        val requestCode = TimerNotificationManager.notificationId(recipeId, stepNumber)
        return PendingIntent.getBroadcast(
            context.applicationContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun persistSessionsMap(context: Context, map: Map<Long, ActiveCookingSession>) {
        activeSessionsMap.value = map
        persistence.trySend(context.applicationContext to map)
    }

    private fun writeSessionsMap(context: Context, map: Map<Long, ActiveCookingSession>) {
        val runningSessions = map.filterValues { session ->
            session.activeTimers.values.any { t -> t.isRunning && t.secondsRemaining > 0 }
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (runningSessions.isNotEmpty()) {
            val mapSerializer = MapSerializer(Long.serializer(), ActiveCookingSession.serializer())
            val jsonStr = BackendClient.json.encodeToString(mapSerializer, runningSessions)
            prefs.edit()
                .putString(KEY_ACTIVE_SESSIONS_MAP, jsonStr)
                .remove(KEY_ACTIVE_SESSION_LEGACY)
                .apply()
        } else {
            prefs.edit()
                .remove(KEY_ACTIVE_SESSIONS_MAP)
                .remove(KEY_ACTIVE_SESSION_LEGACY)
                .apply()
        }
    }

    fun clearSession(context: Context, recipeId: Long? = null) {
        val currentSessions = activeSessionsMap.value.toMutableMap()
        if (recipeId == null) {
            currentSessions.forEach { (rId, sess) ->
                sess.activeTimers.keys.forEach { step ->
                    cancelTimerAlarm(context, rId, step)
                    TimerNotificationManager.cancelNotification(context, rId, step)
                }
            }
            timerJobs.values.forEach { it.cancel() }
            timerJobs.clear()
            currentSessions.clear()
        } else {
            currentSessions[recipeId]?.activeTimers?.keys?.forEach { step ->
                cancelTimerAlarm(context, recipeId, step)
                TimerNotificationManager.cancelNotification(context, recipeId, step)
            }
            timerJobs.keys.filter { it.startsWith("${recipeId}_") }.forEach { key ->
                timerJobs[key]?.cancel()
                timerJobs.remove(key)
            }
            currentSessions.remove(recipeId)
        }
        persistSessionsMap(context, currentSessions)
        TimerForegroundService.sync(context)
        AppLogger.d("COOK", "Cleared active session for recipeId=$recipeId")
    }
}
