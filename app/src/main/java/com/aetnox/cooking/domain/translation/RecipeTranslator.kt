package com.aetnox.cooking.domain.translation

import android.content.Context
import com.aetnox.cooking.data.database.AppDatabase
import com.aetnox.cooking.data.entity.IngredientEntity
import com.aetnox.cooking.data.entity.RecipeContentHasher
import com.aetnox.cooking.data.entity.RecipeEntity
import com.aetnox.cooking.data.entity.StepEntity
import com.aetnox.cooking.data.entity.TagEntity
import com.aetnox.cooking.data.entity.TranslatedRecipeCacheEntity
import com.aetnox.cooking.data.local.TagTranslationCache
import com.aetnox.cooking.data.relation.RecipeWithDetails
import com.aetnox.cooking.data.remote.BackendRepository
import com.aetnox.cooking.data.remote.NetworkObserver
import com.aetnox.cooking.data.remote.SessionManager
import com.aetnox.cooking.data.remote.model.RecipeSearchIndexDto
import com.aetnox.cooking.data.remote.model.RecipeTranslateFieldsDto
import com.aetnox.cooking.data.remote.model.RecipeTranslateRequest
import com.aetnox.cooking.data.remote.model.TranslatedIngredientFieldDto
import com.aetnox.cooking.domain.ai.GeminiApiService
import com.aetnox.cooking.ui.util.AppLocaleManager
import com.aetnox.cooking.ui.util.AppLogger
import com.google.mlkit.common.model.DownloadConditions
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
import java.security.MessageDigest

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
    val postCookNoteEn: String = "",
    val yieldUnitEn: String = "",
    val ingredientUnitsEn: List<String> = emptyList(),
    val ingredientSelectedUnitsEn: List<String> = emptyList(),
    val rawNotesEn: String = "",
    val timerLabelsEn: List<String> = emptyList()
)

object RecipeTranslator {

    private val atRegex = Regex("""@\[(.*?)\]""")
    private val braceAtRegex = Regex("""@\{(.*?)\}""")
    private val hashRegex = Regex("""#\[(.*?)\]""")
    private val ingGroupRegex = Regex("""^(.*?)\s*\((.*?)\)$""")
    private val refTokenRegex = Regex("""@\[#(\d+)(?:\|([^\]]*))?\]""")
    private val unitOrNumberRegex = Regex("""(?<![\p{L}\p{N}_])\d+(?:[.,]\d+)?\s*(?:ст\.?\s*л\.?|ч\.?\s*л\.?|мин\.?|сек\.?|кг|мг|мл|шт\.?|г|л|ч\.?|°[CF]|tbsp|tsp|cups|cup|pcs|pc|min|sec|kg|mg|ml|l|g|h)?(?![\p{L}\p{N}_])""", RegexOption.IGNORE_CASE)
    private val quantityPartsRegex = Regex("""^\s*(\d+(?:[.,]\d+)?)\s*(.*)$""")
    private val placeholderRegex = Regex("""(?:_{1,2}|\[)\s*[tт][oо][kк](?:[eе][nн])?[_\s]?(\d+)\s*(?:_{1,2}|\])""", RegexOption.IGNORE_CASE)
    private val orphanedPlaceholderRegex = Regex("""\s*_{1,2}[tт][oо][kк](?:[eе][nн])?_\d+_{1,2}\s*""", RegexOption.IGNORE_CASE)
    private val hyKeyIndexedRegex = Regex("""^(?:[ISGMCNUL]|SU)\d+$""")
    private val hySingleKeys = setOf("T", "D", "YU", "CH", "CT", "CM", "CR", "NT", "PN", "RN")
    private val nonEnglishLetterRegex = Regex("""(?![A-Za-z])\p{L}""")
    private val cyrillicRegex = Regex("""[\u0400-\u04FF]""")
    private val asciiLetterRegex = Regex("""[A-Za-z]""")
    private val cyrillicLangs = setOf("ru", "uk", "bg", "be", "mk", "sr")
    private val whitespaceRegex = Regex("""\s+""")
    private val asciiWordRegex = Regex("""[A-Za-z]{2,}""")
    private val notranslateSpanRegex = Regex(
        """<\s*span\b[^>]*\bclass\s*=\s*["']?[^"'>]*\bnotranslate\b[^"'>]*["']?[^>]*>(.*?)<\s*/\s*span\s*>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val anySpanTagRegex = Regex("""</?\s*span\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val htmlDecEntityRegex = Regex("""&#(\d+);""")
    private val htmlHexEntityRegex = Regex("""&#x([0-9a-fA-F]+);""")
    private val json = Json { ignoreUnknownKeys = true }
    private val searchQueryCache = java.util.concurrent.ConcurrentHashMap<String, String>()

    class AiTranslationUnavailableException(message: String) : Exception(message)
    class MlKitPackRequiredException(val detectedLang: String, message: String) : Exception(message)

    data class SearchQueryTranslationResult(
        val original: String,
        val translated: String,
        val didTranslate: Boolean,
        val needsAiRetry: Boolean
    )

    fun hasClientAiTranslator(context: Context): Boolean {
        return GeminiApiService.isDirectKeyConfigured(context) || HyTranslationModelManager.isModelDownloaded(context)
    }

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

    /**
     * Переводит Title Case ("Classic Honey Cake") в обычный регистр предложения ("Classic honey cake"),
     * чтобы ML Kit не воспринимал слова названия как имена собственные и не оставлял их без перевода.
     */
    internal fun String.toTitleTranslationFallbackCase(): String {
        val trimmed = trim()
        if (trimmed.isEmpty()) return this
        val lower = trimmed.lowercase(java.util.Locale.ROOT)
        return lower.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(java.util.Locale.ROOT) else ch.toString()
        }
    }

    /**
     * Проверяет, остался ли текст фактически непереведённым после попытки ML Kit.
     */
    internal fun needsFurtherTranslation(
        candidate: String,
        original: String,
        targetLanguage: String
    ): Boolean {
        val cleanCand = candidate.trim()
        val cleanOrig = original.trim()
        if (cleanCand.isBlank()) return true
        if (cleanCand.equals(cleanOrig, ignoreCase = true)) return true
        val cleanTarget = TranslateLanguage.fromLanguageTag(targetLanguage) ?: targetLanguage.lowercase().trim()
        return when (cleanTarget) {
            TranslateLanguage.RUSSIAN -> asciiWordRegex.containsMatchIn(cleanCand) && !cyrillicRegex.containsMatchIn(cleanCand)
            TranslateLanguage.ENGLISH -> hasNonEnglishLetters(cleanCand)
            else -> false
        }
    }

    /**
     * Быстрый детерминированный перевод стандартных кулинарных единиц и единиц выхода (RU ↔ EN).
     * Возвращает `null`, если единица нестандартная и требует текстового перевода.
     */
    internal fun translateCulinaryUnit(rawUnit: String, targetLanguage: String): String? {
        val clean = rawUnit.trim()
        if (clean.isEmpty()) return ""
        val target = TranslateLanguage.fromLanguageTag(targetLanguage) ?: targetLanguage.lowercase().trim()
        val lower = clean.lowercase(java.util.Locale.ROOT).replace(Regex("\\s+"), " ")

        data class UnitPair(val ru: String, val en: String, val aliases: Set<String>)
        val table = listOf(
            UnitPair("г", "g", setOf("г", "гр", "г.", "гр.", "грамм", "грамма", "граммов", "g", "gr", "gram", "grams")),
            UnitPair("кг", "kg", setOf("кг", "кг.", "килограмм", "килограмма", "килограммов", "kg", "kilo", "kilogram", "kilograms")),
            UnitPair("мг", "mg", setOf("мг", "мг.", "миллиграмм", "mg", "milligram", "milligrams")),
            UnitPair("мл", "ml", setOf("мл", "мл.", "миллилитр", "миллилитра", "миллилитров", "ml", "milliliter", "milliliters", "millilitre", "millilitres")),
            UnitPair("л", "l", setOf("л", "л.", "литр", "литра", "литров", "l", "liter", "liters", "litre", "litres")),
            UnitPair("ст. л.", "tbsp", setOf("ст. л.", "ст.л.", "ст л", "ст.л", "столовая ложка", "столовые ложки", "столовых ложек", "tbsp", "tbsp.", "tablespoon", "tablespoons")),
            UnitPair("ч. л.", "tsp", setOf("ч. л.", "ч.л.", "ч л", "ч.л", "чайная ложка", "чайные ложки", "чайных ложек", "tsp", "tsp.", "teaspoon", "teaspoons")),
            UnitPair("стакан", "cup", setOf("стакан", "стакана", "стаканов", "ст.", "cup", "cups")),
            UnitPair("шт.", "pcs", setOf("шт", "шт.", "штука", "штуки", "штук", "pc", "pcs", "pc.", "pcs.", "piece", "pieces")),
            UnitPair("щепотка", "pinch", setOf("щепотка", "щепотки", "щепоток", "щеп.", "pinch", "pinches")),
            UnitPair("зубчик", "clove", setOf("зубчик", "зубчика", "зубчиков", "зубч.", "clove", "cloves")),
            UnitPair("пучок", "bunch", setOf("пучок", "пучка", "пучков", "пуч.", "bunch", "bunches")),
            UnitPair("ломтик", "slice", setOf("ломтик", "ломтика", "ломтиков", "кусочек", "кусочка", "кусочков", "slice", "slices")),
            UnitPair("порций", "servings", setOf("порция", "порции", "порций", "порц.", "serving", "servings", "portion", "portions")),
            UnitPair("банка", "can", setOf("банка", "банки", "банок", "can", "cans", "jar", "jars")),
            UnitPair("упаковка", "pack", setOf("упаковка", "упаковки", "упаковок", "пачка", "пачки", "пачек", "pack", "packs", "package", "packages", "pkg")),
            UnitPair("лист", "sheet", setOf("лист", "листа", "листьев", "листик", "sheet", "sheets", "leaf", "leaves")),
            UnitPair("капля", "drop", setOf("капля", "капли", "капель", "drop", "drops")),
            UnitPair("горсть", "handful", setOf("горсть", "горсти", "handful", "handfuls")),
            UnitPair("мин", "min", setOf("мин", "мин.", "минута", "минуты", "минут", "min", "min.", "mins", "minute", "minutes")),
            UnitPair("сек", "sec", setOf("сек", "сек.", "секунда", "секунды", "секунд", "sec", "sec.", "secs", "second", "seconds")),
            UnitPair("ч", "h", setOf("ч", "ч.", "час", "часа", "часов", "h", "hr", "hrs", "hour", "hours"))
        )

        val match = table.firstOrNull { lower in it.aliases } ?: return null
        return when (target) {
            TranslateLanguage.RUSSIAN -> match.ru
            TranslateLanguage.ENGLISH -> match.en
            else -> null
        }
    }

    internal fun stripTokensForLanguageDetection(text: String): String {
        if (text.isBlank()) return ""
        var cleaned = refTokenRegex.replace(text, " ")
        cleaned = atRegex.replace(cleaned, " ")
        cleaned = braceAtRegex.replace(cleaned, " ")
        cleaned = hashRegex.replace(cleaned, " ")
        cleaned = placeholderRegex.replace(cleaned, " ")
        cleaned = orphanedPlaceholderRegex.replace(cleaned, " ")
        cleaned = unitOrNumberRegex.replace(cleaned, " ")
        return whitespaceRegex.replace(cleaned, " ").trim()
    }

    internal fun stripPlaceholdersForDetection(text: String): String {
        if (text.isBlank()) return ""
        var cleaned = placeholderRegex.replace(text, " ")
        cleaned = orphanedPlaceholderRegex.replace(cleaned, " ")
        return whitespaceRegex.replace(cleaned, " ").trim()
    }

    internal fun inferScriptLanguage(
        text: String,
        targetLanguage: String,
        fallbackForeignLang: String? = null
    ): String? {
        val cleanTarget = TranslateLanguage.fromLanguageTag(targetLanguage) ?: targetLanguage.lowercase().trim()
        val cleanFallback = fallbackForeignLang
            ?.let { TranslateLanguage.fromLanguageTag(it) ?: it.lowercase().trim() }
            ?.takeIf { it != cleanTarget }

        val hasCyrillic = cyrillicRegex.containsMatchIn(text)
        val hasAscii = asciiLetterRegex.containsMatchIn(text)

        if (cleanTarget != TranslateLanguage.RUSSIAN && hasCyrillic) {
            return if (cleanFallback != null && cleanFallback in cyrillicLangs) cleanFallback else TranslateLanguage.RUSSIAN
        }
        if (cleanTarget != TranslateLanguage.ENGLISH && hasAscii && (!hasCyrillic || (cleanTarget == TranslateLanguage.RUSSIAN && asciiWordRegex.containsMatchIn(text)))) {
            return cleanFallback ?: TranslateLanguage.ENGLISH
        }
        if (cleanTarget == TranslateLanguage.ENGLISH && hasNonEnglishLetters(text)) {
            return cleanFallback
        }
        return null
    }

    internal fun translateProtectedQuantityToken(token: String, targetLanguage: String): String {
        if (targetLanguage.isBlank()) return token
        val m = quantityPartsRegex.matchEntire(token) ?: return token
        val num = m.groupValues[1]
        val suffix = m.groupValues[2].trim()
        if (suffix.isEmpty()) return num
        if (suffix.startsWith("°")) return "$num$suffix"
        val mapped = translateCulinaryUnit(suffix, targetLanguage) ?: suffix
        return "$num $mapped"
    }

    /**
     * Определяет исходный язык конкретного фрагмента текста. Возвращает `null`, если перевод
     * в [targetLanguage] не нужен (фрагмент пустой, без букв, или уже на целевом языке).
     */
    internal suspend fun detectFieldSourceLanguage(
        text: String,
        targetLanguage: String,
        fallbackForeignLang: String? = null
    ): String? {
        val cleaned = stripPlaceholdersForDetection(text)
        if (cleaned.isBlank() || cleaned.none { it.isLetter() }) return null
        val cleanTarget = TranslateLanguage.fromLanguageTag(targetLanguage) ?: targetLanguage.lowercase().trim()
        val cleanFallback = fallbackForeignLang
            ?.let { TranslateLanguage.fromLanguageTag(it) ?: it.lowercase().trim() }
            ?.takeIf { it != cleanTarget }

        val identified = identifyLanguage(cleaned)
        if (identified != null) {
            val detected = TranslateLanguage.fromLanguageTag(identified) ?: identified
            if (detected != cleanTarget) return detected

            val hasMixedScript = (cleanTarget == TranslateLanguage.RUSSIAN && asciiWordRegex.containsMatchIn(cleaned)) ||
                (cleanTarget == TranslateLanguage.ENGLISH && hasNonEnglishLetters(cleaned)) ||
                (cleanTarget != TranslateLanguage.RUSSIAN && cyrillicRegex.containsMatchIn(cleaned))
            return if (hasMixedScript) inferScriptLanguage(cleaned, cleanTarget, cleanFallback) else null
        }

        inferScriptLanguage(cleaned, cleanTarget, cleanFallback)?.let { return it }
        if (cleanTarget == TranslateLanguage.RUSSIAN && cyrillicRegex.containsMatchIn(cleaned) && !asciiWordRegex.containsMatchIn(cleaned)) {
            return null
        }
        if (cleanTarget == TranslateLanguage.ENGLISH && asciiLetterRegex.containsMatchIn(cleaned) && !hasNonEnglishLetters(cleaned)) {
            return null
        }
        return cleanFallback?.takeIf { cleaned.length <= 24 }
    }

    /**
     * Собирает смысловые текстовые блоки рецепта для проверки языка.
     * Теги намеренно исключены: при локальном переводе и в предпросмотре они не переводятся.
     */
    internal fun extractRecipeLanguageProbeBlocks(recipeWithDetails: RecipeWithDetails): List<String> {
        val r = recipeWithDetails.recipe
        val blocks = mutableListOf<String>()

        fun addIfHasLetters(text: String) {
            val trimmed = text.trim()
            if (trimmed.isNotEmpty() && trimmed.any { it.isLetter() }) {
                blocks.add(trimmed)
            }
        }

        addIfHasLetters(r.title)
        addIfHasLetters(r.description)

        val ingredientNames = recipeWithDetails.ingredients
            .map { it.name.trim() }
            .filter { it.isNotEmpty() && it.any { ch -> ch.isLetter() } }
        if (ingredientNames.isNotEmpty()) {
            addIfHasLetters(ingredientNames.joinToString(", "))
        }

        val ingredientNotes = recipeWithDetails.ingredients
            .map { it.note.trim() }
            .filter { it.isNotEmpty() && it.any { ch -> ch.isLetter() } }
        if (ingredientNotes.isNotEmpty()) {
            addIfHasLetters(ingredientNotes.joinToString("; "))
        }

        val ingredientGroups = recipeWithDetails.ingredients
            .map { it.groupName.trim() }
            .filter { it.isNotEmpty() && it.any { ch -> ch.isLetter() } }
            .distinct()
        if (ingredientGroups.isNotEmpty()) {
            addIfHasLetters(ingredientGroups.joinToString(", "))
        }

        val timerLabels = extractTimerLabels(recipeWithDetails.steps)
            .filter { it.any { ch -> ch.isLetter() } }
        if (timerLabels.isNotEmpty()) {
            addIfHasLetters(timerLabels.joinToString(", "))
        }

        val cleanedSteps = recipeWithDetails.steps
            .map { stripTokensForLanguageDetection(it.instructionText) }
            .filter { it.isNotEmpty() && it.any { ch -> ch.isLetter() } }
        if (cleanedSteps.isNotEmpty()) {
            addIfHasLetters(cleanedSteps.joinToString(" "))
            if (cleanedSteps.size > 1) {
                cleanedSteps.forEach { addIfHasLetters(it) }
            }
        }

        val chefFields = listOf(r.chefHeatingType, r.chefTemperature, r.chefTiming, r.chefReadinessSign)
            .map { it.trim() }
            .filter { it.isNotEmpty() && it.any { ch -> ch.isLetter() } }
        if (chefFields.isNotEmpty()) {
            addIfHasLetters(chefFields.joinToString(" "))
        }

        listOf(r.notes, r.postCookNote, r.rawNotes).forEach { addIfHasLetters(it) }

        return blocks
    }

    /**
     * Проверяет все переводимые поля рецепта (включая смешанные переводы после облака,
     * исключая теги) и возвращает первый обнаруженный язык, отличный от [targetLanguage],
     * либо `null` если всё уже на нужном языке.
     */
    suspend fun detectRecipeForeignLanguage(
        recipeWithDetails: RecipeWithDetails,
        targetLanguage: String
    ): String? {
        val cleanTarget = TranslateLanguage.fromLanguageTag(targetLanguage) ?: targetLanguage.lowercase().trim()
        val blocks = extractRecipeLanguageProbeBlocks(recipeWithDetails)
        if (blocks.isEmpty()) return null

        var scriptFallback: String? = null
        for (block in blocks) {
            val identified = identifyLanguage(block)?.let { TranslateLanguage.fromLanguageTag(it) ?: it }
            if (identified != null && identified != cleanTarget) {
                return identified
            }
            if (scriptFallback == null) {
                scriptFallback = inferScriptLanguage(block, cleanTarget)
            }
        }
        return scriptFallback
    }

    suspend fun detectSourceLanguage(steps: List<StepEntity>, fallbackText: String = ""): String {
        val sample = steps.take(3).joinToString(" ") { it.instructionText }.ifBlank { fallbackText }
        if (sample.isBlank()) return TranslateLanguage.ENGLISH
        val detected = identifyLanguage(sample)
        return detected?.let { TranslateLanguage.fromLanguageTag(it) } ?: TranslateLanguage.ENGLISH
    }

    internal fun resolveCacheRecipeKey(recipe: RecipeEntity): String {
        return recipe.cloudId?.trim()?.takeIf { it.isNotBlank() }
            ?: recipe.recipeId.trim().takeIf { it.isNotBlank() }
            ?: "local_${recipe.id}"
    }

    internal fun resolveRecipeContentHash(
        recipe: RecipeEntity,
        ingredients: List<IngredientEntity>,
        steps: List<StepEntity>
    ): String {
        return recipe.contentHash.takeIf { it.isNotBlank() }
            ?: RecipeContentHasher.computeHash(
                title = recipe.title,
                baseServings = recipe.baseServings,
                yieldUnit = recipe.yieldUnit,
                ingredients = ingredients,
                steps = steps,
                notes = recipe.notes,
                chefNotes = "${recipe.chefHeatingType} ${recipe.chefTemperature} ${recipe.chefTiming} ${recipe.chefReadinessSign} ${recipe.postCookNote}",
                description = recipe.description
            )
    }

    suspend fun getCachedTranslationFromRoom(
        context: Context,
        recipeId: String,
        targetLanguage: String,
        contentHash: String
    ): Pair<TranslatedRecipeResult, String>? {
        if (recipeId.isBlank() || targetLanguage.isBlank() || contentHash.isBlank()) return null
        val cleanTarget = TranslateLanguage.fromLanguageTag(targetLanguage) ?: targetLanguage.lowercase().trim()
        return runCatching {
            val dao = AppDatabase.getInstance(context.applicationContext).translatedRecipeCacheDao()
            val entry = dao.getCachedTranslation(recipeId, cleanTarget, contentHash) ?: return@runCatching null
            val parsed = json.decodeFromString<TranslatedRecipeResult>(entry.translatedPayloadJson)
            parsed to entry.sourceProvider
        }.onFailure { err ->
            AppLogger.w("Translator", "Room translation cache read failed for $recipeId/$cleanTarget", err)
        }.getOrNull()
    }

    suspend fun putCachedTranslationToRoom(
        context: Context,
        recipeId: String,
        targetLanguage: String,
        contentHash: String,
        result: TranslatedRecipeResult,
        provider: String
    ) {
        if (recipeId.isBlank() || targetLanguage.isBlank() || contentHash.isBlank()) return
        val cleanTarget = TranslateLanguage.fromLanguageTag(targetLanguage) ?: targetLanguage.lowercase().trim()
        runCatching {
            val dao = AppDatabase.getInstance(context.applicationContext).translatedRecipeCacheDao()
            dao.upsertTranslation(
                TranslatedRecipeCacheEntity(
                    recipeId = recipeId,
                    targetLang = cleanTarget,
                    contentHash = contentHash,
                    translatedPayloadJson = json.encodeToString(result),
                    sourceProvider = provider,
                    createdAt = System.currentTimeMillis()
                )
            )
        }.onFailure { err ->
            AppLogger.w("Translator", "Room translation cache write failed for $recipeId/$cleanTarget", err)
        }
    }

    suspend fun translateRecipeBatch(
        context: Context,
        recipe: RecipeEntity,
        ingredients: List<IngredientEntity>,
        steps: List<StepEntity>,
        tags: List<String>,
        targetLanguage: String = TranslateLanguage.ENGLISH,
        forceHyMt: Boolean = false,
        allowRoomCache: Boolean = true,
        onProviderUsed: ((provider: String, cached: Boolean) -> Unit)? = null
    ): TranslatedRecipeResult = withContext(Dispatchers.Default) {
        val cleanTarget = TranslateLanguage.fromLanguageTag(targetLanguage) ?: targetLanguage
        val cacheKeyId = resolveCacheRecipeKey(recipe)
        val effectiveHash = resolveRecipeContentHash(recipe, ingredients, steps)

        if (allowRoomCache && !forceHyMt) {
            getCachedTranslationFromRoom(context, cacheKeyId, cleanTarget, effectiveHash)?.let { (cachedResult, provider) ->
                if (!isStaleUnchangedTranslation(recipe, ingredients, steps, cachedResult, cleanTarget)) {
                    AppLogger.i("Translator", "Room cache HIT for '$cacheKeyId' ($cleanTarget, provider=$provider)")
                    onProviderUsed?.invoke(provider, true)
                    return@withContext cachedResult
                }
                AppLogger.w("Translator", "Ignoring stale unchanged Room cache for '$cacheKeyId' ($cleanTarget, provider=$provider)")
            }
        }

        val mode = HyTranslationModelManager.getEngineMode(context)
        if ((forceHyMt || mode == TranslationEngineMode.QUALITY_HY_MT) && HyTranslationModelManager.isModelDownloaded(context)) {
            if (recipe.contentHash.isNotBlank()) {
                HyTranslationModelManager.getCachedTranslation(context, recipe.contentHash, cleanTarget)?.let { cachedJson ->
                    runCatching { json.decodeFromString<TranslatedRecipeResult>(cachedJson) }.getOrNull()?.let {
                        onProviderUsed?.invoke("hy_mt", true)
                        return@withContext it
                    }
                }
            }
            val hyResult = runCatching {
                translateWithHyMt(context, recipe, ingredients, steps, tags, cleanTarget)
            }.onFailure { err ->
                AppLogger.w("Translator", "HY-MT batch failed for '${recipe.title}'", err)
            }.getOrNull()
            if (hyResult != null) {
                if (recipe.contentHash.isNotBlank()) {
                    HyTranslationModelManager.putCachedTranslation(
                        context,
                        recipe.contentHash,
                        cleanTarget,
                        json.encodeToString(hyResult)
                    )
                }
                if (allowRoomCache) {
                    putCachedTranslationToRoom(context, cacheKeyId, cleanTarget, effectiveHash, hyResult, "hy_mt")
                }
                onProviderUsed?.invoke("hy_mt", false)
                return@withContext hyResult
            }
        }

        val isOnline = NetworkObserver.isOnline(context)
        val hasSession = SessionManager.getToken(context) != null

        // 1. Серверный отказоустойчивый шлюз (Cloudflare Worker + D1 + GAS/MyMemory)
        if (isOnline && hasSession && !forceHyMt) {
            val gatewayResult = runCatching {
                translateViaServerGateway(
                    context = context,
                    recipeId = cacheKeyId,
                    contentHash = effectiveHash,
                    recipe = recipe,
                    ingredients = ingredients,
                    steps = steps,
                    tags = tags,
                    targetLanguage = cleanTarget,
                    translateTags = false
                )
            }.onFailure { err ->
                AppLogger.w("Translator", "Server translation gateway failed for '${recipe.title}', trying fallbacks", err)
            }.getOrNull()

            if (gatewayResult != null) {
                if (allowRoomCache) {
                    putCachedTranslationToRoom(context, cacheKeyId, cleanTarget, effectiveHash, gatewayResult, "server")
                }
                onProviderUsed?.invoke("server", false)
                return@withContext gatewayResult
            }
        }

        // 2. Дополнительный fallback на личный ключ Gemini (если настроен и есть сеть)
        if (isOnline && !forceHyMt && GeminiApiService.isDirectKeyConfigured(context)) {
            val geminiResult = runCatching {
                translateFullRecipeWithGemini(
                    context = context,
                    recipe = recipe,
                    ingredients = ingredients,
                    steps = steps,
                    tags = tags,
                    targetLanguage = cleanTarget
                )
            }.onFailure { err ->
                AppLogger.w("Translator", "Personal Gemini translation fallback failed for '${recipe.title}'", err)
            }.getOrNull()

            if (geminiResult != null) {
                if (allowRoomCache) {
                    putCachedTranslationToRoom(context, cacheKeyId, cleanTarget, effectiveHash, geminiResult, "gemini")
                }
                onProviderUsed?.invoke("gemini", false)
                return@withContext geminiResult
            }
        }

        // 3. Локальный аварийный резерв: Google ML Kit Translate (офлайн/онлайн)

        val recipeFallbackLang = detectRecipeForeignLanguage(
            RecipeWithDetails(
                recipe = recipe,
                ingredients = ingredients,
                steps = steps,
                tags = emptyList()
            ),
            cleanTarget
        )

        val clients = mutableMapOf<String, Translator>()
        val failedLangs = mutableSetOf<String>()

        var anyMlKitSuccess = false
        var anyMlKitNeeded = false

        suspend fun getClientFor(srcLang: String): Translator? {
            if (srcLang == cleanTarget || srcLang in failedLangs) return null
            anyMlKitNeeded = true
            clients[srcLang]?.let { return it }
            val opts = TranslatorOptions.Builder()
                .setSourceLanguage(srcLang)
                .setTargetLanguage(cleanTarget)
                .build()
            val c = Translation.getClient(opts)
            val conditions = DownloadConditions.Builder().build()
            return try {
                c.downloadModelIfNeeded(conditions).await()
                clients[srcLang] = c
                anyMlKitSuccess = true
                c
            } catch (e: Exception) {
                AppLogger.w("Translator", "ML Kit downloadModelIfNeeded failed for '$srcLang->$cleanTarget'", e)
                c.close()
                failedLangs.add(srcLang)
                null
            }
        }

        suspend fun translateSingleLineMlKit(rawLine: String): String {
            val trimmed = rawLine.trim()
            if (trimmed.isBlank()) return rawLine
            val srcLang = detectFieldSourceLanguage(trimmed, cleanTarget, recipeFallbackLang) ?: return rawLine
            val client = getClientFor(srcLang)
            var best: String? = null
            if (client != null) {
                val baseInput = trimmed.toSentenceCaseIfAllCaps()
                val attempt1 = runCatching { client.translate(baseInput).await().trim() }
                    .onFailure { AppLogger.w("Translator", "ML Kit translate failed ($srcLang->$cleanTarget) for '$trimmed'", it) }
                    .getOrNull()
                    ?.takeIf { it.isNotBlank() }
                if (attempt1 != null) {
                    best = attempt1
                    if (trimmed.length > 64 || !needsFurtherTranslation(attempt1, trimmed, cleanTarget)) {
                        return attempt1
                    }
                }

                if (trimmed.length <= 64) {
                    val fallbackCase = trimmed.toTitleTranslationFallbackCase()
                    if (fallbackCase != baseInput) {
                        val attempt2 = runCatching { client.translate(fallbackCase).await().trim() }
                            .onFailure { AppLogger.w("Translator", "ML Kit fallback-case translate failed ($srcLang->$cleanTarget) for '$trimmed'", it) }
                            .getOrNull()
                            ?.takeIf { it.isNotBlank() }
                        if (attempt2 != null) {
                            if (best == null || !needsFurtherTranslation(attempt2, trimmed, cleanTarget)) {
                                best = attempt2
                            }
                            if (!needsFurtherTranslation(attempt2, trimmed, cleanTarget)) {
                                return attempt2
                            }
                        }
                    }
                }
            }

            if (trimmed.length <= 64 &&
                cleanTarget != TranslateLanguage.ENGLISH &&
                srcLang != TranslateLanguage.ENGLISH &&
                asciiLetterRegex.containsMatchIn(trimmed)
            ) {
                val enClient = getClientFor(TranslateLanguage.ENGLISH)
                if (enClient != null) {
                    val enInput = trimmed.toSentenceCaseIfAllCaps()
                    val enAttempt1 = runCatching { enClient.translate(enInput).await().trim() }
                        .getOrNull()
                        ?.takeIf { it.isNotBlank() }
                    if (enAttempt1 != null && !needsFurtherTranslation(enAttempt1, trimmed, cleanTarget)) {
                        return enAttempt1
                    }
                    val enFallback = trimmed.toTitleTranslationFallbackCase()
                    if (enFallback != enInput) {
                        val enAttempt2 = runCatching { enClient.translate(enFallback).await().trim() }
                            .getOrNull()
                            ?.takeIf { it.isNotBlank() }
                        if (enAttempt2 != null && !needsFurtherTranslation(enAttempt2, trimmed, cleanTarget)) {
                            return enAttempt2
                        }
                    }
                    if (best == null) best = enAttempt1
                }
            }

            return best ?: rawLine
        }

        suspend fun trSmart(raw: String): String {
            if (raw.isBlank()) return ""
            if (!raw.contains('\n')) return translateSingleLineMlKit(raw)
            return raw.lines().map { line ->
                if (line.isBlank()) line else translateSingleLineMlKit(line)
            }.joinToString("\n")
        }

        suspend fun trUnitSmart(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return ""
            translateCulinaryUnit(trimmed, cleanTarget)?.let { return it }
            return trSmart(trimmed).ifBlank { trimmed }
        }

        suspend fun translateTitleCandidate(client: Translator, input: String, srcLang: String): String? {
            return runCatching { client.translate(input).await().trim() }
                .onFailure { AppLogger.w("Translator", "ML Kit title translate failed ($srcLang->$cleanTarget) for '$input'", it) }
                .getOrNull()
                ?.takeIf { it.isNotBlank() }
        }

        suspend fun trTitle(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isBlank()) return ""
            val srcLang = detectFieldSourceLanguage(trimmed, cleanTarget) ?: return trimmed

            val primaryClient = getClientFor(srcLang)
            var best: String? = null
            if (primaryClient != null) {
                val baseInput = trimmed.toSentenceCaseIfAllCaps()
                val attempt1 = translateTitleCandidate(primaryClient, baseInput, srcLang)
                if (attempt1 != null) {
                    best = attempt1
                    if (!needsFurtherTranslation(attempt1, trimmed, cleanTarget)) {
                        AppLogger.d("Translator", "Title translate ($srcLang->$cleanTarget): '$trimmed' -> '$attempt1'")
                        return attempt1
                    }
                }

                val fallbackCase = trimmed.toTitleTranslationFallbackCase()
                if (fallbackCase != baseInput) {
                    val attempt2 = translateTitleCandidate(primaryClient, fallbackCase, srcLang)
                    if (attempt2 != null) {
                        if (best == null || !needsFurtherTranslation(attempt2, trimmed, cleanTarget)) {
                            best = attempt2
                        }
                        if (!needsFurtherTranslation(attempt2, trimmed, cleanTarget)) {
                            AppLogger.d("Translator", "Title translate sentence-case ($srcLang->$cleanTarget): '$trimmed' -> '$attempt2'")
                            return attempt2
                        }
                    }
                }
            }

            // На коротких латинских названиях (1-3 слова) identifyLanguage нередко ошибается (fr/it/cy/pl вместо en).
            // Если перевод не сработал, пробуем явно через английский клиент.
            if (cleanTarget != TranslateLanguage.ENGLISH &&
                srcLang != TranslateLanguage.ENGLISH &&
                asciiLetterRegex.containsMatchIn(trimmed)
            ) {
                val enClient = getClientFor(TranslateLanguage.ENGLISH)
                if (enClient != null) {
                    val enInput = trimmed.toSentenceCaseIfAllCaps()
                    val enAttempt1 = translateTitleCandidate(enClient, enInput, TranslateLanguage.ENGLISH)
                    if (enAttempt1 != null && !needsFurtherTranslation(enAttempt1, trimmed, cleanTarget)) {
                        AppLogger.d("Translator", "Title translate EN-fallback ($srcLang->en->$cleanTarget): '$trimmed' -> '$enAttempt1'")
                        return enAttempt1
                    }
                    val enFallbackCase = trimmed.toTitleTranslationFallbackCase()
                    if (enFallbackCase != enInput) {
                        val enAttempt2 = translateTitleCandidate(enClient, enFallbackCase, TranslateLanguage.ENGLISH)
                        if (enAttempt2 != null && !needsFurtherTranslation(enAttempt2, trimmed, cleanTarget)) {
                            AppLogger.d("Translator", "Title translate EN-sentence-fallback: '$trimmed' -> '$enAttempt2'")
                            return enAttempt2
                        }
                    }
                    if (best == null) best = enAttempt1
                }
            }

            // Для смешанных названий (например "Торт Red Velvet" при переводе на RU) переводим латинские фрагменты отдельно.
            if (cleanTarget == TranslateLanguage.RUSSIAN &&
                cyrillicRegex.containsMatchIn(trimmed) &&
                asciiWordRegex.containsMatchIn(trimmed)
            ) {
                val enClient = getClientFor(TranslateLanguage.ENGLISH)
                if (enClient != null) {
                    val latinRuns = Regex("[A-Za-z][A-Za-z0-9'\\- ]*[A-Za-z0-9]").findAll(trimmed).toList()
                    if (latinRuns.isNotEmpty()) {
                        var patched = trimmed
                        for (match in latinRuns.reversed()) {
                            val chunk = match.value.trim()
                            val chunkTrans = translateTitleCandidate(
                                enClient,
                                chunk.toTitleTranslationFallbackCase(),
                                TranslateLanguage.ENGLISH
                            )
                            if (!chunkTrans.isNullOrBlank() && !chunkTrans.equals(chunk, ignoreCase = true)) {
                                patched = patched.replaceRange(match.range, chunkTrans)
                            }
                        }
                        if (!patched.equals(trimmed, ignoreCase = true)) {
                            AppLogger.d("Translator", "Title mixed-fragment translate: '$trimmed' -> '$patched'")
                            return patched
                        }
                    }
                }
            }

            val finalOut = best ?: trimmed
            if (needsFurtherTranslation(finalOut, trimmed, cleanTarget)) {
                AppLogger.w("Translator", "Title remained untranslated ($srcLang->$cleanTarget): '$trimmed' -> '$finalOut'")
            } else {
                AppLogger.d("Translator", "Title translate ($srcLang->$cleanTarget): '$trimmed' -> '$finalOut'")
            }
            return finalOut
        }

        try {
            val titleTrans = trTitle(recipe.title).ifBlank { recipe.title }
            val descTrans = trSmart(recipe.description)
            val yieldUnitTrans = trUnitSmart(recipe.yieldUnit).ifBlank { recipe.yieldUnit }

            val ingredientsTrans = ingredients.map { ing -> trSmart(ing.name).ifBlank { ing.name } }
            val ingredientNotesTrans = ingredients.map { ing -> trSmart(ing.note) }
            val ingredientUnitsTrans = ingredients.map { ing -> trUnitSmart(ing.unit).ifBlank { ing.unit } }
            val ingredientSelectedUnitsTrans = ingredients.map { ing ->
                val sel = ing.selectedUnit.ifBlank { ing.unit }
                trUnitSmart(sel).ifBlank { sel }
            }

            val uniqueGroups = ingredients.mapNotNull { it.groupName.trim().takeIf { g -> g.isNotEmpty() } }.distinct()
            val groupMap = uniqueGroups.associateWith { trSmart(it) }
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
            val timerLabelMap = timerLabels.associateWith { label -> trSmart(label).ifBlank { label } }

            val stepsTrans = steps.map { step ->
                if (step.instructionText.isBlank()) {
                    step.instructionText
                } else {
                    val (masked, map) = maskProtectedTokens(step.instructionText)
                    val translateStepLine: suspend (String) -> String = { line ->
                        val detectionSample = stripPlaceholdersForDetection(line)
                        val srcLang = detectFieldSourceLanguage(detectionSample, cleanTarget, recipeFallbackLang)
                        if (srcLang != null) {
                            val client = getClientFor(srcLang)
                            if (client != null) {
                                runCatching { client.translate(line).await() }.getOrDefault(line)
                            } else line
                        } else line
                    }
                    val translatedMasked = if (!masked.contains('\n')) {
                        translateStepLine(masked)
                    } else {
                        masked.lines().map { line ->
                            if (line.isBlank()) line else translateStepLine(line)
                        }.joinToString("\n")
                    }

                    unmaskProtectedTokens(
                        text = translatedMasked,
                        map = map,
                        ingredientTranslations = ingRefMap,
                        legacyIngredientTranslations = legacyIngMap,
                        legacyGroupTranslations = groupMap.mapKeys { it.key.lowercase() },
                        timerLabelTranslations = timerLabelMap,
                        targetLanguage = cleanTarget
                    )
                }
            }

            // Теги в локальном переводе и предпросмотре не переводятся.
            val tagsTrans = tags

            val result = TranslatedRecipeResult(
                titleEn = titleTrans,
                descriptionEn = descTrans,
                ingredientsEn = ingredientsTrans,
                stepsEn = stepsTrans,
                tagsEn = tagsTrans,
                ingredientNotesEn = ingredientNotesTrans,
                ingredientGroupsEn = ingredientGroupsTrans,
                chefHeatingTypeEn = trSmart(recipe.chefHeatingType),
                chefTemperatureEn = trSmart(recipe.chefTemperature),
                chefTimingEn = trSmart(recipe.chefTiming),
                chefReadinessSignEn = trSmart(recipe.chefReadinessSign),
                notesEn = trSmart(recipe.notes),
                postCookNoteEn = trSmart(recipe.postCookNote),
                yieldUnitEn = yieldUnitTrans,
                ingredientUnitsEn = ingredientUnitsTrans,
                ingredientSelectedUnitsEn = ingredientSelectedUnitsTrans,
                rawNotesEn = trSmart(recipe.rawNotes)
            )
            if (anyMlKitNeeded && !anyMlKitSuccess) {
                throw IllegalStateException(
                    if (!isOnline) {
                        AppLocaleManager.tr(
                            "Нет подключения к сети и не скачан офлайн-пакет ML Kit для перевода",
                            "No internet connection and offline ML Kit translation pack is not downloaded"
                        )
                    } else {
                        AppLocaleManager.tr(
                            "Не удалось выполнить перевод через сервер и ML Kit",
                            "Failed to translate via server and ML Kit"
                        )
                    }
                )
            }
            if (allowRoomCache && anyMlKitSuccess) {
                putCachedTranslationToRoom(context, cacheKeyId, cleanTarget, effectiveHash, result, "mlkit")
            }
            onProviderUsed?.invoke("mlkit", false)
            result
        } finally {
            clients.values.forEach { runCatching { it.close() } }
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
        tags: List<String>,
        forceAiFallback: Boolean = false
    ): RecipeSearchIndexDto = withContext(Dispatchers.Default) {
        val needsTranslation = hasNonEnglishLetters(title) ||
            tags.any { hasNonEnglishLetters(it) } ||
            ingredientNames.any { hasNonEnglishLetters(it) }

        if (!needsTranslation) {
            AppLogger.d("Translator", "Cloud EN translation skipped (already EN) for '$title'")
            return@withContext RecipeSearchIndexDto(
                titleEn = title.trim().take(200),
                tagsEn = tags.map { it.trim() }.filter { it.isNotBlank() },
                ingredientsEn = ingredientNames.map { it.trim() }.filter { it.isNotBlank() },
                descriptionEn = if (hasNonEnglishLetters(description)) "" else description.trim().take(300)
            )
        }

        val hyDownloaded = HyTranslationModelManager.isModelDownloaded(context)

        if (!forceAiFallback && NetworkObserver.isOnline(context) && SessionManager.getToken(context) != null) {
            val syntheticIngredients = ingredientNames.map { IngredientEntity(recipeId = 0L, name = it) }
            val syntheticRecipe = RecipeEntity(title = title, description = description)
            val syntheticHash = resolveRecipeContentHash(syntheticRecipe, syntheticIngredients, emptyList())
            val gatewayIndex = runCatching {
                val gw = translateViaServerGateway(
                    context = context,
                    recipeId = "upload_${syntheticHash.take(12)}",
                    contentHash = syntheticHash,
                    recipe = syntheticRecipe,
                    ingredients = syntheticIngredients,
                    steps = emptyList(),
                    tags = tags,
                    targetLanguage = TranslateLanguage.ENGLISH,
                    translateTags = true
                ) ?: return@runCatching null
                val gwTitle = if (hasNonEnglishLetters(title)) gw.titleEn.trim() else title.trim()
                val gwTags = tags.mapIndexed { idx, orig ->
                    if (hasNonEnglishLetters(orig)) gw.tagsEn.getOrNull(idx)?.trim().orEmpty().ifBlank { orig } else orig.trim()
                }.filter { it.isNotBlank() }
                val gwIngs = ingredientNames.mapIndexed { idx, orig ->
                    if (hasNonEnglishLetters(orig)) gw.ingredientsEn.getOrNull(idx)?.trim().orEmpty().ifBlank { orig } else orig.trim()
                }.filter { it.isNotBlank() }
                val gwOk = gwTitle.isNotBlank() &&
                    !hasNonEnglishLetters(gwTitle) &&
                    gwTags.none { hasNonEnglishLetters(it) } &&
                    gwIngs.none { hasNonEnglishLetters(it) }
                if (gwOk) {
                    RecipeSearchIndexDto(
                        titleEn = gwTitle.take(200),
                        tagsEn = gwTags,
                        ingredientsEn = gwIngs,
                        descriptionEn = gw.descriptionEn.trim().take(300)
                    )
                } else null
            }.onFailure { err ->
                AppLogger.w("Translator", "Server gateway cloud EN translation failed for '$title'", err)
            }.getOrNull()

            if (gatewayIndex != null) {
                AppLogger.i("Translator", "Server gateway cloud EN translation ok for '$title' -> '${gatewayIndex.titleEn}'")
                return@withContext gatewayIndex
            }
        }

        if (forceAiFallback) {
            val hasGeminiKey = GeminiApiService.isDirectKeyConfigured(context)
            if (!hasGeminiKey && !hyDownloaded) {
                throw AiTranslationUnavailableException(
                    com.aetnox.cooking.ui.util.AppLocaleManager.tr(
                        "ИИ-переводчик недоступен: скачайте локальную ИИ-модель HY-MT или укажите ключ Gemini API в Настройках.",
                        "AI translation is unavailable: download the local HY-MT AI model or configure a Gemini API key in Settings."
                    )
                )
            }
            if (hasGeminiKey) {
                AppLogger.i("Translator", "Cloud EN AI translation via direct Gemini API for '$title'")
                val geminiRes = runCatching {
                    GeminiApiService.translateRecipeIndexToEnglish(
                        context = context,
                        title = title,
                        description = description,
                        ingredientNames = ingredientNames,
                        tags = tags
                    )
                }
                geminiRes.onSuccess { dto ->
                    AppLogger.i("Translator", "Gemini cloud EN translation finished for '$title' -> '${dto.titleEn}'")
                    TagTranslationCache.load(context)
                    val srcLang = if (cyrillicRegex.containsMatchIn((listOf(title) + tags).joinToString(" "))) {
                        TranslateLanguage.RUSSIAN
                    } else {
                        java.util.Locale.getDefault().language.ifBlank { TranslateLanguage.RUSSIAN }
                    }
                    tags.zip(dto.tagsEn).forEach { (orig, en) ->
                        if (orig.isNotBlank() && en.isNotBlank() && !hasNonEnglishLetters(en)) {
                            TagTranslationCache.addTranslation(context, en.lowercase().trim(), srcLang, orig.lowercase().trim())
                        }
                    }
                    return@withContext dto
                }.onFailure { err ->
                    AppLogger.w("Translator", "Gemini cloud EN translation failed for '$title'", err)
                    if (!hyDownloaded) throw err
                }
            }
        }

        val mode = HyTranslationModelManager.getEngineMode(context)
        if ((forceAiFallback || mode == TranslationEngineMode.QUALITY_HY_MT) && hyDownloaded) {
            AppLogger.d("Translator", "Cloud EN translation via HY-MT (force=$forceAiFallback) for '$title'")
            val hyResult = runCatching {
                translateWithHyMt(
                    context = context,
                    recipe = RecipeEntity(title = title, description = description),
                    ingredients = ingredientNames.map { IngredientEntity(recipeId = 0L, name = it) },
                    steps = emptyList(),
                    tags = tags,
                    targetLanguage = TranslateLanguage.ENGLISH,
                    translateTags = true
                )
            }.onFailure { err ->
                AppLogger.w("Translator", "HY-MT cloud translation failed for '$title', falling back to ML Kit", err)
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
                    AppLogger.i("Translator", "HY-MT cloud translation ok for '$title' -> '$hyTitle'")
                    return@withContext RecipeSearchIndexDto(
                        titleEn = hyTitle.take(200),
                        tagsEn = hyTags,
                        ingredientsEn = hyIngs,
                        descriptionEn = hyResult.descriptionEn.trim().take(300)
                    )
                } else {
                    AppLogger.w("Translator", "HY-MT cloud translation incomplete for '$title' (hyTitle='$hyTitle'), falling back to ML Kit")
                }
            }
        }

        val langCheck = MlKitLanguageManager.checkRecipeUploadLanguageReady(
            context = context,
            title = title,
            tags = tags,
            ingredientNames = ingredientNames
        )
        if (langCheck is UploadLangStatus.NeedsEnModel) {
            throw MlKitPackRequiredException(
                detectedLang = langCheck.detectedLang,
                message = AppLocaleManager.tr(
                    "Чтобы выложить рецепт в облако, сначала скачайте языковой пакет (~30 МБ).",
                    "To upload a recipe to the cloud, please download the language pack (~30 MB) first."
                )
            )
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

        AppLogger.d("Translator", "Cloud EN translation via ML Kit for '$title': detected='$detected', sourceLang='$sourceLanguage'")
        val options = TranslatorOptions.Builder()
            .setSourceLanguage(sourceLanguage)
            .setTargetLanguage(TranslateLanguage.ENGLISH)
            .build()
        val client = Translation.getClient(options)
        TagTranslationCache.load(context)

        try {
            client.downloadModelIfNeeded(DownloadConditions.Builder().build()).await()
            suspend fun trField(raw: String): String {
                val trimmed = raw.trim()
                if (trimmed.isBlank() || !hasNonEnglishLetters(trimmed)) return trimmed
                return runCatching { client.translate(trimmed.toSentenceCaseIfAllCaps()).await().trim() }
                    .onFailure { err ->
                        AppLogger.w("Translator", "ML Kit translate field failed for '$trimmed' ($sourceLanguage->en)", err)
                    }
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

    private suspend fun shouldSkipForHyMt(text: String, targetLanguage: String): Boolean {
        val cleaned = stripPlaceholdersForDetection(text)
        if (cleaned.isBlank() || cleaned.none { it.isLetter() }) return true
        if (cleaned.length < 20) return false
        val cleanTarget = TranslateLanguage.fromLanguageTag(targetLanguage) ?: targetLanguage.lowercase().trim()
        if (inferScriptLanguage(cleaned, cleanTarget) != null) return false
        val identified = identifyLanguage(cleaned)?.let { TranslateLanguage.fromLanguageTag(it) ?: it }
        return identified == cleanTarget
    }

    private suspend fun translateWithHyMt(
        context: Context,
        recipe: RecipeEntity,
        ingredients: List<IngredientEntity>,
        steps: List<StepEntity>,
        tags: List<String>,
        targetLanguage: String,
        translateTags: Boolean = false
    ): TranslatedRecipeResult? {
        if (!HyMtNativeEngine.isAvailable()) return null
        val modelPath = HyTranslationModelManager.getModelFile(context).absolutePath

        val entries = mutableListOf<Pair<String, String>>()
        val multilineFields = linkedMapOf<String, List<Pair<Int, String?>>>()
        var nextLineIdx = 0

        suspend fun addIfNeeded(key: String, text: String, sentenceCase: Boolean = true): Boolean {
            if (text.isBlank()) return false
            if (shouldSkipForHyMt(text, targetLanguage)) return false
            if (text.contains('\n')) {
                val rawLines = text.lines()
                val mapping = mutableListOf<Pair<Int, String?>>()
                rawLines.forEach { rawLine ->
                    val trimmedLine = rawLine.trim()
                    if (trimmedLine.isEmpty()) {
                        mapping.add(-1 to null)
                    } else {
                        val lineKey = "L${nextLineIdx++}"
                        val preparedLine = if (sentenceCase) trimmedLine.toSentenceCaseIfAllCaps() else trimmedLine
                        entries.add(lineKey to preparedLine)
                        mapping.add(1 to lineKey)
                    }
                }
                if (mapping.any { it.second != null }) {
                    multilineFields[key] = mapping
                    return true
                }
                return false
            }
            val prepared = if (sentenceCase) text.trim().toSentenceCaseIfAllCaps() else text.trim()
            entries.add(key to prepared)
            return true
        }

        addIfNeeded("T", recipe.title)
        if (recipe.description.isNotBlank()) addIfNeeded("D", recipe.description)
        val yieldMapped = translateCulinaryUnit(recipe.yieldUnit, targetLanguage)
        val sentYieldUnit = if (yieldMapped == null && recipe.yieldUnit.isNotBlank()) {
            addIfNeeded("YU", recipe.yieldUnit, sentenceCase = false)
        } else false

        ingredients.forEachIndexed { idx, ing ->
            addIfNeeded("I$idx", ing.name)
            if (ing.note.isNotBlank()) addIfNeeded("N$idx", ing.note)
            if (ing.unit.isNotBlank() && translateCulinaryUnit(ing.unit, targetLanguage) == null) {
                addIfNeeded("U$idx", ing.unit, sentenceCase = false)
            }
            val sel = ing.selectedUnit.ifBlank { ing.unit }
            if (sel.isNotBlank() && sel != ing.unit && translateCulinaryUnit(sel, targetLanguage) == null) {
                addIfNeeded("SU$idx", sel, sentenceCase = false)
            }
        }
        val uniqueGroups = ingredients.mapNotNull { it.groupName.trim().takeIf { g -> g.isNotEmpty() } }.distinct()
        uniqueGroups.forEachIndexed { idx, group ->
            addIfNeeded("C$idx", group)
        }
        val stepPlaceholders = mutableListOf<Map<String, String>>()
        val stepMaskedList = mutableListOf<String>()
        val sentStepIndices = mutableSetOf<Int>()
        steps.forEachIndexed { idx, step ->
            val (masked, map) = maskProtectedTokens(step.instructionText)
            stepPlaceholders.add(map)
            stepMaskedList.add(masked)
            if (addIfNeeded("S${idx + 1}", masked, sentenceCase = false)) {
                sentStepIndices.add(idx)
            }
        }
        val timerLabels = extractTimerLabels(steps)
        timerLabels.forEachIndexed { idx, label ->
            addIfNeeded("M$idx", label)
        }
        if (translateTags) {
            tags.forEachIndexed { idx, tag ->
                addIfNeeded("G$idx", tag)
            }
        }
        if (recipe.chefHeatingType.isNotBlank()) addIfNeeded("CH", recipe.chefHeatingType)
        if (recipe.chefTemperature.isNotBlank()) addIfNeeded("CT", recipe.chefTemperature, sentenceCase = false)
        if (recipe.chefTiming.isNotBlank()) addIfNeeded("CM", recipe.chefTiming, sentenceCase = false)
        if (recipe.chefReadinessSign.isNotBlank()) addIfNeeded("CR", recipe.chefReadinessSign)
        if (recipe.notes.isNotBlank()) addIfNeeded("NT", recipe.notes, sentenceCase = false)
        if (recipe.postCookNote.isNotBlank()) addIfNeeded("PN", recipe.postCookNote, sentenceCase = false)
        if (recipe.rawNotes.isNotBlank()) addIfNeeded("RN", recipe.rawNotes, sentenceCase = false)

        val outMap: MutableMap<String, String> = if (entries.isEmpty()) {
            mutableMapOf()
        } else {
            val targetLangName = getLanguageNameForPrompt(targetLanguage)
            val chunks = mutableListOf<List<Pair<String, String>>>()
            var currentChunk = mutableListOf<Pair<String, String>>()
            var currentChars = 0

            for (entry in entries) {
                val lineLen = entry.first.length + entry.second.length + 3
                val isLongStep = entry.first.startsWith("S") && entry.second.length > 350
                if (isLongStep) {
                    if (currentChunk.isNotEmpty()) {
                        chunks.add(currentChunk)
                        currentChunk = mutableListOf()
                        currentChars = 0
                    }
                    chunks.add(listOf(entry))
                    continue
                }
                if (currentChunk.isNotEmpty() && (currentChunk.size >= 10 || currentChars + lineLen > 650)) {
                    chunks.add(currentChunk)
                    currentChunk = mutableListOf()
                    currentChars = 0
                }
                currentChunk.add(entry)
                currentChars += lineLen
            }
            if (currentChunk.isNotEmpty()) {
                chunks.add(currentChunk)
            }

            val collected = linkedMapOf<String, String>()
            var anyChunkTranslated = false

            for (chunk in chunks) {
                val chunkPayload = chunk.joinToString("\n") { (k, v) -> "$k: $v" }
                val prompt = "Translate the following recipe lines into $targetLangName. Preserve each line prefix (e.g. T:, I0:, S1:) and placeholders like __TOK_0__ unchanged. Output ONLY the translated lines:\n$chunkPayload"
                val maxNewTokens = (chunkPayload.length * 1.8 + 96).toInt().coerceIn(96, 1024)
                val output = HyMtNativeEngine.translate(modelPath, prompt, maxNewTokens)
                if (output != null) {
                    val parsed = parseHyMtOutput(output)
                    if (parsed.isNotEmpty()) {
                        anyChunkTranslated = true
                        collected.putAll(parsed)
                    }
                }

                // Точечный доперевод ключей, которые модель потеряла в чанке
                val missing = chunk.filter { (k, _) -> !collected.containsKey(k) }
                if (missing.isNotEmpty()) {
                    for ((missingKey, missingVal) in missing) {
                        val singlePrompt = "Translate into $targetLangName (keep placeholders like __TOK_0__ unchanged, output only translation):\n$missingVal"
                        val singleTokens = (missingVal.length * 1.8 + 64).toInt().coerceIn(64, 512)
                        val singleOut = HyMtNativeEngine.translate(modelPath, singlePrompt, singleTokens)
                            ?.lines()
                            ?.joinToString(" ") { it.trim() }
                            ?.trim()
                            ?.takeIf { it.isNotBlank() }
                        if (singleOut != null) {
                            anyChunkTranslated = true
                            collected[missingKey] = singleOut
                        }
                    }
                }
            }

            if (!anyChunkTranslated) return null

            // Восстанавливаем многострочные поля из L0..LN
            multilineFields.forEach { (fieldKey, mapping) ->
                val rebuilt = mapping.joinToString("\n") { (kind, lineKey) ->
                    if (kind < 0 || lineKey == null) "" else (collected[lineKey] ?: entries.firstOrNull { it.first == lineKey }?.second.orEmpty())
                }
                if (rebuilt.isNotBlank()) {
                    collected[fieldKey] = rebuilt
                }
            }
            collected
        }

        val titleOut = outMap["T"] ?: recipe.title
        val descOut = if (recipe.description.isNotBlank()) (outMap["D"] ?: recipe.description) else ""
        val yieldUnitOut = yieldMapped ?: (if (sentYieldUnit) outMap["YU"] else null) ?: recipe.yieldUnit
        val ingsOut = ingredients.mapIndexed { idx, ing -> outMap["I$idx"] ?: ing.name }
        val ingNotesOut = ingredients.mapIndexed { idx, ing ->
            if (ing.note.isBlank()) "" else (outMap["N$idx"] ?: ing.note)
        }
        val ingUnitsOut = ingredients.mapIndexed { idx, ing ->
            if (ing.unit.isBlank()) "" else (translateCulinaryUnit(ing.unit, targetLanguage) ?: outMap["U$idx"] ?: ing.unit)
        }
        val ingSelectedUnitsOut = ingredients.mapIndexed { idx, ing ->
            val sel = ing.selectedUnit.ifBlank { ing.unit }
            if (sel.isBlank()) {
                ""
            } else {
                translateCulinaryUnit(sel, targetLanguage)
                    ?: outMap["SU$idx"]
                    ?: if (sel == ing.unit) ingUnitsOut.getOrNull(idx) ?: sel else sel
            }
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
            val baseMasked = if (idx in sentStepIndices) {
                outMap["S${idx + 1}"] ?: stepMaskedList.getOrNull(idx) ?: return@mapIndexed step.instructionText
            } else {
                stepMaskedList.getOrNull(idx) ?: return@mapIndexed step.instructionText
            }
            unmaskProtectedTokens(
                text = baseMasked,
                map = stepPlaceholders[idx],
                ingredientTranslations = ingRefMap,
                legacyIngredientTranslations = legacyIngMap,
                legacyGroupTranslations = groupMap.mapKeys { it.key.lowercase() },
                timerLabelTranslations = timerLabelMap,
                targetLanguage = targetLanguage
            )
        }
        val tagsOut = if (translateTags) {
            tags.mapIndexed { idx, tag -> (outMap["G$idx"] ?: tag).lowercase().trim() }
        } else {
            tags
        }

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
            postCookNoteEn = if (recipe.postCookNote.isBlank()) "" else (outMap["PN"] ?: recipe.postCookNote),
            yieldUnitEn = yieldUnitOut.ifBlank { recipe.yieldUnit },
            ingredientUnitsEn = ingUnitsOut,
            ingredientSelectedUnitsEn = ingSelectedUnitsOut,
            rawNotesEn = if (recipe.rawNotes.isBlank()) "" else (outMap["RN"] ?: recipe.rawNotes)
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

    internal fun maskProtectedTokensAsNotranslate(text: String): Pair<String, Map<String, String>> {
        val (masked, map) = maskProtectedTokens(text)
        var wrapped = masked
        map.keys.forEach { key ->
            wrapped = wrapped.replace(key, "<span class=\"notranslate\">$key</span>")
        }
        return wrapped to map
    }

    internal fun wrapQuantitiesAsNotranslate(text: String): Pair<String, Map<String, String>> {
        if (text.isBlank()) return text to emptyMap()
        val map = linkedMapOf<String, String>()
        var idx = 0
        val wrapped = unitOrNumberRegex.replace(text) { m ->
            val key = "__TOK_${idx++}__"
            map[key] = m.value
            "<span class=\"notranslate\">$key</span>"
        }
        return wrapped to map
    }

    internal fun decodeHtmlEntities(text: String): String {
        if (!text.contains('&')) return text
        var res = text
            .replace("&nbsp;", " ", ignoreCase = true)
            .replace("&amp;", "&", ignoreCase = true)
            .replace("&lt;", "<", ignoreCase = true)
            .replace("&gt;", ">", ignoreCase = true)
            .replace("&quot;", "\"", ignoreCase = true)
            .replace("&#39;", "'")
            .replace("&apos;", "'", ignoreCase = true)
        res = htmlDecEntityRegex.replace(res) { m ->
            val code = m.groupValues[1].toIntOrNull()
            if (code != null && code in 1..0x10FFFF) code.toChar().toString() else m.value
        }
        res = htmlHexEntityRegex.replace(res) { m ->
            val code = m.groupValues[1].toIntOrNull(16)
            if (code != null && code in 1..0x10FFFF) code.toChar().toString() else m.value
        }
        return res
    }

    internal fun unmaskNotranslateTokens(
        text: String,
        map: Map<String, String>,
        ingredientTranslations: Map<Int, String> = emptyMap(),
        legacyIngredientTranslations: Map<String, String> = emptyMap(),
        legacyGroupTranslations: Map<String, String> = emptyMap(),
        timerLabelTranslations: Map<String, String> = emptyMap(),
        targetLanguage: String = ""
    ): String {
        val decoded = decodeHtmlEntities(text)
        val unwrappedSpans = notranslateSpanRegex.replace(decoded) { m -> m.groupValues[1].trim() }
        val cleanedHtml = anySpanTagRegex.replace(unwrappedSpans, "")
        return unmaskProtectedTokens(
            text = cleanedHtml,
            map = map,
            ingredientTranslations = ingredientTranslations,
            legacyIngredientTranslations = legacyIngredientTranslations,
            legacyGroupTranslations = legacyGroupTranslations,
            timerLabelTranslations = timerLabelTranslations,
            targetLanguage = targetLanguage
        )
    }

    internal suspend fun isStaleUnchangedTranslation(
        recipe: RecipeEntity,
        ingredients: List<IngredientEntity>,
        steps: List<StepEntity>,
        cached: TranslatedRecipeResult,
        targetLanguage: String
    ): Boolean {
        val sameTitle = cached.titleEn.trim() == recipe.title.trim()
        val sameIngredients = cached.ingredientsEn.map { it.trim() } == ingredients.map { it.name.trim() }
        val sameSteps = cached.stepsEn.map { it.trim() } == steps.map { it.instructionText.trim() }
        if (!sameTitle || !sameIngredients || !sameSteps) return false
        return detectRecipeForeignLanguage(
            RecipeWithDetails(recipe = recipe, ingredients = ingredients, steps = steps, tags = emptyList()),
            targetLanguage
        ) != null
    }

    internal suspend fun resolveGatewayFieldSourceLanguage(
        text: String,
        targetLanguage: String,
        fallbackForeignLang: String? = null
    ): String? {
        val detected = detectFieldSourceLanguage(text, targetLanguage, fallbackForeignLang) ?: return null
        val cleanTarget = TranslateLanguage.fromLanguageTag(targetLanguage) ?: targetLanguage.lowercase().trim()
        if (cleanTarget == TranslateLanguage.RUSSIAN &&
            fallbackForeignLang == TranslateLanguage.ENGLISH &&
            detected != TranslateLanguage.ENGLISH &&
            text.trim().length <= 48 &&
            !hasNonEnglishLetters(text) &&
            asciiLetterRegex.containsMatchIn(text)
        ) {
            return TranslateLanguage.ENGLISH
        }
        return detected
    }

    internal fun computeGatewaySubRequestHash(
        baseContentHash: String,
        sourceLang: String,
        targetLang: String,
        fields: RecipeTranslateFieldsDto
    ): String {
        val payload = "$baseContentHash|$sourceLang|$targetLang|${json.encodeToString(fields)}"
        val digest = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    internal data class GatewayIngredientMask(
        val origIdx: Int,
        val hasName: Boolean,
        val hasNote: Boolean,
        val hasGroup: Boolean,
        val hasUnit: Boolean,
        val hasSelUnit: Boolean
    )

    internal data class GatewaySubRequest(
        val sourceLang: String,
        val request: RecipeTranslateRequest,
        val hasTitle: Boolean,
        val hasDescription: Boolean,
        val hasYieldUnit: Boolean,
        val hasChefHeatingType: Boolean,
        val hasChefTemperature: Boolean,
        val hasChefTiming: Boolean,
        val hasChefReadinessSign: Boolean,
        val hasNotes: Boolean,
        val hasPostCookNote: Boolean,
        val hasRawNotes: Boolean,
        val ingredientMasks: List<GatewayIngredientMask>,
        val stepIndices: List<Int>,
        val timerLabelIndices: List<Int>,
        val tagIndices: List<Int>
    )

    internal suspend fun buildGatewaySubRequests(
        recipeId: String,
        baseContentHash: String,
        targetLanguage: String,
        translateTags: Boolean,
        recipe: RecipeEntity,
        ingredients: List<IngredientEntity>,
        steps: List<StepEntity>,
        maskedStepTexts: List<String>,
        descMasked: String,
        notesMasked: String,
        postCookMasked: String,
        rawNotesMasked: String,
        timerLabels: List<String>,
        tags: List<String>,
        fallbackForeignLang: String?,
        fieldDetector: suspend (text: String, targetLang: String, fallback: String?) -> String? = { t, tgt, fb ->
            resolveGatewayFieldSourceLanguage(t, tgt, fb)
        }
    ): List<GatewaySubRequest> {
        val cleanTarget = TranslateLanguage.fromLanguageTag(targetLanguage) ?: targetLanguage.lowercase().trim()

        suspend fun detectText(raw: String): String? {
            if (raw.isBlank()) return null
            return fieldDetector(raw, cleanTarget, fallbackForeignLang)
        }

        suspend fun detectUnit(raw: String): String? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return null
            if (translateCulinaryUnit(trimmed, cleanTarget) != null) return null
            return fieldDetector(trimmed, cleanTarget, fallbackForeignLang)
        }

        val titleLang = detectText(recipe.title.trim())
        val descLang = detectText(stripTokensForLanguageDetection(recipe.description))
        val yieldUnitLang = detectUnit(recipe.yieldUnit)
        val chefHeatLang = detectText(recipe.chefHeatingType.trim())
        val chefTempLang = detectText(recipe.chefTemperature.trim())
        val chefTimeLang = detectText(recipe.chefTiming.trim())
        val chefReadyLang = detectText(recipe.chefReadinessSign.trim())
        val notesLang = detectText(stripTokensForLanguageDetection(recipe.notes))
        val postCookLang = detectText(stripTokensForLanguageDetection(recipe.postCookNote))
        val rawNotesLang = detectText(stripTokensForLanguageDetection(recipe.rawNotes))

        val ingNameLangs = ingredients.map { detectText(it.name.trim()) }
        val ingNoteLangs = ingredients.map { detectText(it.note.trim()) }
        val ingGroupLangs = ingredients.map { detectText(it.groupName.trim()) }
        val ingUnitLangs = ingredients.map { detectUnit(it.unit) }
        val ingSelUnitLangs = ingredients.map { detectUnit(it.selectedUnit.ifBlank { it.unit }) }

        val stepLangs = steps.map { detectText(stripTokensForLanguageDetection(it.instructionText)) }
        val timerLabelLangs = timerLabels.map { detectText(it.trim()) }
        val tagLangs = if (translateTags) tags.map { detectText(it.trim()) } else emptyList()

        val allLangs = linkedSetOf<String>()
        listOfNotNull(
            titleLang, descLang, yieldUnitLang,
            chefHeatLang, chefTempLang, chefTimeLang, chefReadyLang,
            notesLang, postCookLang, rawNotesLang
        ).forEach { allLangs.add(it) }
        ingNameLangs.filterNotNull().forEach { allLangs.add(it) }
        ingNoteLangs.filterNotNull().forEach { allLangs.add(it) }
        ingGroupLangs.filterNotNull().forEach { allLangs.add(it) }
        ingUnitLangs.filterNotNull().forEach { allLangs.add(it) }
        ingSelUnitLangs.filterNotNull().forEach { allLangs.add(it) }
        stepLangs.filterNotNull().forEach { allLangs.add(it) }
        timerLabelLangs.filterNotNull().forEach { allLangs.add(it) }
        tagLangs.filterNotNull().forEach { allLangs.add(it) }

        return allLangs.map { srcLang ->
            val hasTitle = titleLang == srcLang
            val hasDesc = descLang == srcLang
            val hasYield = yieldUnitLang == srcLang
            val hasHeat = chefHeatLang == srcLang
            val hasTemp = chefTempLang == srcLang
            val hasTime = chefTimeLang == srcLang
            val hasReady = chefReadyLang == srcLang
            val hasNotes = notesLang == srcLang
            val hasPostCook = postCookLang == srcLang
            val hasRawNotes = rawNotesLang == srcLang

            val ingMasks = mutableListOf<GatewayIngredientMask>()
            val ingDtos = mutableListOf<TranslatedIngredientFieldDto>()
            ingredients.forEachIndexed { idx, ing ->
                val hName = ingNameLangs[idx] == srcLang
                val hNote = ingNoteLangs[idx] == srcLang
                val hGroup = ingGroupLangs[idx] == srcLang
                val hUnit = ingUnitLangs[idx] == srcLang
                val hSel = ingSelUnitLangs[idx] == srcLang
                if (hName || hNote || hGroup || hUnit || hSel) {
                    ingMasks.add(GatewayIngredientMask(idx, hName, hNote, hGroup, hUnit, hSel))
                    ingDtos.add(
                        TranslatedIngredientFieldDto(
                            name = if (hName) ing.name.trim() else "",
                            note = if (hNote) ing.note.trim() else "",
                            groupName = if (hGroup) ing.groupName.trim() else "",
                            unit = if (hUnit) ing.unit.trim() else "",
                            selectedUnit = if (hSel) ing.selectedUnit.ifBlank { ing.unit }.trim() else ""
                        )
                    )
                }
            }

            val stepIndices = steps.indices.filter { stepLangs[it] == srcLang }
            val timerIndices = timerLabels.indices.filter { timerLabelLangs[it] == srcLang }
            val tagIndices = if (translateTags) tags.indices.filter { tagLangs[it] == srcLang } else emptyList()

            val fieldsDto = RecipeTranslateFieldsDto(
                title = if (hasTitle) recipe.title.trim() else "",
                description = if (hasDesc) descMasked else "",
                yieldUnit = if (hasYield) recipe.yieldUnit.trim() else "",
                ingredients = ingDtos,
                steps = stepIndices.map { maskedStepTexts[it] },
                timerLabels = timerIndices.map { timerLabels[it] },
                chefHeatingType = if (hasHeat) recipe.chefHeatingType.trim() else "",
                chefTemperature = if (hasTemp) recipe.chefTemperature.trim() else "",
                chefTiming = if (hasTime) recipe.chefTiming.trim() else "",
                chefReadinessSign = if (hasReady) recipe.chefReadinessSign.trim() else "",
                notes = if (hasNotes) notesMasked else "",
                postCookNote = if (hasPostCook) postCookMasked else "",
                rawNotes = if (hasRawNotes) rawNotesMasked else "",
                tags = tagIndices.map { tags[it] }
            )

            val subHash = computeGatewaySubRequestHash(baseContentHash, srcLang, cleanTarget, fieldsDto)
            GatewaySubRequest(
                sourceLang = srcLang,
                request = RecipeTranslateRequest(
                    recipeId = recipeId,
                    targetLang = cleanTarget,
                    contentHash = subHash,
                    sourceLang = srcLang,
                    translateTags = tagIndices.isNotEmpty(),
                    recipe = fieldsDto
                ),
                hasTitle = hasTitle,
                hasDescription = hasDesc,
                hasYieldUnit = hasYield,
                hasChefHeatingType = hasHeat,
                hasChefTemperature = hasTemp,
                hasChefTiming = hasTime,
                hasChefReadinessSign = hasReady,
                hasNotes = hasNotes,
                hasPostCookNote = hasPostCook,
                hasRawNotes = hasRawNotes,
                ingredientMasks = ingMasks,
                stepIndices = stepIndices,
                timerLabelIndices = timerIndices,
                tagIndices = tagIndices
            )
        }
    }

    internal suspend fun translateViaServerGateway(
        context: Context,
        recipeId: String,
        contentHash: String,
        recipe: RecipeEntity,
        ingredients: List<IngredientEntity>,
        steps: List<StepEntity>,
        tags: List<String>,
        targetLanguage: String,
        translateTags: Boolean
    ): TranslatedRecipeResult? {
        val cleanTarget = TranslateLanguage.fromLanguageTag(targetLanguage) ?: targetLanguage.lowercase().trim()
        val maskedSteps = steps.map { maskProtectedTokensAsNotranslate(it.instructionText) }
        val (descMasked, descMap) = wrapQuantitiesAsNotranslate(recipe.description)
        val (notesMasked, notesMap) = wrapQuantitiesAsNotranslate(recipe.notes)
        val (postCookMasked, postCookMap) = wrapQuantitiesAsNotranslate(recipe.postCookNote)
        val (rawNotesMasked, rawNotesMap) = wrapQuantitiesAsNotranslate(recipe.rawNotes)
        val timerLabels = extractTimerLabels(steps)

        val fallbackForeignLang = detectRecipeForeignLanguage(
            RecipeWithDetails(recipe = recipe, ingredients = ingredients, steps = steps, tags = emptyList()),
            cleanTarget
        )

        val subRequests = buildGatewaySubRequests(
            recipeId = recipeId,
            baseContentHash = contentHash,
            targetLanguage = cleanTarget,
            translateTags = translateTags,
            recipe = recipe,
            ingredients = ingredients,
            steps = steps,
            maskedStepTexts = maskedSteps.map { it.first },
            descMasked = descMasked,
            notesMasked = notesMasked,
            postCookMasked = postCookMasked,
            rawNotesMasked = rawNotesMasked,
            timerLabels = timerLabels,
            tags = tags,
            fallbackForeignLang = fallbackForeignLang
        )

        var titleOut = recipe.title
        var descOut = recipe.description
        var yieldUnitOut = translateCulinaryUnit(recipe.yieldUnit, cleanTarget) ?: recipe.yieldUnit
        var chefHeatOut = recipe.chefHeatingType
        var chefTempOut = recipe.chefTemperature
        var chefTimeOut = recipe.chefTiming
        var chefReadyOut = recipe.chefReadinessSign
        var notesOut = recipe.notes
        var postCookOut = recipe.postCookNote
        var rawNotesOut = recipe.rawNotes

        val ingNames = ingredients.map { it.name }.toMutableList()
        val ingNotes = ingredients.map { it.note }.toMutableList()
        val ingGroups = ingredients.map { it.groupName }.toMutableList()
        val ingUnits = ingredients.map { translateCulinaryUnit(it.unit, cleanTarget) ?: it.unit }.toMutableList()
        val ingSelUnits = ingredients.mapIndexed { idx, ing ->
            val rawSel = ing.selectedUnit.ifBlank { ing.unit }
            translateCulinaryUnit(rawSel, cleanTarget) ?: ingUnits.getOrNull(idx) ?: rawSel
        }.toMutableList()

        val translatedStepRawByIdx = arrayOfNulls<String>(steps.size)
        val translatedTimerLabels = timerLabels.toMutableList()
        val tagsOut = tags.toMutableList()

        if (subRequests.isNotEmpty()) {
            val repo = BackendRepository(context.applicationContext)
            var anyPayloadReturned = false
            for (sub in subRequests) {
                val response = repo.translateRecipeViaGateway(sub.request).getOrElse { throw it }
                val tr = response.effectiveTranslation ?: continue
                anyPayloadReturned = true

                if (sub.hasTitle) {
                    titleOut = decodeHtmlEntities(tr.title.trim()).ifBlank { recipe.title }
                }
                if (sub.hasDescription && recipe.description.isNotBlank()) {
                    descOut = unmaskNotranslateTokens(tr.description, descMap, targetLanguage = cleanTarget).ifBlank { recipe.description }
                }
                if (sub.hasYieldUnit) {
                    yieldUnitOut = decodeHtmlEntities(tr.yieldUnit.trim()).ifBlank { yieldUnitOut }
                }
                if (sub.hasChefHeatingType && recipe.chefHeatingType.isNotBlank()) {
                    chefHeatOut = decodeHtmlEntities(tr.chefHeatingType.trim()).ifBlank { recipe.chefHeatingType }
                }
                if (sub.hasChefTemperature && recipe.chefTemperature.isNotBlank()) {
                    chefTempOut = decodeHtmlEntities(tr.chefTemperature.trim()).ifBlank { recipe.chefTemperature }
                }
                if (sub.hasChefTiming && recipe.chefTiming.isNotBlank()) {
                    chefTimeOut = decodeHtmlEntities(tr.chefTiming.trim()).ifBlank { recipe.chefTiming }
                }
                if (sub.hasChefReadinessSign && recipe.chefReadinessSign.isNotBlank()) {
                    chefReadyOut = decodeHtmlEntities(tr.chefReadinessSign.trim()).ifBlank { recipe.chefReadinessSign }
                }
                if (sub.hasNotes && recipe.notes.isNotBlank()) {
                    notesOut = unmaskNotranslateTokens(tr.notes, notesMap, targetLanguage = cleanTarget).ifBlank { recipe.notes }
                }
                if (sub.hasPostCookNote && recipe.postCookNote.isNotBlank()) {
                    postCookOut = unmaskNotranslateTokens(tr.postCookNote, postCookMap, targetLanguage = cleanTarget).ifBlank { recipe.postCookNote }
                }
                if (sub.hasRawNotes && recipe.rawNotes.isNotBlank()) {
                    rawNotesOut = unmaskNotranslateTokens(tr.rawNotes, rawNotesMap, targetLanguage = cleanTarget).ifBlank { recipe.rawNotes }
                }

                sub.ingredientMasks.forEachIndexed { pos, mask ->
                    val dto = tr.ingredients.getOrNull(pos) ?: return@forEachIndexed
                    val orig = ingredients[mask.origIdx]
                    if (mask.hasName) {
                        ingNames[mask.origIdx] = decodeHtmlEntities(dto.name.trim()).ifBlank { orig.name }
                    }
                    if (mask.hasNote && orig.note.isNotBlank()) {
                        ingNotes[mask.origIdx] = decodeHtmlEntities(dto.note.trim()).ifBlank { orig.note }
                    }
                    if (mask.hasGroup && orig.groupName.isNotBlank()) {
                        ingGroups[mask.origIdx] = decodeHtmlEntities(dto.groupName.trim()).ifBlank { orig.groupName }
                    }
                    if (mask.hasUnit) {
                        ingUnits[mask.origIdx] = decodeHtmlEntities(dto.unit.trim()).ifBlank { ingUnits[mask.origIdx] }
                    }
                    if (mask.hasSelUnit) {
                        ingSelUnits[mask.origIdx] = decodeHtmlEntities(dto.selectedUnit.trim()).ifBlank { ingSelUnits[mask.origIdx] }
                    }
                }

                sub.stepIndices.forEachIndexed { pos, origIdx ->
                    tr.steps.getOrNull(pos)?.let { translatedStepRawByIdx[origIdx] = it }
                }
                sub.timerLabelIndices.forEachIndexed { pos, origIdx ->
                    decodeHtmlEntities(tr.timerLabels.getOrNull(pos)?.trim().orEmpty())
                        .takeIf { it.isNotBlank() }
                        ?.let { translatedTimerLabels[origIdx] = it }
                }
                if (translateTags) {
                    sub.tagIndices.forEachIndexed { pos, origIdx ->
                        decodeHtmlEntities(tr.tags.getOrNull(pos)?.trim().orEmpty())
                            .takeIf { it.isNotBlank() }
                            ?.let { tagsOut[origIdx] = it }
                    }
                }
            }
            if (!anyPayloadReturned) return null
        }

        val ingRefMap = ingredients.mapIndexedNotNull { idx, ing ->
            val refId = ing.refId.takeIf { it > 0 } ?: return@mapIndexedNotNull null
            refId to (ingNames.getOrNull(idx) ?: ing.name)
        }.toMap()
        val legacyIngMap = buildLegacyIngredientMap(ingredients, ingNames)
        val uniqueGroups = ingredients.mapNotNull { it.groupName.trim().takeIf { g -> g.isNotEmpty() } }.distinct()
        val legacyGroupMap = uniqueGroups.mapNotNull { grp ->
            val idx = ingredients.indexOfFirst { it.groupName.trim() == grp }
            val transGrp = ingGroups.getOrNull(idx)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            grp.lowercase() to transGrp
        }.toMap()
        val timerLabelMap = timerLabels.mapIndexedNotNull { idx, label ->
            val trans = translatedTimerLabels.getOrNull(idx)?.trim()?.takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
            label to trans
        }.toMap()

        val restoredSteps = steps.mapIndexed { idx, _ ->
            val rawText = translatedStepRawByIdx[idx] ?: maskedSteps[idx].first
            val map = maskedSteps.getOrNull(idx)?.second ?: emptyMap()
            unmaskNotranslateTokens(
                text = rawText,
                map = map,
                ingredientTranslations = ingRefMap,
                legacyIngredientTranslations = legacyIngMap,
                legacyGroupTranslations = legacyGroupMap,
                timerLabelTranslations = timerLabelMap,
                targetLanguage = cleanTarget
            )
        }

        return TranslatedRecipeResult(
            titleEn = titleOut,
            descriptionEn = descOut,
            ingredientsEn = ingNames,
            stepsEn = restoredSteps,
            tagsEn = tagsOut,
            ingredientNotesEn = ingNotes,
            ingredientGroupsEn = ingGroups,
            chefHeatingTypeEn = chefHeatOut,
            chefTemperatureEn = chefTempOut,
            chefTimingEn = chefTimeOut,
            chefReadinessSignEn = chefReadyOut,
            notesEn = notesOut,
            postCookNoteEn = postCookOut,
            yieldUnitEn = yieldUnitOut,
            ingredientUnitsEn = ingUnits,
            ingredientSelectedUnitsEn = ingSelUnits,
            rawNotesEn = rawNotesOut,
            timerLabelsEn = timerLabels.map { timerLabelMap[it] ?: it }
        )
    }

    private suspend fun translateFullRecipeWithGemini(
        context: Context,
        recipe: RecipeEntity,
        ingredients: List<IngredientEntity>,
        steps: List<StepEntity>,
        tags: List<String>,
        targetLanguage: String
    ): TranslatedRecipeResult {
        val cleanTarget = TranslateLanguage.fromLanguageTag(targetLanguage) ?: targetLanguage
        val maskedPairs = steps.map { maskProtectedTokens(it.instructionText) }
        val timerLabels = extractTimerLabels(steps)
        val geminiBatch = GeminiApiService.translateFullRecipeFields(
            context = context,
            title = recipe.title,
            description = recipe.description,
            yieldUnit = recipe.yieldUnit,
            ingredients = ingredients.map { it.name },
            ingredientUnits = ingredients.map { it.unit },
            ingredientSelectedUnits = ingredients.map { it.selectedUnit.ifBlank { it.unit } },
            ingredientNotes = ingredients.map { it.note },
            ingredientGroups = ingredients.map { it.groupName },
            steps = maskedPairs.map { it.first },
            tags = tags,
            timerLabels = timerLabels,
            chefHeatingType = recipe.chefHeatingType,
            chefTemperature = recipe.chefTemperature,
            chefTiming = recipe.chefTiming,
            chefReadinessSign = recipe.chefReadinessSign,
            notes = recipe.notes,
            postCookNote = recipe.postCookNote,
            rawNotes = recipe.rawNotes,
            targetLanguageCode = cleanTarget
        )
        val ingRefMap = ingredients.mapIndexedNotNull { idx, ing ->
            val refId = ing.refId.takeIf { it > 0 } ?: return@mapIndexedNotNull null
            val transName = geminiBatch.ingredientsEn.getOrNull(idx) ?: ing.name
            refId to transName
        }.toMap()
        val legacyIngMap = buildLegacyIngredientMap(ingredients, geminiBatch.ingredientsEn)
        val uniqueGroups = ingredients.mapNotNull { it.groupName.trim().takeIf { g -> g.isNotEmpty() } }.distinct()
        val legacyGroupMap = uniqueGroups.mapNotNull { grp ->
            val idx = ingredients.indexOfFirst { it.groupName.trim() == grp }
            val transGrp = geminiBatch.ingredientGroupsEn.getOrNull(idx)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            grp.lowercase() to transGrp
        }.toMap()
        val timerLabelMap = timerLabels.mapIndexedNotNull { idx, label ->
            val trans = geminiBatch.timerLabelsEn.getOrNull(idx)?.takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
            label to trans
        }.toMap()
        val restoredSteps = geminiBatch.stepsEn.mapIndexed { idx, maskedStep ->
            val map = maskedPairs.getOrNull(idx)?.second ?: emptyMap()
            unmaskProtectedTokens(
                text = maskedStep,
                map = map,
                ingredientTranslations = ingRefMap,
                legacyIngredientTranslations = legacyIngMap,
                legacyGroupTranslations = legacyGroupMap,
                timerLabelTranslations = timerLabelMap,
                targetLanguage = cleanTarget
            )
        }
        return geminiBatch.copy(stepsEn = restoredSteps)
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
        timerLabelTranslations: Map<String, String> = emptyMap(),
        targetLanguage: String = ""
    ): String {
        var result = placeholderRegex.replace(text) { m ->
            val idx = m.groupValues[1]
            val keyUpper = "__TOK_${idx}__"
            val keyLower = "__tok_${idx}__"
            val original = map[keyUpper] ?: map[keyLower] ?: m.value
            resolveRestoredToken(original, ingredientTranslations, legacyIngredientTranslations, legacyGroupTranslations, timerLabelTranslations, targetLanguage)
        }
        map.forEach { (k, v) ->
            val resolvedVal = resolveRestoredToken(v, ingredientTranslations, legacyIngredientTranslations, legacyGroupTranslations, timerLabelTranslations, targetLanguage)
            result = result.replace(k, resolvedVal, ignoreCase = true)
        }
        return result
    }

    private fun resolveRestoredToken(
        token: String,
        ingredientTranslations: Map<Int, String>,
        legacyIngredientTranslations: Map<String, String>,
        legacyGroupTranslations: Map<String, String>,
        timerLabelTranslations: Map<String, String>,
        targetLanguage: String = ""
    ): String {
        if (token.startsWith("#[") && token.endsWith("]")) {
            return if (timerLabelTranslations.isNotEmpty()) updateTimerTokenLabels(token, timerLabelTranslations) else token
        }
        if (token.startsWith("@[") || token.startsWith("@{")) {
            return updateRefTokenDisplayName(token, ingredientTranslations, legacyIngredientTranslations, legacyGroupTranslations)
        }
        if (targetLanguage.isNotBlank() && unitOrNumberRegex.matches(token)) {
            return translateProtectedQuantityToken(token, targetLanguage)
        }
        return token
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
            TagTranslationCache.getTranslationToEn(tag, sourceLang)?.let { cached ->
                if (!hasNonEnglishLetters(cached)) return cached
                AppLogger.w("Translator", "Ignoring non-English cached tag EN entry: '$tag' -> '$cached'")
            }
        } else if (sourceLang == TranslateLanguage.ENGLISH) {
            TagTranslationCache.getTranslation(tag, targetLang)?.let { return it }
        }
        val translated = runCatching {
            client.translate(tag.toSentenceCaseIfAllCaps()).await().lowercase().trim()
        }.onFailure { err ->
            AppLogger.w("Translator", "ML Kit tag translate failed for '$tag' ($sourceLang->$targetLang)", err)
        }.getOrDefault(tag.lowercase().trim())

        if (targetLang == TranslateLanguage.ENGLISH) {
            if (!hasNonEnglishLetters(translated) && translated.isNotBlank()) {
                TagTranslationCache.addTranslation(context, translated, sourceLang, tag.lowercase().trim())
            } else {
                AppLogger.w("Translator", "Tag '$tag' ($sourceLang->en) remained non-English: '$translated'")
            }
        } else if (sourceLang == TranslateLanguage.ENGLISH) {
            TagTranslationCache.addTranslation(context, tag.lowercase().trim(), targetLang, translated)
        }
        return translated
    }

    suspend fun identifyLanguage(text: String): String? {
        return try {
            val languageIdentifier = LanguageIdentification.getClient()
            val lang = languageIdentifier.identifyLanguage(text).await()
            if (lang == "und") null else lang
        } catch (e: Exception) {
            runCatching { AppLogger.w("Translator", "identifyLanguage failed for sample len=${text.length}", e) }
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

    /**
     * Переводит поисковый запрос облачного каталога на английский язык (локально,
     * без траты серверных ИИ-квот). При [useAi] = true использует клиентский ИИ
     * (прямой Gemini API или локальную нейросеть HY-MT).
     */
    suspend fun translateSearchQueryToEnglish(
        context: Context,
        query: String,
        useAi: Boolean = false
    ): SearchQueryTranslationResult = withContext(Dispatchers.Default) {
        val trimmed = query.trim()
        if (trimmed.isBlank() || !hasNonEnglishLetters(trimmed)) {
            return@withContext SearchQueryTranslationResult(
                original = trimmed,
                translated = trimmed,
                didTranslate = false,
                needsAiRetry = false
            )
        }

        val cacheKey = "${if (useAi) "ai" else "std"}:${trimmed.lowercase()}"
        searchQueryCache[cacheKey]?.let { cached ->
            if (!hasNonEnglishLetters(cached)) {
                return@withContext SearchQueryTranslationResult(
                    original = trimmed,
                    translated = cached,
                    didTranslate = true,
                    needsAiRetry = false
                )
            }
        }
        if (!useAi) {
            searchQueryCache["ai:${trimmed.lowercase()}"]?.let { cachedAi ->
                if (!hasNonEnglishLetters(cachedAi)) {
                    return@withContext SearchQueryTranslationResult(
                        original = trimmed,
                        translated = cachedAi,
                        didTranslate = true,
                        needsAiRetry = false
                    )
                }
            }
        }

        val hyDownloaded = HyTranslationModelManager.isModelDownloaded(context)

        if (useAi) {
            val hasGeminiKey = GeminiApiService.isDirectKeyConfigured(context)
            if (!hasGeminiKey && !hyDownloaded) {
                throw AiTranslationUnavailableException(
                    com.aetnox.cooking.ui.util.AppLocaleManager.tr(
                        "ИИ-переводчик недоступен: скачайте локальную ИИ-модель HY-MT или укажите ключ Gemini API в Настройках.",
                        "AI translation is unavailable: download the local HY-MT AI model or configure a Gemini API key in Settings."
                    )
                )
            }
            if (hasGeminiKey) {
                val aiQuery = runCatching {
                    GeminiApiService.translateSearchQueryToEnglish(context, trimmed)
                }.onFailure { err ->
                    AppLogger.w("Translator", "Gemini search query translate failed for '$trimmed'", err)
                }.getOrNull()
                if (!aiQuery.isNullOrBlank() && !hasNonEnglishLetters(aiQuery)) {
                    val clean = aiQuery.trim()
                    searchQueryCache["ai:${trimmed.lowercase()}"] = clean
                    AppLogger.i("Translator", "Gemini search query ok: '$trimmed' -> '$clean'")
                    return@withContext SearchQueryTranslationResult(
                        original = trimmed,
                        translated = clean,
                        didTranslate = true,
                        needsAiRetry = false
                    )
                }
            }
        }

        val mode = HyTranslationModelManager.getEngineMode(context)
        if ((useAi || mode == TranslationEngineMode.QUALITY_HY_MT) && hyDownloaded && HyMtNativeEngine.isAvailable()) {
            val modelPath = HyTranslationModelManager.getModelFile(context).absolutePath
            val prompt = "Translate this culinary recipe search query into English (1-5 keywords only, plain English, no comments):\n$trimmed\n\nTranslation:\n"
            val rawHy = runCatching {
                HyMtNativeEngine.translate(modelPath, prompt, 48)
            }.onFailure { err ->
                AppLogger.w("Translator", "HY-MT search query failed for '$trimmed'", err)
            }.getOrNull()
            val cleanHy = rawHy
                ?.lines()
                ?.firstOrNull { it.isNotBlank() }
                ?.trim()
                ?.trim('"', '\'', '.', ' ')
            if (!cleanHy.isNullOrBlank() && !hasNonEnglishLetters(cleanHy)) {
                searchQueryCache[cacheKey] = cleanHy
                AppLogger.i("Translator", "HY-MT search query ok: '$trimmed' -> '$cleanHy'")
                return@withContext SearchQueryTranslationResult(
                    original = trimmed,
                    translated = cleanHy,
                    didTranslate = true,
                    needsAiRetry = false
                )
            }
        }

        val sourceLang = if (cyrillicRegex.containsMatchIn(trimmed)) {
            TranslateLanguage.RUSSIAN
        } else {
            val detected = identifyLanguage(trimmed)
            detected?.let { TranslateLanguage.fromLanguageTag(it) }
                ?.takeIf { it != TranslateLanguage.ENGLISH }
                ?: TranslateLanguage.RUSSIAN
        }

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(sourceLang)
            .setTargetLanguage(TranslateLanguage.ENGLISH)
            .build()
        val client = Translation.getClient(options)
        val translated = try {
            client.downloadModelIfNeeded(DownloadConditions.Builder().build()).await()
            runCatching { client.translate(trimmed.toSentenceCaseIfAllCaps()).await().trim() }
                .onFailure { err -> AppLogger.w("Translator", "ML Kit search query failed for '$trimmed'", err) }
                .getOrDefault(trimmed)
        } catch (e: Exception) {
            AppLogger.w("Translator", "ML Kit downloadModelIfNeeded failed for search query '$trimmed'", e)
            trimmed
        } finally {
            client.close()
        }

        val cleanOut = translated.trim()
        val ok = cleanOut.isNotBlank() && !hasNonEnglishLetters(cleanOut)
        if (ok) {
            searchQueryCache["std:${trimmed.lowercase()}"] = cleanOut
            AppLogger.d("Translator", "ML Kit search query ok: '$trimmed' -> '$cleanOut'")
            return@withContext SearchQueryTranslationResult(
                original = trimmed,
                translated = cleanOut,
                didTranslate = true,
                needsAiRetry = false
            )
        }

        AppLogger.w("Translator", "Search query '$trimmed' remained non-English: '$cleanOut'")
        return@withContext SearchQueryTranslationResult(
            original = trimmed,
            translated = trimmed,
            didTranslate = false,
            needsAiRetry = true
        )
    }

    /**
     * Переводит все поля рецепта для предпросмотра из облака В ПАМЯТИ, не сохраняя его в локальную БД.
     * Корректно обрабатывает рецепты со смешанными языками (например EN название/теги/ингредиенты + RU шаги).
     */
    suspend fun translatePreviewRecipe(
        context: Context,
        source: RecipeWithDetails,
        targetLanguage: String,
        forceAi: Boolean = false
    ): Result<RecipeWithDetails> = runCatching {
        val cleanTarget = TranslateLanguage.fromLanguageTag(targetLanguage) ?: targetLanguage
        val sortedOriginalSteps = source.steps.sortedBy { it.stepNumber }
        val migratedSteps = sortedOriginalSteps.map { step ->
            val migrated = com.aetnox.cooking.domain.parser.StepTokenParser.migrateStepTokensToRefIds(
                step.instructionText,
                source.ingredients
            )
            if (migrated != step.instructionText) step.copy(instructionText = migrated) else step
        }
        val migratedSource = source.copy(steps = migratedSteps)

        val foreignLang = detectRecipeForeignLanguage(migratedSource, cleanTarget)
        val hasUnitToNormalize = listOf(source.recipe.yieldUnit)
            .plus(source.ingredients.flatMap { listOf(it.unit, it.selectedUnit) })
            .any { u ->
                val mapped = translateCulinaryUnit(u, cleanTarget)
                mapped != null && mapped != u.trim()
            }
        if (foreignLang == null && !hasUnitToNormalize) {
            AppLogger.d("Translator", "Preview translate skipped: all fields already in '$cleanTarget' for '${source.recipe.title}'")
            return@runCatching source
        }

        val batch = if (forceAi) {
            val hasGeminiKey = GeminiApiService.isDirectKeyConfigured(context)
            val hyDownloaded = HyTranslationModelManager.isModelDownloaded(context)
            if (!hasGeminiKey && !hyDownloaded) {
                throw AiTranslationUnavailableException(
                    com.aetnox.cooking.ui.util.AppLocaleManager.tr(
                        "ИИ-переводчик недоступен: скачайте локальную ИИ-модель HY-MT или укажите ключ Gemini API в Настройках.",
                        "AI translation is unavailable: download the local HY-MT AI model or configure a Gemini API key in Settings."
                    )
                )
            }
            if (hasGeminiKey) {
                AppLogger.i("Translator", "Preview translate via Gemini API to '$cleanTarget' for '${source.recipe.title}' (foreignLang=$foreignLang)")
                runCatching {
                    translateFullRecipeWithGemini(
                        context = context,
                        recipe = source.recipe,
                        ingredients = source.ingredients,
                        steps = migratedSteps,
                        tags = source.tags.map { it.name },
                        targetLanguage = cleanTarget
                    )
                }.getOrElse { err ->
                    AppLogger.w("Translator", "Gemini preview translate failed, hyDownloaded=$hyDownloaded", err)
                    if (hyDownloaded) {
                        translateRecipeBatch(
                            context = context,
                            recipe = source.recipe,
                            ingredients = source.ingredients,
                            steps = migratedSteps,
                            tags = source.tags.map { it.name },
                            targetLanguage = cleanTarget,
                            forceHyMt = true
                        )
                    } else {
                        throw err
                    }
                }
            } else {
                AppLogger.i("Translator", "Preview translate via HY-MT to '$cleanTarget' for '${source.recipe.title}' (foreignLang=$foreignLang)")
                translateRecipeBatch(
                    context = context,
                    recipe = source.recipe,
                    ingredients = source.ingredients,
                    steps = migratedSteps,
                    tags = source.tags.map { it.name },
                    targetLanguage = cleanTarget,
                    forceHyMt = true
                )
            }
        } else {
            AppLogger.i("Translator", "Preview translate (foreign=$foreignLang -> $cleanTarget) for '${source.recipe.title}'")
            translateRecipeBatch(
                context = context,
                recipe = source.recipe,
                ingredients = source.ingredients,
                steps = migratedSteps,
                tags = source.tags.map { it.name },
                targetLanguage = cleanTarget,
                forceHyMt = false
            )
        }

        val translatedIngredients = source.ingredients.mapIndexed { idx, ing ->
            val translatedUnit = batch.ingredientUnitsEn.getOrNull(idx)?.takeIf { it.isNotBlank() }
                ?: translateCulinaryUnit(ing.unit, cleanTarget)
                ?: ing.unit
            val rawSel = ing.selectedUnit.ifBlank { ing.unit }
            val translatedSelUnit = batch.ingredientSelectedUnitsEn.getOrNull(idx)?.takeIf { it.isNotBlank() }
                ?: translateCulinaryUnit(rawSel, cleanTarget)
                ?: translatedUnit
            ing.copy(
                name = batch.ingredientsEn.getOrNull(idx)?.takeIf { it.isNotBlank() } ?: ing.name,
                unit = translatedUnit,
                selectedUnit = translatedSelUnit,
                note = if (ing.note.isBlank()) "" else (batch.ingredientNotesEn.getOrNull(idx) ?: ing.note),
                groupName = if (ing.groupName.isBlank()) "" else (batch.ingredientGroupsEn.getOrNull(idx) ?: ing.groupName)
            )
        }
        val translatedSteps = migratedSteps.mapIndexed { idx, step ->
            step.copy(
                instructionText = batch.stepsEn.getOrNull(idx)?.takeIf { it.isNotBlank() } ?: step.instructionText
            )
        }
        val translatedTags = source.tags.mapIndexed { idx, tag ->
            TagEntity(
                id = tag.id,
                name = batch.tagsEn.getOrNull(idx)?.takeIf { it.isNotBlank() } ?: tag.name
            )
        }
        val translatedYieldUnit = batch.yieldUnitEn.ifBlank {
            translateCulinaryUnit(source.recipe.yieldUnit, cleanTarget) ?: source.recipe.yieldUnit
        }

        source.copy(
            recipe = source.recipe.copy(
                title = batch.titleEn.ifBlank { source.recipe.title },
                description = if (source.recipe.description.isBlank()) "" else batch.descriptionEn,
                yieldUnit = translatedYieldUnit,
                chefHeatingType = if (source.recipe.chefHeatingType.isBlank()) "" else batch.chefHeatingTypeEn,
                chefTemperature = if (source.recipe.chefTemperature.isBlank()) "" else batch.chefTemperatureEn,
                chefTiming = if (source.recipe.chefTiming.isBlank()) "" else batch.chefTimingEn,
                chefReadinessSign = if (source.recipe.chefReadinessSign.isBlank()) "" else batch.chefReadinessSignEn,
                notes = if (source.recipe.notes.isBlank()) "" else batch.notesEn,
                postCookNote = if (source.recipe.postCookNote.isBlank()) "" else batch.postCookNoteEn,
                rawNotes = if (source.recipe.rawNotes.isBlank()) "" else batch.rawNotesEn
            ),
            ingredients = translatedIngredients,
            steps = translatedSteps,
            tags = translatedTags
        )
    }
}
