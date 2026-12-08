package com.aetnox.cooking.domain.translation

import com.aetnox.cooking.data.entity.IngredientEntity
import com.aetnox.cooking.data.entity.RecipeEntity
import com.aetnox.cooking.data.entity.StepEntity
import com.aetnox.cooking.data.remote.BackendClient
import com.aetnox.cooking.data.remote.model.AuthResponse
import com.aetnox.cooking.data.remote.model.RecipeTranslateResponse
import com.aetnox.cooking.data.remote.model.UserStatusResponse
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TranslationGatewayTest {

    @Test
    fun `maskProtectedTokensAsNotranslate wraps refs timers and quantities`() {
        val step = "Смешать @[#1|Мука] (200 г) и варить #[10min|на среднем огне] при 180°C."
        val (masked, map) = RecipeTranslator.maskProtectedTokensAsNotranslate(step)

        assertTrue(masked.contains("<span class=\"notranslate\">__TOK_0__</span>"))
        assertTrue(map.values.any { it == "@[#1|Мука]" })
        assertTrue(map.values.any { it == "200 г" })
        assertTrue(map.values.any { it == "#[10min|на среднем огне]" })
        assertTrue(map.values.any { it.contains("180°C") })
    }

    @Test
    fun `unmaskNotranslateTokens restores refs timers quantities and decodes html entities`() {
        val step = "Выпекать @[#1|Тесто] 200 г при 180°C и #[15min|остудить]"
        val (masked, map) = RecipeTranslator.maskProtectedTokensAsNotranslate(step)

        // Имитация ответа Google Apps Script / MyMemory с HTML-сущностями и перестановкой пробелов
        val serverTranslated = masked
            .replace("Выпекать", "Bake &amp; &quot;cool&quot;")
            .replace("и", "and")
            .replace("<span class=\"notranslate\">", "<span class='notranslate'> ")
            .replace("</span>", " </span>")

        val restored = RecipeTranslator.unmaskNotranslateTokens(
            text = serverTranslated,
            map = map,
            ingredientTranslations = mapOf(1 to "Dough"),
            timerLabelTranslations = mapOf("остудить" to "cool down"),
            targetLanguage = "en"
        )

        assertFalse(restored.contains("<span"))
        assertFalse(restored.contains("&quot;"))
        assertTrue(restored.contains("Bake & \"cool\""))
        assertTrue(restored.contains("@[#1|Dough]"))
        assertTrue(restored.contains("200 g"))
        assertTrue(restored.contains("180°C"))
        assertTrue(restored.contains("#[15min|cool down]"))
    }

    @Test
    fun `decodeHtmlEntities handles common named and numeric entities`() {
        val raw = "Chef&#39;s &quot;Special&quot; &amp; 180&#176;C &#x2014; ok"
        val decoded = RecipeTranslator.decodeHtmlEntities(raw)
        assertEquals("Chef's \"Special\" & 180°C — ok", decoded)
    }

    @Test
    fun `auth and user status DTOs parse analytics fields and stay backward compatible`() {
        val authJson = """
            {
              "success": true,
              "session_token": "tok_123",
              "account_id": "google_1",
              "plan_level": 2,
              "subscription_until": 0,
              "analytics_level": "full",
              "has_explicit_choice": false
            }
        """.trimIndent()
        val auth = BackendClient.json.decodeFromString(AuthResponse.serializer(), authJson)
        assertEquals("full", auth.analyticsLevel)
        assertEquals(false, auth.hasExplicitChoice)

        val legacyStatusJson = """
            {
              "account_id": "google_1",
              "plan_level": 1,
              "plan_name": "Free",
              "subscription_until": 0,
              "is_quarantined": false,
              "quotas": {},
              "features": { "allow_photos": false, "max_agent_depth": 3 }
            }
        """.trimIndent()
        val legacyStatus = BackendClient.json.decodeFromString(UserStatusResponse.serializer(), legacyStatusJson)
        assertEquals(null, legacyStatus.analyticsLevel)
        assertEquals(null, legacyStatus.hasExplicitChoice)
    }

    @Test
    fun `translate response DTO parses gateway payload`() {
        val respJson = """
            {
              "success": true,
              "cached": true,
              "recipe_id": "rec_123",
              "provider": "d1_cache",
              "target_lang": "en",
              "source_lang": "auto",
              "remaining_today": 42,
              "translated": {
                "title": "Honey Cake",
                "steps": ["Mix <span class=\"notranslate\">__TOK_0__</span>"]
              }
            }
        """.trimIndent()
        val resp = BackendClient.json.decodeFromString(RecipeTranslateResponse.serializer(), respJson)
        assertTrue(resp.cached)
        assertEquals(42, resp.remainingToday)
        assertEquals("Honey Cake", resp.effectiveTranslation?.title)
    }

    @Test
    fun `buildGatewaySubRequests isolates foreign fields and sets explicit sourceLang for mixed cloud recipe`() = runBlocking {
        val recipe = RecipeEntity(
            id = 1L,
            recipeId = "rcp_mixed",
            title = "Roasted Tomato Soup",
            description = "Густой ароматный суп на каждый день",
            yieldUnit = "порций"
        )
        val ingredients = listOf(
            IngredientEntity(recipeId = 1L, refId = 1, name = "tomatoes", amount = 500.0, unit = "g"),
            IngredientEntity(recipeId = 1L, refId = 2, name = "чеснок", amount = 2.0, unit = "шт")
        )
        val steps = listOf(
            StepEntity(recipeId = 1L, stepNumber = 1, instructionText = "Нарежьте @[#1|tomatoes] и обжарьте с @[#2|чеснок].")
        )
        val maskedSteps = steps.map { RecipeTranslator.maskProtectedTokensAsNotranslate(it.instructionText).first }

        // Перевод смешанного рецепта на русский: на сервер уходят только EN title и EN ингредиент, RU шаги не уходят
        val ruSubs = RecipeTranslator.buildGatewaySubRequests(
            recipeId = "rcp_mixed",
            baseContentHash = "basehash123",
            targetLanguage = "ru",
            translateTags = false,
            recipe = recipe,
            ingredients = ingredients,
            steps = steps,
            maskedStepTexts = maskedSteps,
            descMasked = recipe.description,
            notesMasked = "",
            postCookMasked = "",
            rawNotesMasked = "",
            timerLabels = emptyList(),
            tags = emptyList(),
            fallbackForeignLang = "en"
        )

        assertEquals(1, ruSubs.size)
        val ruSub = ruSubs.first()
        assertEquals("en", ruSub.sourceLang)
        assertEquals("en", ruSub.request.sourceLang)
        assertEquals("ru", ruSub.request.targetLang)
        assertNotEquals("basehash123", ruSub.request.contentHash)
        assertTrue(ruSub.hasTitle)
        assertFalse(ruSub.hasDescription)
        assertEquals("Roasted Tomato Soup", ruSub.request.recipe.title)
        assertEquals(1, ruSub.request.recipe.ingredients.size)
        assertEquals("tomatoes", ruSub.request.recipe.ingredients.first().name)
        assertTrue(ruSub.stepIndices.isEmpty())
        assertTrue(ruSub.request.recipe.steps.isEmpty())

        // Перевод того же смешанного рецепта на английский: уходят только RU поля
        val enSubs = RecipeTranslator.buildGatewaySubRequests(
            recipeId = "rcp_mixed",
            baseContentHash = "basehash123",
            targetLanguage = "en",
            translateTags = false,
            recipe = recipe,
            ingredients = ingredients,
            steps = steps,
            maskedStepTexts = maskedSteps,
            descMasked = recipe.description,
            notesMasked = "",
            postCookMasked = "",
            rawNotesMasked = "",
            timerLabels = emptyList(),
            tags = emptyList(),
            fallbackForeignLang = "ru"
        )

        assertEquals(1, enSubs.size)
        val enSub = enSubs.first()
        assertEquals("ru", enSub.sourceLang)
        assertEquals("ru", enSub.request.sourceLang)
        assertEquals("en", enSub.request.targetLang)
        assertFalse(enSub.hasTitle)
        assertTrue(enSub.hasDescription)
        assertEquals(1, enSub.request.recipe.ingredients.size)
        assertEquals("чеснок", enSub.request.recipe.ingredients.first().name)
        assertEquals(listOf(0), enSub.stepIndices)
        assertEquals(1, enSub.request.recipe.steps.size)
    }

    @Test
    fun `isStaleUnchangedTranslation detects broken identity cache when foreign fields exist`() = runBlocking {
        val recipe = RecipeEntity(id = 1L, title = "Roasted Tomato Soup")
        val ingredients = listOf(IngredientEntity(recipeId = 1L, name = "tomatoes"))
        val steps = listOf(StepEntity(recipeId = 1L, stepNumber = 1, instructionText = "Нарежьте помидоры."))

        val brokenCache = TranslatedRecipeResult(
            titleEn = "Roasted Tomato Soup",
            descriptionEn = "",
            ingredientsEn = listOf("tomatoes"),
            stepsEn = listOf("Нарежьте помидоры."),
            tagsEn = emptyList()
        )
        assertTrue(RecipeTranslator.isStaleUnchangedTranslation(recipe, ingredients, steps, brokenCache, "ru"))

        val validCache = brokenCache.copy(
            titleEn = "Жареный томатный суп",
            ingredientsEn = listOf("помидоры")
        )
        assertFalse(RecipeTranslator.isStaleUnchangedTranslation(recipe, ingredients, steps, validCache, "ru"))
    }
}
