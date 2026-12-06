package com.aetnox.cooking.domain.exporter

import com.aetnox.cooking.data.entity.IngredientEntity
import com.aetnox.cooking.data.entity.RecipeEntity
import com.aetnox.cooking.data.relation.RecipeWithDetails
import com.aetnox.cooking.domain.converter.IngredientCategoryMapper
import com.aetnox.cooking.ui.util.CartManager
import com.aetnox.cooking.ui.util.CustomCartItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShoppingListExporterTest {

    @Test
    fun testGenerateShoppingListTextConsolidatesIngredients() {
        val recipe1 = RecipeWithDetails(
            recipe = RecipeEntity(id = 1, title = "Брауни", baseServings = 4.0),
            ingredients = listOf(
                IngredientEntity(recipeId = 1, name = "Мука", amount = 200.0, unit = "г", selectedUnit = "г", groupName = "Для теста"),
                IngredientEntity(recipeId = 1, name = "Сахар", amount = 150.0, unit = "г", selectedUnit = "г", groupName = "Для теста")
            ),
            steps = emptyList(),
            tags = emptyList()
        )

        val recipe2 = RecipeWithDetails(
            recipe = RecipeEntity(id = 2, title = "Печенье", baseServings = 4.0),
            ingredients = listOf(
                IngredientEntity(recipeId = 2, name = "Мука", amount = 100.0, unit = "г", selectedUnit = "г", groupName = "Для теста"),
                IngredientEntity(recipeId = 2, name = "Яйца", amount = 2.0, unit = "шт", selectedUnit = "шт", groupName = "Общие")
            ),
            steps = emptyList(),
            tags = emptyList()
        )

        val text = ShoppingListExporter.generateShoppingListText(listOf(recipe1, recipe2))

        assertTrue(text.contains("🛒 СПИСОК ПОКУПОК"))
        assertTrue(text.contains("«Брауни»"))
        assertTrue(text.contains("«Печенье»"))
        assertTrue(text.contains("[ ] Мука — 300 г"))
        assertTrue(text.contains("[ ] Сахар — 150 г"))
        assertTrue(text.contains("[ ] Яйца — 2 шт"))
    }

    @Test
    fun testPortionScalingAndCheckedState() {
        val recipe = RecipeWithDetails(
            recipe = RecipeEntity(id = 10, title = "Паста", baseServings = 2.0),
            ingredients = listOf(
                IngredientEntity(recipeId = 10, name = "Спагетти", amount = 200.0, unit = "г", selectedUnit = "г", groupName = "Бакалея")
            ),
            steps = emptyList(),
            tags = emptyList()
        )

        // Scale servings to 4 (multiplier = 2x)
        val servingsMap = mapOf(10L to 4.0)
        val checkedKeys = setOf("спагетти_г")

        val text = ShoppingListExporter.generateShoppingListText(
            recipes = listOf(recipe),
            recipeServingsMap = servingsMap,
            checkedKeys = checkedKeys
        )

        assertTrue(text.contains("[v] Спагетти — 400 г"))
    }

    @Test
    fun testCustomShoppingItems() {
        val customItems = listOf(
            CustomCartItem(name = "Бумажные салфетки", isChecked = false),
            CustomCartItem(name = "Сок", isChecked = true)
        )

        val text = ShoppingListExporter.generateShoppingListText(
            recipes = emptyList(),
            customItems = customItems
        )

        assertTrue(text.contains("📌 Свои покупки:"))
        assertTrue(text.contains("[ ] Бумажные салфетки"))
        assertTrue(text.contains("[v] Сок"))
    }

    @Test
    fun testGenerateRecipeGroupedShoppingListText() {
        val flour = IngredientEntity(
            id = 101,
            recipeId = 5,
            name = "Мука",
            amount = 200.0,
            unit = "г",
            selectedUnit = "г",
            note = "пшеничная",
            orderIndex = 0
        )
        val sugar = IngredientEntity(
            id = 102,
            recipeId = 5,
            name = "Сахар",
            amount = 100.0,
            unit = "г",
            selectedUnit = "г",
            orderIndex = 1
        )
        val recipe = RecipeWithDetails(
            recipe = RecipeEntity(id = 5, title = "Панкейки", baseServings = 2.0, yieldUnit = "порц."),
            ingredients = listOf(sugar, flour),
            steps = emptyList(),
            tags = emptyList()
        )
        val checkedKeys = setOf(CartManager.ingredientKey(5L, 101L, "Мука"))
        val customItems = listOf(
            CustomCartItem(name = "Салфетки", isChecked = false, quantity = "2 уп")
        )

        val text = ShoppingListExporter.generateRecipeGroupedShoppingListText(
            recipes = listOf(recipe),
            recipeServingsMap = mapOf(5L to 4.0),
            checkedKeys = checkedKeys,
            customItems = customItems,
            isEnglish = false
        )

        assertTrue(text.contains("🛒 СПИСОК ПОКУПОК"))
        assertTrue(text.contains("🍳 Панкейки (4"))
        assertTrue(text.contains("[v] Мука — 400 г (пшеничная)"))
        assertTrue(text.contains("[ ] Сахар — 200 г"))
        assertTrue(text.contains("📌 Свои покупки:"))
        assertTrue(text.contains("[ ] Салфетки — 2 уп"))
    }

    @Test
    fun testSmartCategoryMapperRuAndEnWithFallbackOther() {
        // Русский язык: сложные случаи и неоднозначности
        assertTrue(IngredientCategoryMapper.getCategoryForIngredient("Перец чёрный молотый", isEnglish = false).contains("Специи"))
        assertTrue(IngredientCategoryMapper.getCategoryForIngredient("Сладкий болгарский перец", isEnglish = false).contains("Овощи"))
        assertTrue(IngredientCategoryMapper.getCategoryForIngredient("Масло сливочное 82.5%", isEnglish = false).contains("Молочные"))
        assertTrue(IngredientCategoryMapper.getCategoryForIngredient("Масло оливковое extra virgin", isEnglish = false).contains("Специи"))
        assertTrue(IngredientCategoryMapper.getCategoryForIngredient("Свежая вишня без косточек", isEnglish = false).contains("Овощи"))
        assertTrue(IngredientCategoryMapper.getCategoryForIngredient("Кокосовое молоко", isEnglish = false).contains("Бакалея"))
        assertEquals("🛍️ Прочее", IngredientCategoryMapper.getCategoryForIngredient("Экзотический непонятный порошок X", isEnglish = false))

        // Английский язык
        assertTrue(IngredientCategoryMapper.getCategoryForIngredient("Black pepper", isEnglish = true).contains("Spices"))
        assertTrue(IngredientCategoryMapper.getCategoryForIngredient("Red bell pepper", isEnglish = true).contains("Produce"))
        assertTrue(IngredientCategoryMapper.getCategoryForIngredient("Unsalted butter", isEnglish = true).contains("Dairy"))
        assertTrue(IngredientCategoryMapper.getCategoryForIngredient("Extra virgin olive oil", isEnglish = true).contains("Spices"))
        assertEquals("🛍️ Other", IngredientCategoryMapper.getCategoryForIngredient("Unknown mystery item XYZ", isEnglish = true))
    }

    @Test
    fun testConsolidateIngredientsMergesUnitsAndPreservesRecipeSources() {
        val r1 = RecipeWithDetails(
            recipe = RecipeEntity(id = 1, title = "Брауни", baseServings = 4.0),
            ingredients = listOf(
                IngredientEntity(id = 11, recipeId = 1, name = "Мука", amount = 500.0, unit = "г", selectedUnit = "г", note = "просеять"),
                IngredientEntity(id = 12, recipeId = 1, name = "Сливочное масло", amount = 150.0, unit = "г", selectedUnit = "г", groupName = "В тесто", note = "можно маргарин")
            ),
            steps = emptyList(),
            tags = emptyList()
        )
        val r2 = RecipeWithDetails(
            recipe = RecipeEntity(id = 2, title = "Тарт", baseServings = 4.0),
            ingredients = listOf(
                IngredientEntity(id = 21, recipeId = 2, name = "Мука", amount = 0.5, unit = "кг", selectedUnit = "кг"),
                IngredientEntity(id = 22, recipeId = 2, name = "Сливочное масло", amount = 100.0, unit = "г", selectedUnit = "г", groupName = "В крем", note = "строго 82.5%")
            ),
            steps = emptyList(),
            tags = emptyList()
        )

        val consolidated = ShoppingListExporter.consolidateIngredients(listOf(r1, r2), isEnglish = false)
        val flour = consolidated.first { it.name == "Мука" }
        assertEquals(1.0, flour.totalAmount, 0.001)
        assertEquals("кг", flour.unit)
        assertEquals(2, flour.sources.size)

        val butter = consolidated.first { it.name == "Сливочное масло" }
        assertEquals(250.0, butter.totalAmount, 0.001)
        assertEquals(2, butter.sources.size)
        assertTrue(butter.sources.any { it.recipeTitle == "Брауни" && it.note.contains("можно маргарин") })
        assertTrue(butter.sources.any { it.recipeTitle == "Тарт" && it.note.contains("строго 82.5%") })
    }
}
