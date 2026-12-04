package com.aetnox.cooking.domain.exporter

import com.aetnox.cooking.data.entity.IngredientEntity
import com.aetnox.cooking.data.entity.RecipeEntity
import com.aetnox.cooking.data.entity.StepEntity
import com.aetnox.cooking.data.entity.TagEntity
import com.aetnox.cooking.data.relation.RecipeWithDetails
import com.aetnox.cooking.domain.converter.UnitConverter
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

object FlexibleDoubleSerializer : KSerializer<Double> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleDouble", PrimitiveKind.DOUBLE)

    override fun serialize(encoder: Encoder, value: Double) {
        encoder.encodeDouble(value)
    }

    override fun deserialize(decoder: Decoder): Double {
        val jsonDecoder = decoder as? JsonDecoder
            ?: return runCatching { decoder.decodeDouble() }.getOrDefault(0.0)
        val element = jsonDecoder.decodeJsonElement() as? JsonPrimitive ?: return 0.0
        return element.doubleOrNull
            ?: element.content.replace(',', '.').trim().toDoubleOrNull()
            ?: 0.0
    }
}

@Serializable
data class ExportableRecipe(
    val title: String,
    val description: String = "",
    val prepTimeMinutes: Int = 0,
    val cookTimeMinutes: Int = 0,
    val servingsEnabled: Boolean = true,
    val baseServings: Double = 4.0,
    val yieldUnit: String = "порций",
    val status: String = RecipeEntity.STATUS_PLANNED,
    val rating: Int = 0,
    val postCookNote: String = "",
    val chefHeatingType: String = "",
    val chefTemperature: String = "",
    val chefTiming: String = "",
    val chefReadinessSign: String = "",
    val notes: String = "",
    val rawNotes: String = "",
    val sourceUrl: String = "",
    val calories: Double? = null,
    val protein: Double? = null,
    val fat: Double? = null,
    val carbs: Double? = null,
    val ingredients: List<ExportableIngredient> = emptyList(),
    val steps: List<String> = emptyList(),
    val tags: List<String> = emptyList()
)

@Serializable
data class ExportableIngredient(
    val name: String,
    @Serializable(with = FlexibleDoubleSerializer::class)
    val amount: Double = 0.0,
    val unit: String = "г",
    val selectedUnit: String = unit,
    val gramsPerUnit: Double? = null,
    val note: String = "",
    val groupName: String = ""
)

@Serializable
data class ExportableCollection(
    val collectionId: String,
    val title: String,
    val description: String = "",
    val slug: String = "",
    val isPublic: Boolean = true,
    val accessCode: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val coverUri: String? = null,
    val isCloud: Boolean = false,
    val recipeIds: List<String> = emptyList()
)

@Serializable
data class ExportableAuthor(
    val authorSlug: String,
    val displayName: String,
    val addedAt: Long = System.currentTimeMillis(),
    val lastCheckedAt: Long = System.currentTimeMillis()
)

@Serializable
data class FullDatabaseExport(
    val version: Int = 1,
    val exportTimestamp: Long = System.currentTimeMillis(),
    val recipes: List<ExportableRecipe>,
    val collections: List<ExportableCollection> = emptyList(),
    val authors: List<ExportableAuthor> = emptyList()
)

enum class RecipeTextStyle {
    MESSENGER,
    MARKDOWN,
    COMPACT
}

data class RecipeTextFormatOptions(
    val style: RecipeTextStyle = RecipeTextStyle.MESSENGER,
    val includeMeta: Boolean = true,
    val includeChefSheet: Boolean = true,
    val includeNutrition: Boolean = true,
    val includeNotes: Boolean = true,
    val includeTags: Boolean = true,
    val includeSource: Boolean = true,
    val useCheckboxes: Boolean = false
)

object RecipeExporter {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val compactJson = Json {
        prettyPrint = false
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun formatHumanReadableText(
        recipeWithDetails: RecipeWithDetails,
        currentServings: Double = recipeWithDetails.recipe.baseServings,
        isEnglish: Boolean = com.aetnox.cooking.ui.util.AppLocaleManager.isEnglish,
        options: RecipeTextFormatOptions = RecipeTextFormatOptions()
    ): String {
        val recipe = recipeWithDetails.recipe
        val sb = StringBuilder()
        val isMd = options.style == RecipeTextStyle.MARKDOWN
        val isCompact = options.style == RecipeTextStyle.COMPACT

        if (isMd) {
            sb.append("# ").append(recipe.title).append("\n\n")
        } else {
            sb.append("📖 ").append(recipe.title).append("\n")
            if (!isCompact) {
                sb.append("━━━━━━━━━━━━━━━━━━━━\n")
            }
            sb.append("\n")
        }

        if (options.includeMeta) {
            val totalMin = recipe.prepTimeMinutes + recipe.cookTimeMinutes
            if (recipe.prepTimeMinutes > 0 || recipe.cookTimeMinutes > 0) {
                val timeLine = if (isEnglish) {
                    buildList {
                        if (recipe.prepTimeMinutes > 0) add("Prep: ${recipe.prepTimeMinutes} min")
                        if (recipe.cookTimeMinutes > 0) add("Cook: ${recipe.cookTimeMinutes} min")
                        if (recipe.prepTimeMinutes > 0 && recipe.cookTimeMinutes > 0) add("Total: $totalMin min")
                    }.joinToString(" • ")
                } else {
                    buildList {
                        if (recipe.prepTimeMinutes > 0) add("Подготовка: ${recipe.prepTimeMinutes} мин")
                        if (recipe.cookTimeMinutes > 0) add("Готовка: ${recipe.cookTimeMinutes} мин")
                        if (recipe.prepTimeMinutes > 0 && recipe.cookTimeMinutes > 0) add("Всего: $totalMin мин")
                    }.joinToString(" • ")
                }
                sb.append(if (isMd) "- **$timeLine**\n" else "⏱ $timeLine\n")
            }

            if (recipe.servingsEnabled) {
                val pcs = UnitConverter.formatAmount(currentServings, "шт")
                val yieldUnit = if (isEnglish && recipe.yieldUnit == "порций") "servings" else recipe.yieldUnit
                if (isEnglish) {
                    sb.append(if (isMd) "- **Servings:** $pcs $yieldUnit\n" else "🍽 Servings: $pcs $yieldUnit\n")
                } else {
                    sb.append(if (isMd) "- **Порций:** $pcs $yieldUnit\n" else "🍽 Порций: $pcs $yieldUnit\n")
                }
            }
        }

        if (!isCompact && options.includeNutrition) {
            val kbzh = buildList {
                recipe.calories?.let { add("${UnitConverter.formatAmount(it, "г")} ${if (isEnglish) "kcal" else "ккал"}") }
                recipe.protein?.let { add("${if (isEnglish) "P" else "Б"}: ${UnitConverter.formatAmount(it, "г")}") }
                recipe.fat?.let { add("${if (isEnglish) "F" else "Ж"}: ${UnitConverter.formatAmount(it, "г")}") }
                recipe.carbs?.let { add("${if (isEnglish) "C" else "У"}: ${UnitConverter.formatAmount(it, "г")}") }
            }
            if (kbzh.isNotEmpty()) {
                val line = kbzh.joinToString(" • ")
                if (isMd) {
                    sb.append(if (isEnglish) "- **Nutrition:** $line\n" else "- **КБЖУ:** $line\n")
                } else {
                    sb.append(if (isEnglish) "📊 Nutrition: $line\n" else "📊 КБЖУ: $line\n")
                }
            }
        }

        if (recipeWithDetails.ingredients.isNotEmpty()) {
            val ingHeader = when {
                isMd && isEnglish -> "\n## Ingredients\n\n"
                isMd -> "\n## Ингредиенты\n\n"
                isEnglish -> "\n🛒 Ingredients:\n"
                else -> "\n🛒 Ингредиенты:\n"
            }
            sb.append(ingHeader)

            val bullet = when {
                isMd && options.useCheckboxes -> "- [ ] "
                isMd -> "- "
                options.useCheckboxes -> "☐ "
                else -> "• "
            }

            val grouped = recipeWithDetails.ingredients.groupBy { it.groupName.trim() }
            grouped.forEach { (groupName, list) ->
                if (groupName.isNotEmpty()) {
                    sb.append(
                        when {
                            isMd -> "\n### $groupName\n"
                            else -> "\n📌 $groupName:\n"
                        }
                    )
                }
                for (ing in list) {
                    val formattedAmt = UnitConverter.scaleAndFormatAmount(
                        amount = ing.amount,
                        fromUnit = ing.unit,
                        toUnit = ing.selectedUnit,
                        baseServings = recipe.baseServings,
                        currentServings = currentServings,
                        ingredientName = ing.name,
                        customGramsPerUnit = ing.gramsPerUnit
                    )
                    val displayUnit = UnitConverter.formatUnitForDisplay(ing.selectedUnit, isEnglish)
                    sb.append(bullet)
                    sb.append(if (isMd) "**${ing.name}**" else ing.name)
                    if (formattedAmt.isNotEmpty()) {
                        sb.append(" — ").append(formattedAmt).append(" ").append(displayUnit)
                    }
                    if (ing.note.isNotBlank()) {
                        sb.append(" (").append(ing.note).append(")")
                    }
                    sb.append("\n")
                }
            }
        }

        if (recipeWithDetails.steps.isNotEmpty()) {
            val stepsHeader = when {
                isMd && isEnglish -> "\n## Instructions\n\n"
                isMd -> "\n## Приготовление\n\n"
                isEnglish -> "\n👨‍🍳 Cooking steps:\n"
                else -> "\n👨‍🍳 Приготовление:\n"
            }
            sb.append(stepsHeader)
            recipeWithDetails.steps.sortedBy { it.stepNumber }.forEach { step ->
                val cleanInstruction = com.aetnox.cooking.domain.parser.StepTokenParser.formatForPlainText(
                    step.instructionText,
                    isEnglish = isEnglish
                )
                sb.append(step.stepNumber).append(". ").append(cleanInstruction).append("\n")
                if (!isCompact) sb.append("\n")
            }
        }

        if (!isCompact && options.includeChefSheet) {
            val chefLines = buildList {
                if (recipe.chefHeatingType.isNotBlank()) add("${if (isEnglish) "Heat" else "Нагрев"}: ${recipe.chefHeatingType}")
                if (recipe.chefTemperature.isNotBlank()) add("${if (isEnglish) "Temp" else "Температура"}: ${recipe.chefTemperature}")
                if (recipe.chefTiming.isNotBlank()) add("${if (isEnglish) "Timing" else "Тайминг"}: ${recipe.chefTiming}")
                if (recipe.chefReadinessSign.isNotBlank()) add("${if (isEnglish) "Readiness" else "Готовность"}: ${recipe.chefReadinessSign}")
            }
            if (chefLines.isNotEmpty()) {
                if (isMd) {
                    sb.append(if (isEnglish) "\n## Chef's Cheat Sheet\n" else "\n## Шпаргалка шефа\n")
                    chefLines.forEach { sb.append("> $it\n") }
                } else {
                    sb.append(if (isEnglish) "\n🔥 Chef's Sheet:\n" else "\n🔥 Шпаргалка шефа:\n")
                    chefLines.forEach { sb.append("• $it\n") }
                }
            }
        }

        if (!isCompact && options.includeNotes) {
            if (recipe.notes.isNotBlank()) {
                val notesTitle = when {
                    isMd && isEnglish -> "\n## Notes\n"
                    isMd -> "\n## Заметки\n"
                    isEnglish -> "\n💡 Notes:\n"
                    else -> "\n💡 Заметки:\n"
                }
                sb.append(notesTitle).append(recipe.notes.trim()).append("\n")
            }
            if (recipe.postCookNote.isNotBlank()) {
                val postTitle = when {
                    isMd && isEnglish -> "\n## Post-Cook Notes\n"
                    isMd -> "\n## Выводы после готовки\n"
                    isEnglish -> "\n📝 Post-cook notes:\n"
                    else -> "\n📝 После готовки:\n"
                }
                sb.append(postTitle).append(recipe.postCookNote.trim()).append("\n")
            }
        }

        if (!isCompact && options.includeTags && recipeWithDetails.tags.isNotEmpty()) {
            val tagLine = recipeWithDetails.tags.joinToString(" ") { "#${it.name.trim().replace(" ", "_")}" }
            sb.append("\n").append(tagLine).append("\n")
        }

        if (!isCompact && options.includeSource && recipe.sourceUrl.isNotBlank()) {
            val sourceTitle = if (isEnglish) "\n🔗 Source: " else "\n🔗 Источник: "
            sb.append(sourceTitle).append(recipe.sourceUrl.trim()).append("\n")
        }

        return sb.toString().trim()
    }

    fun formatMultipleRecipesText(
        items: List<Pair<RecipeWithDetails, Double>>,
        options: RecipeTextFormatOptions = RecipeTextFormatOptions(),
        isEnglish: Boolean = com.aetnox.cooking.ui.util.AppLocaleManager.isEnglish
    ): String {
        val separator = if (options.style == RecipeTextStyle.MARKDOWN) "\n\n---\n\n" else "\n\n════════════════════\n\n"
        return items.joinToString(separator) { (details, servings) ->
            formatHumanReadableText(
                recipeWithDetails = details,
                currentServings = servings,
                isEnglish = isEnglish,
                options = options
            )
        }
    }

    fun exportSingleRecipeToJson(recipeWithDetails: RecipeWithDetails, prettyPrint: Boolean = false): String {
        val exportable = recipeToExportable(recipeWithDetails)
        return if (prettyPrint) json.encodeToString(exportable) else compactJson.encodeToString(exportable)
    }

    fun exportMultipleRecipesToJson(recipes: List<RecipeWithDetails>, prettyPrint: Boolean = true): String {
        val exportList = recipes.map { recipeToExportable(it) }
        val dbExport = FullDatabaseExport(recipes = exportList)
        return if (prettyPrint) json.encodeToString(dbExport) else compactJson.encodeToString(dbExport)
    }

    fun createRecipeShareFileUri(context: android.content.Context, recipeWithDetails: RecipeWithDetails): android.net.Uri? {
        return try {
            val jsonStr = exportSingleRecipeToJson(recipeWithDetails, prettyPrint = true)
            val cacheDir = java.io.File(context.cacheDir, "recipes").apply { mkdirs() }
            val sanitizeName = recipeWithDetails.recipe.title
                .replace(Regex("[^a-zA-Zа-яА-Я0-9_]"), "_")
                .take(30)
                .ifBlank { "recipe" }
            val file = java.io.File(cacheDir, "$sanitizeName.json")
            file.writeText(jsonStr)
            androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        } catch (_: Exception) {
            null
        }
    }

    fun createRecipesBatchShareFileUri(
        context: android.content.Context,
        recipes: List<RecipeWithDetails>,
        fileNamePrefix: String = "Cookin_Recipes"
    ): android.net.Uri? {
        return try {
            val jsonStr = exportMultipleRecipesToJson(recipes, prettyPrint = true)
            val cacheDir = java.io.File(context.cacheDir, "recipes").apply { mkdirs() }
            val timeStamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.getDefault()).format(java.util.Date())
            val file = java.io.File(cacheDir, "${fileNamePrefix}_$timeStamp.json")
            file.writeText(jsonStr)
            androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        } catch (_: Exception) {
            null
        }
    }

    fun createBackupShareFileUri(context: android.content.Context, jsonStr: String): android.net.Uri? {
        return try {
            val cacheDir = java.io.File(context.cacheDir, "backups").apply { mkdirs() }
            val timeStamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.getDefault()).format(java.util.Date())
            val file = java.io.File(cacheDir, "Cooking_Backup_$timeStamp.json")
            file.writeText(jsonStr)
            androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        } catch (_: Exception) {
            null
        }
    }

    fun exportDatabaseToJson(
        recipes: List<RecipeWithDetails>,
        collections: List<ExportableCollection> = emptyList(),
        authors: List<ExportableAuthor> = emptyList()
    ): String {
        val exportList = recipes.map { recipeToExportable(it) }
        val dbExport = FullDatabaseExport(
            recipes = exportList,
            collections = collections,
            authors = authors
        )
        return json.encodeToString(dbExport)
    }

    fun importSingleRecipeFromJson(jsonStr: String): RecipeWithDetails {
        val exportable = json.decodeFromString<ExportableRecipe>(jsonStr)
        return exportableToRecipeWithDetails(exportable)
    }

    fun importDatabaseFromJson(jsonStr: String): FullDatabaseExport {
        return json.decodeFromString<FullDatabaseExport>(jsonStr)
    }

    private fun recipeToExportable(recipeWithDetails: RecipeWithDetails): ExportableRecipe {
        val r = recipeWithDetails.recipe
        return ExportableRecipe(
            title = r.title,
            description = r.description,
            prepTimeMinutes = r.prepTimeMinutes,
            cookTimeMinutes = r.cookTimeMinutes,
            servingsEnabled = r.servingsEnabled,
            baseServings = r.baseServings,
            yieldUnit = r.yieldUnit,
            status = r.status,
            rating = r.rating,
            postCookNote = r.postCookNote,
            chefHeatingType = r.chefHeatingType,
            chefTemperature = r.chefTemperature,
            chefTiming = r.chefTiming,
            chefReadinessSign = r.chefReadinessSign,
            notes = r.notes,
            rawNotes = r.rawNotes,
            sourceUrl = r.sourceUrl,
            calories = r.calories,
            protein = r.protein,
            fat = r.fat,
            carbs = r.carbs,
            ingredients = recipeWithDetails.ingredients.map {
                ExportableIngredient(
                    name = it.name,
                    amount = it.amount,
                    unit = it.unit,
                    selectedUnit = it.selectedUnit,
                    gramsPerUnit = it.gramsPerUnit,
                    note = it.note,
                    groupName = it.groupName
                )
            },
            steps = recipeWithDetails.steps.sortedBy { it.stepNumber }.map { it.instructionText },
            tags = recipeWithDetails.tags.map { it.name }
        )
    }

    fun exportableToRecipeWithDetails(exp: ExportableRecipe): RecipeWithDetails {
        val recipe = RecipeEntity(
            title = exp.title,
            description = exp.description,
            prepTimeMinutes = exp.prepTimeMinutes,
            cookTimeMinutes = exp.cookTimeMinutes,
            servingsEnabled = exp.servingsEnabled,
            baseServings = exp.baseServings,
            yieldUnit = exp.yieldUnit,
            status = exp.status,
            rating = exp.rating,
            postCookNote = exp.postCookNote,
            chefHeatingType = exp.chefHeatingType,
            chefTemperature = exp.chefTemperature,
            chefTiming = exp.chefTiming,
            chefReadinessSign = exp.chefReadinessSign,
            notes = exp.notes,
            rawNotes = exp.rawNotes,
            sourceUrl = exp.sourceUrl,
            calories = exp.calories,
            protein = exp.protein,
            fat = exp.fat,
            carbs = exp.carbs
        )

        val ingredients = exp.ingredients.mapIndexed { index, ing ->
            IngredientEntity(
                recipeId = 0,
                refId = index + 1,
                name = ing.name,
                amount = ing.amount,
                unit = ing.unit,
                selectedUnit = ing.selectedUnit,
                gramsPerUnit = ing.gramsPerUnit,
                note = ing.note,
                groupName = ing.groupName,
                orderIndex = index
            )
        }

        val steps = exp.steps.mapIndexed { index, stepText ->
            StepEntity(
                recipeId = 0,
                stepNumber = index + 1,
                instructionText = stepText
            )
        }

        val tags = exp.tags.map { TagEntity(name = it) }

        return RecipeWithDetails(
            recipe = recipe,
            ingredients = ingredients,
            steps = steps,
            tags = tags
        )
    }

    fun recipeToBackupDto(recipeWithDetails: RecipeWithDetails): com.aetnox.cooking.data.remote.model.BackupRecipeDto {
        val r = recipeWithDetails.recipe
        val validStatus = when (r.status) {
            RecipeEntity.STATUS_VERIFIED -> RecipeEntity.STATUS_VERIFIED
            RecipeEntity.STATUS_NEEDS_WORK -> RecipeEntity.STATUS_NEEDS_WORK
            RecipeEntity.STATUS_ARCHIVED -> RecipeEntity.STATUS_ARCHIVED
            else -> RecipeEntity.STATUS_PLANNED
        }
        return com.aetnox.cooking.data.remote.model.BackupRecipeDto(
            id = if (r.id > 0) r.id else null,
            title = r.title.ifBlank { "Рецепт" }.take(200),
            description = null,
            prepTimeMinutes = r.prepTimeMinutes.coerceIn(0, 10080),
            cookTimeMinutes = r.cookTimeMinutes.coerceIn(0, 10080),
            servingsEnabled = r.servingsEnabled,
            baseServings = r.baseServings.coerceIn(0.1, 999.0),
            yieldUnit = r.yieldUnit.ifBlank { "порций" }.take(30),
            status = validStatus,
            isFavorite = r.isFavorite,
            rating = r.rating.coerceIn(0, 5),
            postCookNote = r.postCookNote.take(2000),
            chefHeatingType = r.chefHeatingType.take(100),
            chefTemperature = r.chefTemperature.take(20),
            notes = r.notes.take(2000),
            calories = r.calories?.coerceIn(0.0, 100000.0),
            protein = r.protein?.coerceIn(0.0, 100000.0),
            fat = r.fat?.coerceIn(0.0, 100000.0),
            carbs = r.carbs?.coerceIn(0.0, 100000.0),
            cloudId = r.cloudId?.ifBlank { null }?.take(120),
            cloudAccessCode = r.cloudAccessCode?.ifBlank { null }?.take(20),
            createdAt = if (r.createdAt > 0L) r.createdAt else System.currentTimeMillis(),
            updatedAt = if (r.updatedAt > 0L) r.updatedAt else System.currentTimeMillis(),
            ingredients = recipeWithDetails.ingredients.take(150).map { ing ->
                com.aetnox.cooking.data.remote.model.BackupIngredientDto(
                    name = ing.name.ifBlank { "Ингредиент" },
                    amount = ing.amount.coerceAtLeast(0.0),
                    unit = ing.unit.ifBlank { "г" },
                    selectedUnit = ing.selectedUnit.ifBlank { ing.unit.ifBlank { "г" } },
                    gramsPerUnit = ing.gramsPerUnit,
                    note = ing.note,
                    groupName = ing.groupName
                )
            },
            steps = recipeWithDetails.steps.sortedBy { it.stepNumber }.take(100).map { it.instructionText },
            tags = recipeWithDetails.tags.take(30).map { it.name }
        )
    }

    fun backupDtoToRecipeWithDetails(dto: com.aetnox.cooking.data.remote.model.BackupRecipeDto): RecipeWithDetails {
        val recipe = RecipeEntity(
            id = dto.id ?: 0L,
            title = dto.title,
            prepTimeMinutes = dto.prepTimeMinutes,
            cookTimeMinutes = dto.cookTimeMinutes,
            servingsEnabled = dto.servingsEnabled,
            baseServings = dto.baseServings,
            yieldUnit = dto.yieldUnit,
            status = dto.status,
            isFavorite = dto.isFavorite,
            rating = dto.rating,
            postCookNote = dto.postCookNote,
            chefHeatingType = dto.chefHeatingType,
            chefTemperature = dto.chefTemperature,
            notes = dto.notes,
            calories = dto.calories,
            protein = dto.protein,
            fat = dto.fat,
            carbs = dto.carbs,
            cloudId = dto.cloudId,
            cloudAccessCode = dto.cloudAccessCode,
            createdAt = if (dto.createdAt > 0L) dto.createdAt else System.currentTimeMillis(),
            updatedAt = if (dto.updatedAt > 0L) dto.updatedAt else System.currentTimeMillis()
        )

        val ingredients = dto.ingredients.mapIndexed { index, ing ->
            IngredientEntity(
                recipeId = recipe.id,
                name = ing.name,
                amount = ing.amount,
                unit = ing.unit,
                selectedUnit = ing.selectedUnit,
                gramsPerUnit = ing.gramsPerUnit,
                note = ing.note,
                groupName = ing.groupName,
                orderIndex = index
            )
        }

        val steps = dto.steps.mapIndexed { index, stepText ->
            StepEntity(
                recipeId = recipe.id,
                stepNumber = index + 1,
                instructionText = stepText
            )
        }

        val tags = dto.tags.map { TagEntity(name = it) }

        return RecipeWithDetails(
            recipe = recipe,
            ingredients = ingredients,
            steps = steps,
            tags = tags
        )
    }
}
