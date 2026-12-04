package com.aetnox.cooking.ui.util

import android.content.Context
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
    val lastTickEpochMs: Long = 0L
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
    private var appContext: Context? = null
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
        if (appContext != null) return
        val appCtx = context.applicationContext
        appContext = appCtx

        scope.launch(Dispatchers.IO) {
            TimerNotificationManager.createNotificationChannel(appCtx)

            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val mapJson = prefs.getString(KEY_ACTIVE_SESSIONS_MAP, null)

            val loadedMap = if (!mapJson.isNullOrBlank() && mapJson != "{}") {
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

            if (loadedMap.isEmpty()) return@launch

            val nowMs = System.currentTimeMillis()
            val expiredWhileAway = mutableListOf<Triple<Long, Int, String>>() // recipeId, step, label
            val correctedMap = loadedMap.mapValues { (_, session) ->
                val correctedTimers = session.activeTimers.mapValues { (_, timer) ->
                    if (timer.isRunning && (timer.lastTickEpochMs > 0)) {
                        val elapsedSec = ((nowMs - timer.lastTickEpochMs) / 1000L).toInt()
                        if (elapsedSec > 0) {
                            val rem = timer.secondsRemaining - elapsedSec
                            if (rem <= 0) {
                                expiredWhileAway.add(Triple(session.recipeId, timer.stepNumber, timer.label))
                                timer.copy(secondsRemaining = 0, isRunning = false, isFinished = true, lastTickEpochMs = 0L)
                            } else {
                                timer.copy(secondsRemaining = rem, lastTickEpochMs = nowMs)
                            }
                        } else timer
                    } else timer
                }
                session.copy(activeTimers = correctedTimers)
            }

            // Уведомляем о таймерах, которые истекли, пока приложение не работало
            expiredWhileAway.forEach { (expRecipeId, expStep, expLabel) ->
                val title = correctedMap[expRecipeId]?.recipeTitle ?: AppLocaleManager.tr("Рецепт", "Recipe")
                TimerNotificationManager.sendTimerCompletionNotification(
                    appCtx, expRecipeId, title, expStep, expLabel
                )
            }

            // При перезапуске приложения сессии без запущенных таймеров не сохраняются,
            // чтобы плашка «Продолжить готовку» автоматически снималась при холодном старте
            val activeSessionsWithRunningTimers = correctedMap.filterValues { session ->
                session.activeTimers.values.any { t -> t.isRunning && t.secondsRemaining > 0 }
            }

            kotlinx.coroutines.withContext(Dispatchers.Main) {
                activeSessionsMap.value = activeSessionsWithRunningTimers
                if (activeSessionsWithRunningTimers != loadedMap) {
                    persistSessionsMap(appCtx, activeSessionsWithRunningTimers)
                }

                // Resume active running timers across sessions
                activeSessionsWithRunningTimers.values.forEach { session ->
                    session.activeTimers.forEach { (stepNum, timer) ->
                        if (timer.isRunning && timer.secondsRemaining > 0) {
                            launchTimerJob(session.recipeId, stepNum)
                        }
                    }
                }
            }
        }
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
            val pausedTimer = timer.copy(isRunning = false)
            currentTimers[stepNumber] = pausedTimer
            currentSessions[recipeId] = currentSess.copy(activeTimers = currentTimers)
            persistSessionsMap(context, currentSessions)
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
                lastTickEpochMs = System.currentTimeMillis()
            )
            currentSessions[recipeId] = currentSess.copy(activeTimers = currentTimers)
            persistSessionsMap(context, currentSessions)
            launchTimerJob(recipeId, stepNumber)
            AppLogger.d("TIMER", "Timer started for recipeId=$recipeId, step=$stepNumber, duration=${durationSeconds}s")
        }
    }

    /** Переключает состояние запущен/пауза без изменения длительности (кнопка в уведомлении). */
    fun toggleTimerState(context: Context, recipeId: Long, stepNumber: Int) {
        appContext = context.applicationContext
        val currentSessions = activeSessionsMap.value.toMutableMap()
        val currentSess = currentSessions[recipeId] ?: return
        val currentTimers = currentSess.activeTimers.toMutableMap()
        val timer = currentTimers[stepNumber] ?: return
        val jobKey = "${recipeId}_$stepNumber"

        if (timer.isRunning) {
            timerJobs[jobKey]?.cancel()
            val pausedTimer = timer.copy(isRunning = false)
            currentTimers[stepNumber] = pausedTimer
            currentSessions[recipeId] = currentSess.copy(activeTimers = currentTimers)
            persistSessionsMap(context, currentSessions)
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
            val resumedTimer = timer.copy(
                isRunning = true,
                isFinished = false,
                secondsRemaining = if (timer.isFinished || timer.secondsRemaining <= 0) timer.totalSeconds else timer.secondsRemaining,
                lastTickEpochMs = System.currentTimeMillis()
            )
            currentTimers[stepNumber] = resumedTimer
            currentSessions[recipeId] = currentSess.copy(activeTimers = currentTimers)
            persistSessionsMap(context, currentSessions)
            launchTimerJob(recipeId, stepNumber)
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
        appContext = context.applicationContext
        val currentSessions = activeSessionsMap.value.toMutableMap()
        val currentSess = currentSessions[recipeId] ?: return
        val currentTimers = currentSess.activeTimers.toMutableMap()
        val timer = currentTimers[stepNumber] ?: return

        val wasFinished = timer.isFinished
        currentTimers[stepNumber] = timer.copy(
            totalSeconds = timer.totalSeconds + secondsToAdd,
            secondsRemaining = timer.secondsRemaining + secondsToAdd,
            isFinished = false,
            lastTickEpochMs = if (timer.isRunning) System.currentTimeMillis() else timer.lastTickEpochMs
        )
        currentSessions[recipeId] = currentSess.copy(activeTimers = currentTimers)
        persistSessionsMap(context, currentSessions)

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
        appContext = context.applicationContext
        val jobKey = "${recipeId}_${stepNumber}"
        timerJobs[jobKey]?.cancel()

        TimerNotificationManager.cancelNotification(context, recipeId, stepNumber)

        val currentSessions = activeSessionsMap.value.toMutableMap()
        val currentSess = currentSessions[recipeId] ?: return
        val currentTimers = currentSess.activeTimers.toMutableMap()
        val timer = currentTimers[stepNumber] ?: return

        currentTimers[stepNumber] = timer.copy(
            secondsRemaining = timer.totalSeconds,
            isRunning = false,
            isFinished = false,
            lastTickEpochMs = 0L
        )
        currentSessions[recipeId] = currentSess.copy(activeTimers = currentTimers)
        persistSessionsMap(context, currentSessions)
        AppLogger.d("TIMER", "Timer reset for recipeId=$recipeId, step=$stepNumber")
    }

    private fun launchTimerJob(recipeId: Long, stepNumber: Int) {
        val jobKey = "${recipeId}_${stepNumber}"
        timerJobs[jobKey]?.cancel()
        timerJobs[jobKey] = scope.launch {
            var ticksSincePersist = 0
            while (true) {
                delay(1000L)
                val currentSessions = activeSessionsMap.value.toMutableMap()
                val currentSess = currentSessions[recipeId] ?: break
                val currentTimers = currentSess.activeTimers.toMutableMap()
                val timer = currentTimers[stepNumber] ?: break
                if (!timer.isRunning) break

                val rem = timer.secondsRemaining - 1
                if (rem <= 0) {
                    AppLogger.i("TIMER", "Timer reached 0s for recipeId=$recipeId, step=$stepNumber. Posting notification & audio alert!")
                    currentTimers[stepNumber] = timer.copy(secondsRemaining = 0, isRunning = false, isFinished = true, lastTickEpochMs = 0L)
                    currentSessions[recipeId] = currentSess.copy(activeTimers = currentTimers)
                    activeSessionsMap.value = currentSessions
                    appContext?.let { ctx ->
                        persistSessionsMap(ctx, currentSessions)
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
                    currentTimers[stepNumber] = timer.copy(secondsRemaining = rem, lastTickEpochMs = System.currentTimeMillis())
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
            timerJobs.values.forEach { it.cancel() }
            timerJobs.clear()
            currentSessions.clear()
        } else {
            timerJobs.keys.filter { it.startsWith("${recipeId}_") }.forEach { key ->
                timerJobs[key]?.cancel()
                timerJobs.remove(key)
            }
            currentSessions.remove(recipeId)
        }
        persistSessionsMap(context, currentSessions)
        AppLogger.d("COOK", "Cleared active session for recipeId=$recipeId")
    }
}
