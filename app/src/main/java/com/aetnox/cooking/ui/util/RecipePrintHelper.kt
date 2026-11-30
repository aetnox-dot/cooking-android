package com.aetnox.cooking.ui.util

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.aetnox.cooking.data.relation.RecipeWithDetails
import com.aetnox.cooking.domain.converter.UnitConverter
import com.aetnox.cooking.domain.parser.StepTokenParser

data class PrintRecipeItem(
    val recipeWithDetails: RecipeWithDetails,
    val servings: Double = recipeWithDetails.recipe.baseServings
)

data class PrintOptions(
    val isEcoMode: Boolean = true,
    val oneRecipePerPage: Boolean = true,
    val twoColumnIngredients: Boolean = true,
    val includeIngredients: Boolean = true,
    val includeSteps: Boolean = true,
    val includeChefSheetAndNotes: Boolean = true,
    val includeNutrition: Boolean = false,
    val includeTableOfContents: Boolean = true
)

/**
 * Печать одного или нескольких рецептов на базе Android PrintManager (формат A4).
 * Исправлено удержание WebView на весь жизненный цикл печати, развёртывание Activity-контекста,
 * перенос длинных строк в двухколоночной сетке ингредиентов, масштабирование UnitConverter и очистка токенов.
 */
object RecipePrintHelper {

    @SuppressLint("StaticFieldLeak")
    @Volatile
    private var activePrintWebView: WebView? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    fun printRecipe(
        context: Context,
        recipeWithDetails: RecipeWithDetails,
        servings: Double = recipeWithDetails.recipe.baseServings,
        isEcoMode: Boolean = true,
        onError: ((String) -> Unit)? = null
    ) {
        printRecipes(
            context = context,
            items = listOf(PrintRecipeItem(recipeWithDetails, servings)),
            options = PrintOptions(isEcoMode = isEcoMode, oneRecipePerPage = false, includeTableOfContents = false),
            onError = onError
        )
    }

    fun printRecipes(
        context: Context,
        items: List<PrintRecipeItem>,
        options: PrintOptions = PrintOptions(),
        onError: ((String) -> Unit)? = null
    ) {
        if (items.isEmpty()) {
            val msg = AppLocaleManager.tr("Выберите хотя бы один рецепт для печати", "Select at least one recipe to print")
            onError?.invoke(msg) ?: Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            return
        }

        val activity = context.findActivity()
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            val msg = AppLocaleManager.tr("Не удалось открыть диалог печати (нет активного окна)", "Failed to open print dialog (no active window)")
            onError?.invoke(msg) ?: Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            return
        }

        val html = buildA4Html(items, options)
        val jobName = if (items.size == 1) {
            val safeTitle = items[0].recipeWithDetails.recipe.title
                .take(30)
                .replace(Regex("[^a-zA-Z0-9а-яА-Я_-]"), "_")
                .ifBlank { "Recipe" }
            "Cookin_$safeTitle"
        } else {
            "Cookin_${items.size}_Recipes"
        }

        mainHandler.post {
            try {
                // Освобождаем прошлый незавершённый экземпляр, если он остался
                activePrintWebView?.destroy()
                activePrintWebView = null

                val webView = WebView(activity)
                activePrintWebView = webView
                var destroyObserver: LifecycleEventObserver? = null
                val cleanupCurrent = {
                    destroyObserver?.let { observer ->
                        (activity as? LifecycleOwner)?.lifecycle?.removeObserver(observer)
                        destroyObserver = null
                    }
                    cleanupWebView(webView)
                }
                if (activity is LifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_DESTROY) {
                            cleanupCurrent()
                        }
                    }
                    destroyObserver = observer
                    activity.lifecycle.addObserver(observer)
                }
                webView.settings.apply {
                    javaScriptEnabled = false
                    allowFileAccess = false
                    allowContentAccess = false
                    defaultTextEncodingName = "utf-8"
                    useWideViewPort = false
                    loadWithOverviewMode = false
                }

                var printStarted = false
                webView.webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        if (printStarted || activity.isFinishing || activity.isDestroyed) return
                        printStarted = true

                        try {
                            val printManager = activity.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                            if (printManager == null) {
                                cleanupCurrent()
                                val msg = AppLocaleManager.tr("Служба печати недоступна на устройстве", "Print service is unavailable on this device")
                                onError?.invoke(msg) ?: Toast.makeText(activity, msg, Toast.LENGTH_SHORT).show()
                                return
                            }

                            val rawAdapter = webView.createPrintDocumentAdapter(jobName)
                            val lifecycleSafeAdapter = object : PrintDocumentAdapter() {
                                override fun onStart() {
                                    rawAdapter.onStart()
                                }

                                override fun onLayout(
                                    oldAttributes: PrintAttributes?,
                                    newAttributes: PrintAttributes?,
                                    cancellationSignal: CancellationSignal?,
                                    callback: LayoutResultCallback?,
                                    extras: Bundle?
                                ) {
                                    rawAdapter.onLayout(oldAttributes, newAttributes, cancellationSignal, callback, extras)
                                }

                                override fun onWrite(
                                    pages: Array<out PageRange>?,
                                    destination: ParcelFileDescriptor?,
                                    cancellationSignal: CancellationSignal?,
                                    callback: WriteResultCallback?
                                ) {
                                    rawAdapter.onWrite(pages, destination, cancellationSignal, callback)
                                }

                                override fun onFinish() {
                                    try {
                                        rawAdapter.onFinish()
                                    } finally {
                                        mainHandler.post { cleanupCurrent() }
                                    }
                                }
                            }

                            val printAttributes = PrintAttributes.Builder()
                                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                                .setResolution(PrintAttributes.Resolution("cooking_p1", "Cookin A4", 300, 300))
                                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                                .build()

                            printManager.print(jobName, lifecycleSafeAdapter, printAttributes)
                        } catch (e: Exception) {
                            cleanupCurrent()
                            val msg = AppLocaleManager.tr("Ошибка запуска печати: ", "Print start error: ") + (e.localizedMessage ?: "")
                            onError?.invoke(msg) ?: Toast.makeText(activity, msg, Toast.LENGTH_LONG).show()
                        }
                    }
                }

                webView.loadDataWithBaseURL("about:blank", html, "text/html", "UTF-8", null)
            } catch (e: Exception) {
                activePrintWebView?.destroy()
                activePrintWebView = null
                val msg = AppLocaleManager.tr("Ошибка подготовки печати: ", "Print preparation error: ") + (e.localizedMessage ?: "")
                onError?.invoke(msg) ?: Toast.makeText(activity, msg, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun cleanupWebView(target: WebView) {
        if (activePrintWebView === target) {
            activePrintWebView = null
        }
        runCatching { target.destroy() }
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    fun buildA4Html(
        items: List<PrintRecipeItem>,
        options: PrintOptions = PrintOptions()
    ): String {
        val isEnglish = AppLocaleManager.isEnglish

        val tocHtml = if (items.size > 1 && options.includeTableOfContents) {
            val tocItems = items.mapIndexed { idx, item ->
                val r = item.recipeWithDetails.recipe
                val totalMin = r.prepTimeMinutes + r.cookTimeMinutes
                val timeMeta = if (totalMin > 0) " • $totalMin ${AppLocaleManager.tr("мин", "min")}" else ""
                val servMeta = if (r.servingsEnabled) {
                    val unitLabel = if (isEnglish && r.yieldUnit == "порций") "servings" else r.yieldUnit
                    " • ${UnitConverter.formatAmount(item.servings, AppLocaleManager.tr("шт", "pcs"))} $unitLabel"
                } else ""
                "<li><strong>${idx + 1}. ${escapeHtml(r.title)}</strong><span class=\"toc-meta\">$timeMeta$servMeta</span></li>"
            }.joinToString("\n")
            val tocTitleLabel = AppLocaleManager.tr("Сборник рецептов", "Recipe Booklet")
            """
            <div class="toc-box ${if (options.oneRecipePerPage) "page-break" else "toc-inline"}">
                <div class="toc-title">$tocTitleLabel (${items.size})</div>
                <ul class="toc-list">
                    $tocItems
                </ul>
            </div>
            """.trimIndent()
        } else ""

        val blocksHtml = items.mapIndexed { index, item ->
            val isLast = index == items.lastIndex
            val extraClass = when {
                options.oneRecipePerPage && !isLast -> "recipe-block page-break"
                index > 0 && !options.oneRecipePerPage -> "recipe-block recipe-divider"
                else -> "recipe-block"
            }
            buildSingleRecipeBlockHtml(
                recipeWithDetails = item.recipeWithDetails,
                servings = item.servings,
                options = options,
                isEnglish = isEnglish,
                wrapperClass = extraClass
            )
        }.joinToString("\n")

        val ecoCss = if (options.isEcoMode) {
            """
                body { color: #000000; background: #ffffff; }
                .chef-note, .chef-sheet, .toc-box { background: transparent; border: 1px dashed #444; }
                .nutrition-bar { background: transparent; border: 1px solid #888; }
            """.trimIndent()
        } else {
            """
                body { color: #111111; background: #ffffff; }
                .chef-note { background: #f6f6f6; border-left: 3px solid #222; }
                .chef-sheet { background: #fafafa; border: 1px solid #d8d8d8; }
                .toc-box { background: #f8f8f8; border: 1px solid #d0d0d0; }
                .nutrition-bar { background: #f5f5f5; border: 1px solid #ddd; }
            """.trimIndent()
        }

        val ingColsCss = if (options.twoColumnIngredients) {
            """
                .ingredients-grid {
                    column-count: 2;
                    column-gap: 20px;
                    margin-bottom: 10px;
                }
            """.trimIndent()
        } else {
            """
                .ingredients-grid {
                    column-count: 1;
                    margin-bottom: 10px;
                }
            """.trimIndent()
        }

        val docTitle = if (items.size == 1) items[0].recipeWithDetails.recipe.title else AppLocaleManager.tr("Печать рецептов", "Print Recipes")

        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="utf-8">
                <title>${escapeHtml(docTitle)}</title>
                <style>
                    @page {
                        size: A4 portrait;
                        margin: 12mm 14mm 12mm 14mm;
                    }
                    * {
                        box-sizing: border-box;
                    }
                    body {
                        font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
                        line-height: 1.35;
                        font-size: 10pt;
                        margin: 0;
                        padding: 0;
                    }
                    $ecoCss
                    $ingColsCss
                    .page-break {
                        page-break-after: always;
                        break-after: page;
                    }
                    .recipe-divider {
                        margin-top: 18px;
                        padding-top: 14px;
                        border-top: 2px solid #000;
                    }
                    .toc-box {
                        padding: 12px 14px;
                        margin-bottom: 14px;
                        border-radius: 4px;
                    }
                    .toc-title {
                        font-size: 14pt;
                        font-weight: 800;
                        text-transform: uppercase;
                        letter-spacing: 0.4px;
                        margin-bottom: 8px;
                        border-bottom: 1.5px solid #000;
                        padding-bottom: 4px;
                    }
                    .toc-list {
                        margin: 0;
                        padding: 0;
                        list-style: none;
                    }
                    .toc-list li {
                        padding: 3px 0;
                        font-size: 10pt;
                        border-bottom: 1px dotted #ccc;
                    }
                    .toc-list li:last-child {
                        border-bottom: none;
                    }
                    .toc-meta {
                        color: #444;
                        font-size: 9pt;
                    }
                    .header {
                        border-bottom: 2px solid #000;
                        padding-bottom: 6px;
                        margin-bottom: 10px;
                    }
                    .title {
                        font-size: 17pt;
                        font-weight: 800;
                        margin: 0 0 5px 0;
                        text-transform: uppercase;
                        letter-spacing: 0.4px;
                        overflow-wrap: anywhere;
                    }
                    .meta-row {
                        font-size: 9.2pt;
                        color: #333;
                    }
                    .meta-item {
                        display: inline-block;
                        margin-right: 16px;
                    }
                    .meta-item strong {
                        color: #000;
                    }
                    .nutrition-bar {
                        margin-top: 6px;
                        padding: 4px 8px;
                        font-size: 8.8pt;
                        display: inline-block;
                        border-radius: 3px;
                    }
                    .section-title {
                        font-size: 11pt;
                        font-weight: 700;
                        border-bottom: 1px solid #000;
                        padding-bottom: 2px;
                        margin-top: 10px;
                        margin-bottom: 7px;
                        text-transform: uppercase;
                        letter-spacing: 0.3px;
                        break-after: avoid;
                    }
                    .ing-group-title {
                        font-weight: 700;
                        font-size: 9.5pt;
                        margin: 6px 0 3px 0;
                        text-transform: uppercase;
                        letter-spacing: 0.2px;
                        break-after: avoid;
                    }
                    .ingredient-item {
                        break-inside: avoid;
                        margin-bottom: 4px;
                        font-size: 9.6pt;
                        display: flex;
                        align-items: baseline;
                        gap: 4px;
                    }
                    .checkbox {
                        font-size: 11.5pt;
                        margin-right: 2px;
                        font-family: monospace;
                        line-height: 1;
                        flex-shrink: 0;
                    }
                    .ing-name {
                        min-width: 0;
                        overflow-wrap: anywhere;
                    }
                    .ing-note {
                        color: #555;
                        font-size: 8.8pt;
                    }
                    .ing-dots {
                        flex-grow: 1;
                        min-width: 10px;
                        border-bottom: 1px dotted #888;
                        margin-bottom: 3px;
                    }
                    .ing-amount {
                        font-weight: 600;
                        flex-shrink: 0;
                        white-space: nowrap;
                    }
                    .steps-container {
                        margin-top: 6px;
                    }
                    .step-item {
                        break-inside: avoid;
                        margin-bottom: 7px;
                        display: flex;
                        align-items: flex-start;
                        font-size: 9.8pt;
                    }
                    .step-checkbox {
                        font-size: 11.5pt;
                        margin-right: 7px;
                        font-family: monospace;
                        line-height: 1.2;
                        flex-shrink: 0;
                    }
                    .step-content {
                        flex-grow: 1;
                        min-width: 0;
                        overflow-wrap: anywhere;
                    }
                    .step-num {
                        font-weight: 700;
                        margin-right: 4px;
                    }
                    .step-text {
                        line-height: 1.35;
                    }
                    .chef-sheet {
                        padding: 6px 10px;
                        margin-top: 10px;
                        font-size: 9pt;
                        break-inside: avoid;
                    }
                    .chef-note {
                        padding: 6px 10px;
                        margin-top: 8px;
                        font-size: 9.2pt;
                        break-inside: avoid;
                    }
                </style>
            </head>
            <body>
                $tocHtml
                $blocksHtml
            </body>
            </html>
        """.trimIndent()
    }

    private fun buildSingleRecipeBlockHtml(
        recipeWithDetails: RecipeWithDetails,
        servings: Double,
        options: PrintOptions,
        isEnglish: Boolean,
        wrapperClass: String
    ): String {
        val recipe = recipeWithDetails.recipe
        val steps = recipeWithDetails.steps.sortedBy { it.stepNumber }
        val ingredients = recipeWithDetails.ingredients

        val prepTimeStr = if (recipe.prepTimeMinutes > 0) {
            "${recipe.prepTimeMinutes} ${AppLocaleManager.tr("мин", "min")}"
        } else "—"

        val cookTimeStr = if (recipe.cookTimeMinutes > 0) {
            "${recipe.cookTimeMinutes} ${AppLocaleManager.tr("мин", "min")}"
        } else "—"

        val servingsHtml = if (recipe.servingsEnabled) {
            val unitLabel = if (isEnglish && recipe.yieldUnit == "порций") "servings" else recipe.yieldUnit
            val servingsLabel = AppLocaleManager.tr("Порций", "Servings")
            val servingsFormatted = UnitConverter.formatAmount(servings, AppLocaleManager.tr("шт", "pcs"))
            """<div class="meta-item"><strong>$servingsLabel:</strong> ${escapeHtml(servingsFormatted)} ${escapeHtml(unitLabel)}</div>"""
        } else ""

        val nutritionHtml = if (options.includeNutrition) {
            val gramFallback = AppLocaleManager.tr("г", "g")
            val parts = buildList {
                recipe.calories?.let { add("${UnitConverter.formatAmount(it, gramFallback)} ${AppLocaleManager.tr("ккал", "kcal")}") }
                recipe.protein?.let { add("${AppLocaleManager.tr("Б", "P")}: ${UnitConverter.formatAmount(it, gramFallback)}") }
                recipe.fat?.let { add("${AppLocaleManager.tr("Ж", "F")}: ${UnitConverter.formatAmount(it, gramFallback)}") }
                recipe.carbs?.let { add("${AppLocaleManager.tr("У", "C")}: ${UnitConverter.formatAmount(it, gramFallback)}") }
            }
            if (parts.isNotEmpty()) {
                val nutritionLabel = AppLocaleManager.tr("КБЖУ", "Nutrition")
                """<div class="nutrition-bar"><strong>$nutritionLabel:</strong> ${escapeHtml(parts.joinToString(" • "))}</div>"""
            } else ""
        } else ""

        val ingredientsSectionHtml = if (options.includeIngredients && ingredients.isNotEmpty()) {
            val grouped = ingredients.groupBy { it.groupName.trim() }
            val ingBody = buildString {
                grouped.forEach { (groupName, groupList) ->
                    if (groupName.isNotEmpty()) {
                        appendLine("""<div class="ing-group-title">${escapeHtml(groupName)}</div>""")
                    }
                    for (ing in groupList) {
                        val formattedAmt = UnitConverter.scaleAndFormatAmount(
                            amount = ing.amount,
                            fromUnit = ing.unit,
                            toUnit = ing.selectedUnit,
                            baseServings = recipe.baseServings,
                            currentServings = servings,
                            ingredientName = ing.name,
                            customGramsPerUnit = ing.gramsPerUnit
                        )
                        val displayUnit = UnitConverter.formatUnitForDisplay(ing.selectedUnit, isEnglish)
                        val amountStr = if (formattedAmt.isNotEmpty()) "$formattedAmt $displayUnit".trim() else ""
                        val noteHtml = if (ing.note.isNotBlank()) " <span class=\"ing-note\">(${escapeHtml(ing.note)})</span>" else ""
                        appendLine(
                            """
                            <div class="ingredient-item">
                                <span class="checkbox">&#9633;</span>
                                <span class="ing-name">${escapeHtml(ing.name)}$noteHtml</span>
                                ${if (amountStr.isNotBlank()) "<span class=\"ing-dots\"></span><span class=\"ing-amount\">${escapeHtml(amountStr)}</span>" else ""}
                            </div>
                            """.trimIndent()
                        )
                    }
                }
            }
            val ingSectionLabel = AppLocaleManager.tr("Ингредиенты", "Ingredients")
            """
                <div class="section-title">$ingSectionLabel</div>
                <div class="ingredients-grid">
                    $ingBody
                </div>
            """.trimIndent()
        } else ""

        val stepsSectionHtml = if (options.includeSteps && steps.isNotEmpty()) {
            val stepsBody = buildString {
                for (step in steps) {
                    val cleanDescription = StepTokenParser.formatForPlainText(step.instructionText, isEnglish = isEnglish)
                    appendLine(
                        """
                        <div class="step-item">
                            <span class="step-checkbox">&#9633;</span>
                            <div class="step-content">
                                <span class="step-num">${step.stepNumber}.</span>
                                <span class="step-text">${escapeHtml(cleanDescription)}</span>
                            </div>
                        </div>
                        """.trimIndent()
                    )
                }
            }
            val stepsSectionLabel = AppLocaleManager.tr("Приготовление", "Instructions")
            """
                <div class="section-title">$stepsSectionLabel</div>
                <div class="steps-container">
                    $stepsBody
                </div>
            """.trimIndent()
        } else ""

        val chefAndNotesHtml = if (options.includeChefSheetAndNotes) {
            val chefParts = buildList {
                if (recipe.chefHeatingType.isNotBlank()) add("${AppLocaleManager.tr("Нагрев", "Heat")}: ${recipe.chefHeatingType}")
                if (recipe.chefTemperature.isNotBlank()) add("${AppLocaleManager.tr("Температура", "Temp")}: ${recipe.chefTemperature}")
                if (recipe.chefTiming.isNotBlank()) add("${AppLocaleManager.tr("Тайминг", "Timing")}: ${recipe.chefTiming}")
                if (recipe.chefReadinessSign.isNotBlank()) add("${AppLocaleManager.tr("Готовность", "Readiness")}: ${recipe.chefReadinessSign}")
            }
            val chefBox = if (chefParts.isNotEmpty()) {
                val chefSheetLabel = AppLocaleManager.tr("Шпаргалка шефа", "Chef's sheet")
                """
                <div class="chef-sheet">
                    <strong>$chefSheetLabel:</strong> ${escapeHtml(chefParts.joinToString(" • "))}
                </div>
                """.trimIndent()
            } else ""

            val notesBox = if (recipe.notes.isNotBlank()) {
                val notesLabel = AppLocaleManager.tr("Заметки", "Notes")
                """
                <div class="chef-note">
                    <strong>$notesLabel:</strong> ${escapeHtml(recipe.notes)}
                </div>
                """.trimIndent()
            } else ""

            val postCookBox = if (recipe.postCookNote.isNotBlank()) {
                val postCookLabel = AppLocaleManager.tr("После готовки", "Post-cook note")
                """
                <div class="chef-note">
                    <strong>$postCookLabel:</strong> ${escapeHtml(recipe.postCookNote)}
                </div>
                """.trimIndent()
            } else ""

            "$chefBox\n$notesBox\n$postCookBox"
        } else ""

        val prepLabel = AppLocaleManager.tr("Подготовка", "Prep")
        val cookLabel = AppLocaleManager.tr("Приготовление", "Cook")
        return """
            <div class="$wrapperClass">
                <div class="header">
                    <div class="title">${escapeHtml(recipe.title)}</div>
                    <div class="meta-row">
                        <div class="meta-item"><strong>$prepLabel:</strong> $prepTimeStr</div>
                        <div class="meta-item"><strong>$cookLabel:</strong> $cookTimeStr</div>
                        $servingsHtml
                    </div>
                    $nutritionHtml
                </div>
                $ingredientsSectionHtml
                $stepsSectionHtml
                $chefAndNotesHtml
            </div>
        """.trimIndent()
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
