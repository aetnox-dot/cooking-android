package com.aetnox.cooking.data.remote

import android.content.Context
import com.aetnox.cooking.BuildConfig
import com.aetnox.cooking.data.remote.model.ApiErrorCodes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

import com.aetnox.cooking.data.database.AppDatabase
import com.aetnox.cooking.data.entity.ServerNotificationEntity
import com.aetnox.cooking.data.remote.model.AppConfigResponse
import com.aetnox.cooking.data.remote.model.MaintenanceModulesDto
import com.aetnox.cooking.data.remote.model.ServerAnnouncementDto

data class StartupState(
    val isChecking: Boolean = true,
    val isOnline: Boolean = true,
    val isServerUnavailable: Boolean = false,
    val isMaintenance: Boolean = false,
    val showMaintenanceDialog: Boolean = false,
    val maintenanceMessage: String = "",
    val modularMaintenance: MaintenanceModulesDto? = null,
    val activeAnnouncement: ServerAnnouncementDto? = null,
    val showAnnouncementDialog: Boolean = false,
    val isUpdateRequired: Boolean = false,
    val isSoftUpdateAvailable: Boolean = false,
    val updateUrl: String = "",
    val minVersionCode: Int = 1,
    val latestVersionCode: Int = 1,
    val isSessionReady: Boolean = false,
    val parseEnabled: Boolean = true,
    val assistantEnabled: Boolean = true,
    val aiSearchEnabled: Boolean = true,
    val feedbackEnabled: Boolean = true,
    val translateEnabled: Boolean = true,
    val googleAuthEnabled: Boolean = false,
    val serverPublishTranslate: Boolean = false,
    val accountNotFound: Boolean = false,
    val configFetchFailed: Boolean = false,
    val error: String? = null
)

object AppStartupManager {

    private const val PREFS_NAME = "cooking_prefs"
    private const val MAINT_PREF_PREFIX = "maint_active_msg_"

    private val _startupState = MutableStateFlow(StartupState())
    val startupState: StateFlow<StartupState> = _startupState.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sessionDismissedAnnouncementIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    @Volatile
    private var lastConfigRefreshMs: Long = 0L

    /** Идентификаторы модулей техработ — как на сервере (§2.1 документации). */
    val MAINTENANCE_MODULES = listOf(
        "auth",
        "cloud_catalog",
        "cloud_publish",
        "cloud_rating",
        "ai_parse",
        "ai_search",
        "ai_assistant",
        "translate"
    )

    fun updateOnlineStatus(isOnline: Boolean) {
        _startupState.value = _startupState.value.copy(isOnline = isOnline)
    }

    /** Человекочитаемое название раздела для сообщений о техработах. */
    fun moduleTitle(moduleName: String): String {
        val t: (String, String) -> String = { ru, en -> com.aetnox.cooking.ui.util.AppLocaleManager.tr(ru, en) }
        return when (moduleName) {
            "auth" -> t("Вход и аккаунт", "Sign-in & account")
            "cloud_catalog" -> t("Облачный каталог", "Cloud catalog")
            "cloud_publish" -> t("Публикация в облако", "Cloud publishing")
            "cloud_rating" -> t("Оценки рецептов", "Recipe ratings")
            "ai_parse" -> t("ИИ-оцифровка рецептов", "AI recipe digitizing")
            "ai_search" -> t("ИИ-поиск", "AI search")
            "ai_assistant" -> t("Кухонный ассистент", "Cooking assistant")
            "translate" -> t("Серверный перевод", "Server translation")
            else -> moduleName
        }
    }

    /** Фиксирует глобальные техработы (например, из живого 503 без module). */
    fun reportGlobalMaintenance(context: Context? = null, serverMessage: String? = null) {
        val msg = serverMessage?.takeIf { it.isNotBlank() && it != "MAINTENANCE" }
            ?: _startupState.value.maintenanceMessage.takeIf { it.isNotBlank() }
            ?: defaultMaintenanceMessage()
        val isNewOrChanged = if (context != null) {
            trackAndQueueMaintenanceNotification(context, "global", msg)
        } else {
            !_startupState.value.isMaintenance || _startupState.value.maintenanceMessage != msg
        }
        _startupState.value = _startupState.value.copy(
            isMaintenance = true,
            maintenanceMessage = msg,
            showMaintenanceDialog = _startupState.value.showMaintenanceDialog || isNewOrChanged,
            isServerUnavailable = false,
            configFetchFailed = false
        )
    }

    /** Фолбэк-обновление карты модулей при живом 503 MAINTENANCE с полем `module`. */
    fun reportModuleMaintenance(
        moduleName: String,
        context: Context? = null,
        serverMessage: String? = null
    ) {
        if (moduleName !in MAINTENANCE_MODULES) return
        val current = _startupState.value.modularMaintenance ?: MaintenanceModulesDto()
        val flags = current.modules
        val newFlags = when (moduleName) {
            "auth" -> flags.copy(auth = true)
            "cloud_catalog" -> flags.copy(cloudCatalog = true)
            "cloud_publish" -> flags.copy(cloudPublish = true)
            "cloud_rating" -> flags.copy(cloudRating = true)
            "ai_parse" -> flags.copy(aiParse = true)
            "ai_search" -> flags.copy(aiSearch = true)
            "ai_assistant" -> flags.copy(aiAssistant = true)
            "translate" -> flags.copy(translate = true)
            else -> flags
        }
        val cleanMsg = serverMessage?.takeIf { it.isNotBlank() && it != "MAINTENANCE" }
        val resolvedMsg = cleanMsg ?: current.message
        val body = buildModuleNotificationBody(moduleName, resolvedMsg)
        val isNewOrChanged = if (context != null) {
            trackAndQueueMaintenanceNotification(context, moduleName, body)
        } else {
            !isModuleDown(moduleName)
        }
        _startupState.value = _startupState.value.copy(
            modularMaintenance = current.copy(message = resolvedMsg, modules = newFlags),
            maintenanceMessage = resolvedMsg ?: _startupState.value.maintenanceMessage,
            showMaintenanceDialog = _startupState.value.showMaintenanceDialog || isNewOrChanged,
            isServerUnavailable = false
        )
    }

    /** Этот раздел сейчас на обслуживании (глобальные техработы глушат всё). */
    fun isModuleDown(moduleName: String): Boolean {
        val state = _startupState.value
        if (state.isMaintenance) return true
        val mod = state.modularMaintenance ?: return false
        if (mod.global) return true
        return when (moduleName) {
            "auth" -> mod.modules.auth
            "cloud_catalog" -> mod.modules.cloudCatalog
            "cloud_publish" -> mod.modules.cloudPublish
            "cloud_rating" -> mod.modules.cloudRating
            "ai_parse" -> mod.modules.aiParse
            "ai_search" -> mod.modules.aiSearch
            "ai_assistant" -> mod.modules.aiAssistant
            "translate" -> mod.modules.translate
            else -> false
        }
    }

    /** Список разделов, недоступных из-за техработ (для UI). */
    fun downModules(): List<String> = MAINTENANCE_MODULES.filter { isModuleDown(it) }

    /**
     * Локальная причина блокировки запроса модуля или null, если модуль доступен.
     * Используется в BackendRepository, чтобы запрос не отправлялся на сервер вовсе.
     */
    fun maintenanceBlockReason(moduleName: String): String? {
        val state = _startupState.value
        val t: (String, String) -> String = { ru, en -> com.aetnox.cooking.ui.util.AppLocaleManager.tr(ru, en) }
        if (state.isMaintenance) {
            return state.maintenanceMessage.ifBlank {
                t("На сервере идут плановые технические работы. Пожалуйста, попробуйте позже.", "Scheduled maintenance is in progress on the server. Please try again later.")
            }
        }
        if (!isModuleDown(moduleName)) return null
        val serverMsg = state.modularMaintenance?.message?.takeIf { it.isNotBlank() }?.plus(" ") ?: ""
        return serverMsg + t("Раздел «<name>» временно недоступен: на сервере идут технические работы.", "The \"<name>\" section is temporarily unavailable due to server maintenance.")
            .replace("<name>", moduleTitle(moduleName))
    }

    /** Доступен ли конкретный ИИ-модуль на бэкенде прямо сейчас (без учёта личного ключа Gemini). */
    fun isBackendAiAvailable(
        isAssistant: Boolean = false,
        isSearch: Boolean = false
    ): Boolean {
        val module = when {
            isSearch -> "ai_search"
            isAssistant -> "ai_assistant"
            else -> "ai_parse"
        }
        if (maintenanceBlockReason(module) != null) return false
        return when {
            isSearch -> _startupState.value.aiSearchEnabled
            isAssistant -> _startupState.value.assistantEnabled
            else -> _startupState.value.parseEnabled
        }
    }

    /**
     * Актуализирует `/app/config` при устаревшей блокировке и проверяет доступность ИИ.
     * Если [allowPersonalGeminiFallback] == true и настроен личный ключ Gemini,
     * серверные техработы или выключенные серверные фичи не блокируют локальный канал Gemini.
     */
    suspend fun ensureNetworkAiReady(
        context: Context,
        isAssistant: Boolean = false,
        isSearch: Boolean = false,
        allowPersonalGeminiFallback: Boolean = false
    ): Pair<Boolean, String> {
        val isOnlineNow = NetworkObserver.isOnline(context)
        updateOnlineStatus(isOnlineNow)
        if (!isOnlineNow) {
            return Pair(false, "📡 " + com.aetnox.cooking.ui.util.AppLocaleManager.tr("Нет подключения к сети. Проверьте Wi-Fi или мобильный интернет.", "No network connection. Check your Wi-Fi or mobile internet."))
        }
        if (com.aetnox.cooking.domain.net.ExperimentalSettingsManager.isAiDisabled(context)) {
            return Pair(false, "⛔ " + com.aetnox.cooking.ui.util.AppLocaleManager.tr("ИИ полностью отключён в экспериментальных настройках.", "AI is completely disabled in experimental settings."))
        }
        val hasPersonalKey = allowPersonalGeminiFallback &&
            com.aetnox.cooking.domain.ai.GeminiSettingsManager.getSettings(context).apiKey.isNotBlank()

        if (!isBackendAiAvailable(isAssistant = isAssistant, isSearch = isSearch) || _startupState.value.configFetchFailed) {
            val now = System.currentTimeMillis()
            if (now - lastConfigRefreshMs > 5_000L) {
                refreshAppConfig(context)
            }
        }

        if (hasPersonalKey) {
            return Pair(true, "")
        }

        return canUseNetworkAi(context, isAssistant = isAssistant, isSearch = isSearch)
    }

    /** Проверка перед вызовом ИИ: блокирует запрос до отправки на сервер при техработах, отключенной функции или отсутствии сети. */
    fun canUseNetworkAi(
        context: Context,
        isAssistant: Boolean = false,
        isSearch: Boolean = false
    ): Pair<Boolean, String> {
        val isOnlineNow = NetworkObserver.isOnline(context)
        updateOnlineStatus(isOnlineNow)

        if (!isOnlineNow) {
            return Pair(false, "📡 " + com.aetnox.cooking.ui.util.AppLocaleManager.tr("Нет подключения к сети. Проверьте Wi-Fi или мобильный интернет.", "No network connection. Check your Wi-Fi or mobile internet."))
        }
        val module = when {
            isSearch -> "ai_search"
            isAssistant -> "ai_assistant"
            else -> "ai_parse"
        }
        maintenanceBlockReason(module)?.let { return Pair(false, "🛠 $it") }
        if (isSearch && !_startupState.value.aiSearchEnabled) {
            return Pair(false, "⚠️ " + com.aetnox.cooking.ui.util.AppLocaleManager.tr("ИИ-поиск отключён в настройках сервера.", "AI search is disabled in server settings."))
        }
        if (isAssistant && !_startupState.value.assistantEnabled) {
            return Pair(false, "⚠️ " + com.aetnox.cooking.ui.util.AppLocaleManager.tr("Кухонный ассистент отключён в настройках сервера (можно указать свой ключ Gemini в Настройках).", "The cooking assistant is disabled in server settings (you can set your own Gemini key in Settings)."))
        }
        if (!isAssistant && !isSearch && !_startupState.value.parseEnabled) {
            return Pair(false, "⚠️ " + com.aetnox.cooking.ui.util.AppLocaleManager.tr("Оцифровка рецептов ИИ отключена в настройках сервера (можно указать свой ключ Gemini в Настройках).", "AI recipe digitizing is disabled in server settings (you can set your own Gemini key in Settings)."))
        }
        return Pair(true, "")
    }

    private fun buildModuleNotificationBody(moduleId: String, serverMsg: String?): String {
        val prefix = serverMsg?.takeIf { it.isNotBlank() }?.plus(" ") ?: ""
        return prefix + com.aetnox.cooking.ui.util.AppLocaleManager.tr(
            "Раздел «<name>» временно недоступен.",
            "The \"<name>\" section is temporarily unavailable."
        ).replace("<name>", moduleTitle(moduleId))
    }

    private fun checkAndMarkMaintenanceIncident(context: Context, scopeKey: String, body: String): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = "$MAINT_PREF_PREFIX$scopeKey"
        val prev = prefs.getString(key, null)
        if (prev == body) return false
        prefs.edit().putString(key, body).apply()
        return true
    }

    private fun clearMaintenanceIncident(context: Context, scopeKey: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = "$MAINT_PREF_PREFIX$scopeKey"
        if (prefs.contains(key)) {
            prefs.edit().remove(key).apply()
        }
    }

    /** Синхронно фиксирует факт нового инцидента в prefs и асинхронно пишет в Room (для live 503). */
    private fun trackAndQueueMaintenanceNotification(context: Context, scopeKey: String, body: String): Boolean {
        if (!checkAndMarkMaintenanceIncident(context, scopeKey, body)) return false
        val appContext = context.applicationContext
        val now = System.currentTimeMillis()
        val id = "maint_${scopeKey}_$now"
        scope.launch {
            insertMaintenanceEntity(appContext, id, body, now)
        }
        return true
    }

    /** Suspend-версия для applyAppConfig: гарантирует запись в Room до обновления UI-состояния. */
    private suspend fun recordMaintenanceIfNewOrChanged(context: Context, scopeKey: String, body: String): Boolean {
        if (!checkAndMarkMaintenanceIncident(context, scopeKey, body)) return false
        val now = System.currentTimeMillis()
        val id = "maint_${scopeKey}_$now"
        insertMaintenanceEntity(context.applicationContext, id, body, now)
        return true
    }

    private suspend fun insertMaintenanceEntity(appContext: Context, id: String, body: String, timestampMs: Long) {
        runCatching {
            val db = AppDatabase.getInstance(appContext)
            db.serverNotificationDao().insertNotification(
                ServerNotificationEntity(
                    id = id,
                    title = com.aetnox.cooking.ui.util.AppLocaleManager.tr("🛠 Технические работы", "🛠 Maintenance"),
                    body = body,
                    type = "maintenance",
                    receivedAt = timestampMs,
                    isRead = false
                )
            )
        }
    }

    private fun defaultMaintenanceMessage(): String =
        com.aetnox.cooking.ui.util.AppLocaleManager.tr(
            "На сервере идут плановые технические работы. Пожалуйста, попробуйте позже.",
            "Scheduled maintenance is in progress on the server. Please try again later."
        )

    private suspend fun processAnnouncement(context: Context, announcement: ServerAnnouncementDto?) {
        val ann = announcement?.takeIf {
            (it.minAppVersion == null || BuildConfig.VERSION_CODE >= it.minAppVersion) &&
                (it.maxAppVersion == null || BuildConfig.VERSION_CODE <= it.maxAppVersion) &&
                (it.title.isNotBlank() || it.body.isNotBlank())
        }
        if (ann == null) {
            _startupState.value = _startupState.value.copy(
                activeAnnouncement = null,
                showAnnouncementDialog = false
            )
            return
        }

        val annTimestampMs = ann.createdAt?.takeIf { it > 0L }?.let { ts ->
            if (ts < 10_000_000_000L) ts * 1000L else ts
        } ?: System.currentTimeMillis()

        var shouldPopup = false
        runCatching {
            val dao = AppDatabase.getInstance(context.applicationContext).serverNotificationDao()
            val existing = dao.getNotificationById(ann.id)
            if (existing == null) {
                dao.insertNotification(
                    ServerNotificationEntity(
                        id = ann.id,
                        title = ann.title,
                        body = ann.body,
                        type = ann.type,
                        receivedAt = annTimestampMs,
                        isRead = false
                    )
                )
                sessionDismissedAnnouncementIds.remove(ann.id)
                shouldPopup = true
            } else if (existing.title != ann.title || existing.body != ann.body || existing.type != ann.type) {
                dao.upsertNotification(
                    ServerNotificationEntity(
                        id = ann.id,
                        title = ann.title,
                        body = ann.body,
                        type = ann.type,
                        receivedAt = maxOf(annTimestampMs, existing.receivedAt),
                        isRead = false
                    )
                )
                sessionDismissedAnnouncementIds.remove(ann.id)
                shouldPopup = true
            } else {
                shouldPopup = !existing.isRead && !sessionDismissedAnnouncementIds.contains(ann.id)
            }
        }

        _startupState.value = _startupState.value.copy(
            activeAnnouncement = ann,
            showAnnouncementDialog = shouldPopup
        )
    }

    /**
     * Разбор `GET /app/config`: флаги функций, версии, техработы, объявления.
     * Используется и на старте, и в refreshAppConfig.
     */
    private suspend fun applyAppConfig(context: Context, config: AppConfigResponse) {
        lastConfigRefreshMs = System.currentTimeMillis()
        val parseEnabled = config.features?.parseEnabled ?: true
        val assistantEnabled = config.features?.assistantEnabled ?: true
        val aiSearchEnabled = config.features?.aiSearchEnabled ?: true
        val feedbackEnabled = config.features?.feedbackEnabled ?: true
        val translateEnabled = config.features?.translateEnabled ?: true
        val googleAuthEnabled = config.features?.googleAuthEnabled ?: false
        val serverPublishTranslate = config.features?.serverPublishTranslate ?: false
        config.translationModel?.let { tm ->
            com.aetnox.cooking.domain.translation.HyTranslationModelManager.saveRemoteModelConfig(context, tm)
        }

        // Объявление обрабатываем ДО ранних возвратов, чтобы оно сохранялось и при техработах.
        processAnnouncement(context, config.announcement)

        val resolvedMaintMsg = config.maintenance?.message?.takeIf { it.isNotBlank() }
            ?: config.maintenanceMessage?.takeIf { it.isNotBlank() }
            ?: ""

        if (config.maintenance?.global == true || config.maintenanceActive) {
            val message = resolvedMaintMsg.ifBlank { defaultMaintenanceMessage() }
            val isNewIncident = recordMaintenanceIfNewOrChanged(context, "global", message)
            _startupState.value = _startupState.value.copy(
                isChecking = false,
                isMaintenance = true,
                showMaintenanceDialog = _startupState.value.showMaintenanceDialog || isNewIncident,
                maintenanceMessage = message,
                modularMaintenance = config.maintenance,
                parseEnabled = parseEnabled,
                assistantEnabled = assistantEnabled,
                aiSearchEnabled = aiSearchEnabled,
                feedbackEnabled = feedbackEnabled,
                translateEnabled = translateEnabled,
                googleAuthEnabled = googleAuthEnabled,
                serverPublishTranslate = serverPublishTranslate,
                isServerUnavailable = false,
                configFetchFailed = false
            )
            return
        }

        // Глобальные техработы неактивны — сбрасываем флаг глобального инцидента.
        clearMaintenanceIncident(context, "global")

        if (BuildConfig.VERSION_CODE < config.minVersionCode) {
            BackendClient.isNetworkBlockedByVersion = true
            _startupState.value = _startupState.value.copy(
                isChecking = false,
                isMaintenance = false,
                showMaintenanceDialog = false,
                isUpdateRequired = true,
                updateUrl = config.updateUrl,
                minVersionCode = config.minVersionCode,
                latestVersionCode = config.latestVersionCode,
                modularMaintenance = config.maintenance,
                maintenanceMessage = resolvedMaintMsg,
                parseEnabled = parseEnabled,
                assistantEnabled = assistantEnabled,
                aiSearchEnabled = aiSearchEnabled,
                feedbackEnabled = feedbackEnabled,
                translateEnabled = translateEnabled,
                googleAuthEnabled = googleAuthEnabled,
                serverPublishTranslate = serverPublishTranslate,
                isServerUnavailable = false,
                configFetchFailed = false
            )
            return
        } else {
            BackendClient.isNetworkBlockedByVersion = false
        }

        val softUpdate = BuildConfig.VERSION_CODE < config.latestVersionCode

        // Модульные техработы: фиксируем только новые/изменившиеся разделы и очищаем поднявшиеся.
        val flags = config.maintenance?.modules
        val moduleStates = mapOf(
            "auth" to (flags?.auth ?: false),
            "cloud_catalog" to (flags?.cloudCatalog ?: false),
            "cloud_publish" to (flags?.cloudPublish ?: false),
            "cloud_rating" to (flags?.cloudRating ?: false),
            "ai_parse" to (flags?.aiParse ?: false),
            "ai_search" to (flags?.aiSearch ?: false),
            "ai_assistant" to (flags?.aiAssistant ?: false),
            "translate" to (flags?.translate ?: false)
        )
        var anyNewModuleIncident = false
        moduleStates.forEach { (id, isDown) ->
            if (isDown) {
                val body = buildModuleNotificationBody(id, resolvedMaintMsg)
                if (recordMaintenanceIfNewOrChanged(context, id, body)) {
                    anyNewModuleIncident = true
                }
            } else {
                clearMaintenanceIncident(context, id)
            }
        }
        val anyModuleDown = moduleStates.values.any { it }

        _startupState.value = _startupState.value.copy(
            isChecking = false,
            isMaintenance = false,
            showMaintenanceDialog = if (!anyModuleDown) false else (_startupState.value.showMaintenanceDialog || anyNewModuleIncident),
            isSoftUpdateAvailable = softUpdate,
            updateUrl = config.updateUrl,
            latestVersionCode = config.latestVersionCode,
            modularMaintenance = config.maintenance,
            maintenanceMessage = resolvedMaintMsg,
            parseEnabled = parseEnabled,
            assistantEnabled = assistantEnabled,
            aiSearchEnabled = aiSearchEnabled,
            feedbackEnabled = feedbackEnabled,
            googleAuthEnabled = googleAuthEnabled,
            serverPublishTranslate = serverPublishTranslate,
            isServerUnavailable = false,
            configFetchFailed = false
        )
    }

    /**
     * Лёгкое обновление конфига (флаги, версии, техработы, объявления).
     * Вызывается при открытии настроек/облака/сообщений и вручную из UI.
     */
    suspend fun refreshAppConfig(context: Context) {
        val appContext = context.applicationContext
        val online = NetworkObserver.isOnline(appContext)
        updateOnlineStatus(online)
        if (!online) return
        val repo = BackendRepository(appContext)
        repo.getAppConfig()
            .onSuccess { applyAppConfig(appContext, it) }
            .onFailure { err ->
                if (err is ApiException && (err.httpCode == 503 || err.errorCode == ApiErrorCodes.MAINTENANCE)) {
                    if (err.module.isNullOrBlank()) {
                        reportGlobalMaintenance(appContext, err.message)
                    } else {
                        reportModuleMaintenance(err.module, appContext, err.message)
                    }
                }
            }
    }

    suspend fun checkAppLaunch(context: Context) {
        val appContext = context.applicationContext
        // Отдаём первые ~400мс на отрисовку стартового экрана и каскадной анимации карточек
        // без конкуренции с инициализацией OkHttp/Retrofit/TLS на CPU (критично на бюджетных устройствах).
        kotlinx.coroutines.delay(400L)
        kotlinx.coroutines.withContext(Dispatchers.IO) {
            try {
                val isOnlineNow = NetworkObserver.isOnline(appContext)
                _startupState.value = _startupState.value.copy(isChecking = true, isOnline = isOnlineNow, error = null)

                if (!isOnlineNow) {
                    _startupState.value = _startupState.value.copy(isChecking = false, isSessionReady = true)
                    return@withContext
                }

                val repo = BackendRepository(appContext)

                // 1. GET /app/config
                val configResult = repo.getAppConfig()
                configResult.onSuccess { config ->
                    applyAppConfig(appContext, config)
                }.onFailure { err ->
                    val formattedError = NetworkDiagnostics.formatErrorMessage(appContext, err)
                    if (err is ApiException) {
                        if (err.httpCode == 503 || err.errorCode == ApiErrorCodes.MAINTENANCE) {
                            if (err.module.isNullOrBlank()) {
                                // Глобальные техработы: /app/config сам отвечает 503,
                                // текст сервера берём из тела (поле "message").
                                reportGlobalMaintenance(appContext, err.message)
                                _startupState.value = _startupState.value.copy(
                                    isChecking = false,
                                    isSessionReady = true
                                )
                                return@withContext
                            } else {
                                reportModuleMaintenance(err.module, appContext, err.message)
                                _startupState.value = _startupState.value.copy(
                                    isChecking = false,
                                    isSessionReady = true,
                                    isServerUnavailable = false
                                )
                                return@withContext
                            }
                        }
                        if (err.httpCode == 426 || err.errorCode == ApiErrorCodes.UPGRADE_REQUIRED) {
                            _startupState.value = _startupState.value.copy(
                                isChecking = false,
                                isSessionReady = true,
                                isUpdateRequired = true
                            )
                            return@withContext
                        }
                    }
                    // Интернет есть, но сервер не ответил или вернул 5xx/ошибку соединения
                    _startupState.value = _startupState.value.copy(
                        isChecking = false,
                        isSessionReady = true,
                        isServerUnavailable = true,
                        configFetchFailed = true,
                        error = formattedError
                    )
                }

                // 2. Проверка сессии: без токена сессии нет — в настройках показывается
                //    кнопка входа через Google. Молча сессию не создаём.
                val token = SessionManager.getToken(appContext)
                if (token != null) {
                    val statusRes = repo.getUserStatus()
                    statusRes.onFailure { err ->
                        if (err is ApiException && (err.errorCode == ApiErrorCodes.SESSION_NOT_FOUND || err.errorCode == "ACCOUNT_NOT_FOUND" || err.httpCode == 404)) {
                            _startupState.value = _startupState.value.copy(accountNotFound = true)
                        }
                    }
                }

                _startupState.value = _startupState.value.copy(
                    isChecking = false,
                    isSessionReady = true
                )
            } finally {
                val snap = SessionManager.getSessionSnapshot(appContext)
                com.aetnox.cooking.domain.analytics.AnalyticsManager.onProfileInitialized(
                    context = appContext,
                    level = snap.analyticsLevel,
                    accountId = snap.accountId.takeIf { it.isNotBlank() && snap.sessionToken != null },
                    email = snap.googleEmail,
                    chefName = snap.authorSlug
                )
            }
        }
    }

    fun dismissSoftUpdate() {
        _startupState.value = _startupState.value.copy(isSoftUpdateAvailable = false)
    }

    fun openMaintenanceDialog() {
        _startupState.value = _startupState.value.copy(showMaintenanceDialog = true)
    }

    /** Закрывает диалог техработ, НЕ отключая локальную блокировку и статусные баннеры. */
    fun dismissMaintenance() {
        _startupState.value = _startupState.value.copy(showMaintenanceDialog = false)
    }

    fun dismissAnnouncementDialog(context: Context? = null, markAsRead: Boolean = true) {
        val ann = _startupState.value.activeAnnouncement
        if (ann != null) {
            sessionDismissedAnnouncementIds.add(ann.id)
            if (markAsRead && context != null) {
                val appContext = context.applicationContext
                scope.launch {
                    runCatching {
                        AppDatabase.getInstance(appContext).serverNotificationDao().markAsRead(ann.id)
                    }
                }
            }
        }
        _startupState.value = _startupState.value.copy(showAnnouncementDialog = false)
    }

    fun dismissServerUnavailable() {
        _startupState.value = _startupState.value.copy(isServerUnavailable = false)
    }

    fun dismissAccountNotFound() {
        _startupState.value = _startupState.value.copy(accountNotFound = false)
    }

    /** Аккаунт удалён на сервере: чистим локальную сессию — вход заново через Google. */
    suspend fun resetDeletedAccount(context: Context) {
        SessionManager.clear(context)
        com.aetnox.cooking.domain.analytics.AnalyticsManager.onLogout(context)
        _startupState.value = _startupState.value.copy(accountNotFound = false)
    }
}
