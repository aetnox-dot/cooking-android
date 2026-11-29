package com.aetnox.cooking.ui.util

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import com.aetnox.cooking.data.relation.RecipeWithDetails
import java.text.DecimalFormat

/**
 * Печать рецептов на базе Android PrintManager (PrintDocumentAdapter, формат A4).
 * Верстка A4:
 * - Крупная шапка (название, тайминги, порции).
 * - 2-3 колонки ингредиентов с чекбоксами (☐).
 * - Шаги с чекбоксами для вычеркивания этапов, без служебных тегов (@[], #[]).
 * - Исключены служебные элементы (теги, ссылки, оценки звездами).
 * - Режим Eco / Ч/Б (Zero-Ink): без заливок и фоновых картинок для экономии краски.
 */
object RecipePrintHelper {

    fun printRecipe(
        context: Context,
        recipeWithDetails: RecipeWithDetails,
        servings: Double = recipeWithDetails.recipe.baseServings,
        isEcoMode: Boolean = true
    ) {
        val html = buildA4Html(recipeWithDetails, servings, isEcoMode)
        val jobName = "Cookin_${recipeWithDetails.recipe.title.take(30).replace(Regex("""[^a-zA-Z0-9а-яА-Я_-]"""), "_")}"

        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                val printAdapter = webView.createPrintDocumentAdapter(jobName)
                val printAttributes = PrintAttributes.Builder()
                    .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                    .setResolution(PrintAttributes.Resolution("cooking_p1", "Cookin A4", 300, 300))
                    .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                    .build()

                printManager?.print(jobName, printAdapter, printAttributes)
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }

    private fun buildA4Html(
        recipeWithDetails: RecipeWithDetails,
        servings: Double,
        isEcoMode: Boolean
    ): String {
        val recipe = recipeWithDetails.recipe
        val steps = recipeWithDetails.steps.sortedBy { it.stepNumber }
        val ingredients = recipeWithDetails.ingredients
        val scale = if (recipe.baseServings > 0) servings / recipe.baseServings else 1.0

        val prepTimeStr = if (recipe.prepTimeMinutes > 0) {
            "${recipe.prepTimeMinutes} ${AppLocaleManager.tr("мин", "min")}"
        } else {
            "—"
        }

        val cookTimeStr = if (recipe.cookTimeMinutes > 0) {
            "${recipe.cookTimeMinutes} ${AppLocaleManager.tr("мин", "min")}"
        } else {
            "—"
        }

        val servingsFormatted = formatAmount(servings)

        val ingredientsHtml = buildString {
            for (ing in ingredients) {
                val scaledAmount = ing.amount * scale
                val amountStr = if (ing.amount > 0) {
                    val unitStr = ing.selectedUnit ?: ing.unit
                    "${formatAmount(scaledAmount)} $unitStr".trim()
                } else {
                    ""
                }
                appendLine("""
                    <div class="ingredient-item">
                        <span class="checkbox">&#9633;</span>
                        <span class="ing-name">${escapeHtml(ing.name)}</span>
                        ${if (amountStr.isNotBlank()) "<span class=\"ing-dots\"></span><span class=\"ing-amount\">${escapeHtml(amountStr)}</span>" else ""}
                    </div>
                """.trimIndent())
            }
        }

        val stepsHtml = buildString {
            for (step in steps) {
                val cleanDescription = cleanTokens(step.instructionText)
                appendLine("""
                    <div class="step-item">
                        <span class="step-checkbox">&#9633;</span>
                        <div class="step-content">
                            <span class="step-num">${step.stepNumber}.</span>
                            <span class="step-text">${escapeHtml(cleanDescription)}</span>
                        </div>
                    </div>
                """.trimIndent())
            }
        }

        val noteHtml = if (recipe.notes.isNotBlank()) {
            """
                <div class="chef-note">
                    <strong>${AppLocaleManager.tr("Заметка шефа", "Chef note")}:</strong> ${escapeHtml(recipe.notes)}
                </div>
            """.trimIndent()
        } else ""

        val ecoCss = if (isEcoMode) {
            """
                body { color: #000000; background: #ffffff; }
                .chef-note { background: transparent; border: 1px dashed #444; }
            """.trimIndent()
        } else {
            """
                body { color: #111111; background: #ffffff; }
                .chef-note { background: #f7f7f7; border-left: 3px solid #222; }
            """.trimIndent()
        }

        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="utf-8">
                <title>${escapeHtml(recipe.title)}</title>
                <style>
                    @page {
                        size: A4 portrait;
                        margin: 12mm 15mm 12mm 15mm;
                    }
                    * {
                        box-sizing: border-box;
                    }
                    body {
                        font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
                        line-height: 1.35;
                        font-size: 10.5pt;
                        margin: 0;
                        padding: 0;
                    }
                    $ecoCss
                    .header {
                        border-bottom: 2px solid #000;
                        padding-bottom: 6px;
                        margin-bottom: 12px;
                    }
                    .title {
                        font-size: 18pt;
                        font-weight: 800;
                        margin: 0 0 6px 0;
                        text-transform: uppercase;
                        letter-spacing: 0.5px;
                    }
                    .meta-row {
                        font-size: 9.5pt;
                        color: #333;
                        display: flex;
                        gap: 20px;
                    }
                    .meta-item {
                        display: inline-block;
                        margin-right: 18px;
                    }
                    .meta-item strong {
                        color: #000;
                    }
                    .section-title {
                        font-size: 11.5pt;
                        font-weight: 700;
                        border-bottom: 1px solid #000;
                        padding-bottom: 3px;
                        margin-top: 12px;
                        margin-bottom: 8px;
                        text-transform: uppercase;
                        letter-spacing: 0.3px;
                    }
                    .ingredients-grid {
                        column-count: 2;
                        column-gap: 24px;
                        margin-bottom: 12px;
                    }
                    .ingredient-item {
                        break-inside: avoid;
                        margin-bottom: 4px;
                        font-size: 10pt;
                        display: flex;
                        align-items: baseline;
                    }
                    .checkbox {
                        font-size: 12pt;
                        margin-right: 6px;
                        font-family: monospace;
                        line-height: 1;
                    }
                    .ing-name {
                        flex-shrink: 0;
                    }
                    .ing-dots {
                        flex-grow: 1;
                        border-bottom: 1px dotted #888;
                        margin: 0 6px 3px 6px;
                    }
                    .ing-amount {
                        font-weight: 600;
                        flex-shrink: 0;
                    }
                    .steps-container {
                        margin-top: 8px;
                    }
                    .step-item {
                        break-inside: avoid;
                        margin-bottom: 8px;
                        display: flex;
                        align-items: flex-start;
                        font-size: 10pt;
                    }
                    .step-checkbox {
                        font-size: 12pt;
                        margin-right: 8px;
                        font-family: monospace;
                        line-height: 1.2;
                        flex-shrink: 0;
                    }
                    .step-content {
                        flex-grow: 1;
                    }
                    .step-num {
                        font-weight: 700;
                        margin-right: 4px;
                    }
                    .step-text {
                        line-height: 1.35;
                    }
                    .chef-note {
                        padding: 6px 10px;
                        margin-top: 12px;
                        font-size: 9.5pt;
                    }
                </style>
            </head>
            <body>
                <div class="header">
                    <div class="title">${escapeHtml(recipe.title)}</div>
                    <div class="meta-row">
                        <div class="meta-item"><strong>${AppLocaleManager.tr("Подготовка", "Prep")}:</strong> $prepTimeStr</div>
                        <div class="meta-item"><strong>${AppLocaleManager.tr("Приготовление", "Cook")}:</strong> $cookTimeStr</div>
                        <div class="meta-item"><strong>${AppLocaleManager.tr("Порций", "Servings")}:</strong> $servingsFormatted</div>
                    </div>
                </div>

                <div class="section-title">${AppLocaleManager.tr("Ингредиенты", "Ingredients")}</div>
                <div class="ingredients-grid">
                    $ingredientsHtml
                </div>

                <div class="section-title">${AppLocaleManager.tr("Приготовление", "Instructions")}</div>
                <div class="steps-container">
                    $stepsHtml
                </div>

                $noteHtml
            </body>
            </html>
        """.trimIndent()
    }

    private fun cleanTokens(raw: String): String {
        return raw
            .replace(Regex("""@\[([^]]+)]""")) { mr ->
                val parts = mr.groupValues[1].split('|')
                if (parts.size >= 2) "${parts[0].trim()} (${parts[1].trim()})" else parts[0].trim()
            }
            .replace(Regex("""@\{([^}]+)\}"""), "$1")
            .replace(Regex("""#\[([^]]+)]""")) { mr ->
                val parts = mr.groupValues[1].split('|')
                if (parts.size >= 2) "${parts[0].trim()} (${parts[1].trim()})" else parts[0].trim()
            }
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun formatAmount(value: Double): String {
        val df = DecimalFormat("#.##")
        return df.format(value)
    }

    private fun escapeHtml(text: String): String {
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }
}
