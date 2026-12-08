package com.aetnox.cooking.domain.analytics

/**
 * Уровень сбора телеметрии и аналитики приложения Cookin (v2.1).
 * Значения wireValue синхронизированы с серверным контрактом D1 / PostHog.
 */
enum class AnalyticsLevel(val wireValue: String) {
    FULL("full"),
    BASIC("basic"),
    NONE("none");

    companion object {
        fun fromWire(raw: String?, defaultValue: AnalyticsLevel = NONE): AnalyticsLevel {
            val clean = raw?.trim()?.lowercase() ?: return defaultValue
            return entries.firstOrNull { it.wireValue == clean } ?: defaultValue
        }
    }
}
