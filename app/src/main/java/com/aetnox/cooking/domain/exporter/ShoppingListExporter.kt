package com.aetnox.cooking.domain.exporter

import com.aetnox.cooking.data.relation.RecipeWithDetails
import com.aetnox.cooking.domain.converter.IngredientCategoryMapper
import com.aetnox.cooking.domain.converter.UnitConverter
import com.aetnox.cooking.ui.util.AppLocaleManager
import com.aetnox.cooking.ui.util.CartManager
import com.aetnox.cooking.ui.util.CustomCartItem

data class ConsolidatedIngredientSource(
    val recipeId: Long,
    val recipeTitle: String,
    val itemKey: String,
    val amount: Double,
    val unit: String,
    val note: String
)

data class ConsolidatedIngredient(
    val key: String,
    val name: String,
    val totalAmount: Double,
    val unit: String,
    val groupName: String,
    val notes: List<String>,
    val sources: List<ConsolidatedIngredientSource> = emptyList()
)

object ShoppingListExporter {

    private data class NormalizedMeasurement(
        val amount: Double,
        val baseUnit: String
    )

    private fun normalizeUnitForConsolidation(amount: Double, rawUnit: String): NormalizedMeasurement {
        val u = rawUnit.trim().lowercase()
        return when (u) {
            "кг", "kg" -> NormalizedMeasurement(amount * 1000.0, "г")
            "г", "гр", "g" -> NormalizedMeasurement(amount, "г")
            "л", "l" -> NormalizedMeasurement(amount * 1000.0, "мл")
            "мл", "ml" -> NormalizedMeasurement(amount, "мл")
            else -> NormalizedMeasurement(amount, rawUnit.trim())
        }
    }

    private fun formatConsolidatedMeasurement(amount: Double, baseUnit: String): Pair<Double, String> {
        return when {
            baseUnit == "г" && amount >= 1000.0 -> (amount / 1000.0) to "кг"
            baseUnit == "мл" && amount >= 1000.0 -> (amount / 1000.0) to "л"
            else -> amount to baseUnit
        }
    }

    fun consolidateIngredients(
        recipes: List<RecipeWithDetails>,
        recipeServingsMap: Map<Long, Double> = emptyMap(),
        isEnglish: Boolean = AppLocaleManager.isEnglish
    ): List<ConsolidatedIngredient> {
        val ingredientMap = mutableMapOf<String, ConsolidatedIngredient>()

        for (recipeWithDetails in recipes) {
            val recipe = recipeWithDetails.recipe
            val baseServings = recipe.baseServings
            val targetServings = recipeServingsMap[recipe.id] ?: baseServings
            val multiplier = if (baseServings > 0 && targetServings > 0) targetServings / baseServings else 1.0

            for (ing in recipeWithDetails.ingredients) {
                if (ing.name.isBlank()) continue

                val normName = ing.name.trim()
                val rawUnit = ing.selectedUnit.ifBlank { ing.unit }
                val scaledAmount = ing.amount * multiplier
                val normalized = normalizeUnitForConsolidation(scaledAmount, rawUnit)
                val key = "${normName.lowercase()}_${normalized.baseUnit}"
                val itemKey = CartManager.ingredientKey(recipe.id, ing.id, normName)

                val contextNote = when {
                    ing.note.isNotBlank() && IngredientCategoryMapper.isMeaningfulGroup(ing.groupName) ->
                        "${ing.groupName.trim()}: ${ing.note.trim()}"
                    ing.note.isNotBlank() -> ing.note.trim()
                    IngredientCategoryMapper.isMeaningfulGroup(ing.groupName) -> ing.groupName.trim()
                    else -> ""
                }

                val source = ConsolidatedIngredientSource(
                    recipeId = recipe.id,
                    recipeTitle = recipe.title,
                    itemKey = itemKey,
                    amount = scaledAmount,
                    unit = rawUnit,
                    note = contextNote
                )

                val current = ingredientMap[key]
                if (current != null) {
                    val updatedNotes = if (contextNote.isNotBlank() && !current.notes.contains(contextNote)) {
                        current.notes + contextNote
                    } else current.notes

                    ingredientMap[key] = current.copy(
                        totalAmount = current.totalAmount + normalized.amount,
                        notes = updatedNotes,
                        sources = current.sources + source
                    )
                } else {
                    val smartGroup = IngredientCategoryMapper.getCategoryForIngredient(
                        ingredientName = normName,
                        originalGroupName = "",
                        isEnglish = isEnglish
                    )
                    val notesList = if (contextNote.isNotBlank()) listOf(contextNote) else emptyList()
                    ingredientMap[key] = ConsolidatedIngredient(
                        key = key,
                        name = normName,
                        totalAmount = normalized.amount,
                        unit = normalized.baseUnit,
                        groupName = smartGroup,
                        notes = notesList,
                        sources = listOf(source)
                    )
                }
            }
        }

        return ingredientMap.values.map { item ->
            val (displayAmount, displayUnit) = formatConsolidatedMeasurement(item.totalAmount, item.unit)
            item.copy(totalAmount = displayAmount, unit = displayUnit)
        }
    }

    fun generateShoppingListText(
        recipes: List<RecipeWithDetails>,
        recipeServingsMap: Map<Long, Double> = emptyMap(),
        checkedKeys: Set<String> = emptySet(),
        customItems: List<CustomCartItem> = emptyList(),
        isEnglish: Boolean = AppLocaleManager.isEnglish
    ): String {
        if (recipes.isEmpty() && customItems.isEmpty()) {
            return if (isEnglish) "Shopping list is empty." else "Список покупок пуст."
        }

        val sb = StringBuilder()
        if (isEnglish) {
            sb.append("🛒 SHOPPING LIST\n")
            if (recipes.isNotEmpty()) {
                sb.append("Recipes (").append(recipes.size).append("): ")
                    .append(recipes.joinToString(", ") { "\"${it.recipe.title}\"" })
                    .append("\n\n")
            }
        } else {
            sb.append("🛒 СПИСОК ПОКУПОК\n")
            if (recipes.isNotEmpty()) {
                sb.append("Рецепты (").append(recipes.size).append("): ")
                    .append(recipes.joinToString(", ") { "«${it.recipe.title}»" })
                    .append("\n\n")
            }
        }

        val consolidated = consolidateIngredients(recipes, recipeServingsMap, isEnglish)
        val grouped = consolidated.groupBy { it.groupName }

        grouped.forEach { (groupName, list) ->
            sb.append("📌 ").append(groupName).append(":\n")
            for (item in list.sortedBy { it.name }) {
                val isChecked = checkedKeys.contains(item.key) ||
                    (item.sources.isNotEmpty() && item.sources.all { checkedKeys.contains(it.itemKey) })
                val checkMarker = if (isChecked) "[v] " else "[ ] "
                val formattedAmt = UnitConverter.formatAmount(item.totalAmount, item.unit)
                val displayUnit = UnitConverter.formatUnitForDisplay(item.unit, isEnglish)

                sb.append(checkMarker).append(item.name)
                if (formattedAmt.isNotEmpty() && item.totalAmount > 0) {
                    sb.append(" — ").append(formattedAmt)
                    if (displayUnit.isNotBlank()) sb.append(" ").append(displayUnit)
                }
                if (item.notes.isNotEmpty()) {
                    sb.append(" (").append(item.notes.joinToString("; ")).append(")")
                }
                sb.append("\n")
            }
            sb.append("\n")
        }

        if (customItems.isNotEmpty()) {
            val customTitle = if (isEnglish) "📌 Custom Purchases:" else "📌 Свои покупки:"
            sb.append(customTitle).append("\n")
            for (item in customItems) {
                val checkMarker = if (item.isChecked) "[v] " else "[ ] "
                sb.append(checkMarker).append(item.name)
                if (item.quantity.isNotBlank()) {
                    sb.append(" — ").append(item.quantity)
                }
                sb.append("\n")
            }
            sb.append("\n")
        }

        return sb.toString().trim()
    }

    fun generateRecipeGroupedShoppingListText(
        recipes: List<RecipeWithDetails>,
        recipeServingsMap: Map<Long, Double> = emptyMap(),
        checkedKeys: Set<String> = emptySet(),
        customItems: List<CustomCartItem> = emptyList(),
        isEnglish: Boolean = AppLocaleManager.isEnglish
    ): String {
        if (recipes.isEmpty() && customItems.isEmpty()) {
            return if (isEnglish) "Shopping list is empty." else "Список покупок пуст."
        }

        val sb = StringBuilder()
        sb.append(if (isEnglish) "🛒 SHOPPING LIST\n\n" else "🛒 СПИСОК ПОКУПОК\n\n")

        for (recipeWithDetails in recipes) {
            val recipe = recipeWithDetails.recipe
            val baseServings = recipe.baseServings
            val targetServings = recipeServingsMap[recipe.id] ?: baseServings
            val multiplier = if (baseServings > 0 && targetServings > 0) targetServings / baseServings else 1.0

            val servingsText = if (targetServings > 0) {
                val amt = UnitConverter.formatAmount(targetServings, recipe.yieldUnit)
                val unitDisp = UnitConverter.formatUnitForDisplay(recipe.yieldUnit, isEnglish)
                if (unitDisp.isNotBlank()) "$amt $unitDisp" else amt
            } else ""

            if (servingsText.isNotBlank()) {
                sb.append("🍳 ").append(recipe.title).append(" (").append(servingsText).append("):\n")
            } else {
                sb.append("🍳 ").append(recipe.title).append(":\n")
            }

            val sortedIngredients = recipeWithDetails.ingredients
                .filter { it.name.isNotBlank() }
                .sortedBy { it.orderIndex }

            for (ing in sortedIngredients) {
                val normName = ing.name.trim()
                val unit = ing.selectedUnit.ifBlank { ing.unit }
                val key = CartManager.ingredientKey(recipe.id, ing.id, normName)
                val checkMarker = if (checkedKeys.contains(key)) "[v] " else "[ ] "
                val scaledAmount = ing.amount * multiplier
                val formattedAmt = UnitConverter.formatAmount(scaledAmount, unit)
                val displayUnit = UnitConverter.formatUnitForDisplay(unit, isEnglish)

                sb.append(checkMarker).append(normName)
                if (formattedAmt.isNotEmpty() && scaledAmount > 0) {
                    sb.append(" — ").append(formattedAmt)
                    if (displayUnit.isNotBlank()) sb.append(" ").append(displayUnit)
                }
                if (ing.note.isNotBlank()) {
                    sb.append(" (").append(ing.note).append(")")
                }
                sb.append("\n")
            }
            sb.append("\n")
        }

        if (customItems.isNotEmpty()) {
            sb.append(if (isEnglish) "📌 Custom Purchases:\n" else "📌 Свои покупки:\n")
            for (item in customItems) {
                val checkMarker = if (item.isChecked) "[v] " else "[ ] "
                sb.append(checkMarker).append(item.name)
                if (item.quantity.isNotBlank()) {
                    sb.append(" — ").append(item.quantity)
                }
                sb.append("\n")
            }
            sb.append("\n")
        }

        return sb.toString().trim()
    }
}
