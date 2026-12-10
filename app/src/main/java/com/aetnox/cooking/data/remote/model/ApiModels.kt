package com.aetnox.cooking.data.remote.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encodeToString
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull

// --- Системные ---

@Serializable
data class AiCostsDto(
    @SerialName("assistant") val assistant: Int = 1,
    @SerialName("parse") val parse: Int = 1,
    @SerialName("parse_photo") val parsePhoto: Int = 2,
    @SerialName("search_single_per_60") val searchSinglePer60: Int = 1,
    @SerialName("search_finish") val searchFinish: Int = 1,
    @SerialName("search_plan") val searchPlan: Int = 0
)

@Serializable
data class ConfigFeaturesDto(
    @SerialName("parse_enabled") val parseEnabled: Boolean = true,
    @SerialName("assistant_enabled") val assistantEnabled: Boolean = true,
    @SerialName("ai_search_enabled") val aiSearchEnabled: Boolean = true,
    @SerialName("feedback_enabled") val feedbackEnabled: Boolean = true,
    @SerialName("translate_enabled") val translateEnabled: Boolean = true,
    @SerialName("google_auth_enabled") val googleAuthEnabled: Boolean = false,
    @SerialName("server_publish_translate") val serverPublishTranslate: Boolean = false
)

/** Флаги модулей на обслуживании (формат сервера §2.1 доков: maintenance.modules.*). */
@Serializable
data class MaintenanceModuleFlagsDto(
    @SerialName("auth") val auth: Boolean = false,
    @SerialName("cloud_catalog") val cloudCatalog: Boolean = false,
    @SerialName("cloud_publish") val cloudPublish: Boolean = false,
    @SerialName("cloud_rating") val cloudRating: Boolean = false,
    @SerialName("ai_parse") val aiParse: Boolean = false,
    @SerialName("ai_search") val aiSearch: Boolean = false,
    @SerialName("ai_assistant") val aiAssistant: Boolean = false,
    @SerialName("translate") val translate: Boolean = false
)

/**
 * Модульная карта техработ из `GET /app/config`:
 * `{ global, message, modules: { auth, cloud_catalog, ... } }`.
 * `global = true` — сервер целиком на обслуживании; отдельный модуль —
 * только его эндпоинты отвечают 503 MAINTENANCE с полем `module`.
 */
@Serializable
data class MaintenanceModulesDto(
    @SerialName("global") val global: Boolean = false,
    @SerialName("message") val message: String? = null,
    @SerialName("modules") val modules: MaintenanceModuleFlagsDto = MaintenanceModuleFlagsDto()
)

@Serializable
data class ServerAnnouncementDto(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String,
    @SerialName("body") val body: String,
    @SerialName("type") val type: String = "info",
    @SerialName("min_app_version") val minAppVersion: Int? = null,
    @SerialName("max_app_version") val maxAppVersion: Int? = null,
    @SerialName("created_at") val createdAt: Long? = null
)

@Serializable
data class TranslationModelConfigDto(
    @SerialName("id") val id: String = "hy-mt-1.8b-2bit",
    @SerialName("version") val version: String = "1.5",
    @SerialName("download_url") val downloadUrl: String = "",
    @SerialName("size_bytes") val sizeBytes: Long = 0L,
    @SerialName("sha256") val sha256: String = "",
    @SerialName("enabled") val enabled: Boolean = true
)

@Serializable
data class AppConfigResponse(
    @SerialName("min_version_code") val minVersionCode: Int,
    @SerialName("latest_version_code") val latestVersionCode: Int,
    @SerialName("update_url") val updateUrl: String,
    @SerialName("maintenance_active") val maintenanceActive: Boolean,
    @SerialName("maintenance_message") val maintenanceMessage: String? = null,
    @SerialName("features") val features: ConfigFeaturesDto? = null,
    @SerialName("ai_costs") val aiCosts: AiCostsDto? = null,
    @SerialName("maintenance") val maintenance: MaintenanceModulesDto? = null,
    @SerialName("announcement") val announcement: ServerAnnouncementDto? = null,
    @SerialName("translation_model") val translationModel: TranslationModelConfigDto? = null
)

// --- Авторизация ---

/** Общий контракт ответа авторизации (вход через Google-аккаунт). */
@Serializable
data class AuthResponse(
    @SerialName("success") val success: Boolean,
    @SerialName("session_token") val sessionToken: String,
    @SerialName("account_id") val accountId: String,
    @SerialName("plan_level") val planLevel: Int,
    @SerialName("subscription_until") val subscriptionUntil: Long,
    @SerialName("author_slug") val authorSlug: String? = null,
    @SerialName("analytics_level") val analyticsLevel: String? = null,
    @SerialName("has_explicit_choice") val hasExplicitChoice: Boolean? = null
)

@Serializable
data class AuthGoogleRequest(
    @SerialName("id_token") val idToken: String,
    @SerialName("evict_oldest") val evictOldest: Boolean? = null
)

// --- Статус и квоты ---

@Serializable
data class UserStatusResponse(
    @SerialName("account_id") val accountId: String,
    @SerialName("plan_level") val planLevel: Int,
    @SerialName("plan_name") val planName: String,
    @SerialName("subscription_until") val subscriptionUntil: Long,
    @SerialName("subscription_active") val subscriptionActive: Boolean = false,
    @SerialName("is_quarantined") val isQuarantined: Boolean,
    @SerialName("author_slug") val authorSlug: String? = null,
    @SerialName("google_linked") val googleLinked: Boolean? = null,
    @SerialName("email") val email: String? = null,
    @SerialName("daily_resets_at") val dailyResetsAt: Long = 0L,
    @SerialName("monthly_resets_at") val monthlyResetsAt: Long = 0L,
    @SerialName("quotas") val quotas: UserQuotasDto,
    @SerialName("features") val features: UserFeaturesDto,
    @SerialName("ai_costs") val aiCosts: AiCostsDto? = null,
    @SerialName("analytics_level") val analyticsLevel: String? = null,
    @SerialName("has_explicit_choice") val hasExplicitChoice: Boolean? = null,
    @SerialName("restrictions") val restrictions: UserRestrictionsDto? = null
)

@Serializable
data class UserRestrictionsDto(
    @SerialName("publish") val publish: Boolean = false,
    @SerialName("collections") val collections: Boolean = false,
    @SerialName("rate") val rate: Boolean = false,
    @SerialName("ai") val ai: Boolean = false,
    @SerialName("feedback") val feedback: Boolean = false,
    @SerialName("slug_change") val slugChange: Boolean = false,
    @SerialName("reports") val reports: Boolean = false
)

@Serializable
data class UserQuotasDto(
    @SerialName("ai_requests") val aiRequests: MonthlyQuotaDto? = null,
    @SerialName("recipes") val recipes: QuotaDetailDto? = null,
    @SerialName("assistant_iterations") val assistantIterations: QuotaDetailDto? = null,
    @SerialName("photos") val photos: PhotoQuotaDto? = null,
    @SerialName("cloud") val cloud: CloudQuotaDto? = null
)

@Serializable
data class MonthlyQuotaDto(
    @SerialName("used_this_month") val usedThisMonth: Int = 0,
    @SerialName("monthly_limit") val monthlyLimit: Int = 0,
    @SerialName("remaining") val remaining: Int = 0
)

@Serializable
data class CloudQuotaDto(
    @SerialName("used_total") val usedTotal: Int = 0,
    @SerialName("limit") val limit: Int = 0,
    @SerialName("remaining") val remaining: Int = 0
)

@Serializable
data class PhotoQuotaDto(
    @SerialName("used_this_month") val usedThisMonth: Int = 0,
    @SerialName("monthly_limit") val monthlyLimit: Int = 0,
    @SerialName("remaining") val remaining: Int = 0
)

@Serializable
data class QuotaDetailDto(
    @SerialName("used_today") val usedToday: Int,
    @SerialName("daily_limit") val dailyLimit: Int,
    @SerialName("remaining") val remaining: Int
)

@Serializable
data class UserFeaturesDto(
    @SerialName("allow_photos") val allowPhotos: Boolean,
    @SerialName("max_agent_depth") val maxAgentDepth: Int
)

// --- Активация ключей ---

@Serializable
data class ActivateKeyRequest(
    @SerialName("key") val key: String
)

@Serializable
data class ActivateKeyResponse(
    @SerialName("success") val success: Boolean,
    @SerialName("plan_level") val planLevel: Int,
    @SerialName("subscription_until") val subscriptionUntil: Long
)

// --- Оцифровка рецепта ---

@Serializable
data class RecipeParseRequest(
    @SerialName("raw_text") val rawText: String? = null,
    @SerialName("image_base64") val imageBase64: String? = null,
    @SerialName("mime_type") val mimeType: String? = null
)

@Serializable
data class RecipeParseResponse(
    @SerialName("success") val success: Boolean,
    @SerialName("recipe") val recipe: RecipeJsonDto,
    @SerialName("remaining_today") val remainingToday: Int = 0,
    @SerialName("remaining_month") val remainingMonth: Int? = null,
    @SerialName("cost") val cost: Int? = null
)

@Serializable
data class RecipeJsonDto(
    @SerialName("title") val title: String,
    @SerialName("prepTimeMinutes") val prepTimeMinutes: Int = 0,
    @SerialName("cookTimeMinutes") val cookTimeMinutes: Int = 0,
    @SerialName("servings") val servings: Int = 1,
    @SerialName("yieldUnit") val yieldUnit: String = "порций",
    @SerialName("chefHeatingType") val chefHeatingType: String = "",
    @SerialName("chefTemperature") val chefTemperature: String = "",
    @SerialName("chefTiming") val chefTiming: String = "",
    @SerialName("chefReadinessSign") val chefReadinessSign: String = "",
    @SerialName("ingredients") val ingredients: List<IngredientDto>,
    @SerialName("steps") val steps: List<String>,
    @SerialName("tags") val tags: List<String> = emptyList(),
    @SerialName("notes") val notes: String = "",
    @SerialName("calories") val calories: Int = 0,
    @SerialName("protein") val protein: Int = 0,
    @SerialName("fat") val fat: Int = 0,
    @SerialName("carbs") val carbs: Int = 0
)

@Serializable
data class IngredientDto(
    @SerialName("name") val name: String,
    @SerialName("amount") val amount: String,
    @SerialName("unit") val unit: String,
    @SerialName("groupName") val groupName: String = "",
    @SerialName("note") val note: String = ""
)

// --- Ассистент ---

@Serializable
data class AssistantStepRequest(
    @SerialName("recipe_context") val recipeContext: String,
    @SerialName("messages") val messages: List<ChatMessageDto>,
    @SerialName("allow_recipe_updates") val allowRecipeUpdates: Boolean? = true
)

@Serializable
data class ChatMessageDto(
    @SerialName("role") val role: String, // "user" или "assistant"
    @SerialName("content") val content: String
)

@Serializable
data class AssistantStepResponse(
    @SerialName("reply_type") val replyType: String, // "text" или "tool_call"
    @SerialName("content") val content: String,
    @SerialName("remaining_iterations") val remainingIterations: Int = 0,
    @SerialName("remaining_month") val remainingMonth: Int? = null,
    @SerialName("cost") val cost: Int? = null,
    @SerialName("proposed_update") val proposedUpdate: ProposedUpdateDto? = null
)

@Serializable
data class ProposedUpdateDto(
    @SerialName("summary") val summary: String? = null,
    @SerialName("patch") val patch: ProposedUpdatePatchDto? = null
)

@Serializable
data class ProposedUpdatePatchDto(
    @SerialName("postCookNote") val postCookNote: String? = null,
    @SerialName("notes") val notes: String? = null,
    @SerialName("chefHeatingType") val chefHeatingType: String? = null,
    @SerialName("chefTemperature") val chefTemperature: String? = null,
    @SerialName("chefTiming") val chefTiming: String? = null,
    @SerialName("suggested_status") val suggestedStatus: String? = null,
    @SerialName("title") val title: String? = null,
    @SerialName("ingredient_amounts") val ingredientAmounts: List<ProposedIngredientAmountDto>? = null,
    @SerialName("change_summary") val changeSummary: String? = null
)

@Serializable
data class ProposedIngredientAmountDto(
    @SerialName("name") val name: String,
    @SerialName("new_amount") val newAmount: String
)

// --- Облачные бэкапы (Раздел 3 документации) ---

@Serializable
data class BackupIngredientDto(
    @SerialName("name") val name: String,
    @SerialName("amount") val amount: Double = 0.0,
    @SerialName("unit") val unit: String = "г",
    @SerialName("selectedUnit") val selectedUnit: String = unit,
    @SerialName("gramsPerUnit") val gramsPerUnit: Double? = null,
    @SerialName("note") val note: String = "",
    @SerialName("groupName") val groupName: String = ""
)

@Serializable
data class BackupRecipeDto(
    @SerialName("id") val id: Long? = null,
    @SerialName("title") val title: String,
    @SerialName("description") val description: String? = null,
    @SerialName("prepTimeMinutes") val prepTimeMinutes: Int = 0,
    @SerialName("cookTimeMinutes") val cookTimeMinutes: Int = 0,
    @SerialName("servingsEnabled") val servingsEnabled: Boolean = true,
    @SerialName("baseServings") val baseServings: Double = 4.0,
    @SerialName("yieldUnit") val yieldUnit: String = "порций",
    @SerialName("status") val status: String = "PLANNED",
    @SerialName("isFavorite") val isFavorite: Boolean = false,
    @SerialName("rating") val rating: Int = 0,
    @SerialName("postCookNote") val postCookNote: String = "",
    @SerialName("chefHeatingType") val chefHeatingType: String = "",
    @SerialName("chefTemperature") val chefTemperature: String = "",
    @SerialName("notes") val notes: String = "",
    @SerialName("calories") val calories: Double? = null,
    @SerialName("protein") val protein: Double? = null,
    @SerialName("fat") val fat: Double? = null,
    @SerialName("carbs") val carbs: Double? = null,
    @SerialName("cloudId") val cloudId: String? = null,
    @SerialName("cloudAccessCode") val cloudAccessCode: String? = null,
    @SerialName("createdAt") val createdAt: Long = 0L,
    @SerialName("updatedAt") val updatedAt: Long = 0L,
    @SerialName("ingredients") val ingredients: List<BackupIngredientDto> = emptyList(),
    @SerialName("steps") val steps: List<String> = emptyList(),
    @SerialName("tags") val tags: List<String> = emptyList()
)

@Serializable
data class CloudBackupUploadRequest(
    @SerialName("recipes") val recipes: List<BackupRecipeDto>
)

@Serializable
data class CloudBackupUploadResponse(
    @SerialName("success") val success: Boolean = true,
    @SerialName("stored") val stored: Int = 0,
    @SerialName("size_bytes") val sizeBytes: Long = 0L,
    @SerialName("created_at") val createdAt: Long = 0L
)

@Serializable
data class CloudBackupGetResponse(
    @SerialName("success") val success: Boolean = true,
    @SerialName("exists") val exists: Boolean = false,
    @SerialName("created_at") val createdAt: Long? = null,
    @SerialName("recipes_count") val recipesCount: Int = 0,
    @SerialName("recipes") val recipes: List<BackupRecipeDto> = emptyList()
)

// --- Облачные рецепты ---

@Serializable
data class RecipeSearchIndexDto(
    @SerialName("title_en") val titleEn: String = "",
    @SerialName("tags_en") val tagsEn: List<String> = emptyList(),
    @SerialName("ingredients_en") val ingredientsEn: List<String> = emptyList(),
    @SerialName("description_en") val descriptionEn: String = ""
)

@Serializable
data class RecipeUploadRequest(
    @SerialName("recipe_id") val recipeId: String,
    @SerialName("payload_json") val payloadJson: String,
    @SerialName("is_public") val isPublic: Boolean,
    @SerialName("description") val description: String? = null,
    @SerialName("search_index") val searchIndex: RecipeSearchIndexDto? = null
)

@Serializable
data class RecipeVisibilityRequest(
    @SerialName("recipe_id") val recipeId: String,
    @SerialName("is_public") val isPublic: Boolean
)

@Serializable
data class RecipeUploadResponse(
    @SerialName("success") val success: Boolean,
    @SerialName("recipe_id") val recipeId: String,
    @SerialName("access_code") val accessCode: String? = null
)

@Serializable
data class CloudRecipeResponse(
    @SerialName("recipe_id") val recipeId: String,
    @SerialName("title") val title: String,
    @SerialName("payload_json") val payloadJson: String,
    @SerialName("author_slug") val authorSlug: String? = null,
    @SerialName("my_rating") val myRating: Int? = null,
    @SerialName("rating_avg") val ratingAvg: Double = 0.0,
    @SerialName("rating_count") val ratingCount: Int = 0,
    @SerialName("access_code") val accessCode: String? = null
)

@Serializable
data class CloudRecipeByCodeResponse(
    @SerialName("recipe_id") val recipeId: String,
    @SerialName("title") val title: String,
    @SerialName("payload_json") val payloadJson: String,
    @SerialName("author_slug") val authorSlug: String? = null,
    @SerialName("my_rating") val myRating: Int? = null,
    @SerialName("rating_avg") val ratingAvg: Double = 0.0,
    @SerialName("rating_count") val ratingCount: Int = 0,
    @SerialName("access_code") val accessCode: String? = null
)

// --- DTO для ответов списков и поиска ---

@Serializable
data class SuccessResponse(
    @SerialName("success") val success: Boolean = true,
    @SerialName("message") val message: String? = null
)

@OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
object RecipeMetaTagsSerializer : KSerializer<List<String>?> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("RecipeMetaTags", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: List<String>?) {
        if (value == null) {
            encoder.encodeNull()
        } else {
            encoder.encodeString(Json.encodeToString(value))
        }
    }

    override fun deserialize(decoder: Decoder): List<String>? {
        val jsonDecoder = decoder as? JsonDecoder
            ?: return runCatching { decoder.decodeString().split(",").map { it.trim() } }.getOrNull()
        val element = jsonDecoder.decodeJsonElement()
        if (element is JsonNull) return null
        return when (element) {
            is JsonArray -> {
                element.mapNotNull { (it as? JsonPrimitive)?.content }
            }
            is JsonPrimitive -> {
                val str = element.content
                if (str.isBlank()) return emptyList()
                runCatching {
                    Json.decodeFromString<List<String>>(str)
                }.getOrElse {
                    str.split(",", ";").map { it.trim() }.filter { it.isNotEmpty() }
                }
            }
            else -> null
        }
    }
}

@OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
object BooleanFlexibleSerializer : KSerializer<Boolean> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("BooleanFlexible", PrimitiveKind.BOOLEAN)

    override fun deserialize(decoder: Decoder): Boolean {
        val jsonInput = decoder as? JsonDecoder ?: return runCatching { decoder.decodeBoolean() }.getOrDefault(true)
        val element = jsonInput.decodeJsonElement()
        return when {
            element is JsonPrimitive && element.isString ->
                element.content.equals("true", true) || element.content == "1"
            element is JsonPrimitive ->
                element.booleanOrNull ?: ((element.intOrNull ?: 1) == 1)
            else -> true
        }
    }

    override fun serialize(encoder: Encoder, value: Boolean) {
        encoder.encodeBoolean(value)
    }
}

@Serializable
data class RecipeMeta(
    @SerialName("recipe_id") val recipeId: String,
    @SerialName("title") val title: String,
    @Serializable(with = RecipeMetaTagsSerializer::class)
    @SerialName("tags") val tags: List<String>? = null,
    @SerialName("access_code") val accessCode: String? = null,
    @Serializable(with = BooleanFlexibleSerializer::class)
    @SerialName("is_public") val isPublic: Boolean = true,
    @SerialName("created_at") val createdAt: Long = 0L,
    @SerialName("updated_at") val updatedAt: Long = 0L,
    @SerialName("author_slug") val authorSlug: String? = null,
    @SerialName("my_rating") val myRating: Int? = null,
    @SerialName("rating_avg") val ratingAvg: Double = 0.0,
    @SerialName("rating_count") val ratingCount: Int = 0
)

@Serializable
data class RecipesListResponse(
    @SerialName("success") val success: Boolean = true,
    @SerialName("page") val page: Int = 0,
    @SerialName("has_more") val hasMore: Boolean = false,
    @SerialName("recipes") val recipes: List<RecipeMeta> = emptyList()
)

@Serializable
data class RecipeSearchResponse(
    @SerialName("success") val success: Boolean = true,
    @SerialName("page") val page: Int = 0,
    @SerialName("relaxed") val relaxed: Boolean = false,
    @SerialName("has_more") val hasMore: Boolean = false,
    @SerialName("results") val results: List<RecipeMeta> = emptyList(),
    @kotlinx.serialization.Transient val translatedQuery: String? = null,
    @kotlinx.serialization.Transient val translationNeedsAiRetry: Boolean = false
)

// --- ИИ Диалоговый поиск рецептов ---

@Serializable
data class AiSearchLocalRecipeDto(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String,
    @SerialName("tags") val tags: List<String> = emptyList(),
    @SerialName("minutes") val minutes: Int = 0,
    @SerialName("ingredients") val ingredients: String = "",
    @SerialName("status") val status: String? = null,
    @SerialName("cloudId") val cloudId: String? = null
)

@Serializable
data class AiSearchRequest(
    @SerialName("mode") val mode: String = "search",
    @SerialName("scope") val scope: String = "all",
    @SerialName("limit") val limit: Int = 10,
    @SerialName("messages") val messages: List<ChatMessageDto>,
    @SerialName("local_recipes") val localRecipes: List<AiSearchLocalRecipeDto>? = null,
    @SerialName("search_query_en") val searchQueryEn: String? = null
)

// Двухфазный протокол ИИ-поиска (v2)

@Serializable
data class AiSearchPlanRequest(
    @SerialName("mode") val mode: String = "search",
    @SerialName("scope") val scope: String = "all",
    @SerialName("messages") val messages: List<ChatMessageDto>,
    @SerialName("cloud_ids") val cloudIds: List<String>? = null,
    @SerialName("search_query_en") val searchQueryEn: String? = null
)

@Serializable
data class AiSearchPlanDto(
    @SerialName("keywords") val keywords: List<String> = emptyList(),
    @SerialName("ingredients") val ingredients: List<String> = emptyList(),
    @SerialName("min_minutes") val minMinutes: Int? = null,
    @SerialName("max_minutes") val maxMinutes: Int? = null
)

@Serializable
data class AiSearchPlanResponse(
    @SerialName("success") val success: Boolean = true,
    @SerialName("search_token") val searchToken: String = "",
    @SerialName("plan") val plan: AiSearchPlanDto = AiSearchPlanDto(),
    @SerialName("cloud_found") val cloudFound: Int = 0,
    @SerialName("expires_in") val expiresIn: Int = 600
)

@Serializable
data class AiSearchLocalMatchDto(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String,
    @SerialName("status") val status: String? = null,
    @SerialName("minutes") val minutes: Int = 0,
    @SerialName("ingredients") val ingredients: String = ""
)

@Serializable
data class AiSearchFinishRequest(
    @SerialName("search_token") val searchToken: String,
    @SerialName("messages") val messages: List<ChatMessageDto>,
    @SerialName("limit") val limit: Int = 10,
    @SerialName("local_matches") val localMatches: List<AiSearchLocalMatchDto> = emptyList()
)

@Serializable
data class AiSearchResultItemDto(
    @SerialName("source") val source: String,
    @SerialName("id") val id: String,
    @SerialName("title") val title: String,
    @SerialName("tags") val tags: List<String> = emptyList(),
    @SerialName("minutes") val minutes: Int = 0,
    @SerialName("reason") val reason: String = ""
)

@Serializable
data class SideRecommendationDto(
    @SerialName("title") val title: String,
    @SerialName("description") val description: String = "",
    @SerialName("category") val category: String = "side" // "side" | "sauce" | "drink"
)

@Serializable
data class AiSearchResponse(
    @SerialName("success") val success: Boolean = true,
    @SerialName("scope") val scope: String = "all",
    @SerialName("reply") val reply: String = "",
    @SerialName("results") val results: List<AiSearchResultItemDto> = emptyList(),
    @SerialName("side_recommendations") val sideRecommendations: List<SideRecommendationDto> = emptyList(),
    @SerialName("remaining_month") val remainingMonth: Int? = null,
    @SerialName("cost") val cost: Int? = null
)

@Serializable
data class FeedbackRequest(
    @SerialName("message") val message: String
)

// --- Ошибки бэкенда ---

@Serializable
data class ApiErrorResponse(
    // Сервер присылает текст то в "error", то в "message" (503 глобальных
    // техработ отдаёт ТОЛЬКО "message") — читаем оба поля.
    @SerialName("error") val error: String? = null,
    @SerialName("message") val message: String? = null,
    @SerialName("error_code") val errorCode: String? = null,
    @SerialName("module") val module: String? = null
)

/** Известные коды ошибок бэкенда (см. раздел 4 документации). */
object ApiErrorCodes {
    const val UNAUTHORIZED = "UNAUTHORIZED"
    const val FREE_TIER_QUARANTINE = "FREE_TIER_QUARANTINE"
    const val QUOTA_EXCEEDED = "QUOTA_EXCEEDED"
    const val CLOUD_QUOTA_EXCEEDED = "CLOUD_QUOTA_EXCEEDED"
    const val PHOTO_RESTRICTED = "PHOTO_RESTRICTED"
    const val PHOTO_QUOTA_EXCEEDED = "PHOTO_QUOTA_EXCEEDED"
    const val ASSISTANT_LOCKED = "ASSISTANT_LOCKED"
    const val ACCOUNT_BANNED = "ACCOUNT_BANNED"
    const val UPGRADE_REQUIRED = "UPGRADE_REQUIRED"
    const val MAINTENANCE = "MAINTENANCE"
    const val PLAN_DOWNGRADE_BLOCKED = "PLAN_DOWNGRADE_BLOCKED"
    const val KEY_PLAN_INVALID = "KEY_PLAN_INVALID"
    const val RATE_LIMITED = "RATE_LIMITED"
    const val INVALID_BACKUP = "INVALID_BACKUP"
    const val SESSION_NOT_FOUND = "SESSION_NOT_FOUND"
    const val SESSION_EXPIRED = "SESSION_EXPIRED"
    const val CANNOT_RATE_OWN = "CANNOT_RATE_OWN"

    // Google-авторизация
    const val GOOGLE_AUTH_NOT_CONFIGURED = "GOOGLE_AUTH_NOT_CONFIGURED"
    const val INVALID_GOOGLE_TOKEN = "INVALID_GOOGLE_TOKEN"
    const val GOOGLE_TOKEN_EXPIRED = "GOOGLE_TOKEN_EXPIRED"
    const val GOOGLE_AUDIENCE_REJECTED = "GOOGLE_AUDIENCE_REJECTED"
    const val GOOGLE_ALREADY_LINKED = "GOOGLE_ALREADY_LINKED"
    const val GOOGLE_UNAVAILABLE = "GOOGLE_UNAVAILABLE"

    // С 17.11.2026 сервер возвращает явный error_code на любой ошибке.
    // Сессии поиска выделены в отдельные коды (старые SESSION_* — фолбэк для старых серверов).
    const val SEARCH_SESSION_NOT_FOUND = "SEARCH_SESSION_NOT_FOUND"
    const val SEARCH_SESSION_EXPIRED = "SEARCH_SESSION_EXPIRED"

    // Серверный шлюз перевода (v2.1)
    const val TRANSLATE_QUOTA_EXCEEDED = "TRANSLATE_QUOTA_EXCEEDED"
    const val TRANSLATE_FAILED = "TRANSLATE_FAILED"

    // ИИ-каскад (502/500)
    const val AI_UNAVAILABLE = "AI_UNAVAILABLE"
    const val AI_OVERLOADED = "AI_OVERLOADED"
    const val AI_PARSE_FAILED = "AI_PARSE_FAILED"
    const val INVALID_RECIPE = "INVALID_RECIPE"

    // Глобальные ошибки воркера
    const val INVALID_JSON = "INVALID_JSON"
    const val ENDPOINT_NOT_FOUND = "ENDPOINT_NOT_FOUND"
    const val INTERNAL_ERROR = "INTERNAL_ERROR"
    const val VALIDATION_ERROR = "VALIDATION_ERROR"

    // Валидация полей
    const val EMPTY_REQUEST = "EMPTY_REQUEST"
    const val TEXT_TOO_LONG = "TEXT_TOO_LONG"
    const val EMPTY_FEEDBACK = "EMPTY_FEEDBACK"
    const val QUERY_TOO_SHORT = "QUERY_TOO_SHORT"

    // Ключи подписки
    const val KEY_REQUIRED = "KEY_REQUIRED"
    const val INVALID_KEY = "INVALID_KEY"
    const val KEY_ALREADY_ACTIVATED = "KEY_ALREADY_ACTIVATED"

    // Облачные рецепты
    const val RECIPE_TOO_LARGE = "RECIPE_TOO_LARGE"
    const val CLOUD_RECIPE_NOT_FOUND = "CLOUD_RECIPE_NOT_FOUND"
    const val INVALID_ACCESS_CODE = "INVALID_ACCESS_CODE"
    const val ACCESS_RESTRICTED = "ACCESS_RESTRICTED"
    const val FORBIDDEN = "FORBIDDEN"

    const val AI_SEARCH_LOCKED = "AI_SEARCH_LOCKED"
    const val FEATURE_DISABLED = "FEATURE_DISABLED"
    const val UNSUPPORTED_IMAGE = "UNSUPPORTED_IMAGE"
    const val IMAGE_TOO_LARGE = "IMAGE_TOO_LARGE"
    const val PAYLOAD_TOO_LARGE = "PAYLOAD_TOO_LARGE"

    // Бэкап
    const val BACKUP_TOO_LARGE = "BACKUP_TOO_LARGE"
}

fun RecipeJsonDto.toParsedRecipe(): com.aetnox.cooking.domain.parser.ParsedRecipe {
    val recipeEntity = com.aetnox.cooking.data.entity.RecipeEntity(
        title = title,
        prepTimeMinutes = prepTimeMinutes,
        cookTimeMinutes = cookTimeMinutes,
        servingsEnabled = true,
        baseServings = servings.toDouble().coerceAtLeast(1.0),
        yieldUnit = yieldUnit.ifBlank { "порций" },
        chefHeatingType = chefHeatingType,
        chefTemperature = chefTemperature,
        chefTiming = chefTiming,
        chefReadinessSign = chefReadinessSign,
        notes = notes,
        calories = if (calories > 0) calories.toDouble() else null,
        protein = if (protein > 0) protein.toDouble() else null,
        fat = if (fat > 0) fat.toDouble() else null,
        carbs = if (carbs > 0) carbs.toDouble() else null
    )

    val ingredientEntities = ingredients.mapIndexed { index, ing ->
        val (numAmount, extraNote) = com.aetnox.cooking.domain.parser.RecipeImportParser.parseSafeAmount(ing.amount)
        val combinedNote = listOfNotNull(
            ing.note.ifBlank { null },
            extraNote?.ifBlank { null }
        ).joinToString("; ")

        com.aetnox.cooking.data.entity.IngredientEntity(
            recipeId = 0,
            name = ing.name.ifBlank { "Ингредиент ${index + 1}" },
            amount = numAmount,
            unit = ing.unit.ifBlank { "г" },
            selectedUnit = ing.unit.ifBlank { "г" },
            note = combinedNote,
            groupName = ing.groupName,
            orderIndex = index
        )
    }

    val stepEntities = steps.mapIndexed { index, stepText ->
        com.aetnox.cooking.data.entity.StepEntity(
            recipeId = 0,
            stepNumber = index + 1,
            instructionText = stepText
        )
    }

    return com.aetnox.cooking.domain.parser.ParsedRecipe(
        recipe = recipeEntity,
        ingredients = ingredientEntities,
        steps = stepEntities,
        tags = tags
    )
}

// ─── СОЦ-СЛОЙ V4 (АВТОРЫ, ПОДБОРКИ, РЕЙТИНГ) ───

@Serializable
data class AuthorDto(
    @SerialName("slug") val slug: String,
    @SerialName("created_at") val createdAt: Long = 0,
    @SerialName("public_recipes_count") val publicRecipesCount: Int = 0,
    @SerialName("public_collections_count") val publicCollectionsCount: Int = 0,
    @SerialName("avg_recipe_rating") val avgRecipeRating: Double = 0.0
)

@Serializable
data class AuthorCatalogItemDto(
    @SerialName("author_slug") val authorSlug: String,
    @SerialName("public_recipes_count") val publicRecipesCount: Int = 0,
    @SerialName("public_collections_count") val publicCollectionsCount: Int = 0,
    @SerialName("avg_recipe_rating") val avgRecipeRating: Double = 0.0,
    @SerialName("max_recipe_rating") val maxRecipeRating: Double = 0.0,
    @SerialName("total_ratings_count") val totalRatingsCount: Int = 0
)

@Serializable
data class AuthorsResponse(
    @SerialName("success") val success: Boolean = true,
    @SerialName("page") val page: Int = 0,
    @SerialName("has_more") val hasMore: Boolean = false,
    @SerialName("authors") val authors: List<AuthorCatalogItemDto> = emptyList()
)

@Serializable
data class AuthorRecipeDto(
    @SerialName("recipe_id") val recipeId: String,
    @SerialName("title") val title: String,
    @SerialName("tags") val tags: List<String> = emptyList(),
    @SerialName("total_minutes") val totalMinutes: Int = 0,
    @SerialName("updated_at") val updatedAt: Long = 0,
    @SerialName("rating_avg") val ratingAvg: Double = 0.0,
    @SerialName("rating_count") val ratingCount: Int = 0,
    @SerialName("author_slug") val authorSlug: String? = null,
    @SerialName("my_rating") val myRating: Int? = null
)

@Serializable
data class CollectionDto(
    @SerialName("collection_id") val collectionId: String,
    @SerialName("slug") val slug: String = "",
    @SerialName("title") val title: String,
    @SerialName("description") val description: String = "",
    @SerialName("is_public") val isPublic: Boolean = true,
    @SerialName("access_code") val accessCode: String? = null,
    @SerialName("recipe_count") val recipeCount: Int = 0,
    @SerialName("updated_at") val updatedAt: Long = 0,
    @SerialName("author_slug") val authorSlug: String? = null,
    @SerialName("rating_avg") val ratingAvg: Double = 0.0
)

@Serializable
data class PublicCollectionItemDto(
    @SerialName("collection_id") val collectionId: String,
    @SerialName("slug") val slug: String = "",
    @SerialName("title") val title: String,
    @SerialName("description") val description: String = "",
    @SerialName("author_slug") val authorSlug: String? = null,
    @SerialName("recipe_count") val recipeCount: Int = 0,
    @SerialName("rating_avg") val ratingAvg: Double = 0.0,
    @SerialName("access_code") val accessCode: String? = null,
    @SerialName("updated_at") val updatedAt: Long = 0
)

@Serializable
data class PublicCollectionsResponse(
    @SerialName("success") val success: Boolean = true,
    @SerialName("page") val page: Int = 0,
    @SerialName("has_more") val hasMore: Boolean = false,
    @SerialName("collections") val collections: List<PublicCollectionItemDto> = emptyList()
)

typealias CollectionAccessResponse = CollectionDetailResponse

@Serializable
data class AuthorProfileResponse(
    @SerialName("success") val success: Boolean = true,
    @SerialName("author") val author: AuthorDto? = null,
    @SerialName("recipes") val recipes: List<AuthorRecipeDto> = emptyList(),
    @SerialName("collections") val collections: List<CollectionDto> = emptyList()
)

@Serializable
data class CollectionDetailResponse(
    @SerialName("success") val success: Boolean = true,
    @SerialName("author") val author: AuthorDto? = null,
    @SerialName("collection") val collection: CollectionDto? = null,
    @SerialName("recipes") val recipes: List<AuthorRecipeDto> = emptyList()
)

@Serializable
data class CollectionSaveRequest(
    @SerialName("collection_id") val collectionId: String? = null,
    @SerialName("title") val title: String? = null,
    @SerialName("description") val description: String? = null,
    @SerialName("slug") val slug: String? = null,
    @SerialName("is_public") val isPublic: Boolean? = null,
    @SerialName("recipes") val recipes: List<String>? = null
)

@Serializable
data class CollectionSaveResponse(
    @SerialName("success") val success: Boolean = true,
    @SerialName("collection_id") val collectionId: String,
    @SerialName("slug") val slug: String = "",
    @SerialName("access_code") val accessCode: String? = null
)

@Serializable
data class CollectionsListResponse(
    @SerialName("success") val success: Boolean = true,
    @SerialName("collections") val collections: List<CollectionDto> = emptyList()
)

@Serializable
data class RateRecipeRequest(
    @SerialName("score") val score: Int
)

@Serializable
data class RateRecipeResponse(
    @SerialName("success") val success: Boolean = true,
    @SerialName("rating_avg") val ratingAvg: Double = 0.0,
    @SerialName("rating_count") val ratingCount: Int = 0,
    @SerialName("my_rating") val myRating: Int? = null
)

@Serializable
data class DeleteAccountRequest(
    @SerialName("confirm") val confirm: Boolean = true
)

@Serializable
data class SubmitReportRequest(
    @SerialName("target_type") val targetType: String,
    @SerialName("target_id") val targetId: String? = null,
    @SerialName("reason") val reason: String,
    @SerialName("details") val details: String? = null,
    @SerialName("context") val context: kotlinx.serialization.json.JsonObject? = null
)

@Serializable
data class SubmitReportResponse(
    @SerialName("success") val success: Boolean = true,
    @SerialName("report_id") val reportId: String = ""
)

@Serializable
data class BlockAuthorRequest(
    @SerialName("author_slug") val authorSlug: String
)

@Serializable
data class BlockedAuthorDto(
    @SerialName("author_slug") val authorSlug: String? = null,
    @SerialName("created_at") val createdAt: Long = 0L
)

@Serializable
data class BlockedAuthorsResponse(
    @SerialName("blocks") val blocks: List<BlockedAuthorDto> = emptyList()
)

@Serializable
data class UpdateSlugRequest(
    @SerialName("slug") val slug: String
)

@Serializable
data class UpdateSlugResponse(
    @SerialName("success") val success: Boolean = true,
    @SerialName("author_slug") val authorSlug: String = "",
    @SerialName("changed") val changed: Boolean = false
)

// --- Аналитика и шлюз перевода (v2.1) ---

@Serializable
data class UpdateAnalyticsRequest(
    @SerialName("analytics_level") val analyticsLevel: String,
    @SerialName("has_explicit_choice") val hasExplicitChoice: Boolean = true
)

@Serializable
data class UpdateAnalyticsResponse(
    @SerialName("success") val success: Boolean = true,
    @SerialName("analytics_level") val analyticsLevel: String? = null,
    @SerialName("has_explicit_choice") val hasExplicitChoice: Boolean? = null
)

@Serializable
data class TranslatedIngredientFieldDto(
    @SerialName("name") val name: String = "",
    @SerialName("note") val note: String = "",
    @SerialName("groupName") val groupName: String = "",
    @SerialName("unit") val unit: String = "",
    @SerialName("selectedUnit") val selectedUnit: String = ""
)

@Serializable
data class RecipeTranslateFieldsDto(
    @SerialName("title") val title: String = "",
    @SerialName("description") val description: String = "",
    @SerialName("yieldUnit") val yieldUnit: String = "",
    @SerialName("ingredients") val ingredients: List<TranslatedIngredientFieldDto> = emptyList(),
    @SerialName("steps") val steps: List<String> = emptyList(),
    @SerialName("timerLabels") val timerLabels: List<String> = emptyList(),
    @SerialName("chefHeatingType") val chefHeatingType: String = "",
    @SerialName("chefTemperature") val chefTemperature: String = "",
    @SerialName("chefTiming") val chefTiming: String = "",
    @SerialName("chefReadinessSign") val chefReadinessSign: String = "",
    @SerialName("notes") val notes: String = "",
    @SerialName("postCookNote") val postCookNote: String = "",
    @SerialName("rawNotes") val rawNotes: String = "",
    @SerialName("tags") val tags: List<String> = emptyList()
)

@Serializable
data class RecipeTranslateRequest(
    @SerialName("recipe_id") val recipeId: String,
    @SerialName("target_lang") val targetLang: String,
    @SerialName("content_hash") val contentHash: String,
    @SerialName("source_lang") val sourceLang: String = "auto",
    @SerialName("translate_tags") val translateTags: Boolean = false,
    @SerialName("recipe") val recipe: RecipeTranslateFieldsDto
)

@Serializable
data class RecipeTranslateResponse(
    @SerialName("success") val success: Boolean = true,
    @SerialName("cached") val cached: Boolean = false,
    @SerialName("recipe_id") val recipeId: String? = null,
    @SerialName("target_lang") val targetLang: String? = null,
    @SerialName("source_lang") val sourceLang: String? = null,
    @SerialName("content_hash") val contentHash: String? = null,
    @SerialName("provider") val provider: String? = null,
    @SerialName("remaining_today") val remainingToday: Int? = null,
    @SerialName("translated") val translated: RecipeTranslateFieldsDto? = null,
    @SerialName("translation") val translation: RecipeTranslateFieldsDto? = null
) {
    val effectiveTranslation: RecipeTranslateFieldsDto?
        get() = translated ?: translation
}

