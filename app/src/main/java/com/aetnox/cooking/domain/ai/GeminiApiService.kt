package com.aetnox.cooking.domain.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.aetnox.cooking.domain.net.AppOkHttp
import com.aetnox.cooking.domain.parser.AiPromptTemplates
import com.aetnox.cooking.domain.parser.ParsedRecipe
import com.aetnox.cooking.domain.parser.RecipeImportParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

@Serializable
private data class GeminiRequest(
    val contents: List<GeminiContent>,
    val generationConfig: GenerationConfig? = null
)

@Serializable
private data class GeminiContent(
    val parts: List<GeminiPart>
)

@Serializable
private data class GeminiPart(
    val text: String? = null,
    @SerialName("inline_data") val inlineData: InlineData? = null,
    val thought: Boolean? = null
)

@Serializable
private data class InlineData(
    @SerialName("mime_type") val mimeType: String,
    val data: String
)

@Serializable
private data class GenerationConfig(
    val temperature: Double? = 0.2,
    val responseMimeType: String? = "application/json",
    val maxOutputTokens: Int? = null,
    val thinkingConfig: ThinkingConfig? = null
)

@Serializable
private data class ThinkingConfig(
    val thinkingBudget: Int
)

@Serializable
private data class GeminiResponse(
    val candidates: List<Candidate>? = null,
    val error: GeminiError? = null
)

@Serializable
private data class Candidate(
    val content: GeminiContent? = null
)

@Serializable
private data class GeminiError(
    val code: Int? = null,
    val message: String? = null,
    val status: String? = null
)

object GeminiApiService {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        // Не сериализуем null-поля: строгие прокси коверкают запросы вида "responseMimeType": null
        explicitNulls = false
    }

    private fun createOkHttpClient(context: Context): okhttp3.OkHttpClient {
        // Единая фабрика: применяет экспериментальные сетевые настройки (DNS)
        return AppOkHttp.client(context)
    }

    suspend fun generateRecipe(
        context: Context,
        promptInput: String,
        imageUriStr: String? = null,
        onConnected: (() -> Unit)? = null
    ): ParsedRecipe = withContext(Dispatchers.IO) {
        if (com.aetnox.cooking.domain.net.ExperimentalSettingsManager.isAiDisabled(context)) {
            throw IllegalStateException("ИИ полностью отключен в экспериментальных настройках.")
        }
        val settings = GeminiSettingsManager.getSettings(context)
        val apiKey = settings.apiKey.ifBlank {
            throw IllegalArgumentException("API-ключ Gemini не указан! Введите его в Настройках.")
        }

        val parts = mutableListOf<GeminiPart>()

        // Add System/Instructions Prompt + User Request
        val fullSystemPrompt = "${AiPromptTemplates.AI_RECIPE_JSON_PROMPT}\n\nЗапрос пользователя:\n$promptInput"
        parts.add(GeminiPart(text = fullSystemPrompt))

        // Process image if provided
        if (!imageUriStr.isNullOrBlank()) {
            val inlineData = readImageAsInlineData(context, imageUriStr)
            if (inlineData != null) {
                parts.add(GeminiPart(inlineData = inlineData))
            }
        }

        val requestPayload = GeminiRequest(
            contents = listOf(GeminiContent(parts = parts)),
            generationConfig = GenerationConfig(temperature = 0.2, responseMimeType = "application/json")
        )

        val requestJsonStr = json.encodeToString(GeminiRequest.serializer(), requestPayload)
        val baseUrlRaw = settings.customBaseUrl.removeSuffix("/")
        val baseUrl = baseUrlRaw.toHttpUrlOrNull()
            ?: throw IllegalStateException("Некорректный URL провайдера: '$baseUrlRaw'. Исправьте его в Настройках.")
        val model = settings.model.ifBlank { GeminiSettingsManager.DEFAULT_MODEL }
        val endpointUrl = baseUrl.newBuilder()
            .addPathSegments("v1beta/models/$model:generateContent")
            .build()

        val request = Request.Builder()
            .url(endpointUrl)
            .addHeader("x-goog-api-key", apiKey)
            .post(requestJsonStr.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        val client = createOkHttpClient(context)

        // Результат самого запроса и подтвердит соединение — прогресс освобождаем сразу
        withContext(Dispatchers.Main) {
            onConnected?.invoke()
        }

        val responseText = client.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val errorMsg = try {
                    val errResp = json.decodeFromString<GeminiResponse>(bodyStr)
                    errResp.error?.message ?: "Ошибка HTTP ${response.code}: ${response.message}"
                } catch (_: Exception) {
                    "Ошибка HTTP ${response.code}: $bodyStr"
                }
                throw IllegalStateException("Ошибка Gemini API: $errorMsg")
            }
            bodyStr
        }

        val geminiResp = json.decodeFromString<GeminiResponse>(responseText)
        val candidateText = geminiResp.candidates?.firstOrNull()?.content?.parts
            ?.filter { (it.thought != true) && !it.text.isNullOrBlank() }
            ?.mapNotNull { it.text }
            ?.joinToString("")
            ?: ""
        if (candidateText.isBlank()) {
            throw IllegalStateException("Gemini вернул пустой ответ")
        }

        val cleanJson = cleanMarkdownJson(candidateText)
        RecipeImportParser.parse(cleanJson)
    }

    suspend fun testConnection(context: Context): Result<String> = withContext(Dispatchers.IO) {
        try {
            if (com.aetnox.cooking.domain.net.ExperimentalSettingsManager.isAiDisabled(context)) {
                return@withContext Result.failure(IllegalStateException("ИИ полностью отключен в экспериментальных настройках."))
            }
            val settings = GeminiSettingsManager.getSettings(context)
            val apiKey = settings.apiKey.trim()

            if (apiKey.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Не указан ваш API-ключ! Введите ваш ключ от Google AI Studio (начинается с AIzaSy...)."))
            }

            val baseUrlRaw = settings.customBaseUrl.removeSuffix("/")
            val baseUrl = baseUrlRaw.toHttpUrlOrNull()
                ?: return@withContext Result.failure(IllegalStateException("Некорректный URL провайдера: '$baseUrlRaw'. Исправьте его в Настройках."))
            val model = settings.model.ifBlank { GeminiSettingsManager.DEFAULT_MODEL }
            val endpointUrl = baseUrl.newBuilder()
                .addPathSegments("v1beta/models/$model")
                .build()

            val request = Request.Builder()
                .url(endpointUrl)
                .addHeader("x-goog-api-key", apiKey)
                .get()
                .build()

            val client = createOkHttpClient(context)

            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()

                if (!response.isSuccessful) {
                    val errorMsg = try {
                        val errResp = json.decodeFromString<GeminiResponse>(body)
                        errResp.error?.message ?: "HTTP ${response.code}"
                    } catch (e: Exception) {
                        "HTTP ${response.code}"
                    }

                    if (response.code == 400 && (errorMsg.contains("API key", ignoreCase = true) || errorMsg.contains("invalid", ignoreCase = true))) {
                        return@withContext Result.failure(IllegalStateException("Неверный API-ключ ($errorMsg). Получите ваш бесплатный ключ на aistudio.google.com"))
                    }
                    if (response.code == 403) {
                        return@withContext Result.failure(IllegalStateException("Доступ заблокирован Google (HTTP 403)."))
                    }

                    return@withContext Result.failure(IllegalStateException("❌ Ошибка: $errorMsg"))
                }

                val successMsg = "Google подтвердил доступность модели $model!"
                Result.success(successMsg)
            }
        } catch (e: Exception) {
            val errMsg = "❌ ${e.localizedMessage ?: e.javaClass.simpleName}"
            Result.failure(IllegalStateException(errMsg, e))
        }
    }

    suspend fun fetchAvailableModels(context: Context): Result<List<GeminiSettingsManager.ModelOption>> = withContext(Dispatchers.IO) {
        try {
            if (com.aetnox.cooking.domain.net.ExperimentalSettingsManager.isAiDisabled(context)) {
                return@withContext Result.failure(IllegalStateException("ИИ полностью отключен в экспериментальных настройках."))
            }
            val settings = GeminiSettingsManager.getSettings(context)
            val apiKey = settings.apiKey.ifBlank {
                return@withContext Result.failure(IllegalArgumentException("Ключ API не заполнен!"))
            }

            val baseUrlRaw = settings.customBaseUrl.removeSuffix("/")
            val baseUrl = baseUrlRaw.toHttpUrlOrNull()
                ?: return@withContext Result.failure(IllegalStateException("Некорректный URL провайдера: '$baseUrlRaw'. Исправьте его в Настройках."))
            val endpointUrl = baseUrl.newBuilder()
                .addPathSegments("v1beta/models")
                .build()

            val request = Request.Builder()
                .url(endpointUrl)
                .addHeader("x-goog-api-key", apiKey)
                .get()
                .build()

            val client = createOkHttpClient(context)

            val fetchedList = mutableListOf<GeminiSettingsManager.ModelOption>()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val errorMsg = try {
                        val errResp = json.decodeFromString<GeminiResponse>(body)
                        errResp.error?.message ?: "HTTP ${response.code}"
                    } catch (e: Exception) {
                        "HTTP ${response.code}"
                    }
                    return@withContext Result.failure(IllegalStateException(errorMsg))
                }

                try {
                    val jsonElement = json.parseToJsonElement(body)
                    val modelsArray = jsonElement.jsonObject["models"]?.jsonArray
                    if (modelsArray != null) {
                        for (item in modelsArray) {
                            val rawName = item.jsonObject["name"]?.jsonPrimitive?.content ?: continue
                            val modelId = rawName.removePrefix("models/")
                            val displayName = item.jsonObject["displayName"]?.jsonPrimitive?.content ?: modelId
                            val description = item.jsonObject["description"]?.jsonPrimitive?.content ?: "Модель провайдера"

                            if (modelId.contains("flash") || modelId.contains("pro") || modelId.contains("gemini")) {
                                fetchedList.add(
                                    GeminiSettingsManager.ModelOption(
                                        id = modelId,
                                        displayName = "🤖 $displayName",
                                        description = description
                                    )
                                )
                            }
                        }
                    }
                } catch (e: Exception) {
                    // Ignore parse inner exception
                }
            }

            if (fetchedList.isEmpty()) {
                Result.failure(IllegalStateException("Провайдер не вернул список моделей"))
            } else {
                Result.success(fetchedList)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Универсальный текстовый запрос без JSON-схемы ответа.
     * Используется ИИ-ассистентом в режиме готовки.
     */
    suspend fun generateAssistantReply(context: Context, prompt: String): String = withContext(Dispatchers.IO) {
        if (com.aetnox.cooking.domain.net.ExperimentalSettingsManager.isAiDisabled(context)) {
            throw IllegalStateException("ИИ полностью отключен в экспериментальных настройках.")
        }
        val settings = GeminiSettingsManager.getSettings(context)
        val apiKey = settings.apiKey.ifBlank {
            throw IllegalArgumentException("API-ключ Gemini не указан! Введите его в Настройках.")
        }

        val thinkingMode = com.aetnox.cooking.domain.net.ExperimentalSettingsManager
            .getSettings(context).assistantThinkingMode
        val thinkingBudget = thinkingMode.budget

        val payload = GeminiRequest(
            contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt)))),
            generationConfig = GenerationConfig(
                temperature = 0.3,
                responseMimeType = null,
                // Бюджет ответа = бюджет размышлений + место под сам текст ответа
                maxOutputTokens = thinkingBudget + 1024,
                thinkingConfig = if (thinkingBudget > 0) ThinkingConfig(thinkingBudget) else null
            )
        )

        val requestJsonStr = json.encodeToString(GeminiRequest.serializer(), payload)
        val baseUrlRaw = settings.customBaseUrl.removeSuffix("/")
        val baseUrl = baseUrlRaw.toHttpUrlOrNull()
            ?: throw IllegalStateException("Некорректный URL провайдера: '$baseUrlRaw'. Исправьте его в Настройках.")
        val model = settings.model.ifBlank { GeminiSettingsManager.DEFAULT_MODEL }
        val endpointUrl = baseUrl.newBuilder()
            .addPathSegments("v1beta/models/$model:generateContent")
            .build()

        val request = Request.Builder()
            .url(endpointUrl)
            .addHeader("x-goog-api-key", apiKey)
            .post(requestJsonStr.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        val client = createOkHttpClient(context)

        val responseText = client.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val errorMsg = try {
                    val errResp = json.decodeFromString<GeminiResponse>(bodyStr)
                    errResp.error?.message ?: "Ошибка HTTP ${response.code}: ${response.message}"
                } catch (e: Exception) {
                    "Ошибка HTTP ${response.code}: $bodyStr"
                }
                throw IllegalStateException("Ошибка ИИ: $errorMsg")
            }
            bodyStr
        }

        val geminiResp = json.decodeFromString<GeminiResponse>(responseText)
        // Thinking-модели отдают рассуждение отдельными частями (thought=true):
        // берём ответные части целиком, склеивая их, а не первую попавшуюся
        val allParts = geminiResp.candidates?.firstOrNull()?.content?.parts.orEmpty()
        val answerParts = allParts.filter { (it.thought != true) && !it.text.isNullOrBlank() }
        val textParts = answerParts.ifEmpty { allParts.filter { !it.text.isNullOrBlank() } }
            .mapNotNull { it.text }
            .joinToString("\n")
            .trim()
        if (textParts.isBlank()) {
            throw IllegalStateException("ИИ вернул пустой ответ")
        }
        textParts
    }

    fun isDirectKeyConfigured(context: Context): Boolean {
        if (com.aetnox.cooking.domain.net.ExperimentalSettingsManager.isAiDisabled(context)) return false
        return GeminiSettingsManager.getSettings(context).apiKey.isNotBlank()
    }

    /**
     * Общий прямой вызов Gemini API с произвольным prompt и опциональным JSON-режимом.
     */
    private suspend fun executePrompt(
        context: Context,
        prompt: String,
        expectJson: Boolean,
        temperature: Double = 0.15,
        maxOutputTokens: Int = 2048
    ): String = withContext(Dispatchers.IO) {
        if (com.aetnox.cooking.domain.net.ExperimentalSettingsManager.isAiDisabled(context)) {
            throw IllegalStateException("ИИ полностью отключен в экспериментальных настройках.")
        }
        val settings = GeminiSettingsManager.getSettings(context)
        val apiKey = settings.apiKey.trim().ifBlank {
            throw IllegalArgumentException("API-ключ Gemini не указан! Введите его в Настройках.")
        }

        val payload = GeminiRequest(
            contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt)))),
            generationConfig = GenerationConfig(
                temperature = temperature,
                responseMimeType = if (expectJson) "application/json" else null,
                maxOutputTokens = maxOutputTokens
            )
        )

        val requestJsonStr = json.encodeToString(GeminiRequest.serializer(), payload)
        val baseUrlRaw = settings.customBaseUrl.removeSuffix("/")
        val baseUrl = baseUrlRaw.toHttpUrlOrNull()
            ?: throw IllegalStateException("Некорректный URL провайдера: '$baseUrlRaw'. Исправьте его в Настройках.")
        val model = settings.model.ifBlank { GeminiSettingsManager.DEFAULT_MODEL }
        val endpointUrl = baseUrl.newBuilder()
            .addPathSegments("v1beta/models/$model:generateContent")
            .build()

        val request = Request.Builder()
            .url(endpointUrl)
            .addHeader("x-goog-api-key", apiKey)
            .post(requestJsonStr.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        val client = createOkHttpClient(context)
        val responseText = client.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val errorMsg = try {
                    val errResp = json.decodeFromString<GeminiResponse>(bodyStr)
                    errResp.error?.message ?: "HTTP ${response.code}: ${response.message}"
                } catch (_: Exception) {
                    "HTTP ${response.code}: $bodyStr"
                }
                throw IllegalStateException("Ошибка Gemini API: $errorMsg")
            }
            bodyStr
        }

        val geminiResp = json.decodeFromString<GeminiResponse>(responseText)
        val allParts = geminiResp.candidates?.firstOrNull()?.content?.parts.orEmpty()
        val answerParts = allParts.filter { (it.thought != true) && !it.text.isNullOrBlank() }
        val textParts = answerParts.ifEmpty { allParts.filter { !it.text.isNullOrBlank() } }
            .mapNotNull { it.text }
            .joinToString("\n")
            .trim()
        if (textParts.isBlank()) {
            throw IllegalStateException("ИИ вернул пустой ответ")
        }
        if (expectJson) cleanMarkdownJson(textParts) else textParts
    }

    /**
     * Клиентский ИИ-перевод полей рецепта (название, описание, теги, ингредиенты) на английский язык
     * перед выгрузкой в облако (используется как fallback, если локальный ML Kit не перевёл редкие слова).
     */
    suspend fun translateRecipeIndexToEnglish(
        context: Context,
        title: String,
        description: String,
        ingredientNames: List<String>,
        tags: List<String>
    ): com.aetnox.cooking.data.remote.model.RecipeSearchIndexDto {
        val inputJson = org.json.JSONObject().apply {
            put("title", title)
            put("description", description)
            put("tags", org.json.JSONArray(tags))
            put("ingredients", org.json.JSONArray(ingredientNames))
        }
        val prompt = """
            Translate the culinary recipe metadata from the JSON below into natural culinary English (ASCII Latin letters ONLY, no Cyrillic/accents/diacritics).
            For cultural dishes without an exact English equivalent (e.g., "Медовик", "Борщ", "Сырники"), use recognizable culinary English or transliteration (e.g., "Medovik honey cake" or "Medovik", "Borscht", "Syrniki", "Profiteroles").
            CRITICAL RULES:
            - Keep the EXACT same array length and order for "tags_en" (${tags.size} items) and "ingredients_en" (${ingredientNames.size} items).
            - Return ONLY valid JSON with keys: "title_en", "description_en", "tags_en", "ingredients_en".
            - Every letter in "title_en", "tags_en", and "ingredients_en" MUST be plain ASCII A-Z/a-z.

            Input JSON:
            $inputJson
        """.trimIndent()

        val rawJson = executePrompt(context, prompt, expectJson = true, temperature = 0.1, maxOutputTokens = 2048)
        val obj = org.json.JSONObject(rawJson)
        val titleEn = obj.optString("title_en", "").trim().take(200)
        val descEn = obj.optString("description_en", "").trim().take(300)
        val tagsArr = obj.optJSONArray("tags_en")
        val tagsEn = List(tags.size) { idx ->
            tagsArr?.optString(idx, "")?.trim().orEmpty().lowercase().ifBlank { tags[idx].trim() }
        }
        val ingArr = obj.optJSONArray("ingredients_en")
        val ingsEn = List(ingredientNames.size) { idx ->
            ingArr?.optString(idx, "")?.trim().orEmpty().ifBlank { ingredientNames[idx].trim() }
        }
        return com.aetnox.cooking.data.remote.model.RecipeSearchIndexDto(
            titleEn = titleEn,
            tagsEn = tagsEn,
            ingredientsEn = ingsEn,
            descriptionEn = descEn
        )
    }

    /**
     * Клиентский ИИ-перевод поискового запроса рецептов на английский для поиска по облачному каталогу.
     */
    suspend fun translateSearchQueryToEnglish(
        context: Context,
        query: String
    ): String {
        val prompt = """
            Translate this recipe search query into concise culinary English keywords (plain ASCII A-Z/a-z letters and spaces only, 1-5 words).
            For example: "профитроли" -> "profiteroles", "медовый торт" -> "honey cake", "шоколадный брауни" -> "chocolate brownie".
            Return ONLY JSON: {"query_en": "..."}

            Query: $query
        """.trimIndent()
        val rawJson = executePrompt(context, prompt, expectJson = true, temperature = 0.1, maxOutputTokens = 256)
        val obj = org.json.JSONObject(rawJson)
        return obj.optString("query_en", "").trim()
    }

    /**
     * Клиентский ИИ-перевод полного рецепта (и для облака без скачивания, и для локальных рецептов).
     */
    suspend fun translateFullRecipeFields(
        context: Context,
        title: String,
        description: String,
        yieldUnit: String = "",
        ingredients: List<String>,
        ingredientUnits: List<String> = emptyList(),
        ingredientSelectedUnits: List<String> = emptyList(),
        ingredientNotes: List<String>,
        ingredientGroups: List<String>,
        steps: List<String>,
        tags: List<String>,
        timerLabels: List<String> = emptyList(),
        chefHeatingType: String,
        chefTemperature: String,
        chefTiming: String,
        chefReadinessSign: String,
        notes: String,
        postCookNote: String = "",
        rawNotes: String = "",
        targetLanguageCode: String
    ): com.aetnox.cooking.domain.translation.TranslatedRecipeResult {
        val langName = java.util.Locale.forLanguageTag(targetLanguageCode)
            .getDisplayLanguage(java.util.Locale.ENGLISH)
            .ifBlank { targetLanguageCode }
        val inputJson = org.json.JSONObject().apply {
            put("title", title)
            put("description", description)
            put("yield_unit", yieldUnit)
            put("ingredients", org.json.JSONArray(ingredients))
            put("ingredient_units", org.json.JSONArray(ingredientUnits))
            put("ingredient_selected_units", org.json.JSONArray(ingredientSelectedUnits))
            put("ingredient_notes", org.json.JSONArray(ingredientNotes))
            put("ingredient_groups", org.json.JSONArray(ingredientGroups))
            put("steps", org.json.JSONArray(steps))
            if (timerLabels.isNotEmpty()) {
                put("timer_labels", org.json.JSONArray(timerLabels))
            }
            put("chef_heating", chefHeatingType)
            put("chef_temperature", chefTemperature)
            put("chef_timing", chefTiming)
            put("chef_readiness", chefReadinessSign)
            put("notes", notes)
            put("post_cook_note", postCookNote)
            put("raw_notes", rawNotes)
        }
        val timerLabelsRule = if (timerLabels.isNotEmpty()) {
            " timer_labels (${timerLabels.size}),"
        } else {
            ""
        }
        val timerLabelsKey = if (timerLabels.isNotEmpty()) ", timer_labels" else ""
        val prompt = """
            Translate EVERY field of this culinary recipe JSON into natural $langName (code: $targetLanguageCode).
            Note: input fields may contain mixed languages (for instance, English title/ingredients with Russian steps/notes/units) — translate ALL non-$langName text so EVERY SINGLE field in the output JSON is cleanly in $langName.
            CRITICAL RULES:
            - Translate culinary units naturally into $langName (e.g. "порций"/"servings", "г"/"g", "мл"/"ml", "ч. л."/"tsp", "ст. л."/"tbsp", "шт."/"pcs"), including measurement units inside steps!
            - Preserve ALL placeholders like __TOK_0__, __TOK_1__ verbatim and uppercase! Do NOT translate, remove, or rename __TOK_N__ placeholders.
            - Keep exact array lengths and order for ingredients (${ingredients.size}), ingredient_units (${ingredientUnits.size}), ingredient_selected_units (${ingredientSelectedUnits.size}), ingredient_notes (${ingredientNotes.size}), ingredient_groups (${ingredientGroups.size}), steps (${steps.size}),$timerLabelsRule.
            - Return ONLY valid JSON with keys: title, description, yield_unit, ingredients, ingredient_units, ingredient_selected_units, ingredient_notes, ingredient_groups, steps$timerLabelsKey, chef_heating, chef_temperature, chef_timing, chef_readiness, notes, post_cook_note, raw_notes.

            Input JSON:
            $inputJson
        """.trimIndent()

        val rawJson = executePrompt(context, prompt, expectJson = true, temperature = 0.2, maxOutputTokens = 4096)
        val obj = org.json.JSONObject(rawJson)

        fun readList(key: String, fallback: List<String>): List<String> {
            val arr = obj.optJSONArray(key) ?: return fallback
            return List(fallback.size) { idx ->
                arr.optString(idx, fallback[idx]).ifBlank { fallback[idx] }
            }
        }

        return com.aetnox.cooking.domain.translation.TranslatedRecipeResult(
            titleEn = obj.optString("title", title).ifBlank { title },
            descriptionEn = if (description.isBlank()) "" else obj.optString("description", description),
            ingredientsEn = readList("ingredients", ingredients),
            stepsEn = readList("steps", steps),
            tagsEn = tags,
            ingredientNotesEn = readList("ingredient_notes", ingredientNotes),
            ingredientGroupsEn = readList("ingredient_groups", ingredientGroups),
            chefHeatingTypeEn = if (chefHeatingType.isBlank()) "" else obj.optString("chef_heating", chefHeatingType),
            chefTemperatureEn = if (chefTemperature.isBlank()) "" else obj.optString("chef_temperature", chefTemperature),
            chefTimingEn = if (chefTiming.isBlank()) "" else obj.optString("chef_timing", chefTiming),
            chefReadinessSignEn = if (chefReadinessSign.isBlank()) "" else obj.optString("chef_readiness", chefReadinessSign),
            notesEn = if (notes.isBlank()) "" else obj.optString("notes", notes),
            postCookNoteEn = if (postCookNote.isBlank()) "" else obj.optString("post_cook_note", postCookNote),
            yieldUnitEn = if (yieldUnit.isBlank()) "" else obj.optString("yield_unit", yieldUnit).ifBlank { yieldUnit },
            ingredientUnitsEn = readList("ingredient_units", ingredientUnits),
            ingredientSelectedUnitsEn = readList("ingredient_selected_units", ingredientSelectedUnits),
            rawNotesEn = if (rawNotes.isBlank()) "" else obj.optString("raw_notes", rawNotes),
            timerLabelsEn = if (timerLabels.isEmpty()) emptyList() else readList("timer_labels", timerLabels)
        )
    }

    private fun cleanMarkdownJson(raw: String): String {
        var clean = raw.trim()
        if (clean.startsWith("```json")) {
            clean = clean.removePrefix("```json")
        } else if (clean.startsWith("```")) {
            clean = clean.removePrefix("```")
        }
        if (clean.endsWith("```")) {
            clean = clean.removeSuffix("```")
        }
        return clean.trim()
    }

    fun readImageBase64(context: Context, uriStr: String): Pair<String, String>? {
        val inline = readImageAsInlineData(context, uriStr) ?: return null
        return Pair(inline.data, inline.mimeType)
    }

    private fun readImageAsInlineData(context: Context, uriStr: String): InlineData? {
        return try {
            val uri = Uri.parse(uriStr)
            val mimeType = context.contentResolver.getType(uri) ?: "image/jpeg"

            // Сначала читаем только размеры, чтобы не грузить многофотопиксельный
            // снимок в память целиком (риск OOM)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val maxDimension = 1600
            var sampleSize = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sampleSize * 2) >= maxDimension) {
                sampleSize *= 2
            }

            val bitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sampleSize })
            } ?: return null

            val outputMime = if (mimeType == "image/png") "image/png" else "image/jpeg"
            val output = java.io.ByteArrayOutputStream()
            bitmap.compress(
                if (outputMime == "image/png") Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG,
                85,
                output
            )
            bitmap.recycle()

            InlineData(
                mimeType = outputMime,
                data = Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
            )
        } catch (_: Exception) {
            null
        }
    }
}
