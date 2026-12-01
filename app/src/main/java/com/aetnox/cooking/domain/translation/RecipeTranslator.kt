package com.aetnox.cooking.domain.translation

import android.content.Context
import com.aetnox.cooking.data.entity.IngredientEntity
import com.aetnox.cooking.data.entity.RecipeEntity
import com.aetnox.cooking.data.entity.StepEntity
import com.aetnox.cooking.data.local.TagTranslationCache
import com.aetnox.cooking.data.remote.model.RecipeSearchIndexDto
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class TranslatedRecipeResult(
    val titleEn: String,
    val descriptionEn: String,
    val ingredientsEn: List<String>,
    val stepsEn: List<String>,
    val tagsEn: List<String>,
    val ingredientNotesEn: List<String> = emptyList(),
    val ingredientGroupsEn: List<String> = emptyList(),
    val chefHeatingTypeEn: String = "",
    val chefTemperatureEn: String = "",
    val chefTimingEn: String = "",
    val chefReadinessSignEn: String = "",
    val notesEn: String = "",
    val postCookNoteEn: String = ""
)

object RecipeTranslator {

    private val atRegex = Regex("""@\[(.*?)\]""")
    private val braceAtRegex = Regex("""@\{(.*?)\}""")
    private val hashRegex = Regex("""#\[(.*?)\]""")
    private val ingGroupRegex = Regex("""^(.*?)\s*\((.*?)\)$""")
    private val refTokenRegex = Regex("""@\[#(\d+)(?:\|([^\]]*))?\]""")
    private val unitOrNumberRegex = Regex("""(?<![\p{L}\p{N}_])\d+(?:[.,]\d+)?\s*(?:кг|г|мг|л|мл|шт|ст\.?\s*л\.?|ч\.?\s*л\.?|°[CF]|min|sec|h|kg|g|ml|l|pcs|tbsp|tsp)?(?![\p{L}\p{N}_])""", RegexOption.IGNORE_CASE)
    private val placeholderRegex = Regex("""(?:_{1,2}|\[)\s*[tт][oо][kк](?:[eе][nн])?[_\s]?(\d+)\s*(?:_{1,2}|\])""", RegexOption.IGNORE_CASE)
    private val orphanedPlaceholderRegex = Regex("""\s*_{1,2}[tт][oо][kк](?:[eе][nн])?_\d+_{1,2}\s*""", RegexOption.IGNORE_CASE)
    private val hyKeyIndexedRegex = Regex("""^[ISGMCN]\d+$""")
    private val hySingleKeys = setOf("T", "D", "CH", "CT", "CM", "CR", "NT", "PN")
    private val nonEnglishLetterRegex = Regex("""(?![A-Za-z])\p{L}""")
    private val json = Json { ignoreUnknownKeys = true }

    fun hasNonEnglishLetters(text: String): Boolean = nonEnglishLetterRegex.containsMatchIn(text)

    private fun getLanguageNameForPrompt(langCode: String): String {
        return when (langCode.lowercase().trim()) {
            "en" -> "English"
            "ru" -> "Russian"
            "de" -> "German"
            "fr" -> "French"
            "es" -> "Spanish"
            "it" -> "Italian"
            "zh" -> "Chinese"
            "ja" -> "Japanese"
            "ko" -> "Korean"
            "pt" -> "Portuguese"
            "tr" -> "Turkish"
            "ar" -> "Arabic"
            else -> java.util.Locale.forLanguageTag(langCode).getDisplayLanguage(java.util.Locale.ENGLISH).ifBlank { langCode }
        }
    }

    internal fun String.toSentenceCaseIfAllCaps(): String {
        val letters = filter { it.isLetter() }
        if (letters.isEmpty()) return this
        if (letters.any { it.isLowerCase() }) return this
        return lowercase().replaceFirstChar { it.uppercase() }
    }

    suspend fun detectSourceLanguage(steps: List<StepEntity>, fallbackText: String = ""): String {
        val sample = steps.take(3).joinToString(" ") { it.instructionText }.ifBlank { fallbackText }
        if (sample.isBlank()) return TranslateLanguage.RUSSIAN
        val detected = identifyLanguage(sample)
        return detected?.let { TranslateLanguage.fromLanguageTag(it) } ?: TranslateLanguage.RUSSIAN
    }

    suspend fun translateRecipeBatch(
        context: Context,
        recipe: RecipeEntity,
        ingredients: List<IngredientEntity>,
        steps: List<StepEntity>,
        tags: List<String>,
        targetLanguage: String = TranslateLanguage.ENGLISH
    ): TranslatedRecipeResult = withContext(Dispatchers.Default) {
        val mode = HyTranslationModelManager.getEngineMode(context)
        if (mode == TranslationEngineMode.QUALITY_HY_MT && HyTranslationModelManager.isModelDownloaded(context)) {
            if (recipe.contentHash.isNotBlank()) {
                HyTranslationModelManager.getCachedTranslation(context, recipe.contentHash, targetLanguage)?.let { cachedJson ->
                    runCatching { json.decodeFromString<TranslatedRecipeResult>(cachedJson) }.getOrNull()?.let {
                        return@withContext it
                    }
                }
            }
            val hyResult = runCatching {
                translateWithHyMt(context, recipe, ingredients, steps, tags, targetLanguage)
            }.getOrNull()
            if (hyResult != null) {
                if (recipe.contentHash.isNotBlank()) {
                    HyTranslationModelManager.putCachedTranslation(
                        context,
                        recipe.contentHash,
                        targetLanguage,
                        json.encodeToString(hyResult)
                    )
                }
                return@withContext hyResult
            }
        }

        val sourceLanguage = detectSourceLanguage(steps, recipe.title)
        if (sourceLanguage == targetLanguage) {
            return@withContext TranslatedRecipeResult(
                titleEn = recipe.title,
                descriptionEn = recipe.description,
                ingredientsEn = ingredients.map { it.name },
                stepsEn = steps.map { it.instructionText },
                tagsEn = tags,
                ingredientNotesEn = ingredients.map { it.note },
                ingredientGroupsEn = ingredients.map { it.groupName },
                chefHeatingTypeEn = recipe.chefHeatingType,
                chefTemperatureEn = recipe.chefTemperature,
                chefTimingEn = recipe.chefTiming,
                chefReadinessSignEn = recipe.chefReadinessSign,
                notesEn = recipe.notes,
                postCookNoteEn = recipe.postCookNote
            )
        }

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(sourceLanguage)
            .setTargetLanguage(targetLanguage)
            .build()
        val client = Translation.getClient(options)
        TagTranslationCache.load(context)

        try {
            client.downloadModelIfNeeded().await()
            suspend fun trField(raw: String): String {
                if (raw.isBlank()) return ""
                return runCatching { client.translate(raw.toSentenceCaseIfAllCaps()).await() }
                    .getOrDefault(raw)
            }

            val titleTrans = trField(recipe.title).ifBlank { recipe.title }
            val descTrans = trField(recipe.description)

            val ingredientsTrans = ingredients.map { ing -> trField(ing.name).ifBlank { ing.name } }
            val ingredientNotesTrans = ingredients.map { ing -> trField(ing.note) }
            val uniqueGroups = ingredients.mapNotNull { it.groupName.trim().takeIf { g -> g.isNotEmpty() } }.distinct()
            val groupMap = uniqueGroups.associateWith { trField(it) }
            val ingredientGroupsTrans = ingredients.map { ing ->
                val g = ing.groupName.trim()
                if (g.isEmpty()) "" else (groupMap[g] ?: ing.groupName)
            }

            val ingRefMap = ingredients.mapIndexedNotNull { idx, ing ->
                val refId = ing.refId.takeIf { it > 0 } ?: return@mapIndexedNotNull null
                val transName = ingredientsTrans.getOrNull(idx) ?: ing.name
                refId to transName
            }.toMap()
            val legacyIngMap = buildLegacyIngredientMap(ingredients, ingredientsTrans)

            val timerLabels = extractTimerLabels(steps)
            val timerLabelMap = timerLabels.associateWith { label -> trField(label).ifBlank { label } }

            val stepsTrans = steps.map { step ->
                translateStepWithClient(
                    client = client,
                    stepText = step.instructionText,
                    sourceLang = sourceLanguage,
                    targetLang = targetLanguage,
                    ingredientTranslations = ingRefMap,
                    legacyIngredientTranslations = legacyIngMap,
                    legacyGroupTranslations = groupMap.mapKeys { it.key.lowercase() },
                    timerLabelTranslations = timerLabelMap
                )
            }

            val tagsTrans = tags.map { tag ->
                translateTagWithClient(context, client, tag, sourceLanguage, targetLanguage)
            }

            TranslatedRecipeResult(
                titleEn = titleTrans,
                descriptionEn = descTrans,
                ingredientsEn = ingredientsTrans,
                stepsEn = stepsTrans,
                tagsEn = tagsTrans,
                ingredientNotesEn = ingredientNotesTrans,
                ingredientGroupsEn = ingredientGroupsTrans,
                chefHeatingTypeEn = trField(recipe.chefHeatingType),
                chefTemperatureEn = trField(recipe.chefTemperature),
                chefTimingEn = trField(recipe.chefTiming),
                chefReadinessSignEn = trField(recipe.chefReadinessSign),
                notesEn = trField(recipe.notes),
                postCookNoteEn = trField(recipe.postCookNote)
            )
        } finally {
            client.close()
        }
    }

    suspend fun buildSearchIndex(
        context: Context,
        recipe: RecipeEntity,
        ingredients: List<IngredientEntity>,
        steps: List<StepEntity>,
        tags: List<String>
    ): RecipeSearchIndexDto {
        return translateCloudFieldsToEnglish(
            context = context,
            title = recipe.title,
            description = recipe.description,
            ingredientNames = ingredients.map { it.name },
            tags = tags
        )
    }

    /**
     * Переводит название, теги, названия ингредиентов и (опционально) описание на английский
     * для выгрузки рецепта в облако. Работает даже при смешанном языке полей (например,
     * английский title и русские ингредиенты).
     */
    suspend fun translateCloudFieldsToEnglish(
        context: Context,
        title: String,
        description: String,
        ingredientNames: List<String>,
        tags: List<String>
    ): RecipeSearchIndexDto = withContext(Dispatchers.Default) {
        val needsTranslation = hasNonEnglishLetters(title) ||
            tags.any { hasNonEnglishLetters(it) } ||
            ingredientNames.any { hasNonEnglishLetters(it) }

        if (!needsTranslation) {
            return@withContext RecipeSearchIndexDto(
                titleEn = title.trim().take(200),
                tagsEn = tags.map { it.trim() }.filter { it.isNotBlank() },
                ingredientsEn = ingredientNames.map { it.trim() }.filter { it.isNotBlank() },
                descriptionEn = if (hasNonEnglishLetters(description)) "" else description.trim().take(300)
            )
        }

        val mode = HyTranslationModelManager.getEngineMode(context)
        if (mode == TranslationEngineMode.QUALITY_HY_MT && HyTranslationModelManager.isModelDownloaded(context)) {
            val hyResult = runCatching {
                translateWithHyMt(
                    context = context,
                    recipe = RecipeEntity(title = title, description = description),
                    ingredients = ingredientNames.map { IngredientEntity(recipeId = 0L, name = it) },
                    steps = emptyList(),
                    tags = tags,
                    targetLanguage = TranslateLanguage.ENGLISH
                )
            }.getOrNull()
            if (hyResult != null) {
                val hyTitle = if (hasNonEnglishLetters(title)) hyResult.titleEn.trim() else title.trim()
                val hyTags = tags.mapIndexed { idx, orig ->
                    if (hasNonEnglishLetters(orig)) hyResult.tagsEn.getOrNull(idx)?.trim().orEmpty().ifBlank { orig } else orig.trim()
                }.filter { it.isNotBlank() }
                val hyIngs = ingredientNames.mapIndexed { idx, orig ->
                    if (hasNonEnglishLetters(orig)) hyResult.ingredientsEn.getOrNull(idx)?.trim().orEmpty().ifBlank { orig } else orig.trim()
                }.filter { it.isNotBlank() }
                val hyOk = hyTitle.isNotBlank() &&
                    !hasNonEnglishLetters(hyTitle) &&
                    hyTags.none { hasNonEnglishLetters(it) } &&
                    hyIngs.none { hasNonEnglishLetters(it) }
                if (hyOk) {
                    return@withContext RecipeSearchIndexDto(
                        titleEn = hyTitle.take(200),
                        tagsEn = hyTags,
                        ingredientsEn = hyIngs,
                        descriptionEn = hyResult.descriptionEn.trim().take(300)
                    )
                }
            }
        }

        val nonEnglishSample = (listOf(title) + tags + ingredientNames)
            .filter { hasNonEnglishLetters(it) }
            .joinToString(" ")
            .take(500)
        val detected = if (nonEnglishSample.isNotBlank()) identifyLanguage(nonEnglishSample) else null
        val sourceLanguage = detected
            ?.let { TranslateLanguage.fromLanguageTag(it) }
            ?.takeIf { it != TranslateLanguage.ENGLISH }
            ?: TranslateLanguage.RUSSIAN

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(sourceLanguage)
            .setTargetLanguage(TranslateLanguage.ENGLISH)
            .build()
        val client = Translation.getClient(options)
        TagTranslationCache.load(context)

        try {
            client.downloadModelIfNeeded().await()
            suspend fun trField(raw: String): String {
                val trimmed = raw.trim()
                if (trimmed.isBlank() || !hasNonEnglishLetters(trimmed)) return trimmed
                return runCatching { client.translate(trimmed.toSentenceCaseIfAllCaps()).await().trim() }
                    .getOrDefault(trimmed)
            }

            val titleEn = trField(title).ifBlank { title.trim() }
            val descEn = if (description.isBlank()) "" else trField(description)
            val ingsEn = ingredientNames.map { trField(it) }.filter { it.isNotBlank() }
            val tagsEn = tags.map { rawTag ->
                val trimmed = rawTag.trim()
                if (trimmed.isBlank() || !hasNonEnglishLetters(trimmed)) {
                    trimmed
                } else {
                    translateTagWithClient(context, client, trimmed, sourceLanguage, TranslateLanguage.ENGLISH)
                }
            }.filter { it.isNotBlank() }

            RecipeSearchIndexDto(
                titleEn = titleEn.take(200),
                tagsEn = tagsEn,
                ingredientsEn = ingsEn,
                descriptionEn = descEn.take(300)
            )
        } finally {
            client.close()
        }
    }

    private fun translateWithHyMt(
        context: Context,
        recipe: RecipeEntity,
        ingredients: List<IngredientEntity>,
        steps: List<StepEntity>,
        tags: List<String>,
        targetLanguage: String
    ): TranslatedRecipeResult? {
        if (!HyMtNativeEngine.isAvailable()) return null
        val modelPath = HyTranslationModelManager.getModelFile(context).absolutePath

        val lines = mutableListOf<String>()
        lines.add("T: ${recipe.title.toSentenceCaseIfAllCaps()}")
        if (recipe.description.isNotBlank()) {
            lines.add("D: ${recipe.description.toSentenceCaseIfAllCaps()}")
        }
        ingredients.forEachIndexed { idx, ing ->
            lines.add("I$idx: ${ing.name.toSentenceCaseIfAllCaps()}")
            if (ing.note.isNotBlank()) {
                lines.add("N$idx: ${ing.note.toSentenceCaseIfAllCaps()}")
            }
        }
        val uniqueGroups = ingredients.mapNotNull { it.groupName.trim().takeIf { g -> g.isNotEmpty() } }.distinct()
        uniqueGroups.forEachIndexed { idx, group ->
            lines.add("C$idx: ${group.toSentenceCaseIfAllCaps()}")
        }
        val stepPlaceholders = mutableListOf<Map<String, String>>()
        steps.forEachIndexed { idx, step ->
            val (masked, map) = maskProtectedTokens(step.instructionText)
            stepPlaceholders.add(map)
            lines.add("S${idx + 1}: $masked")
        }
        val timerLabels = extractTimerLabels(steps)
        timerLabels.forEachIndexed { idx, label ->
            lines.add("M$idx: ${label.toSentenceCaseIfAllCaps()}")
        }
        tags.forEachIndexed { idx, tag ->
            lines.add("G$idx: ${tag.toSentenceCaseIfAllCaps()}")
        }
        if (recipe.chefHeatingType.isNotBlank()) lines.add("CH: ${recipe.chefHeatingType.toSentenceCaseIfAllCaps()}")
        if (recipe.chefTemperature.isNotBlank()) lines.add("CT: ${recipe.chefTemperature}")
        if (recipe.chefTiming.isNotBlank()) lines.add("CM: ${recipe.chefTiming}")
        if (recipe.chefReadinessSign.isNotBlank()) lines.add("CR: ${recipe.chefReadinessSign.toSentenceCaseIfAllCaps()}")
        if (recipe.notes.isNotBlank()) lines.add("NT: ${recipe.notes}")
        if (recipe.postCookNote.isNotBlank()) lines.add("PN: ${recipe.postCookNote}")

        val payload = lines.joinToString("\n")
        val targetLangName = getLanguageNameForPrompt(targetLanguage)
        val prompt = "Translate the following recipe lines into $targetLangName. Keep all prefixes (T:, D:, I0:, N0:, C0:, S1:, M0:, G0:, CH:, CT:, CM:, CR:, NT:, PN:) exactly as is. Keep placeholders like __TOK_0__ unchanged and uppercase:\n$payload\n\nTranslation:\n"
        val maxNewTokens = (payload.length * 1.6 + 64).toInt().coerceIn(96, 2048)

        val output = HyMtNativeEngine.translate(modelPath, prompt, maxNewTokens) ?: return null
        val outMap = parseHyMtOutput(output)

        if (!outMap.containsKey("T")) return null
        // Если модель не дописала хотя бы один шаг, не смешиваем языки в рецепте
        for (idx in steps.indices) {
            if (!outMap.containsKey("S${idx + 1}")) return null
        }

        val titleOut = outMap["T"] ?: recipe.title
        val descOut = if (recipe.description.isNotBlank()) (outMap["D"] ?: recipe.description) else ""
        val ingsOut = ingredients.mapIndexed { idx, ing -> outMap["I$idx"] ?: ing.name }
        val ingNotesOut = ingredients.mapIndexed { idx, ing ->
            if (ing.note.isBlank()) "" else (outMap["N$idx"] ?: ing.note)
        }
        val groupMap = uniqueGroups.mapIndexed { idx, group ->
            group to (outMap["C$idx"] ?: group)
        }.toMap()
        val ingGroupsOut = ingredients.map { ing ->
            val g = ing.groupName.trim()
            if (g.isEmpty()) "" else (groupMap[g] ?: ing.groupName)
        }

        val ingRefMap = ingredients.mapIndexedNotNull { idx, ing ->
            val refId = ing.refId.takeIf { it > 0 } ?: return@mapIndexedNotNull null
            val transName = ingsOut.getOrNull(idx) ?: ing.name
            refId to transName
        }.toMap()
        val legacyIngMap = buildLegacyIngredientMap(ingredients, ingsOut)
        val timerLabelMap = timerLabels.mapIndexedNotNull { idx, label ->
            val trans = outMap["M$idx"]?.takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
            label to trans
        }.toMap()

        val stepsOut = steps.mapIndexed { idx, step ->
            val rawOut = outMap["S${idx + 1}"] ?: return@mapIndexed step.instructionText
            unmaskProtectedTokens(
                text = rawOut,
                map = stepPlaceholders[idx],
                ingredientTranslations = ingRefMap,
                legacyIngredientTranslations = legacyIngMap,
                legacyGroupTranslations = groupMap.mapKeys { it.key.lowercase() },
                timerLabelTranslations = timerLabelMap
            )
        }
        val tagsOut = tags.mapIndexed { idx, tag -> (outMap["G$idx"] ?: tag).lowercase().trim() }

        return TranslatedRecipeResult(
            titleEn = titleOut,
            descriptionEn = descOut,
            ingredientsEn = ingsOut,
            stepsEn = stepsOut,
            tagsEn = tagsOut,
            ingredientNotesEn = ingNotesOut,
            ingredientGroupsEn = ingGroupsOut,
            chefHeatingTypeEn = if (recipe.chefHeatingType.isBlank()) "" else (outMap["CH"] ?: recipe.chefHeatingType),
            chefTemperatureEn = if (recipe.chefTemperature.isBlank()) "" else (outMap["CT"] ?: recipe.chefTemperature),
            chefTimingEn = if (recipe.chefTiming.isBlank()) "" else (outMap["CM"] ?: recipe.chefTiming),
            chefReadinessSignEn = if (recipe.chefReadinessSign.isBlank()) "" else (outMap["CR"] ?: recipe.chefReadinessSign),
            notesEn = if (recipe.notes.isBlank()) "" else (outMap["NT"] ?: recipe.notes),
            postCookNoteEn = if (recipe.postCookNote.isBlank()) "" else (outMap["PN"] ?: recipe.postCookNote)
        )
    }

    internal fun parseHyMtOutput(output: String): Map<String, String> {
        var currentKey: String? = null
        val outMap = linkedMapOf<String, StringBuilder>()
        output.lines().forEach { line ->
            val colonIdx = line.indexOf(':')
            val potentialKey = if (colonIdx in 1..6) line.substring(0, colonIdx).trim() else null
            val isKnownPrefix = potentialKey != null && (
                potentialKey in hySingleKeys || hyKeyIndexedRegex.matches(potentialKey)
            )
            if (isKnownPrefix) {
                currentKey = potentialKey
                val valStr = line.substring(colonIdx + 1).trim()
                outMap[potentialKey!!] = StringBuilder(valStr)
            } else if (currentKey != null && line.isNotBlank()) {
                outMap[currentKey]?.append(" ")?.append(line.trim())
            }
        }
        return outMap.mapValues { it.value.toString().trim() }
    }

    private fun extractTimerLabels(steps: List<StepEntity>): List<String> {
        val labels = linkedSetOf<String>()
        steps.forEach { step ->
            hashRegex.findAll(step.instructionText).forEach { m ->
                val inner = m.groupValues[1]
                inner.split("/").forEach { phase ->
                    if (phase.contains("|")) {
                        val label = phase.substringAfter("|").trim()
                        if (label.isNotBlank()) labels.add(label)
                    }
                }
            }
        }
        return labels.toList()
    }

    private fun buildLegacyIngredientMap(
        ingredients: List<IngredientEntity>,
        translatedNames: List<String>
    ): Map<String, String> {
        val map = linkedMapOf<String, String>()
        ingredients.forEachIndexed { idx, ing ->
            val trans = translatedNames.getOrNull(idx) ?: return@forEachIndexed
            val key = ing.name.trim().lowercase()
            if (key.isNotEmpty() && !map.containsKey(key)) {
                map[key] = trans
            }
        }
        return map
    }

    internal fun maskProtectedTokens(text: String): Pair<String, Map<String, String>> {
        val map = linkedMapOf<String, String>()
        var idx = 0
        // Предварительно удаляем осиротевшие плейсхолдеры из предыдущих некорректных переводов
        val cleanedText = orphanedPlaceholderRegex.replace(text, " ")
        var result = refTokenRegex.replace(cleanedText) { m ->
            val key = "__TOK_${idx++}__"
            map[key] = m.value
            key
        }
        result = atRegex.replace(result) { m ->
            val key = "__TOK_${idx++}__"
            map[key] = m.value
            key
        }
        result = braceAtRegex.replace(result) { m ->
            val key = "__TOK_${idx++}__"
            map[key] = m.value
            key
        }
        result = hashRegex.replace(result) { m ->
            val key = "__TOK_${idx++}__"
            map[key] = m.value
            key
        }
        result = unitOrNumberRegex.replace(result) { m ->
            val key = "__TOK_${idx++}__"
            map[key] = m.value
            key
        }
        return result to map
    }

    internal fun unmaskProtectedTokens(
        text: String,
        map: Map<String, String>,
        ingredientTranslations: Map<Int, String> = emptyMap(),
        legacyIngredientTranslations: Map<String, String> = emptyMap(),
        legacyGroupTranslations: Map<String, String> = emptyMap(),
        timerLabelTranslations: Map<String, String> = emptyMap()
    ): String {
        var result = placeholderRegex.replace(text) { m ->
            val idx = m.groupValues[1]
            val keyUpper = "__TOK_${idx}__"
            val keyLower = "__tok_${idx}__"
            val original = map[keyUpper] ?: map[keyLower] ?: m.value
            resolveRestoredToken(original, ingredientTranslations, legacyIngredientTranslations, legacyGroupTranslations, timerLabelTranslations)
        }
        map.forEach { (k, v) ->
            val resolvedVal = resolveRestoredToken(v, ingredientTranslations, legacyIngredientTranslations, legacyGroupTranslations, timerLabelTranslations)
            result = result.replace(k, resolvedVal, ignoreCase = true)
        }
        return result
    }

    private fun resolveRestoredToken(
        token: String,
        ingredientTranslations: Map<Int, String>,
        legacyIngredientTranslations: Map<String, String>,
        legacyGroupTranslations: Map<String, String>,
        timerLabelTranslations: Map<String, String>
    ): String {
        if (token.startsWith("#[") && token.endsWith("]") && timerLabelTranslations.isNotEmpty()) {
            return updateTimerTokenLabels(token, timerLabelTranslations)
        }
        return updateRefTokenDisplayName(token, ingredientTranslations, legacyIngredientTranslations, legacyGroupTranslations)
    }

    private fun updateTimerTokenLabels(token: String, timerLabelTranslations: Map<String, String>): String {
        val inner = token.removePrefix("#[").removeSuffix("]")
        val translatedPhases = inner.split("/").joinToString("/") { phase ->
            if (!phase.contains("|")) {
                phase
            } else {
                val parts = phase.split("|", limit = 2)
                val timePart = parts[0]
                val labelPart = parts[1].trim()
                val transLabel = timerLabelTranslations[labelPart] ?: labelPart
                "$timePart|$transLabel"
            }
        }
        return "#[$translatedPhases]"
    }

    private fun updateRefTokenDisplayName(
        token: String,
        ingredientTranslations: Map<Int, String>,
        legacyIngredientTranslations: Map<String, String> = emptyMap(),
        legacyGroupTranslations: Map<String, String> = emptyMap()
    ): String {
        val m = refTokenRegex.matchEntire(token)
        if (m != null) {
            if (ingredientTranslations.isEmpty()) return token
            val refId = m.groupValues[1].toIntOrNull() ?: return token
            val transName = ingredientTranslations[refId] ?: m.groupValues.getOrNull(2)?.ifBlank { null }
            return if (transName != null) {
                "@[#$refId|$transName]"
            } else {
                "@[#$refId]"
            }
        }

        // Legacy формат @[Название], @[Название (Группа)] или @{Название}
        val atMatch = atRegex.matchEntire(token) ?: braceAtRegex.matchEntire(token) ?: return token
        if (legacyIngredientTranslations.isEmpty()) return token
        val inner = atMatch.groupValues[1].trim()
        val groupMatch = ingGroupRegex.find(inner)
        val rawName = (groupMatch?.groupValues?.getOrNull(1) ?: inner).trim()
        val transName = legacyIngredientTranslations[rawName.lowercase()] ?: return token
        return if (groupMatch != null) {
            val rawGroup = groupMatch.groupValues[2].trim()
            val transGroup = legacyGroupTranslations[rawGroup.lowercase()] ?: rawGroup
            "@[$transName ($transGroup)]"
        } else {
            "@[$transName]"
        }
    }

    private suspend fun translateStepWithClient(
        client: Translator,
        stepText: String,
        sourceLang: String,
        targetLang: String,
        ingredientTranslations: Map<Int, String> = emptyMap(),
        legacyIngredientTranslations: Map<String, String> = emptyMap(),
        legacyGroupTranslations: Map<String, String> = emptyMap(),
        timerLabelTranslations: Map<String, String> = emptyMap()
    ): String {
        if (stepText.isBlank() || sourceLang == targetLang) return stepText
        val (masked, map) = maskProtectedTokens(stepText)
        val translated = runCatching { client.translate(masked).await() }.getOrDefault(masked)
        return unmaskProtectedTokens(
            text = translated,
            map = map,
            ingredientTranslations = ingredientTranslations,
            legacyIngredientTranslations = legacyIngredientTranslations,
            legacyGroupTranslations = legacyGroupTranslations,
            timerLabelTranslations = timerLabelTranslations
        )
    }

    private suspend fun translateTagWithClient(
        context: Context,
        client: Translator,
        tag: String,
        sourceLang: String,
        targetLang: String
    ): String {
        if (tag.isBlank() || sourceLang == targetLang) return tag
        if (targetLang == TranslateLanguage.ENGLISH) {
            TagTranslationCache.getTranslationToEn(tag, sourceLang)?.let { return it }
        } else if (sourceLang == TranslateLanguage.ENGLISH) {
            TagTranslationCache.getTranslation(tag, targetLang)?.let { return it }
        }
        val translated = runCatching {
            client.translate(tag.toSentenceCaseIfAllCaps()).await().lowercase().trim()
        }.getOrDefault(tag.lowercase().trim())

        if (targetLang == TranslateLanguage.ENGLISH) {
            TagTranslationCache.addTranslation(context, translated, sourceLang, tag.lowercase().trim())
        } else if (sourceLang == TranslateLanguage.ENGLISH) {
            TagTranslationCache.addTranslation(context, tag.lowercase().trim(), targetLang, translated)
        }
        return translated
    }

    suspend fun identifyLanguage(text: String): String? {
        val languageIdentifier = LanguageIdentification.getClient()
        return try {
            val lang = languageIdentifier.identifyLanguage(text).await()
            if (lang == "und") null else lang
        } catch (e: Exception) {
            null
        }
    }

    suspend fun translateText(text: String, sourceLang: String, targetLang: String): String {
        if (text.isBlank()) return text
        if (sourceLang == targetLang) return text

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(sourceLang)
            .setTargetLanguage(targetLang)
            .build()

        val translator = Translation.getClient(options)

        return try {
            translator.downloadModelIfNeeded().await()
            translator.translate(text).await()
        } catch (e: Exception) {
            e.printStackTrace()
            text // fallback
        } finally {
            translator.close()
        }
    }

    suspend fun translateStep(stepText: String, sourceLang: String, targetLang: String): String {
        if (stepText.isBlank() || sourceLang == targetLang) return stepText

        val atMatches = atRegex.findAll(stepText).toList()
        val hashMatch = hashRegex.find(stepText)

        var maskedText = stepText
        
        // 1. Process Timer
        var translatedTimer = ""
        var timerWasAtEnd = false
        var timerRelativePos = 1.0f
        
        if (hashMatch != null) {
            val inner = hashMatch.groupValues[1]
            translatedTimer = "#[${translateTimerMarker(inner, sourceLang, targetLang)}]"
            
            val textBefore = stepText.substring(0, hashMatch.range.first)
            val textAfter = stepText.substring(hashMatch.range.last + 1)
            
            timerWasAtEnd = textAfter.isBlank()
            
            if (!timerWasAtEnd) {
                val wordsBefore = textBefore.trim().split("\\s+".toRegex()).size
                val totalWords = stepText.replace(hashMatch.value, "").trim().split("\\s+".toRegex()).size
                timerRelativePos = if (totalWords > 0) wordsBefore.toFloat() / totalWords else 0f
            }
            
            maskedText = maskedText.replace(hashMatch.value, "")
        }

        // 2. Process Ingredients
        val atReplacements = mutableListOf<String>()
        atMatches.forEach { match ->
            val inner = match.groupValues[1]
            val translatedInner = translateIngredientMarker(inner, sourceLang, targetLang)
            atReplacements.add("@[${translatedInner}]")
            
            val groupMatch = ingGroupRegex.find(inner)
            val oldName = if (groupMatch != null) groupMatch.groupValues[1].trim() else inner.trim()
            maskedText = maskedText.replaceFirst(match.value, "[$oldName]")
        }

        // 3. Translate
        var translatedText = translateText(maskedText.replace("  ", " ").trim(), sourceLang, targetLang)

        // 4. Restore Ingredients
        val bracketRegex = Regex("""\[(.*?)\]""")
        val bracketMatches = bracketRegex.findAll(translatedText).toList()
        
        if (bracketMatches.size == atReplacements.size) {
            bracketMatches.forEachIndexed { index, match ->
                translatedText = translatedText.replaceFirst(match.value, atReplacements[index])
            }
        } else {
            var temp = translatedText
            bracketMatches.forEachIndexed { index, match ->
                if (index < atReplacements.size) {
                    temp = temp.replaceFirst(match.value, atReplacements[index])
                } else {
                    temp = temp.replaceFirst(match.value, "")
                }
            }
            if (atReplacements.size > bracketMatches.size) {
                for (i in bracketMatches.size until atReplacements.size) {
                    temp += " " + atReplacements[i]
                }
            }
            translatedText = temp
        }

        // 5. Restore Timer
        if (hashMatch != null) {
            if (timerWasAtEnd) {
                translatedText = "$translatedText $translatedTimer".trim()
            } else {
                val words = translatedText.split("\\s+".toRegex()).toMutableList()
                val insertIndex = (words.size * timerRelativePos).toInt().coerceIn(0, words.size)
                words.add(insertIndex, translatedTimer)
                translatedText = words.joinToString(" ")
            }
        }

        return translatedText
    }

    private suspend fun translateIngredientMarker(inner: String, sourceLang: String, targetLang: String): String {
        val groupMatch = ingGroupRegex.find(inner)
        return if (groupMatch != null) {
            val ingName = groupMatch.groupValues[1]
            val groupName = groupMatch.groupValues[2]
            val transIng = translateText(ingName.trim(), sourceLang, targetLang)
            val transGroup = translateText(groupName.trim(), sourceLang, targetLang)
            "$transIng ($transGroup)"
        } else {
            translateText(inner.trim(), sourceLang, targetLang)
        }
    }

    private suspend fun translateTimerMarker(inner: String, sourceLang: String, targetLang: String): String {
        // inner format: 18min|При 180°C/20min|при 200°C
        val phases = inner.split("/")
        val translatedPhases = phases.map { phase ->
            if (phase.contains("|")) {
                val parts = phase.split("|", limit = 2)
                val timePart = parts[0] // Don't translate
                val namePart = parts[1] // Translate
                val transName = translateText(namePart.trim(), sourceLang, targetLang)
                "$timePart|$transName"
            } else {
                phase // Just time, no name, no translation needed
            }
        }
        return translatedPhases.joinToString("/")
    }

    suspend fun translateTag(context: Context, tag: String, sourceLang: String, targetLang: String): String {
        if (tag.isBlank() || sourceLang == targetLang) return tag

        TagTranslationCache.load(context)

        // If we're translating to EN, check cache reverse
        if (targetLang == TranslateLanguage.ENGLISH) {
            val cachedEn = TagTranslationCache.getTranslationToEn(tag, sourceLang)
            if (cachedEn != null) return cachedEn
        } else if (sourceLang == TranslateLanguage.ENGLISH) {
            // If we're translating from EN, check cache direct
            val cachedTarget = TagTranslationCache.getTranslation(tag, targetLang)
            if (cachedTarget != null) return cachedTarget
        }

        val translated = translateText(tag, sourceLang, targetLang).lowercase().trim()

        // Save to cache
        if (targetLang == TranslateLanguage.ENGLISH) {
            TagTranslationCache.addTranslation(context, translated, sourceLang, tag.lowercase().trim())
        } else if (sourceLang == TranslateLanguage.ENGLISH) {
            TagTranslationCache.addTranslation(context, tag.lowercase().trim(), targetLang, translated)
        }

        return translated
    }
}
