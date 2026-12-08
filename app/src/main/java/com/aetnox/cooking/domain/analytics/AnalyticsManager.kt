package com.aetnox.cooking.domain.analytics

import android.content.Context
import android.os.Build
import com.aetnox.cooking.BuildConfig
import com.aetnox.cooking.ui.util.AppLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.PrintWriter
import java.io.StringWriter
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Центральный менеджер аналитики и контроля приватности Cookin (v2.1).
 * Блокирует любую отправку телеметрии до вызова [onProfileInitialized]
 * и управляет жизненным циклом трёх режимов: FULL, BASIC и NONE.
 */
object AnalyticsManager {

    private const val PREFS_NAME = "cooking_analytics_prefs"
    private const val KEY_LEVEL = "analytics_level"
    private const val KEY_BASIC_UUID = "basic_session_uuid"
    private const val KEY_PENDING_CRASH_CLASS = "pending_crash_class"
    private const val KEY_PENDING_CRASH_TRACE = "pending_crash_trace"
    private const val KEY_ENGAGEMENT_COUNT = "telemetry_engagement_count"
    private const val KEY_NUDGE_SHOWN = "telemetry_nudge_shown"

    private const val ENGAGEMENT_NUDGE_THRESHOLD = 3
    private const val MAX_STACKTRACE_CHARS = 3500

    private val _showTelemetryNudge = MutableStateFlow(false)
    val showTelemetryNudge: StateFlow<Boolean> = _showTelemetryNudge.asStateFlow()

    private val isInitialized = AtomicBoolean(false)
    private val crashHandlerInstalled = AtomicBoolean(false)

    @Volatile
    private var isProfileInitialized: Boolean = false

    @Volatile
    private var launchEventTracked: Boolean = false

    @Volatile
    private var currentLevel: AnalyticsLevel = AnalyticsLevel.NONE

    @Volatile
    private var previousAppliedLevel: AnalyticsLevel? = null

    @Volatile
    private var basicSessionUuid: String = UUID.randomUUID().toString()

    @Volatile
    private var dispatcher: AnalyticsDispatcher = PostHogAnalyticsDispatcher(
        canDispatchProvider = { canDispatchEvents() },
        currentLevelProvider = { currentLevel },
        basicSessionUuidProvider = { basicSessionUuid }
    )

    fun canDispatchEvents(): Boolean = isProfileInitialized && currentLevel != AnalyticsLevel.NONE

    /**
     * Фиксирует полезное действие пользователя (завершение готовки / создание нового рецепта)
     * локально в SharedPreferences и при достижении порога при отключённой телеметрии
     * активирует мягкое одноразовое напоминание.
     */
    fun recordEngagementAction(context: Context) {
        if (currentLevel != AnalyticsLevel.NONE) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_NUDGE_SHOWN, false)) return
        val nextCount = prefs.getInt(KEY_ENGAGEMENT_COUNT, 0) + 1
        prefs.edit().putInt(KEY_ENGAGEMENT_COUNT, nextCount).apply()
        if (nextCount >= ENGAGEMENT_NUDGE_THRESHOLD) {
            _showTelemetryNudge.value = true
        }
    }

    fun dismissTelemetryNudge(context: Context) {
        _showTelemetryNudge.value = false
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_NUDGE_SHOWN, true)
            .apply()
    }

    fun getCurrentLevel(): AnalyticsLevel = currentLevel

    fun getBasicSessionUuid(): String = basicSessionUuid

    /**
     * Инициализация в [Application.onCreate].
     * Исходящая отправка остаётся заблокированной до [onProfileInitialized].
     */
    fun init(context: Context, customDispatcher: AnalyticsDispatcher? = null) {
        val appContext = context.applicationContext
        if (customDispatcher != null) {
            dispatcher = customDispatcher
        }
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        currentLevel = AnalyticsLevel.fromWire(prefs.getString(KEY_LEVEL, null), AnalyticsLevel.NONE)
        basicSessionUuid = prefs.getString(KEY_BASIC_UUID, null)?.takeIf { it.isNotBlank() }
            ?: UUID.randomUUID().toString().also { generated ->
                prefs.edit().putString(KEY_BASIC_UUID, generated).apply()
            }

        isProfileInitialized = false
        launchEventTracked = false
        if (isInitialized.compareAndSet(false, true)) {
            dispatcher.setup(appContext)
            installCrashHandler(appContext)
        }
    }

    /**
     * Разблокирует отправку после завершения инициализации профиля при старте приложения
     * или после входа в Google-аккаунт.
     */
    fun onProfileInitialized(
        context: Context,
        level: AnalyticsLevel,
        accountId: String?,
        email: String? = null,
        chefName: String? = null
    ) {
        val appContext = context.applicationContext
        if (!isInitialized.get()) {
            init(appContext)
        }
        val prev = previousAppliedLevel
        currentLevel = level
        persistLevel(appContext, level)

        if (level == AnalyticsLevel.BASIC && (prev == AnalyticsLevel.FULL || prev == null)) {
            basicSessionUuid = generateAndPersistFreshBasicUuid(appContext)
        }

        isProfileInitialized = true
        dispatcher.applyMode(
            level = level,
            accountId = accountId,
            basicSessionUuid = basicSessionUuid,
            previousLevel = prev,
            email = email,
            chefName = chefName
        )
        previousAppliedLevel = level

        if (level == AnalyticsLevel.NONE) {
            clearPendingCrash(appContext)
            return
        }

        flushPendingCrashIfAny(appContext)

        if (!launchEventTracked) {
            launchEventTracked = true
            trackAppLaunched()
        }
    }

    /**
     * Динамическая смена уровня приватности из онбординга или Настроек.
     */
    fun setAnalyticsLevel(
        context: Context,
        level: AnalyticsLevel,
        accountId: String?,
        email: String? = null,
        chefName: String? = null
    ) {
        val appContext = context.applicationContext
        if (!isInitialized.get()) {
            init(appContext)
        }
        val prev = previousAppliedLevel ?: currentLevel
        currentLevel = level
        persistLevel(appContext, level)

        if (level == AnalyticsLevel.BASIC && prev != AnalyticsLevel.BASIC) {
            // При выходе из полного режима всегда сбрасываем идентификацию и выдаём свежий UUID
            basicSessionUuid = generateAndPersistFreshBasicUuid(appContext)
        }

        isProfileInitialized = true
        dispatcher.applyMode(
            level = level,
            accountId = accountId,
            basicSessionUuid = basicSessionUuid,
            previousLevel = prev,
            email = email,
            chefName = chefName
        )
        previousAppliedLevel = level

        if (level == AnalyticsLevel.NONE) {
            clearPendingCrash(appContext)
        } else if (!launchEventTracked) {
            launchEventTracked = true
            trackAppLaunched()
        }
    }

    /**
     * Обновляет свойства персоны (email, имя шефа) при изменении профиля в активном FULL-режиме.
     */
    fun updateUserProfile(
        accountId: String?,
        email: String?,
        chefName: String?
    ) {
        if (!isFullModeActive()) return
        dispatcher.applyMode(
            level = AnalyticsLevel.FULL,
            accountId = accountId,
            basicSessionUuid = basicSessionUuid,
            previousLevel = currentLevel,
            email = email,
            chefName = chefName
        )
    }

    fun onLogout(context: Context) {
        val appContext = context.applicationContext
        val prev = currentLevel
        currentLevel = AnalyticsLevel.NONE
        persistLevel(appContext, AnalyticsLevel.BASIC)
        basicSessionUuid = generateAndPersistFreshBasicUuid(appContext)
        dispatcher.applyMode(
            level = AnalyticsLevel.BASIC,
            accountId = null,
            basicSessionUuid = basicSessionUuid,
            previousLevel = prev
        )
        previousAppliedLevel = AnalyticsLevel.BASIC
    }

    private fun trackAppLaunched() {
        if (!canDispatchEvents()) return
        val props = mutableMapOf<String, Any>(
            "os_version" to (Build.VERSION.RELEASE ?: Build.VERSION.SDK_INT.toString()),
            "app_version_name" to BuildConfig.VERSION_NAME,
            "app_version_code" to BuildConfig.VERSION_CODE,
            "is_test_user" to BuildConfig.DEBUG,
            "build_type" to if (BuildConfig.DEBUG) "debug" else "release"
        )
        if (currentLevel == AnalyticsLevel.BASIC) {
            props["session_uuid"] = basicSessionUuid
        } else if (currentLevel == AnalyticsLevel.FULL) {
            props["analytics_level"] = currentLevel.wireValue
        }
        dispatcher.capture(AnalyticsEvents.APP_LAUNCHED, props)
        dispatcher.flush()
    }

    // ─── Продуктовые события (строго только в режиме FULL) ───

    fun trackScreen(screenName: String) {
        if (!isFullModeActive()) return
        dispatcher.capture(
            AnalyticsEvents.SCREEN_VIEW,
            mapOf("screen" to screenName)
        )
    }

    fun trackRecipeOpened(source: String) {
        if (!isFullModeActive()) return
        dispatcher.capture(
            AnalyticsEvents.RECIPE_OPENED,
            mapOf("source" to source)
        )
    }

    fun trackRecipeSaved(isNew: Boolean, ingredientsCount: Int, stepsCount: Int) {
        if (!isFullModeActive()) return
        dispatcher.capture(
            AnalyticsEvents.RECIPE_SAVED,
            mapOf(
                "is_new" to isNew,
                "ingredients_count" to ingredientsCount,
                "steps_count" to stepsCount
            )
        )
    }

    fun trackRecipeEdited(hasTitle: Boolean) {
        if (!isFullModeActive()) return
        dispatcher.capture(
            AnalyticsEvents.RECIPE_EDITED,
            mapOf("has_title" to hasTitle)
        )
    }

    fun trackSearch(mode: String, scope: String = "local", resultsCount: Int = 0) {
        if (!isFullModeActive()) return
        dispatcher.capture(
            AnalyticsEvents.RECIPE_SEARCH,
            mapOf(
                "mode" to mode,
                "scope" to scope,
                "results_count" to resultsCount
            )
        )
    }

    fun trackFilter(
        hasTags: Boolean,
        hasStatus: Boolean,
        onlyFavorites: Boolean,
        hasMaxTime: Boolean,
        sortMode: String
    ) {
        if (!isFullModeActive()) return
        dispatcher.capture(
            AnalyticsEvents.RECIPE_FILTERED,
            mapOf(
                "has_tags" to hasTags,
                "has_status" to hasStatus,
                "only_favorites" to onlyFavorites,
                "has_max_time" to hasMaxTime,
                "sort_mode" to sortMode
            )
        )
    }

    fun trackTranslation(
        targetLang: String,
        provider: String,
        cached: Boolean,
        contextScreen: String
    ) {
        if (!isFullModeActive()) return
        dispatcher.capture(
            AnalyticsEvents.RECIPE_TRANSLATED,
            mapOf(
                "target_lang" to targetLang,
                "provider" to provider,
                "cached" to cached,
                "context" to contextScreen
            )
        )
    }

    fun trackBackupAction(action: String, success: Boolean, mediaPreset: String? = null) {
        if (!isFullModeActive()) return
        val props = mutableMapOf<String, Any>(
            "action" to action,
            "success" to success
        )
        if (!mediaPreset.isNullOrBlank()) {
            props["media_preset"] = mediaPreset
        }
        dispatcher.capture(AnalyticsEvents.BACKUP_ACTION, props)
    }

    fun trackNonFatalError(screen: String, throwable: Throwable, contextHint: String? = null) {
        if (!isFullModeActive()) return
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val props = mutableMapOf<String, Any>(
            "screen" to screen,
            "error_type" to throwable.javaClass.simpleName,
            "error_message" to (throwable.message?.take(300) ?: ""),
            "stacktrace" to sw.toString().take(MAX_STACKTRACE_CHARS)
        )
        if (!contextHint.isNullOrBlank()) {
            props["context_hint"] = contextHint
        }
        dispatcher.capture(AnalyticsEvents.NON_FATAL_ERROR, props)
    }

    private fun isFullModeActive(): Boolean = isProfileInitialized && currentLevel == AnalyticsLevel.FULL

    private fun installCrashHandler(appContext: Context) {
        if (!crashHandlerInstalled.compareAndSet(false, true)) return
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                if (currentLevel != AnalyticsLevel.NONE) {
                    val sw = StringWriter()
                    throwable.printStackTrace(PrintWriter(sw))
                    appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        .edit()
                        .putString(KEY_PENDING_CRASH_CLASS, throwable.javaClass.name)
                        .putString(KEY_PENDING_CRASH_TRACE, sw.toString().take(MAX_STACKTRACE_CHARS))
                        .commit()
                }
            }
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }

    private fun flushPendingCrashIfAny(appContext: Context) {
        if (!canDispatchEvents()) return
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val excClass = prefs.getString(KEY_PENDING_CRASH_CLASS, null) ?: return
        val trace = prefs.getString(KEY_PENDING_CRASH_TRACE, null).orEmpty()
        clearPendingCrash(appContext)

        val props = mutableMapOf<String, Any>(
            "os_version" to (Build.VERSION.RELEASE ?: Build.VERSION.SDK_INT.toString()),
            "app_version_name" to BuildConfig.VERSION_NAME,
            "app_version_code" to BuildConfig.VERSION_CODE,
            "exception_class" to excClass,
            "stacktrace" to trace
        )
        if (currentLevel == AnalyticsLevel.BASIC) {
            props["session_uuid"] = basicSessionUuid
        }
        dispatcher.capture(AnalyticsEvents.FATAL_CRASH, props)
        AppLogger.w("Analytics", "Dispatched pending fatal crash from previous session: $excClass")
    }

    private fun clearPendingCrash(appContext: Context) {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_PENDING_CRASH_CLASS)
            .remove(KEY_PENDING_CRASH_TRACE)
            .apply()
    }

    private fun persistLevel(appContext: Context, level: AnalyticsLevel) {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LEVEL, level.wireValue)
            .apply()
    }

    private fun generateAndPersistFreshBasicUuid(appContext: Context): String {
        val fresh = UUID.randomUUID().toString()
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BASIC_UUID, fresh)
            .apply()
        return fresh
    }
}
