package com.aetnox.cooking.ui.component

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SoupKitchen
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.aetnox.cooking.data.local.AppFont
import com.aetnox.cooking.data.local.AppSettings
import com.aetnox.cooking.data.local.AppSettingsManager
import com.aetnox.cooking.data.local.AppThemeStyle
import com.aetnox.cooking.data.remote.AppStartupManager
import com.aetnox.cooking.data.remote.DeviceUtils
import com.aetnox.cooking.domain.translation.MlKitLanguageManager
import com.aetnox.cooking.ui.theme.AlertDialog
import com.aetnox.cooking.ui.theme.AppTheme
import com.aetnox.cooking.ui.theme.Button
import com.aetnox.cooking.ui.theme.CookinCenteredScreenBox
import com.aetnox.cooking.ui.theme.CookinHaptic
import com.aetnox.cooking.ui.theme.CookinLoadingIndicator
import com.aetnox.cooking.ui.theme.CookinTabTransition
import com.aetnox.cooking.ui.theme.CustomThemeManager
import com.aetnox.cooking.ui.theme.Dialog
import com.aetnox.cooking.ui.theme.FilledTonalButton
import com.aetnox.cooking.ui.theme.IconButton
import com.aetnox.cooking.ui.theme.LocalCookinWindowLayout
import com.aetnox.cooking.ui.theme.NdTokens
import com.aetnox.cooking.ui.theme.OutlinedButton
import com.aetnox.cooking.ui.theme.Switch
import com.aetnox.cooking.ui.theme.TextButton
import com.aetnox.cooking.ui.theme.ThemeManager
import com.aetnox.cooking.ui.theme.cookinCollapseOut
import com.aetnox.cooking.ui.theme.cookinExpandIn
import com.aetnox.cooking.ui.theme.expressivePress
import com.aetnox.cooking.ui.theme.isNothingTheme
import com.aetnox.cooking.ui.theme.themePreviewSwatches
import com.aetnox.cooking.ui.util.AppLanguage
import com.aetnox.cooking.ui.util.AppLocaleManager
import com.aetnox.cooking.ui.util.FormatUtils
import com.aetnox.cooking.ui.viewmodel.BackupUiState
import com.aetnox.cooking.ui.viewmodel.BackupViewModel
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private enum class OnboardingPhase {
    SETUP,
    TOUR,
    FINALE
}

private enum class OnboardingStep(
    val phase: OnboardingPhase,
    val icon: ImageVector,
    val titleRu: String,
    val titleEn: String,
    val descRu: String,
    val descEn: String
) {
    SETUP_LANGUAGE(
        phase = OnboardingPhase.SETUP,
        icon = Icons.Default.Translate,
        titleRu = "Язык и перевод рецептов",
        titleEn = "Language & Recipe Translation",
        descRu = "Выберите язык интерфейса и целевой язык офлайн-перевода через Google ML Kit. Все изменения применяются сразу.",
        descEn = "Choose app interface language and target offline translation language via Google ML Kit. Changes apply immediately."
    ),
    SETUP_APPEARANCE(
        phase = OnboardingPhase.SETUP,
        icon = Icons.Default.Palette,
        titleRu = "Оформление и шрифт",
        titleEn = "Appearance & Typography",
        descRu = "Настройте визуальный стиль Nothing OS или Material 3, цветовую палитру и основной шрифт с мгновенным превью.",
        descEn = "Customize Nothing OS or Material 3 style, color preset, and main typography with an instant live preview."
    ),
    SETUP_ACCOUNT(
        phase = OnboardingPhase.SETUP,
        icon = Icons.Default.CloudSync,
        titleRu = "Аккаунт и облако",
        titleEn = "Account & Cloud Sync",
        descRu = "При желании подключите аккаунт для облачных бэкапов, Google Диска и Хаба — или продолжайте полностью офлайн.",
        descEn = "Optionally link an account for cloud backups, Google Drive sync, and Hub publishing — or continue completely offline."
    ),
    TOUR_COOKBOOK(
        phase = OnboardingPhase.TOUR,
        icon = Icons.AutoMirrored.Filled.MenuBook,
        titleRu = "Книга рецептов, поиск и организация",
        titleEn = "Cookbook, Search & Organization",
        descRu = "Офлайн-база Room + мгновенный FTS5-поиск, статусы готовности, локальные подборки, быстрый черновик, импорт и печать на A4 (включая Eco-режим).",
        descEn = "Offline Room DB + instant FTS5 search, recipe statuses, local collections, quick draft, recipe import, and A4 printing (including Eco mode)."
    ),
    TOUR_COOK_MODE(
        phase = OnboardingPhase.TOUR,
        icon = Icons.Default.SoupKitchen,
        titleRu = "Режим готовки и Hands-Free",
        titleEn = "Cook Mode & Hands-Free",
        descRu = "Пошаговый режим и обзор, inline-чипы с автопересчётом порций и конвертером плотностей, мульти-таймеры с догоном после закрытия, голос и Tabletop-режим.",
        descEn = "Step-by-step & overview tabs, inline chips with portion scaling & density converter, multi-timers with background catch-up, voice control, and Tabletop layout."
    ),
    TOUR_AI(
        phase = OnboardingPhase.TOUR,
        icon = Icons.Default.SmartToy,
        titleRu = "ИИ-инструменты и су-шеф",
        titleEn = "AI Tools & Sous-Chef",
        descRu = "ИИ-оцифровка текста и фото, двухфазный ИИ-поиск (локально + в облаке, подбор блюд и меню), ассистент при готовке, «Разбор полётов» с автоправкой и прямой ключ Gemini API.",
        descEn = "AI text & photo digitization, two-phase AI search (local + cloud, dish & menu builder), in-cook assistant, Post-Cook Debrief auto-patching, and direct Gemini API key."
    ),
    TOUR_CLOUD_HUB(
        phase = OnboardingPhase.TOUR,
        icon = Icons.Default.Public,
        titleRu = "Облачный хаб, подборки и авторы",
        titleEn = "Cloud Hub, Collections & Authors",
        descRu = "Каталог рецептов сообщества, публикация и доступ к подборкам по 10-значному коду, локальные подписки на любимых авторов без спама и рейтинг из 5 точек.",
        descEn = "Community recipe catalog, publishing & 10-digit code access for collections, spam-free local author subscriptions, and 5-dot matrix rating."
    ),
    TOUR_CART_BACKUPS(
        phase = OnboardingPhase.TOUR,
        icon = Icons.Default.ShoppingCart,
        titleRu = "Корзина покупок и бэкапы",
        titleEn = "Shopping Cart & Backups",
        descRu = "Умная корзина с автосуммированием ингредиентов по категориям, дельта-синк и выборочное восстановление ZIP через Google Диск, серверный бэкап и локальный JSON.",
        descEn = "Smart shopping cart auto-summing ingredients by category, Google Drive delta-sync & selective ZIP restore, server backup, and local JSON export."
    ),
    FINALE(
        phase = OnboardingPhase.FINALE,
        icon = Icons.Default.Restaurant,
        titleRu = "Всё готово к готовке!",
        titleEn = "Ready to Start Cooking!",
        descRu = "Выбор сохранён. Начните с собственной книги или откройте готовый демо-рецепт с таймерами и умными чипами.",
        descEn = "Your preferences are saved. Start with your own cookbook or open the sample recipe with timers and smart chips."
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
    val windowLayout = LocalCookinWindowLayout.current
    val steps = remember { OnboardingStep.entries }
    var currentStepIndex by rememberSaveable { mutableIntStateOf(0) }
    val currentStep = steps[currentStepIndex.coerceIn(0, steps.lastIndex)]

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
                kotlinx.coroutines.withContext(Dispatchers.Main) {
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

    val progressFraction = (currentStepIndex + 1).toFloat() / steps.size.toFloat()
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "onboardingProgress"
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
            // Header: phase badge + Skip always visible
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (windowLayout.isCompactHeight) 16.dp else 20.dp,
                        vertical = if (windowLayout.isCompactHeight) 8.dp else 12.dp
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val phaseBadgeText = when (currentStep.phase) {
                    OnboardingPhase.SETUP -> AppLocaleManager.tr(
                        "НАСТРОЙКА • ${currentStepIndex + 1}/3",
                        "SETUP • ${currentStepIndex + 1}/3"
                    )
                    OnboardingPhase.TOUR -> AppLocaleManager.tr(
                        "ВОЗМОЖНОСТИ • ${currentStepIndex - 2}/5",
                        "FEATURES • ${currentStepIndex - 2}/5"
                    )
                    OnboardingPhase.FINALE -> AppLocaleManager.tr(
                        "ФИНАЛ",
                        "FINISH"
                    )
                }
                NDTag(
                    text = phaseBadgeText,
                    accent = currentStep.phase == OnboardingPhase.FINALE
                )

                TextButton(
                    onClick = {
                        haptic.performHapticFeedback(CookinHaptic.Tap)
                        onDismissRequest()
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

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (windowLayout.isCompactHeight) 16.dp else 20.dp)
                    .height(4.dp)
                    .clip(CircleShape),
                color = if (isNothingTheme) NdTokens.AccentRed else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            // Main animated step body
            CookinTabTransition(
                targetTab = currentStepIndex,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { stepIdx ->
                val step = steps[stepIdx.coerceIn(0, steps.lastIndex)]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            horizontal = if (windowLayout.isMediumOrWider) 28.dp else 20.dp,
                            vertical = if (windowLayout.isCompactHeight) 12.dp else 18.dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val iconContainerSize = if (windowLayout.isCompactHeight) 48.dp else 64.dp
                    Surface(
                        shape = CircleShape,
                        color = if (isNothingTheme) NdTokens.AccentRedSoft else MaterialTheme.colorScheme.primaryContainer,
                        border = if (isNothingTheme) BorderStroke(1.dp, NdTokens.AccentRed.copy(alpha = 0.6f)) else null,
                        modifier = Modifier.size(iconContainerSize)
                    ) {
                        Icon(
                            imageVector = step.icon,
                            contentDescription = null,
                            tint = if (isNothingTheme) NdTokens.AccentRed else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .padding(if (windowLayout.isCompactHeight) 11.dp else 15.dp)
                                .fillMaxSize()
                        )
                    }

                    Spacer(modifier = Modifier.height(if (windowLayout.isCompactHeight) 10.dp else 14.dp))

                    Text(
                        text = AppLocaleManager.tr(step.titleRu, step.titleEn),
                        style = if (windowLayout.isCompactHeight) {
                            MaterialTheme.typography.titleLarge
                        } else {
                            MaterialTheme.typography.headlineSmall
                        },
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = AppLocaleManager.tr(step.descRu, step.descEn),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(if (windowLayout.isCompactHeight) 12.dp else 18.dp))

                    when (step) {
                        OnboardingStep.SETUP_LANGUAGE -> SetupLanguageStepContent(
                            appSettings = appSettings,
                            downloadedModels = downloadedMlKitModels,
                            downloadingLangCode = downloadingLangCode,
                            statusMessage = mlKitStatusMessage,
                            onDownloadPack = startBackgroundModelDownload
                        )
                        OnboardingStep.SETUP_APPEARANCE -> SetupAppearanceStepContent(
                            appSettings = appSettings
                        )
                        OnboardingStep.SETUP_ACCOUNT -> SetupAccountStepContent(
                            backupViewModel = backupViewModel,
                            backupUiState = backupUiState,
                            onContinueWithoutAccount = {
                                if (currentStepIndex < steps.lastIndex) currentStepIndex++
                            }
                        )
                        OnboardingStep.TOUR_COOKBOOK -> TourCookbookMock()
                        OnboardingStep.TOUR_COOK_MODE -> TourCookModeMock()
                        OnboardingStep.TOUR_AI -> TourAiMock()
                        OnboardingStep.TOUR_CLOUD_HUB -> TourCloudHubMock()
                        OnboardingStep.TOUR_CART_BACKUPS -> TourCartBackupsMock()
                        OnboardingStep.FINALE -> FinaleStepContent(
                            appSettings = appSettings,
                            backupUiState = backupUiState
                        )
                    }
                }
            }

            // Footer: step dots + navigation buttons
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (windowLayout.isMediumOrWider) 28.dp else 20.dp,
                        vertical = if (windowLayout.isCompactHeight) 10.dp else 16.dp
                    )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    steps.indices.forEach { idx ->
                        val active = idx == currentStepIndex
                        val pillWidth by animateFloatAsState(
                            targetValue = if (active) 22f else 8f,
                            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                            label = "stepDotWidth"
                        )
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .width(pillWidth.dp)
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        active && isNothingTheme -> NdTokens.AccentRed
                                        active -> MaterialTheme.colorScheme.primary
                                        idx < currentStepIndex -> MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                        else -> MaterialTheme.colorScheme.outlineVariant
                                    }
                                )
                                .clickable { currentStepIndex = idx }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (windowLayout.isCompactHeight) 10.dp else 14.dp))

                if (currentStep == OnboardingStep.FINALE) {
                    if (windowLayout.widthDp >= 520.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { currentStepIndex-- },
                                shape = CircleShape
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(AppLocaleManager.tr("Назад", "Back"))
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                FilledTonalButton(
                                    onClick = { onOpenSampleRecipe() },
                                    shape = CircleShape
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(AppLocaleManager.tr("Открыть демо-рецепт", "Open demo recipe"))
                                }
                                Button(
                                    onClick = { onDismissRequest() },
                                    shape = CircleShape
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(AppLocaleManager.tr("Начать работу", "Get started"))
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onDismissRequest() },
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(AppLocaleManager.tr("Начать работу", "Get started"))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { currentStepIndex-- },
                                    shape = CircleShape
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                FilledTonalButton(
                                    onClick = { onOpenSampleRecipe() },
                                    shape = CircleShape,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(AppLocaleManager.tr("Открыть демо-рецепт", "Open demo recipe"))
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (currentStepIndex > 0) {
                            OutlinedButton(
                                onClick = { currentStepIndex-- },
                                shape = CircleShape,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(AppLocaleManager.tr("Назад", "Back"))
                            }
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }

                        Button(
                            onClick = {
                                if (currentStepIndex < steps.lastIndex) {
                                    currentStepIndex++
                                }
                            },
                            shape = CircleShape
                        ) {
                            Text(
                                if (currentStep.phase == OnboardingPhase.SETUP) {
                                    AppLocaleManager.tr("Далее", "Next")
                                } else {
                                    AppLocaleManager.tr("Дальше", "Next")
                                }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismissRequest,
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
                    .background(Color.Black.copy(alpha = if (isNothingTheme) 0.78f else 0.54f))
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
                        tonalElevation = if (isNothingTheme) 0.dp else 3.dp,
                        shadowElevation = if (isNothingTheme) 0.dp else 12.dp,
                        border = BorderStroke(
                            1.dp,
                            if (isNothingTheme) MaterialTheme.colorScheme.outlineVariant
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

// ===========================================================================
// Part 1: Initial Setup Steps
// ===========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SetupLanguageStepContent(
    appSettings: AppSettings,
    downloadedModels: List<TranslateRemoteModel>,
    downloadingLangCode: String?,
    statusMessage: String?,
    onDownloadPack: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentAppLang = AppLocaleManager.currentLanguage.value
    var showAllLanguagesDialog by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val selectedReadingLang = appSettings.readingLanguage.ifBlank { "system" }
    val effectivePackLang = if (selectedReadingLang == "system") {
        currentAppLang.code
    } else {
        selectedReadingLang
    }
    val isPackDownloaded = remember(effectivePackLang, downloadedModels) {
        effectivePackLang == TranslateLanguage.ENGLISH ||
            downloadedModels.any { it.language == effectivePackLang }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Interface language
        AdaptiveCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = AppLocaleManager.tr("Язык интерфейса приложения", "App Interface Language"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppLanguage.entries.forEach { lang ->
                        val selected = currentAppLang == lang
                        val borderCol by animateColorAsState(
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            label = "langBorder"
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(if (selected) 2.dp else 1.dp, borderCol),
                            modifier = Modifier
                                .weight(1f)
                                .expressivePress(0.96f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { AppLocaleManager.setLanguage(context, lang) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = lang.label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                if (selected) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Recipe reading/translation language (ML Kit)
        AdaptiveCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = AppLocaleManager.tr("Язык чтения и перевода рецептов", "Recipe Reading & Translation"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = AppLocaleManager.tr(
                        "Облачные рецепты переводятся офлайн на устройстве через Google ML Kit.",
                        "Cloud recipes are translated offline on-device using Google ML Kit."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val quickLangs = remember(selectedReadingLang) {
                    val defaults = listOf("system", "ru", "en", "es", "de", "fr", "it")
                    if (selectedReadingLang !in defaults) defaults + selectedReadingLang else defaults
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickLangs.forEach { code ->
                        AdaptiveFilterPill(
                            selected = selectedReadingLang == code,
                            onClick = {
                                scope.launch { AppSettingsManager.setReadingLanguage(context, code) }
                            },
                            label = {
                                Text(
                                    MlKitLanguageManager.getLanguageDisplayName(code, AppLocaleManager.isEnglish),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                    AdaptiveFilterPill(
                        selected = false,
                        onClick = { showAllLanguagesDialog = true },
                        label = {
                            Text(
                                AppLocaleManager.tr("Все языки...", "All languages..."),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                }

                HorizontalDivider()

                val packDisplay = MlKitLanguageManager.getLanguageDisplayName(effectivePackLang, AppLocaleManager.isEnglish)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = AppLocaleManager.tr(
                                "Офлайн-пакет: $packDisplay",
                                "Offline pack: $packDisplay"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = when {
                                effectivePackLang == TranslateLanguage.ENGLISH -> AppLocaleManager.tr(
                                    "Встроен по умолчанию",
                                    "Built-in by default"
                                )
                                isPackDownloaded -> AppLocaleManager.tr(
                                    "Скачан • готов к переводу облака",
                                    "Downloaded • ready for cloud recipes"
                                )
                                downloadingLangCode == effectivePackLang -> AppLocaleManager.tr(
                                    "Загружается в фоне...",
                                    "Downloading in background..."
                                )
                                else -> AppLocaleManager.tr(
                                    "Можно скачать заранее в фоне (~30 МБ)",
                                    "Optional background download (~30 MB)"
                                )
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isPackDownloaded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (effectivePackLang != TranslateLanguage.ENGLISH) {
                        if (isPackDownloaded) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            FilledTonalButton(
                                onClick = { onDownloadPack(effectivePackLang) },
                                enabled = downloadingLangCode == null,
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                if (downloadingLangCode == effectivePackLang) {
                                    CookinLoadingIndicator(modifier = Modifier.size(16.dp))
                                } else {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(AppLocaleManager.tr("Скачать", "Download"), style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }

                statusMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }

    if (showAllLanguagesDialog) {
        val allLangs = remember { MlKitLanguageManager.getAllSupportedLanguages() }
        val filtered = remember(searchQuery, allLangs) {
            if (searchQuery.isBlank()) allLangs
            else allLangs.filter { code ->
                MlKitLanguageManager.getLanguageDisplayName(code, AppLocaleManager.isEnglish)
                    .contains(searchQuery, ignoreCase = true) || code.contains(searchQuery, ignoreCase = true)
            }
        }

        AlertDialog(
            onDismissRequest = {
                showAllLanguagesDialog = false
                searchQuery = ""
            },
            title = {
                Text(
                    AppLocaleManager.tr("Язык перевода рецептов", "Recipe Translation Language"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(AppLocaleManager.tr("Поиск языка...", "Search language...")) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = CircleShape
                    )

                    LazyColumn(modifier = Modifier.weight(1f)) {
                        item {
                            val isSelected = selectedReadingLang == "system"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        scope.launch { AppSettingsManager.setReadingLanguage(context, "system") }
                                        showAllLanguagesDialog = false
                                        searchQuery = ""
                                    }
                                    .padding(vertical = 10.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    AppLocaleManager.tr("Системный (по умолчанию)", "System (default)"),
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                if (isSelected) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                            HorizontalDivider()
                        }
                        items(filtered) { code ->
                            val isSelected = selectedReadingLang == code
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        scope.launch { AppSettingsManager.setReadingLanguage(context, code) }
                                        showAllLanguagesDialog = false
                                        searchQuery = ""
                                    }
                                    .padding(vertical = 10.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    MlKitLanguageManager.getLanguageDisplayName(code, AppLocaleManager.isEnglish),
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                if (isSelected) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = {
                    showAllLanguagesDialog = false
                    searchQuery = ""
                }) {
                    Text(AppLocaleManager.tr("Закрыть", "Close"))
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SetupAppearanceStepContent(
    appSettings: AppSettings
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isNothingDevice = remember { DeviceUtils.isNothingDevice() }
    val activeTheme = ThemeManager.currentTheme.value
    val activeStyle = ThemeManager.currentStyle.value

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isNothingDevice) {
            Surface(
                shape = CircleShape,
                color = if (isNothingTheme) NdTokens.AccentRedSoft else MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, if (isNothingTheme) NdTokens.AccentRed.copy(alpha = 0.5f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = if (isNothingTheme) NdTokens.AccentRed else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = AppLocaleManager.tr(
                            "Обнаружен смартфон Nothing — предвыбран стиль Nothing OS",
                            "Nothing device detected — Nothing OS style preselected"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Instant Live Preview Card
        AdaptiveCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NDTag(
                        text = AppLocaleManager.tr("Живое превью", "Live Preview"),
                        accent = true
                    )
                    Text(
                        text = "${if (activeStyle == AppThemeStyle.NOTHING) "Nothing OS" else "Material 3"} • ${activeTheme.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = AppLocaleManager.tr("Сливочная паста с базиликом", "Creamy Basil Pasta"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = AppLocaleManager.tr(
                        "Отварите пасту аль денте, добавьте томаты и свежий базилик.",
                        "Boil pasta until al dente, toss with tomatoes and fresh basil."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = AppLocaleManager.tr("Томаты • 200 г", "Tomatoes • 200 g"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.HourglassTop,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "09:00",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        }

        // Style selector: Nothing OS vs Material 3
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val isNothingSelected = activeStyle == AppThemeStyle.NOTHING
            val isM3Selected = activeStyle == AppThemeStyle.MATERIAL3

            StyleOptionCard(
                title = "Nothing OS",
                subtitle = AppLocaleManager.tr("Монохром, dot-matrix", "Monochrome, dot-matrix"),
                selected = isNothingSelected,
                modifier = Modifier.weight(1f),
                onClick = { ThemeManager.setThemeStyle(context, AppThemeStyle.NOTHING) }
            )
            StyleOptionCard(
                title = "Material 3",
                subtitle = AppLocaleManager.tr("Динамические цвета", "Dynamic colors"),
                selected = isM3Selected,
                modifier = Modifier.weight(1f),
                onClick = { ThemeManager.setThemeStyle(context, AppThemeStyle.MATERIAL3) }
            )
        }

        // Color presets
        AdaptiveCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = AppLocaleManager.tr("Цветовой пресет", "Color Preset"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val quickThemes = listOf(
                        AppTheme.SYSTEM,
                        AppTheme.NOTHING,
                        AppTheme.HERBAL,
                        AppTheme.BAKERY,
                        AppTheme.GARDEN,
                        AppTheme.OCEAN,
                        AppTheme.NIGHT_CHEF,
                        AppTheme.CHOCOLATE,
                        AppTheme.NEON,
                        AppTheme.CUSTOM
                    )
                    quickThemes.forEach { theme ->
                        val swatches = remember(theme) { themePreviewSwatches(theme) }
                        AdaptiveFilterPill(
                            selected = activeTheme == theme,
                            onClick = { ThemeManager.setTheme(context, theme) },
                            leadingIcon = {
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    swatches.take(2).forEach { swatchColor ->
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor)
                                        )
                                    }
                                }
                            },
                            label = {
                                Text(
                                    theme.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }

                if (activeTheme == AppTheme.CUSTOM) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        CustomThemeManager.presetColors.forEach { color ->
                            val selected = CustomThemeManager.customPrimary.value == color
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
                                        shape = CircleShape
                                    )
                                    .clickable { CustomThemeManager.setPrimaryColor(context, color) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Main font selector
        AdaptiveCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = AppLocaleManager.tr("Основной шрифт", "Primary Font"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AppFont.entries.forEach { font ->
                        AdaptiveFilterPill(
                            selected = appSettings.appFont == font,
                            onClick = {
                                scope.launch { AppSettingsManager.setAppFont(context, font) }
                            },
                            label = {
                                Text(
                                    text = if (AppLocaleManager.isEnglish) font.labelEn else font.labelRu,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = AppLocaleManager.tr(
                            "Использовать этот шрифт в шагах рецепта",
                            "Apply font to recipe steps"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Switch(
                        checked = appSettings.useCustomRecipeFont,
                        onCheckedChange = { checked ->
                            scope.launch { AppSettingsManager.setUseCustomRecipeFont(context, checked) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun StyleOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        label = "styleOptionBorder"
    )
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .expressivePress(0.97f)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isNothingTheme) title.uppercase() else title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                if (selected) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SetupAccountStepContent(
    backupViewModel: BackupViewModel?,
    backupUiState: BackupUiState,
    onContinueWithoutAccount: () -> Unit
) {
    val context = LocalContext.current
    val startupState by AppStartupManager.startupState.collectAsState()
    var showSignInOptions by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(startupState.googleAuthEnabled, startupState.configFetchFailed) {
        if (!startupState.googleAuthEnabled && startupState.configFetchFailed) {
            AppStartupManager.refreshAppConfig(context)
        }
    }

    val session = backupUiState.userSession
    val googleEmail = session.googleEmail
    val isSignedIn = session.isGoogleAccount && !googleEmail.isNullOrBlank()

    val launchGoogleSignIn: () -> Unit = {
        if (backupViewModel != null) {
            backupViewModel.signInWithGoogle(
                context = context,
                onError = { err -> Toast.makeText(context, err, Toast.LENGTH_LONG).show() }
            )
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Benefits card
        AdaptiveCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = AppLocaleManager.tr("Зачем нужен аккаунт", "Why connect an account"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                BenefitRow(
                    icon = Icons.Default.Backup,
                    title = AppLocaleManager.tr("Облачные бэкапы", "Cloud backups"),
                    desc = AppLocaleManager.tr("Быстрое восстановление вашей базы рецептов", "Fast restore of your recipe library")
                )
                BenefitRow(
                    icon = Icons.Default.CloudSync,
                    title = AppLocaleManager.tr("Дельта-синк через Google Диск (appDataFolder)", "Delta-sync via Google Drive (appDataFolder)"),
                    desc = AppLocaleManager.tr("Обмен правками и ZIP-архивами между устройствами", "Sync edits and ZIP archives across devices")
                )
                BenefitRow(
                    icon = Icons.Default.Public,
                    title = AppLocaleManager.tr("Публикации и оценки в Облачном хабе", "Cloud Hub publishing & ratings"),
                    desc = AppLocaleManager.tr("Делитесь рецептами, подборками и ставьте оценки", "Share recipes, collections, and rate dishes")
                )
            }
        }

        if (isSignedIn) {
            // Already signed-in status card
            AdaptiveCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = AppLocaleManager.tr("Аккаунт подключён", "Account connected"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = googleEmail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${session.planName} • ${FormatUtils.formatVitaminAi(session.aiRequestsRemaining, short = true)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            // Sign-in CTA opening 2 explicit items ("Войти" / "Создать аккаунт")
            AdaptiveCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { showSignInOptions = !showSignInOptions },
                        enabled = !backupUiState.isGoogleSigningIn && backupViewModel != null,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (backupUiState.isGoogleSigningIn) {
                            CookinLoadingIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(AppLocaleManager.tr("Выполняется вход...", "Signing in..."))
                        } else {
                            Icon(Icons.Default.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(AppLocaleManager.tr("Войти или создать аккаунт", "Sign in or create account"))
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                if (showSignInOptions) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = showSignInOptions,
                        enter = cookinExpandIn(),
                        exit = cookinCollapseOut()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (startupState.googleAuthEnabled) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = launchGoogleSignIn,
                                        enabled = !backupUiState.isGoogleSigningIn,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(AppLocaleManager.tr("Войти", "Sign in"))
                                    }
                                    FilledTonalButton(
                                        onClick = launchGoogleSignIn,
                                        enabled = !backupUiState.isGoogleSigningIn,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(AppLocaleManager.tr("Создать аккаунт", "Create account"))
                                    }
                                }
                                Text(
                                    text = AppLocaleManager.tr(
                                        "Оба варианта открывают стандартную авторизацию через Google (Credential Manager).",
                                        "Both options use standard Google Sign-In (Credential Manager)."
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    text = AppLocaleManager.tr(
                                        "Авторизация через Google временно недоступна на сервере.",
                                        "Google sign-in is temporarily unavailable on the server."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    backupUiState.googleSignInMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Mandatory offline-first continue button
                    OutlinedButton(
                        onClick = onContinueWithoutAccount,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.CloudOff, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(AppLocaleManager.tr("Пропустить / Продолжить без аккаунта", "Skip / Continue without account"))
                    }

                    Text(
                        text = AppLocaleManager.tr(
                            "Приложение полноценно работает офлайн: рецепты, поиск, таймеры и готовка доступны всегда.",
                            "The app works completely offline: recipes, search, timers, and cook mode are always available."
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Dedicated Auth Providers slot at the bottom (extensible for future providers)
            AuthProvidersSlot(
                googleEnabled = startupState.googleAuthEnabled,
                isSigningIn = backupUiState.isGoogleSigningIn,
                onGoogleClick = launchGoogleSignIn
            )
        }
    }
}

@Composable
private fun AuthProvidersSlot(
    googleEnabled: Boolean,
    isSigningIn: Boolean,
    onGoogleClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = AppLocaleManager.tr("Провайдеры входа", "Auth Providers"),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = googleEnabled && !isSigningIn, onClick = onGoogleClick)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Google (Credential Manager)",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    NDTag(
                        text = if (googleEnabled) AppLocaleManager.tr("Активен", "Active") else AppLocaleManager.tr("Отключён", "Disabled"),
                        accent = googleEnabled
                    )
                }
            }

            Text(
                text = AppLocaleManager.tr(
                    "Слот зарезервирован под дополнительные провайдеры авторизации в будущих версиях.",
                    "Slot reserved for additional sign-in providers in future versions."
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BenefitRow(
    icon: ImageVector,
    title: String,
    desc: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 2.dp).size(18.dp)
        )
        Column {
            Text(text = title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
            Text(text = desc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ===========================================================================
// Part 2: Feature Tour Slides (v1.8.5+)
// ===========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TourCookbookMock() {
    var selectedStatusIdx by remember { mutableIntStateOf(1) }
    val statuses = listOf(
        AppLocaleManager.tr("Избранное", "Favorites"),
        AppLocaleManager.tr("Проверено", "Verified"),
        AppLocaleManager.tr("В планах", "Planned"),
        AppLocaleManager.tr("Над ошибками", "Needs Tweaks"),
        AppLocaleManager.tr("Архив", "Archive")
    )

    AdaptiveCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = AppLocaleManager.tr("Мгновенный FTS5-поиск: брауни, вишня...", "Instant FTS5 search: brownie, cherry..."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                statuses.forEachIndexed { idx, label ->
                    AdaptiveFilterPill(
                        selected = selectedStatusIdx == idx,
                        onClick = { selectedStatusIdx = idx },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            NDDottedLine()

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                NDTag(text = AppLocaleManager.tr("Room Офлайн", "Room Offline"))
                NDTag(text = AppLocaleManager.tr("Подборки", "Collections"))
                NDTag(text = AppLocaleManager.tr("Быстрый черновик", "Quick Draft"))
                NDTag(text = AppLocaleManager.tr("Импорт", "Import"))
                NDTag(text = AppLocaleManager.tr("Печать A4 • Eco", "Print A4 • Eco"), accent = true)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TourCookModeMock() {
    var servings by remember { mutableIntStateOf(4) }
    val flourGrams = servings * 50

    AdaptiveCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = AppLocaleManager.tr("Порции (пересчёт на лету):", "Servings (live scaling):"),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { if (servings > 1) servings-- }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Text(
                            text = " $servings ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        IconButton(onClick = { if (servings < 12) servings++ }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = AppLocaleManager.tr("Шаг 2 • Пошаговый режим и Обзор", "Step 2 • Step-by-Step & Overview"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                            Text(
                                text = AppLocaleManager.tr("Мука • $flourGrams г", "Flour • $flourGrams g"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.HourglassTop, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("10:00", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = AppLocaleManager.tr(
                        "«Кукин, дальше / озвучь / таймер / стоп»",
                        "\"Cookin, next / read / timer / stop\""
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                NDTag(text = AppLocaleManager.tr("Конвертер плотностей", "Density Converter"))
                NDTag(text = AppLocaleManager.tr("Мульти-таймеры + догон", "Multi-timers + catch-up"))
                NDTag(text = AppLocaleManager.tr("Планшеты • Tabletop", "Tablets • Tabletop"), accent = true)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TourAiMock() {
    AdaptiveCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Surface(
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 4.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = AppLocaleManager.tr(
                            "Собери меню на ужин или найди из того, что есть дома",
                            "Build a dinner menu or search by what I have in my fridge"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                Surface(
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = AppLocaleManager.tr(
                                    "Двухфазный поиск (локально + облако): найдено 3 варианта!",
                                    "Two-phase search (local + cloud): 3 matches found!"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = AppLocaleManager.tr(
                                    "Разбор полётов: «Уменьшил выпечку на 2 мин — обновить рецепт?»",
                                    "Post-Cook Debrief: \"Reduced bake by 2 min — auto-patch recipe?\""
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                NDTag(text = AppLocaleManager.tr("ИИ-оцифровка", "AI Digitization"))
                NDTag(text = AppLocaleManager.tr("Ассистент в готовке", "In-Cook Assistant"))
                NDTag(text = AppLocaleManager.tr("Прямой ключ Gemini API", "Direct Gemini API Key"), accent = true)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TourCloudHubMock() {
    var dotScore by remember { mutableIntStateOf(4) }
    var followingAuthor by remember { mutableStateOf(true) }

    AdaptiveCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppLocaleManager.tr("Лимонный тарт сообщества", "Community Lemon Tart"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = AppLocaleManager.tr("Нажмите на точки рейтинга:", "Tap the dot rating:"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // 5-dot matrix rating interactive demo
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    (1..5).forEach { value ->
                        val active = value <= dotScore
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) {
                                        if (isNothingTheme) NdTokens.AccentRed else MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                )
                                .clickable { dotScore = value }
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "$dotScore.0",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = AppLocaleManager.tr("Доступ к подборке по коду", "10-digit Collection Access"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "482-910-3745",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    AdaptiveFilterPill(
                        selected = followingAuthor,
                        onClick = { followingAuthor = !followingAuthor },
                        label = {
                            Text(
                                if (followingAuthor) {
                                    AppLocaleManager.tr("В любимых (без спама)", "Followed (no spam)")
                                } else {
                                    AppLocaleManager.tr("Подписаться", "Follow author")
                                },
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                NDTag(text = AppLocaleManager.tr("Каталог сообщества", "Community Catalog"))
                NDTag(text = AppLocaleManager.tr("Публикация подборок", "Collection Sharing"))
                NDTag(text = AppLocaleManager.tr("Матричный рейтинг 5 точек", "5-Dot Matrix Rating"), accent = true)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TourCartBackupsMock() {
    val checkedItems = remember { mutableStateListOf(true, false) }
    val cartSamples = listOf(
        AppLocaleManager.tr("Овощи", "Vegetables") to AppLocaleManager.tr("Томаты • 600 г", "Tomatoes • 600 g"),
        AppLocaleManager.tr("Молочное", "Dairy") to AppLocaleManager.tr("Сливки • 350 мл", "Cream • 350 ml")
    )

    AdaptiveCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = AppLocaleManager.tr("Умная корзина (автосумма по категориям)", "Smart Cart (auto-summed by category)"),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )

            cartSamples.forEachIndexed { idx, (categoryLabel, itemLabel) ->
                val checked = checkedItems[idx]
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { checkedItems[idx] = !checked }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = categoryLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = itemLabel,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        NDCheckbox(checked = checked, onCheckedChange = { checkedItems[idx] = !checked })
                    }
                }
            }

            NDDottedLine()

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                NDTag(text = AppLocaleManager.tr("Google Диск • Дельта и ZIP", "Google Drive • Delta & ZIP"), accent = true)
                NDTag(text = AppLocaleManager.tr("Серверный бэкап", "Server Backup"))
                NDTag(text = AppLocaleManager.tr("Локальный JSON", "Local JSON"))
            }
        }
    }
}

// ===========================================================================
// Part 3: Finale Summary
// ===========================================================================

@Composable
private fun FinaleStepContent(
    appSettings: AppSettings,
    backupUiState: BackupUiState
) {
    val activeTheme = ThemeManager.currentTheme.value
    val activeStyleLabel = if (ThemeManager.currentStyle.value == AppThemeStyle.NOTHING) "Nothing OS" else "Material 3"
    val fontLabel = if (AppLocaleManager.isEnglish) appSettings.appFont.labelEn else appSettings.appFont.labelRu
    val readingLangLabel = MlKitLanguageManager.getLanguageDisplayName(appSettings.readingLanguage, AppLocaleManager.isEnglish)
    val session = backupUiState.userSession
    val googleEmail = session.googleEmail
    val accountSummary = if (session.isGoogleAccount && !googleEmail.isNullOrBlank()) {
        googleEmail
    } else {
        AppLocaleManager.tr("Офлайн-режим (без входа)", "Offline mode (signed out)")
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AdaptiveCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = AppLocaleManager.tr("Ваша конфигурация", "Your Configuration"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                NDStatRow(
                    label = AppLocaleManager.tr("ЯЗЫК", "LANGUAGE"),
                    value = "${AppLocaleManager.currentLanguage.value.label} • $readingLangLabel"
                )
                NDStatRow(
                    label = AppLocaleManager.tr("СТИЛЬ", "STYLE"),
                    value = "$activeStyleLabel • ${activeTheme.label}"
                )
                NDStatRow(
                    label = AppLocaleManager.tr("ШРИФТ", "FONT"),
                    value = fontLabel
                )
                NDStatRow(
                    label = AppLocaleManager.tr("АККАУНТ", "ACCOUNT"),
                    value = accountSummary,
                    valueAccent = session.isGoogleAccount
                )
            }
        }

        AdaptiveCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(20.dp)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    Icons.Default.Star,
                    contentDescription = null,
                    tint = if (isNothingTheme) NdTokens.AccentRed else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = AppLocaleManager.tr("Демо-рецепт: Шоколадный Брауни", "Demo Recipe: Chocolate Brownie"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = AppLocaleManager.tr(
                            "Сразу проверьте пересчёт порций, inline-таймеры и режим готовки.",
                            "Try out live portion scaling, inline timers, and cook mode right away."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
