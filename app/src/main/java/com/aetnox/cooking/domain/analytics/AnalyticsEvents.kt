package com.aetnox.cooking.domain.analytics

/**
 * Контракты событий и свойств продуктовой и технической аналитики (v2.1).
 */
object AnalyticsEvents {
    const val APP_LAUNCHED = "app_launched"
    const val FATAL_CRASH = "fatal_crash"
    const val NON_FATAL_ERROR = "non_fatal_error"
    const val SCREEN_VIEW = "screen_view"

    const val RECIPE_OPENED = "recipe_opened"
    const val RECIPE_SAVED = "recipe_saved"
    const val RECIPE_EDITED = "recipe_edited"
    const val RECIPE_SEARCH = "recipe_search"
    const val RECIPE_FILTERED = "recipe_filtered"
    const val RECIPE_TRANSLATED = "recipe_translated"
    const val BACKUP_ACTION = "backup_action"

    val BASIC_ALLOWED_EVENTS = setOf(
        APP_LAUNCHED,
        FATAL_CRASH
    )

    val BASIC_ALLOWED_PROPERTIES = setOf(
        "os_version",
        "app_version_name",
        "app_version_code",
        "session_uuid",
        "exception_class",
        "stacktrace",
        "is_test_user",
        "build_type"
    )

    val FORBIDDEN_HARDWARE_AND_PII_KEYS = setOf(
        "\$device_id",
        "device_id",
        "android_id",
        "\$ad_id",
        "ad_id",
        "advertising_id",
        "gaid"
    )
}
