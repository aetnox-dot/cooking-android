package com.aetnox.cooking.domain.analytics

import android.content.Context

interface AnalyticsDispatcher {
    fun setup(context: Context)

    fun applyMode(
        level: AnalyticsLevel,
        accountId: String?,
        basicSessionUuid: String,
        previousLevel: AnalyticsLevel?,
        email: String? = null,
        chefName: String? = null
    )

    fun capture(event: String, properties: Map<String, Any>)

    fun flush()
}
