package com.aetnox.cooking.domain.exporter

import com.aetnox.cooking.data.entity.IngredientEntity
import com.aetnox.cooking.data.entity.RecipeEntity
import com.aetnox.cooking.data.entity.StepEntity
import com.aetnox.cooking.data.entity.TagEntity
import com.aetnox.cooking.data.relation.RecipeWithDetails
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeExporterTest {

    @Test
    fun testExportAndImportDatabaseRoundtrip() {
        val recipe = RecipeEntity(
            id = 1,
            title = "Омлет с сыром",
            prepTimeMinutes = 5,
            cookTimeMinutes = 10,
            baseServings = 2.0,
            yieldUnit = "порции"
        )
        val ingredients = listOf(
            IngredientEntity(id = 1, recipeId = 1, name = "Яйца", amount = 3.0, unit = "шт"),
            IngredientEntity(id = 2, recipeId = 1, name = "Сыр", amount = 50.0, unit = "г")
        )
        val steps = listOf(
            StepEntity(id = 1, recipeId = 1, stepNumber = 1, instructionText = "Взбейте яйца.")
        )
        val tags = listOf(TagEntity(id = 1, name = "Завтрак"))

        val details = RecipeWithDetails(recipe, ingredients, steps, tags)

        val jsonStr = RecipeExporter.exportDatabaseToJson(listOf(details))
        val dbExport = RecipeExporter.importDatabaseFromJson(jsonStr)

        assertEquals(1, dbExport.recipes.size)
        val exp = dbExport.recipes[0]
        assertEquals("Омлет с сыром", exp.title)
        assertEquals(2, exp.ingredients.size)
        assertEquals("Яйца", exp.ingredients[0].name)
        assertEquals(1, exp.steps.size)
        assertEquals(1, exp.tags.size)
        assertEquals("Завтрак", exp.tags[0])
    }

    @Test
    fun testFormatHumanReadableText() {
        val recipe = RecipeEntity(
            id = 1,
            title = "Оладьи",
            baseServings = 4.0,
            yieldUnit = "порций"
        )
        val ingredients = listOf(
            IngredientEntity(id = 1, recipeId = 1, name = "Мука", amount = 250.0, unit = "г")
        )
        val steps = listOf(
            StepEntity(id = 1, recipeId = 1, stepNumber = 1, instructionText = "Смешайте ингредиенты.")
        )
        val details = RecipeWithDetails(recipe, ingredients, steps, emptyList())

        val text = RecipeExporter.formatHumanReadableText(details)
        assertTrue(text.contains("Оладьи"))
        assertTrue(text.contains("Мука"))
        assertTrue(text.contains("250"))
    }

    @Test
    fun testFormattedTextStylesScalingAndBatchJson() {
        val recipe = RecipeEntity(
            id = 2,
            title = "Сырники",
            prepTimeMinutes = 10,
            cookTimeMinutes = 15,
            baseServings = 2.0,
            yieldUnit = "порции",
            calories = 320.0,
            protein = 18.0,
            fat = 14.0,
            carbs = 28.0,
            chefHeatingType = "Средний огонь",
            notes = "Подавать со сметаной"
        )
        val ingredients = listOf(
            IngredientEntity(id = 1, recipeId = 2, name = "Творог", amount = 200.0, unit = "г", groupName = "Основа"),
            IngredientEntity(id = 2, recipeId = 2, name = "Сахар", amount = 1.0, unit = "ст.л", groupName = "Основа", note = "по вкусу")
        )
        val steps = listOf(
            StepEntity(id = 1, recipeId = 2, stepNumber = 1, instructionText = "Смешайте @[Творог] и обжарьте #[4 мин:С каждой стороны].")
        )
        val tags = listOf(TagEntity(id = 1, name = "Завтрак"))
        val details = RecipeWithDetails(recipe, ingredients, steps, tags)

        val md = RecipeExporter.formatHumanReadableText(
            recipeWithDetails = details,
            currentServings = 4.0,
            options = RecipeTextFormatOptions(
                style = RecipeTextStyle.MARKDOWN,
                useCheckboxes = true,
                includeNutrition = true,
                includeChefSheet = true,
                includeNotes = true,
                includeTags = true
            )
        )
        assertTrue(md.contains("# Сырники"))
        assertTrue(md.contains("400")) // scaled 2 -> 4 servings
        assertTrue(md.contains("- [ ] "))
        assertTrue(md.contains("320"))
        assertTrue(md.contains("Средний огонь"))
        assertTrue(!md.contains("#["))
        assertTrue(!md.contains("@["))

        val batchText = RecipeExporter.formatMultipleRecipesText(
            items = listOf(details to 2.0, details to 4.0),
            options = RecipeTextFormatOptions(style = RecipeTextStyle.COMPACT)
        )
        assertTrue(batchText.contains("Сырники"))
        assertTrue(batchText.contains("200"))
        assertTrue(batchText.contains("400"))
        assertTrue(batchText.contains("════════════════════"))

        val batchJson = RecipeExporter.exportMultipleRecipesToJson(listOf(details, details), prettyPrint = true)
        val imported = RecipeExporter.importDatabaseFromJson(batchJson)
        assertEquals(2, imported.recipes.size)
        assertEquals("Сырники", imported.recipes[0].title)
    }
}
