package com.aetnox.cooking.domain.analytics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AnalyticsLevelTest {

    @Test
    fun `fromWire parses known levels case-insensitively and defaults safely`() {
        assertEquals(AnalyticsLevel.FULL, AnalyticsLevel.fromWire("full"))
        assertEquals(AnalyticsLevel.FULL, AnalyticsLevel.fromWire(" FULL "))
        assertEquals(AnalyticsLevel.BASIC, AnalyticsLevel.fromWire("basic"))
        assertEquals(AnalyticsLevel.NONE, AnalyticsLevel.fromWire("none"))
        assertEquals(AnalyticsLevel.NONE, AnalyticsLevel.fromWire(null))
        assertEquals(AnalyticsLevel.NONE, AnalyticsLevel.fromWire("unknown_mode"))
    }

    @Test
    fun `basic mode allowlists contain no pii fields`() {
        assertEquals(setOf("app_launched", "fatal_crash"), AnalyticsEvents.BASIC_ALLOWED_EVENTS)
        assertNull(AnalyticsEvents.BASIC_ALLOWED_PROPERTIES.firstOrNull { it == "email" || it == "name" || it == "query" })
    }
}
