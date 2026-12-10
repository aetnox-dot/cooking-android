package com.aetnox.cooking.data.remote

import android.content.Context
import com.aetnox.cooking.data.remote.model.*
import com.aetnox.cooking.ui.util.AppLogger
import retrofit2.Response

/**
 * Типизированная ошибка бэкенда (документация, раздел 4).
 * [errorCode] — строка ERROR_CODE из ответа сервера, [httpCode] — HTTP-статус.
 */
class ApiException(
    val httpCode: Int,
    val errorCode: String?,
    message: String,
    val module: String? = null
) : Exception(message)

/**
 * Высокоуровневая обёртка над [CookingApiService]: единая обработка ошибок,
 * управление сессией и жизненный цикл запуска (документация, раздел 2).
 */
class BackendRepository(private val appContext: Context) {

    private val api: CookingApiService
        get() = BackendClient.api(appContext)

    /**
     * Локальный перехват техработ: при глобальных техработах или обслуживании
     * конкретного модуля запрос НЕ отправляется на сервер, а сразу завершается
     * ошибкой 503 MAINTENANCE с сообщением сервера (см. §2.1 документации).
     */
    private fun maintenanceGuard(module: String): ApiException? {
        val reason = com.aetnox.cooking.data.remote.AppStartupManager.maintenanceBlockReason(module) ?: return null
        return ApiException(503, ApiErrorCodes.MAINTENANCE, reason, module)
    }

    // --- Жизненный цикл запуска ---

    /** Первый вызов при старте: конфигурация приложения (min версия, техработы). */
    suspend fun getAppConfig(): Result<AppConfigResponse> = runCall {
        api.getAppConfig()
    }.onSuccess { config ->
        SessionManager.saveAppConfig(appContext, config)
    }

    /**
     * Авторизация через Google ID Token (Credential Manager → `POST /auth/google`).
     * Единственный способ входа в приложении.
     */
    suspend fun authWithGoogle(
        idToken: String,
        googleEmail: String? = null,
        evictOldest: Boolean = false
    ): Result<AuthResponse> {
        maintenanceGuard("auth")?.let { return Result.failure(it) }
        val request = AuthGoogleRequest(
            idToken = idToken,
            evictOldest = if (evictOldest) true else null
        )
        return runCall { api.authWithGoogle(request) }.onSuccess { auth ->
            SessionManager.saveSession(
                context = appContext,
                sessionToken = auth.sessionToken,
                accountId = auth.accountId,
                planLevel = auth.planLevel,
                subscriptionUntil = auth.subscriptionUntil,
                googleEmail = googleEmail,
                isGoogleAccount = true,
                authorSlug = auth.authorSlug,
                analyticsLevel = auth.analyticsLevel,
                hasExplicitChoice = auth.hasExplicitChoice
            )
            getUserStatus(forceRefresh = true)
            val snap = SessionManager.getSessionSnapshot(appContext)
            com.aetnox.cooking.domain.analytics.AnalyticsManager.onProfileInitialized(
                context = appContext,
                level = snap.analyticsLevel,
                accountId = snap.accountId.takeIf { it.isNotBlank() },
                email = snap.googleEmail,
                chefName = snap.authorSlug
            )
        }
    }

    // --- Пользователь ---

    companion object {
        @Volatile
        private var lastStatusFetchTime: Long = 0L

        @Volatile
        private var cachedUserStatus: UserStatusResponse? = null
    }

    suspend fun getUserStatus(forceRefresh: Boolean = false): Result<UserStatusResponse> {
        // Без сессии в сеть не ходим: пользователь ещё не вошёл через Google.
        if (SessionManager.getToken(appContext) == null) {
            return Result.failure(
                ApiException(
                    401,
                    ApiErrorCodes.UNAUTHORIZED,
                    com.aetnox.cooking.ui.util.AppLocaleManager.tr(
                        "Нет активной сессии — войдите через Google-аккаунт.",
                        "No active session — sign in with your Google account."
                    )
                )
            )
        }
        val now = System.currentTimeMillis()
        val cached = cachedUserStatus
        if (!forceRefresh && cached != null && (now - lastStatusFetchTime < 5000L)) {
            return Result.success(cached)
        }
        return runCall {
            api.getUserStatus()
        }.onSuccess { status ->
            cachedUserStatus = status
            lastStatusFetchTime = System.currentTimeMillis()
            SessionManager.saveUserStatus(appContext, status)
            syncPendingAnalyticsIfNeeded()
        }
    }

    suspend fun activateKey(key: String): Result<ActivateKeyResponse> {
        maintenanceGuard("auth")?.let { return Result.failure(it) }
        return runCall {
            api.activateKey(ActivateKeyRequest(key))
        }
    }

    // --- ИИ-функции ---

    /** Оцифровка рецепта из сырого текста (максимум 4000 символов по документации). */
    suspend fun parseRecipeFromText(rawText: String): Result<RecipeParseResponse> {
        maintenanceGuard("ai_parse")?.let { return Result.failure(it) }
        if (rawText.length > 4000) {
            return Result.failure(ApiException(400, null, "Текст рецепта длиннее 4000 символов"))
        }
        val result = runCall { api.parseRecipe(RecipeParseRequest(rawText = rawText)) }
        result.getOrNull()?.remainingMonth?.let { rem ->
            SessionManager.updateAiRequestsRemaining(appContext, rem)
        }
        return result
    }

    /** Оцифровка рецепта из фотографии (требует allow_photos == true в тарифе). */
    suspend fun parseRecipeFromImage(imageBase64: String, mimeType: String): Result<RecipeParseResponse> {
        maintenanceGuard("ai_parse")?.let { return Result.failure(it) }
        val result = runCall { api.parseRecipe(RecipeParseRequest(imageBase64 = imageBase64, mimeType = mimeType)) }
        result.getOrNull()?.remainingMonth?.let { rem ->
            SessionManager.updateAiRequestsRemaining(appContext, rem)
            runCatching { getUserStatus(forceRefresh = true) }
        }
        return result
    }

    /** Итерация кухонного ассистента. Ответ tool_call парсить как "TOOL: <command> | <arg>". */
    suspend fun assistantStep(
        recipeContext: String,
        messages: List<ChatMessageDto>,
        allowRecipeUpdates: Boolean = true
    ): Result<AssistantStepResponse> {
        maintenanceGuard("ai_assistant")?.let { return Result.failure(it) }
        val result = runCall { api.assistantStep(AssistantStepRequest(recipeContext, messages, allowRecipeUpdates)) }
        result.getOrNull()?.remainingMonth?.let { rem ->
            SessionManager.updateAiRequestsRemaining(appContext, rem)
        }
        return result
    }

    // --- Облачные бэкапы (Раздел 3) ---

    suspend fun uploadCloudBackup(recipes: List<BackupRecipeDto>): Result<CloudBackupUploadResponse> {
        maintenanceGuard("cloud_publish")?.let { return Result.failure(it) }
        return runCall {
            api.uploadCloudBackup(CloudBackupUploadRequest(recipes))
        }
    }

    suspend fun getCloudBackup(): Result<CloudBackupGetResponse> {
        maintenanceGuard("cloud_catalog")?.let { return Result.failure(it) }
        return runCall {
            api.getCloudBackup()
        }
    }

    // --- Облачные рецепты ---

    private data class PreparedCloudUpload(
        val payloadJson: String,
        val searchIndex: RecipeSearchIndexDto
    )

    suspend fun uploadRecipe(
        recipeId: String,
        payloadJson: String,
        isPublic: Boolean,
        description: String? = null,
        searchIndex: RecipeSearchIndexDto? = null,
        preferAiTranslation: Boolean = false
    ): Result<RecipeUploadResponse> {
        AppLogger.i("CloudUpload", "uploadRecipe start: recipeId='$recipeId', isPublic=$isPublic, rawPayloadLen=${payloadJson.length}, hasProvidedIndex=${searchIndex != null}, preferAi=$preferAiTranslation")
        maintenanceGuard("cloud_publish")?.let {
            AppLogger.w("CloudUpload", "uploadRecipe blocked by maintenance for recipeId='$recipeId': ${it.message}")
            return Result.failure(it)
        }

        val prepared = prepareCloudUpload(recipeId, payloadJson, isPublic, searchIndex, preferAiTranslation).getOrElse { err ->
            AppLogger.w("CloudUpload", "uploadRecipe aborted in prepareCloudUpload for recipeId='$recipeId': code=${(err as? ApiException)?.errorCode}, msg=${err.message}")
            return Result.failure(err)
        }

        AppLogger.d(
            "CloudUpload",
            "uploadRecipe sending POST /recipes/upload: recipeId='$recipeId', titleEn='${prepared.searchIndex.titleEn}', tagsEn=${prepared.searchIndex.tagsEn}, ingredientsCount=${prepared.searchIndex.ingredientsEn.size}, payloadBytes=${prepared.payloadJson.length}"
        )

        return runCall {
            api.uploadRecipe(
                RecipeUploadRequest(
                    recipeId = recipeId,
                    payloadJson = prepared.payloadJson,
                    isPublic = isPublic,
                    description = description?.takeIf { it.isNotBlank() }?.take(300),
                    searchIndex = prepared.searchIndex
                )
            )
        }.onSuccess { resp ->
            AppLogger.i("CloudUpload", "uploadRecipe success: recipeId='$recipeId' -> cloudId='${resp.recipeId}'")
        }.onFailure { err ->
            val apiErr = err as? ApiException
            AppLogger.e("CloudUpload", "uploadRecipe HTTP/network failure for recipeId='$recipeId': http=${apiErr?.httpCode}, code=${apiErr?.errorCode}, msg=${err.message}", err)
        }
    }

    /**
     * Переводит название, теги и названия ингредиентов рецепта на английский язык
     * перед выгрузкой в облако (подменяет их в отправляемом `payloadJson` и заполняет
     * `search_index`). При отсутствии нужного ML Kit-пакета возвращает `MLKIT_PACK_REQUIRED`,
     * а при наличии любых неанглийских букв после перевода — `ENGLISH_SEARCH_INDEX_REQUIRED`.
     */
    private suspend fun prepareCloudUpload(
        recipeId: String,
        payloadJson: String,
        isPublic: Boolean,
        providedSearchIndex: RecipeSearchIndexDto?,
        preferAiTranslation: Boolean = false
    ): Result<PreparedCloudUpload> {
        val parsed = runCatching { org.json.JSONObject(payloadJson) }.getOrElse { ex ->
            AppLogger.e("CloudUpload", "prepareCloudUpload invalid JSON for recipeId='$recipeId'", ex)
            null
        } ?: return Result.failure(ApiException(400, "INVALID_RECIPE", "Некорректный формат рецепта"))

        val title = parsed.optString("title", "").trim()
        if (title.isBlank()) {
            AppLogger.w("CloudUpload", "prepareCloudUpload blank title for recipeId='$recipeId'")
            return Result.failure(ApiException(400, "INVALID_RECIPE", "Название рецепта не может быть пустым"))
        }
        val desc = parsed.optString("description", "").trim()

        val ingredientNames = mutableListOf<String>()
        val ingredientJsonIndices = mutableListOf<Int>()
        val ingArray = parsed.optJSONArray("ingredients")
        if (ingArray != null) {
            for (i in 0 until ingArray.length()) {
                val obj = ingArray.optJSONObject(i) ?: continue
                val name = obj.optString("name", "").trim()
                if (name.isNotEmpty()) {
                    ingredientNames.add(name)
                    ingredientJsonIndices.add(i)
                }
            }
        }
        val stepsCount = parsed.optJSONArray("steps")?.length() ?: 0
        if (ingredientNames.isEmpty()) {
            AppLogger.w("CloudUpload", "prepareCloudUpload 0 ingredients for '$title' (recipeId='$recipeId')")
            return Result.failure(ApiException(400, "INVALID_RECIPE", "В рецепте должен быть хотя бы один ингредиент"))
        }
        if (stepsCount == 0 || stepsCount > 100 || ingredientNames.size > 150) {
            AppLogger.w("CloudUpload", "prepareCloudUpload schema warning for '$title' (recipeId='$recipeId'): stepsCount=$stepsCount (server requires 1..100), ingredients=${ingredientNames.size} (server requires 1..150)")
        }
        if (!Regex("^[A-Za-z0-9][A-Za-z0-9._-]{0,99}$").matches(recipeId)) {
            AppLogger.w("CloudUpload", "prepareCloudUpload recipe_id format warning for '$title': recipeId='$recipeId' (len=${recipeId.length})")
        }
        if (payloadJson.length > 200_000) {
            AppLogger.w("CloudUpload", "prepareCloudUpload payload size warning for '$title': len=${payloadJson.length} (>200KB limit)")
        }

        val tagsList = mutableListOf<String>()
        val tagsArray = parsed.optJSONArray("tags")
        if (tagsArray != null) {
            for (i in 0 until tagsArray.length()) {
                val tag = tagsArray.optString(i, "").trim()
                if (tag.isNotEmpty()) tagsList.add(tag)
            }
        }

        // Приватный режим («По коду») или включённый серверный перевод при публикации:
        // пропускаем обязательный клиентский перевод в EN и проверку на неанглийские символы
        val skipClientEnTranslation = !isPublic || AppStartupManager.startupState.value.serverPublishTranslate
        if (skipClientEnTranslation) {
            AppLogger.d("CloudUpload", "prepareCloudUpload skipping client EN translation/check for '$title' (isPublic=$isPublic)")
            val index = providedSearchIndex ?: RecipeSearchIndexDto(
                titleEn = title,
                descriptionEn = desc,
                ingredientsEn = ingredientNames,
                tagsEn = tagsList
            )
            return Result.success(
                PreparedCloudUpload(
                    payloadJson = payloadJson,
                    searchIndex = index
                )
            )
        }

        val index = if (providedSearchIndex != null) {
            AppLogger.d("CloudUpload", "prepareCloudUpload using providedSearchIndex for '$title'")
            providedSearchIndex
        } else {
            runCatching {
                com.aetnox.cooking.domain.translation.RecipeTranslator.translateCloudFieldsToEnglish(
                    context = appContext,
                    title = title,
                    description = desc,
                    ingredientNames = ingredientNames,
                    tags = tagsList,
                    forceAiFallback = preferAiTranslation
                )
            }.getOrElse { translateErr ->
                if (translateErr is com.aetnox.cooking.domain.translation.RecipeTranslator.MlKitPackRequiredException) {
                    AppLogger.w("CloudUpload", "prepareCloudUpload missing ML Kit pack for '$title': detectedLang=${translateErr.detectedLang}")
                    return Result.failure(ApiException(400, "MLKIT_PACK_REQUIRED", translateErr.message ?: "Чтобы выложить рецепт в облако, сначала скачайте языковой пакет (~30 МБ)."))
                }
                if (translateErr is com.aetnox.cooking.domain.translation.RecipeTranslator.AiTranslationUnavailableException) {
                    AppLogger.w("CloudUpload", "prepareCloudUpload AI translation unavailable for '$title': ${translateErr.message}")
                    return Result.failure(
                        ApiException(
                            400,
                            "AI_TRANSLATION_UNAVAILABLE",
                            translateErr.message ?: "ИИ-переводчик недоступен"
                        )
                    )
                }
                AppLogger.e("CloudUpload", "prepareCloudUpload translation exception for '$title' (recipeId='$recipeId')", translateErr)
                return Result.failure(
                    ApiException(
                        400,
                        "ENGLISH_SEARCH_INDEX_REQUIRED",
                        translateErr.localizedMessage
                            ?: "Не удалось перевести название, теги и ингредиенты на английский для выгрузки в облако."
                    )
                )
            }
        }

        val badTitle = com.aetnox.cooking.domain.translation.RecipeTranslator.hasNonEnglishLetters(index.titleEn)
        val badTags = tagsList.zip(index.tagsEn).filter { (_, en) ->
            com.aetnox.cooking.domain.translation.RecipeTranslator.hasNonEnglishLetters(en)
        }
        val badIngredients = ingredientNames.zip(index.ingredientsEn).filter { (_, en) ->
            com.aetnox.cooking.domain.translation.RecipeTranslator.hasNonEnglishLetters(en)
        }
        val hasNonEnglish = badTitle ||
            index.tagsEn.any { com.aetnox.cooking.domain.translation.RecipeTranslator.hasNonEnglishLetters(it) } ||
            index.ingredientsEn.any { com.aetnox.cooking.domain.translation.RecipeTranslator.hasNonEnglishLetters(it) }

        val countsMatch = index.ingredientsEn.size == ingredientNames.size &&
            index.tagsEn.size == tagsList.size

        if (index.titleEn.isBlank() || hasNonEnglish || !countsMatch) {
            AppLogger.w(
                "CloudUpload",
                "prepareCloudUpload rejected '$title' (recipeId='$recipeId'): titleBlank=${index.titleEn.isBlank()}, badTitle=$badTitle ('${index.titleEn}'), countsMatch=$countsMatch (ing=${index.ingredientsEn.size}/${ingredientNames.size}, tags=${index.tagsEn.size}/${tagsList.size}), badTags=${badTags.map { "${it.first}->${it.second}" }}, badIngredients=${badIngredients.map { "${it.first}->${it.second}" }}"
            )
            val badDetails = buildList {
                if (badTitle || index.titleEn.isBlank()) add("название «$title»")
                if (badTags.isNotEmpty()) add("теги: ${badTags.take(3).joinToString { "«${it.first}»" }}")
                if (badIngredients.isNotEmpty()) add("ингредиенты: ${badIngredients.take(3).joinToString { "«${it.first}»" }}")
            }.joinToString(", ")
            val detailMsg = if (badDetails.isNotBlank()) {
                "Локальный переводчик не смог перевести на английский: $badDetails."
            } else {
                "Чтобы выложить рецепт в облако, название, теги и ингредиенты должны содержать только английский текст."
            }
            return Result.failure(
                ApiException(
                    400,
                    "ENGLISH_SEARCH_INDEX_REQUIRED",
                    detailMsg
                )
            )
        }

        parsed.put("title", index.titleEn)
        parsed.put("tags", org.json.JSONArray(index.tagsEn))
        if (ingArray != null) {
            ingredientJsonIndices.forEachIndexed { pos, jsonIdx ->
                ingArray.optJSONObject(jsonIdx)?.put("name", index.ingredientsEn[pos])
            }
        }

        return Result.success(
            PreparedCloudUpload(
                payloadJson = parsed.toString(),
                searchIndex = index
            )
        )
    }

    suspend fun changeRecipeVisibility(
        recipeId: String,
        isPublic: Boolean
    ): Result<SuccessResponse> {
        maintenanceGuard("cloud_publish")?.let { return Result.failure(it) }
        if (isPublic && !AppStartupManager.startupState.value.serverPublishTranslate) {
            val cloudRecipe = getCloudRecipe(recipeId).getOrElse { return Result.failure(it) }
            val hasNonEnglish = hasNonEnglishCloudFields(cloudRecipe.payloadJson)
            if (hasNonEnglish) {
                val prepared = prepareCloudUpload(
                    recipeId = recipeId,
                    payloadJson = cloudRecipe.payloadJson,
                    isPublic = true,
                    providedSearchIndex = null,
                    preferAiTranslation = false
                ).getOrElse { return Result.failure(it) }
                return runCall {
                    api.uploadRecipe(
                        RecipeUploadRequest(
                            recipeId = recipeId,
                            payloadJson = prepared.payloadJson,
                            isPublic = true,
                            description = prepared.searchIndex.descriptionEn.takeIf { it.isNotBlank() }?.take(300),
                            searchIndex = prepared.searchIndex
                        )
                    )
                }.map { SuccessResponse(success = true) }
            }
        }
        return runCall {
            api.changeRecipeVisibility(RecipeVisibilityRequest(recipeId = recipeId, isPublic = isPublic))
        }
    }

    private fun hasNonEnglishCloudFields(payloadJson: String): Boolean {
        val parsed = runCatching { org.json.JSONObject(payloadJson) }.getOrNull() ?: return false
        val title = parsed.optString("title", "").trim()
        if (com.aetnox.cooking.domain.translation.RecipeTranslator.hasNonEnglishLetters(title)) return true
        val tags = parsed.optJSONArray("tags")
        if (tags != null) {
            for (i in 0 until tags.length()) {
                if (com.aetnox.cooking.domain.translation.RecipeTranslator.hasNonEnglishLetters(tags.optString(i, ""))) {
                    return true
                }
            }
        }
        val ingArray = parsed.optJSONArray("ingredients")
        if (ingArray != null) {
            for (i in 0 until ingArray.length()) {
                val name = ingArray.optJSONObject(i)?.optString("name", "") ?: ""
                if (com.aetnox.cooking.domain.translation.RecipeTranslator.hasNonEnglishLetters(name)) {
                    return true
                }
            }
        }
        return false
    }

    suspend fun getCloudRecipe(recipeId: String): Result<CloudRecipeResponse> {
        maintenanceGuard("cloud_catalog")?.let { return Result.failure(it) }
        return runCall {
            api.getCloudRecipe(recipeId)
        }
    }

    suspend fun searchCloudRecipes(
        query: String,
        page: Int = 0,
        relaxed: Boolean = false,
        forceAiTranslation: Boolean = false
    ): Result<RecipeSearchResponse> {
        maintenanceGuard("cloud_catalog")?.let { return Result.failure(it) }
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            return Result.failure(ApiException(400, null, "Поисковый запрос должен содержать минимум 2 символа"))
        }

        val translation = try {
            com.aetnox.cooking.domain.translation.RecipeTranslator.translateSearchQueryToEnglish(
                context = appContext,
                query = trimmed,
                useAi = forceAiTranslation
            )
        } catch (e: com.aetnox.cooking.domain.translation.RecipeTranslator.AiTranslationUnavailableException) {
            return Result.failure(ApiException(400, "AI_TRANSLATION_UNAVAILABLE", e.message ?: "ИИ-переводчик недоступен"))
        } catch (e: Exception) {
            AppLogger.w("CloudSearch", "Query translation error for '$trimmed'", e)
            com.aetnox.cooking.domain.translation.RecipeTranslator.SearchQueryTranslationResult(
                original = trimmed,
                translated = trimmed,
                didTranslate = false,
                needsAiRetry = com.aetnox.cooking.domain.translation.RecipeTranslator.hasNonEnglishLetters(trimmed)
            )
        }

        if (forceAiTranslation && translation.needsAiRetry) {
            return Result.failure(
                ApiException(
                    400,
                    "SEARCH_QUERY_TRANSLATION_FAILED",
                    "ИИ не смог перевести запрос «$trimmed» на английский для поиска."
                )
            )
        }

        val effectiveQuery = translation.translated
        if (translation.didTranslate) {
            AppLogger.i("CloudSearch", "Searching cloud catalog: '$trimmed' -> '$effectiveQuery' (ai=$forceAiTranslation, page=$page)")
        }

        val relaxedParam = if (relaxed) 1 else null
        return runCall { api.searchCloudRecipes(query = effectiveQuery, page = page, relaxed = relaxedParam) }
            .map { resp ->
                resp.copy(
                    translatedQuery = if (translation.didTranslate) effectiveQuery else null,
                    translationNeedsAiRetry = translation.needsAiRetry && resp.results.isEmpty()
                )
            }
    }

    /** Диалоговый ИИ-поиск рецептов (одиночный запрос). */
    suspend fun aiSearch(
        mode: String = "search",
        scope: String = "all",
        limit: Int = 10,
        messages: List<ChatMessageDto>,
        localRecipes: List<AiSearchLocalRecipeDto>? = null,
        searchQueryEn: String? = null
    ): Result<AiSearchResponse> {
        maintenanceGuard("ai_search")?.let { return Result.failure(it) }
        val request = AiSearchRequest(
            mode = mode,
            scope = scope,
            limit = limit,
            messages = messages,
            localRecipes = localRecipes,
            searchQueryEn = searchQueryEn
        )
        val result = runCall { api.aiSearch(request) }
        result.getOrNull()?.remainingMonth?.let { rem ->
            SessionManager.updateAiRequestsRemaining(appContext, rem)
        }
        return result
    }

    /** Двухфазный ИИ-поиск v2 — Шаг 1 (генерация плана поиска, квоту не списывает). */
    suspend fun aiSearchPlan(
        mode: String = "search",
        scope: String = "all",
        messages: List<ChatMessageDto>,
        cloudIds: List<String>? = null,
        searchQueryEn: String? = null
    ): Result<AiSearchPlanResponse> {
        maintenanceGuard("ai_search")?.let { return Result.failure(it) }
        return runCall {
            api.aiSearchPlan(AiSearchPlanRequest(mode = mode, scope = scope, messages = messages, cloudIds = cloudIds, searchQueryEn = searchQueryEn))
        }
    }

    /** Двухфазный ИИ-поиск v2 — Шаг 2 (финиш с локальными совпадениями, списывает квоту). */
    suspend fun aiSearchFinish(
        searchToken: String,
        messages: List<ChatMessageDto>,
        limit: Int = 10,
        localMatches: List<AiSearchLocalMatchDto> = emptyList()
    ): Result<AiSearchResponse> {
        maintenanceGuard("ai_search")?.let { return Result.failure(it) }
        val request = AiSearchFinishRequest(
            searchToken = searchToken,
            messages = messages,
            limit = limit,
            localMatches = localMatches
        )
        val result = runCall { api.aiSearchFinish(request) }
        result.getOrNull()?.remainingMonth?.let { rem ->
            SessionManager.updateAiRequestsRemaining(appContext, rem)
        }
        return result
    }

    suspend fun getRecipeByAccessCode(code: String): Result<CloudRecipeByCodeResponse> {
        maintenanceGuard("cloud_catalog")?.let { return Result.failure(it) }
        val trimmed = code.trim()
        if (trimmed.isBlank()) {
            return Result.failure(ApiException(400, null, "Код доступа не может быть пустым"))
        }
        return runCall { api.getRecipeByAccessCode(trimmed) }
    }

    suspend fun listMyRecipes(): Result<RecipesListResponse> {
        maintenanceGuard("cloud_catalog")?.let { return Result.failure(it) }
        com.aetnox.cooking.ui.util.AppLogger.d("BackendRepository", "Запрошен список моих облачных рецептов")
        return runCall { api.listMyRecipes() }
            .onSuccess { res -> com.aetnox.cooking.ui.util.AppLogger.i("BackendRepository", "Мои облачные рецепты загружены: ${res.recipes.size} шт.") }
            .onFailure { err -> com.aetnox.cooking.ui.util.AppLogger.e("BackendRepository", "Ошибка загрузки моих облачных рецептов: ${err.localizedMessage}", err) }
    }

    suspend fun listPublicRecipes(page: Int = 0, limit: Int = 100): Result<RecipesListResponse> {
        maintenanceGuard("cloud_catalog")?.let { return Result.failure(it) }
        com.aetnox.cooking.ui.util.AppLogger.d("BackendRepository", "Запрошен публичный облачный каталог (page=$page, limit=$limit)")
        return runCall { api.listPublicRecipes(page = page, limit = limit) }
            .onSuccess { res -> com.aetnox.cooking.ui.util.AppLogger.i("BackendRepository", "Публичный облачный каталог загружен: ${res.recipes.size} шт.") }
            .onFailure { err -> com.aetnox.cooking.ui.util.AppLogger.e("BackendRepository", "Ошибка загрузки публичного облачного каталога: ${err.localizedMessage}", err) }
    }

    suspend fun deleteCloudRecipe(recipeId: String): Result<SuccessResponse> {
        maintenanceGuard("cloud_publish")?.let { return Result.failure(it) }
        return runCall {
            api.deleteCloudRecipe(recipeId)
        }
    }

    // --- Выход, аккаунт и фидбек ---

    suspend fun logout(): Result<SuccessResponse> {
        // Локальную сессию сбрасываем всегда (даже при техработах модуля auth):
        // серверный токен просто протухнет сам.
        val guard = maintenanceGuard("auth")
        val result = guard?.let { Result.failure<SuccessResponse>(it) } ?: runCall { api.logout() }
        SessionManager.clear(appContext)
        com.aetnox.cooking.domain.analytics.AnalyticsManager.onLogout(appContext)
        return result
    }

    suspend fun sendFeedback(message: String): Result<SuccessResponse> {
        if (message.isBlank()) {
            return Result.failure(ApiException(400, null, "Сообщение не может быть пустым"))
        }
        return runCall { api.sendFeedback(FeedbackRequest(message)) }
    }

    suspend fun getAuthors(page: Int = 0, limit: Int = 20, query: String? = null): Result<AuthorsResponse> {
        maintenanceGuard("cloud_catalog")?.let { return Result.failure(it) }
        return runCall {
            api.getAuthors(page = page, limit = limit, query = query?.ifBlank { null })
        }
    }

    suspend fun getPublicCollections(page: Int = 0, limit: Int = 20, query: String? = null): Result<PublicCollectionsResponse> {
        maintenanceGuard("cloud_catalog")?.let { return Result.failure(it) }
        return runCall {
            api.getPublicCollections(page = page, limit = limit, query = query?.ifBlank { null })
        }
    }

    suspend fun getAuthorProfile(slug: String): Result<AuthorProfileResponse> {
        maintenanceGuard("cloud_catalog")?.let { return Result.failure(it) }
        return runCall {
            api.getAuthorProfile(slug)
        }
    }

    suspend fun getPublicCollection(slug: String, collectionSlug: String, code: String? = null): Result<CollectionDetailResponse> {
        maintenanceGuard("cloud_catalog")?.let { return Result.failure(it) }
        return runCall {
            api.getPublicCollection(slug, collectionSlug, code)
        }
    }

    suspend fun listMyCollections(): Result<CollectionsListResponse> {
        maintenanceGuard("cloud_catalog")?.let { return Result.failure(it) }
        return runCall {
            api.listMyCollections()
        }
    }

    suspend fun saveCollection(request: CollectionSaveRequest): Result<CollectionSaveResponse> {
        maintenanceGuard("cloud_publish")?.let { return Result.failure(it) }
        var finalReq = request
        if (request.isPublic == true) {
            val titleText = request.title.orEmpty()
            val descText = request.description.orEmpty()
            val checkTitle = com.aetnox.cooking.domain.translation.MlKitLanguageManager.checkUploadLanguageReady(titleText)
            val checkDesc = com.aetnox.cooking.domain.translation.MlKitLanguageManager.checkUploadLanguageReady(descText)
            if (checkTitle is com.aetnox.cooking.domain.translation.UploadLangStatus.NeedsEnModel || checkDesc is com.aetnox.cooking.domain.translation.UploadLangStatus.NeedsEnModel) {
                return Result.failure(ApiException(400, "MLKIT_PACK_REQUIRED", "Чтобы выложить подборку в облако, сначала скачайте языковой пакет (~30 МБ)."))
            }
            val sourceLang = com.aetnox.cooking.domain.translation.RecipeTranslator.identifyLanguage(titleText) ?: "ru"
            if (sourceLang != "en" && titleText.isNotBlank()) {
                val transTitle = com.aetnox.cooking.domain.translation.RecipeTranslator.translateText(titleText, sourceLang, "en")
                val transDesc = if (descText.isNotBlank()) com.aetnox.cooking.domain.translation.RecipeTranslator.translateText(descText, sourceLang, "en") else descText
                finalReq = request.copy(title = transTitle, description = transDesc)
            }
        }
        return runCall {
            api.saveCollection(finalReq)
        }
    }

    suspend fun getCollectionDetail(collectionId: String, code: String? = null): Result<CollectionDetailResponse> {
        maintenanceGuard("cloud_catalog")?.let { return Result.failure(it) }
        return runCall {
            api.getCollectionDetail(collectionId, code)
        }
    }

    suspend fun deleteCollection(collectionId: String): Result<SuccessResponse> {
        maintenanceGuard("cloud_publish")?.let { return Result.failure(it) }
        return runCall {
            api.deleteCollection(collectionId)
        }
    }

    suspend fun getCollectionByAccessCode(code: String): Result<CollectionDetailResponse> {
        maintenanceGuard("cloud_catalog")?.let { return Result.failure(it) }
        return runCall {
            api.getCollectionByAccessCode(code)
        }
    }

    suspend fun rateRecipe(recipeId: String, score: Int): Result<RateRecipeResponse> {
        maintenanceGuard("cloud_rating")?.let { return Result.failure(it) }
        return runCall {
            api.rateRecipe(recipeId, RateRecipeRequest(score = score.coerceIn(1, 5)))
        }
    }

    suspend fun removeRecipeRating(recipeId: String): Result<RateRecipeResponse> {
        maintenanceGuard("cloud_rating")?.let { return Result.failure(it) }
        return runCall {
            api.removeRecipeRating(recipeId)
        }
    }

    // --- Общая обработка ошибок ---


    private suspend fun <T> runCall(block: suspend () -> Response<T>): Result<T> =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val response = block()
                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null) {
                        Result.success(body)
                    } else {
                        Result.failure(ApiException(response.code(), null, "Пустой ответ сервера"))
                    }
                } else {
                    Result.failure(parseError(response))
                }
            } catch (e: ApiException) {
                Result.failure(e)
            } catch (e: Exception) {
                AppLogger.e("BackendRepository", "Network/IO exception: ${e.javaClass.simpleName}: ${e.localizedMessage}", e)
                Result.failure(ApiException(-1, null, formatNetworkException(e)))
            }
        }

    suspend fun deleteAccount(): Result<SuccessResponse> {
        return runCall { api.deleteAccount(DeleteAccountRequest(confirm = true)) }
            .onSuccess { SessionManager.clear(appContext) }
    }

    suspend fun exportUserData(): Result<String> {
        return try {
            val response = api.exportUserData()
            if (response.isSuccessful) {
                Result.success(response.body()?.string() ?: "{}")
            } else {
                Result.failure(parseError(response))
            }
        } catch (e: Exception) {
            Result.failure(ApiException(-1, "NETWORK_ERROR", formatNetworkException(e)))
        }
    }

    suspend fun submitReport(
        targetType: String,
        targetId: String? = null,
        reason: String,
        details: String? = null,
        context: kotlinx.serialization.json.JsonObject? = null
    ): Result<SubmitReportResponse> = runCall {
        api.submitReport(
            SubmitReportRequest(
                targetType = targetType,
                targetId = targetId?.takeIf { it.isNotBlank() }?.take(128),
                reason = reason,
                details = details?.takeIf { it.isNotBlank() }?.take(2000),
                context = context
            )
        )
    }

    suspend fun getBlockedAuthors(): Result<BlockedAuthorsResponse> = runCall { api.getBlockedAuthors() }

    suspend fun blockAuthor(authorSlug: String): Result<SuccessResponse> = runCall {
        api.blockAuthor(BlockAuthorRequest(authorSlug))
    }

    suspend fun unblockAuthor(authorSlug: String): Result<SuccessResponse> = runCall {
        api.unblockAuthor(authorSlug)
    }

    suspend fun updateAuthorSlug(newSlug: String): Result<UpdateSlugResponse> {
        maintenanceGuard("auth")?.let { return Result.failure(it) }
        val res = runCall { api.updateAuthorSlug(UpdateSlugRequest(newSlug)) }
        res.onSuccess { resp ->
            if (resp.authorSlug.isNotBlank()) {
                getUserStatus(forceRefresh = true)
                val updatedSnap = SessionManager.getSessionSnapshot(appContext)
                com.aetnox.cooking.domain.analytics.AnalyticsManager.updateUserProfile(
                    accountId = updatedSnap.accountId.takeIf { it.isNotBlank() && updatedSnap.sessionToken != null },
                    email = updatedSnap.googleEmail,
                    chefName = updatedSnap.authorSlug.ifBlank { resp.authorSlug }
                )
            }
        }
        return res
    }

    // --- Аналитика и серверный перевод (v2.1) ---

    suspend fun updateAnalyticsPreferences(
        level: com.aetnox.cooking.domain.analytics.AnalyticsLevel,
        hasExplicitChoice: Boolean = true
    ): Result<UpdateAnalyticsResponse> {
        // Сначала применяем локально, чтобы пользовательский выбор сработал мгновенно даже без сети/готовности бэкенда
        val snap = SessionManager.getSessionSnapshot(appContext)
        com.aetnox.cooking.domain.analytics.AnalyticsManager.setAnalyticsLevel(
            context = appContext,
            level = level,
            accountId = snap.accountId.takeIf { it.isNotBlank() && snap.sessionToken != null },
            email = snap.googleEmail,
            chefName = snap.authorSlug
        )

        if (SessionManager.getToken(appContext) == null) {
            SessionManager.saveAnalyticsPreferences(
                context = appContext,
                level = level,
                hasExplicitChoice = hasExplicitChoice,
                syncedWithServer = false
            )
            return Result.success(
                UpdateAnalyticsResponse(
                    success = true,
                    analyticsLevel = level.wireValue,
                    hasExplicitChoice = hasExplicitChoice
                )
            )
        }

        maintenanceGuard("auth")?.let { err ->
            SessionManager.saveAnalyticsPreferences(appContext, level, hasExplicitChoice, syncedWithServer = false)
            return Result.failure(err)
        }

        val res = runCall {
            api.updateAnalyticsPreferences(
                UpdateAnalyticsRequest(
                    analyticsLevel = level.wireValue,
                    hasExplicitChoice = hasExplicitChoice
                )
            )
        }
        res.onSuccess {
            SessionManager.saveAnalyticsPreferences(
                context = appContext,
                level = level,
                hasExplicitChoice = hasExplicitChoice,
                syncedWithServer = true
            )
        }.onFailure {
            SessionManager.saveAnalyticsPreferences(
                context = appContext,
                level = level,
                hasExplicitChoice = hasExplicitChoice,
                syncedWithServer = false
            )
        }
        return res
    }

    private suspend fun syncPendingAnalyticsIfNeeded() {
        val snap = SessionManager.getSessionSnapshot(appContext)
        if (!snap.pendingAnalyticsSync || snap.sessionToken == null) return
        val res = runCall {
            api.updateAnalyticsPreferences(
                UpdateAnalyticsRequest(
                    analyticsLevel = snap.analyticsLevel.wireValue,
                    hasExplicitChoice = snap.hasExplicitAnalyticsChoice
                )
            )
        }
        if (res.isSuccess) {
            SessionManager.saveAnalyticsPreferences(
                context = appContext,
                level = snap.analyticsLevel,
                hasExplicitChoice = snap.hasExplicitAnalyticsChoice,
                syncedWithServer = true
            )
        }
    }

    suspend fun translateRecipeViaGateway(
        request: RecipeTranslateRequest
    ): Result<RecipeTranslateResponse> {
        maintenanceGuard("translate")?.let { return Result.failure(it) }
        if (!AppStartupManager.startupState.value.translateEnabled) {
            return Result.failure(
                ApiException(
                    403,
                    "FEATURE_DISABLED",
                    com.aetnox.cooking.ui.util.AppLocaleManager.tr(
                        "Серверный перевод временно отключён.",
                        "Server translation is temporarily disabled."
                    )
                )
            )
        }
        return runCall {
            api.translateRecipe(request)
        }
    }

    private fun formatNetworkException(e: Exception): String {
        return NetworkDiagnostics.formatErrorMessage(appContext, e)
    }

    private fun parseError(response: Response<*>): ApiException {
        val rawBody = runCatching { response.errorBody()?.string() }.getOrNull()
        val parsed = rawBody?.let {
            runCatching {
                BackendClient.json.decodeFromString(ApiErrorResponse.serializer(), it)
            }.getOrNull()
        }
        val errText = parsed?.error ?: parsed?.message
        val errCode = parsed?.errorCode
        val module = parsed?.module
        val endpoint = response.raw().request.url.encodedPath
        AppLogger.w(
            "BackendRepository",
            "HTTP ${response.code()} $endpoint: code=$errCode, msg=$errText, body=${rawBody?.take(400)}"
        )

        val isExplicitMaintenance = errCode == ApiErrorCodes.MAINTENANCE ||
            (response.code() == 503 && errCode.isNullOrBlank() && (
                errText?.contains("maintenance", ignoreCase = true) == true ||
                    errText?.contains("технические", ignoreCase = true) == true
                ))

        if (isExplicitMaintenance) {
            if (!module.isNullOrBlank()) {
                com.aetnox.cooking.data.remote.AppStartupManager.reportModuleMaintenance(
                    moduleName = module,
                    context = appContext,
                    serverMessage = errText
                )
            } else {
                com.aetnox.cooking.data.remote.AppStartupManager.reportGlobalMaintenance(
                    context = appContext,
                    serverMessage = errText
                )
            }
        }

        val isEnglish = com.aetnox.cooking.ui.util.AppLocaleManager.isEnglish

        val friendlyMessage = ErrorLocalizationManager.getLocalizedErrorMessage(
            httpCode = response.code(),
            errorCode = errCode,
            serverErrorText = errText,
            endpoint = endpoint,
            isEnglish = isEnglish
        )
        return ApiException(
            httpCode = response.code(),
            errorCode = errCode,
            message = friendlyMessage,
            module = module
        )
    }
}
