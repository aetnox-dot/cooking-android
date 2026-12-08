package com.aetnox.cooking.data.remote

import com.aetnox.cooking.data.remote.model.*
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

/**
 * Retrofit-контракт Cooking Backend API (см. «Документация для Android-клиента.md», раздел 6).
 * Base URL: https://cooking.aetnox.workers.dev/api/v1/
 */
interface CookingApiService {

    @GET("app/config")
    suspend fun getAppConfig(): Response<AppConfigResponse>

    @POST("auth/google")
    suspend fun authWithGoogle(
        @Body request: AuthGoogleRequest
    ): Response<AuthResponse>

    @GET("user/status")
    suspend fun getUserStatus(): Response<UserStatusResponse>

    @POST("user/activate-key")
    suspend fun activateKey(
        @Body body: ActivateKeyRequest
    ): Response<ActivateKeyResponse>

    @POST("recipe/parse")
    suspend fun parseRecipe(
        @Body request: RecipeParseRequest
    ): Response<RecipeParseResponse>

    @POST("assistant/step")
    suspend fun assistantStep(
        @Body request: AssistantStepRequest
    ): Response<AssistantStepResponse>

    @POST("recipes/upload")
    suspend fun uploadRecipe(
        @Body request: RecipeUploadRequest
    ): Response<RecipeUploadResponse>

    @POST("recipes/visibility")
    suspend fun changeRecipeVisibility(
        @Body request: RecipeVisibilityRequest
    ): Response<SuccessResponse>

    @GET("recipes/{id}")
    suspend fun getCloudRecipe(
        @Path("id") recipeId: String
    ): Response<CloudRecipeResponse>

    @GET("recipes")
    suspend fun listMyRecipes(): Response<RecipesListResponse>

    @retrofit2.http.DELETE("recipes/{recipeId}")
    suspend fun deleteCloudRecipe(
        @Path("recipeId") recipeId: String
    ): Response<SuccessResponse>

    @POST("auth/logout")
    suspend fun logout(): Response<SuccessResponse>

    @GET("recipes/public")
    suspend fun listPublicRecipes(
        @retrofit2.http.Query("page") page: Int = 0,
        @retrofit2.http.Query("limit") limit: Int = 100
    ): Response<RecipesListResponse>

    @GET("recipes/search")
    suspend fun searchCloudRecipes(
        @retrofit2.http.Query("q") query: String,
        @retrofit2.http.Query("page") page: Int = 0,
        @retrofit2.http.Query("relaxed") relaxed: Int? = null
    ): Response<RecipeSearchResponse>

    @POST("recipes/ai-search")
    suspend fun aiSearch(
        @Body request: AiSearchRequest
    ): Response<AiSearchResponse>

    @POST("recipes/ai-search/plan")
    suspend fun aiSearchPlan(
        @Body request: AiSearchPlanRequest
    ): Response<AiSearchPlanResponse>

    @POST("recipes/ai-search/finish")
    suspend fun aiSearchFinish(
        @Body request: AiSearchFinishRequest
    ): Response<AiSearchResponse>

    @POST("recipes/backup")
    suspend fun uploadCloudBackup(
        @Body request: CloudBackupUploadRequest
    ): Response<CloudBackupUploadResponse>

    @GET("recipes/backup")
    suspend fun getCloudBackup(): Response<CloudBackupGetResponse>

    @GET("recipes/access/{code}")
    suspend fun getRecipeByAccessCode(
        @Path("code") code: String
    ): Response<CloudRecipeByCodeResponse>

    @POST("feedback")
    suspend fun sendFeedback(
        @Body body: FeedbackRequest
    ): Response<SuccessResponse>

    // ─── СОЦ-СЛОЙ V4 (АВТОРЫ, ПОДБОРКИ, РЕЙТИНГ) ───

    @GET("authors")
    suspend fun getAuthors(
        @retrofit2.http.Query("page") page: Int = 0,
        @retrofit2.http.Query("limit") limit: Int = 20,
        @retrofit2.http.Query("q") query: String? = null
    ): Response<AuthorsResponse>

    @GET("collections/public")
    suspend fun getPublicCollections(
        @retrofit2.http.Query("page") page: Int = 0,
        @retrofit2.http.Query("limit") limit: Int = 20,
        @retrofit2.http.Query("q") query: String? = null
    ): Response<PublicCollectionsResponse>

    @GET("u/{slug}")
    suspend fun getAuthorProfile(
        @Path("slug") slug: String
    ): Response<AuthorProfileResponse>

    @GET("u/{slug}/c/{collectionSlug}")
    suspend fun getPublicCollection(
        @Path("slug") slug: String,
        @Path("collectionSlug") collectionSlug: String,
        @retrofit2.http.Query("code") accessCode: String? = null
    ): Response<CollectionDetailResponse>

    @GET("collections")
    suspend fun listMyCollections(): Response<CollectionsListResponse>

    @POST("collections")
    suspend fun saveCollection(
        @Body request: CollectionSaveRequest
    ): Response<CollectionSaveResponse>

    @GET("collections/{id}")
    suspend fun getCollectionDetail(
        @Path("id") collectionId: String,
        @retrofit2.http.Query("code") accessCode: String? = null
    ): Response<CollectionDetailResponse>

    @retrofit2.http.DELETE("collections/{id}")
    suspend fun deleteCollection(
        @Path("id") collectionId: String
    ): Response<SuccessResponse>

    @GET("collections/access/{code}")
    suspend fun getCollectionByAccessCode(
        @Path("code") code: String
    ): Response<CollectionDetailResponse>

    @POST("recipes/{id}/rate")
    suspend fun rateRecipe(
        @Path("id") recipeId: String,
        @Body request: RateRecipeRequest
    ): Response<RateRecipeResponse>

    @retrofit2.http.DELETE("recipes/{id}/rate")
    suspend fun removeRecipeRating(
        @Path("id") recipeId: String
    ): Response<RateRecipeResponse>

    // ─── КОМПЛАЕНС (УДАЛЕНИЕ АККАУНТА, ЭКСПОРТ, ЖАЛОБЫ, БЛОКИРОВКИ) ───

    @retrofit2.http.HTTP(method = "DELETE", path = "user/account", hasBody = true)
    suspend fun deleteAccount(
        @Body body: DeleteAccountRequest = DeleteAccountRequest(confirm = true)
    ): Response<SuccessResponse>

    @GET("user/export")
    suspend fun exportUserData(): Response<okhttp3.ResponseBody>

    @POST("reports")
    suspend fun submitReport(
        @Body body: SubmitReportRequest
    ): Response<SubmitReportResponse>

    @GET("user/blocks")
    suspend fun getBlockedAuthors(): Response<BlockedAuthorsResponse>

    @POST("user/blocks")
    suspend fun blockAuthor(
        @Body body: BlockAuthorRequest
    ): Response<SuccessResponse>

    @retrofit2.http.DELETE("user/blocks/{slug}")
    suspend fun unblockAuthor(
        @Path("slug") slug: String
    ): Response<SuccessResponse>

    @PATCH("user/slug")
    suspend fun updateAuthorSlug(
        @Body body: UpdateSlugRequest
    ): Response<UpdateSlugResponse>

    // ─── АНАЛИТИКА И СЕРВЕРНЫЙ ШЛЮЗ ПЕРЕВОДА (V2.1) ───

    @PATCH("user/analytics")
    suspend fun updateAnalyticsPreferences(
        @Body body: UpdateAnalyticsRequest
    ): Response<UpdateAnalyticsResponse>

    @POST("recipe/translate")
    suspend fun translateRecipe(
        @Body body: RecipeTranslateRequest
    ): Response<RecipeTranslateResponse>
}


