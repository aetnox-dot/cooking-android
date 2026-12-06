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

    @Test
    fun `translateCulinaryUnit and unmaskProtectedTokens translate units across RU and EN`() {
        val tr = com.aetnox.cooking.domain.translation.RecipeTranslator
        assertEquals("g", tr.translateCulinaryUnit("г", "en"))
        assertEquals("ст. л.", tr.translateCulinaryUnit("tbsp", "ru"))
        assertEquals("servings", tr.translateCulinaryUnit("порций", "en"))
        assertEquals("шт.", tr.translateCulinaryUnit("pcs", "ru"))

        val original = "Смешать @[#1|Мука] 200 г и 1 ч. л. ванили при 180°C на 15 мин"
        val (_, map) = tr.maskProtectedTokens(original)
        val rawEn = "Mix __TOK_0__ __TOK_1__ and __TOK_2__ of vanilla at __TOK_3__ for __TOK_4__"
        val restoredEn = tr.unmaskProtectedTokens(
            text = rawEn,
            map = map,
            ingredientTranslations = mapOf(1 to "Flour"),
            targetLanguage = "en"
        )
        assertEquals("Mix @[#1|Flour] 200 g and 1 tsp of vanilla at 180°C for 15 min", restoredEn)
    }

    @Test
    fun `parseHyMtOutput supports YU, U0 and RN fields`() {
        val raw = """
            T: Honey Cake
            YU: servings
            U0: cup
            RN: Original draft
        """.trimIndent()
        val parsed = com.aetnox.cooking.domain.translation.RecipeTranslator.parseHyMtOutput(raw)
        assertEquals("Honey Cake", parsed["T"])
        assertEquals("servings", parsed["YU"])
        assertEquals("cup", parsed["U0"])
        assertEquals("Original draft", parsed["RN"])
    }

    @Test
    fun `title translation helpers normalize Title Case and detect untranslated titles`() {
        val tr = com.aetnox.cooking.domain.translation.RecipeTranslator
        assertEquals(
            "Honey mustard chicken",
            with(tr) { "Honey Mustard Chicken".toTitleTranslationFallbackCase() }
        )
        assertEquals(
            "Classic apple pie",
            with(tr) { "CLASSIC APPLE PIE".toTitleTranslationFallbackCase() }
        )
        assertTrue(tr.needsFurtherTranslation("Honey Cake", "Honey Cake", "ru"))
        assertTrue(tr.needsFurtherTranslation("Cake \"Wousy Pai\"", "Cake \"Wousy Pai\"", "ru"))
        org.junit.Assert.assertFalse(tr.needsFurtherTranslation("Медовый торт", "Honey Cake", "ru"))
        assertTrue(tr.needsFurtherTranslation("Медовый торт", "Медовый торт", "en"))
        org.junit.Assert.assertFalse(tr.needsFurtherTranslation("Honey Cake", "Медовый торт", "en"))
    }

    @Test
    fun `HyTranslationModelManager parses Content-Range and hashes file accurately`() {
        val mgr = com.aetnox.cooking.domain.translation.HyTranslationModelManager
        assertEquals(600_534_880L, mgr.parseContentRangeTotal("bytes 1048576-600534879/600534880"))
        org.junit.Assert.assertNull(mgr.parseContentRangeTotal("bytes 0-100/*"))
        org.junit.Assert.assertNull(mgr.parseContentRangeTotal(null))

        val tmp = java.io.File.createTempFile("hymt_test", ".bin")
        try {
            tmp.writeText("abc")
            assertEquals(
                "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                mgr.computeFileSha256(tmp)
            )
        } finally {
            tmp.delete()
        }
    }

    @Test
    fun `language detection helpers strip tokens, ignore tags, and infer short scripts`() {
        val tr = com.aetnox.cooking.domain.translation.RecipeTranslator

        assertEquals(
            "Добавить и поставить на",
            tr.stripTokensForLanguageDetection("Добавить @[#1|Бананы] и поставить #[10min|Выпекать] на 180°C")
        )
        assertEquals(
            "Добавить и",
            tr.stripPlaceholdersForDetection("Добавить __TOK_0__ и __tok_1__")
        )

        assertEquals("en", tr.inferScriptLanguage("Salt", "ru"))
        assertEquals("en", tr.inferScriptLanguage("Bake", "ru"))
        assertEquals("en", tr.inferScriptLanguage("Торт Red Velvet", "ru"))
        assertEquals("ru", tr.inferScriptLanguage("Остыть", "en"))
        org.junit.Assert.assertNull(tr.inferScriptLanguage("Соль", "ru"))
        org.junit.Assert.assertNull(tr.inferScriptLanguage("Salt", "en"))

        val recipeWithTagsOnlyForeign = com.aetnox.cooking.data.relation.RecipeWithDetails(
            recipe = com.aetnox.cooking.data.entity.RecipeEntity(
                id = 1L,
                title = "Медовый торт",
                description = "Классический торт",
                chefHeatingType = "Верх-низ",
                notes = "Подавать охлаждённым"
            ),
            ingredients = listOf(
                com.aetnox.cooking.data.entity.IngredientEntity(
                    recipeId = 1L,
                    name = "Мука",
                    note = "просеянная",
                    groupName = "Тесто"
                )
            ),
            steps = listOf(
                com.aetnox.cooking.data.entity.StepEntity(
                    recipeId = 1L,
                    stepNumber = 1,
                    instructionText = "Выпекать @[#1|Мука] #[20min|До румяности]"
                )
            ),
            tags = listOf(
                com.aetnox.cooking.data.entity.TagEntity(id = 1L, name = "cake"),
                com.aetnox.cooking.data.entity.TagEntity(id = 2L, name = "dessert")
            )
        )
        val probeBlocks = tr.extractRecipeLanguageProbeBlocks(recipeWithTagsOnlyForeign)
        assertTrue(probeBlocks.any { it.contains("Медовый торт") })
        assertTrue(probeBlocks.any { it.contains("До румяности") })
        assertTrue(probeBlocks.any { it.contains("Верх-низ") })
        assertTrue(probeBlocks.any { it.contains("Подавать охлаждённым") })
        assertTrue(probeBlocks.none { it == "cake" || it == "dessert" })
    }

    @Test
    fun `translateCulinaryUnit returns null for non ru-en target and parseHyMtOutput handles SU and L keys`() {
        val tr = com.aetnox.cooking.domain.translation.RecipeTranslator
        assertEquals("g", tr.translateCulinaryUnit("г", "en"))
        assertEquals("г", tr.translateCulinaryUnit("g", "ru"))
        org.junit.Assert.assertNull(tr.translateCulinaryUnit("г", "de"))
        org.junit.Assert.assertNull(tr.translateCulinaryUnit("tbsp", "fr"))

        val parsed = tr.parseHyMtOutput(
            """
            T: Honey Cake
            SU0: cup
            L0: First paragraph
            L1: Second paragraph
            """.trimIndent()
        )
        assertEquals("Honey Cake", parsed["T"])
        assertEquals("cup", parsed["SU0"])
        assertEquals("First paragraph", parsed["L0"])
        assertEquals("Second paragraph", parsed["L1"])
    }
}
