package com.aetnox.cooking.data.remote

import android.content.Context
import com.aetnox.cooking.data.remote.model.*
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
                authorSlug = auth.authorSlug
            )
            getUserStatus(forceRefresh = true)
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
        if (!forceRefresh && (cachedUserStatus != null) && (now - lastStatusFetchTime < 5000L)) {
            return Result.success(cachedUserStatus!!)
        }
        return runCall {
            api.getUserStatus()
        }.onSuccess { status ->
            cachedUserStatus = status
            lastStatusFetchTime = System.currentTimeMillis()
            SessionManager.saveUserStatus(appContext, status)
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
        searchIndex: RecipeSearchIndexDto? = null
    ): Result<RecipeUploadResponse> {
        maintenanceGuard("cloud_publish")?.let { return Result.failure(it) }

        val prepared = prepareCloudUpload(payloadJson, searchIndex).getOrElse { err ->
            return Result.failure(err)
        }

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
        }
    }

    /**
     * Переводит название, теги и названия ингредиентов рецепта на английский язык
     * перед выгрузкой в облако (подменяет их в отправляемом `payloadJson` и заполняет
     * `search_index`). При отсутствии нужного ML Kit-пакета возвращает `MLKIT_PACK_REQUIRED`,
     * а при наличии любых неанглийских букв после перевода — `ENGLISH_SEARCH_INDEX_REQUIRED`.
     */
    private suspend fun prepareCloudUpload(
        payloadJson: String,
        providedSearchIndex: RecipeSearchIndexDto?
    ): Result<PreparedCloudUpload> {
        val parsed = runCatching { org.json.JSONObject(payloadJson) }.getOrNull()
            ?: return Result.failure(ApiException(400, "INVALID_RECIPE", "Некорректный формат рецепта"))

        val title = parsed.optString("title", "").trim()
        if (title.isBlank()) {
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
        if (ingredientNames.isEmpty()) {
            return Result.failure(ApiException(400, "INVALID_RECIPE", "В рецепте должен быть хотя бы один ингредиент"))
        }

        val tagsList = mutableListOf<String>()
        val tagsArray = parsed.optJSONArray("tags")
        if (tagsArray != null) {
            for (i in 0 until tagsArray.length()) {
                val tag = tagsArray.optString(i, "").trim()
                if (tag.isNotEmpty()) tagsList.add(tag)
            }
        }

        val index = if (providedSearchIndex != null) {
            providedSearchIndex
        } else {
            val langCheck = com.aetnox.cooking.domain.translation.MlKitLanguageManager.checkRecipeUploadLanguageReady(
                context = appContext,
                title = title,
                tags = tagsList,
                ingredientNames = ingredientNames
            )
            if (langCheck is com.aetnox.cooking.domain.translation.UploadLangStatus.NeedsEnModel) {
                return Result.failure(ApiException(400, "MLKIT_PACK_REQUIRED", "Чтобы выложить рецепт в облако, сначала скачайте языковой пакет (~30 МБ)."))
            }

            runCatching {
                com.aetnox.cooking.domain.translation.RecipeTranslator.translateCloudFieldsToEnglish(
                    context = appContext,
                    title = title,
                    description = desc,
                    ingredientNames = ingredientNames,
                    tags = tagsList
                )
            }.getOrElse {
                return Result.failure(
                    ApiException(
                        400,
                        "ENGLISH_SEARCH_INDEX_REQUIRED",
                        "Не удалось перевести название, теги и ингредиенты на английский для выгрузки в облако. Проверьте языковой пакет или модель перевода."
                    )
                )
            }
        }

        val hasNonEnglish = com.aetnox.cooking.domain.translation.RecipeTranslator.hasNonEnglishLetters(index.titleEn) ||
            index.tagsEn.any { com.aetnox.cooking.domain.translation.RecipeTranslator.hasNonEnglishLetters(it) } ||
            index.ingredientsEn.any { com.aetnox.cooking.domain.translation.RecipeTranslator.hasNonEnglishLetters(it) }

        val countsMatch = index.ingredientsEn.size == ingredientNames.size &&
            index.tagsEn.size == tagsList.size

        if (index.titleEn.isBlank() || hasNonEnglish || !countsMatch) {
            return Result.failure(
                ApiException(
                    400,
                    "ENGLISH_SEARCH_INDEX_REQUIRED",
                    "Чтобы выложить рецепт в облако, название, теги и ингредиенты должны содержать только английский текст (проверьте языковой пакет или модель перевода)."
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
        return runCall {
            api.changeRecipeVisibility(RecipeVisibilityRequest(recipeId = recipeId, isPublic = isPublic))
        }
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
        relaxed: Boolean = false
    ): Result<RecipeSearchResponse> {
        maintenanceGuard("cloud_catalog")?.let { return Result.failure(it) }
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            return Result.failure(ApiException(400, null, "Поисковый запрос должен содержать минимум 2 символа"))
        }
        val relaxedParam = if (relaxed) 1 else null
        return runCall { api.searchCloudRecipes(query = trimmed, page = page, relaxed = relaxedParam) }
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
                Result.failure(ApiException(-1, null, formatNetworkException(e)))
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
        val endpoint = response.raw().request.url.encodedPath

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
