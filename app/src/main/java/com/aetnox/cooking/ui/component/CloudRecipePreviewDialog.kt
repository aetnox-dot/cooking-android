package com.aetnox.cooking.ui.component

import android.widget.Toast
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.aetnox.cooking.data.entity.RecipeEntity
import com.aetnox.cooking.data.local.AppSettingsManager
import com.aetnox.cooking.data.relation.RecipeWithDetails
import com.aetnox.cooking.data.remote.ApiException
import com.aetnox.cooking.data.remote.SessionManager
import com.aetnox.cooking.data.remote.UserSessionData
import com.aetnox.cooking.data.remote.model.CloudRecipeResponse
import com.aetnox.cooking.data.repository.RecipeRepository
import com.aetnox.cooking.domain.exporter.RecipeExporter
import com.aetnox.cooking.domain.parser.StepTokenParser
import com.aetnox.cooking.domain.translation.RecipeTranslator
import com.aetnox.cooking.domain.util.CookinDeepLinkParser
import com.aetnox.cooking.ui.theme.Button
import com.aetnox.cooking.ui.theme.CookinLoadingIndicator
import com.aetnox.cooking.ui.theme.Dialog
import com.aetnox.cooking.ui.theme.IconButton
import com.aetnox.cooking.ui.theme.LocalCookinWindowLayout
import com.aetnox.cooking.ui.theme.NdTokens
import com.aetnox.cooking.ui.theme.TextButton
import com.aetnox.cooking.ui.theme.cookinCollapseOut
import com.aetnox.cooking.ui.theme.cookinExpandIn
import com.aetnox.cooking.ui.theme.expressivePress
import com.aetnox.cooking.ui.theme.isNothingTheme
import com.aetnox.cooking.ui.util.AppLocaleManager
import com.aetnox.cooking.ui.util.AppLogger
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CloudRecipePreviewDialog(
    recipeId: String,
    repository: RecipeRepository,
    onDismiss: () -> Unit,
    onOpenLocalRecipe: (Long) -> Unit = {},
    onNavigateToAuthor: (String) -> Unit = {},
    onGoogleSignInRequest: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val windowLayout = LocalCookinWindowLayout.current
    val isNothing = isNothingTheme
    val userSession by SessionManager.getSessionFlow(context).collectAsState(initial = UserSessionData())
    val appSettings by AppSettingsManager.getSettingsFlow(context).collectAsState(initial = null)

    var isLoading by remember { mutableStateOf(true) }
    var cloudData by remember { mutableStateOf<CloudRecipeResponse?>(null) }
    var parsedRecipe by remember { mutableStateOf<RecipeWithDetails?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSavingToLibrary by remember { mutableStateOf(false) }
    var localMatchId by remember { mutableStateOf<Long?>(null) }
    var showShareDialog by remember { mutableStateOf(false) }

    var translatedRecipe by remember { mutableStateOf<RecipeWithDetails?>(null) }
    var showTranslated by remember { mutableStateOf(false) }
    var isTranslatingPreview by remember { mutableStateOf(false) }
    var translatedByAi by remember { mutableStateOf(false) }
    var previewTranslateError by remember { mutableStateOf<String?>(null) }
    var showReportDialog by remember { mutableStateOf(false) }

    val targetPreviewLang = remember(appSettings?.readingLanguage, AppLocaleManager.isEnglish) {
        val raw = appSettings?.readingLanguage.orEmpty()
        if (raw.isBlank() || raw == "system") {
            Locale.getDefault().language.ifBlank { if (AppLocaleManager.isEnglish) "en" else "ru" }
        } else {
            raw
        }
    }
    var needsPreviewTranslation by remember { mutableStateOf(false) }
    LaunchedEffect(parsedRecipe, targetPreviewLang) {
        val src = parsedRecipe
        needsPreviewTranslation = if (src == null) {
            false
        } else {
            RecipeTranslator.detectRecipeForeignLanguage(src, targetPreviewLang) != null
        }
    }

    fun runPreviewTranslation(forceAi: Boolean) {
        val src = parsedRecipe ?: return
        scope.launch {
            isTranslatingPreview = true
            previewTranslateError = null
            AppLogger.i("CloudPreview", "Translating preview recipe '${src.recipe.title}' to '$targetPreviewLang' (forceAi=$forceAi)")
            val res = RecipeTranslator.translatePreviewRecipe(
                context = context.applicationContext,
                source = src,
                targetLanguage = targetPreviewLang,
                forceAi = forceAi
            )
            res.onSuccess { translated ->
                com.aetnox.cooking.domain.analytics.AnalyticsManager.trackTranslation(
                    targetLang = targetPreviewLang,
                    provider = if (forceAi) "ai_preview" else "gateway_or_cache",
                    cached = false,
                    contextScreen = "cloud_preview"
                )
                if (translated == src) {
                    Toast.makeText(
                        context,
                        AppLocaleManager.tr("Рецепт уже на выбранном языке", "Recipe is already in the selected language"),
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    translatedRecipe = translated
                    showTranslated = true
                    translatedByAi = forceAi
                }
            }.onFailure { err ->
                com.aetnox.cooking.domain.analytics.AnalyticsManager.trackNonFatalError("cloud_preview", err, "translatePreview")
                AppLogger.e("CloudPreview", "Preview translate failed (forceAi=$forceAi)", err)
                previewTranslateError = err.localizedMessage
                    ?: AppLocaleManager.tr("Не удалось перевести рецепт", "Failed to translate recipe")
            }
            isTranslatingPreview = false
        }
    }

    var currentRatingAvg by remember { mutableDoubleStateOf(0.0) }
    var currentRatingCount by remember { mutableIntStateOf(0) }
    var currentMyRating by remember { mutableStateOf<Int?>(null) }

    val ratingsCache by repository.cloudRatings.collectAsState()

    LaunchedEffect(recipeId) {
        isLoading = true
        errorMessage = null
        translatedRecipe = null
        showTranslated = false
        translatedByAi = false
        previewTranslateError = null

        val localInitial = repository.getRecipeByAnyId(recipeId)
        if (localInitial != null) {
            localMatchId = localInitial.recipe.id
        }

        val cleanInput = recipeId.trim()
        val tryCodeFirst = CookinDeepLinkParser.looksLikeAccessCode(cleanInput)

        var resolvedRes: Result<CloudRecipeResponse>? = null
        if (tryCodeFirst) {
            val byCode = repository.getRecipeByAccessCode(cleanInput)
            if (byCode.isSuccess) {
                val r = byCode.getOrThrow()
                resolvedRes = Result.success(
                    CloudRecipeResponse(
                        recipeId = r.recipeId,
                        title = r.title,
                        payloadJson = r.payloadJson,
                        authorSlug = r.authorSlug,
                        myRating = r.myRating,
                        ratingAvg = r.ratingAvg,
                        ratingCount = r.ratingCount,
                        accessCode = r.accessCode ?: cleanInput
                    )
                )
            }
        }

        if (resolvedRes == null) {
            val byId = repository.getCloudRecipe(cleanInput)
            if (byId.isSuccess || tryCodeFirst) {
                resolvedRes = byId
            } else {
                // Фолбэк: если формат был неоднозначным, пробуем как код доступа
                val fallbackCode = repository.getRecipeByAccessCode(cleanInput)
                resolvedRes = if (fallbackCode.isSuccess) {
                    val r = fallbackCode.getOrThrow()
                    Result.success(
                        CloudRecipeResponse(
                            recipeId = r.recipeId,
                            title = r.title,
                            payloadJson = r.payloadJson,
                            authorSlug = r.authorSlug,
                            myRating = r.myRating,
                            ratingAvg = r.ratingAvg,
                            ratingCount = r.ratingCount,
                            accessCode = r.accessCode ?: cleanInput
                        )
                    )
                } else {
                    byId
                }
            }
        }

        resolvedRes.onSuccess { data ->
            cloudData = data
            currentRatingAvg = data.ratingAvg
            currentRatingCount = data.ratingCount
            currentMyRating = data.myRating

            // Кладём рейтинг в кэш сразу, чтобы CloudRatingCard не дублировал запрос GET /recipes/{id}
            repository.updateRatingCache(data.recipeId, data.ratingAvg, data.ratingCount, data.myRating)

            if (localMatchId == null) {
                localMatchId = repository.getRecipeByAnyId(data.recipeId)?.recipe?.id
            }

            ratingsCache[data.recipeId]?.let { cached ->
                currentRatingAvg = cached.ratingAvg
                currentRatingCount = cached.ratingCount
                currentMyRating = cached.myRating
            }

            try {
                parsedRecipe = RecipeExporter.importSingleRecipeFromJson(data.payloadJson)
            } catch (_: Exception) {
                errorMessage = AppLocaleManager.tr("Ошибка обработки данных рецепта", "Failed to parse recipe data")
            }
        }.onFailure { err ->
            if (err is ApiException && err.httpCode == 404) {
                repository.handleRecipe404(cleanInput)
                errorMessage = AppLocaleManager.tr(
                    "Рецепт не найден на сервере (возможно, был удалён автором)",
                    "Recipe not found on server (may have been deleted)"
                )
            } else {
                errorMessage = err.localizedMessage ?: AppLocaleManager.tr("Не удалось загрузить рецепт", "Failed to load recipe")
            }
        }
        isLoading = false
    }

    val effectiveCloudId = cloudData?.recipeId ?: recipeId
    LaunchedEffect(ratingsCache, effectiveCloudId) {
        ratingsCache[effectiveCloudId]?.let { cached ->
            currentRatingAvg = cached.ratingAvg
            currentRatingCount = cached.ratingCount
            currentMyRating = cached.myRating
        }
    }

    val borderStroke = if (isNothing) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    } else null

    Dialog(
        onDismissRequest = { if (!isSavingToLibrary) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 620.dp)
                .heightIn(max = (windowLayout.heightDp * 0.90f).coerceAtMost(780.dp)),
            shape = RoundedCornerShape(NdTokens.CardRadius),
            color = MaterialTheme.colorScheme.surface,
            border = borderStroke,
            tonalElevation = if (isNothing) 0.dp else 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Шапка диалога
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = AppLocaleManager.tr("ОБЛАЧНЫЙ РЕЦЕПТ", "CLOUD RECIPE"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!isLoading && errorMessage == null && parsedRecipe != null && (needsPreviewTranslation || translatedRecipe != null)) {
                            val translatePillBg by animateColorAsState(
                                targetValue = if (showTranslated && translatedRecipe != null) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                label = "previewTranslateBg"
                            )
                            val translatePillFg by animateColorAsState(
                                targetValue = if (showTranslated && translatedRecipe != null) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                label = "previewTranslateFg"
                            )
                            Surface(
                                shape = CircleShape,
                                color = translatePillBg,
                                border = if (isNothing) {
                                    BorderStroke(
                                        1.dp,
                                        if (showTranslated && translatedRecipe != null) NdTokens.AccentRed
                                        else MaterialTheme.colorScheme.outlineVariant
                                    )
                                } else null,
                                modifier = Modifier
                                    .expressivePress(pressedScale = 0.94f)
                                    .clip(CircleShape)
                                    .clickable(enabled = !isTranslatingPreview) {
                                        if (translatedRecipe != null) {
                                            showTranslated = !showTranslated
                                        } else {
                                            runPreviewTranslation(forceAi = false)
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    if (isTranslatingPreview) {
                                        CookinLoadingIndicator(modifier = Modifier.size(14.dp), color = translatePillFg)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Translate,
                                            contentDescription = null,
                                            tint = translatePillFg,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Text(
                                        text = when {
                                            isTranslatingPreview -> AppLocaleManager.tr("Перевод...", "Translating...")
                                            showTranslated && translatedRecipe != null -> AppLocaleManager.tr("Оригинал", "Original")
                                            else -> AppLocaleManager.tr("Перевести", "Translate")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = translatePillFg
                                    )
                                }
                            }
                        }
                        if (!isLoading && errorMessage == null && cloudData != null) {
                            IconButton(
                                onClick = { showShareDialog = true },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = AppLocaleManager.tr("Поделиться", "Share"),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close", modifier = Modifier.size(20.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CookinLoadingIndicator(modifier = Modifier.size(36.dp))
                    }
                } else if (errorMessage != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = errorMessage ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    val displayRecipe = if (showTranslated && translatedRecipe != null) translatedRecipe else parsedRecipe
                    val recipe = displayRecipe?.recipe
                    val ingredients = displayRecipe?.ingredients ?: emptyList()
                    val steps = displayRecipe?.steps ?: emptyList()
                    val tags = displayRecipe?.tags ?: emptyList()
                    val authorSlug = cloudData?.authorSlug
                    val isSelf = userSession.isSelfAuthor(authorSlug)
                    val hasClientAi = remember { RecipeTranslator.hasClientAiTranslator(context) }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AnimatedVisibility(
                            visible = previewTranslateError != null,
                            enter = cookinExpandIn(),
                            exit = cookinCollapseOut()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = previewTranslateError ?: "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (hasClientAi && !isTranslatingPreview) {
                                        TextButton(onClick = { runPreviewTranslation(forceAi = true) }) {
                                            MochiAiIcon(size = 16.dp)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(AppLocaleManager.tr("Через ИИ", "Via AI"))
                                        }
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = showTranslated && translatedRecipe != null,
                            enter = cookinExpandIn(),
                            exit = cookinCollapseOut()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                border = if (isNothing) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (translatedByAi) {
                                            AppLocaleManager.tr("Переведено через ИИ", "Translated via AI")
                                        } else {
                                            AppLocaleManager.tr("Переведено локально", "Translated locally")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (hasClientAi && !translatedByAi && !isTranslatingPreview) {
                                        TextButton(onClick = { runPreviewTranslation(forceAi = true) }) {
                                            MochiAiIcon(size = 16.dp)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = AppLocaleManager.tr("Через ИИ", "Use AI"),
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Заголовок и статус сохранения
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (localMatchId != null) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = AppLocaleManager.tr("Уже в вашей книге", "Already in your book"),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }

                            Text(
                                text = if (showTranslated && translatedRecipe != null) {
                                    recipe?.title ?: ""
                                } else {
                                    cloudData?.title?.takeIf { it.isNotBlank() } ?: recipe?.title ?: ""
                                },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )

                            if (!recipe?.description.isNullOrBlank()) {
                                Text(
                                    text = recipe?.description ?: "",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 20.sp
                                )
                            }
                        }

                        // Автор
                        if (!authorSlug.isNullOrBlank()) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        onDismiss()
                                        onNavigateToAuthor(authorSlug)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "@$authorSlug",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        // Мета-параметры (время, порции, КБЖУ)
                        val prepMin = recipe?.prepTimeMinutes ?: 0
                        val cookMin = recipe?.cookTimeMinutes ?: 0
                        val totalMin = prepMin + cookMin
                        val hasServings = (recipe?.baseServings ?: 0.0) > 0.0
                        val hasCalories = recipe?.calories != null || recipe?.protein != null || recipe?.fat != null || recipe?.carbs != null

                        if (totalMin > 0 || hasServings || hasCalories) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (totalMin > 0) {
                                    val timeLabel = if (prepMin > 0 && cookMin > 0) {
                                        AppLocaleManager.tr(
                                            "⏱ $totalMin мин (подг. $prepMin + гот. $cookMin)",
                                            "⏱ $totalMin min (prep $prepMin + cook $cookMin)"
                                        )
                                    } else {
                                        "⏱ $totalMin ${AppLocaleManager.tr("мин", "min")}"
                                    }
                                    PreviewMetaChip(text = timeLabel, isNothing = isNothing)
                                }

                                if (hasServings && recipe != null) {
                                    val servFormatted = formatPreviewAmount(recipe.baseServings)
                                    PreviewMetaChip(
                                        text = "🍽 $servFormatted ${recipe.yieldUnit}".trim(),
                                        isNothing = isNothing
                                    )
                                }

                                if (hasCalories) {
                                    val kbjuParts = buildList {
                                        recipe.calories?.let {
                                            add("${formatPreviewAmount(it)} ${AppLocaleManager.tr("ккал", "kcal")}")
                                        }
                                        recipe.protein?.let { add("${AppLocaleManager.tr("Б", "P")} ${formatPreviewAmount(it)}") }
                                        recipe.fat?.let { add("${AppLocaleManager.tr("Ж", "F")} ${formatPreviewAmount(it)}") }
                                        recipe.carbs?.let { add("${AppLocaleManager.tr("У", "C")} ${formatPreviewAmount(it)}") }
                                    }
                                    if (kbjuParts.isNotEmpty()) {
                                        PreviewMetaChip(
                                            text = "🔥 ${kbjuParts.joinToString(" · ")}",
                                            isNothing = isNothing
                                        )
                                    }
                                }
                            }
                        }

                        // Теги
                        if (tags.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                tags.forEach { tag ->
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                        )
                                    ) {
                                        Text(
                                            text = "#${tag.name}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Рейтинг
                        CloudRatingCard(
                            cloudId = effectiveCloudId,
                            repository = repository,
                            authorSlug = authorSlug,
                            initialRatingAvg = currentRatingAvg,
                            initialRatingCount = currentRatingCount,
                            initialMyRating = currentMyRating,
                            isSelf = isSelf,
                            modifier = Modifier.fillMaxWidth()
                        )

                        AdaptiveDivider(modifier = Modifier.padding(vertical = 2.dp))

                        // Ингредиенты (с поддержкой групп и заметок)
                        Text(
                            text = AppLocaleManager.tr("Ингредиенты (${ingredients.size})", "Ingredients (${ingredients.size})"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        val groupedIngredients = remember(ingredients) {
                            ingredients.groupBy { it.groupName.trim() }
                        }
                        val hasNamedGroups = groupedIngredients.keys.any { it.isNotBlank() }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            groupedIngredients.forEach { (groupName, groupItems) ->
                                if (hasNamedGroups) {
                                    Text(
                                        text = groupName.ifBlank {
                                            AppLocaleManager.tr("Основное", "Main")
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(NdTokens.InnerRadius),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = if (isNothing) {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                                    } else null
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        groupItems.forEachIndexed { idx, ing ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                                    Text(
                                                        text = ing.name,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                    if (ing.note.isNotBlank()) {
                                                        Text(
                                                            text = ing.note,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                val displayUnit = ing.selectedUnit.ifBlank { ing.unit }
                                                val amountStr = if (ing.amount > 0) {
                                                    "${formatPreviewAmount(ing.amount)} $displayUnit".trim()
                                                } else ""
                                                if (amountStr.isNotBlank()) {
                                                    Text(
                                                        text = amountStr,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                            if (idx < groupItems.lastIndex) {
                                                AdaptiveDivider()
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        AdaptiveDivider(modifier = Modifier.padding(vertical = 2.dp))

                        // Шаги приготовления (с резолвом @[#N] и читаемыми таймерами)
                        Text(
                            text = AppLocaleManager.tr("Шаги приготовления (${steps.size})", "Preparation Steps (${steps.size})"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        val isEnglish = AppLocaleManager.isEnglish
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            steps.sortedBy { it.stepNumber }.forEach { step ->
                                val readableStep = remember(step.instructionText, ingredients, isEnglish) {
                                    StepTokenParser.formatForPlainText(
                                        text = step.instructionText,
                                        isEnglish = isEnglish,
                                        ingredients = ingredients
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(NdTokens.InnerRadius),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = if (isNothing) {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                                    } else null
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = step.stepNumber.toString(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                        }
                                        Text(
                                            text = readableStep,
                                            style = MaterialTheme.typography.bodyMedium,
                                            lineHeight = 21.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        // Шпаргалка шефа (все 4 поля: нагрев, температура, тайминг, признак готовности)
                        if (recipe != null) {
                            ChefSheetCard(recipe = recipe)
                        }

                        // Заметки автора рецепта
                        if (!recipe?.notes.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(NdTokens.InnerRadius),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = if (isNothing) {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                                } else null
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = AppLocaleManager.tr("Заметки", "Notes"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = recipe?.notes ?: "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        lineHeight = 19.sp
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = AppLocaleManager.tr(
                                    "Рецепт опубликован пользователем — проверяйте аллергены и термообработку.",
                                    "User-submitted recipe — verify allergens and safe cooking temperatures."
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { showReportDialog = true }) {
                                Text(AppLocaleManager.tr("Пожаловаться", "Report"))
                            }
                        }

                        if (showReportDialog) {
                            val recipeCtx = remember(effectiveCloudId, cloudData) {
                                buildJsonObject {
                                    put("recipe", buildJsonObject {
                                        put("id", effectiveCloudId)
                                        cloudData?.title?.let { put("title", it) }
                                    })
                                    cloudData?.authorSlug?.takeIf { it.isNotBlank() }?.let {
                                        put("author_slug", it)
                                    }
                                }
                            }
                            ReportContentDialog(
                                targetType = "recipe",
                                targetId = effectiveCloudId,
                                reportContext = recipeCtx,
                                onDismiss = { showReportDialog = false }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Нижние кнопки
                if (!isLoading && errorMessage == null && cloudData != null) {
                    val isAlreadyLocal = localMatchId != null
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(AppLocaleManager.tr("Закрыть", "Close"))
                        }

                        if (isAlreadyLocal) {
                            Button(
                                onClick = {
                                    onDismiss()
                                    localMatchId?.let { onOpenLocalRecipe(it) }
                                },
                                modifier = Modifier.weight(2f),
                                shape = CircleShape
                            ) {
                                Icon(Icons.Default.RestaurantMenu, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(AppLocaleManager.tr("Открыть рецепт", "Open Recipe"))
                            }
                        } else {
                            Button(
                                onClick = {
                                    val data = cloudData
                                    if (data != null) {
                                        scope.launch {
                                            isSavingToLibrary = true
                                            try {
                                                val jsonToSave = if (showTranslated && translatedRecipe != null) {
                                                    RecipeExporter.exportSingleRecipeToJson(translatedRecipe!!, prettyPrint = false)
                                                } else {
                                                    data.payloadJson
                                                }
                                                val localId = repository.importSingleRecipeJson(jsonToSave)
                                                repository.updateRecipeCloudInfo(localId, data.recipeId, data.accessCode)
                                                val saved = repository.getRecipeById(localId).first()
                                                if (saved != null) {
                                                    repository.recipeDao.updateRecipe(
                                                        saved.recipe.copy(
                                                            status = RecipeEntity.STATUS_PLANNED,
                                                            isFavorite = false,
                                                            rating = 0,
                                                            postCookNote = ""
                                                        )
                                                    )
                                                }
                                                isSavingToLibrary = false
                                                localMatchId = localId
                                                Toast.makeText(
                                                    context,
                                                    AppLocaleManager.tr("Рецепт сохранён в вашу книгу!", "Recipe saved to your book!"),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                                onDismiss()
                                                onOpenLocalRecipe(localId)
                                            } catch (e: Exception) {
                                                isSavingToLibrary = false
                                                Toast.makeText(
                                                    context,
                                                    e.localizedMessage ?: "Error saving",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    }
                                },
                                enabled = !isSavingToLibrary,
                                modifier = Modifier.weight(2f),
                                shape = CircleShape
                            ) {
                                if (isSavingToLibrary) {
                                    CookinLoadingIndicator(modifier = Modifier.size(16.dp), color = MaterialTheme.colorScheme.onPrimary)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(AppLocaleManager.tr("Сохранение...", "Saving..."))
                                } else {
                                    Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(AppLocaleManager.tr("Сохранить в мою книгу", "Save to My Book"))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showShareDialog && cloudData != null) {
        val data = cloudData!!
        val shareTarget = data.accessCode?.takeIf { it.isNotBlank() } ?: data.recipeId
        CloudShareDialog(
            title = data.title.ifBlank { parsedRecipe?.recipe?.title ?: "" },
            shareUrl = CookinDeepLinkParser.buildRecipeShareUrl(shareTarget),
            qrUrl = CookinDeepLinkParser.buildRecipeQrUrl(shareTarget),
            accessCode = data.accessCode,
            subtitle = data.authorSlug?.takeIf { it.isNotBlank() }?.let { "@$it" },
            onDismiss = { showShareDialog = false }
        )
    }
}

@Composable
private fun PreviewMetaChip(text: String, isNothing: Boolean) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = if (isNothing) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
        } else null
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

private fun formatPreviewAmount(value: Double): String {
    if (value % 1.0 == 0.0) return value.toInt().toString()
    val rounded = String.format(Locale.US, "%.2f", value)
        .trimEnd('0')
        .trimEnd('.')
    return rounded
}
