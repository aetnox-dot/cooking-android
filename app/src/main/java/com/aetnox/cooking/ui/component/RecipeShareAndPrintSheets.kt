package com.aetnox.cooking.ui.component

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.aetnox.cooking.data.entity.RecipeEntity
import com.aetnox.cooking.data.relation.RecipeWithDetails
import com.aetnox.cooking.data.remote.ApiException
import com.aetnox.cooking.data.remote.AppStartupManager
import com.aetnox.cooking.data.remote.BackendRepository
import com.aetnox.cooking.data.remote.GoogleAuthHelper
import com.aetnox.cooking.data.remote.SessionManager
import com.aetnox.cooking.data.repository.RecipeRepository
import com.aetnox.cooking.domain.converter.UnitConverter
import com.aetnox.cooking.domain.exporter.RecipeExporter
import com.aetnox.cooking.domain.exporter.RecipeTextFormatOptions
import com.aetnox.cooking.domain.exporter.RecipeTextStyle
import com.aetnox.cooking.domain.translation.HyTranslationModelManager
import com.aetnox.cooking.domain.translation.MlKitLanguageManager
import com.aetnox.cooking.domain.translation.RecipeTranslator
import com.aetnox.cooking.domain.translation.UploadLangStatus
import com.aetnox.cooking.ui.theme.AlertDialog
import com.aetnox.cooking.ui.theme.Button
import com.aetnox.cooking.ui.theme.Checkbox
import com.aetnox.cooking.ui.theme.CookinLoadingIndicator
import com.aetnox.cooking.ui.theme.CookinTabTransition
import com.aetnox.cooking.ui.theme.Dialog
import com.aetnox.cooking.ui.theme.IconButton
import com.aetnox.cooking.ui.theme.NdTokens
import com.aetnox.cooking.ui.theme.OutlinedButton
import com.aetnox.cooking.ui.theme.Switch
import com.aetnox.cooking.ui.theme.TextButton
import com.aetnox.cooking.ui.theme.isNothingTheme
import com.aetnox.cooking.ui.util.AppLocaleManager
import com.aetnox.cooking.ui.util.AppLogger
import com.aetnox.cooking.ui.util.CartManager
import com.aetnox.cooking.ui.util.PrintOptions
import com.aetnox.cooking.ui.util.PrintRecipeItem
import com.aetnox.cooking.ui.util.RecipePrintHelper
import kotlinx.coroutines.launch

enum class BatchActionMode {
    PRINT,
    TEXT,
    JSON,
    CLOUD
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShareAndExportRecipeDialog(
    recipeWithDetails: RecipeWithDetails,
    repository: RecipeRepository,
    initialServings: Double = recipeWithDetails.recipe.baseServings,
    initialTab: Int = 0, // 0 = Text, 1 = JSON, 2 = Cloud
    onCloudUpdated: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val nothing = isNothingTheme

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var liveRecipe by remember(recipeWithDetails) { mutableStateOf(recipeWithDetails) }
    val recipe = liveRecipe.recipe

    // --- Tab 0: Formatted Text state ---
    var servings by remember(recipe.id) { mutableDoubleStateOf(initialServings.coerceAtLeast(0.5)) }
    var textStyle by remember { mutableStateOf(RecipeTextStyle.MESSENGER) }
    var includeMeta by remember { mutableStateOf(true) }
    var includeChefSheet by remember { mutableStateOf(true) }
    var includeNutrition by remember { mutableStateOf(true) }
    var includeNotes by remember { mutableStateOf(true) }
    var includeTags by remember { mutableStateOf(true) }
    var useCheckboxes by remember { mutableStateOf(false) }

    val textOptions = remember(
        textStyle, includeMeta, includeChefSheet, includeNutrition, includeNotes, includeTags, useCheckboxes
    ) {
        RecipeTextFormatOptions(
            style = textStyle,
            includeMeta = includeMeta,
            includeChefSheet = includeChefSheet,
            includeNutrition = includeNutrition,
            includeNotes = includeNotes,
            includeTags = includeTags,
            includeSource = true,
            useCheckboxes = useCheckboxes
        )
    }

    val formattedText = remember(liveRecipe, servings, textOptions) {
        RecipeExporter.formatHumanReadableText(
            recipeWithDetails = liveRecipe,
            currentServings = servings,
            options = textOptions
        )
    }

    // --- Tab 1: JSON state ---
    var prettyJson by remember { mutableStateOf(true) }
    val jsonText = remember(liveRecipe, prettyJson) {
        RecipeExporter.exportSingleRecipeToJson(liveRecipe, prettyPrint = prettyJson)
    }

    val saveJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(jsonText.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                Toast.makeText(
                    context,
                    AppLocaleManager.tr("Файл .json сохранён", ".json file saved"),
                    Toast.LENGTH_SHORT
                ).show()
            }.onFailure { err ->
                Toast.makeText(
                    context,
                    AppLocaleManager.tr("Ошибка сохранения: ", "Save error: ") + (err.localizedMessage ?: ""),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // --- Tab 2: Cloud state ---
    val session by remember { SessionManager.getSessionFlow(context) }.collectAsState(initial = null)
    val startupState by AppStartupManager.startupState.collectAsState()
    var isUploading by remember { mutableStateOf(false) }
    var isPrivateUpload by remember { mutableStateOf(false) }
    var isCurrentlyPublic by remember { mutableStateOf(true) }
    var isCheckingCloudStatus by remember { mutableStateOf(false) }
    var showDeleteCloudConfirm by remember { mutableStateOf(false) }
    var showCloudShareDialog by remember { mutableStateOf(false) }
    var needsLangModel by remember { mutableStateOf<String?>(null) }
    var isDownloadingModel by remember { mutableStateOf(false) }
    var aiRetryPromptMessage by remember { mutableStateOf<String?>(null) }
    var aiRetryIsUpdate by remember { mutableStateOf(false) }
    var needsAiSetup by remember { mutableStateOf(false) }
    var waitingHyAutoRetry by remember { mutableStateOf(false) }
    val hyDownloadState by HyTranslationModelManager.downloadState.collectAsState()
    val isDownloadingHyAi = hyDownloadState is com.aetnox.cooking.domain.translation.HyModelDownloadState.Downloading ||
        hyDownloadState is com.aetnox.cooking.domain.translation.HyModelDownloadState.Verifying
    val hyAiDownloadProgress = (hyDownloadState as? com.aetnox.cooking.domain.translation.HyModelDownloadState.Downloading)?.progress ?: 0f

    fun launchCloudUpload(isUpdate: Boolean, useAi: Boolean) {
        scope.launch {
            isUploading = true
            val currentR = liveRecipe.recipe
            val targetId = if (isUpdate) (currentR.cloudId?.ifBlank { null } ?: currentR.recipeId) else currentR.recipeId
            val isPub = if (isUpdate) isCurrentlyPublic else !isPrivateUpload
            val payload = RecipeExporter.exportSingleRecipeToJson(liveRecipe, prettyPrint = false)
            AppLogger.i("CloudUpload", "ShareDialog ${if (isUpdate) "update" else "upload"} start: '${currentR.title}' (id=${currentR.id}, targetId=$targetId, isPublic=$isPub, useAi=$useAi)")
            val repo = BackendRepository(context.applicationContext)
            val res = repo.uploadRecipe(
                recipeId = targetId,
                payloadJson = payload,
                isPublic = isPub,
                preferAiTranslation = useAi
            )
            res.onSuccess { resp ->
                AppLogger.i("CloudUpload", "ShareDialog ${if (isUpdate) "update" else "upload"} ok: '${currentR.title}' -> ${resp.recipeId} (code=${resp.accessCode})")
                aiRetryPromptMessage = null
                needsAiSetup = false
                needsLangModel = null
                repository.updateRecipeCloudInfo(currentR.id, resp.recipeId, resp.accessCode)
                if (!isUpdate) {
                    runCatching { repo.getUserStatus(forceRefresh = true) }
                    isCurrentlyPublic = !isPrivateUpload
                    val copyValue = resp.accessCode ?: resp.recipeId
                    clipboard.setText(AnnotatedString(copyValue))
                }
                liveRecipe = liveRecipe.copy(
                    recipe = currentR.copy(
                        cloudId = resp.recipeId,
                        cloudAccessCode = resp.accessCode
                    )
                )
                onCloudUpdated()
                Toast.makeText(
                    context,
                    if (isUpdate) {
                        AppLocaleManager.tr("Версия в облаке обновлена!", "Cloud version updated!")
                    } else if (resp.accessCode != null) {
                        AppLocaleManager.tr("Загружено! Код доступа скопирован: ${resp.accessCode}", "Uploaded! Access code copied: ${resp.accessCode}")
                    } else {
                        AppLocaleManager.tr("Рецепт опубликован! ID скопирован: ${resp.recipeId}", "Recipe published! ID copied: ${resp.recipeId}")
                    },
                    Toast.LENGTH_LONG
                ).show()
            }.onFailure { err ->
                AppLogger.e("CloudUpload", "ShareDialog ${if (isUpdate) "update" else "upload"} failed: '${currentR.title}' (id=${currentR.id}, targetId=$targetId, useAi=$useAi)", err)
                val apiErr = err as? ApiException
                if (isUpdate && apiErr?.httpCode == 404) {
                    repository.handleRecipe404(targetId)
                    liveRecipe = liveRecipe.copy(recipe = currentR.copy(cloudId = null, cloudAccessCode = null))
                    onCloudUpdated()
                }
                if (!useAi && (apiErr?.errorCode == "ENGLISH_SEARCH_INDEX_REQUIRED" || apiErr?.errorCode == "MLKIT_PACK_REQUIRED")) {
                    aiRetryIsUpdate = isUpdate
                    needsAiSetup = false
                    aiRetryPromptMessage = apiErr.message
                        ?: AppLocaleManager.tr(
                            "Локальный переводчик не смог перевести всё на английский.",
                            "Local translator could not translate everything into English."
                        )
                } else if (apiErr?.errorCode == "AI_TRANSLATION_UNAVAILABLE") {
                    aiRetryIsUpdate = isUpdate
                    needsAiSetup = true
                    aiRetryPromptMessage = apiErr.message
                        ?: AppLocaleManager.tr(
                            "ИИ-переводчик пока не настроен на устройстве.",
                            "Client AI translator is not configured yet."
                        )
                } else {
                    val prefix = if (isUpdate) {
                        AppLocaleManager.tr("Ошибка обновления: ", "Update error: ")
                    } else {
                        AppLocaleManager.tr("Ошибка загрузки: ", "Upload error: ")
                    }
                    Toast.makeText(context, prefix + (err.localizedMessage ?: ""), Toast.LENGTH_LONG).show()
                }
            }
            isUploading = false
        }
    }

    LaunchedEffect(selectedTab, liveRecipe.recipe.id) {
        if (selectedTab == 2) {
            val status = MlKitLanguageManager.checkRecipeUploadLanguageReady(
                context = context.applicationContext,
                title = liveRecipe.recipe.title,
                tags = liveRecipe.tags.map { it.name },
                ingredientNames = liveRecipe.ingredients.map { it.name }
            )
            needsLangModel = (status as? UploadLangStatus.NeedsEnModel)?.detectedLang
            val cId = liveRecipe.recipe.cloudId
            if (!cId.isNullOrBlank()) {
                isCheckingCloudStatus = true
                val myRecipes = repository.listMyRecipes().getOrNull()?.recipes
                val match = myRecipes?.find { it.recipeId == cId }
                if (match != null) {
                    isCurrentlyPublic = match.isPublic
                }
                isCheckingCloudStatus = false
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(if (nothing) NdTokens.CardRadius else 24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = if (nothing) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
            tonalElevation = if (nothing) 0.dp else 4.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 620.dp)
                .heightIn(max = 760.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = AppLocaleManager.tr("Экспорт и публикация", "Export & Publish"),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = recipe.title.ifBlank { AppLocaleManager.tr("Без названия", "Untitled") },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = AppLocaleManager.tr("Закрыть", "Close"))
                    }
                }

                // 3-Mode Tab Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdaptiveFilterPill(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(AppLocaleManager.tr("Текст", "Text")) }
                    )
                    AdaptiveFilterPill(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        leadingIcon = { Icon(Icons.Default.DataObject, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("JSON") }
                    )
                    AdaptiveFilterPill(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        leadingIcon = { Icon(Icons.Default.Cloud, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = {
                            Text(
                                if (recipe.cloudId.isNullOrBlank()) {
                                    AppLocaleManager.tr("В сеть", "Cloud")
                                } else {
                                    AppLocaleManager.tr("В сети ✓", "In Cloud ✓")
                                }
                            )
                        }
                    )
                }

                AdaptiveDivider()

                // Body
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    CookinTabTransition(
                        targetTab = selectedTab,
                        modifier = Modifier.fillMaxWidth()
                    ) { currentTab ->
                    when (currentTab) {
                        0 -> {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (recipe.servingsEnabled) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = AppLocaleManager.tr("Пересчёт порций", "Scale servings"),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { servings = (servings - 1.0).coerceAtLeast(0.5) },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
                                            }
                                            Text(
                                                text = UnitConverter.formatAmount(servings, AppLocaleManager.tr("шт", "pcs")),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp)
                                            )
                                            IconButton(
                                                onClick = { servings = (servings + 1.0).coerceAtMost(99.0) },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }

                                // Style selector
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AdaptiveFilterPill(
                                        selected = textStyle == RecipeTextStyle.MESSENGER,
                                        onClick = { textStyle = RecipeTextStyle.MESSENGER },
                                        label = { Text(AppLocaleManager.tr("Красивый", "Formatted"), style = MaterialTheme.typography.labelSmall) }
                                    )
                                    AdaptiveFilterPill(
                                        selected = textStyle == RecipeTextStyle.MARKDOWN,
                                        onClick = { textStyle = RecipeTextStyle.MARKDOWN },
                                        label = { Text("Markdown", style = MaterialTheme.typography.labelSmall) }
                                    )
                                    AdaptiveFilterPill(
                                        selected = textStyle == RecipeTextStyle.COMPACT,
                                        onClick = { textStyle = RecipeTextStyle.COMPACT },
                                        label = { Text(AppLocaleManager.tr("Компактный", "Compact"), style = MaterialTheme.typography.labelSmall) }
                                    )
                                }

                                // Section toggles
                                if (textStyle != RecipeTextStyle.COMPACT) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AdaptiveFilterPill(
                                            selected = includeMeta,
                                            onClick = { includeMeta = !includeMeta },
                                            label = { Text(AppLocaleManager.tr("Время", "Time"), style = MaterialTheme.typography.labelSmall) }
                                        )
                                        AdaptiveFilterPill(
                                            selected = includeChefSheet,
                                            onClick = { includeChefSheet = !includeChefSheet },
                                            label = { Text(AppLocaleManager.tr("Шпаргалка", "Chef sheet"), style = MaterialTheme.typography.labelSmall) }
                                        )
                                        AdaptiveFilterPill(
                                            selected = includeNutrition,
                                            onClick = { includeNutrition = !includeNutrition },
                                            label = { Text(AppLocaleManager.tr("КБЖУ", "Nutrition"), style = MaterialTheme.typography.labelSmall) }
                                        )
                                        AdaptiveFilterPill(
                                            selected = includeNotes,
                                            onClick = { includeNotes = !includeNotes },
                                            label = { Text(AppLocaleManager.tr("Заметки", "Notes"), style = MaterialTheme.typography.labelSmall) }
                                        )
                                        AdaptiveFilterPill(
                                            selected = includeTags,
                                            onClick = { includeTags = !includeTags },
                                            label = { Text(AppLocaleManager.tr("Теги", "Tags"), style = MaterialTheme.typography.labelSmall) }
                                        )
                                        AdaptiveFilterPill(
                                            selected = useCheckboxes,
                                            onClick = { useCheckboxes = !useCheckboxes },
                                            label = { Text(AppLocaleManager.tr("Чекбоксы ☐", "Checkboxes ☐"), style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }

                                // Preview box
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 140.dp, max = 260.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .verticalScroll(rememberScrollState())
                                            .padding(12.dp)
                                    ) {
                                        Text(
                                            text = formattedText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        1 -> {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = AppLocaleManager.tr("Читаемый JSON (с отступами)", "Pretty-printed JSON"),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = AppLocaleManager.tr("Содержит 100% ингредиентов, групп, токенов и заметок", "Preserves 100% of ingredients, groups, tokens & notes"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(checked = prettyJson, onCheckedChange = { prettyJson = it })
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 150.dp, max = 270.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .verticalScroll(rememberScrollState())
                                            .padding(12.dp)
                                    ) {
                                        Text(
                                            text = jsonText,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 11.sp
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        else -> {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                val hasSession = !session?.sessionToken.isNullOrBlank()
                                val publishMaint = AppStartupManager.maintenanceBlockReason("cloud_publish")

                                if (!startupState.isOnline) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                                    ) {
                                        Text(
                                            text = AppLocaleManager.tr("Нет интернета. Подключитесь к сети для публикации в облако.", "No internet connection. Connect to publish to the cloud."),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                } else if (publishMaint != null) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                                    ) {
                                        Text(
                                            text = publishMaint,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }

                                if (!hasSession) {
                                    InlineGoogleSignInPrompt(
                                        googleAuthEnabled = startupState.googleAuthEnabled,
                                        configFetchFailed = startupState.configFetchFailed,
                                        onSignedIn = { onCloudUpdated() }
                                    )
                                }

                                val missingLang = needsLangModel
                                if (missingLang != null) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = AppLocaleManager.tr(
                                                    "Для публикации на сервер нужен офлайн-пакет перевода на английский (~30 МБ).",
                                                    "Uploading to cloud requires the offline English translation model (~30 MB)."
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                            NDPill(
                                                text = if (isDownloadingModel) {
                                                    AppLocaleManager.tr("Скачивание пакета...", "Downloading pack...")
                                                } else {
                                                    AppLocaleManager.tr("Скачать языковой пакет", "Download language pack")
                                                },
                                                icon = Icons.Default.Download,
                                                filled = true,
                                                small = true,
                                                enabled = !isDownloadingModel,
                                                onClick = {
                                                    scope.launch {
                                                        isDownloadingModel = true
                                                        val r1 = MlKitLanguageManager.downloadModel(missingLang)
                                                        val r2 = MlKitLanguageManager.downloadModel("en")
                                                        isDownloadingModel = false
                                                        if (r1.isSuccess && r2.isSuccess) {
                                                            needsLangModel = null
                                                            Toast.makeText(
                                                                context,
                                                                AppLocaleManager.tr("Языковой пакет загружен!", "Language pack downloaded!"),
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                        } else {
                                                            Toast.makeText(
                                                                context,
                                                                AppLocaleManager.tr("Не удалось скачать языковой пакет", "Failed to download language pack"),
                                                                Toast.LENGTH_LONG
                                                            ).show()
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }

                                val currentCloudId = recipe.cloudId?.ifBlank { null }
                                val currentAccessCode = recipe.cloudAccessCode?.ifBlank { null }

                                if (currentCloudId == null) {
                                    Text(
                                        text = AppLocaleManager.tr("Режим доступа в облаке:", "Cloud visibility:"),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        AdaptiveFilterPill(
                                            selected = !isPrivateUpload,
                                            onClick = { isPrivateUpload = false },
                                            label = { Text(AppLocaleManager.tr("Публичный (каталог)", "Public (catalog)"), style = MaterialTheme.typography.labelSmall) }
                                        )
                                        AdaptiveFilterPill(
                                            selected = isPrivateUpload,
                                            onClick = { isPrivateUpload = true },
                                            label = { Text(AppLocaleManager.tr("Только по коду", "Unlisted (code)"), style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                    Text(
                                        text = if (isPrivateUpload) {
                                            AppLocaleManager.tr("Рецепт не попадёт в общий поиск — открыть смогут только по 10-значному коду.", "Recipe won't appear in public search — only accessible via 10-char code.")
                                        } else {
                                            AppLocaleManager.tr("Рецепт появится в общем каталоге сообщества, его смогут скачивать и оценивать.", "Recipe appears in the public community catalog.")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    AdaptiveCard(modifier = Modifier.fillMaxWidth()) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = AppLocaleManager.tr("Статус в облаке", "Cloud Status"),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (isCurrentlyPublic) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                                                ) {
                                                    Text(
                                                        text = if (isCurrentlyPublic) {
                                                            AppLocaleManager.tr("ПУБЛИЧНЫЙ", "PUBLIC")
                                                        } else {
                                                            AppLocaleManager.tr("ПО КОДУ", "UNLISTED")
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }

                                            if (currentAccessCode != null) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "${AppLocaleManager.tr("Код:", "Code:")} $currentAccessCode",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontFamily = FontFamily.Monospace
                                                    )
                                                    TextButton(
                                                        onClick = {
                                                            clipboard.setText(AnnotatedString(currentAccessCode))
                                                            Toast.makeText(
                                                                context,
                                                                AppLocaleManager.tr("Код скопирован: $currentAccessCode", "Code copied: $currentAccessCode"),
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                                    ) {
                                                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(AppLocaleManager.tr("Копировать код", "Copy code"), style = MaterialTheme.typography.labelSmall)
                                                    }
                                                }
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = AppLocaleManager.tr("Публичный доступ", "Public access"),
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                                Switch(
                                                    checked = isCurrentlyPublic,
                                                    enabled = !isCheckingCloudStatus && !isUploading,
                                                    onCheckedChange = { newPublic ->
                                                        scope.launch {
                                                            val res = repository.changeRecipeVisibility(currentCloudId, newPublic)
                                                            res.onSuccess {
                                                                isCurrentlyPublic = newPublic
                                                                onCloudUpdated()
                                                                Toast.makeText(
                                                                    context,
                                                                    AppLocaleManager.tr("Видимость обновлена", "Visibility updated"),
                                                                    Toast.LENGTH_SHORT
                                                                ).show()
                                                            }.onFailure { err ->
                                                                if (err is ApiException && err.httpCode == 404) {
                                                                    repository.handleRecipe404(currentCloudId)
                                                                    liveRecipe = liveRecipe.copy(recipe = recipe.copy(cloudId = null, cloudAccessCode = null))
                                                                    onCloudUpdated()
                                                                }
                                                                Toast.makeText(
                                                                    context,
                                                                    err.localizedMessage ?: AppLocaleManager.tr("Ошибка", "Error"),
                                                                    Toast.LENGTH_LONG
                                                                ).show()
                                                            }
                                                        }
                                                    }
                                                )
                                            }

                                            OutlinedButton(
                                                onClick = { showCloudShareDialog = true },
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = CircleShape
                                            ) {
                                                Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(AppLocaleManager.tr("Поделиться (ссылка / QR)", "Share (Link / QR)"))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    }
                }

                AdaptiveDivider()

                // Action Bar per tab
                when (selectedTab) {
                    0 -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(formattedText))
                                    Toast.makeText(
                                        context,
                                        AppLocaleManager.tr("Текст рецепта скопирован", "Recipe text copied"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                modifier = Modifier.weight(1f),
                                shape = CircleShape
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(AppLocaleManager.tr("Копировать", "Copy"), maxLines = 1)
                            }
                            Button(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, recipe.title)
                                        putExtra(Intent.EXTRA_TEXT, formattedText)
                                    }
                                    context.startActivity(
                                        Intent.createChooser(
                                            shareIntent,
                                            AppLocaleManager.tr("Отправить рецепт текстом", "Share recipe text")
                                        )
                                    )
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1f),
                                shape = CircleShape
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(AppLocaleManager.tr("Поделиться", "Share"), maxLines = 1)
                            }
                        }
                    }

                    1 -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(jsonText))
                                    Toast.makeText(
                                        context,
                                        AppLocaleManager.tr("JSON скопирован", "JSON copied"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                modifier = Modifier.weight(1f),
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(AppLocaleManager.tr("Копировать", "Copy"), maxLines = 1, style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = {
                                    val safeName = recipe.title
                                        .replace(Regex("[^a-zA-Zа-яА-Я0-9_-]"), "_")
                                        .take(32)
                                        .ifBlank { "recipe" }
                                    saveJsonLauncher.launch("$safeName.json")
                                },
                                modifier = Modifier.weight(1f),
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(AppLocaleManager.tr("Сохранить", "Save"), maxLines = 1, style = MaterialTheme.typography.labelMedium)
                            }
                            Button(
                                onClick = {
                                    val fileUri = RecipeExporter.createRecipeShareFileUri(context, liveRecipe)
                                    if (fileUri != null) {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/json"
                                            putExtra(Intent.EXTRA_STREAM, fileUri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(
                                            Intent.createChooser(
                                                shareIntent,
                                                AppLocaleManager.tr("Отправить файл .json", "Share .json file")
                                            )
                                        )
                                        onDismiss()
                                    } else {
                                        Toast.makeText(
                                            context,
                                            AppLocaleManager.tr("Не удалось создать файл", "Failed to create file"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(AppLocaleManager.tr("Файл", "File"), maxLines = 1, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    else -> {
                        val currentCloudId = recipe.cloudId?.ifBlank { null }
                        val hasClientAi = RecipeTranslator.hasClientAiTranslator(context)
                        val canCloudOperate = !session?.sessionToken.isNullOrBlank() &&
                            (needsLangModel == null || hasClientAi) &&
                            startupState.isOnline &&
                            AppStartupManager.maintenanceBlockReason("cloud_publish") == null &&
                            !isUploading

                        if (currentCloudId == null) {
                            Button(
                                onClick = {
                                    launchCloudUpload(isUpdate = false, useAi = needsLangModel != null && hasClientAi)
                                },
                                enabled = canCloudOperate,
                                modifier = Modifier.fillMaxWidth(),
                                shape = CircleShape
                            ) {
                                if (isUploading) {
                                    CookinLoadingIndicator(modifier = Modifier.size(18.dp))
                                } else {
                                    Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        if (isPrivateUpload) {
                                            AppLocaleManager.tr("Выложить по коду", "Upload via access code")
                                        } else {
                                            AppLocaleManager.tr("Выложить в облако", "Upload to Cloud")
                                        }
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showDeleteCloudConfirm = true },
                                    enabled = !isUploading,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(AppLocaleManager.tr("Удалить", "Remove"))
                                }
                                Button(
                                    onClick = {
                                        launchCloudUpload(isUpdate = true, useAi = needsLangModel != null && hasClientAi)
                                    },
                                    enabled = canCloudOperate,
                                    modifier = Modifier.weight(1f),
                                    shape = CircleShape
                                ) {
                                    if (isUploading) {
                                        CookinLoadingIndicator(modifier = Modifier.size(18.dp))
                                    } else {
                                        Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(AppLocaleManager.tr("Обновить в облаке", "Update in Cloud"))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCloudShareDialog && !recipe.cloudId.isNullOrBlank()) {
        val target = recipe.cloudAccessCode?.takeIf { it.isNotBlank() } ?: recipe.cloudId!!
        CloudShareDialog(
            title = recipe.title,
            shareUrl = com.aetnox.cooking.domain.util.CookinDeepLinkParser.buildRecipeShareUrl(target),
            qrUrl = com.aetnox.cooking.domain.util.CookinDeepLinkParser.buildRecipeQrUrl(target),
            accessCode = recipe.cloudAccessCode,
            onDismiss = { showCloudShareDialog = false }
        )
    }

    if (showDeleteCloudConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteCloudConfirm = false },
            title = { Text(AppLocaleManager.tr("Удалить из облака?", "Delete from cloud?"), fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    AppLocaleManager.tr(
                        "Рецепт будет удалён с сервера. Локальная копия на устройстве останется нетронутой.",
                        "The recipe will be removed from the server. Your local copy remains untouched."
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteCloudConfirm = false
                        val cId = recipe.cloudId ?: return@Button
                        scope.launch {
                            isUploading = true
                            val res = repository.deleteCloudRecipe(cId)
                            if (res.isSuccess || (res.exceptionOrNull() as? ApiException)?.httpCode == 404) {
                                repository.handleRecipe404(cId)
                                liveRecipe = liveRecipe.copy(recipe = recipe.copy(cloudId = null, cloudAccessCode = null))
                                onCloudUpdated()
                                Toast.makeText(
                                    context,
                                    AppLocaleManager.tr("Удалено из облака", "Removed from cloud"),
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                Toast.makeText(
                                    context,
                                    res.exceptionOrNull()?.localizedMessage ?: AppLocaleManager.tr("Ошибка удаления", "Delete error"),
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                            isUploading = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(AppLocaleManager.tr("Удалить с сервера", "Delete from server"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteCloudConfirm = false }) {
                    Text(AppLocaleManager.tr("Отмена", "Cancel"))
                }
            }
        )
    }

    LaunchedEffect(hyDownloadState, waitingHyAutoRetry) {
        if (waitingHyAutoRetry && hyDownloadState is com.aetnox.cooking.domain.translation.HyModelDownloadState.Completed) {
            waitingHyAutoRetry = false
            needsAiSetup = false
            aiRetryPromptMessage = null
            Toast.makeText(
                context,
                AppLocaleManager.tr("ИИ-модель скачана, повторяем выгрузку!", "AI model downloaded, retrying upload!"),
                Toast.LENGTH_SHORT
            ).show()
            launchCloudUpload(isUpdate = aiRetryIsUpdate, useAi = true)
        } else if (waitingHyAutoRetry && hyDownloadState is com.aetnox.cooking.domain.translation.HyModelDownloadState.Error) {
            waitingHyAutoRetry = false
        }
    }

    if (aiRetryPromptMessage != null) {
        val hyModelConfig = remember { HyTranslationModelManager.getModelConfig(context) }
        val hasAnyAi = RecipeTranslator.hasClientAiTranslator(context)
        AlertDialog(
            onDismissRequest = {
                if (!isUploading) {
                    aiRetryPromptMessage = null
                    needsAiSetup = false
                    waitingHyAutoRetry = false
                }
            },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MochiAiIcon(size = 24.dp)
                    Text(
                        text = if (needsAiSetup || !hasAnyAi) {
                            AppLocaleManager.tr("Нужен клиентский ИИ", "Client AI Translator")
                        } else {
                            AppLocaleManager.tr("Повторить через ИИ?", "Retry with AI?")
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = aiRetryPromptMessage ?: "",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (needsAiSetup || !hasAnyAi) {
                        Text(
                            text = AppLocaleManager.tr(
                                "Вы можете скачать локальную ИИ-модель HY-MT (~${(hyModelConfig.sizeBytes / (1024 * 1024)).coerceAtLeast(1)} МБ) прямо сейчас или указать ключ Gemini API в Настройках → ИИ и сеть (лаб.).",
                                "You can download the local HY-MT AI model (~${(hyModelConfig.sizeBytes / (1024 * 1024)).coerceAtLeast(1)} MB) right here or add a Gemini API key in Settings → AI & Network (Lab)."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = AppLocaleManager.tr(
                                "Клиентский ИИ аккуратно переведёт редкие названия и теги (например, «Медовик» или «Профитроли») и сразу повторит выгрузку.",
                                "Client AI will translate tricky dish names and tags and immediately retry uploading."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isDownloadingHyAi) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (hyDownloadState is com.aetnox.cooking.domain.translation.HyModelDownloadState.Verifying) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                Text(
                                    text = AppLocaleManager.tr("Проверка SHA-256…", "Verifying SHA-256…"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                LinearProgressIndicator(
                                    progress = { hyAiDownloadProgress },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = AppLocaleManager.tr(
                                        "Скачивание ИИ-модели: ${(hyAiDownloadProgress * 100).toInt()}% (можно закрыть — продолжится в фоне)",
                                        "Downloading AI model: ${(hyAiDownloadProgress * 100).toInt()}% (safe to close — continues in background)"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    } else if (hyDownloadState is com.aetnox.cooking.domain.translation.HyModelDownloadState.Error) {
                        Text(
                            text = (hyDownloadState as com.aetnox.cooking.domain.translation.HyModelDownloadState.Error).message,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                if (hasAnyAi && !needsAiSetup) {
                    Button(
                        onClick = {
                            aiRetryPromptMessage = null
                            launchCloudUpload(isUpdate = aiRetryIsUpdate, useAi = true)
                        },
                        enabled = !isUploading,
                        shape = CircleShape
                    ) {
                        MochiAiIcon(size = 18.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(AppLocaleManager.tr("Повторить через ИИ", "Retry with AI"))
                    }
                } else {
                    Button(
                        onClick = {
                            waitingHyAutoRetry = true
                            HyTranslationModelManager.startBackgroundDownload(context)
                        },
                        enabled = !isDownloadingHyAi,
                        shape = CircleShape
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (isDownloadingHyAi) AppLocaleManager.tr("Скачивание...", "Downloading...")
                            else if (HyTranslationModelManager.getPartialDownloadSize(context) > 1024L) AppLocaleManager.tr("Продолжить загрузку", "Resume download")
                            else AppLocaleManager.tr("Скачать ИИ-модель", "Download AI model")
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        aiRetryPromptMessage = null
                        needsAiSetup = false
                        waitingHyAutoRetry = false
                    }
                ) {
                    Text(
                        if (isDownloadingHyAi) AppLocaleManager.tr("Свернуть", "Hide")
                        else AppLocaleManager.tr("Отмена", "Cancel")
                    )
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MultiRecipeBatchDialog(
    recipes: List<RecipeWithDetails>,
    repository: RecipeRepository,
    initialMode: BatchActionMode = BatchActionMode.PRINT,
    preselectedIds: Set<Long> = emptySet(),
    onCloudUpdated: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val nothing = isNothingTheme

    var activeMode by remember(initialMode) { mutableStateOf(initialMode) }
    var searchQuery by remember { mutableStateOf("") }

    // Map of recipeId -> chosen servings (presence in map = selected)
    val selectedServingsMap = remember {
        mutableStateMapOf<Long, Double>().apply {
            val cartServings = CartManager.recipeServings
            val initialIds = preselectedIds.ifEmpty { emptySet() }
            recipes.filter { it.recipe.id in initialIds }.forEach { item ->
                val defaultServ = cartServings[item.recipe.id] ?: item.recipe.baseServings
                put(item.recipe.id, defaultServ.coerceAtLeast(0.5))
            }
        }
    }

    val filteredRecipes = remember(recipes, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) recipes
        else recipes.filter { r ->
            r.recipe.title.contains(q, ignoreCase = true) ||
                r.tags.any { it.name.contains(q, ignoreCase = true) }
        }
    }

    val selectedItems = remember(recipes, selectedServingsMap.toMap()) {
        recipes.mapNotNull { details ->
            val serv = selectedServingsMap[details.recipe.id] ?: return@mapNotNull null
            PrintRecipeItem(details, serv)
        }
    }

    // Print options
    var printEcoMode by remember { mutableStateOf(true) }
    var printOnePerPage by remember { mutableStateOf(true) }
    var printTwoCols by remember { mutableStateOf(true) }
    var printChefAndNotes by remember { mutableStateOf(true) }
    var printNutrition by remember { mutableStateOf(false) }
    var printToc by remember { mutableStateOf(true) }

    // Text options
    var textStyle by remember { mutableStateOf(RecipeTextStyle.MESSENGER) }
    var textCheckboxes by remember { mutableStateOf(false) }

    // JSON options
    var prettyJson by remember { mutableStateOf(true) }

    // Cloud batch state
    val session by remember { SessionManager.getSessionFlow(context) }.collectAsState(initial = null)
    val startupState by AppStartupManager.startupState.collectAsState()
    var batchPrivateUpload by remember { mutableStateOf(false) }
    var isBatchUploading by remember { mutableStateOf(false) }
    var batchProgressText by remember { mutableStateOf<String?>(null) }
    var failedAiItems by remember { mutableStateOf<List<PrintRecipeItem>>(emptyList()) }
    var batchNeedsAiSetup by remember { mutableStateOf(false) }
    var waitingBatchHyRetry by remember { mutableStateOf(false) }
    val batchHyState by HyTranslationModelManager.downloadState.collectAsState()
    val isBatchDownloadingHy = batchHyState is com.aetnox.cooking.domain.translation.HyModelDownloadState.Downloading ||
        batchHyState is com.aetnox.cooking.domain.translation.HyModelDownloadState.Verifying
    val batchHyProgress = (batchHyState as? com.aetnox.cooking.domain.translation.HyModelDownloadState.Downloading)?.progress ?: 0f

    fun runBatchUpload(itemsToUpload: List<PrintRecipeItem>, useAi: Boolean) {
        scope.launch {
            isBatchUploading = true
            batchNeedsAiSetup = false
            val repo = BackendRepository(context.applicationContext)
            var okCount = 0
            var failCount = 0
            val failedTitles = mutableListOf<String>()
            val nextFailedAi = mutableListOf<PrintRecipeItem>()
            var hitAiUnavailable = false
            val total = itemsToUpload.size
            AppLogger.i("CloudUpload", "Batch upload start: total=$total, isPublic=${!batchPrivateUpload}, useAi=$useAi")
            itemsToUpload.forEachIndexed { idx, item ->
                val details = item.recipeWithDetails
                val r = details.recipe
                batchProgressText = AppLocaleManager.tr(
                    if (useAi) "ИИ-выгрузка ${idx + 1} из $total: ${r.title}" else "Выгрузка ${idx + 1} из $total: ${r.title}",
                    if (useAi) "AI upload ${idx + 1} of $total: ${r.title}" else "Uploading ${idx + 1} of $total: ${r.title}"
                )
                val payload = RecipeExporter.exportSingleRecipeToJson(details, prettyPrint = false)
                if (!useAi) {
                    val langCheck = MlKitLanguageManager.checkRecipeUploadLanguageReady(
                        context = context.applicationContext,
                        title = r.title,
                        tags = details.tags.map { it.name },
                        ingredientNames = details.ingredients.map { it.name }
                    )
                    if (langCheck is UploadLangStatus.NeedsEnModel) {
                        AppLogger.i("CloudUpload", "Batch [${idx + 1}/$total] '${r.title}': downloading ML Kit model '${langCheck.detectedLang}'")
                        MlKitLanguageManager.downloadModel(langCheck.detectedLang).onFailure { dlErr ->
                            AppLogger.e("CloudUpload", "Batch [${idx + 1}/$total] '${r.title}': failed to download model '${langCheck.detectedLang}'", dlErr)
                        }
                        MlKitLanguageManager.downloadModel("en")
                    }
                }
                val targetId = r.cloudId?.ifBlank { null } ?: r.recipeId
                AppLogger.d("CloudUpload", "Batch [${idx + 1}/$total] '${r.title}' (localId=${r.id}, targetId=$targetId, ing=${details.ingredients.size}, steps=${details.steps.size}, tags=${details.tags.size}, useAi=$useAi)")
                val res = repo.uploadRecipe(
                    recipeId = targetId,
                    payloadJson = payload,
                    isPublic = !batchPrivateUpload,
                    preferAiTranslation = useAi
                )
                res.onSuccess { resp ->
                    AppLogger.i("CloudUpload", "Batch [${idx + 1}/$total] ok: '${r.title}' -> ${resp.recipeId}")
                    repository.updateRecipeCloudInfo(r.id, resp.recipeId, resp.accessCode)
                    okCount++
                }.onFailure { err ->
                    failCount++
                    val apiErr = err as? ApiException
                    val codeTag = apiErr?.let { "${it.httpCode}/${it.errorCode}" } ?: err.javaClass.simpleName
                    AppLogger.e("CloudUpload", "Batch [${idx + 1}/$total] failed: '${r.title}' (localId=${r.id}, targetId=$targetId, err=$codeTag)", err)
                    failedTitles.add("${r.title} (${err.localizedMessage ?: codeTag})")
                    if (apiErr?.errorCode == "ENGLISH_SEARCH_INDEX_REQUIRED" || apiErr?.errorCode == "MLKIT_PACK_REQUIRED") {
                        nextFailedAi.add(item)
                    } else if (apiErr?.errorCode == "AI_TRANSLATION_UNAVAILABLE") {
                        nextFailedAi.add(item)
                        hitAiUnavailable = true
                    }
                }
            }
            AppLogger.i("CloudUpload", "Batch upload finished: ok=$okCount, failed=$failCount, aiRetryCandidates=${nextFailedAi.size}")
            failedAiItems = nextFailedAi
            batchNeedsAiSetup = hitAiUnavailable
            runCatching { repo.getUserStatus(forceRefresh = true) }
            onCloudUpdated()
            isBatchUploading = false
            batchProgressText = if (failCount == 0) {
                AppLocaleManager.tr("Выгружено рецептов: $okCount", "Uploaded recipes: $okCount")
            } else {
                val detailsSummary = failedTitles.take(3).joinToString("; ")
                val tail = if (failedTitles.size > 3) " ..." else ""
                AppLocaleManager.tr(
                    "Выгружено: $okCount, ошибок: $failCount ($detailsSummary$tail)",
                    "Uploaded: $okCount, failed: $failCount ($detailsSummary$tail)"
                )
            }
        }
    }

    val saveBatchJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null && selectedItems.isNotEmpty()) {
            val selectedDetails = selectedItems.map { it.recipeWithDetails }
            val jsonContent = if (selectedDetails.size == 1) {
                RecipeExporter.exportSingleRecipeToJson(selectedDetails[0], prettyPrint = prettyJson)
            } else {
                RecipeExporter.exportMultipleRecipesToJson(selectedDetails, prettyPrint = prettyJson)
            }
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(jsonContent.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                Toast.makeText(
                    context,
                    AppLocaleManager.tr("Файл .json сохранён", ".json file saved"),
                    Toast.LENGTH_SHORT
                ).show()
            }.onFailure { err ->
                Toast.makeText(
                    context,
                    AppLocaleManager.tr("Ошибка сохранения: ", "Save error: ") + (err.localizedMessage ?: ""),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(if (nothing) NdTokens.CardRadius else 24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = if (nothing) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
            tonalElevation = if (nothing) 0.dp else 4.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 680.dp)
                .heightIn(max = 820.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (activeMode) {
                                BatchActionMode.PRINT -> AppLocaleManager.tr("Подготовка к печати (A4)", "Print Preparation (A4)")
                                BatchActionMode.TEXT -> AppLocaleManager.tr("Сборка текста рецептов", "Formatted Text Builder")
                                BatchActionMode.JSON -> AppLocaleManager.tr("Экспорт в JSON", "JSON Export")
                                BatchActionMode.CLOUD -> AppLocaleManager.tr("Выгрузка рецептов в сеть", "Upload Recipes to Cloud")
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = AppLocaleManager.tr(
                                "Выбрано: ${selectedItems.size} из ${recipes.size}",
                                "Selected: ${selectedItems.size} of ${recipes.size}"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = AppLocaleManager.tr("Закрыть", "Close"))
                    }
                }

                // Mode tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AdaptiveFilterPill(
                        selected = activeMode == BatchActionMode.PRINT,
                        onClick = { activeMode = BatchActionMode.PRINT },
                        leadingIcon = { Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = { Text(AppLocaleManager.tr("Печать A4", "Print A4"), style = MaterialTheme.typography.labelSmall) }
                    )
                    AdaptiveFilterPill(
                        selected = activeMode == BatchActionMode.TEXT,
                        onClick = { activeMode = BatchActionMode.TEXT },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = { Text(AppLocaleManager.tr("Текст", "Text"), style = MaterialTheme.typography.labelSmall) }
                    )
                    AdaptiveFilterPill(
                        selected = activeMode == BatchActionMode.JSON,
                        onClick = { activeMode = BatchActionMode.JSON },
                        leadingIcon = { Icon(Icons.Default.DataObject, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = { Text("JSON", style = MaterialTheme.typography.labelSmall) }
                    )
                    AdaptiveFilterPill(
                        selected = activeMode == BatchActionMode.CLOUD,
                        onClick = { activeMode = BatchActionMode.CLOUD },
                        leadingIcon = { Icon(Icons.Default.Cloud, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = { Text(AppLocaleManager.tr("В сеть", "Cloud"), style = MaterialTheme.typography.labelSmall) }
                    )
                }

                // Search & quick select
                AdaptiveTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(AppLocaleManager.tr("Поиск рецепта...", "Search recipe...")) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AdaptiveFilterPill(
                        selected = false,
                        onClick = {
                            val cartServ = CartManager.recipeServings
                            filteredRecipes.forEach { r ->
                                if (!selectedServingsMap.containsKey(r.recipe.id)) {
                                    selectedServingsMap[r.recipe.id] = (cartServ[r.recipe.id] ?: r.recipe.baseServings).coerceAtLeast(0.5)
                                }
                            }
                        },
                        label = { Text(AppLocaleManager.tr("Выбрать все", "Select all"), style = MaterialTheme.typography.labelSmall) }
                    )
                    AdaptiveFilterPill(
                        selected = false,
                        onClick = {
                            val cartServ = CartManager.recipeServings
                            recipes.filter { it.recipe.isFavorite }.forEach { r ->
                                selectedServingsMap[r.recipe.id] = (cartServ[r.recipe.id] ?: r.recipe.baseServings).coerceAtLeast(0.5)
                            }
                        },
                        label = { Text(AppLocaleManager.tr("+ Избранные", "+ Favorites"), style = MaterialTheme.typography.labelSmall) }
                    )
                    AdaptiveFilterPill(
                        selected = false,
                        onClick = {
                            val cartServ = CartManager.recipeServings
                            recipes.filter { it.recipe.isInCart }.forEach { r ->
                                selectedServingsMap[r.recipe.id] = (cartServ[r.recipe.id] ?: r.recipe.baseServings).coerceAtLeast(0.5)
                            }
                        },
                        label = { Text(AppLocaleManager.tr("+ Из корзины", "+ In cart"), style = MaterialTheme.typography.labelSmall) }
                    )
                    if (selectedServingsMap.isNotEmpty()) {
                        AdaptiveFilterPill(
                            selected = false,
                            onClick = { selectedServingsMap.clear() },
                            label = { Text(AppLocaleManager.tr("Сбросить", "Clear"), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                // Recipe checklist
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = true)
                        .heightIn(min = 160.dp)
                ) {
                    if (filteredRecipes.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = AppLocaleManager.tr("Нет подходящих рецептов", "No matching recipes"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(filteredRecipes, key = { it.recipe.id }) { details ->
                                val r = details.recipe
                                val currentServ = selectedServingsMap[r.id]
                                val isSelected = currentServ != null
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = {
                                        if (isSelected) {
                                            selectedServingsMap.remove(r.id)
                                        } else {
                                            val defaultServ = CartManager.recipeServings[r.id] ?: r.baseServings
                                            selectedServingsMap[r.id] = defaultServ.coerceAtLeast(0.5)
                                        }
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = isSelected,
                                            onCheckedChange = { checked ->
                                                if (checked) {
                                                    val defaultServ = CartManager.recipeServings[r.id] ?: r.baseServings
                                                    selectedServingsMap[r.id] = defaultServ.coerceAtLeast(0.5)
                                                } else {
                                                    selectedServingsMap.remove(r.id)
                                                }
                                            }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = r.title.ifBlank { AppLocaleManager.tr("Без названия", "Untitled") },
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val totalMin = r.prepTimeMinutes + r.cookTimeMinutes
                                            val metaParts = buildList {
                                                if (totalMin > 0) add("$totalMin ${AppLocaleManager.tr("мин", "min")}")
                                                add("${details.ingredients.size} ${AppLocaleManager.tr("ингр.", "ingr.")}")
                                                if (!r.cloudId.isNullOrBlank()) add(AppLocaleManager.tr("в облаке", "in cloud"))
                                            }
                                            Text(
                                                text = metaParts.joinToString(" • "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (currentServ != null && r.servingsEnabled && (activeMode == BatchActionMode.PRINT || activeMode == BatchActionMode.TEXT)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(
                                                    onClick = {
                                                        selectedServingsMap[r.id] = (currentServ - 1.0).coerceAtLeast(0.5)
                                                    },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                                                }
                                                Text(
                                                    text = UnitConverter.formatAmount(currentServ, AppLocaleManager.tr("шт", "pcs")),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                IconButton(
                                                    onClick = {
                                                        selectedServingsMap[r.id] = (currentServ + 1.0).coerceAtMost(99.0)
                                                    },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Mode-specific options
                when (activeMode) {
                    BatchActionMode.PRINT -> {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AdaptiveFilterPill(
                                selected = printEcoMode,
                                onClick = { printEcoMode = !printEcoMode },
                                label = {
                                    Text(
                                        if (printEcoMode) AppLocaleManager.tr("Eco Ч/Б", "Eco B&W") else AppLocaleManager.tr("Цветная", "Color"),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                            AdaptiveFilterPill(
                                selected = printOnePerPage,
                                onClick = { printOnePerPage = !printOnePerPage },
                                label = {
                                    Text(
                                        if (printOnePerPage) AppLocaleManager.tr("1 рецепт = 1 стр.", "1 recipe/page") else AppLocaleManager.tr("Компактно подряд", "Compact flow"),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                            AdaptiveFilterPill(
                                selected = printTwoCols,
                                onClick = { printTwoCols = !printTwoCols },
                                label = { Text(AppLocaleManager.tr("2 колонки ингр.", "2-col ingr."), style = MaterialTheme.typography.labelSmall) }
                            )
                            AdaptiveFilterPill(
                                selected = printChefAndNotes,
                                onClick = { printChefAndNotes = !printChefAndNotes },
                                label = { Text(AppLocaleManager.tr("Заметки и шеф", "Notes & chef"), style = MaterialTheme.typography.labelSmall) }
                            )
                            AdaptiveFilterPill(
                                selected = printNutrition,
                                onClick = { printNutrition = !printNutrition },
                                label = { Text(AppLocaleManager.tr("КБЖУ", "Nutrition"), style = MaterialTheme.typography.labelSmall) }
                            )
                            if (selectedItems.size > 1) {
                                AdaptiveFilterPill(
                                    selected = printToc,
                                    onClick = { printToc = !printToc },
                                    label = { Text(AppLocaleManager.tr("Оглавление", "Contents"), style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        Button(
                            onClick = {
                                RecipePrintHelper.printRecipes(
                                    context = context,
                                    items = selectedItems,
                                    options = PrintOptions(
                                        isEcoMode = printEcoMode,
                                        oneRecipePerPage = printOnePerPage,
                                        twoColumnIngredients = printTwoCols,
                                        includeIngredients = true,
                                        includeSteps = true,
                                        includeChefSheetAndNotes = printChefAndNotes,
                                        includeNutrition = printNutrition,
                                        includeTableOfContents = printToc
                                    )
                                )
                            },
                            enabled = selectedItems.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth(),
                            shape = CircleShape
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                AppLocaleManager.tr(
                                    "Печать / Сохранить в PDF (${selectedItems.size})",
                                    "Print / Save PDF (${selectedItems.size})"
                                )
                            )
                        }
                    }

                    BatchActionMode.TEXT -> {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AdaptiveFilterPill(
                                selected = textStyle == RecipeTextStyle.MESSENGER,
                                onClick = { textStyle = RecipeTextStyle.MESSENGER },
                                label = { Text(AppLocaleManager.tr("Красивый", "Formatted"), style = MaterialTheme.typography.labelSmall) }
                            )
                            AdaptiveFilterPill(
                                selected = textStyle == RecipeTextStyle.MARKDOWN,
                                onClick = { textStyle = RecipeTextStyle.MARKDOWN },
                                label = { Text("Markdown", style = MaterialTheme.typography.labelSmall) }
                            )
                            AdaptiveFilterPill(
                                selected = textStyle == RecipeTextStyle.COMPACT,
                                onClick = { textStyle = RecipeTextStyle.COMPACT },
                                label = { Text(AppLocaleManager.tr("Компактный", "Compact"), style = MaterialTheme.typography.labelSmall) }
                            )
                            AdaptiveFilterPill(
                                selected = textCheckboxes,
                                onClick = { textCheckboxes = !textCheckboxes },
                                label = { Text(AppLocaleManager.tr("Чекбоксы ☐", "Checkboxes ☐"), style = MaterialTheme.typography.labelSmall) }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val txt = RecipeExporter.formatMultipleRecipesText(
                                        items = selectedItems.map { it.recipeWithDetails to it.servings },
                                        options = RecipeTextFormatOptions(style = textStyle, useCheckboxes = textCheckboxes)
                                    )
                                    clipboard.setText(AnnotatedString(txt))
                                    Toast.makeText(
                                        context,
                                        AppLocaleManager.tr("Скопировано рецептов: ${selectedItems.size}", "Copied recipes: ${selectedItems.size}"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                enabled = selectedItems.isNotEmpty(),
                                modifier = Modifier.weight(1f),
                                shape = CircleShape
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(AppLocaleManager.tr("Копировать", "Copy"))
                            }
                            Button(
                                onClick = {
                                    val txt = RecipeExporter.formatMultipleRecipesText(
                                        items = selectedItems.map { it.recipeWithDetails to it.servings },
                                        options = RecipeTextFormatOptions(style = textStyle, useCheckboxes = textCheckboxes)
                                    )
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, txt)
                                    }
                                    context.startActivity(
                                        Intent.createChooser(
                                            sendIntent,
                                            AppLocaleManager.tr("Поделиться рецептами", "Share recipes")
                                        )
                                    )
                                },
                                enabled = selectedItems.isNotEmpty(),
                                modifier = Modifier.weight(1f),
                                shape = CircleShape
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(AppLocaleManager.tr("Поделиться", "Share"))
                            }
                        }
                    }

                    BatchActionMode.JSON -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = AppLocaleManager.tr("Форматировать с отступами (Pretty JSON)", "Pretty-print JSON"),
                                style = MaterialTheme.typography.bodySmall
                            )
                            Switch(checked = prettyJson, onCheckedChange = { prettyJson = it })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val list = selectedItems.map { it.recipeWithDetails }
                                    val jsonContent = if (list.size == 1) {
                                        RecipeExporter.exportSingleRecipeToJson(list[0], prettyPrint = prettyJson)
                                    } else {
                                        RecipeExporter.exportMultipleRecipesToJson(list, prettyPrint = prettyJson)
                                    }
                                    clipboard.setText(AnnotatedString(jsonContent))
                                    Toast.makeText(
                                        context,
                                        AppLocaleManager.tr("JSON скопирован", "JSON copied"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                enabled = selectedItems.isNotEmpty(),
                                modifier = Modifier.weight(1f),
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(AppLocaleManager.tr("Копировать", "Copy"), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    val prefix = if (selectedItems.size == 1) {
                                        selectedItems[0].recipeWithDetails.recipe.title
                                            .replace(Regex("[^a-zA-Zа-яА-Я0-9_-]"), "_")
                                            .take(28)
                                            .ifBlank { "recipe" }
                                    } else {
                                        "Cookin_${selectedItems.size}_recipes"
                                    }
                                    saveBatchJsonLauncher.launch("$prefix.json")
                                },
                                enabled = selectedItems.isNotEmpty(),
                                modifier = Modifier.weight(1f),
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(AppLocaleManager.tr("Сохранить", "Save"), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                            Button(
                                onClick = {
                                    val list = selectedItems.map { it.recipeWithDetails }
                                    val uri = if (list.size == 1) {
                                        RecipeExporter.createRecipeShareFileUri(context, list[0])
                                    } else {
                                        RecipeExporter.createRecipesBatchShareFileUri(context, list)
                                    }
                                    if (uri != null) {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/json"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(
                                            Intent.createChooser(
                                                shareIntent,
                                                AppLocaleManager.tr("Отправить JSON", "Share JSON")
                                            )
                                        )
                                    }
                                },
                                enabled = selectedItems.isNotEmpty(),
                                modifier = Modifier.weight(1f),
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(AppLocaleManager.tr("Файл", "File"), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                        }
                    }

                    BatchActionMode.CLOUD -> {
                        val hasSession = !session?.sessionToken.isNullOrBlank()
                        val publishMaint = AppStartupManager.maintenanceBlockReason("cloud_publish")
                        if (!hasSession) {
                            InlineGoogleSignInPrompt(
                                googleAuthEnabled = startupState.googleAuthEnabled,
                                configFetchFailed = startupState.configFetchFailed,
                                onSignedIn = { onCloudUpdated() }
                            )
                        } else if (publishMaint != null) {
                            Text(
                                text = publishMaint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AdaptiveFilterPill(
                                selected = !batchPrivateUpload,
                                onClick = { batchPrivateUpload = false },
                                label = { Text(AppLocaleManager.tr("Публичные", "Public"), style = MaterialTheme.typography.labelSmall) }
                            )
                            AdaptiveFilterPill(
                                selected = batchPrivateUpload,
                                onClick = { batchPrivateUpload = true },
                                label = { Text(AppLocaleManager.tr("Только по коду", "Code only"), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        if (batchProgressText != null) {
                            Text(
                                text = batchProgressText!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Button(
                            onClick = {
                                failedAiItems = emptyList()
                                runBatchUpload(selectedItems, useAi = false)
                            },
                            enabled = selectedItems.isNotEmpty() &&
                                hasSession &&
                                startupState.isOnline &&
                                publishMaint == null &&
                                !isBatchUploading &&
                                !isBatchDownloadingHy,
                            modifier = Modifier.fillMaxWidth(),
                            shape = CircleShape
                        ) {
                            if (isBatchUploading) {
                                CookinLoadingIndicator(modifier = Modifier.size(18.dp))
                            } else {
                                Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    AppLocaleManager.tr(
                                        "Выгрузить выбранные (${selectedItems.size})",
                                        "Upload selected (${selectedItems.size})"
                                    )
                                )
                            }
                        }

                        LaunchedEffect(batchHyState, waitingBatchHyRetry) {
                            if (waitingBatchHyRetry && batchHyState is com.aetnox.cooking.domain.translation.HyModelDownloadState.Completed) {
                                waitingBatchHyRetry = false
                                batchNeedsAiSetup = false
                                if (failedAiItems.isNotEmpty() && !isBatchUploading) {
                                    runBatchUpload(failedAiItems, useAi = true)
                                }
                            } else if (waitingBatchHyRetry && batchHyState is com.aetnox.cooking.domain.translation.HyModelDownloadState.Error) {
                                waitingBatchHyRetry = false
                            }
                        }
                        if (failedAiItems.isNotEmpty() && !isBatchUploading) {
                            val hasClientAi = RecipeTranslator.hasClientAiTranslator(context)
                            val hyModelConfig = remember { HyTranslationModelManager.getModelConfig(context) }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (batchNeedsAiSetup || !hasClientAi) {
                                            AppLocaleManager.tr(
                                                "Для ${failedAiItems.size} рец. не хватило словаря ML Kit. Скачайте локальную ИИ-модель (~${(hyModelConfig.sizeBytes / (1024 * 1024)).coerceAtLeast(1)} МБ) или задайте ключ Gemini API в Настройках.",
                                                "ML Kit couldn't translate ${failedAiItems.size} recipe(s). Download local HY-MT AI (~${(hyModelConfig.sizeBytes / (1024 * 1024)).coerceAtLeast(1)} MB) or set a Gemini API key in Settings."
                                            )
                                        } else {
                                            AppLocaleManager.tr(
                                                "Локальный переводчик не справился с ${failedAiItems.size} рец. Повторить через клиентский ИИ?",
                                                "Local translator failed on ${failedAiItems.size} recipe(s). Retry with client AI?"
                                            )
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    if (isBatchDownloadingHy) {
                                        LinearProgressIndicator(
                                            progress = { batchHyProgress },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Text(
                                            text = AppLocaleManager.tr(
                                                "Скачивание ИИ-модели: ${(batchHyProgress * 100).toInt()}%",
                                                "Downloading AI model: ${(batchHyProgress * 100).toInt()}%"
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    NDPill(
                                        text = if (hasClientAi && !batchNeedsAiSetup) {
                                            AppLocaleManager.tr(
                                                "Повторить через ИИ (${failedAiItems.size})",
                                                "Retry with AI (${failedAiItems.size})"
                                            )
                                        } else if (isBatchDownloadingHy) {
                                            AppLocaleManager.tr("Скачивание...", "Downloading...")
                                        } else {
                                            AppLocaleManager.tr(
                                                "Скачать ИИ-модель и повторить",
                                                "Download AI model & retry"
                                            )
                                        },
                                        icon = if (hasClientAi && !batchNeedsAiSetup) null else Icons.Default.Download,
                                        drawableRes = if (hasClientAi && !batchNeedsAiSetup) com.aetnox.cooking.R.drawable.ic_mochi_ai else null,
                                        filled = true,
                                        small = true,
                                        enabled = !isBatchDownloadingHy,
                                        onClick = {
                                            if (hasClientAi && !batchNeedsAiSetup) {
                                                runBatchUpload(failedAiItems, useAi = true)
                                            } else {
                                                waitingBatchHyRetry = true
                                                HyTranslationModelManager.startBackgroundDownload(context)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineGoogleSignInPrompt(
    googleAuthEnabled: Boolean,
    configFetchFailed: Boolean,
    onSignedIn: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isSigningIn by remember { mutableStateOf(false) }

    LaunchedEffect(googleAuthEnabled, configFetchFailed) {
        if (!googleAuthEnabled && configFetchFailed) {
            AppStartupManager.refreshAppConfig(context)
        }
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = AppLocaleManager.tr(
                    "Чтобы выгружать рецепты в сеть, войдите в Google-аккаунт.",
                    "Sign in with your Google account to upload recipes to the cloud."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            if (googleAuthEnabled) {
                var showLoginOptionsDialog by remember { mutableStateOf(false) }

                NDPill(
                    text = if (isSigningIn) {
                        AppLocaleManager.tr("Вход...", "Signing in...")
                    } else {
                        AppLocaleManager.tr("Войти", "Sign in")
                    },
                    icon = Icons.Default.Cloud,
                    filled = true,
                    small = true,
                    enabled = !isSigningIn,
                    onClick = { showLoginOptionsDialog = true }
                )
                
                if (showLoginOptionsDialog) {
                    LoginOptionsDialog(
                        isSigningIn = isSigningIn,
                        onDismissRequest = { showLoginOptionsDialog = false },
                        onGoogleSignIn = {
                            scope.launch {
                                isSigningIn = true
                                val helper = GoogleAuthHelper(context)
                                val googleRes = helper.signInWithGoogle()
                                googleRes.onSuccess { account ->
                                    val repo = BackendRepository(context.applicationContext)
                                    val authRes = repo.authWithGoogle(account.idToken, account.email)
                                    authRes.onSuccess {
                                        Toast.makeText(
                                            context,
                                            AppLocaleManager.tr("Выполнен вход: ${account.email}", "Signed in: ${account.email}"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        showLoginOptionsDialog = false
                                        onSignedIn()
                                    }.onFailure { err ->
                                        Toast.makeText(
                                            context,
                                            err.localizedMessage ?: AppLocaleManager.tr("Ошибка авторизации", "Sign-in error"),
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }.onFailure { err ->
                                    Toast.makeText(
                                        context,
                                        err.localizedMessage ?: AppLocaleManager.tr("Вход отменён", "Sign-in cancelled"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                                isSigningIn = false
                            }
                        }
                    )
                }
            } else {
                Text(
                    text = AppLocaleManager.tr(
                        "Вход через Google временно отключён на сервере.",
                        "Google Sign-In is temporarily disabled on the server."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

