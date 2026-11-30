package com.aetnox.cooking.data.entity

import java.security.MessageDigest

/**
 * Хеширование нормализованного содержимого рецепта для контроля версий (contentHash).
 * Вычисляет SHA-256 от нормализованного текста (заголовок, порции, ингредиенты, шаги, заметки).
 */
object RecipeContentHasher {

    fun computeHash(
        title: String,
        baseServings: Double,
        yieldUnit: String,
        ingredients: List<IngredientEntity>,
        steps: List<StepEntity>,
        notes: String = "",
        chefNotes: String = "",
        description: String = ""
    ): String {
        val sb = StringBuilder()
        sb.append("title:").append(title.trim().lowercase()).append("\n")
        if (description.isNotBlank()) {
            sb.append("description:").append(description.trim()).append("\n")
        }
        sb.append("servings:").append(baseServings).append("|").append(yieldUnit.trim().lowercase()).append("\n")

        sb.append("ingredients:\n")
        ingredients.sortedBy { it.orderIndex }.forEach { ing ->
            sb.append("- ")
                .append(ing.name.trim().lowercase())
                .append(":")
                .append(ing.amount)
                .append(":")
                .append(ing.unit.trim().lowercase())
                .append("\n")
        }

        sb.append("steps:\n")
        steps.sortedBy { it.stepNumber }.forEach { step ->
            sb.append(step.stepNumber).append(". ")
                .append(step.instructionText.trim())
                .append("\n")
        }

        if (notes.isNotBlank()) {
            sb.append("notes:").append(notes.trim()).append("\n")
        }
        if (chefNotes.isNotBlank()) {
            sb.append("chef:").append(chefNotes.trim()).append("\n")
        }

        val bytes = MessageDigest.getInstance("SHA-256").digest(sb.toString().toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
