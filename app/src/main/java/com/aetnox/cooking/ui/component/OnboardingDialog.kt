package com.aetnox.cooking.ui.component

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.aetnox.cooking.data.local.AppSettings
import com.aetnox.cooking.data.local.AppSettingsManager
import com.aetnox.cooking.domain.translation.MlKitLanguageManager
import com.aetnox.cooking.ui.theme.AlertDialog
import com.aetnox.cooking.ui.theme.Button
import com.aetnox.cooking.ui.theme.CookinCenteredScreenBox
import com.aetnox.cooking.ui.theme.CookinHaptic
import com.aetnox.cooking.ui.theme.CookinTabTransition
import com.aetnox.cooking.ui.theme.Dialog
import com.aetnox.cooking.ui.theme.LocalCookinWindowLayout
import com.aetnox.cooking.ui.theme.NdTokens
import com.aetnox.cooking.ui.theme.OutlinedButton
import com.aetnox.cooking.ui.theme.TextButton
import com.aetnox.cooking.ui.theme.cookinCollapseOut
import com.aetnox.cooking.ui.theme.cookinExpandIn
import com.aetnox.cooking.ui.theme.isNothingTheme
import com.aetnox.cooking.ui.util.AppLocaleManager
import com.aetnox.cooking.ui.viewmodel.BackupUiState
import com.aetnox.cooking.ui.viewmodel.BackupViewModel
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class OnboardingStage(
    val titleRu: String,
    val titleEn: String,
    val subtitleRu: String,
    val subtitleEn: String
) {
    INTRO(
        titleRu = "Добро пожаловать в Cookin",
        titleEn = "Welcome to Cookin",
        subtitleRu = "Готовим твою персональную кулинарную книгу...",
        subtitleEn = "Preparing your personal cookbook..."
    ),
    LANGUAGE(
        titleRu = "Язык и перевод",
        titleEn = "Language & Translation",
        subtitleRu = "Выберите язык интерфейса и офлайн-перевода рецептов",
        subtitleEn = "Pick your interface language and offline recipe translation"
    ),
    STYLE(
        titleRu = "Стиль и палитра",
        titleEn = "Style & Palette",
        subtitleRu = "Все темы, шрифты и превью работают в реальном времени",
        subtitleEn = "All themes, fonts and live previews update instantly"
    ),
    FEATURES(
        titleRu = "Что умеет Cookin",
        titleEn = "What Cookin Can Do",
        subtitleRu = "Умная готовка, ИИ-помощник, облачный хаб и корзина",
        subtitleEn = "Smart cook mode, AI assistant, Cloud Hub and grocery cart"
    ),
    ACCOUNT(
        titleRu = "Аккаунт и облако",
        titleEn = "Account & Cloud",
        subtitleRu = "Синхронизация и бэкапы через Google — по желанию",
        subtitleEn = "Optional sync and backups with your Google account"
    ),
    READY(
        titleRu = "Всё готово к готовке!",
        titleEn = "Ready to Cook!",
        subtitleRu = "Настройки сохранены — откройте книгу или демо-рецепт",
        subtitleEn = "Your setup is saved — open your cookbook or try the sample dish"
    )
}

private val mlKitBackgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OnboardingDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    backupViewModel: BackupViewModel? = null,
    onOpenSampleRecipe: () -> Unit = {}
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val windowLayout = LocalCookinWindowLayout.current
    val isNothing = isNothingTheme

    var currentStage by rememberSaveable { mutableStateOf(OnboardingStage.INTRO) }
    val setupStages = remember {
        listOf(
            OnboardingStage.LANGUAGE,
            OnboardingStage.STYLE,
            OnboardingStage.FEATURES,
            OnboardingStage.ACCOUNT,
            OnboardingStage.READY
        )
    }

    // Состояние единой сквозной заставки Mochi -> живой логотип в шапке
    var animTimeSec by remember { mutableFloatStateOf(0f) }
    var replayGen by remember { mutableIntStateOf(0) }
    val squishAnim = remember { Animatable(0f) }

    LaunchedEffect(replayGen) {
        animTimeSec = 0f
        repeat(2) { withFrameNanos {} }
        if (replayGen == 0) {
            delay(180L)
        }
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.033f)
                    animTimeSec += dt
                }
                lastNanos = frameNanos
            }
        }
    }

    // После сборки логотипа в интро плавно поднимаем его вверх и переходим к настройке
    val introFinished = animTimeSec >= MochiTimeline.TOTAL + 0.85f
    LaunchedEffect(currentStage, introFinished) {
        if (currentStage == OnboardingStage.INTRO && introFinished) {
            currentStage = OnboardingStage.LANGUAGE
        }
    }

    val appSettings by remember(context) {
        AppSettingsManager.getSettingsFlow(context)
    }.collectAsState(
        initial = AppSettings(
            themeStyle = AppSettingsManager.getDefaultThemeStyle(),
            appFont = AppSettingsManager.getCachedAppFont(context)
        )
    )
    val backupUiState = backupViewModel?.uiState?.collectAsState()?.value ?: BackupUiState()

    var downloadedMlKitModels by remember { mutableStateOf<List<TranslateRemoteModel>>(emptyList()) }
    var downloadingLangCode by remember { mutableStateOf<String?>(null) }
    var mlKitStatusMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        backupViewModel?.initSessionObserver(context)
        downloadedMlKitModels = MlKitLanguageManager.getDownloadedModels()
    }

    val startBackgroundModelDownload: (String) -> Unit = { langCode ->
        if (langCode.isNotBlank() && langCode != "system" && langCode != TranslateLanguage.ENGLISH) {
            downloadingLangCode = langCode
            mlKitStatusMessage = AppLocaleManager.tr(
                "Загрузка языкового пакета в фоне (~30 МБ)...",
                "Downloading language pack in background (~30 MB)..."
            )
            mlKitBackgroundScope.launch {
                val res = MlKitLanguageManager.downloadModel(langCode)
                val updated = MlKitLanguageManager.getDownloadedModels()
                withContext(Dispatchers.Main) {
                    downloadingLangCode = null
                    downloadedMlKitModels = updated
                    mlKitStatusMessage = res.fold(
                        onSuccess = {
                            AppLocaleManager.tr(
                                "Языковой пакет готов для офлайн-перевода",
                                "Language pack is ready for offline translation"
                            )
                        },
                        onFailure = { err ->
                            AppLocaleManager.tr(
                                "Не удалось загрузить пакет: ${err.localizedMessage ?: "ошибка сети"}",
                                "Failed to download pack: ${err.localizedMessage ?: "network error"}"
                            )
                        }
                    )
                }
            }
        }
    }

    val finishOnboarding: () -> Unit = {
        MochiReleaseTracker.markReleaseDialogSeen(context)
        onDismissRequest()
    }

    val finishWithSample: () -> Unit = {
        MochiReleaseTracker.markReleaseDialogSeen(context)
        onOpenSampleRecipe()
    }

    val enterSetupFromIntro: () -> Unit = {
        haptic.performHapticFeedback(CookinHaptic.Tap)
        if (animTimeSec < MochiTimeline.TOTAL) {
            animTimeSec = MochiTimeline.TOTAL
        }
        currentStage = OnboardingStage.LANGUAGE
    }

    val isIntro = currentStage == OnboardingStage.INTRO
    val targetHeroHeight = if (isIntro) {
        if (windowLayout.isCompactHeight) 200.dp else 270.dp
    } else {
        if (windowLayout.isCompactHeight) 78.dp else 104.dp
    }
    val heroHeight by animateDpAsState(
        targetValue = targetHeroHeight,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 300f),
        label = "onboardingHeroHeight"
    )
    val heroCorner by animateDpAsState(
        targetValue = if (isIntro) 26.dp else 20.dp,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 320f),
        label = "onboardingHeroCorner"
    )

    val dialogCardContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (!windowLayout.isMediumOrWider && !windowLayout.isCompactHeight) {
                        Modifier.windowInsetsPadding(WindowInsets.systemBars)
                    } else {
                        Modifier
                    }
                )
        ) {
            // Верхняя строка: в настройке — сегментный прогресс и «Пропустить»
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = if (windowLayout.isCompactHeight) 6.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (isIntro) {
                    Spacer(modifier = Modifier.width(1.dp))
                } else {
                    val activeSetupIdx = setupStages.indexOf(currentStage).coerceAtLeast(0)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        setupStages.forEachIndexed { idx, _ ->
                            val activeColor by animateColorAsState(
                                targetValue = when {
                                    idx <= activeSetupIdx ->
                                        if (isNothing) NdTokens.AccentRed else MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                },
                                label = "stepSegmentColor_$idx"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(activeColor)
                            )
                        }
                    }
                }

                TextButton(
                    onClick = {
                        haptic.performHapticFeedback(CookinHaptic.Tap)
                        if (isIntro) enterSetupFromIntro() else finishOnboarding()
                    },
                    shape = CircleShape
                ) {
                    Text(
                        text = AppLocaleManager.tr("Пропустить", "Skip"),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Центрирующий спейсер только в INTRO — при переходе к настройке логотип плавно уезжает вверх
            if (isIntro) {
                Spacer(modifier = Modifier.weight(1f))
            }

            // Единый живой холст заставки -> компактная шапка с живым логотипом
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(heroHeight)
                    .clip(RoundedCornerShape(heroCorner))
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                        RoundedCornerShape(heroCorner)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        scope.launch {
                            squishAnim.snapTo(1f)
                            squishAnim.animateTo(
                                0f,
                                animationSpec = spring(
                                    dampingRatio = 0.35f,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                MochiAssemblyAnimation(
                    timeSec = animTimeSec,
                    squishFactor = squishAnim.value,
                    isNothingTheme = false, // Отключена тёмная тема анимации по просьбе
                    modifier = Modifier.fillMaxSize()
                )

                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        replayGen++
                    },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.84f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(if (isIntro) 10.dp else 6.dp)
                        .size(if (isIntro) 34.dp else 28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = AppLocaleManager.tr("Начать заново", "Replay"),
                            modifier = Modifier.size(if (isIntro) 18.dp else 15.dp)
                        )
                    }
                }
            }

            // Подпись и кнопка под заставкой только в INTRO
            AnimatedVisibility(
                visible = isIntro,
                enter = fadeIn(),
                exit = fadeOut() + cookinCollapseOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = AppLocaleManager.tr(currentStage.titleRu, currentStage.titleEn),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = AppLocaleManager.tr(currentStage.subtitleRu, currentStage.subtitleEn),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = enterSetupFromIntro,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = AppLocaleManager.tr("Начать настройку", "Start Setup"),
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (isIntro) {
                Spacer(modifier = Modifier.weight(1f))
            }

            // Тело 5 шагов настройки и обучения
            AnimatedVisibility(
                visible = !isIntro,
                enter = cookinExpandIn(),
                exit = fadeOut(),
                modifier = if (isIntro) Modifier else Modifier.weight(1f)
            ) {
                if (!isIntro) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        CookinTabTransition(
                            targetTab = currentStage.ordinal,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) { stageOrd ->
                            val stage = OnboardingStage.entries[stageOrd.coerceIn(1, OnboardingStage.entries.lastIndex)]
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(
                                        horizontal = if (windowLayout.isMediumOrWider) 28.dp else 20.dp,
                                        vertical = if (windowLayout.isCompactHeight) 10.dp else 14.dp
                                    ),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = AppLocaleManager.tr(stage.titleRu, stage.titleEn),
                                    style = if (windowLayout.isCompactHeight) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = AppLocaleManager.tr(stage.subtitleRu, stage.subtitleEn),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(14.dp))

                                when (stage) {
                                    OnboardingStage.INTRO -> Unit
                                    OnboardingStage.LANGUAGE -> OnboardingLanguageStep(
                                        appSettings = appSettings,
                                        downloadedModels = downloadedMlKitModels,
                                        downloadingLangCode = downloadingLangCode,
                                        statusMessage = mlKitStatusMessage,
                                        onDownloadPack = startBackgroundModelDownload
                                    )
                                    OnboardingStage.STYLE -> OnboardingStyleStep(appSettings = appSettings)
                                    OnboardingStage.FEATURES -> OnboardingFeaturesStep()
                                    OnboardingStage.ACCOUNT -> OnboardingAccountStep(
                                        backupViewModel = backupViewModel,
                                        backupUiState = backupUiState,
                                        onContinueWithoutAccount = {
                                            haptic.performHapticFeedback(CookinHaptic.Tap)
                                            currentStage = OnboardingStage.READY
                                        }
                                    )
                                    OnboardingStage.READY -> OnboardingReadyStep(
                                        backupUiState = backupUiState,
                                        onFinish = finishOnboarding,
                                        onOpenSampleRecipe = finishWithSample
                                    )
                                }
                            }
                        }

                        // Нижняя панель переключения шагов
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = if (windowLayout.isCompactHeight) 8.dp else 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val currentSetupIdx = setupStages.indexOf(currentStage)
                            if (currentSetupIdx > 0) {
                                OutlinedButton(
                                    onClick = {
                                        haptic.performHapticFeedback(CookinHaptic.Tap)
                                        currentStage = setupStages[currentSetupIdx - 1]
                                    },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(AppLocaleManager.tr("Назад", "Back"))
                                }
                            } else {
                                Spacer(modifier = Modifier.width(1.dp))
                            }

                            if (currentStage != OnboardingStage.READY) {
                                Button(
                                    onClick = {
                                        haptic.performHapticFeedback(CookinHaptic.Tap)
                                        if (currentSetupIdx in 0 until setupStages.lastIndex) {
                                            currentStage = setupStages[currentSetupIdx + 1]
                                        }
                                    },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = AppLocaleManager.tr("Далее", "Next"),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    Dialog(
        onDismissRequest = finishOnboarding,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        if (!windowLayout.isMediumOrWider && !windowLayout.isCompactHeight) {
            Surface(
                modifier = modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.onBackground
            ) {
                dialogCardContent()
            }
        } else {
            val maxCardHeight = (windowLayout.heightDp * 0.90f).coerceIn(340.dp, 820.dp)
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (isNothing) 0.78f else 0.54f))
                    .windowInsetsPadding(WindowInsets.systemBars)
                    .padding(horizontal = 24.dp, vertical = if (windowLayout.isCompactHeight) 10.dp else 24.dp)
            ) {
                CookinCenteredScreenBox(maxWidth = 720.dp) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .height(maxCardHeight),
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.background,
                        contentColor = MaterialTheme.colorScheme.onBackground,
                        tonalElevation = if (isNothing) 0.dp else 3.dp,
                        shadowElevation = if (isNothing) 0.dp else 12.dp,
                        border = BorderStroke(
                            1.dp,
                            if (isNothing) MaterialTheme.colorScheme.outlineVariant
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )
                    ) {
                        dialogCardContent()
                    }
                }
            }
        }
    }

    if (backupUiState.showDeviceLimitDialog && backupViewModel != null) {
        AlertDialog(
            onDismissRequest = { backupViewModel.dismissDeviceLimitDialog() },
            title = {
                Text(
                    AppLocaleManager.tr("Лимит устройств", "Device Limit Reached"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    AppLocaleManager.tr(
                        "На вашем Google-аккаунте уже активно 2 устройства. Вытеснить самое старое устройство и войти на этом?",
                        "Your Google account already has 2 active devices. Evict the oldest device and sign in here?"
                    )
                )
            },
            confirmButton = {
                Button(onClick = {
                    backupViewModel.confirmEvictOldestAndSignIn(
                        context = context,
                        onError = { err -> Toast.makeText(context, err, Toast.LENGTH_LONG).show() }
                    )
                }) {
                    Text(AppLocaleManager.tr("Вытеснить и войти", "Evict & Sign In"))
                }
            },
            dismissButton = {
                TextButton(onClick = { backupViewModel.dismissDeviceLimitDialog() }) {
                    Text(AppLocaleManager.tr("Отмена", "Cancel"))
                }
            }
        )
    }
}
