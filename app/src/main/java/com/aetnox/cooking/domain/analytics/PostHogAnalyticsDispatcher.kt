package com.aetnox.cooking.domain.analytics

import android.content.Context
import com.aetnox.cooking.BuildConfig
import com.aetnox.cooking.ui.util.AppLogger
import com.posthog.PersonProfiles
import com.posthog.PostHog
import com.posthog.android.PostHogAndroid
import com.posthog.android.PostHogAndroidConfig
import com.posthog.internal.PostHogLogger
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Диспетчер PostHog Android SDK с жёсткой изоляцией приватности:
 * - EU Cloud Host (https://eu.i.posthog.com)
 * - Session Replay отключён
 * - Автоперехват экранов (Navigation Compose / Activity) и lifecycle-событий отключён
 * - Заблокирован до явной разблокировки (после инициализации профиля пользователя)
 * - Вычищает аппаратные идентификаторы и персональные поля в режиме basic
 */
class PostHogAnalyticsDispatcher(
    private val canDispatchProvider: () -> Boolean,
    private val currentLevelProvider: () -> AnalyticsLevel,
    private val basicSessionUuidProvider: () -> String
) : AnalyticsDispatcher {

    private val isSdkConfigured = AtomicBoolean(false)

    private fun hasRealApiKey(): Boolean {
        val key = BuildConfig.POSTHOG_API_KEY.trim()
        return key.isNotBlank() &&
            !key.equals("placeholder", ignoreCase = true) &&
            !key.startsWith("PHC_PLACEHOLDER", ignoreCase = true)
    }

    override fun setup(context: Context) {
        if (!hasRealApiKey()) {
            AppLogger.d("Analytics", "PostHog API key is not configured (stub mode active)")
            return
        }
        if (!isSdkConfigured.compareAndSet(false, true)) return

        val rawKey = BuildConfig.POSTHOG_API_KEY.trim()
        val host = BuildConfig.POSTHOG_HOST.trim().ifBlank { "https://eu.i.posthog.com" }
        val config = PostHogAndroidConfig(
            projectToken = rawKey,
            host = host
        ).apply {
            debug = BuildConfig.DEBUG
            if (BuildConfig.DEBUG) {
                logger = object : PostHogLogger {
                    override fun log(message: String) {
                        AppLogger.d("PostHogSDK", message)
                    }

                    override fun logWarning(message: String) {
                        AppLogger.w("PostHogSDK", message)
                    }

                    override fun isEnabled(): Boolean = true
                }
            }
            sessionReplay = false
            captureScreenViews = false
            captureApplicationLifecycleEvents = false
            captureDeepLinks = false
            sendFeatureFlagEvent = false
            preloadFeatureFlags = false
            personProfiles = PersonProfiles.IDENTIFIED_ONLY
            // Блокируем любые исходящие пакеты и сетевые запросы SDK до завершения инициализации профиля
            optOut = true
            addBeforeSend { event ->
                if (!canDispatchProvider()) {
                    AppLogger.d("Analytics", "beforeSend dropped '${event.event}': profile not ready or NONE")
                    return@addBeforeSend null
                }
                val level = currentLevelProvider()
                if (level == AnalyticsLevel.NONE) {
                    AppLogger.d("Analytics", "beforeSend dropped '${event.event}': level=NONE")
                    return@addBeforeSend null
                }

                // Всегда удаляем любые аппаратные/рекламные идентификаторы
                AnalyticsEvents.FORBIDDEN_HARDWARE_AND_PII_KEYS.forEach { forbiddenKey ->
                    event.properties?.remove(forbiddenKey)
                }

                if (level == AnalyticsLevel.BASIC) {
                    event.properties?.let { props ->
                        props.remove("email")
                        props.remove("name")
                        props.remove("chef_name")
                        props.remove("account_id")
                        props["session_uuid"] = basicSessionUuidProvider()
                    }
                }
                AppLogger.d("Analytics", "beforeSend passed '${event.event}' (distinctId=${event.distinctId})")
                event
            }
        }

        runCatching {
            PostHogAndroid.setup(context.applicationContext, config)
            PostHog.register("is_test_user", BuildConfig.DEBUG)
            PostHog.register("build_type", if (BuildConfig.DEBUG) "debug" else "release")
            AppLogger.i(
                "Analytics",
                "PostHog setup OK: host=$host, keyPrefix=${rawKey.take(8)}..., debug=${BuildConfig.DEBUG}"
            )
        }.onFailure { err ->
            isSdkConfigured.set(false)
            AppLogger.w("Analytics", "PostHog setup failed", err)
        }
    }

    override fun applyMode(
        level: AnalyticsLevel,
        accountId: String?,
        basicSessionUuid: String,
        previousLevel: AnalyticsLevel?,
        email: String?,
        chefName: String?
    ) {
        if (!hasRealApiKey() || !isSdkConfigured.get()) {
            AppLogger.d(
                "Analytics",
                "applyMode(stub): prev=$previousLevel -> next=$level, hasAccount=${!accountId.isNullOrBlank()}"
            )
            return
        }

        runCatching {
            when (level) {
                AnalyticsLevel.NONE -> {
                    PostHog.reset()
                    PostHog.optOut()
                }
                AnalyticsLevel.BASIC -> {
                    if (previousLevel == AnalyticsLevel.FULL) {
                        PostHog.reset()
                    }
                    PostHog.optIn()
                    PostHog.register("is_test_user", BuildConfig.DEBUG)
                    PostHog.register("build_type", if (BuildConfig.DEBUG) "debug" else "release")
                }
                AnalyticsLevel.FULL -> {
                    PostHog.optIn()
                    PostHog.register("is_test_user", BuildConfig.DEBUG)
                    PostHog.register("build_type", if (BuildConfig.DEBUG) "debug" else "release")
                    val cleanId = accountId?.trim()?.takeIf { it.isNotBlank() }
                    if (cleanId != null) {
                        val userProps = mutableMapOf<String, Any>(
                            "is_test_user" to BuildConfig.DEBUG,
                            "build_type" to if (BuildConfig.DEBUG) "debug" else "release"
                        )
                        email?.trim()?.takeIf { it.isNotBlank() }?.let { userProps["email"] = it }
                        chefName?.trim()?.takeIf { it.isNotBlank() }?.let { userProps["name"] = it }
                        AppLogger.i(
                            "Analytics",
                            "PostHog.identify: distinctId=$cleanId, hasEmail=${userProps.containsKey("email")}, hasName=${userProps.containsKey("name")}, isTestUser=${BuildConfig.DEBUG}"
                        )
                        PostHog.identify(distinctId = cleanId, userProperties = userProps)
                        PostHog.flush()
                    }
                }
            }
            AppLogger.i(
                "Analytics",
                "applyMode: prev=$previousLevel -> next=$level, hasAccount=${!accountId.isNullOrBlank()}, isOptOut=${PostHog.isOptOut()}"
            )
        }.onFailure { err ->
            AppLogger.w("Analytics", "PostHog applyMode failed for $level", err)
        }
    }

    override fun capture(event: String, properties: Map<String, Any>) {
        if (!canDispatchProvider()) {
            AppLogger.d("Analytics", "capture skipped '$event': canDispatch=false (level=${currentLevelProvider()})")
            return
        }
        val level = currentLevelProvider()
        if (level == AnalyticsLevel.NONE) return
        if (level == AnalyticsLevel.BASIC && event !in AnalyticsEvents.BASIC_ALLOWED_EVENTS) return

        if (!hasRealApiKey() || !isSdkConfigured.get()) {
            AppLogger.d("Analytics", "capture(stub)[${level.wireValue}]: $event props=${properties.keys}")
            return
        }

        runCatching {
            AppLogger.d(
                "Analytics",
                "capture -> PostHog: event=$event, level=${level.wireValue}, isOptOut=${PostHog.isOptOut()}, props=${properties.keys}"
            )
            PostHog.capture(
                event = event,
                distinctId = if (level == AnalyticsLevel.BASIC) basicSessionUuidProvider() else null,
                properties = properties
            )
        }.onFailure { err ->
            AppLogger.w("Analytics", "PostHog capture failed for $event", err)
        }
    }

    override fun flush() {
        if (!hasRealApiKey() || !isSdkConfigured.get()) return
        AppLogger.d("Analytics", "PostHog.flush() called")
        runCatching { PostHog.flush() }
    }
}
