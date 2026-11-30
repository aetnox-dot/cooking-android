package com.aetnox.cooking

import com.aetnox.cooking.data.entity.IngredientEntity
import com.aetnox.cooking.domain.parser.RecipeImportParser
import com.aetnox.cooking.domain.parser.StepSegment
import com.aetnox.cooking.domain.parser.StepTokenParser
import com.aetnox.cooking.domain.translation.RecipeTranslator.toSentenceCaseIfAllCaps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CookinV2FeaturesTest {

    @Test
    fun `step token parser resolves refId even after ingredient reorder`() {
        val reorderedIngredients = listOf(
            IngredientEntity(id = 1, recipeId = 1, refId = 2, name = "Сливочное масло", orderIndex = 0),
            IngredientEntity(id = 2, recipeId = 1, refId = 1, name = "Тёмный шоколад", orderIndex = 1)
        )
        val segments = StepTokenParser.parseSegments("Растопить @[#1] и @[#2]", reorderedIngredients)
        val ingSegments = segments.filterIsInstance<StepSegment.IngredientTokenSegment>()
        assertEquals(2, ingSegments.size)
        assertEquals("Тёмный шоколад", ingSegments[0].ingredientName)
        assertEquals(1, ingSegments[0].refId)
        assertEquals("Сливочное масло", ingSegments[1].ingredientName)
        assertEquals(2, ingSegments[1].refId)
    }

    @Test
    fun `removing ingredient replaces refId token with plain text name`() {
        val updated = StepTokenParser.replaceRefTokenWithName(
            stepText = "Добавить @[#3] в сотейник и помешать",
            refId = 3,
            fallbackName = "Сулугуни"
        )
        assertEquals("Добавить Сулугуни в сотейник и помешать", updated)
    }

    @Test
    fun `migrate legacy name tokens converts to refId tokens`() {
        val ingredients = listOf(
            IngredientEntity(id = 1, recipeId = 1, refId = 1, name = "Мука", groupName = "Тесто", orderIndex = 0),
            IngredientEntity(id = 2, recipeId = 1, refId = 2, name = "Сахар", groupName = "Крем", orderIndex = 1)
        )
        val migrated = StepTokenParser.migrateStepTokensToRefIds(
            stepText = "Смешать @[Мука (Тесто)] и @[Сахар]",
            ingredients = ingredients
        )
        assertEquals("Смешать @[#1] и @[#2]", migrated)
    }

    @Test
    fun `json import without refId assigns 1 to N and migrates step tokens`() {
        val json = """
            {
              "title": "Омлет",
              "description": "Быстрый завтрак за 5 минут",
              "ingredients": [
                { "name": "Яйца", "amount": 3, "unit": "шт" },
                { "name": "Молоко", "amount": 50, "unit": "мл" }
              ],
              "steps": [
                "Взбить @[Яйца] с @[Молоко]"
              ]
            }
        """.trimIndent()

        val parsed = RecipeImportParser.parse(json)
        assertEquals("Быстрый завтрак за 5 минут", parsed.recipe.description)
        assertEquals(listOf(1, 2), parsed.ingredients.map { it.refId })
        assertEquals("Взбить @[#1] с @[#2]", parsed.steps.first().instructionText)
    }

    @Test
    fun `all caps title converts to sentence case`() {
        assertEquals("Шоколадный брауни", "ШОКОЛАДНЫЙ БРАУНИ".toSentenceCaseIfAllCaps())
        assertEquals("Chocolate Brownie", "Chocolate Brownie".toSentenceCaseIfAllCaps())
        assertTrue("123".toSentenceCaseIfAllCaps() == "123")
    }

    @Test
    fun `unmaskProtectedTokens recovers lowercase and spaced placeholders from LLM`() {
        val originalText = "Смешать @[#1|Бананы] и 100 г масла, запекать при 180°C"
        val (masked, map) = com.aetnox.cooking.domain.translation.RecipeTranslator.maskProtectedTokens(originalText)
        
        // Модель может вернуть плейсхолдеры в нижнем регистре или с пробелами:
        val llmOutput = "Mix __tok_0__ and __tok_1__ of butter, bake at __ tok_2 __"
        val ingTranslations = mapOf(1 to "Bananas")
        val restored = com.aetnox.cooking.domain.translation.RecipeTranslator.unmaskProtectedTokens(
            text = llmOutput,
            map = map,
            ingredientTranslations = ingTranslations
        )

        assertEquals("Mix @[#1|Bananas] and 100 г of butter, bake at 180°C", restored)
    }

    @Test
    fun `maskProtectedTokens cleans up orphaned placeholders from corrupted steps`() {
        val corrupted = "Три банана __tok_0__ месили с маслом __tok_1__"
        val (masked, _) = com.aetnox.cooking.domain.translation.RecipeTranslator.maskProtectedTokens(corrupted)
        assertTrue(!masked.contains("__tok_0__"))
        assertTrue(!masked.contains("__tok_1__"))
    }

    @Test
    fun `unmaskProtectedTokens translates legacy refs, timer labels and handles cyrillic homoglyphs`() {
        val original = "Добавить @[Мука (Тесто)] и @{Сахар}, поставить #[15min|Выпекать/5min|Остудить]"
        val (_, map) = com.aetnox.cooking.domain.translation.RecipeTranslator.maskProtectedTokens(original)
        // Имитация искажения плейсхолдеров ML Kit (кириллица ТОК + одиночное подчёркивание)
        val mlKitOut = "Add _ТОК_0__ and __TOK_1__, set __ток_2__"
        val restored = com.aetnox.cooking.domain.translation.RecipeTranslator.unmaskProtectedTokens(
            text = mlKitOut,
            map = map,
            legacyIngredientTranslations = mapOf("мука" to "Flour", "сахар" to "Sugar"),
            legacyGroupTranslations = mapOf("тесто" to "Dough"),
            timerLabelTranslations = mapOf("Выпекать" to "Bake", "Остудить" to "Cool")
        )
        assertEquals("Add @[Flour (Dough)] and @[Sugar], set #[15min|Bake/5min|Cool]", restored)
    }

    @Test
    fun `parseHyMtOutput ignores non-key prefixes like In or So inside steps`() {
        val raw = """
            T: Apple Pie
            I0: Apples
            N0: peeled and sliced
            C0: Filling
            S1: Peel apples.
            In: a bowl, mix sugar.
            So: bake it well.
            G0: dessert
            CH: Convection
            CT: 180°C
            CM: 30 min
            CR: Golden crust
            NT: Serve warm
            PN: Great with ice cream
        """.trimIndent()
        val parsed = com.aetnox.cooking.domain.translation.RecipeTranslator.parseHyMtOutput(raw)
        assertEquals("Apple Pie", parsed["T"])
        assertEquals("Apples", parsed["I0"])
        assertEquals("peeled and sliced", parsed["N0"])
        assertEquals("Filling", parsed["C0"])
        assertEquals("Peel apples. In: a bowl, mix sugar. So: bake it well.", parsed["S1"])
        assertEquals("dessert", parsed["G0"])
        assertEquals("Convection", parsed["CH"])
        assertEquals("180°C", parsed["CT"])
        assertEquals("30 min", parsed["CM"])
        assertEquals("Golden crust", parsed["CR"])
        assertEquals("Serve warm", parsed["NT"])
        assertEquals("Great with ice cream", parsed["PN"])
    }
}
