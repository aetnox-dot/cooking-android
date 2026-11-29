package com.aetnox.cooking.data.remote

import com.aetnox.cooking.data.remote.model.ApiErrorResponse
import com.aetnox.cooking.data.remote.model.AppConfigResponse
import com.aetnox.cooking.data.remote.model.AuthGoogleRequest
import com.aetnox.cooking.data.remote.model.AuthResponse
import com.aetnox.cooking.data.remote.model.ConfigFeaturesDto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleAuthModelsTest {

    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    @Test
    fun testAuthGoogleRequestSerialization() {
        val request = AuthGoogleRequest(
            idToken = "test_jwt_id_token",
            evictOldest = null
        )
        val encoded = json.encodeToString(AuthGoogleRequest.serializer(), request)
        assertTrue(encoded.contains("\"id_token\":\"test_jwt_id_token\""))
        assertFalse(encoded.contains("device"))
        assertFalse(encoded.contains("evict_oldest"))

        val decoded = json.decodeFromString(AuthGoogleRequest.serializer(), encoded)
        assertEquals(request.idToken, decoded.idToken)
        assertNull(decoded.evictOldest)
    }

    @Test
    fun testAuthGoogleRequestEvictOldest() {
        val request = AuthGoogleRequest(idToken = "sample_token", evictOldest = true)
        val encoded = json.encodeToString(AuthGoogleRequest.serializer(), request)
        assertTrue(encoded.contains("\"evict_oldest\":true"))
        val decoded = json.decodeFromString(AuthGoogleRequest.serializer(), encoded)
        assertEquals("sample_token", decoded.idToken)
        assertEquals(true, decoded.evictOldest)
    }

    @Test
    fun testConfigFeaturesGoogleAuthFlag() {
        val jsonDefault = """{}"""
        val parsedDefault = json.decodeFromString(ConfigFeaturesDto.serializer(), jsonDefault)
        assertFalse(parsedDefault.googleAuthEnabled)

        val jsonEnabled = """{"google_auth_enabled": true}"""
        val parsedEnabled = json.decodeFromString(ConfigFeaturesDto.serializer(), jsonEnabled)
        assertTrue(parsedEnabled.googleAuthEnabled)
    }

    @Test
    fun testAuthResponseMatchesServerContract() {
        val rawResponse = """
            {
              "success": true,
              "session_token": "sess_tok_999",
              "account_id": "acc_user_1",
              "plan_level": 2,
              "subscription_until": 1799999999,
              "author_slug": "ivan-petrov"
            }
        """.trimIndent()
        val parsed = json.decodeFromString(AuthResponse.serializer(), rawResponse)
        assertTrue(parsed.success)
        assertEquals("sess_tok_999", parsed.sessionToken)
        assertEquals("acc_user_1", parsed.accountId)
        assertEquals(2, parsed.planLevel)
        assertEquals("ivan-petrov", parsed.authorSlug)
    }

    @Test
    fun testUserStatusResponseParsesAuthorSlugAndGoogleProfile() {
        val raw = """
            {
              "account_id": "acc_user_1",
              "plan_level": 2,
              "plan_name": "Шеф",
              "subscription_until": 1799999999,
              "subscription_active": true,
              "is_quarantined": false,
              "author_slug": "ivan-petrov",
              "google_linked": true,
              "email": "ivan@example.com",
              "quotas": {},
              "features": { "allow_photos": true, "max_agent_depth": 2 }
            }
        """.trimIndent()
        val parsed = json.decodeFromString(com.aetnox.cooking.data.remote.model.UserStatusResponse.serializer(), raw)
        assertEquals("ivan-petrov", parsed.authorSlug)
        assertEquals(true, parsed.googleLinked)
        assertEquals("ivan@example.com", parsed.email)
    }

    @Test
    fun testMaintenanceNestedFormatParsing() {
        // Сервер шлёт флаги модулей ВЛОЖЕННЫМИ в "modules" (§5.1 документации).
        val raw = """
            {
              "min_version_code": 185,
              "latest_version_code": 185,
              "update_url": "",
              "maintenance_active": false,
              "maintenance": {
                "global": false,
                "message": "Обновляем сервер",
                "modules": { "ai_search": true, "cloud_rating": true }
              }
            }
        """.trimIndent()
        val parsed = json.decodeFromString(AppConfigResponse.serializer(), raw)
        val maintenance = parsed.maintenance
        assertTrue(maintenance != null)
        assertFalse(maintenance!!.global)
        assertEquals("Обновляем сервер", maintenance.message)
        assertTrue(maintenance.modules.aiSearch)
        assertTrue(maintenance.modules.cloudRating)
        assertFalse(maintenance.modules.auth)
        assertFalse(maintenance.modules.cloudCatalog)
        assertFalse(maintenance.modules.aiParse)
        assertFalse(maintenance.modules.aiAssistant)
        assertFalse(maintenance.modules.cloudPublish)
    }

    @Test
    fun testMaintenanceDefaultsAreFalse() {
        val parsed = json.decodeFromString(
            com.aetnox.cooking.data.remote.model.MaintenanceModulesDto.serializer(),
            """{"global": false}"""
        )
        assertFalse(parsed.global)
        assertFalse(parsed.modules.auth)
        assertFalse(parsed.modules.aiSearch)
        assertNull(parsed.message)
    }

    @Test
    fun testGlobalMaintenance503BodyParsing() {
        // Глобальные техработы: 503 тело содержит ТОЛЬКО message (без "error").
        val raw = """
            {
              "success": false,
              "error_code": "MAINTENANCE",
              "message": "Технические работы: обновление сервера"
            }
        """.trimIndent()
        val parsed = json.decodeFromString(ApiErrorResponse.serializer(), raw)
        assertEquals("MAINTENANCE", parsed.errorCode)
        assertEquals("Технические работы: обновление сервера", parsed.message)
        assertNull(parsed.error)
        assertNull(parsed.module)
    }

    @Test
    fun testModuleMaintenance503BodyParsing() {
        val raw = """
            {
              "success": false,
              "error": "This module is under maintenance. Please try again later.",
              "error_code": "MAINTENANCE",
              "module": "ai_search",
              "message": "This module is under maintenance. Please try again later."
            }
        """.trimIndent()
        val parsed = json.decodeFromString(ApiErrorResponse.serializer(), raw)
        assertEquals("MAINTENANCE", parsed.errorCode)
        assertEquals("ai_search", parsed.module)
        assertEquals("This module is under maintenance. Please try again later.", parsed.message)
    }

    @Test
    fun testAppConfigParsesAnnouncementAndMaintenanceMessage() {
        val raw = """
            {
              "min_version_code": 185,
              "latest_version_code": 190,
              "update_url": "https://example.com/app.apk",
              "maintenance_active": true,
              "maintenance_message": "Плановые работы до 18:00",
              "announcement": {
                "id": "ann_2026_11",
                "title": "Важное обновление",
                "body": "Добавлена поддержка оффлайн-сообщений",
                "type": "warning",
                "min_app_version": 180,
                "max_app_version": 220,
                "created_at": 1764300000
              }
            }
        """.trimIndent()
        val parsed = json.decodeFromString(AppConfigResponse.serializer(), raw)
        assertTrue(parsed.maintenanceActive)
        assertEquals("Плановые работы до 18:00", parsed.maintenanceMessage)
        val ann = parsed.announcement
        assertTrue(ann != null)
        assertEquals("ann_2026_11", ann!!.id)
        assertEquals("Важное обновление", ann.title)
        assertEquals("Добавлена поддержка оффлайн-сообщений", ann.body)
        assertEquals("warning", ann.type)
        assertEquals(180, ann.minAppVersion)
        assertEquals(220, ann.maxAppVersion)
        assertEquals(1764300000L, ann.createdAt)
    }

    @Test
    fun testServerAnnouncementDefaults() {
        val raw = """
            {
              "id": "ann_default",
              "title": "Новость",
              "body": "Текст новости"
            }
        """.trimIndent()
        val ann = json.decodeFromString(com.aetnox.cooking.data.remote.model.ServerAnnouncementDto.serializer(), raw)
        assertEquals("ann_default", ann.id)
        assertEquals("info", ann.type)
        assertNull(ann.minAppVersion)
        assertNull(ann.maxAppVersion)
        assertNull(ann.createdAt)
    }

    @Test
    fun testWebClientIdDefault() {
        val clientId = GoogleAuthHelper.getWebClientId()
        assertEquals("602114875689-81b051g5uv7b7srmsms5j6p54al1uccj.apps.googleusercontent.com", clientId)
    }
}
