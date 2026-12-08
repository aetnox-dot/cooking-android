package com.aetnox.cooking.ui.screen

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Reorder
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import com.aetnox.cooking.ui.theme.AlertDialog
import com.aetnox.cooking.ui.theme.AssistChip
import com.aetnox.cooking.ui.theme.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import com.aetnox.cooking.ui.theme.FilterChip
import androidx.compose.material3.Icon
import com.aetnox.cooking.ui.theme.IconButton
import androidx.compose.material3.MaterialTheme
import com.aetnox.cooking.ui.theme.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import com.aetnox.cooking.ui.theme.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import com.aetnox.cooking.ui.theme.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import com.aetnox.cooking.ui.theme.CookinCenteredScreenBox
import com.aetnox.cooking.ui.theme.LocalCookinWindowLayout
import com.aetnox.cooking.ui.theme.NdTokens
import com.aetnox.cooking.ui.theme.cookinCollapseOut
import com.aetnox.cooking.ui.theme.cookinExpandIn
import com.aetnox.cooking.ui.theme.cookinTogglePop
import com.aetnox.cooking.ui.theme.expressivePress
import com.aetnox.cooking.ui.theme.isNothingTheme
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.aetnox.cooking.domain.converter.UnitConverter
import com.aetnox.cooking.domain.net.ExperimentalSettingsManager
import com.aetnox.cooking.domain.parser.AiPromptTemplates
import com.aetnox.cooking.ui.component.AiGenerationProgressBox
import com.aetnox.cooking.ui.util.AppLocaleManager
import com.aetnox.cooking.ui.util.FullscreenMediaDialog
import com.aetnox.cooking.ui.util.MediaViewerUtils
import com.aetnox.cooking.ui.viewmodel.IngredientUiItem
import com.aetnox.cooking.ui.viewmodel.RecipeEditViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RecipeEditScreen(
    viewModel: RecipeEditViewModel,
    onNavigateBack: () -> Unit,
    onRecipeSaved: (Long) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val windowLayout = LocalCookinWindowLayout.current
    val scrollState = rememberScrollState()
    val rightScrollState = rememberScrollState()
    val draftScrollState = rememberScrollState()

    var focusedStepIndex by rememberSaveable { mutableIntStateOf(0) }
    var newTagInput by rememberSaveable { mutableStateOf("") }
    var selectedFullscreenMediaUri by rememberSaveable { mutableStateOf<String?>(null) }
    var showGeminiDialog by rememberSaveable { mutableStateOf(false) }
    val isAiDisabled = remember { ExperimentalSettingsManager.getSettings(context).aiDisabled }

    var showAddGroupDialog by rememberSaveable { mutableStateOf(false) }
    var newGroupInput by rememberSaveable { mutableStateOf("") }

    var showTimerEditorDialog by rememberSaveable { mutableStateOf(false) }
    var editingTimerStepIndex by rememberSaveable { mutableIntStateOf(-1) }
    var editingTimer by remember { mutableStateOf<com.aetnox.cooking.domain.timer.RecipeTimer?>(null) }

    var lastTrigger by remember { mutableLongStateOf(0L) }
    var showAiSuccessBanner by remember { mutableStateOf(false) }

    var showRecipeEditTour by remember(uiState.isLoaded, uiState.recipeId) {
        mutableStateOf(
            uiState.isLoaded &&
                uiState.recipeId <= 0L &&
                !com.aetnox.cooking.ui.util.OnboardingManager.isRecipeEditTourCompleted(context)
        )
    }
    val tourTargets = remember { mutableStateMapOf<com.aetnox.cooking.ui.component.RecipeEditTourTargetId, Rect>() }

    androidx.compose.runtime.LaunchedEffect(uiState.aiFillAnimationTrigger) {
        if (uiState.aiFillAnimationTrigger > 0L && uiState.aiFillAnimationTrigger != lastTrigger) {
            lastTrigger = uiState.aiFillAnimationTrigger
            showAiSuccessBanner = true
            delay(4000)
            showAiSuccessBanner = false
        }
    }

    // Native Modern Android Photo & Video Gallery Picker for Quick Draft
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris: List<Uri> ->
        uris.forEach { uri ->
            val persistentPath = MediaViewerUtils.saveUriToInternalStorage(context, uri)
            viewModel.addImageUri(persistentPath)
        }
    }

    // Media Picker for Step Illustrations
    var targetStepIndexForPicker by remember { mutableIntStateOf(-1) }
    val stepMediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris: List<Uri> ->
        if (targetStepIndexForPicker >= 0) {
            uris.forEach { uri ->
                val persistentPath = MediaViewerUtils.saveUriToInternalStorage(context, uri)
                viewModel.addStepImageUri(targetStepIndexForPicker, persistentPath)
            }
        }
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            if (!uiState.isLoaded) AppLocaleManager.tr("Загрузка рецепта", "Loading recipe") else if (uiState.recipeId > 0) AppLocaleManager.tr("Редактирование", "Edit Recipe") else AppLocaleManager.tr("Новый рецепт", "New Recipe"),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = AppLocaleManager.tr("Назад", "Back"))
                        }
                    },
                    actions = {
                        if (!isAiDisabled) {
                            Surface(
                                onClick = { showGeminiDialog = true },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .onGloballyPositioned {
                                        tourTargets[com.aetnox.cooking.ui.component.RecipeEditTourTargetId.AI_FILL] = it.boundsInRoot()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    com.aetnox.cooking.ui.component.MochiAiIcon(
                                        size = 18.dp,
                                        contentDescription = AppLocaleManager.tr("Заполнить с помощью ИИ", "Fill with AI")
                                    )
                                    Text(
                                        text = AppLocaleManager.tr("ИИ", "AI"),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                        Button(
                            onClick = {
                                if (!uiState.isQuickDraft && uiState.title.isBlank()) {
                                    Toast.makeText(context, AppLocaleManager.tr("Введите название блюда!", "Enter recipe title!"), Toast.LENGTH_SHORT).show()
                                } else {
                                    val isNew = uiState.recipeId <= 0L
                                    viewModel.saveRecipe(onSaved = { savedId ->
                                        if (isNew) {
                                            com.aetnox.cooking.domain.analytics.AnalyticsManager.recordEngagementAction(context)
                                        }
                                        onRecipeSaved(savedId)
                                    })
                                }
                            },
                            modifier = Modifier.padding(end = 8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            enabled = uiState.isLoaded && !uiState.isSaving
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = AppLocaleManager.tr("Сохранить", "Save"),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
                com.aetnox.cooking.ui.component.AdaptiveDivider()
            }
        },
        bottomBar = {
            if (!uiState.isQuickDraft && uiState.isLoaded) {
                val validIngsForBar = remember(uiState.ingredients) {
                    uiState.ingredients.filter { it.name.isNotBlank() }
                }
                var showIngPickerMenu by remember { mutableStateOf(false) }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding()
                        .navigationBarsPadding()
                ) {
                    Column {
                        com.aetnox.cooking.ui.component.AdaptiveDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box {
                                OutlinedButton(
                                    onClick = { showIngPickerMenu = true },
                                    enabled = validIngsForBar.isNotEmpty(),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = AppLocaleManager.tr("@ Ингредиент", "@ Ingredient"),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                DropdownMenu(
                                    expanded = showIngPickerMenu,
                                    onDismissRequest = { showIngPickerMenu = false }
                                ) {
                                    validIngsForBar.forEach { ing ->
                                        val label = if (ing.groupName.isNotBlank()) "${ing.name} (${ing.groupName})" else ing.name
                                        DropdownMenuItem(
                                            text = { Text("@$label") },
                                            onClick = {
                                                showIngPickerMenu = false
                                                viewModel.insertIngredientTokenIntoStep(
                                                    stepIndex = focusedStepIndex,
                                                    refId = ing.refId
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    editingTimerStepIndex = focusedStepIndex
                                    val stepText = uiState.steps.getOrNull(focusedStepIndex)?.instructionText.orEmpty()
                                    editingTimer = com.aetnox.cooking.domain.timer.TimerParser.parseTimers(stepText).firstOrNull()
                                    showTimerEditorDialog = true
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = AppLocaleManager.tr("Таймер", "Timer"),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Mode Selector Tabs
            PrimaryTabRow(selectedTabIndex = if (uiState.isQuickDraft) 1 else 0) {
                Tab(
                    selected = !uiState.isQuickDraft,
                    onClick = { viewModel.setQuickDraftMode(false) },
                    text = { Text(AppLocaleManager.tr("Визуальный редактор", "Visual Editor")) }
                )
                Tab(
                    selected = uiState.isQuickDraft,
                    onClick = { viewModel.setQuickDraftMode(true) },
                    text = { Text(AppLocaleManager.tr("Быстрый черновик", "Quick Draft")) }
                )
            }

            if (!uiState.isLoaded) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    com.aetnox.cooking.ui.theme.CookinLoadingIndicator()
                }
            } else {
            com.aetnox.cooking.ui.theme.CookinTabTransition(
                targetTab = if (uiState.isQuickDraft) 1 else 0,
                modifier = Modifier.weight(1f)
            ) { modeIdx ->
            val quickDraft = modeIdx == 1
            if (quickDraft) {
                // Quick Draft UI
                CookinCenteredScreenBox(maxWidth = 760.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(draftScrollState)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = AppLocaleManager.tr("Быстрый черновик", "Quick Draft"),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = AppLocaleManager.tr("Сохраняйте сырые заметки, ссылки, фото и видео на бегу. Рецепт автоматически получит статус «В планах».", "Save raw notes, links, photos and videos on the go. The recipe will automatically be set to 'Planned' status."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        com.aetnox.cooking.ui.component.AdaptiveTextField(
                            value = uiState.title,
                            onValueChange = { viewModel.updateTitle(it) },
                            label = { Text(AppLocaleManager.tr("Название блюда (опционально)", "Recipe title (optional)")) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        com.aetnox.cooking.ui.component.AdaptiveTextField(
                            value = uiState.rawNotes,
                            onValueChange = { viewModel.updateRawNotes(it) },
                            label = { Text(AppLocaleManager.tr("Свободные заметки / текст рецепта", "Free notes / recipe text")) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (windowLayout.isCompactHeight) 120.dp else 180.dp),
                            maxLines = 10
                        )

                    Button(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(AppLocaleManager.tr("Прикрепить фото / видео из галереи", "Attach photo / video from gallery"))
                    }

                    com.aetnox.cooking.ui.component.AdaptiveTextField(
                        value = uiState.sourceUrl,
                        onValueChange = { viewModel.updateSourceUrl(it) },
                        label = { Text(AppLocaleManager.tr("Ссылка на источник (URL)", "Source URL")) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    // Attached Images & Videos Section
                    if (uiState.imageUris.isNotEmpty()) {
                        Column {
                            Text(
                                text = "${AppLocaleManager.tr("Прикрепленные медиа", "Attached media")} (${uiState.imageUris.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                itemsIndexed(uiState.imageUris, key = { idx, uri -> "${idx}_$uri" }) { _, uriStr ->
                                    val isVideo = MediaViewerUtils.isVideoUri(uriStr, context)
                                    Box(
                                        modifier = Modifier
                                            .size(100.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { selectedFullscreenMediaUri = uriStr },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AsyncImage(
                                            model = uriStr,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        if (isVideo) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .background(Color.Black.copy(alpha = 0.6f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Default.PlayArrow,
                                                    contentDescription = AppLocaleManager.tr("Видео", "Video"),
                                                    tint = Color.White
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { viewModel.removeImageUri(uriStr) },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .background(
                                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                                    CircleShape
                                                )
                                                .size(NdTokens.CompactTouch)
                                        ) {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = AppLocaleManager.tr("Удалить", "Delete"),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                }
            } else {
                // Full Visual Editor
                val metaAndIngredientsSection: @Composable ColumnScope.() -> Unit = {
                    // AI Success Sparkling Banner
                    AnimatedVisibility(
                        visible = showAiSuccessBanner,
                        enter = com.aetnox.cooking.ui.theme.cookinExpandIn(),
                        exit = com.aetnox.cooking.ui.theme.cookinCollapseOut()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                com.aetnox.cooking.ui.component.MochiAiIcon(size = 28.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = AppLocaleManager.tr("Поля оцифрованы Шеф-Помощником!", "Fields digitized by Chef Assistant!"),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = AppLocaleManager.tr("Сгруппировано ${uiState.ingredients.size} ингредиентов по секциям и добавлено ${uiState.steps.size} шагов.", "Grouped ${uiState.ingredients.size} ingredients into sections and added ${uiState.steps.size} steps."),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                    if (uiState.recipeId <= 0L && uiState.title.isBlank() && !isAiDisabled) {
                        Surface(
                            onClick = { showGeminiDialog = true },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                com.aetnox.cooking.ui.component.MochiAiIcon(size = 24.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = AppLocaleManager.tr("Заполнить рецепт с помощью ИИ", "Fill recipe with AI"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = AppLocaleManager.tr(
                                            "Вставьте текст или фото — поля, продукты и шаги заполнятся сами",
                                            "Paste text or pick a photo — fields, ingredients, and steps fill automatically"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Title & Description & Time
                    com.aetnox.cooking.ui.component.AdaptiveTextField(
                        value = uiState.title,
                        onValueChange = { viewModel.updateTitle(it) },
                        label = { Text(AppLocaleManager.tr("Название блюда *", "Recipe title *")) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    com.aetnox.cooking.ui.component.AdaptiveTextField(
                        value = uiState.description,
                        onValueChange = { viewModel.updateDescription(it) },
                        label = { Text(AppLocaleManager.tr("Краткое описание", "Short description")) },
                        placeholder = { Text(AppLocaleManager.tr("Пара слов о блюде (опционально)", "A few words about the dish (optional)")) },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        com.aetnox.cooking.ui.component.AdaptiveTextField(
                            value = uiState.prepTimeMinutesStr,
                            onValueChange = { viewModel.updatePrepTime(it) },
                            label = { Text(AppLocaleManager.tr("Подготовка (мин)", "Prep (min)")) },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true
                        )
                        com.aetnox.cooking.ui.component.AdaptiveTextField(
                            value = uiState.cookTimeMinutesStr,
                            onValueChange = { viewModel.updateCookTime(it) },
                            label = { Text(AppLocaleManager.tr("Готовка (мин)", "Cook (min)")) },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true
                        )
                    }

                    val prepMins = uiState.prepTimeMinutesStr.toIntOrNull() ?: 0
                    val cookMins = uiState.cookTimeMinutesStr.toIntOrNull() ?: 0
                    val totalMins = prepMins + cookMins
                    AnimatedVisibility(
                        visible = totalMins > 0,
                        enter = cookinExpandIn(),
                        exit = cookinCollapseOut()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        ) {
                            Text(
                                text = "${AppLocaleManager.tr("Общее время", "Total time")}: $totalMins ${AppLocaleManager.tr("мин", "min")} (${AppLocaleManager.tr("Подготовка", "Prep")} $prepMins ${AppLocaleManager.tr("мин", "min")} + ${AppLocaleManager.tr("Готовка", "Cook")} $cookMins ${AppLocaleManager.tr("мин", "min")})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Portions
                    com.aetnox.cooking.ui.component.AdaptiveCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = AppLocaleManager.tr("Расчет порций", "Servings calculation"),
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = AppLocaleManager.tr(
                                            "На сколько порций или штук рассчитан рецепт, чтобы пересчитывать продукты",
                                            "How many servings or pieces this recipe makes, for scaling ingredients"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = uiState.servingsEnabled,
                                    onCheckedChange = { viewModel.updateServingsEnabled(it) }
                                )
                            }

                            AnimatedVisibility(
                                visible = uiState.servingsEnabled,
                                enter = cookinExpandIn(),
                                exit = cookinCollapseOut()
                            ) {
                                Column {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        com.aetnox.cooking.ui.component.AdaptiveTextField(
                                            value = uiState.baseServingsStr,
                                            onValueChange = { viewModel.updateBaseServings(it) },
                                            label = { Text(AppLocaleManager.tr("Сколько порций", "How many")) },
                                            placeholder = { Text(AppLocaleManager.tr("например, 4", "e.g. 4")) },
                                            modifier = Modifier.weight(1f),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true
                                        )
                                        com.aetnox.cooking.ui.component.AdaptiveTextField(
                                            value = uiState.yieldUnit,
                                            onValueChange = { viewModel.updateYieldUnit(it) },
                                            label = { Text(AppLocaleManager.tr("В чём измерять", "Unit")) },
                                            placeholder = { Text(AppLocaleManager.tr("порций, штук, кг", "servings, pcs, kg")) },
                                            modifier = Modifier.weight(1f),
                                            singleLine = true
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Favorite Toggle Card
                    val favCardBg by animateColorAsState(
                        targetValue = if (uiState.isFavorite) {
                            if (isNothingTheme) NdTokens.AccentRed.copy(alpha = 0.14f) else Color(0xFFE53935).copy(alpha = 0.11f)
                        } else MaterialTheme.colorScheme.surfaceContainerLow,
                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                        label = "editFavBg"
                    )
                    val favIconTint by animateColorAsState(
                        targetValue = if (uiState.isFavorite) {
                            if (isNothingTheme) NdTokens.AccentRed else Color(0xFFE53935)
                        } else MaterialTheme.colorScheme.outline,
                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                        label = "editFavTint"
                    )
                    com.aetnox.cooking.ui.component.AdaptiveCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { viewModel.updateFavorite(!uiState.isFavorite) },
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = favCardBg)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (uiState.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = null,
                                    tint = favIconTint,
                                    modifier = Modifier.cookinTogglePop(uiState.isFavorite)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = AppLocaleManager.tr("Избранный рецепт", "Favorite recipe"),
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = if (uiState.isFavorite) AppLocaleManager.tr("Помещен в ваш топ избранных блюд", "Added to your favorite recipes") else AppLocaleManager.tr("Добавить в подборку любимых рецептов", "Add to favorite recipes collection"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Switch(
                                checked = uiState.isFavorite,
                                onCheckedChange = { viewModel.updateFavorite(it) }
                            )
                        }
                    }

                    // Tags
                    Column {
                        Text(
                            text = AppLocaleManager.tr("Теги и категории", "Tags & Categories"),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            uiState.tags.forEach { tag ->
                                AssistChip(
                                    onClick = { viewModel.removeTag(tag) },
                                    label = { Text("#$tag") },
                                    trailingIcon = {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = AppLocaleManager.tr("Удалить", "Remove"),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                            }
                        }

                        // SUGGESTIONS OF EXISTING TAGS (FILTERED BY newTagInput)
                        val suggestedTags = remember(uiState.availableTags, uiState.tags, newTagInput) {
                            uiState.availableTags.filter { dbTag ->
                                !uiState.tags.any { it.equals(dbTag, ignoreCase = true) } &&
                                (newTagInput.isBlank() || dbTag.contains(newTagInput, ignoreCase = true))
                            }
                        }

                        // Перевод быстрых подсказок тегов на выбранный язык рецептов (JSON-кэш + переводчик)
                        val editAppSettings by com.aetnox.cooking.data.local.AppSettingsManager
                            .getSettingsFlow(context).collectAsState(initial = null)
                        val tagTargetLang = editAppSettings?.readingLanguage
                            ?.takeIf { it.isNotBlank() && it != "system" }
                            ?: java.util.Locale.getDefault().language
                        val translatedTagLabels by androidx.compose.runtime.produceState(
                            initialValue = suggestedTags.associateWith { it },
                            suggestedTags, tagTargetLang
                        ) {
                            value = suggestedTags.associateWith { tag ->
                                val sourceLang = if (tag.all { ch -> ch.code < 128 }) "en" else tagTargetLang
                                if (sourceLang == tagTargetLang) {
                                    tag
                                } else {
                                    runCatching {
                                        com.aetnox.cooking.domain.translation.RecipeTranslator.translateTag(
                                            context, tag, sourceLang, tagTargetLang
                                        )
                                    }.getOrDefault(tag).replaceFirstChar { ch ->
                                        if (ch.isLowerCase()) ch.titlecase(java.util.Locale.getDefault()) else ch.toString()
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = suggestedTags.isNotEmpty(),
                            enter = cookinExpandIn(),
                            exit = cookinCollapseOut()
                        ) {
                            Column {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = AppLocaleManager.tr("Похожие теги в базе:", "Matching tags in database:"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(suggestedTags.distinct(), key = { it }) { tag ->
                                        AssistChip(
                                            onClick = {
                                                viewModel.addTag(tag)
                                                newTagInput = ""
                                            },
                                            label = { Text("+${translatedTagLabels[tag] ?: tag}") }
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            com.aetnox.cooking.ui.component.AdaptiveTextField(
                                value = newTagInput,
                                onValueChange = { newTagInput = it },
                                placeholder = { Text(AppLocaleManager.tr("Поиск / новый тег...", "Search / new tag...")) },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            IconButton(onClick = {
                                viewModel.addTag(newTagInput)
                                newTagInput = ""
                            }) {
                                Icon(Icons.Default.Add, contentDescription = AppLocaleManager.tr("Добавить тег", "Add tag"))
                            }
                        }
                    }

                    // GROUPED INGREDIENTS BLOCKS
                    Column {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            itemVerticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${AppLocaleManager.tr("Ингредиенты", "Ingredients")} (${uiState.ingredients.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row {
                                TextButton(onClick = { showAddGroupDialog = true }) {
                                    Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = AppLocaleManager.tr("＋ Секция", "＋ Section"),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                TextButton(onClick = { viewModel.addIngredient() }) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = AppLocaleManager.tr("Добавить", "Add"),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        val groupedMap = remember(uiState.ingredients) {
                            uiState.ingredients.groupBy { it.groupName.trim() }
                        }

                        groupedMap.forEach { (groupName, list) ->
                            com.aetnox.cooking.ui.component.AdaptiveCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    if (groupName.isNotBlank()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = groupName,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            IconButton(
                                                onClick = { viewModel.removeIngredientGroup(groupName) },
                                                modifier = Modifier.size(NdTokens.CompactTouch)
                                            ) {
                                                Icon(
                                                    Icons.Default.Close,
                                                    contentDescription = AppLocaleManager.tr("Удалить группу", "Remove section"),
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }

                                    list.forEach { ingItem ->
                                        val globalIndex = uiState.ingredients.indexOf(ingItem)
                                        IngredientRowEdit(
                                            item = ingItem,
                                            isFirst = globalIndex == 0,
                                            isLast = globalIndex == uiState.ingredients.size - 1,
                                            onUpdate = { updated ->
                                                viewModel.updateIngredient(globalIndex, updated)
                                            },
                                            onDelete = {
                                                viewModel.removeIngredient(globalIndex)
                                            },
                                            onMoveUp = { viewModel.moveIngredientUp(globalIndex) },
                                            onMoveDown = { viewModel.moveIngredientDown(globalIndex) }
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }

                                    TextButton(
                                        onClick = { viewModel.addIngredient(groupName = groupName) },
                                        modifier = Modifier
                                            .align(Alignment.Start)
                                            .then(
                                                if (groupName.isBlank()) {
                                                    Modifier.onGloballyPositioned {
                                                        tourTargets[com.aetnox.cooking.ui.component.RecipeEditTourTargetId.ADD_INGREDIENT] = it.boundsInRoot()
                                                    }
                                                } else Modifier
                                            )
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (groupName.isNotBlank()) AppLocaleManager.tr("Добавить в «$groupName»", "Add to \"$groupName\"") else AppLocaleManager.tr("Добавить ингредиент", "Add ingredient"),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val stepsAndExtrasSection: @Composable ColumnScope.() -> Unit = {
                    // STEP INPUT WITH STEP MEDIA ILLUSTRATIONS, CONTEXT BAR AND CURSOR TRACKING
                    Column {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            itemVerticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${AppLocaleManager.tr("Шаги приготовления", "Cooking steps")} (${uiState.steps.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(onClick = { viewModel.addStep() }) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(
                                    text = AppLocaleManager.tr("Добавить шаг", "Add step"),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // CONTEXT BAR WITH GROUP-QUALIFIED INGREDIENT CHIPS FOR TOKEN INSERTION
                        val validIngredients = uiState.ingredients.filter { it.name.isNotBlank() }
                        if (validIngredients.isNotEmpty()) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text(
                                        text = AppLocaleManager.tr("Нажмите на продукт, чтобы добавить его в описание шага №${focusedStepIndex + 1}:", "Tap product to insert it into step #${focusedStepIndex + 1} text:"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(validIngredients.distinctBy { it.refId }, key = { it.refId }) { ing ->
                                            val displayName = if (ing.groupName.isNotBlank()) "${ing.name} (${ing.groupName})" else ing.name
                                            AssistChip(
                                                onClick = {
                                                    viewModel.insertIngredientTokenIntoStep(
                                                        stepIndex = focusedStepIndex,
                                                        refId = ing.refId
                                                    )
                                                },
                                                label = { Text("+$displayName") }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        uiState.steps.forEachIndexed { index, stepItem ->
                            com.aetnox.cooking.ui.component.AdaptiveCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = stepItem.stepNumber.toString(),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                            Text(
                                                text = AppLocaleManager.tr("Шаг", "Step"),
                                                fontWeight = FontWeight.SemiBold,
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                        }

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { viewModel.moveStepUp(index) },
                                                enabled = index > 0,
                                                modifier = Modifier.size(NdTokens.CompactTouch)
                                            ) {
                                                Icon(
                                                    Icons.Default.ArrowUpward,
                                                    contentDescription = AppLocaleManager.tr("Переместить вверх", "Move up"),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }

                                            IconButton(
                                                onClick = { viewModel.moveStepDown(index) },
                                                enabled = index < uiState.steps.size - 1,
                                                modifier = Modifier.size(NdTokens.CompactTouch)
                                            ) {
                                                Icon(
                                                    Icons.Default.ArrowDownward,
                                                    contentDescription = AppLocaleManager.tr("Переместить вниз", "Move down"),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }

                                            TextButton(onClick = {
                                                targetStepIndexForPicker = index
                                                stepMediaPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                                )
                                            }) {
                                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(AppLocaleManager.tr("Фото", "Photo"), style = MaterialTheme.typography.labelSmall)
                                            }

                                            val stepTimers = remember(stepItem.instructionText) {
                                                com.aetnox.cooking.domain.timer.TimerParser.parseTimers(stepItem.instructionText)
                                            }
                                            val stepTimer = stepTimers.firstOrNull()

                                            if (stepTimer != null) {
                                                AssistChip(
                                                    onClick = {
                                                        editingTimerStepIndex = index
                                                        editingTimer = stepTimer
                                                        showTimerEditorDialog = true
                                                    },
                                                    label = {
                                                        Text(
                                                            text = com.aetnox.cooking.domain.timer.TimerParser.formatTimer(stepTimer),
                                                            style = MaterialTheme.typography.labelSmall
                                                        )
                                                    },
                                                    leadingIcon = {
                                                        Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(14.dp))
                                                    },
                                                    shape = CircleShape
                                                )
                                            } else {
                                                TextButton(
                                                    onClick = {
                                                        editingTimerStepIndex = index
                                                        editingTimer = null
                                                        showTimerEditorDialog = true
                                                    },
                                                    modifier = if (index == 0) {
                                                        Modifier.onGloballyPositioned {
                                                            tourTargets[com.aetnox.cooking.ui.component.RecipeEditTourTargetId.STEPS_AND_TIMERS] = it.boundsInRoot()
                                                        }
                                                    } else Modifier
                                                ) {
                                                    Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(AppLocaleManager.tr("+ Таймер", "+ Timer"), style = MaterialTheme.typography.labelSmall)
                                                }
                                            }

                                            if (uiState.steps.size > 1) {
                                                IconButton(
                                                    onClick = { viewModel.removeStep(index) },
                                                    modifier = Modifier.size(NdTokens.CompactTouch)
                                                ) {
                                                    Icon(
                                                        Icons.Default.Delete,
                                                        contentDescription = AppLocaleManager.tr("Удалить шаг", "Delete step"),
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    var stepTextFieldValue by remember(stepItem.instructionText) {
                                        mutableStateOf(
                                            TextFieldValue(
                                                text = stepItem.instructionText,
                                                selection = TextRange(stepItem.cursorIndex.coerceIn(0, stepItem.instructionText.length))
                                            )
                                        )
                                    }

                                    val visualTransformation = remember(uiState.ingredients) {
                                        IngredientRefVisualTransformation(uiState.ingredients)
                                    }
                                    val cursorPos = stepTextFieldValue.selection.start.coerceIn(0, stepTextFieldValue.text.length)
                                    val textBeforeCursor = stepTextFieldValue.text.substring(0, cursorPos)
                                    val atMatch = remember(textBeforeCursor) {
                                        Regex("""@([^\s@\[\]]*)$""").find(textBeforeCursor)
                                    }
                                    val autocompleteCandidates = remember(atMatch, uiState.ingredients) {
                                        if (atMatch == null) {
                                            emptyList()
                                        } else {
                                            val query = atMatch.groupValues[1].trim()
                                            uiState.ingredients
                                                .filter { it.name.isNotBlank() }
                                                .filter { query.isEmpty() || it.name.contains(query, ignoreCase = true) }
                                        }
                                    }

                                    com.aetnox.cooking.ui.component.AdaptiveTextField(
                                        value = stepTextFieldValue,
                                        onValueChange = { newValue: TextFieldValue ->
                                            stepTextFieldValue = newValue
                                            focusedStepIndex = index
                                            viewModel.updateStep(index, newValue.text, newValue.selection.start)
                                        },
                                        placeholder = { Text(AppLocaleManager.tr("Опишите действия...", "Describe instructions...")) },
                                        modifier = Modifier.fillMaxWidth(),
                                        maxLines = 5,
                                        visualTransformation = visualTransformation
                                    )

                                    AnimatedVisibility(
                                        visible = autocompleteCandidates.isNotEmpty(),
                                        enter = cookinExpandIn(),
                                        exit = cookinCollapseOut()
                                    ) {
                                        Column {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                border = if (isNothingTheme) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                LazyRow(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    items(autocompleteCandidates.distinctBy { it.refId }, key = { it.refId }) { ing ->
                                                        val label = if (ing.groupName.isNotBlank()) "${ing.name} (${ing.groupName})" else ing.name
                                                        AssistChip(
                                                            onClick = {
                                                                viewModel.replaceAtQueryWithRefToken(index, ing.refId)
                                                            },
                                                            label = { Text("@$label") }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // STEP ATTACHED ILLUSTRATION THUMBNAILS
                                    if (stepItem.imageUris.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            itemsIndexed(stepItem.imageUris, key = { idx, uri -> "${idx}_$uri" }) { _, uriStr ->
                                                val isVideo = MediaViewerUtils.isVideoUri(uriStr, context)
                                                Box(
                                                    modifier = Modifier
                                                        .size(70.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .clickable { selectedFullscreenMediaUri = uriStr },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    AsyncImage(
                                                        model = uriStr,
                                                        contentDescription = null,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                    if (isVideo) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(24.dp)
                                                                .background(Color.Black.copy(alpha = 0.6f), CircleShape),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(Icons.Default.PlayArrow, contentDescription = AppLocaleManager.tr("Видео", "Video"), tint = Color.White, modifier = Modifier.size(16.dp))
                                                        }
                                                    }
                                                    IconButton(
                                                        onClick = { viewModel.removeStepImageUri(index, uriStr) },
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f), CircleShape)
                                                            .size(NdTokens.CompactTouch)
                                                    ) {
                                                        Icon(Icons.Default.Close, contentDescription = AppLocaleManager.tr("Удалить", "Delete"), modifier = Modifier.size(16.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // COLLAPSIBLE NUTRITION BLOCK (КБЖУ)
                    val hasNutrition = uiState.caloriesStr.isNotBlank() || uiState.proteinStr.isNotBlank() || uiState.fatStr.isNotBlank() || uiState.carbsStr.isNotBlank()

                    val nutritionArrowRotation by animateFloatAsState(
                        targetValue = if (uiState.showNutrition) 180f else 0f,
                        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                        label = "editNutritionArrow"
                    )
                    com.aetnox.cooking.ui.component.AdaptiveCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { viewModel.toggleNutritionBlock() },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = AppLocaleManager.tr("Пищевая ценность (КБЖУ на порцию)", "Nutritional Value (per serving)"),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (hasNutrition) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        val calWord = AppLocaleManager.tr("ккал", "kcal")
                                        val pWord = AppLocaleManager.tr("Б", "P")
                                        val fWord = AppLocaleManager.tr("Ж", "F")
                                        val cWord = AppLocaleManager.tr("У", "C")
                                        val gWord = AppLocaleManager.tr("г", "g")
                                        Text(
                                            text = "${uiState.caloriesStr.ifBlank { "0" }} $calWord | $pWord: ${uiState.proteinStr.ifBlank { "0" }}$gWord | $fWord: ${uiState.fatStr.ifBlank { "0" }}$gWord | $cWord: ${uiState.carbsStr.ifBlank { "0" }}$gWord",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Icon(
                                    Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    modifier = Modifier.graphicsLayer { rotationZ = nutritionArrowRotation }
                                )
                            }

                            AnimatedVisibility(
                                visible = uiState.showNutrition,
                                enter = com.aetnox.cooking.ui.theme.cookinExpandIn(),
                                exit = com.aetnox.cooking.ui.theme.cookinCollapseOut()
                            ) {
                                Column(modifier = Modifier.padding(top = 12.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        com.aetnox.cooking.ui.component.AdaptiveTextField(
                                            value = uiState.caloriesStr,
                                            onValueChange = { viewModel.updateCalories(it) },
                                            label = { Text(AppLocaleManager.tr("Ккал", "Kcal")) },
                                            modifier = Modifier.weight(1f),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true
                                        )
                                        com.aetnox.cooking.ui.component.AdaptiveTextField(
                                            value = uiState.proteinStr,
                                            onValueChange = { viewModel.updateProtein(it) },
                                            label = { Text(AppLocaleManager.tr("Белки (г)", "Protein (g)")) },
                                            modifier = Modifier.weight(1f),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        com.aetnox.cooking.ui.component.AdaptiveTextField(
                                            value = uiState.fatStr,
                                            onValueChange = { viewModel.updateFat(it) },
                                            label = { Text(AppLocaleManager.tr("Жиры (г)", "Fat (g)")) },
                                            modifier = Modifier.weight(1f),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true
                                        )
                                        com.aetnox.cooking.ui.component.AdaptiveTextField(
                                            value = uiState.carbsStr,
                                            onValueChange = { viewModel.updateCarbs(it) },
                                            label = { Text(AppLocaleManager.tr("Углеводы (г)", "Carbs (g)")) },
                                            modifier = Modifier.weight(1f),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true
                                        )
                                    }

                                    if (!isAiDisabled) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        OutlinedButton(
                                            onClick = {
                                                val ingNames = uiState.ingredients.mapNotNull { it.name.ifBlank { null } }
                                                if (ingNames.isEmpty()) {
                                                    Toast.makeText(context, AppLocaleManager.tr("Сначала добавьте названия ингредиентов!", "Add ingredient names first!"), Toast.LENGTH_SHORT).show()
                                                } else {
                                                    showGeminiDialog = true
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            com.aetnox.cooking.ui.component.MochiAiIcon(size = 18.dp)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(AppLocaleManager.tr("Рассчитать КБЖУ через Шеф-Помощника", "Calculate macros with Chef Assistant"), style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // CHEF'S CHEAT SHEET FIELDS
                    com.aetnox.cooking.ui.component.AdaptiveCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = AppLocaleManager.tr("Параметры готовки («Шпаргалка шефа»)", "Cooking Parameters (\"Chef's Cheat Sheet\")"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                com.aetnox.cooking.ui.component.AdaptiveTextField(
                                    value = uiState.chefHeatingType,
                                    onValueChange = { viewModel.updateChefHeatingType(it) },
                                    label = { Text(AppLocaleManager.tr("Тип нагрева", "Heating type")) },
                                    placeholder = { Text(AppLocaleManager.tr("Духовка / Плита", "Oven / Stove")) },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                com.aetnox.cooking.ui.component.AdaptiveTextField(
                                    value = uiState.chefTemperature,
                                    onValueChange = { viewModel.updateChefTemperature(it) },
                                    label = { Text(AppLocaleManager.tr("Температура", "Temperature")) },
                                    placeholder = { Text("180 °C") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                com.aetnox.cooking.ui.component.AdaptiveTextField(
                                    value = uiState.chefTiming,
                                    onValueChange = { viewModel.updateChefTiming(it) },
                                    label = { Text(AppLocaleManager.tr("Тайминг", "Timing")) },
                                    placeholder = { Text(AppLocaleManager.tr("25 мин", "25 min")) },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                com.aetnox.cooking.ui.component.AdaptiveTextField(
                                    value = uiState.chefReadinessSign,
                                    onValueChange = { viewModel.updateChefReadinessSign(it) },
                                    label = { Text(AppLocaleManager.tr("Признак готовности", "Readiness sign")) },
                                    placeholder = { Text(AppLocaleManager.tr("Золотистая корочка", "Golden brown crust")) },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                            }
                        }
                    }

                    // ATTACHED MEDIA SECTION IN VISUAL EDITOR
                    com.aetnox.cooking.ui.component.AdaptiveCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${AppLocaleManager.tr("Прикрепленные медиа", "Attached media")} (${uiState.imageUris.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                OutlinedButton(onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                    )
                                }) {
                                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(AppLocaleManager.tr("Галерея", "Gallery"))
                                }
                            }

                            if (uiState.imageUris.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    itemsIndexed(uiState.imageUris, key = { idx, uri -> "${idx}_$uri" }) { _, uriStr ->
                                        val isVideo = MediaViewerUtils.isVideoUri(uriStr, context)
                                        Box(
                                            modifier = Modifier
                                                .size(100.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { selectedFullscreenMediaUri = uriStr },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            AsyncImage(
                                                model = uriStr,
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            if (isVideo) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .background(Color.Black.copy(alpha = 0.6f), CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        Icons.Default.PlayArrow,
                                                        contentDescription = AppLocaleManager.tr("Видео", "Video"),
                                                        tint = Color.White
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = { viewModel.removeImageUri(uriStr) },
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .background(
                                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                                        CircleShape
                                                    )
                                                    .size(NdTokens.CompactTouch)
                                            ) {
                                                Icon(
                                                    Icons.Default.Close,
                                                    contentDescription = AppLocaleManager.tr("Удалить", "Delete"),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // NOTES
                    com.aetnox.cooking.ui.component.AdaptiveTextField(
                        value = uiState.notes,
                        onValueChange = { viewModel.updateNotes(it) },
                        label = { Text(AppLocaleManager.tr("Заметки, кулинарные хитрости, бренды", "Notes, culinary tips, brands")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp),
                        maxLines = 5
                    )
                }

                if (windowLayout.isTwoPane) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.46f)
                                .fillMaxHeight()
                                .verticalScroll(scrollState)
                                .padding(vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            content = metaAndIngredientsSection
                        )
                        Column(
                            modifier = Modifier
                                .weight(0.54f)
                                .fillMaxHeight()
                                .verticalScroll(rightScrollState)
                                .padding(vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            content = stepsAndExtrasSection
                        )
                    }
                } else {
                    CookinCenteredScreenBox(maxWidth = 760.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(scrollState)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            metaAndIngredientsSection()
                            stepsAndExtrasSection()
                        }
                    }
                }
            }
        }
    }

    }
    }
    if (showAddGroupDialog) {
        AlertDialog(
            onDismissRequest = { showAddGroupDialog = false },
            title = { Text(AppLocaleManager.tr("Добавить секцию ингредиентов", "Add ingredient section")) },
            text = {
                com.aetnox.cooking.ui.component.AdaptiveTextField(
                    value = newGroupInput,
                    onValueChange = { newGroupInput = it },
                    label = { Text(AppLocaleManager.tr("Название секции (напр. Для теста, Для крема)", "Section name (e.g. For dough, For cream)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val group = newGroupInput.trim()
                        if (group.isNotBlank()) {
                            viewModel.addIngredient(groupName = group)
                            newGroupInput = ""
                        }
                        showAddGroupDialog = false
                    }
                ) {
                    Text(AppLocaleManager.tr("Добавить", "Add"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddGroupDialog = false }) {
                    Text(AppLocaleManager.tr("Отмена", "Cancel"))
                }
            }
        )
    }

    // FULLSCREEN MEDIA VIEWER DIALOG
    selectedFullscreenMediaUri?.let { uriStr ->
        FullscreenMediaDialog(
            uriStr = uriStr,
            onDismiss = { selectedFullscreenMediaUri = null }
        )
    }

    if (showGeminiDialog && !isAiDisabled) {
        ChefEditorDialog(
            viewModel = viewModel,
            onDismiss = { showGeminiDialog = false }
        )
    }

    if (showTimerEditorDialog && editingTimerStepIndex >= 0) {
        com.aetnox.cooking.ui.theme.Dialog(
            onDismissRequest = { showTimerEditorDialog = false }
        ) {
            com.aetnox.cooking.ui.component.TimerEditorDialog(
                initialTimer = editingTimer,
                onDismiss = { showTimerEditorDialog = false },
                onSave = { savedTimer ->
                    showTimerEditorDialog = false
                    val step = uiState.steps.getOrNull(editingTimerStepIndex)
                    if (step != null) {
                        val oldText = step.instructionText
                        val oldTimers = com.aetnox.cooking.domain.timer.TimerParser.parseTimers(oldText)
                        val newTag = com.aetnox.cooking.domain.timer.TimerParser.formatTimer(savedTimer)
                        val newText = if (oldTimers.isNotEmpty()) {
                            oldText.replace(Regex("""#\[(.*?)\]"""), newTag)
                        } else {
                            if (oldText.isBlank()) newTag else "$oldText $newTag"
                        }
                        viewModel.updateStep(editingTimerStepIndex, newText, newText.length)
                    }
                }
            )
        }
    }
    if (showRecipeEditTour && uiState.isLoaded && !uiState.isQuickDraft) {
        com.aetnox.cooking.ui.component.RecipeEditTourOverlay(
            targets = tourTargets,
            onFinish = {
                showRecipeEditTour = false
                com.aetnox.cooking.ui.util.OnboardingManager.completeRecipeEditTour(context)
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChefEditorDialog(
    viewModel: RecipeEditViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsState()
    val defaultPrompt = remember(uiState.title) {
        if (uiState.title.isNotBlank()) {
            AppLocaleManager.tr("Заполни и сгруппируй ингредиенты и шаги для: ${uiState.title}", "Fill and group ingredients and steps for: ${uiState.title}")
        } else ""
    }
    val windowLayout = LocalCookinWindowLayout.current
    var promptInput by rememberSaveable(defaultPrompt) { mutableStateOf(defaultPrompt) }
    var selectedImageUri by rememberSaveable { mutableStateOf<String?>(null) }
    var isGenerating by remember { mutableStateOf(false) }
    var isConnected by remember { mutableStateOf(false) }
    var isCompleted by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val persistentPath = MediaViewerUtils.saveUriToInternalStorage(context, uri)
            selectedImageUri = persistentPath
            if (promptInput.isBlank()) {
                promptInput = AppLocaleManager.tr("Распознай и отформатируй рецепт с прикрепленного фото кулинарной книги", "Recognize and format recipe from attached cookbook photo")
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isGenerating) onDismiss() },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                com.aetnox.cooking.ui.component.MochiAiIcon(size = 24.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(AppLocaleManager.tr("Шеф-Помощник редактора", "Editor Chef Assistant"), fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = (windowLayout.heightDp * 0.65f).coerceAtMost(480.dp))
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isGenerating) {
                    AiGenerationProgressBox(
                        isCompleted = isCompleted
                    )
                } else {
                    Text(
                        text = AppLocaleManager.tr("Шеф-Помощник автоматически разбьет ингредиенты по секциям (для теста, для соуса и т.д.), рассчитает время и расставит таймеры в шагах.", "Chef Assistant will automatically group ingredients into sections (for dough, for sauce, etc.), calculate time and set timers in steps."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Quick Action Chips
                    Column {
                        Text(
                            text = AppLocaleManager.tr("Быстрый сценарий:", "Quick scenario:"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            com.aetnox.cooking.ui.component.NDPill(
                                text = AppLocaleManager.tr("Сгруппировать ингредиенты", "Group ingredients"),
                                onClick = {
                                    promptInput = AppLocaleManager.tr("Сгруппируй все ингредиенты по кулинарным секциям и структурируй шаги", "Group all ingredients by culinary sections and structure steps")
                                },
                                small = true,
                                filled = false,
                                enabled = !isGenerating
                            )
                            com.aetnox.cooking.ui.component.NDPill(
                                text = AppLocaleManager.tr("Добавить таймеры", "Add timers"),
                                onClick = {
                                    promptInput = AppLocaleManager.tr("Рассчитай общее время приготовления, параметры нагрева и расставь таймеры в минутах к шагам", "Calculate total cooking time, heating params and set timers in steps")
                                },
                                small = true,
                                filled = false,
                                enabled = !isGenerating
                            )
                            com.aetnox.cooking.ui.component.NDPill(
                                text = AppLocaleManager.tr("Фото кулинарной книги", "Cookbook photo"),
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                small = true,
                                filled = false,
                                enabled = !isGenerating
                            )
                        }
                    }

                    com.aetnox.cooking.ui.component.AdaptiveTextField(
                        value = promptInput,
                        onValueChange = { promptInput = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 90.dp, max = 130.dp),
                        placeholder = { Text(AppLocaleManager.tr("Введите название или текст рецепта...", "Enter recipe title or text...")) },
                        shape = RoundedCornerShape(12.dp),
                        enabled = !isGenerating
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isGenerating
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (selectedImageUri != null) AppLocaleManager.tr("Изменить фото", "Change photo") else AppLocaleManager.tr("Прикрепить фото", "Attach photo"))
                        }

                        if (selectedImageUri != null) {
                            TextButton(
                                onClick = { selectedImageUri = null },
                                enabled = !isGenerating
                            ) {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(AppLocaleManager.tr("Удалить", "Remove"), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    selectedImageUri?.let { uriStr ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            AsyncImage(
                                model = uriStr,
                                contentDescription = AppLocaleManager.tr("Прикрепленный снимок рецепта", "Attached recipe image"),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                errorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (promptInput.isBlank() && selectedImageUri == null) {
                        errorMessage = AppLocaleManager.tr("Введите название блюда или прикрепите фото!", "Enter recipe title or attach photo!")
                        return@Button
                    }
                    isGenerating = true
                    isConnected = false
                    isCompleted = false
                    errorMessage = null
                    viewModel.generateWithGemini(
                        context = context,
                        prompt = promptInput,
                        imageUriStr = selectedImageUri,
                        onConnected = {
                            isConnected = true
                        },
                        onSuccess = {
                            isCompleted = true
                            coroutineScope.launch {
                                kotlinx.coroutines.delay(750)
                                onDismiss()
                                Toast.makeText(context, AppLocaleManager.tr("Поля рецепта структурированы Шеф-Помощником!", "Recipe fields structured by Chef Assistant!"), Toast.LENGTH_SHORT).show()
                            }
                        },
                        onError = { err ->
                            isGenerating = false
                            isConnected = false
                            isCompleted = false
                            errorMessage = err
                        }
                    )
                },
                enabled = !isGenerating
            ) {
                com.aetnox.cooking.ui.component.MochiAiIcon(size = 18.dp)
                Spacer(modifier = Modifier.width(6.dp))
                Text(AppLocaleManager.tr("Заполнить", "Fill in"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isGenerating) {
                Text(AppLocaleManager.tr("Отмена", "Cancel"))
            }
        }
    )
}

@Composable
fun IngredientRowEdit(
    item: IngredientUiItem,
    isFirst: Boolean,
    isLast: Boolean,
    onUpdate: (IngredientUiItem) -> Unit,
    onDelete: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    val context = LocalContext.current
    var showUnitMenu by remember { mutableStateOf(false) }
    var showNoteInput by rememberSaveable { mutableStateOf(false) } // HIDDEN BY DEFAULT
    var showGroupInput by rememberSaveable { mutableStateOf(false) }

    val isDensityEnabled = remember { ExperimentalSettingsManager.getSettings(context).densityHintsEnabled }
    val densityInfo = remember(item.name, isDensityEnabled) {
        if (isDensityEnabled && item.name.isNotBlank()) UnitConverter.findDensity(item.name) else null
    }

    val haptic = LocalHapticFeedback.current
    var dragTotalY by remember { mutableFloatStateOf(0f) }

    val currentUnits = remember(AppLocaleManager.isEnglish) {
        UnitConverter.getSupportedUnits()
    }

    com.aetnox.cooking.ui.component.AdaptiveCard(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(isFirst, isLast) {
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        dragTotalY = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragTotalY += dragAmount.y
                        val threshold = 120f
                        if (dragTotalY > threshold && !isLast) {
                            onMoveDown()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            dragTotalY = 0f
                        } else if (dragTotalY < -threshold && !isFirst) {
                            onMoveUp()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            dragTotalY = 0f
                        }
                    },
                    onDragEnd = { dragTotalY = 0f },
                    onDragCancel = { dragTotalY = 0f }
                )
            },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            // Line 1: Extra Wide Name Field (75% width) + Unit Selector (25% width)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                com.aetnox.cooking.ui.component.AdaptiveTextField(
                    value = item.name,
                    onValueChange = { onUpdate(item.copy(name = it)) },
                    placeholder = { Text(AppLocaleManager.tr("Ингредиент (название)", "Ingredient (name)")) },
                    modifier = Modifier.weight(3f),
                    singleLine = true
                )

                // Unit Selector Dropdown
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { showUnitMenu = true },
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(UnitConverter.formatUnitForDisplay(item.unit), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(Icons.Default.ExpandMore, contentDescription = null, modifier = Modifier.size(14.dp))
                        }
                    }
                    DropdownMenu(
                        expanded = showUnitMenu,
                        onDismissRequest = { showUnitMenu = false }
                    ) {
                        currentUnits.forEach { unitStr ->
                            DropdownMenuItem(
                                text = { Text(unitStr) },
                                onClick = {
                                    val normUnit = UnitConverter.normalizeUnit(unitStr)
                                    onUpdate(item.copy(unit = normUnit, selectedUnit = normUnit))
                                    showUnitMenu = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Line 2: Spacious Amount Input Field + Drag Handle + Group/Note Badges + Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Drag handle
                    Icon(
                        Icons.Default.Reorder,
                        contentDescription = AppLocaleManager.tr("Зажмите и потяните", "Hold and drag"),
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier
                            .size(24.dp)
                            .padding(horizontal = 2.dp)
                    )

                    // Spacious Amount Field
                    com.aetnox.cooking.ui.component.AdaptiveTextField(
                        value = item.amountStr,
                        onValueChange = { onUpdate(item.copy(amountStr = it)) },
                        placeholder = { Text(AppLocaleManager.tr("Кол-во", "Qty")) },
                        modifier = Modifier.width(110.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )

                    // Group Badge / Button
                    val groupBg by animateColorAsState(
                        targetValue = if (item.groupName.isNotBlank()) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        label = "ingRowGroupBg"
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = groupBg,
                        border = if (isNothingTheme) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                        modifier = Modifier
                            .expressivePress(pressedScale = 0.94f)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(
                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                indication = if (isNothingTheme) null else androidx.compose.foundation.LocalIndication.current
                            ) { showGroupInput = !showGroupInput }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                Icons.Default.Folder,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = if (item.groupName.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = item.groupName.ifBlank { AppLocaleManager.tr("＋ Секция", "＋ Section") },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.groupName.isNotBlank()) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.outline
                            )
                        }
                    }

                    // Note Badge / Button
                    val noteBg by animateColorAsState(
                        targetValue = if (item.note.isNotBlank()) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        label = "ingRowNoteBg"
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = noteBg,
                        border = if (isNothingTheme) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                        modifier = Modifier
                            .expressivePress(pressedScale = 0.94f)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(
                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                indication = if (isNothingTheme) null else androidx.compose.foundation.LocalIndication.current
                            ) { showNoteInput = !showNoteInput }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                Icons.Default.EditNote,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = if (item.note.isNotBlank()) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (item.note.isNotBlank()) AppLocaleManager.tr("Заметка *", "Note *") else AppLocaleManager.tr("＋ Заметка", "＋ Note"),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.note.isNotBlank()) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(NdTokens.CompactTouch)
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = AppLocaleManager.tr("Удалить", "Delete"),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = showGroupInput,
                enter = cookinExpandIn(),
                exit = cookinCollapseOut()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(4.dp))
                    com.aetnox.cooking.ui.component.AdaptiveTextField(
                        value = item.groupName,
                        onValueChange = { onUpdate(item.copy(groupName = it)) },
                        placeholder = { Text(AppLocaleManager.tr("Секция (например: Для теста, Для крема, Для соуса)", "Section (e.g.: For dough, For cream, For sauce)")) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            }

            AnimatedVisibility(
                visible = showNoteInput,
                enter = cookinExpandIn(),
                exit = cookinCollapseOut()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(4.dp))
                    com.aetnox.cooking.ui.component.AdaptiveTextField(
                        value = item.note,
                        onValueChange = { onUpdate(item.copy(note = it)) },
                        placeholder = { Text(AppLocaleManager.tr("Примечание (например: просеять, комнатной температуры)", "Note (e.g.: sifted, room temperature)")) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            }

            AnimatedVisibility(
                visible = densityInfo != null,
                enter = cookinExpandIn(),
                exit = cookinCollapseOut()
            ) {
                densityInfo?.let { info ->
                    Column {
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
                        ) {
                            val tbspWord = AppLocaleManager.tr("ст. л.", "tbsp")
                            val tspWord = AppLocaleManager.tr("ч. л.", "tsp")
                            val cupWord = AppLocaleManager.tr("стакан", "cup")
                            val gWord = AppLocaleManager.tr("г", "g")
                            Text(
                                text = "1 $tbspWord = ${info.gPerTbsp.toInt()}$gWord | 1 $tspWord = ${info.gPerTsp.toInt()}$gWord | 1 $cupWord = ${info.gPerCup.toInt()}$gWord",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AiFillHighlightCard(
    isTriggered: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var isGlowing by remember { mutableStateOf(false) }

    LaunchedEffect(isTriggered) {
        if (isTriggered) {
            isGlowing = true
            delay(2800)
            isGlowing = false
        }
    }

    val glowAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isGlowing) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(
            durationMillis = 600,
            easing = androidx.compose.animation.core.FastOutSlowInEasing
        ),
        label = "glowAlpha"
    )

    val highlightColor = if (isNothingTheme) NdTokens.AccentRed else MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(NdTokens.InnerRadius))
            .then(
                if (glowAlpha > 0.01f) {
                    Modifier.border(
                        width = 1.5.dp,
                        color = highlightColor.copy(alpha = glowAlpha),
                        shape = RoundedCornerShape(NdTokens.InnerRadius)
                    )
                } else Modifier
            )
    ) {
        content()
    }
}

class IngredientRefVisualTransformation(
    private val ingredients: List<IngredientUiItem>
) : VisualTransformation {

    private val refRegex = Regex("""@\[#(\d+)(?:\|([^\]\r\n]*))?\]""")

    override fun filter(text: AnnotatedString): TransformedText {
        val rawText = text.text
        val matches = refRegex.findAll(rawText).toList()
        if (matches.isEmpty()) {
            return TransformedText(text, OffsetMapping.Identity)
        }

        val builder = AnnotatedString.Builder()
        val rawToTransformed = IntArray(rawText.length + 1)
        val transformedToRawList = mutableListOf<Int>()

        var rawPos = 0
        for (match in matches) {
            val start = match.range.first
            val end = match.range.last + 1

            while (rawPos < start) {
                rawToTransformed[rawPos] = builder.length
                transformedToRawList.add(rawPos)
                builder.append(rawText[rawPos])
                rawPos++
            }

            val refId = match.groupValues[1].toIntOrNull()
            val modifier = match.groupValues.getOrNull(2)?.takeIf { it.isNotBlank() }
            val ing = ingredients.find { it.refId == refId }
            val displayString = when {
                ing != null && ing.name.isNotBlank() && modifier != null -> "@${ing.name} ($modifier)"
                ing != null && ing.name.isNotBlank() -> "@${ing.name}"
                else -> "@[#$refId]"
            }

            val transformedStart = builder.length
            builder.append(displayString)
            val transformedEnd = builder.length
            builder.addStyle(
                SpanStyle(color = Color(0xFF2563EB), fontWeight = FontWeight.Bold),
                transformedStart,
                transformedEnd
            )

            for (r in start until end) {
                rawToTransformed[r] = transformedStart
            }
            for (t in transformedStart until transformedEnd) {
                transformedToRawList.add(start)
            }
            rawPos = end
        }

        while (rawPos < rawText.length) {
            rawToTransformed[rawPos] = builder.length
            transformedToRawList.add(rawPos)
            builder.append(rawText[rawPos])
            rawPos++
        }
        rawToTransformed[rawText.length] = builder.length
        transformedToRawList.add(rawText.length)

        val transformedText = builder.toAnnotatedString()
        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return rawToTransformed[offset.coerceIn(0, rawText.length)]
            }

            override fun transformedToOriginal(offset: Int): Int {
                return transformedToRawList[offset.coerceIn(0, transformedToRawList.lastIndex)]
            }
        }
        return TransformedText(transformedText, offsetMapping)
    }
}
