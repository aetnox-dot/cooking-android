package com.aetnox.cooking.ui.screen

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import android.Manifest
import android.app.Activity
import android.widget.Toast
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import kotlin.math.roundToInt
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LockClock
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Share
import com.aetnox.cooking.ui.util.CookingVoiceAssistant
import com.aetnox.cooking.ui.util.VoiceCommand
import com.aetnox.cooking.ui.util.RecipePrintHelper
import com.aetnox.cooking.ui.theme.NdTokens
import com.aetnox.cooking.ui.theme.RollingNumberText
import com.aetnox.cooking.ui.theme.expressivePress
import com.aetnox.cooking.ui.theme.isNothingTheme
import com.aetnox.cooking.ui.component.NDProgressBar
import com.aetnox.cooking.ui.component.AdaptiveDivider
import com.aetnox.cooking.ui.theme.AlertDialog
import com.aetnox.cooking.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import com.aetnox.cooking.ui.theme.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import com.aetnox.cooking.ui.theme.FilterChip
import androidx.compose.material3.Icon
import com.aetnox.cooking.ui.theme.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import com.aetnox.cooking.ui.theme.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import com.aetnox.cooking.ui.theme.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import com.aetnox.cooking.ui.theme.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import com.aetnox.cooking.ui.theme.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.aetnox.cooking.data.entity.IngredientEntity
import com.aetnox.cooking.data.entity.RecipeEntity
import com.aetnox.cooking.data.entity.StepEntity
import com.aetnox.cooking.data.entity.TagEntity
import com.aetnox.cooking.data.relation.RecipeWithDetails
import com.aetnox.cooking.ui.theme.CookinWidthClass
import com.aetnox.cooking.ui.theme.CookinWindowLayout
import com.aetnox.cooking.ui.theme.LocalCookinWindowLayout
import com.aetnox.cooking.ui.theme.sharedRecipeCard
import com.aetnox.cooking.domain.converter.UnitConverter
import com.aetnox.cooking.domain.net.ExperimentalSettingsManager
import com.aetnox.cooking.domain.parser.StepSegment
import com.aetnox.cooking.domain.parser.StepTokenParser
import com.aetnox.cooking.ui.component.CookAssistantSheet
import com.aetnox.cooking.ui.component.DotRatingBar
import com.aetnox.cooking.ui.component.NDTag
import com.aetnox.cooking.ui.component.RecipeStatusChip
import com.aetnox.cooking.ui.component.ShareAndExportRecipeDialog
import com.aetnox.cooking.ui.component.StarRatingBar
import com.aetnox.cooking.ui.component.StepTimerCard
import com.aetnox.cooking.ui.util.AppLocaleManager
import com.aetnox.cooking.ui.util.FullscreenMediaDialog
import com.aetnox.cooking.ui.util.MediaViewerUtils
import com.aetnox.cooking.ui.viewmodel.CookModeUiState
import com.aetnox.cooking.ui.viewmodel.CookModeViewModel
import com.aetnox.cooking.ui.viewmodel.StepTimerParser
import com.aetnox.cooking.ui.viewmodel.StepTimerState

enum class CookViewTab {
    STEP_BY_STEP, OVERVIEW
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CookModeScreen(
    viewModel: CookModeViewModel,
    initialTab: CookViewTab = CookViewTab.STEP_BY_STEP,
    onNavigateBack: () -> Unit,
    onNavigateToEdit: (Long) -> Unit,
    recipeId: Long = -1L,
    initialTitle: String? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val windowLayout = com.aetnox.cooking.ui.theme.LocalCookinWindowLayout.current
    val overviewListState = rememberLazyListState()
    val overviewRightListState = rememberLazyListState()

    var activeTab by rememberSaveable(initialTab) { mutableStateOf(initialTab) }
    var showCustomServingsDialog by rememberSaveable { mutableStateOf(false) }
    var customServingsInput by rememberSaveable { mutableStateOf("") }
    var selectedFullscreenMediaUri by rememberSaveable { mutableStateOf<String?>(null) }
    var showIngredientsSheetInStepMode by rememberSaveable { mutableStateOf(false) }
    var showAssistant by rememberSaveable { mutableStateOf(false) }
    var showShareExportDialog by rememberSaveable { mutableStateOf(false) }

    // Экспериментальная функция: при выключенной настройке или отключённом ИИ UI ассистента не существует
    var netSettings by remember(context) { mutableStateOf(ExperimentalSettingsManager.getSettings(context)) }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                netSettings = ExperimentalSettingsManager.getSettings(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val cookAssistantEnabled = netSettings.cookAssistantEnabled && !netSettings.aiDisabled
    val strictCommandTimersOnly = netSettings.strictCommandTimersEnabled

    // KEEP SCREEN AWAKE EFFECT
    DisposableEffect(uiState.keepScreenOn) {
        val window = (context as? Activity)?.window
        if (uiState.keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val appSettingsFlow = androidx.compose.runtime.remember { com.aetnox.cooking.data.local.AppSettingsManager.getSettingsFlow(context) }
    val appSettingsState = appSettingsFlow.collectAsState(
        initial = uiState.appSettings
    )
    val appSettings = appSettingsState.value
    
    val recipeDetails = uiState.recipeWithDetails
    val activeRecipeId = recipeDetails?.recipe?.id ?: (if (recipeId > 0) recipeId else -1L)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(if (activeRecipeId > 0) Modifier.sharedRecipeCard(activeRecipeId) else Modifier)
            .background(MaterialTheme.colorScheme.background)
    ) {
        androidx.compose.animation.Crossfade(
            targetState = recipeDetails != null,
            animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
            label = "recipeLoaded"
        ) { loaded ->
        if (!loaded || recipeDetails == null) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                if (uiState.recipeNotFound) AppLocaleManager.tr("Рецепт не найден", "Recipe not found") else initialTitle?.takeIf { it.isNotBlank() } ?: AppLocaleManager.tr("Загрузка рецепта...", "Loading recipe..."),
                                fontWeight = FontWeight.Bold
                            )
                        },
                        navigationIcon = {
                            IconButton(onClick = onNavigateBack) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = AppLocaleManager.tr("Назад", "Back"))
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                if (uiState.recipeNotFound) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.Restaurant, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.outline)
                        Text(
                            AppLocaleManager.tr("Рецепт не найден.\nВозможно, он был удалён.", "Recipe not found.\nIt might have been deleted."),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = onNavigateBack, shape = RoundedCornerShape(14.dp)) {
                            Text(AppLocaleManager.tr("Назад к списку", "Back to list"))
                        }
                    }
                } else {
                    com.aetnox.cooking.ui.theme.CookinLoadingIndicator()
                }
            }
        }
    } else {
        val recipe = recipeDetails.recipe
    val sortedSteps = remember(recipeDetails.steps) { recipeDetails.steps.sortedBy { it.stepNumber } }
    val totalSteps = sortedSteps.size
    val totalVirtualSteps = totalSteps + 1 // Step 0 = Prep Ingredients, Steps 1..N = Cooking steps
    val recipeImages = remember(recipe.imageUrisJson) {
        try {
            kotlinx.serialization.json.Json.decodeFromString<List<String>>(recipe.imageUrisJson)
        } catch (_: Exception) {
            emptyList()
        }
    }
    val groupedIngredients = remember(recipeDetails.ingredients) {
        recipeDetails.ingredients.groupBy { it.groupName.trim() }
    }

    var isHandsFreeEnabled by rememberSaveable { mutableStateOf(false) }
    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        isHandsFreeEnabled = isGranted
    }

    val voiceAssistant = remember(recipe.id) {
        CookingVoiceAssistant(
            context = context,
            onCommand = { cmd ->
                when (cmd) {
                    VoiceCommand.NEXT -> {
                        if (uiState.activeStepIndex < totalSteps) {
                            viewModel.setActiveStepIndex(uiState.activeStepIndex + 1)
                        }
                    }
                    VoiceCommand.BACK -> {
                        if (uiState.activeStepIndex > 0) {
                            viewModel.setActiveStepIndex(uiState.activeStepIndex - 1)
                        }
                    }
                    VoiceCommand.TIMER -> {
                        val activeStep = sortedSteps.getOrNull(uiState.activeStepIndex - 1)
                        if (activeStep != null) {
                            val timer = uiState.stepTimers[activeStep.stepNumber]
                            val strictOnly = ExperimentalSettingsManager.getSettings(context).strictCommandTimersEnabled
                            val duration = timer?.totalSeconds ?: StepTimerParser.parseDurationInSeconds(activeStep.instructionText, strictOnly) ?: 300
                            viewModel.startOrPauseStepTimer(context, activeStep.stepNumber, duration)
                        }
                    }
                    VoiceCommand.STOP -> {
                        val activeStep = sortedSteps.getOrNull(uiState.activeStepIndex - 1)
                        val timer = activeStep?.let { uiState.stepTimers[it.stepNumber] }
                        if (activeStep != null && timer?.isRunning == true) {
                            viewModel.startOrPauseStepTimer(context, activeStep.stepNumber, timer.totalSeconds)
                        }
                    }
                    VoiceCommand.SPEAK_STEP -> {}
                }
            },
            getStepTextToSpeak = {
                if (uiState.activeStepIndex == 0) {
                    AppLocaleManager.tr("Шаг подготовки. Проверьте ингредиенты перед началом.", "Prep step. Check ingredients before starting.")
                } else {
                    val step = sortedSteps.getOrNull(uiState.activeStepIndex - 1)
                    step?.instructionText ?: ""
                }
            }
        )
    }

    val isListening by voiceAssistant.isListening.collectAsState()

    DisposableEffect(isHandsFreeEnabled) {
        if (isHandsFreeEnabled) {
            voiceAssistant.startListening()
        } else {
            voiceAssistant.stopListening()
        }
        onDispose {
            voiceAssistant.destroy()
        }
    }

    val navigationVisibility = com.aetnox.cooking.ui.theme.LocalCookinAnimatedVisibilityScope.current
    val screenSettled = navigationVisibility?.transition?.let { it.currentState == androidx.compose.animation.EnterExitState.Visible && it.targetState == androidx.compose.animation.EnterExitState.Visible && !it.isRunning } ?: true
    LaunchedEffect(screenSettled, recipe.id, uiState.activeStepIndex, uiState.prepCheckedIngredients, uiState.stepCheckedTokens, uiState.currentServings) {
        // Do not move the source card by inserting the ticker during its bounds transition.
        if (!screenSettled) return@LaunchedEffect
        com.aetnox.cooking.ui.util.ActiveCookingManager.saveProgress(
            context = context,
            recipeId = recipe.id,
            recipeTitle = recipe.title,
            activeStepIndex = uiState.activeStepIndex,
            totalSteps = sortedSteps.size,
            checkedIngredients = uiState.prepCheckedIngredients,
            stepCheckedTokens = uiState.stepCheckedTokens,
            currentServings = uiState.currentServings
        )
    }

    var showTopMenu by remember { mutableStateOf(false) }
    var showTranslateWarningDialog by remember { mutableStateOf(false) }

    val appSettingsFlow = remember(context) { com.aetnox.cooking.data.local.AppSettingsManager.getSettingsFlow(context) }
    val observedSettings by appSettingsFlow.collectAsState(initial = uiState.appSettings)
    val effectiveReadingLang = observedSettings.readingLanguage

    val targetLang = remember(effectiveReadingLang) {
        if (effectiveReadingLang.isBlank() || effectiveReadingLang == "system") {
            java.util.Locale.getDefault().language
        } else {
            effectiveReadingLang
        }
    }
    val detectedLang = uiState.detectedLanguage
    val canTranslate = detectedLang != null && detectedLang != targetLang

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = recipe.title,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = AppLocaleManager.tr("Назад", "Back"))
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                if (isHandsFreeEnabled) {
                                    isHandsFreeEnabled = false
                                } else {
                                    val hasPermission = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPermission) {
                                        isHandsFreeEnabled = true
                                    } else {
                                        recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isHandsFreeEnabled) Icons.Filled.Mic else Icons.Outlined.MicOff,
                                    contentDescription = AppLocaleManager.tr("Hands-Free «Cookin»", "Hands-Free «Cookin»"),
                                    tint = if (isHandsFreeEnabled) {
                                        if (isNothingTheme) NdTokens.AccentRed else MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = isHandsFreeEnabled && isListening,
                                    enter = scaleIn(initialScale = 0.3f) + fadeIn(),
                                    exit = scaleOut(targetScale = 0.3f) + fadeOut(),
                                    modifier = Modifier.align(Alignment.TopEnd)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .background(if (isNothingTheme) NdTokens.AccentRed else Color.Red, CircleShape)
                                    )
                                }
                            }
                        }
                        if (canTranslate) {
                            IconButton(onClick = { showTranslateWarningDialog = true }) {
                                Icon(Icons.Default.Translate, contentDescription = AppLocaleManager.tr("Перевести рецепт", "Translate Recipe"), tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        if (cookAssistantEnabled && activeTab == CookViewTab.OVERVIEW) {
                            IconButton(onClick = { showAssistant = true }) {
                                com.aetnox.cooking.ui.component.MochiAiIcon(
                                    size = 24.dp,
                                    contentDescription = AppLocaleManager.tr("ИИ-ассистент", "AI Assistant")
                                )
                            }
                        }
                        Box {
                            IconButton(onClick = { showTopMenu = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = AppLocaleManager.tr("Действия", "Actions"))
                            }
                            DropdownMenu(
                                expanded = showTopMenu,
                                onDismissRequest = { showTopMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(AppLocaleManager.tr("Перевести рецепт", "Translate recipe")) },
                                    leadingIcon = {
                                        Icon(Icons.Default.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    },
                                    onClick = {
                                        showTopMenu = false
                                        showTranslateWarningDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(AppLocaleManager.tr("Hands-Free голос («Cookin»)", "Hands-Free Voice («Cookin»)")) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (isHandsFreeEnabled) Icons.Filled.Mic else Icons.Outlined.MicOff,
                                            contentDescription = null,
                                            tint = if (isHandsFreeEnabled) (if (isNothingTheme) NdTokens.AccentRed else MaterialTheme.colorScheme.primary) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    onClick = {
                                        if (isHandsFreeEnabled) {
                                            isHandsFreeEnabled = false
                                        } else {
                                            val hasPermission = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (hasPermission) {
                                                isHandsFreeEnabled = true
                                            } else {
                                                recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(AppLocaleManager.tr("Поделиться / Экспорт / Облако", "Share / Export / Cloud")) },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.Share, contentDescription = null)
                                    },
                                    onClick = {
                                        showTopMenu = false
                                        showShareExportDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(AppLocaleManager.tr("Печать A4 (Zero-Ink, Ч/Б)", "Print A4 (Zero-Ink, B&W)")) },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.Print, contentDescription = null)
                                    },
                                    onClick = {
                                        showTopMenu = false
                                        RecipePrintHelper.printRecipe(context, recipeDetails, uiState.currentServings, isEcoMode = true)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(AppLocaleManager.tr("Печать A4 (Цветная)", "Print A4 (Color)")) },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.Print, contentDescription = null)
                                    },
                                    onClick = {
                                        showTopMenu = false
                                        RecipePrintHelper.printRecipe(context, recipeDetails, uiState.currentServings, isEcoMode = false)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(AppLocaleManager.tr("Не гасить экран", "Keep screen on")) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (uiState.keepScreenOn) Icons.Default.CheckCircle else Icons.Outlined.LockClock,
                                            contentDescription = null,
                                            tint = if (uiState.keepScreenOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    onClick = {
                                        viewModel.setKeepScreenOn(!uiState.keepScreenOn)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (recipe.isFavorite) AppLocaleManager.tr("В избранном", "In Favorites") else AppLocaleManager.tr("В избранное", "Add to Favorites")) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (recipe.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                            contentDescription = null,
                                            tint = if (recipe.isFavorite) Color(0xFFE53935) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    onClick = {
                                        viewModel.toggleFavorite()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (recipe.isInCart) AppLocaleManager.tr("В корзине", "In Cart") else AppLocaleManager.tr("В корзину", "Add to Cart")) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (recipe.isInCart) Icons.Default.ShoppingCart else Icons.Outlined.ShoppingCart,
                                            contentDescription = null,
                                            tint = if (recipe.isInCart) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    onClick = {
                                        viewModel.toggleCartStatus()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(AppLocaleManager.tr("Редактировать рецепт", "Edit recipe")) },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.Edit, contentDescription = null)
                                    },
                                    onClick = {
                                        showTopMenu = false
                                        onNavigateToEdit(recipe.id)
                                    }
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
                AdaptiveDivider()
            }
        },
        bottomBar = {
            AnimatedVisibility(
                visible = activeTab == CookViewTab.OVERVIEW && totalSteps > 0 && uiState.activeStepIndex == totalSteps,
                enter = slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it } + fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
                exit = slideOutVertically(MaterialTheme.motionScheme.fastSpatialSpec()) { it } + fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())
            ) {
                Surface(
                    shadowElevation = 0.dp,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Button(
                            onClick = { viewModel.showPostCookDialog() },
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                                .heightIn(min = 52.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isNothingTheme) NdTokens.AccentRed else MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(AppLocaleManager.tr("Завершить готовку", "Finish Cooking"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
            // View Mode Tab Bar
            PrimaryTabRow(selectedTabIndex = if (activeTab == CookViewTab.STEP_BY_STEP) 0 else 1) {
                Tab(
                    selected = activeTab == CookViewTab.STEP_BY_STEP,
                    onClick = { activeTab = CookViewTab.STEP_BY_STEP },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Restaurant, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(AppLocaleManager.tr("Шаг за шагом", "Step-by-step"), fontWeight = FontWeight.Bold)
                        }
                    }
                )
                Tab(
                    selected = activeTab == CookViewTab.OVERVIEW,
                    onClick = { activeTab = CookViewTab.OVERVIEW },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Outlined.ListAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(AppLocaleManager.tr("Обзор рецепта", "Overview"), fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }

            val pagerState = rememberPagerState(
                initialPage = uiState.activeStepIndex.coerceIn(0, totalVirtualSteps - 1),
                pageCount = { totalVirtualSteps }
            )
            val isDragging by pagerState.interactionSource.collectIsDraggedAsState()
            var userDragStep by remember { mutableStateOf<Int?>(null) }
            var syncRequest by remember { mutableStateOf(0) }
            LaunchedEffect(uiState.activeStepIndex, totalVirtualSteps, syncRequest) {
                val target = uiState.activeStepIndex.coerceIn(0, totalVirtualSteps - 1)
                if (pagerState.currentPage != target || pagerState.currentPageOffsetFraction != 0f) {
                    val distance = target - pagerState.currentPage
                    if (kotlin.math.abs(distance) > 3) {
                        pagerState.scrollToPage(target - distance.coerceIn(-1, 1))
                    }
                    pagerState.animateScrollToPage(target)
                }
            }
            LaunchedEffect(isDragging, pagerState.isScrollInProgress) {
                if (isDragging && userDragStep == null) userDragStep = viewModel.uiState.value.activeStepIndex
                else if (!isDragging && !pagerState.isScrollInProgress && userDragStep != null) {
                    if (viewModel.uiState.value.activeStepIndex == userDragStep) {
                        viewModel.setActiveStepIndex(pagerState.settledPage)
                    } else {
                        // A newer button command wins, but a cancelled animation must be restarted.
                        syncRequest++
                    }
                    userDragStep = null
                }
            }

            val stepBarListState = rememberLazyListState()

            LaunchedEffect(uiState.activeStepIndex) {
                if (uiState.activeStepIndex == 0 && showIngredientsSheetInStepMode) {
                    showIngredientsSheetInStepMode = false
                }
            }

            LaunchedEffect(pagerState.currentPage, activeTab) {
                if (activeTab == CookViewTab.STEP_BY_STEP && totalVirtualSteps > 0) {
                    val targetIdx = pagerState.currentPage.coerceIn(0, totalVirtualSteps - 1)
                    stepBarListState.animateScrollToItem(targetIdx)
                }
            }

            val density = LocalDensity.current
            val horizontalHingeBounds = windowLayout.horizontalHingeBounds
            val verticalHingeBounds = windowLayout.verticalHingeBounds
            var containerWidthPx by remember { mutableFloatStateOf(0f) }
            var containerHeightPx by remember { mutableFloatStateOf(0f) }
            var hingeTopPx by remember { mutableFloatStateOf(0f) }
            var hingeBottomPx by remember { mutableFloatStateOf(0f) }
            var hingeLeftPx by remember { mutableFloatStateOf(0f) }
            var hingeRightPx by remember { mutableFloatStateOf(0f) }

            val isTabletopSplit = windowLayout.isTabletop &&
                horizontalHingeBounds != null &&
                hingeTopPx > 120f &&
                (containerHeightPx - hingeBottomPx) > 120f

            val isVerticalBookSplit = !isTabletopSplit &&
                verticalHingeBounds != null &&
                (windowLayout.isBookMode || windowLayout.isSeparatingFold) &&
                with(density) {
                    hingeLeftPx.toDp() >= 220.dp && (containerWidthPx - hingeRightPx).toDp() >= 220.dp
                }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onGloballyPositioned { coords ->
                        containerWidthPx = coords.size.width.toFloat()
                        containerHeightPx = coords.size.height.toFloat()
                        if (horizontalHingeBounds != null) {
                            val localTop = coords.windowToLocal(Offset(0f, horizontalHingeBounds.top)).y.coerceIn(0f, containerHeightPx)
                            val localBottom = coords.windowToLocal(Offset(0f, horizontalHingeBounds.bottom)).y.coerceIn(localTop, containerHeightPx)
                            hingeTopPx = localTop
                            hingeBottomPx = localBottom
                        } else {
                            hingeTopPx = 0f
                            hingeBottomPx = 0f
                        }
                        if (verticalHingeBounds != null) {
                            val localLeft = coords.windowToLocal(Offset(verticalHingeBounds.left, 0f)).x.coerceIn(0f, containerWidthPx)
                            val localRight = coords.windowToLocal(Offset(verticalHingeBounds.right, 0f)).x.coerceIn(localLeft, containerWidthPx)
                            hingeLeftPx = localLeft
                            hingeRightPx = localRight
                        } else {
                            hingeLeftPx = 0f
                            hingeRightPx = 0f
                        }
                    }
            ) {
                com.aetnox.cooking.ui.theme.CookinTabTransition(
                    targetTab = activeTab,
                    modifier = Modifier.fillMaxSize()
                ) { displayedTab ->
                    if (displayedTab == CookViewTab.STEP_BY_STEP) {
                        val isPrepStage = uiState.activeStepIndex == 0
                        val showLeftPrepPane = windowLayout.isMediumOrWider && isPrepStage && !isTabletopSplit
                        val currentDisplayStep = pagerState.currentPage.coerceIn(0, (totalVirtualSteps - 1).coerceAtLeast(0))

                        val openServingsDialog = {
                            customServingsInput = UnitConverter.formatAmount(
                                uiState.currentServings,
                                AppLocaleManager.tr("шт", "pcs")
                            )
                            showCustomServingsDialog = true
                        }

                        if (isTabletopSplit) {
                            // TABLETOP MODE: top upright screen = readable step text; bottom flat half = controls & active timer
                            val topHingeHeightDp = with(density) { hingeTopPx.toDp().coerceAtLeast(0.dp) }
                            val hingeGapHeightDp = with(density) { (hingeBottomPx - hingeTopPx).toDp().coerceAtLeast(0.dp) }
                            Column(modifier = Modifier.fillMaxSize()) {
                                // Top half above horizontal hinge
                                Box(
                                    modifier = Modifier
                                        .testTag("cook_tabletop_top_pane")
                                        .fillMaxWidth()
                                        .height(topHingeHeightDp)
                                ) {
                                    HorizontalPager(
                                        state = pagerState,
                                        modifier = Modifier.fillMaxSize()
                                    ) { page ->
                                        val progressFraction = (page + 1).toFloat() / totalVirtualSteps.toFloat()
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .verticalScroll(rememberScrollState())
                                                .padding(horizontal = 20.dp, vertical = 10.dp),
                                            contentAlignment = Alignment.TopCenter
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .widthIn(max = 720.dp)
                                                    .fillMaxWidth(),
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                CookStepHeaderCard(
                                                    currentVirtualStep = page,
                                                    totalSteps = totalSteps,
                                                    progressFraction = progressFraction,
                                                    totalIngredients = recipeDetails.ingredients.size,
                                                    checkedPrepIngredients = uiState.prepCheckedIngredients.size,
                                                    stepCheckedCount = if (page > 0) {
                                                        val stepNum = sortedSteps[page - 1].stepNumber
                                                        recipeDetails.ingredients.count { uiState.stepCheckedTokens.contains("${stepNum}_${it.id}") }
                                                    } else 0,
                                                    compactSpacing = true,
                                                    keepScreenOn = false
                                                )

                                                if (page == 0) {
                                                    CookPrepReadyCard(
                                                        checkedCount = uiState.prepCheckedIngredients.size,
                                                        totalCount = recipeDetails.ingredients.size,
                                                        recipeImages = recipeImages,
                                                        isTabletop = true,
                                                        onSelectMedia = { selectedFullscreenMediaUri = it }
                                                    )
                                                } else {
                                                    val currentStep = sortedSteps[page - 1]
                                                    val currentStepNum = currentStep.stepNumber
                                                    val stepCheckedIngs = remember(uiState.stepCheckedTokens, recipeDetails.ingredients, currentStepNum) {
                                                        recipeDetails.ingredients
                                                            .filter { uiState.stepCheckedTokens.contains("${currentStepNum}_${it.id}") }
                                                            .map { it.id }
                                                            .toSet()
                                                    }
                                                    val stepImages = remember(currentStep.imageUrisJson) {
                                                        try {
                                                            kotlinx.serialization.json.Json.decodeFromString<List<String>>(currentStep.imageUrisJson)
                                                        } catch (_: Exception) {
                                                            emptyList()
                                                        }
                                                    }

                                                    com.aetnox.cooking.ui.component.AdaptiveCard(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        shape = RoundedCornerShape(20.dp),
                                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                                    ) {
                                                        Column(modifier = Modifier.padding(20.dp)) {
                                                            StepTextWithBadges(
                                                                instructionText = currentStep.instructionText,
                                                                ingredients = recipeDetails.ingredients,
                                                                baseServings = recipe.baseServings,
                                                                currentServings = uiState.currentServings,
                                                                checkedIngredients = stepCheckedIngs,
                                                                onToggleIngredientCheck = { ingId ->
                                                                    viewModel.toggleStepIngredientChecked(currentStepNum, ingId)
                                                                },
                                                                onStartTimer = { secs, _ ->
                                                                    viewModel.startOrPauseStepTimer(context, currentStepNum, secs)
                                                                },
                                                                useCustomFont = appSettings.useCustomRecipeFont,
                                                                isLargeReadable = true
                                                            )

                                                            if (stepImages.isNotEmpty()) {
                                                                Spacer(modifier = Modifier.height(12.dp))
                                                                CookStepMediaGallery(
                                                                    uris = stepImages,
                                                                    thumbSize = 88.dp,
                                                                    onSelectMedia = { selectedFullscreenMediaUri = it }
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(hingeGapHeightDp))

                                // Bottom flat half below horizontal hinge: step switcher, quick actions, active timer, large nav buttons
                                Box(
                                    modifier = Modifier
                                        .testTag("cook_tabletop_bottom_pane")
                                        .fillMaxWidth()
                                        .weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .navigationBarsPadding()
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CookStepTopBar(
                                            stepBarListState = stepBarListState,
                                            totalVirtualSteps = totalVirtualSteps,
                                            currentStep = currentDisplayStep,
                                            onSelectStep = { viewModel.setActiveStepIndex(it) }
                                        )

                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(1f)
                                                .verticalScroll(rememberScrollState()),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            // Touch controls row: Ingredients sheet + Speak step
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                OutlinedButton(
                                                    onClick = { showIngredientsSheetInStepMode = true },
                                                    shape = RoundedCornerShape(14.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                ) {
                                                    Icon(Icons.Default.Restaurant, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    val servingsText = if (recipe.servingsEnabled) {
                                                        " • ${UnitConverter.formatAmount(uiState.currentServings, AppLocaleManager.tr("шт", "pcs"))}"
                                                    } else ""
                                                    Text(
                                                        text = "${AppLocaleManager.tr("Ингредиенты", "Ingredients")}$servingsText",
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }

                                                OutlinedButton(
                                                    onClick = { voiceAssistant.speakStepText() },
                                                    shape = RoundedCornerShape(14.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                ) {
                                                    Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = AppLocaleManager.tr("Озвучить шаг", "Speak step"),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }

                                            // Active timer deck (current step timer or any running/finished timer)
                                            val curStepObj = if (currentDisplayStep in 1..totalSteps) sortedSteps[currentDisplayStep - 1] else null
                                            val curTimerState = curStepObj?.let { uiState.stepTimers[it.stepNumber] }
                                            val curParsedSecs = curStepObj?.let { StepTimerParser.parseDurationInSeconds(it.instructionText, strictCommandTimersOnly) }
                                            val anyActiveTimer = uiState.stepTimers.values.firstOrNull { it.isRunning || it.isFinished }

                                            val timerTargetStep = when {
                                                curStepObj != null && (curTimerState != null || curParsedSecs != null) -> curStepObj.stepNumber
                                                anyActiveTimer != null -> anyActiveTimer.stepNumber
                                                else -> null
                                            }
                                            val timerTargetState = timerTargetStep?.let { uiState.stepTimers[it] }
                                            val timerTargetDuration = when {
                                                curStepObj != null && timerTargetStep == curStepObj.stepNumber ->
                                                    curTimerState?.totalSeconds ?: curParsedSecs
                                                else -> timerTargetState?.totalSeconds
                                            }

                                            if (timerTargetStep != null && timerTargetDuration != null) {
                                                if (curStepObj == null || timerTargetStep != curStepObj.stepNumber) {
                                                    Text(
                                                        text = AppLocaleManager.tr("АКТИВНЫЙ ТАЙМЕР • ШАГ $timerTargetStep", "ACTIVE TIMER • STEP $timerTargetStep"),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                                StepTimerCard(
                                                    secondsRemaining = timerTargetState?.secondsRemaining ?: timerTargetDuration,
                                                    isRunning = timerTargetState?.isRunning == true,
                                                    isFinished = timerTargetState?.isFinished == true,
                                                    onStartPause = {
                                                        viewModel.startOrPauseStepTimer(
                                                            context,
                                                            timerTargetStep,
                                                            timerTargetDuration,
                                                            running = timerTargetState?.isRunning != true
                                                        )
                                                    },
                                                    onReset = { viewModel.resetStepTimer(context, timerTargetStep) },
                                                    onAddSeconds = { addSecs -> viewModel.addTimeToStepTimer(context, timerTargetStep, addSecs) }
                                                )
                                            } else if (currentDisplayStep == 0 && recipe.servingsEnabled) {
                                                CookPortionScalerCard(
                                                    baseServings = recipe.baseServings,
                                                    currentServings = uiState.currentServings,
                                                    yieldUnit = recipe.yieldUnit,
                                                    onDecrement = { viewModel.decrementServings() },
                                                    onIncrement = { viewModel.incrementServings() },
                                                    onSelectPreset = { viewModel.setCustomServings(it) },
                                                    onOpenCustomDialog = openServingsDialog
                                                )
                                            }
                                        }

                                        CookStepBottomNavRow(
                                            currentStep = currentDisplayStep,
                                            totalSteps = totalSteps,
                                            showAiButton = cookAssistantEnabled,
                                            isAiOpen = showAssistant,
                                            onToggleAi = { showAssistant = !showAssistant },
                                            onBack = { viewModel.moveStep(-1) },
                                            onAdvance = { viewModel.advanceStep() },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        } else if (isVerticalBookSplit && !isPrepStage && windowLayout.isSeparatingFold) {
                            // BOOK MODE with separating hinge during active cooking:
                            // step instruction strictly on left half, timer + actions + nav strictly on right half.
                            val leftPaneWidthDp = with(density) { hingeLeftPx.toDp() }
                            val hingeGapDp = with(density) { (hingeRightPx - hingeLeftPx).toDp().coerceAtLeast(8.dp) }

                            Column(modifier = Modifier.fillMaxSize()) {
                                CookStepTopBar(
                                    stepBarListState = stepBarListState,
                                    totalVirtualSteps = totalVirtualSteps,
                                    currentStep = currentDisplayStep,
                                    onSelectStep = { viewModel.setActiveStepIndex(it) },
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                )

                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .testTag("cook_book_active_left_pane")
                                            .width(leftPaneWidthDp)
                                            .fillMaxHeight()
                                    ) {
                                        HorizontalPager(
                                            state = pagerState,
                                            modifier = Modifier.fillMaxSize()
                                        ) { page ->
                                            if (page == 0) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .verticalScroll(rememberScrollState())
                                                        .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 16.dp)
                                                ) {
                                                    CookPrepReadyCard(
                                                        checkedCount = uiState.prepCheckedIngredients.size,
                                                        totalCount = recipeDetails.ingredients.size,
                                                        recipeImages = recipeImages,
                                                        isTabletop = false,
                                                        onSelectMedia = { selectedFullscreenMediaUri = it }
                                                    )
                                                }
                                            } else {
                                                val step = sortedSteps[page - 1]
                                                CookActiveStepScrollArea(
                                                    step = step,
                                                    virtualStep = page,
                                                    totalSteps = totalSteps,
                                                    recipe = recipe,
                                                    recipeDetails = recipeDetails,
                                                    uiState = uiState,
                                                    useCustomFont = appSettings.useCustomRecipeFont,
                                                    isLargeReadable = true,
                                                    cardInnerPadding = 22.dp,
                                                    contentPadding = PaddingValues(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 16.dp),
                                                    showTimerInsideCard = false,
                                                    centerVertically = false,
                                                    strictCommandTimersOnly = strictCommandTimersOnly,
                                                    onToggleStepIngredient = { viewModel.toggleStepIngredientChecked(step.stepNumber, it) },
                                                    onStartTimer = { secs -> viewModel.startOrPauseStepTimer(context, step.stepNumber, secs) },
                                                    onResetTimer = { viewModel.resetStepTimer(context, step.stepNumber) },
                                                    onAddTimerSeconds = { add -> viewModel.addTimeToStepTimer(context, step.stepNumber, add) },
                                                    onSpeakStep = { voiceAssistant.speakStepText() },
                                                    onSelectMedia = { selectedFullscreenMediaUri = it }
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(hingeGapDp))

                                    Column(
                                        modifier = Modifier
                                            .testTag("cook_book_active_right_pane")
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .navigationBarsPadding()
                                            .padding(start = 12.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(1f)
                                                .verticalScroll(rememberScrollState()),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            val activeStep = if (currentDisplayStep in 1..totalSteps) sortedSteps[currentDisplayStep - 1] else null
                                            val timerState = activeStep?.let { uiState.stepTimers[it.stepNumber] }
                                            val parsedSeconds = activeStep?.let { StepTimerParser.parseDurationInSeconds(it.instructionText, strictCommandTimersOnly) }
                                            val durationToUse = timerState?.totalSeconds ?: parsedSeconds

                                            if (activeStep != null && durationToUse != null) {
                                                StepTimerCard(
                                                    secondsRemaining = timerState?.secondsRemaining ?: durationToUse,
                                                    isRunning = timerState?.isRunning == true,
                                                    isFinished = timerState?.isFinished == true,
                                                    onStartPause = {
                                                        viewModel.startOrPauseStepTimer(
                                                            context,
                                                            activeStep.stepNumber,
                                                            durationToUse,
                                                            running = timerState?.isRunning != true
                                                        )
                                                    },
                                                    onReset = { viewModel.resetStepTimer(context, activeStep.stepNumber) },
                                                    onAddSeconds = { addSecs -> viewModel.addTimeToStepTimer(context, activeStep.stepNumber, addSecs) }
                                                )
                                            }

                                            OutlinedButton(
                                                onClick = { voiceAssistant.speakStepText() },
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(AppLocaleManager.tr("Озвучить шаг", "Speak step"), fontWeight = FontWeight.SemiBold)
                                            }
                                        }

                                        CookStepBottomNavRow(
                                            currentStep = currentDisplayStep,
                                            totalSteps = totalSteps,
                                            showAiButton = cookAssistantEnabled,
                                            isAiOpen = showAssistant,
                                            onToggleAi = { showAssistant = !showAssistant },
                                            onBack = { viewModel.moveStep(-1) },
                                            onAdvance = { viewModel.advanceStep() },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        } else {
                            // STANDARD ADAPTIVE STEP-BY-STEP (Compact / Medium / Expanded / Book Mode Prep)
                            val leftPaneWidthDp = if (isVerticalBookSplit) {
                                with(density) { hingeLeftPx.toDp() }
                            } else {
                                (windowLayout.widthDp * 0.36f).coerceIn(260.dp, 360.dp)
                            }
                            val hingeGapDp = if (isVerticalBookSplit && showLeftPrepPane) {
                                with(density) { (hingeRightPx - hingeLeftPx).toDp().coerceAtLeast(8.dp) }
                            } else 0.dp

                            Row(modifier = Modifier.fillMaxSize()) {
                                AnimatedVisibility(
                                    visible = showLeftPrepPane,
                                    enter = expandHorizontally(
                                        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                                        expandFrom = Alignment.Start
                                    ) + fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
                                    exit = shrinkHorizontally(
                                        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                                        shrinkTowards = Alignment.Start
                                    ) + fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .testTag("cook_left_prep_pane")
                                            .width(leftPaneWidthDp)
                                            .fillMaxHeight()
                                    ) {
                                        val leftPrepListState = rememberLazyListState()
                                        LazyColumn(
                                            state = leftPrepListState,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight(),
                                            contentPadding = PaddingValues(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 16.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            cookIngredientsLazyItems(
                                                recipe = recipe,
                                                groupedIngredients = groupedIngredients,
                                                currentServings = uiState.currentServings,
                                                checkedIngredients = uiState.prepCheckedIngredients,
                                                onDecrementServings = { viewModel.decrementServings() },
                                                onIncrementServings = { viewModel.incrementServings() },
                                                onSelectPreset = { viewModel.setCustomServings(it) },
                                                onOpenCustomServings = openServingsDialog,
                                                onToggleIngredient = { viewModel.toggleIngredientChecked(it) },
                                                onSelectUnit = { ingId, newUnit ->
                                                    viewModel.onUnitSelectedForIngredient(ingId, newUnit)
                                                }
                                            )
                                        }
                                        if (!isVerticalBookSplit) {
                                            Box(
                                                modifier = Modifier
                                                    .width(1.dp)
                                                    .fillMaxHeight()
                                                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                            )
                                        }
                                    }
                                }

                                if (hingeGapDp > 0.dp) {
                                    Spacer(modifier = Modifier.width(hingeGapDp))
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) {
                                    CookStepTopBar(
                                        stepBarListState = stepBarListState,
                                        totalVirtualSteps = totalVirtualSteps,
                                        currentStep = currentDisplayStep,
                                        onSelectStep = { viewModel.setActiveStepIndex(it) },
                                        modifier = Modifier.padding(
                                            horizontal = 16.dp,
                                            vertical = if (windowLayout.isCompactHeight) 4.dp else 6.dp
                                        )
                                    )

                                    HorizontalPager(
                                        state = pagerState,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                    ) { page ->
                                        if (page == 0) {
                                            if (windowLayout.isMediumOrWider) {
                                                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                                    val minH = maxHeight
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .verticalScroll(rememberScrollState())
                                                            .heightIn(min = minH)
                                                            .padding(horizontal = 24.dp, vertical = 10.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.Top
                                                    ) {
                                                        Column(
                                                            modifier = Modifier
                                                                .widthIn(max = 720.dp)
                                                                .fillMaxWidth(),
                                                            verticalArrangement = Arrangement.spacedBy(16.dp)
                                                        ) {
                                                            CookStepHeaderCard(
                                                                currentVirtualStep = 0,
                                                                totalSteps = totalSteps,
                                                                progressFraction = 1f / totalVirtualSteps.toFloat(),
                                                                totalIngredients = recipeDetails.ingredients.size,
                                                                checkedPrepIngredients = uiState.prepCheckedIngredients.size,
                                                                stepCheckedCount = 0,
                                                                compactSpacing = windowLayout.isCompactHeight,
                                                                keepScreenOn = uiState.keepScreenOn
                                                            )
                                                            CookPrepReadyCard(
                                                                checkedCount = uiState.prepCheckedIngredients.size,
                                                                totalCount = recipeDetails.ingredients.size,
                                                                recipeImages = recipeImages,
                                                                isTabletop = false,
                                                                onSelectMedia = { selectedFullscreenMediaUri = it }
                                                            )
                                                        }
                                                    }
                                                }
                                            } else {
                                                // Compact single vertical column: Prep header, photos, portions & ingredients
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .verticalScroll(rememberScrollState())
                                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    CookStepHeaderCard(
                                                        currentVirtualStep = 0,
                                                        totalSteps = totalSteps,
                                                        progressFraction = 1f / totalVirtualSteps.toFloat(),
                                                        totalIngredients = recipeDetails.ingredients.size,
                                                        checkedPrepIngredients = uiState.prepCheckedIngredients.size,
                                                        stepCheckedCount = 0,
                                                        compactSpacing = windowLayout.isCompactHeight,
                                                        keepScreenOn = uiState.keepScreenOn
                                                    )

                                                    if (recipeImages.isNotEmpty()) {
                                                        com.aetnox.cooking.ui.component.AdaptiveCard(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            shape = RoundedCornerShape(20.dp),
                                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                                        ) {
                                                            Column(modifier = Modifier.padding(16.dp)) {
                                                                Text(
                                                                    text = "${AppLocaleManager.tr("Фотографии блюда", "Dish photos")} (${recipeImages.size}):",
                                                                    style = MaterialTheme.typography.titleMedium,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = MaterialTheme.colorScheme.primary
                                                                )
                                                                Spacer(modifier = Modifier.height(8.dp))
                                                                CookStepMediaGallery(
                                                                    uris = recipeImages,
                                                                    thumbSize = 110.dp,
                                                                    onSelectMedia = { selectedFullscreenMediaUri = it }
                                                                )
                                                            }
                                                        }
                                                    }

                                                    com.aetnox.cooking.ui.component.AdaptiveCard(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        shape = RoundedCornerShape(20.dp),
                                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                                    ) {
                                                        Column(modifier = Modifier.padding(16.dp)) {
                                                            Text(
                                                                text = AppLocaleManager.tr("Подготовьте ингредиенты:", "Prepare ingredients:"),
                                                                style = MaterialTheme.typography.headlineSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = MaterialTheme.colorScheme.primary
                                                            )
                                                            Spacer(modifier = Modifier.height(4.dp))
                                                            Text(
                                                                text = AppLocaleManager.tr(
                                                                    "Отмерьте и подготовьте все необходимые продукты перед началом готовки:",
                                                                    "Measure and prepare all required ingredients before cooking:"
                                                                ),
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )

                                                            if (recipe.servingsEnabled) {
                                                                Spacer(modifier = Modifier.height(12.dp))
                                                                CookPortionScalerCard(
                                                                    baseServings = recipe.baseServings,
                                                                    currentServings = uiState.currentServings,
                                                                    yieldUnit = recipe.yieldUnit,
                                                                    onDecrement = { viewModel.decrementServings() },
                                                                    onIncrement = { viewModel.incrementServings() },
                                                                    onSelectPreset = { viewModel.setCustomServings(it) },
                                                                    onOpenCustomDialog = openServingsDialog
                                                                )
                                                            }

                                                            Spacer(modifier = Modifier.height(14.dp))

                                                            groupedIngredients.forEach { (groupName, list) ->
                                                                if (groupName.isNotEmpty()) {
                                                                    Text(
                                                                        text = groupName,
                                                                        style = MaterialTheme.typography.titleMedium,
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = MaterialTheme.colorScheme.primary,
                                                                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                                                                    )
                                                                }
                                                                list.forEach { ingredient ->
                                                                    IngredientChecklistItem(
                                                                        ingredient = ingredient,
                                                                        baseServings = recipe.baseServings,
                                                                        currentServings = uiState.currentServings,
                                                                        isChecked = uiState.checkedIngredients.contains(ingredient.id),
                                                                        onToggleCheck = { viewModel.toggleIngredientChecked(ingredient.id) },
                                                                        onSelectUnit = { newUnit ->
                                                                            viewModel.onUnitSelectedForIngredient(ingredient.id, newUnit)
                                                                        }
                                                                    )
                                                                    Spacer(modifier = Modifier.height(6.dp))
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            val currentStep = sortedSteps[page - 1]
                                            val cardPad = when (windowLayout.widthClass) {
                                                CookinWidthClass.EXPANDED -> 28.dp
                                                CookinWidthClass.MEDIUM -> 24.dp
                                                CookinWidthClass.COMPACT -> 18.dp
                                            }
                                            CookActiveStepScrollArea(
                                                step = currentStep,
                                                virtualStep = page,
                                                totalSteps = totalSteps,
                                                recipe = recipe,
                                                recipeDetails = recipeDetails,
                                                uiState = uiState,
                                                useCustomFont = appSettings.useCustomRecipeFont,
                                                isLargeReadable = windowLayout.isMediumOrWider,
                                                cardInnerPadding = cardPad,
                                                contentPadding = PaddingValues(
                                                    start = if (windowLayout.isMediumOrWider) 24.dp else 16.dp,
                                                    end = if (windowLayout.isMediumOrWider) 24.dp else 16.dp,
                                                    top = if (windowLayout.isCompactHeight) 4.dp else 8.dp,
                                                    bottom = 16.dp
                                                ),
                                                showTimerInsideCard = true,
                                                centerVertically = false,
                                                strictCommandTimersOnly = strictCommandTimersOnly,
                                                onToggleStepIngredient = { ingId ->
                                                    viewModel.toggleStepIngredientChecked(currentStep.stepNumber, ingId)
                                                },
                                                onStartTimer = { secs ->
                                                    val existing = uiState.stepTimers[currentStep.stepNumber]
                                                    viewModel.startOrPauseStepTimer(
                                                        context,
                                                        currentStep.stepNumber,
                                                        secs,
                                                        running = existing?.isRunning != true
                                                    )
                                                },
                                                onResetTimer = { viewModel.resetStepTimer(context, currentStep.stepNumber) },
                                                onAddTimerSeconds = { addSecs ->
                                                    viewModel.addTimeToStepTimer(context, currentStep.stepNumber, addSecs)
                                                },
                                                onSpeakStep = { voiceAssistant.speakStepText() },
                                                onSelectMedia = { selectedFullscreenMediaUri = it }
                                            )
                                        }
                                    }

                                    // Pinned bottom navigation bar centered at <= 720.dp
                                    Surface(
                                        modifier = Modifier.testTag("cook_bottom_nav_bar"),
                                        shadowElevation = 0.dp,
                                        color = MaterialTheme.colorScheme.surface
                                    ) {
                                        Column {
                                            AdaptiveDivider()
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .navigationBarsPadding()
                                                    .padding(
                                                        horizontal = 16.dp,
                                                        vertical = if (windowLayout.isCompactHeight) 8.dp else 12.dp
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                CookStepBottomNavRow(
                                                    currentStep = currentDisplayStep,
                                                    totalSteps = totalSteps,
                                                    showAiButton = cookAssistantEnabled,
                                                    isAiOpen = showAssistant,
                                                    onToggleAi = { showAssistant = !showAssistant },
                                                    onBack = { viewModel.moveStep(-1) },
                                                    onAdvance = { viewModel.advanceStep() },
                                                    modifier = Modifier
                                                        .widthIn(max = 720.dp)
                                                        .fillMaxWidth()
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // OVERVIEW MODE (Scrollable Full Recipe View)
                        val renderOverviewMediaAndTagsItems: androidx.compose.foundation.lazy.LazyListScope.() -> Unit = {
                            item(key = "overview_media_tags") {
                                val targetCloudId = recipe.cloudId?.ifBlank { null }
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    CookOverviewMediaCard(
                                        recipeTitle = recipe.title,
                                        recipeDescription = recipe.description,
                                        recipeStatus = recipe.status,
                                        recipeRating = recipe.rating,
                                        recipeImages = recipeImages,
                                        prepTimeMinutes = recipe.prepTimeMinutes,
                                        cookTimeMinutes = recipe.cookTimeMinutes,
                                        onSelectMedia = { selectedFullscreenMediaUri = it }
                                    )

                                    if (recipeDetails.tags.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            recipeDetails.tags.forEach { tag ->
                                                NDTag(text = tag.name)
                                            }
                                        }
                                    }

                                    if (!targetCloudId.isNullOrBlank()) {
                                        com.aetnox.cooking.ui.component.CloudRatingCard(
                                            cloudId = targetCloudId,
                                            repository = viewModel.repository,
                                            initialMyRating = if (recipe.rating in 1..5) recipe.rating else null,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }

                        val renderOverviewPortionsAndIngredientsItems: androidx.compose.foundation.lazy.LazyListScope.() -> Unit = {
                            if (recipe.servingsEnabled) {
                                item(key = "overview_servings") {
                                    CookPortionScalerCard(
                                        baseServings = recipe.baseServings,
                                        currentServings = uiState.currentServings,
                                        yieldUnit = recipe.yieldUnit,
                                        onDecrement = { viewModel.decrementServings() },
                                        onIncrement = { viewModel.incrementServings() },
                                        onSelectPreset = { viewModel.setCustomServings(it) },
                                        onOpenCustomDialog = {
                                            customServingsInput = UnitConverter.formatAmount(
                                                uiState.currentServings,
                                                AppLocaleManager.tr("шт", "pcs")
                                            )
                                            showCustomServingsDialog = true
                                        }
                                    )
                                }
                            }

                            item(key = "ingredients_heading") {
                                Text(
                                    text = AppLocaleManager.tr("Чек-лист ингредиентов", "Ingredients Checklist"),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            groupedIngredients.forEach { (groupName, list) ->
                                if (groupName.isNotEmpty()) {
                                    item(key = "group_$groupName") {
                                        Text(
                                            text = groupName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                                        )
                                    }
                                }
                                items(list, key = { "ingredient_${it.id}" }) { ingredient ->
                                    IngredientChecklistItem(
                                        ingredient = ingredient,
                                        baseServings = recipe.baseServings,
                                        currentServings = uiState.currentServings,
                                        isChecked = uiState.checkedIngredients.contains(ingredient.id),
                                        onToggleCheck = { viewModel.toggleIngredientChecked(ingredient.id) },
                                        onSelectUnit = { newUnit ->
                                            viewModel.onUnitSelectedForIngredient(ingredient.id, newUnit)
                                        }
                                    )
                                }
                            }
                        }

                        val renderOverviewStepsItems: androidx.compose.foundation.lazy.LazyListScope.() -> Unit = {
                            item(key = "steps_heading") {
                                Text(
                                    text = "${AppLocaleManager.tr("Шаги приготовления", "Cooking steps")} (${sortedSteps.size})",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            items(sortedSteps, key = { "step_${it.id}" }) { step ->
                                val index = sortedSteps.indexOf(step)
                                val timerState = uiState.stepTimers[step.stepNumber]
                                val isActive = (index + 1) == uiState.activeStepIndex

                                StepCardWithBadges(
                                    stepNumber = step.stepNumber,
                                    instructionText = step.instructionText,
                                    imageUrisJson = step.imageUrisJson,
                                    ingredients = recipeDetails.ingredients,
                                    baseServings = recipe.baseServings,
                                    currentServings = uiState.currentServings,
                                    checkedIngredients = uiState.checkedIngredients,
                                    timerState = timerState,
                                    isActiveStep = isActive,
                                    strictCommandTimersOnly = strictCommandTimersOnly,
                                    onSelectStep = { viewModel.setActiveStepIndex(index + 1) },
                                    onStartOrPauseTimer = { duration -> viewModel.startOrPauseStepTimer(context, step.stepNumber, duration) },
                                    onResetTimer = { viewModel.resetStepTimer(context, step.stepNumber) },
                                    onAddTimeToTimer = { addSecs -> viewModel.addTimeToStepTimer(context, step.stepNumber, addSecs) },
                                    onToggleIngredientCheck = { ingId -> viewModel.toggleIngredientChecked(ingId) },
                                    onSelectMedia = { uriStr -> selectedFullscreenMediaUri = uriStr }
                                )
                            }
                        }

                        val renderOverviewChefAndNotesItems: androidx.compose.foundation.lazy.LazyListScope.() -> Unit = {
                            item(key = "overview_chef_notes") {
                                CookOverviewChefAndNutritionSection(recipe = recipe)
                            }
                        }

                        val isOverviewTwoPane = windowLayout.isTwoPane || isVerticalBookSplit
                        if (isOverviewTwoPane) {
                            val leftOverviewWidth = if (isVerticalBookSplit) {
                                with(density) { hingeLeftPx.toDp() }
                            } else {
                                (windowLayout.widthDp * 0.35f).coerceIn(260.dp, 360.dp)
                            }
                            val overviewHingeGap = if (isVerticalBookSplit) {
                                with(density) { (hingeRightPx - hingeLeftPx).toDp().coerceAtLeast(12.dp) }
                            } else 16.dp

                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = if (isVerticalBookSplit) 0.dp else 16.dp)
                            ) {
                                LazyColumn(
                                    modifier = Modifier
                                        .testTag("cook_overview_left_pane")
                                        .width(leftOverviewWidth)
                                        .fillMaxHeight()
                                        .padding(
                                            start = if (isVerticalBookSplit) 16.dp else 0.dp,
                                            end = if (isVerticalBookSplit) 12.dp else 0.dp
                                        ),
                                    state = overviewListState,
                                    contentPadding = PaddingValues(vertical = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    renderOverviewMediaAndTagsItems()
                                    renderOverviewPortionsAndIngredientsItems()
                                }

                                Spacer(modifier = Modifier.width(overviewHingeGap))

                                Box(
                                    modifier = Modifier
                                        .testTag("cook_overview_right_pane")
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .padding(
                                            start = if (isVerticalBookSplit) 12.dp else 0.dp,
                                            end = if (isVerticalBookSplit) 16.dp else 0.dp
                                        ),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .widthIn(max = 760.dp)
                                            .fillMaxWidth(),
                                        state = overviewRightListState,
                                        contentPadding = PaddingValues(vertical = 16.dp),
                                        verticalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        renderOverviewChefAndNotesItems()
                                        renderOverviewStepsItems()
                                    }
                                }
                            }
                        } else {
                            com.aetnox.cooking.ui.theme.CookinCenteredScreenBox(maxWidth = 760.dp) {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    state = overviewListState,
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    renderOverviewMediaAndTagsItems()
                                    renderOverviewChefAndNotesItems()
                                    renderOverviewPortionsAndIngredientsItems()
                                    renderOverviewStepsItems()
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Compact / Medium Ingredients ModalBottomSheet (without resetting current step or timers)
    val showIngredientsOverlay = showIngredientsSheetInStepMode &&
        activeTab == CookViewTab.STEP_BY_STEP &&
        uiState.activeStepIndex >= 1
    val overlayStepNumber = sortedSteps.getOrNull(uiState.activeStepIndex - 1)?.stepNumber ?: uiState.activeStepIndex

    if (showIngredientsOverlay && windowLayout.widthClass != CookinWidthClass.EXPANDED) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showIngredientsSheetInStepMode = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            CookIngredientsOverlayBody(
                recipe = recipe,
                groupedIngredients = groupedIngredients,
                currentServings = uiState.currentServings,
                stepNumberForCheck = overlayStepNumber,
                stepCheckedTokens = uiState.stepCheckedTokens,
                onDecrementServings = { viewModel.decrementServings() },
                onIncrementServings = { viewModel.incrementServings() },
                onSelectPreset = { viewModel.setCustomServings(it) },
                onOpenCustomServings = {
                    customServingsInput = UnitConverter.formatAmount(
                        uiState.currentServings,
                        AppLocaleManager.tr("шт", "pcs")
                    )
                    showCustomServingsDialog = true
                },
                onToggleStepIngredient = { ingId ->
                    viewModel.toggleStepIngredientChecked(overlayStepNumber, ingId)
                },
                onSelectUnit = { ingId, newUnit ->
                    viewModel.onUnitSelectedForIngredient(ingId, newUnit)
                },
                onClose = { showIngredientsSheetInStepMode = false },
                modifier = Modifier
                    .testTag("cook_ingredients_modal_sheet")
                    .fillMaxWidth()
                    .heightIn(max = (windowLayout.heightDp * 0.82f).coerceAtLeast(300.dp))
            )
        }
    }

    // Expanded Overlay Side Sheet (without resetting current step or timers)
    if (windowLayout.widthClass == CookinWidthClass.EXPANDED) {
        BackHandler(enabled = showIngredientsOverlay) {
            showIngredientsSheetInStepMode = false
        }
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visible = showIngredientsOverlay,
                enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
                exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.42f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { showIngredientsSheetInStepMode = false }
                )
            }

            AnimatedVisibility(
                visible = showIngredientsOverlay,
                modifier = Modifier.align(Alignment.CenterEnd),
                enter = slideInHorizontally(
                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    initialOffsetX = { it }
                ) + fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
                exit = slideOutHorizontally(
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    targetOffsetX = { it }
                ) + fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())
            ) {
                Surface(
                    modifier = Modifier
                        .testTag("cook_expanded_side_sheet")
                        .fillMaxHeight()
                        .widthIn(min = 340.dp, max = 420.dp)
                        .fillMaxWidth(0.36f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {},
                    shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = if (isNothingTheme) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                    shadowElevation = if (isNothingTheme) 0.dp else 8.dp
                ) {
                    CookIngredientsOverlayBody(
                        recipe = recipe,
                        groupedIngredients = groupedIngredients,
                        currentServings = uiState.currentServings,
                        stepNumberForCheck = overlayStepNumber,
                        stepCheckedTokens = uiState.stepCheckedTokens,
                        onDecrementServings = { viewModel.decrementServings() },
                        onIncrementServings = { viewModel.incrementServings() },
                        onSelectPreset = { viewModel.setCustomServings(it) },
                        onOpenCustomServings = {
                            customServingsInput = UnitConverter.formatAmount(
                                uiState.currentServings,
                                AppLocaleManager.tr("шт", "pcs")
                            )
                            showCustomServingsDialog = true
                        },
                        onToggleStepIngredient = { ingId ->
                            viewModel.toggleStepIngredientChecked(overlayStepNumber, ingId)
                        },
                        onSelectUnit = { ingId, newUnit ->
                            viewModel.onUnitSelectedForIngredient(ingId, newUnit)
                        },
                        onClose = { showIngredientsSheetInStepMode = false },
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    )
                }
            }
        }
    }

    // Direct Portions Keypad Input Dialog
    if (showCustomServingsDialog) {
        AlertDialog(
            onDismissRequest = { showCustomServingsDialog = false },
            title = { Text(AppLocaleManager.tr("Введите количество порций", "Enter number of servings")) },
            text = {
                val yieldLabel = if (AppLocaleManager.isEnglish && recipe.yieldUnit == "порций") "servings" else recipe.yieldUnit
                com.aetnox.cooking.ui.component.AdaptiveTextField(
                    value = customServingsInput,
                    onValueChange = { customServingsInput = it },
                    label = { Text("${AppLocaleManager.tr("Порции", "Servings")} ($yieldLabel)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val num = customServingsInput.replace(',', '.').toDoubleOrNull()
                        if (num != null && num > 0) {
                            viewModel.setCustomServings(num)
                        }
                        showCustomServingsDialog = false
                    }
                ) {
                    Text(AppLocaleManager.tr("Применить", "Apply"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomServingsDialog = false }) {
                    Text(AppLocaleManager.tr("Отмена", "Cancel"))
                }
            }
        )
    }

    // POST-COOKING DIALOG
    if (uiState.showPostCookDialog) {
        PostCookDialog(
            currentStatus = recipe.status,
            currentRating = recipe.rating,
            currentPostNote = recipe.postCookNote,
            onDismiss = { viewModel.hidePostCookDialog() },
            onConfirm = { status, rating, note ->
                viewModel.finishCooking(status, rating, note) {
                    com.aetnox.cooking.domain.analytics.AnalyticsManager.recordEngagementAction(context)
                    com.aetnox.cooking.ui.util.ActiveCookingManager.clearSession(context, recipe.id)
                    onNavigateBack()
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

    // AI COOK ASSISTANT (экспериментальная функция, только при включённой настройке)
    if (showAssistant && cookAssistantEnabled) {
        CookAssistantSheet(
            viewModel = viewModel,
            onDismiss = { showAssistant = false }
        )
    }

    if (uiState.isTranslating) {
        val currentEngine = remember { com.aetnox.cooking.domain.translation.HyTranslationModelManager.getEngineMode(context) }
        AlertDialog(
            onDismissRequest = {},
            title = { Text(AppLocaleManager.tr("Перевод рецепта...", "Translating Recipe...")) },
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    com.aetnox.cooking.ui.theme.CookinLoadingIndicator()
                    val transProgressText = if (currentEngine == com.aetnox.cooking.domain.translation.TranslationEngineMode.QUALITY_HY_MT) {
                        AppLocaleManager.tr("Локальный перевод нейросетью HY-MT...", "Local HY-MT neural translation...")
                    } else {
                        AppLocaleManager.tr("Перевод рецепта (шлюз / кэш / ML Kit)...", "Translating recipe (gateway / cache / ML Kit)...")
                    }
                    Text(
                        text = transProgressText,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {}
        )
    }

    if (showTranslateWarningDialog) {
        val currentEngine = remember { com.aetnox.cooking.domain.translation.HyTranslationModelManager.getEngineMode(context) }
        val isHyDownloaded = remember { com.aetnox.cooking.domain.translation.HyTranslationModelManager.isModelDownloaded(context) }
        val detectedDisplayName = if (!detectedLang.isNullOrBlank()) {
            com.aetnox.cooking.domain.translation.MlKitLanguageManager.getLanguageDisplayName(detectedLang, AppLocaleManager.isEnglish)
        } else {
            AppLocaleManager.tr("Автоопределение", "Auto-detect")
        }

        val defaultTarget = if (detectedLang != null && detectedLang == targetLang) {
            if (targetLang == "ru") "en" else "ru"
        } else {
            targetLang
        }
        var selectedTargetLang by remember { mutableStateOf(defaultTarget) }
        var showLangPickerDropdown by remember { mutableStateOf(false) }

        val targetDisplayName = com.aetnox.cooking.domain.translation.MlKitLanguageManager.getLanguageDisplayName(
            selectedTargetLang,
            AppLocaleManager.isEnglish
        )

        AlertDialog(
            onDismissRequest = { showTranslateWarningDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (currentEngine == com.aetnox.cooking.domain.translation.TranslationEngineMode.QUALITY_HY_MT) {
                        com.aetnox.cooking.ui.component.MochiAiIcon(size = 24.dp)
                    } else {
                        Icon(
                            imageVector = Icons.Default.Translate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = AppLocaleManager.tr("Перевести рецепт", "Translate Recipe"),
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = AppLocaleManager.tr("Язык перевода:", "Target language:"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Box {
                            OutlinedButton(
                                onClick = { showLangPickerDropdown = true },
                                shape = CircleShape
                            ) {
                                Text(targetDisplayName)
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            DropdownMenu(
                                expanded = showLangPickerDropdown,
                                onDismissRequest = { showLangPickerDropdown = false }
                            ) {
                                listOf("ru", "en", "de", "fr", "es", "it", "zh", "ja", "ko").forEach { code ->
                                    val name = com.aetnox.cooking.domain.translation.MlKitLanguageManager.getLanguageDisplayName(code, AppLocaleManager.isEnglish)
                                    DropdownMenuItem(
                                        text = { Text(name) },
                                        onClick = {
                                            selectedTargetLang = code
                                            showLangPickerDropdown = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (currentEngine == com.aetnox.cooking.domain.translation.TranslationEngineMode.QUALITY_HY_MT) {
                        if (isHyDownloaded) {
                            Text(
                                text = AppLocaleManager.tr(
                                    "Перевод будет выполнен локальной нейросетью HY-MT (GGUF). Ссылки на ингредиенты, граммовки и шаги будут бережно сохранены.",
                                    "Translation will be performed by local HY-MT (GGUF) neural model. Ingredient refs, quantities and steps will be preserved."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = AppLocaleManager.tr(
                                    "Выбран перевод через нейросеть HY-MT, но модель ещё не скачана (~574 МБ). Скачайте модель в Настройках или переключитесь на ML Kit.",
                                    "HY-MT neural translation is selected, but model is not downloaded (~574 MB). Please download it in Settings or switch to ML Kit."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    } else {
                        Text(
                            text = AppLocaleManager.tr(
                                "Перевод выполняется через защищённый серверный шлюз Cookin с локальным кэшированием, а при отсутствии сети автоматически используется офлайн-резерв ML Kit.",
                                "Translation runs via Cookin's secure server gateway with local caching, and falls back to offline ML Kit when there is no network connection."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                val canConfirm = currentEngine != com.aetnox.cooking.domain.translation.TranslationEngineMode.QUALITY_HY_MT || isHyDownloaded
                Button(
                    onClick = {
                        showTranslateWarningDialog = false
                        viewModel.translateRecipe(context, targetLanguage = selectedTargetLang) { success ->
                            if (success) {
                                Toast.makeText(
                                    context,
                                    AppLocaleManager.tr("Рецепт переведён!", "Recipe translated!"),
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                val errMsg = viewModel.uiState.value.translationError
                                    ?: AppLocaleManager.tr("Не удалось перевести рецепт", "Failed to translate recipe")
                                Toast.makeText(context, errMsg, Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    enabled = canConfirm,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(
                        if (currentEngine == com.aetnox.cooking.domain.translation.TranslationEngineMode.QUALITY_HY_MT) {
                            AppLocaleManager.tr("Перевести через ИИ", "Translate via AI")
                        } else {
                            AppLocaleManager.tr("Перевести", "Translate")
                        }
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showTranslateWarningDialog = false }) {
                    Text(AppLocaleManager.tr("Отмена", "Cancel"))
                }
            }
        )
    }

    if (showShareExportDialog) {
        ShareAndExportRecipeDialog(
            recipeWithDetails = recipeDetails,
            repository = viewModel.repository,
            initialServings = uiState.currentServings,
            onDismiss = { showShareExportDialog = false }
        )
    }
        }
    }
    }
}

private data class RenderableStepSegment(
    val segment: StepSegment,
    val trailingPunctuation: String = ""
)

private fun buildRenderableStepSegments(segments: List<StepSegment>): List<RenderableStepSegment> {
    val result = mutableListOf<RenderableStepSegment>()
    var i = 0
    while (i < segments.size) {
        val current = segments[i]
        if (current is StepSegment.IngredientTokenSegment || current is StepSegment.TimerTokenSegment) {
            val next = segments.getOrNull(i + 1)
            if (next is StepSegment.TextSegment) {
                val punct = next.text.takeWhile { it in ",.;:!?)»" }
                if (punct.isNotEmpty()) {
                    result.add(RenderableStepSegment(current, punct))
                    val remainder = next.text.drop(punct.length).trimStart()
                    if (remainder.isNotEmpty()) {
                        result.add(RenderableStepSegment(StepSegment.TextSegment(remainder)))
                    }
                    i += 2
                    continue
                }
            }
        }
        result.add(RenderableStepSegment(current))
        i++
    }
    return result
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StepTextWithBadges(
    instructionText: String,
    ingredients: List<IngredientEntity>,
    baseServings: Double,
    currentServings: Double,
    checkedIngredients: Set<Long> = emptySet(),
    onToggleIngredientCheck: (Long) -> Unit = {},
    onStartTimer: (Int, String) -> Unit = { _, _ -> },
    useCustomFont: Boolean = false,
    isLargeReadable: Boolean = false
) {
    val renderableSegments = remember(instructionText, ingredients) {
        buildRenderableStepSegments(StepTokenParser.parseSegments(instructionText, ingredients))
    }

    val textStyle = when {
        isLargeReadable && (useCustomFont || isNothingTheme) ->
            MaterialTheme.typography.bodyLarge.copy(fontSize = 21.sp, lineHeight = 30.sp)
        isLargeReadable ->
            MaterialTheme.typography.headlineMedium.copy(fontSize = 21.sp, lineHeight = 30.sp)
        useCustomFont ->
            MaterialTheme.typography.bodyLarge
        else ->
            MaterialTheme.typography.headlineMedium
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        renderableSegments.forEach { item ->
            val segment = item.segment
            val trailingPunct = item.trailingPunctuation
            when (segment) {
                is StepSegment.TextSegment -> {
                    Text(
                        text = segment.text,
                        style = textStyle,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
                is StepSegment.IngredientTokenSegment -> {
                    val matchedIngs = if (segment.resolvedIngredient != null) {
                        listOf(segment.resolvedIngredient)
                    } else {
                        val tokenClean = segment.ingredientName.trim()
                        val exactGroupMatch = ingredients.find {
                            "${it.name} (${it.groupName})".trim().equals(tokenClean, ignoreCase = true)
                        }
                        if (exactGroupMatch != null) {
                            listOf(exactGroupMatch)
                        } else {
                            ingredients.filter {
                                it.name.trim().equals(tokenClean, ignoreCase = true) ||
                                "${it.name} (${it.groupName})".trim().equals(tokenClean, ignoreCase = true)
                            }
                        }
                    }

                    val isChecked = matchedIngs.isNotEmpty() && matchedIngs.all { checkedIngredients.contains(it.id) }

                    val badgeText = if (matchedIngs.isNotEmpty()) {
                        val firstIng = matchedIngs.first()
                        val checkPrefix = if (isChecked) "✓ " else ""
                        val amtStr = UnitConverter.scaleAndFormatAmount(
                            amount = firstIng.amount,
                            fromUnit = firstIng.unit,
                            toUnit = firstIng.selectedUnit,
                            baseServings = baseServings,
                            currentServings = currentServings,
                            ingredientName = firstIng.name,
                            customGramsPerUnit = firstIng.gramsPerUnit
                        )
                        val displayUnit = UnitConverter.formatUnitForDisplay(firstIng.selectedUnit)
                        if (amtStr.isNotEmpty()) {
                            "$checkPrefix${firstIng.name} ($amtStr $displayUnit)"
                        } else {
                            "$checkPrefix${firstIng.name}"
                        }
                    } else {
                        segment.ingredientName
                    }

                    val ingBg by animateColorAsState(
                        targetValue = if (isChecked) MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f)
                        else MaterialTheme.colorScheme.primaryContainer,
                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                        label = "stepInlineIngBg"
                    )
                    val ingFg by animateColorAsState(
                        targetValue = if (isChecked) MaterialTheme.colorScheme.outline
                        else MaterialTheme.colorScheme.onPrimaryContainer,
                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                        label = "stepInlineIngFg"
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ingBg,
                            border = if (isNothingTheme) BorderStroke(1.dp, if (isChecked) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) else null,
                            modifier = Modifier
                                .expressivePress(pressedScale = 0.94f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = if (isNothingTheme) null else androidx.compose.foundation.LocalIndication.current
                                ) {
                                    matchedIngs.forEach { onToggleIngredientCheck(it.id) }
                                }
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None,
                                color = ingFg,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        if (trailingPunct.isNotEmpty()) {
                            Text(
                                text = trailingPunct,
                                style = textStyle,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                }
                is StepSegment.TimerTokenSegment -> {
                    val hUnit = AppLocaleManager.tr("ч", "h")
                    val minUnit = AppLocaleManager.tr("мин", "min")
                    val secUnit = AppLocaleManager.tr("сек", "sec")
                    val hShort = AppLocaleManager.tr("ч", "h")
                    val minShort = AppLocaleManager.tr("м", "m")
                    val secShort = AppLocaleManager.tr("с", "s")
                    val chipLabel = if (segment.phases.size == 1) {
                        val p = segment.phases.first()
                        val h = p.durationSeconds / 3600
                        val m = (p.durationSeconds % 3600) / 60
                        val s = p.durationSeconds % 60
                        val formattedTime = buildList {
                            if (h > 0) add("$h $hUnit")
                            if (m > 0) add("$m $minUnit")
                            if (s > 0 || isEmpty()) add("$s $secUnit")
                        }.joinToString(" ")
                        if (p.label.isEmpty()) "⏱ $formattedTime" else "⏱ ${p.label} ($formattedTime)"
                    } else {
                        val phasesStr = segment.phases.joinToString(" → ") { p ->
                            val h = p.durationSeconds / 3600
                            val m = (p.durationSeconds % 3600) / 60
                            val s = p.durationSeconds % 60
                            val t = buildList {
                                if (h > 0) add("$h$hShort")
                                if (m > 0) add("$m$minShort")
                                if (s > 0 || isEmpty()) add("$s$secShort")
                            }.joinToString(" ")
                            if (p.label.isEmpty()) t else "${p.label} ($t)"
                        }
                        "⏱ $phasesStr"
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            border = if (isNothingTheme) BorderStroke(1.dp, NdTokens.AccentRed.copy(alpha = 0.55f)) else null,
                            modifier = Modifier
                                .expressivePress(pressedScale = 0.94f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = if (isNothingTheme) null else androidx.compose.foundation.LocalIndication.current
                                ) {
                                    val firstPhase = segment.phases.firstOrNull()
                                    if (firstPhase != null) {
                                        onStartTimer(firstPhase.durationSeconds, firstPhase.label)
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = chipLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                        if (trailingPunct.isNotEmpty()) {
                            Text(
                                text = trailingPunct,
                                style = textStyle,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DottedLeaderLine(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.outlineVariant
) {
    Canvas(modifier = modifier.height(1.dp)) {
        val dotRadius = 1.2.dp.toPx()
        val spacing = 7.dp.toPx()
        var currentX = dotRadius
        val y = size.height / 2
        while (currentX < size.width - dotRadius) {
            drawCircle(
                color = color,
                radius = dotRadius,
                center = Offset(currentX, y)
            )
            currentX += spacing
        }
    }
}

@Composable
fun IngredientChecklistItem(
    ingredient: IngredientEntity,
    baseServings: Double,
    currentServings: Double,
    isChecked: Boolean,
    onToggleCheck: () -> Unit,
    onSelectUnit: (String) -> Unit
) {
    var showUnitMenu by remember { mutableStateOf(false) }

    val formattedAmount = UnitConverter.scaleAndFormatAmount(
        amount = ingredient.amount,
        fromUnit = ingredient.unit,
        toUnit = ingredient.selectedUnit,
        baseServings = baseServings,
        currentServings = currentServings,
        ingredientName = ingredient.name,
        customGramsPerUnit = ingredient.gramsPerUnit
    )
    val displayUnit = UnitConverter.formatUnitForDisplay(ingredient.selectedUnit)

    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
    val cardBg by animateColorAsState(
        targetValue = if (isChecked) MaterialTheme.colorScheme.surfaceContainerLowest else MaterialTheme.colorScheme.surface,
        animationSpec = effectsSpec,
        label = "ingItemBg"
    )
    val itemAlpha by animateFloatAsState(
        targetValue = if (isChecked) 0.65f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "ingItemAlpha"
    )
    val unitPillBg by animateColorAsState(
        targetValue = if (isChecked) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.primaryContainer,
        animationSpec = effectsSpec,
        label = "ingUnitBg"
    )
    val unitPillFg by animateColorAsState(
        targetValue = if (isChecked) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onPrimaryContainer,
        animationSpec = effectsSpec,
        label = "ingUnitFg"
    )

    com.aetnox.cooking.ui.component.AdaptiveCard(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = itemAlpha },
        onClick = onToggleCheck,
        colors = CardDefaults.cardColors(
            containerColor = cardBg
        )
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isChecked,
                onCheckedChange = { onToggleCheck() }
            )

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = ingredient.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None,
                        color = if (isChecked) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface
                    )

                    if (formattedAmount.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        DottedLeaderLine(
                            modifier = Modifier.weight(1f),
                            color = if (isChecked) MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                            else MaterialTheme.colorScheme.outlineVariant
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                }

                if (ingredient.note.isNotBlank()) {
                    Text(
                        text = ingredient.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }

            if (formattedAmount.isNotEmpty()) {
                Box {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = unitPillBg,
                        border = if (isNothingTheme && !isChecked) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                        modifier = Modifier
                            .expressivePress(pressedScale = 0.94f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = if (isNothingTheme) null else androidx.compose.foundation.LocalIndication.current
                            ) { showUnitMenu = true }
                    ) {
                        Text(
                            text = "$formattedAmount $displayUnit",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None,
                            color = unitPillFg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }

                    val availableUnits = if (!showUnitMenu) emptyList() else remember(ingredient.unit, ingredient.name, ingredient.gramsPerUnit, AppLocaleManager.isEnglish) {
                        val supported = UnitConverter.getSupportedUnits()
                        supported.filter { targetUnit ->
                            val normTarget = UnitConverter.normalizeUnit(targetUnit)
                            UnitConverter.canConvert(
                                fromUnit = ingredient.unit,
                                toUnit = normTarget,
                                ingredientName = ingredient.name,
                                customGramsPerUnit = ingredient.gramsPerUnit
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showUnitMenu,
                        onDismissRequest = { showUnitMenu = false }
                    ) {
                        availableUnits.forEach { targetUnit ->
                            DropdownMenuItem(
                                text = { Text(targetUnit) },
                                onClick = {
                                    val normUnit = UnitConverter.normalizeUnit(targetUnit)
                                    onSelectUnit(normUnit)
                                    showUnitMenu = false
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StepCardWithBadges(
    stepNumber: Int,
    instructionText: String,
    imageUrisJson: String = "[]",
    ingredients: List<IngredientEntity>,
    baseServings: Double,
    currentServings: Double,
    checkedIngredients: Set<Long> = emptySet(),
    timerState: StepTimerState? = null,
    isActiveStep: Boolean = false,
    onSelectStep: () -> Unit = {},
    onStartOrPauseTimer: (Int) -> Unit = {},
    onResetTimer: () -> Unit = {},
    onAddTimeToTimer: (Int) -> Unit = {},
    onToggleIngredientCheck: (Long) -> Unit = {},
    onSelectMedia: (String) -> Unit = {},
    useCustomFont: Boolean = false,
    strictCommandTimersOnly: Boolean = false
) {
    val context = LocalContext.current
    val renderableSegments = remember(instructionText, ingredients) {
        buildRenderableStepSegments(StepTokenParser.parseSegments(instructionText, ingredients))
    }
    
    val textStyle = if (useCustomFont) {
        MaterialTheme.typography.bodyLarge
    } else {
        MaterialTheme.typography.bodyLarge
    }
    val parsedSeconds = remember(instructionText, strictCommandTimersOnly) {
        StepTimerParser.parseDurationInSeconds(instructionText, strictCommandTimersOnly)
    }
    val stepImages = remember(imageUrisJson) {
        try {
            kotlinx.serialization.json.Json.decodeFromString<List<String>>(imageUrisJson)
        } catch (_: Exception) {
            emptyList()
        }
    }

    val stepColorSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
    val stepCardBg by animateColorAsState(
        targetValue = if (isActiveStep) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow,
        animationSpec = stepColorSpec,
        label = "overviewStepBg"
    )
    val stepBorderColor by animateColorAsState(
        targetValue = if (isActiveStep) {
            if (isNothingTheme) NdTokens.AccentRed else MaterialTheme.colorScheme.primary
        } else {
            Color.Transparent
        },
        animationSpec = stepColorSpec,
        label = "overviewStepBorder"
    )
    val stepBadgeBg by animateColorAsState(
        targetValue = if (isActiveStep) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
        animationSpec = stepColorSpec,
        label = "overviewStepBadgeBg"
    )
    val stepBadgeFg by animateColorAsState(
        targetValue = if (isActiveStep) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
        animationSpec = stepColorSpec,
        label = "overviewStepBadgeFg"
    )

    com.aetnox.cooking.ui.component.AdaptiveCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onSelectStep,
        shape = RoundedCornerShape(20.dp),
        border = if (isActiveStep) androidx.compose.foundation.BorderStroke(1.5.dp, stepBorderColor) else null,
        colors = CardDefaults.cardColors(containerColor = stepCardBg)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(stepBadgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stepNumber.toString(),
                        color = stepBadgeFg,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Text(
                    text = AppLocaleManager.tr("Шаг $stepNumber", "Step $stepNumber"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isActiveStep) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                renderableSegments.forEach { item ->
                    val segment = item.segment
                    val trailingPunct = item.trailingPunctuation
                    when (segment) {
                        is StepSegment.TextSegment -> {
                            Text(
                                text = segment.text,
                                style = textStyle,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                        }
                        is StepSegment.IngredientTokenSegment -> {
                            val matchedIngs = if (segment.resolvedIngredient != null) {
                                listOf(segment.resolvedIngredient)
                            } else {
                                val tokenClean = segment.ingredientName.trim()
                                val exactGroupMatch = ingredients.find {
                                    "${it.name} (${it.groupName})".trim().equals(tokenClean, ignoreCase = true)
                                }
                                if (exactGroupMatch != null) {
                                    listOf(exactGroupMatch)
                                } else {
                                    ingredients.filter {
                                        it.name.trim().equals(tokenClean, ignoreCase = true) ||
                                        "${it.name} (${it.groupName})".trim().equals(tokenClean, ignoreCase = true)
                                    }
                                }
                            }

                            val isChecked = matchedIngs.isNotEmpty() && matchedIngs.all { checkedIngredients.contains(it.id) }

                            val badgeText = if (matchedIngs.isNotEmpty()) {
                                val firstIng = matchedIngs.first()
                                val checkPrefix = if (isChecked) "✓ " else ""
                                val displayUnit = UnitConverter.formatUnitForDisplay(firstIng.selectedUnit)
                                if (matchedIngs.size == 1) {
                                    val amtStr = UnitConverter.scaleAndFormatAmount(
                                        amount = firstIng.amount,
                                        fromUnit = firstIng.unit,
                                        toUnit = firstIng.selectedUnit,
                                        baseServings = baseServings,
                                        currentServings = currentServings,
                                        ingredientName = firstIng.name,
                                        customGramsPerUnit = firstIng.gramsPerUnit
                                    )
                                    val displayName = if (firstIng.groupName.isNotBlank() && segment.resolvedIngredient == null) {
                                        "${firstIng.name} (${firstIng.groupName})"
                                    } else {
                                        firstIng.name
                                    }
                                    if (amtStr.isNotEmpty()) {
                                        "$checkPrefix$displayName ($amtStr $displayUnit)"
                                    } else {
                                        "$checkPrefix$displayName"
                                    }
                                } else {
                                    val amtStrList = matchedIngs.mapNotNull { ing ->
                                        val amt = UnitConverter.scaleAndFormatAmount(
                                            amount = ing.amount,
                                            fromUnit = ing.unit,
                                            toUnit = ing.selectedUnit,
                                            baseServings = baseServings,
                                            currentServings = currentServings,
                                            ingredientName = ing.name,
                                            customGramsPerUnit = ing.gramsPerUnit
                                        )
                                        val u = UnitConverter.formatUnitForDisplay(ing.selectedUnit)
                                        if (amt.isNotEmpty()) "$amt $u" else null
                                    }
                                    if (amtStrList.isNotEmpty()) {
                                        "$checkPrefix${firstIng.name} (${amtStrList.joinToString(" + ")})"
                                    } else {
                                        "$checkPrefix${firstIng.name}"
                                    }
                                }
                            } else {
                                segment.ingredientName
                            }

                            val stepBadgeBg by animateColorAsState(
                                targetValue = if (isChecked) MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f)
                                else MaterialTheme.colorScheme.secondaryContainer,
                                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                                label = "overviewStepBadgeBg"
                            )
                            val stepBadgeFg by animateColorAsState(
                                targetValue = if (isChecked) MaterialTheme.colorScheme.outline
                                else MaterialTheme.colorScheme.onSecondaryContainer,
                                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                                label = "overviewStepBadgeFg"
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = stepBadgeBg,
                                    border = if (isNothingTheme) BorderStroke(1.dp, if (isChecked) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)) else null,
                                    modifier = Modifier
                                        .expressivePress(pressedScale = 0.94f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = if (isNothingTheme) null else androidx.compose.foundation.LocalIndication.current
                                        ) {
                                            matchedIngs.forEach { onToggleIngredientCheck(it.id) }
                                        }
                                ) {
                                    Text(
                                        text = badgeText,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None,
                                        color = stepBadgeFg,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                if (trailingPunct.isNotEmpty()) {
                                    Text(
                                        text = trailingPunct,
                                        style = textStyle,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                        }
                        is StepSegment.TimerTokenSegment -> {
                            val chipLabel = if (segment.phases.size == 1) {
                                val p = segment.phases.first()
                                val formattedTime = if (p.durationSeconds >= 60) "${p.durationSeconds / 60} ${AppLocaleManager.tr("мин", "min")}" else "${p.durationSeconds} ${AppLocaleManager.tr("сек", "sec")}"
                                "⏱ ${p.label} ($formattedTime)"
                            } else {
                                val phasesStr = segment.phases.joinToString(" → ") { p ->
                                    val t = if (p.durationSeconds >= 60) "${p.durationSeconds / 60}${AppLocaleManager.tr("м", "m")}" else "${p.durationSeconds}${AppLocaleManager.tr("с", "s")}"
                                    "${p.label} ($t)"
                                }
                                "⏱ $phasesStr"
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    border = if (isNothingTheme) BorderStroke(1.dp, NdTokens.AccentRed.copy(alpha = 0.55f)) else null,
                                    modifier = Modifier
                                        .expressivePress(pressedScale = 0.94f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = if (isNothingTheme) null else androidx.compose.foundation.LocalIndication.current
                                        ) {
                                            val firstPhase = segment.phases.firstOrNull()
                                            if (firstPhase != null) {
                                                onStartOrPauseTimer(firstPhase.durationSeconds)
                                            }
                                        }
                                ) {
                                    Text(
                                        text = chipLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                if (trailingPunct.isNotEmpty()) {
                                    Text(
                                        text = trailingPunct,
                                        style = textStyle,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // STEP TIMER UI
            if (parsedSeconds != null || timerState != null) {
                val durationToUse = timerState?.totalSeconds ?: parsedSeconds ?: 600
                Spacer(modifier = Modifier.height(10.dp))
                StepTimerCard(
                    secondsRemaining = timerState?.secondsRemaining ?: durationToUse,
                    isRunning = timerState?.isRunning == true,
                    isFinished = timerState?.isFinished == true,
                    onStartPause = { onStartOrPauseTimer(durationToUse) },
                    onReset = onResetTimer,
                    onAddSeconds = { addSecs -> onAddTimeToTimer(addSecs) }
                )
            }

            // STEP ILLUSTRATIONS GALLERY
            if (stepImages.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(stepImages, key = { idx, uri -> "${idx}_$uri" }) { _, uriStr ->
                        val isVideo = MediaViewerUtils.isVideoUri(uriStr, context)
                        Box(
                            modifier = Modifier
                                .size(100.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSelectMedia(uriStr) },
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
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PostCookDialog(
    currentStatus: String,
    currentRating: Int,
    currentPostNote: String,
    onDismiss: () -> Unit,
    onConfirm: (status: String, rating: Int, postCookNote: String) -> Unit
) {
    var selectedStatus by remember { mutableStateOf(currentStatus) }
    var selectedRating by remember { mutableIntStateOf(currentRating) }
    var note by remember { mutableStateOf(currentPostNote) }

    val statusOptions = remember {
        listOf(
            RecipeEntity.STATUS_VERIFIED to AppLocaleManager.tr("Проверено (Отличный рецепт)", "Verified (Great recipe)"),
            RecipeEntity.STATUS_NEEDS_WORK to AppLocaleManager.tr("Работа над ошибками", "Needs work"),
            RecipeEntity.STATUS_ARCHIVED to AppLocaleManager.tr("Архив", "Archive")
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = false),
        title = { Text(AppLocaleManager.tr("Приготовление завершено!", "Cooking Completed!"), fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(AppLocaleManager.tr("Выберите итоговый статус рецепта:", "Select final recipe status:"), fontWeight = FontWeight.SemiBold)

                statusOptions.forEach { (statusKey, label) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedStatus = statusKey }
                    ) {
                        RadioButton(
                            selected = selectedStatus == statusKey,
                            onClick = { selectedStatus = statusKey }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(label)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(AppLocaleManager.tr("Оценка блюда:", "Rate dish:"), fontWeight = FontWeight.SemiBold)

                StarRatingBar(
                    rating = selectedRating,
                    onRatingChanged = { selectedRating = it },
                    starSize = 28
                )

                Spacer(modifier = Modifier.height(4.dp))

                com.aetnox.cooking.ui.component.AdaptiveTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(AppLocaleManager.tr("Заметка по результату (что изменить на будущее)", "Post-cook note (what to improve next time)")) },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 4
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(selectedStatus, selectedRating, note) }) {
                Text(AppLocaleManager.tr("Сохранить результат", "Save result"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(AppLocaleManager.tr("Отмена", "Cancel"))
            }
        }
    )
}

@Composable
private fun CookStepTopBar(
    stepBarListState: androidx.compose.foundation.lazy.LazyListState,
    totalVirtualSteps: Int,
    currentStep: Int,
    onSelectStep: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        state = stepBarListState,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        items(count = totalVirtualSteps, key = { it }) { stepIdx ->
            val isSelected = currentStep == stepIdx
            val label = if (stepIdx == 0) {
                AppLocaleManager.tr("Подготовка", "Preparation")
            } else {
                AppLocaleManager.tr("Шаг $stepIdx", "Step $stepIdx")
            }
            com.aetnox.cooking.ui.component.AdaptiveFilterPill(
                selected = isSelected,
                onClick = { onSelectStep(stepIdx) },
                label = {
                    Text(
                        text = label,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1
                    )
                }
            )
        }
    }
}

private enum class CookAdvanceStage { START, NEXT, FINISH }

@Composable
private fun CookBottomAiButton(
    isAiOpen: Boolean,
    onClick: () -> Unit,
    size: Dp = 50.dp
) {
    val bg by animateColorAsState(
        targetValue = if (isAiOpen) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "aiBtnBg"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isAiOpen) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "aiBtnTint"
    )
    val animatedSize by animateDpAsState(
        targetValue = size,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "aiBtnSize"
    )

    Surface(
        shape = CircleShape,
        color = bg,
        border = if (isNothingTheme) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
        modifier = Modifier
            .size(animatedSize)
            .testTag("cook_ai_assistant_bottom_button")
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.fillMaxSize()
        ) {
            com.aetnox.cooking.ui.component.MochiAiIcon(
                size = 22.dp,
                contentDescription = AppLocaleManager.tr("ИИ-ассистент", "AI Assistant")
            )
        }
    }
}

@Composable
private fun CookStepBottomNavRow(
    currentStep: Int,
    totalSteps: Int,
    onBack: () -> Unit,
    onAdvance: () -> Unit,
    modifier: Modifier = Modifier,
    showAiButton: Boolean = false,
    isAiOpen: Boolean = false,
    onToggleAi: () -> Unit = {}
) {
    val isPrep = currentStep == 0
    val isLastStep = !isPrep && currentStep >= totalSteps
    val advanceStage = when {
        isPrep -> CookAdvanceStage.START
        isLastStep -> CookAdvanceStage.FINISH
        else -> CookAdvanceStage.NEXT
    }

    val backWeight by animateFloatAsState(
        targetValue = if (isPrep) 0f else 1f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "cookBackWeight"
    )
    val buttonHeight by animateDpAsState(
        targetValue = if (isPrep) 52.dp else 50.dp,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "cookNavHeight"
    )
    val advanceContainerColor by animateColorAsState(
        targetValue = if (isLastStep && isNothingTheme) NdTokens.AccentRed else MaterialTheme.colorScheme.primary,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "cookAdvanceColor"
    )

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (backWeight > 0.02f) {
            Box(
                modifier = Modifier
                    .weight(backWeight)
                    .clipToBounds()
            ) {
                OutlinedButton(
                    onClick = onBack,
                    enabled = !isPrep,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = buttonHeight)
                        .graphicsLayer {
                            alpha = ((backWeight - 0.15f) / 0.85f).coerceIn(0f, 1f)
                        }
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = AppLocaleManager.tr("Назад", "Back"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp * backWeight))
        }

        if (showAiButton) {
            CookBottomAiButton(
                isAiOpen = isAiOpen,
                onClick = onToggleAi,
                size = if (isPrep) 52.dp else 50.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
        }

        Button(
            onClick = onAdvance,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = advanceContainerColor),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = buttonHeight)
        ) {
            val spatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<androidx.compose.ui.unit.IntOffset>()
            val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
            AnimatedContent(
                targetState = advanceStage,
                transitionSpec = {
                    (slideInVertically(animationSpec = spatialSpec) { it / 3 } + fadeIn(animationSpec = effectsSpec))
                        .togetherWith(
                            slideOutVertically(animationSpec = spatialSpec) { -it / 3 } + fadeOut(animationSpec = effectsSpec)
                        )
                },
                label = "cookAdvanceContent"
            ) { stage ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = when (stage) {
                            CookAdvanceStage.START -> AppLocaleManager.tr("Начать готовку", "Start cooking")
                            CookAdvanceStage.NEXT -> AppLocaleManager.tr("Вперёд", "Next")
                            CookAdvanceStage.FINISH -> AppLocaleManager.tr("Завершить", "Finish")
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(if (stage == CookAdvanceStage.START) 8.dp else 6.dp))
                    Icon(
                        imageVector = if (stage == CookAdvanceStage.FINISH) Icons.Outlined.CheckCircle else Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null
                    )
                }
            }
        }
    }
}

@Composable
private fun CookStepHeaderCard(
    currentVirtualStep: Int,
    totalSteps: Int,
    progressFraction: Float,
    totalIngredients: Int,
    checkedPrepIngredients: Int,
    stepCheckedCount: Int,
    compactSpacing: Boolean,
    keepScreenOn: Boolean,
    onSpeakStep: (() -> Unit)? = null
) {
    com.aetnox.cooking.ui.component.AdaptiveCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.padding(if (compactSpacing) 12.dp else 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = if (currentVirtualStep == 0) {
                            AppLocaleManager.tr("ПОДГОТОВКА", "PREPARATION")
                        } else {
                            AppLocaleManager.tr("ШАГ $currentVirtualStep ИЗ $totalSteps", "STEP $currentVirtualStep OF $totalSteps")
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (totalIngredients > 0) {
                        val badgeCount = if (currentVirtualStep == 0) checkedPrepIngredients else stepCheckedCount
                        val badgeLabel = if (currentVirtualStep == 0) {
                            "$badgeCount/$totalIngredients"
                        } else {
                            AppLocaleManager.tr("Отмечено: $badgeCount", "Checked: $badgeCount")
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = if (isNothingTheme) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
                        ) {
                            Text(
                                text = badgeLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (onSpeakStep != null && currentVirtualStep > 0) {
                        IconButton(
                            onClick = onSpeakStep,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                                contentDescription = AppLocaleManager.tr("Озвучить шаг", "Speak step"),
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (keepScreenOn && !compactSpacing) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = AppLocaleManager.tr("Экран включен и не погаснет в процессе готовки", "Screen stays on during cooking"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            NDProgressBar(progress = progressFraction)

            if (currentVirtualStep > 0 && checkedPrepIngredients < totalIngredients && !compactSpacing) {
                val missingCount = totalIngredients - checkedPrepIngredients
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = if (isNothingTheme) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = AppLocaleManager.tr(
                            "На этапе подготовки не отмечено продуктов: $missingCount из $totalIngredients",
                            "Ingredients unchecked in preparation: $missingCount of $totalIngredients"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CookPrepReadyCard(
    checkedCount: Int,
    totalCount: Int,
    recipeImages: List<String>,
    isTabletop: Boolean,
    onSelectMedia: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (recipeImages.isNotEmpty() && !isTabletop) {
            com.aetnox.cooking.ui.component.AdaptiveCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "${AppLocaleManager.tr("Фотографии блюда", "Dish photos")} (${recipeImages.size}):",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    CookStepMediaGallery(
                        uris = recipeImages,
                        thumbSize = 110.dp,
                        onSelectMedia = onSelectMedia
                    )
                }
            }
        }

        com.aetnox.cooking.ui.component.AdaptiveCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(if (isTabletop) 16.dp else 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = AppLocaleManager.tr("Всё готово к старту", "Ready to cook"),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (isTabletop) {
                        AppLocaleManager.tr(
                            "Проверьте ингредиенты и порции на нижней панели и нажмите «Начать готовку».",
                            "Check ingredients and servings on the bottom deck and press \"Start cooking\"."
                        )
                    } else {
                        AppLocaleManager.tr(
                            "Отметьте подготовленные продукты на панели слева и нажмите «Начать готовку».",
                            "Check off prepared ingredients in the left pane and press \"Start cooking\"."
                        )
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (totalCount > 0) {
                    Text(
                        text = AppLocaleManager.tr(
                            "Подготовлено ингредиентов: $checkedCount из $totalCount",
                            "Prepared ingredients: $checkedCount of $totalCount"
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (checkedCount == totalCount) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CookStepMediaGallery(
    uris: List<String>,
    thumbSize: Dp,
    onSelectMedia: (String) -> Unit
) {
    val context = LocalContext.current
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(uris, key = { idx, uri -> "${idx}_$uri" }) { _, uriStr ->
            val isVideo = MediaViewerUtils.isVideoUri(uriStr, context)
            Box(
                modifier = Modifier
                    .size(thumbSize)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectMedia(uriStr) },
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
                            .size(34.dp)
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
            }
        }
    }
}

@Composable
private fun CookActiveStepScrollArea(
    step: StepEntity,
    virtualStep: Int,
    totalSteps: Int,
    recipe: RecipeEntity,
    recipeDetails: RecipeWithDetails,
    uiState: CookModeUiState,
    useCustomFont: Boolean,
    isLargeReadable: Boolean,
    cardInnerPadding: Dp,
    contentPadding: PaddingValues,
    showTimerInsideCard: Boolean,
    centerVertically: Boolean,
    strictCommandTimersOnly: Boolean = false,
    onToggleStepIngredient: (Long) -> Unit,
    onStartTimer: (Int) -> Unit,
    onResetTimer: () -> Unit,
    onAddTimerSeconds: (Int) -> Unit,
    onSpeakStep: () -> Unit,
    onSelectMedia: (String) -> Unit
) {
    val currentStepNum = step.stepNumber
    val timerState = uiState.stepTimers[currentStepNum]
    val parsedSeconds = remember(step.instructionText, strictCommandTimersOnly) {
        StepTimerParser.parseDurationInSeconds(step.instructionText, strictCommandTimersOnly)
    }
    val stepCheckedIngs = remember(uiState.stepCheckedTokens, recipeDetails.ingredients, currentStepNum) {
        recipeDetails.ingredients
            .filter { uiState.stepCheckedTokens.contains("${currentStepNum}_${it.id}") }
            .map { it.id }
            .toSet()
    }
    val stepImages = remember(step.imageUrisJson) {
        try {
            kotlinx.serialization.json.Json.decodeFromString<List<String>>(step.imageUrisJson)
        } catch (_: Exception) {
            emptyList()
        }
    }
    val progressFraction = (virtualStep + 1).toFloat() / (totalSteps + 1).toFloat()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val minViewportHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = minViewportHeight)
                .padding(contentPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = if (centerVertically) Arrangement.Center else Arrangement.Top
        ) {
            Column(
                modifier = Modifier
                    .testTag("cook_step_card_container_$virtualStep")
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CookStepHeaderCard(
                    currentVirtualStep = virtualStep,
                    totalSteps = totalSteps,
                    progressFraction = progressFraction,
                    totalIngredients = recipeDetails.ingredients.size,
                    checkedPrepIngredients = uiState.prepCheckedIngredients.size,
                    stepCheckedCount = stepCheckedIngs.size,
                    compactSpacing = !centerVertically,
                    keepScreenOn = uiState.keepScreenOn,
                    onSpeakStep = onSpeakStep
                )

                com.aetnox.cooking.ui.component.AdaptiveCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(modifier = Modifier.padding(cardInnerPadding)) {
                        StepTextWithBadges(
                            instructionText = step.instructionText,
                            ingredients = recipeDetails.ingredients,
                            baseServings = recipe.baseServings,
                            currentServings = uiState.currentServings,
                            checkedIngredients = stepCheckedIngs,
                            onToggleIngredientCheck = onToggleStepIngredient,
                            onStartTimer = { secs, _ -> onStartTimer(secs) },
                            useCustomFont = useCustomFont,
                            isLargeReadable = isLargeReadable
                        )

                        val durationToUse = timerState?.totalSeconds ?: parsedSeconds
                        if (showTimerInsideCard && durationToUse != null) {
                            Spacer(modifier = Modifier.height(18.dp))
                            StepTimerCard(
                                secondsRemaining = timerState?.secondsRemaining ?: durationToUse,
                                isRunning = timerState?.isRunning == true,
                                isFinished = timerState?.isFinished == true,
                                onStartPause = { onStartTimer(durationToUse) },
                                onReset = onResetTimer,
                                onAddSeconds = onAddTimerSeconds
                            )
                        }

                        if (stepImages.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(16.dp))
                            CookStepMediaGallery(
                                uris = stepImages,
                                thumbSize = 120.dp,
                                onSelectMedia = onSelectMedia
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CookPortionScalerCard(
    baseServings: Double,
    currentServings: Double,
    yieldUnit: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onSelectPreset: (Double) -> Unit,
    onOpenCustomDialog: () -> Unit
) {
    com.aetnox.cooking.ui.component.AdaptiveCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppLocaleManager.tr("Порции", "Servings"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    val yieldLabel = if (AppLocaleManager.isEnglish && yieldUnit == "порций") "servings" else yieldUnit
                    Text(
                        text = "${AppLocaleManager.tr("Базово", "Base")}: ${UnitConverter.formatAmount(baseServings, AppLocaleManager.tr("шт", "pcs"))} $yieldLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        IconButton(onClick = onDecrement, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Default.Remove, contentDescription = AppLocaleManager.tr("Меньше", "Less"), modifier = Modifier.size(18.dp))
                        }

                        Box(
                            modifier = Modifier
                                .expressivePress(pressedScale = 0.94f)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = if (isNothingTheme) null else androidx.compose.foundation.LocalIndication.current,
                                    onClick = onOpenCustomDialog
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            val yieldLabel = if (AppLocaleManager.isEnglish && yieldUnit == "порций") "servings" else yieldUnit
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RollingNumberText(
                                    text = UnitConverter.formatAmount(currentServings, AppLocaleManager.tr("шт", "pcs")),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = " $yieldLabel",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        IconButton(onClick = onIncrement, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Default.Add, contentDescription = AppLocaleManager.tr("Больше", "More"), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${AppLocaleManager.tr("Масштаб", "Scale")}:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                listOf(0.5 to "½×", 1.0 to "1×", 2.0 to "2×", 3.0 to "3×").forEach { (mult, label) ->
                    val targetServings = (baseServings * mult).coerceAtLeast(0.5)
                    val isSelected = kotlin.math.abs(currentServings - targetServings) < 0.05
                    val presetBg by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                        label = "portionPresetBg_$label"
                    )
                    val presetFg by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                        label = "portionPresetFg_$label"
                    )
                    Surface(
                        shape = CircleShape,
                        color = presetBg,
                        border = if (isNothingTheme) BorderStroke(1.dp, if (isSelected) NdTokens.AccentRed else MaterialTheme.colorScheme.outlineVariant) else null,
                        modifier = Modifier
                            .expressivePress(pressedScale = 0.92f)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = if (isNothingTheme) null else androidx.compose.foundation.LocalIndication.current
                            ) { onSelectPreset(targetServings) }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = presetFg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.cookIngredientsLazyItems(
    recipe: RecipeEntity,
    groupedIngredients: Map<String, List<IngredientEntity>>,
    currentServings: Double,
    checkedIngredients: Set<Long>,
    onDecrementServings: () -> Unit,
    onIncrementServings: () -> Unit,
    onSelectPreset: (Double) -> Unit,
    onOpenCustomServings: () -> Unit,
    onToggleIngredient: (Long) -> Unit,
    onSelectUnit: (Long, String) -> Unit
) {
    item(key = "pane_ing_header") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = AppLocaleManager.tr("Ингредиенты", "Ingredients"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            if (recipe.servingsEnabled) {
                CookPortionScalerCard(
                    baseServings = recipe.baseServings,
                    currentServings = currentServings,
                    yieldUnit = recipe.yieldUnit,
                    onDecrement = onDecrementServings,
                    onIncrement = onIncrementServings,
                    onSelectPreset = onSelectPreset,
                    onOpenCustomDialog = onOpenCustomServings
                )
            }
        }
    }

    groupedIngredients.forEach { (groupName, list) ->
        if (groupName.isNotEmpty()) {
            item(key = "pane_grp_$groupName") {
                Text(
                    text = groupName,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
        items(list, key = { "pane_ing_${it.id}" }) { ing ->
            IngredientChecklistItem(
                ingredient = ing,
                baseServings = recipe.baseServings,
                currentServings = currentServings,
                isChecked = checkedIngredients.contains(ing.id),
                onToggleCheck = { onToggleIngredient(ing.id) },
                onSelectUnit = { newUnit -> onSelectUnit(ing.id, newUnit) }
            )
        }
    }
}

@Composable
private fun CookIngredientsOverlayBody(
    recipe: RecipeEntity,
    groupedIngredients: Map<String, List<IngredientEntity>>,
    currentServings: Double,
    stepNumberForCheck: Int,
    stepCheckedTokens: Set<String>,
    onDecrementServings: () -> Unit,
    onIncrementServings: () -> Unit,
    onSelectPreset: (Double) -> Unit,
    onOpenCustomServings: () -> Unit,
    onToggleStepIngredient: (Long) -> Unit,
    onSelectUnit: (Long, String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = AppLocaleManager.tr("Ингредиенты", "Ingredients"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = AppLocaleManager.tr("Закрыть", "Close"))
            }
        }
        AdaptiveDivider()
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (recipe.servingsEnabled) {
                item(key = "overlay_servings") {
                    CookPortionScalerCard(
                        baseServings = recipe.baseServings,
                        currentServings = currentServings,
                        yieldUnit = recipe.yieldUnit,
                        onDecrement = onDecrementServings,
                        onIncrement = onIncrementServings,
                        onSelectPreset = onSelectPreset,
                        onOpenCustomDialog = onOpenCustomServings
                    )
                }
            }

            groupedIngredients.forEach { (groupName, list) ->
                if (groupName.isNotEmpty()) {
                    item(key = "overlay_grp_$groupName") {
                        Text(
                            text = groupName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                        )
                    }
                }
                items(list, key = { "overlay_ing_${it.id}" }) { ing ->
                    val isChecked = stepCheckedTokens.contains("${stepNumberForCheck}_${ing.id}")
                    IngredientChecklistItem(
                        ingredient = ing,
                        baseServings = recipe.baseServings,
                        currentServings = currentServings,
                        isChecked = isChecked,
                        onToggleCheck = { onToggleStepIngredient(ing.id) },
                        onSelectUnit = { newUnit -> onSelectUnit(ing.id, newUnit) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CookOverviewMediaCard(
    recipeTitle: String,
    recipeDescription: String = "",
    recipeStatus: String = RecipeEntity.STATUS_PLANNED,
    recipeRating: Int = 0,
    recipeImages: List<String>,
    prepTimeMinutes: Int,
    cookTimeMinutes: Int,
    onSelectMedia: (String) -> Unit
) {
    val context = LocalContext.current
    val totalMin = prepTimeMinutes + cookTimeMinutes

    com.aetnox.cooking.ui.component.AdaptiveCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (recipeImages.isNotEmpty()) {
                val heroUri = recipeImages.first()
                val heroRequest = remember(heroUri) {
                    coil.request.ImageRequest.Builder(context.applicationContext)
                        .data(heroUri)
                        .size(720, 360)
                        .precision(coil.size.Precision.INEXACT)
                        .allowRgb565(true)
                        .build()
                }
                val isHeroVideo = MediaViewerUtils.isVideoUri(heroUri, context)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(216.dp)
                        .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        .clickable { onSelectMedia(heroUri) },
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = heroRequest,
                        contentDescription = recipeTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (isHeroVideo) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .background(Color.Black.copy(alpha = 0.6f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.PlayArrow,
                                contentDescription = AppLocaleManager.tr("Видео", "Video"),
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RecipeStatusChip(status = recipeStatus)
                    if (recipeRating > 0) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)) {
                                DotRatingBar(rating = recipeRating, dotSize = 7.dp, showNumericLabel = true)
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (recipeImages.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Restaurant,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Text(
                        text = recipeTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (recipeDescription.isNotBlank()) {
                    Text(
                        text = recipeDescription,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (totalMin > 0) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (prepTimeMinutes > 0) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = "${AppLocaleManager.tr("Подготовка", "Prep")}: $prepTimeMinutes ${AppLocaleManager.tr("мин", "min")}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                        if (cookTimeMinutes > 0) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = "${AppLocaleManager.tr("Готовка", "Cook")}: $cookTimeMinutes ${AppLocaleManager.tr("мин", "min")}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Timer,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "$totalMin ${AppLocaleManager.tr("мин", "min")}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                if (recipeImages.size > 1) {
                    CookStepMediaGallery(
                        uris = recipeImages.drop(1),
                        thumbSize = 72.dp,
                        onSelectMedia = onSelectMedia
                    )
                }
            }
        }
    }
}

@Composable
private fun OverviewMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun CookOverviewChefAndNutritionSection(
    recipe: RecipeEntity
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (recipe.chefHeatingType.isNotBlank() || recipe.chefTemperature.isNotBlank() ||
            recipe.chefTiming.isNotBlank() || recipe.chefReadinessSign.isNotBlank() ||
            recipe.prepTimeMinutes > 0 || recipe.cookTimeMinutes > 0
        ) {
            com.aetnox.cooking.ui.component.AdaptiveCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        com.aetnox.cooking.ui.component.MochiAiIcon(size = 20.dp)
                        Text(
                            text = AppLocaleManager.tr("Шпаргалка шефа", "Chef's cheat sheet"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }

                    val tiles = buildList {
                        if (recipe.chefHeatingType.isNotBlank()) {
                            add(AppLocaleManager.tr("Нагрев", "Heating") to recipe.chefHeatingType)
                        }
                        if (recipe.chefTemperature.isNotBlank()) {
                            add(AppLocaleManager.tr("Температура", "Temperature") to recipe.chefTemperature)
                        }
                        if (recipe.chefTiming.isNotBlank() || recipe.cookTimeMinutes > 0) {
                            val timeText = recipe.chefTiming.ifBlank { "${recipe.cookTimeMinutes} ${AppLocaleManager.tr("мин", "min")}" }
                            add(AppLocaleManager.tr("Тайминг", "Timing") to timeText)
                        }
                        if (recipe.prepTimeMinutes > 0) {
                            add(AppLocaleManager.tr("Подготовка", "Prep") to "${recipe.prepTimeMinutes} ${AppLocaleManager.tr("мин", "min")}")
                        }
                    }

                    if (tiles.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            tiles.forEach { (label, value) ->
                                OverviewMetricTile(label = label, value = value)
                            }
                        }
                    }

                    if (recipe.chefReadinessSign.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = AppLocaleManager.tr("Признак готовности", "Readiness sign"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = recipe.chefReadinessSign,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        if (recipe.calories != null || recipe.protein != null || recipe.fat != null || recipe.carbs != null) {
            com.aetnox.cooking.ui.component.AdaptiveCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = AppLocaleManager.tr("Пищевая ценность (на порцию)", "Nutritional Value (per serving)"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    val calWord = AppLocaleManager.tr("ккал", "kcal")
                    val gWord = AppLocaleManager.tr("г", "g")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        recipe.calories?.let {
                            OverviewMetricTile(
                                label = AppLocaleManager.tr("Калории", "Calories"),
                                value = "${it.toInt()} $calWord",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        recipe.protein?.let {
                            OverviewMetricTile(
                                label = AppLocaleManager.tr("Белки", "Protein"),
                                value = "${UnitConverter.formatAmount(it, "г")}$gWord",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        recipe.fat?.let {
                            OverviewMetricTile(
                                label = AppLocaleManager.tr("Жиры", "Fat"),
                                value = "${UnitConverter.formatAmount(it, "г")}$gWord",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        recipe.carbs?.let {
                            OverviewMetricTile(
                                label = AppLocaleManager.tr("Углеводы", "Carbs"),
                                value = "${UnitConverter.formatAmount(it, "г")}$gWord",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        if (recipe.notes.isNotBlank()) {
            com.aetnox.cooking.ui.component.AdaptiveCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = AppLocaleManager.tr("Заметки шефа", "Chef notes"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = recipe.notes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (recipe.postCookNote.isNotBlank()) {
            com.aetnox.cooking.ui.component.AdaptiveCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = AppLocaleManager.tr("Заметка после готовки", "Post-cook note"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = recipe.postCookNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (recipe.rawNotes.isNotBlank()) {
            com.aetnox.cooking.ui.component.AdaptiveCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = AppLocaleManager.tr("Быстрая заметка черновика", "Quick draft note"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Text(
                        text = recipe.rawNotes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }

        if (recipe.sourceUrl.isNotBlank()) {
            val uriHandler = LocalUriHandler.current
            com.aetnox.cooking.ui.component.AdaptiveCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    try {
                        uriHandler.openUri(recipe.sourceUrl.trim())
                    } catch (_: Exception) {
                    }
                },
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = AppLocaleManager.tr("Источник рецепта", "Recipe source"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = recipe.sourceUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

