package com.aetnox.cooking.domain.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StepTokenParserTest {

    @Test
    fun testTokenInsertion() {
        val initialText = "Смешайте в миске."
        val (newText, newCursor) = StepTokenParser.insertToken(
            text = initialText,
            selectionStart = 9,
            ingredientName = "Мука"
        )

        assertEquals("Смешайте @[Мука] в миске.", newText)
        assertEquals(17, newCursor)
    }

    @Test
    fun testParseSegments() {
        val stepText = "Добавьте @[Мука] и замесите тесто."
        val segments = StepTokenParser.parseSegments(stepText)

        assertEquals(3, segments.size)
        assertTrue(segments[0] is StepSegment.TextSegment)
        assertEquals("Добавьте ", (segments[0] as StepSegment.TextSegment).text)

        assertTrue(segments[1] is StepSegment.IngredientTokenSegment)
        assertEquals("Мука", (segments[1] as StepSegment.IngredientTokenSegment).ingredientName)

        assertTrue(segments[2] is StepSegment.TextSegment)
        assertEquals(" и замесите тесто.", (segments[2] as StepSegment.TextSegment).text)
    }

    @Test
    fun testSampleDataTokensParsing() {
        val samplePayload = com.aetnox.cooking.data.database.SampleData.createSampleRecipeData()
        val allStepTokens = samplePayload.steps.flatMap { step ->
            StepTokenParser.extractIngredientNames(step.instructionText)
        }

        assertTrue("Sample recipe must contain ingredient tokens", allStepTokens.isNotEmpty())
        assertEquals(11, allStepTokens.size)

        // Check each token matches an ingredient in sample payload
        val ingredientDisplayNames = samplePayload.ingredients.flatMap { ing ->
            listOf(
                if (ing.groupName.isNotBlank()) "${ing.name} (${ing.groupName})" else ing.name,
                "#${ing.refId}"
            )
        }

        for (token in allStepTokens) {
            assertTrue(
                "Token '$token' should match an ingredient display name",
                ingredientDisplayNames.contains(token)
            )
        }
    }

    @Test
    fun testFormatForPlainTextCleanTokens() {
        val raw = "Всыпьте @[Мука] в @{Миска} и выпекайте #[15 мин|До золотистости / 5 мин|Остудить]."
        val ruFormatted = StepTokenParser.formatForPlainText(raw, isEnglish = false)
        assertTrue(!ruFormatted.contains("@["))
        assertTrue(!ruFormatted.contains("@{"))
        assertTrue(!ruFormatted.contains("#["))
        assertTrue(ruFormatted.contains("Мука"))
        assertTrue(ruFormatted.contains("Миска"))
        assertTrue(ruFormatted.contains("15 мин"))
        assertTrue(ruFormatted.contains("5 мин"))

        val singleTimer = "Варите #[90 сек|Соус] на слабом огне."
        val enFormatted = StepTokenParser.formatForPlainText(singleTimer, isEnglish = true)
        assertTrue(enFormatted.contains("1 min 30 sec"))
        assertTrue(enFormatted.contains("Соус"))
    }

    @Test
    fun testExtractCommandTimerSeconds() {
        assertTrue(StepTokenParser.hasCommandTimer("Варите #[15min]"))
        assertEquals(900, StepTokenParser.extractFirstCommandTimerSeconds("Варите #[15min]"))
        assertEquals(5400, StepTokenParser.extractFirstCommandTimerSeconds("Запекайте #[1h30min|Духовка]"))
        assertEquals(45, StepTokenParser.extractFirstCommandTimerSeconds("Взбейте #[45sec]"))
        assertEquals(600, StepTokenParser.extractFirstCommandTimerSeconds("Шаги #[10 мин|Соус / 5 мин]"))
        assertTrue(!StepTokenParser.hasCommandTimer("Варите 15 минут без токена"))
        assertEquals(null, StepTokenParser.extractFirstCommandTimerSeconds("Варите 15 минут без токена"))
    }
}
