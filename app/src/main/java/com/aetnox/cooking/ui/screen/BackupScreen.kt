package com.aetnox.cooking.ui.screen

import android.app.Activity
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aetnox.cooking.data.local.BackupCreateOptions
import com.aetnox.cooking.data.local.MediaBackupPreset
import com.aetnox.cooking.data.local.RecipeDiffGroup
import com.aetnox.cooking.data.remote.NetworkObserver
import com.aetnox.cooking.domain.net.ExperimentalSettingsManager
import com.aetnox.cooking.domain.translation.MlKitLanguageManager
import com.aetnox.cooking.ui.component.AdaptiveCard
import com.aetnox.cooking.ui.component.AdaptiveDivider
import com.aetnox.cooking.ui.theme.AlertDialog
import com.aetnox.cooking.ui.theme.Button
import com.aetnox.cooking.ui.theme.Checkbox
import com.aetnox.cooking.ui.theme.CookinCenteredScreenBox
import com.aetnox.cooking.ui.theme.CookinLoadingIndicator
import com.aetnox.cooking.ui.theme.CookinTabTransition
import com.aetnox.cooking.ui.theme.IconButton
import com.aetnox.cooking.ui.theme.LocalCookinWindowLayout
import com.aetnox.cooking.ui.theme.NdTokens
import com.aetnox.cooking.ui.theme.RadioButton
import com.aetnox.cooking.ui.theme.TextButton
import com.aetnox.cooking.ui.theme.cookinCollapseOut
import com.aetnox.cooking.ui.theme.cookinExpandIn
import com.aetnox.cooking.ui.theme.expressivePress
import com.aetnox.cooking.ui.theme.isNothingTheme
import com.aetnox.cooking.ui.util.AppLocaleManager
import com.aetnox.cooking.ui.viewmodel.BackupViewModel
import com.google.mlkit.nl.translate.TranslateRemoteModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BackupScreen(
    viewModel: BackupViewModel,
    onNavigateBack: (() -> Unit)? = null,
    onRestartOnboarding: (() -> Unit)? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val settingsStateHolder = rememberSaveableStateHolder()
    val coroutineScope = rememberCoroutineScope()
    val windowLayout = LocalCookinWindowLayout.current

    var showCreateDriveBackupDialog by rememberSaveable { mutableStateOf(false) }
    var isLocalZipExportMode by rememberSaveable { mutableStateOf(false) }
    var newBackupName by rememberSaveable { mutableStateOf("") }
    var selectedPreset by rememberSaveable { mutableStateOf(MediaBackupPreset.BALANCE) }
    var includeRecipes by rememberSaveable { mutableStateOf(true) }
    var includeCollections by rememberSaveable { mutableStateOf(true) }
    var includeAuthors by rememberSaveable { mutableStateOf(true) }
    var includeSettings by rememberSaveable { mutableStateOf(true) }
    var includeCart by rememberSaveable { mutableStateOf(true) }
    var showAdvancedBackupOptions by rememberSaveable { mutableStateOf(false) }
    val currentCreateOptions = BackupCreateOptions(
        includeRecipes = includeRecipes,
        includeCollections = includeCollections,
        includeAuthors = includeAuthors,
        includeSettings = includeSettings,
        includeCart = includeCart
    )

    var showRecipeLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var recipeLanguageSearchQuery by rememberSaveable { mutableStateOf("") }
    var downloadedMlKitModels by remember { mutableStateOf<List<TranslateRemoteModel>>(emptyList()) }
    var isDownloadingModel by remember { mutableStateOf(false) }
    var modelToDelete by remember { mutableStateOf<TranslateRemoteModel?>(null) }

    LaunchedEffect(Unit) {
        viewModel.initSessionObserver(context)
        viewModel.loadDriveBackups(context)
        downloadedMlKitModels = MlKitLanguageManager.getDownloadedModels()
    }

    val exportZipLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            viewModel.exportLocalZip(
                context = context,
                uri = uri,
                backupName = newBackupName.ifBlank { AppLocaleManager.formatBackupDefaultName() },
                preset = selectedPreset,
                options = currentCreateOptions
            )
        }
    }

    val importZipLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.previewLocalZip(context, uri)
        }
    }

    val driveAuthLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.loadDriveBackups(context)
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val jsonStr = context.contentResolver.openInputStream(it)?.bufferedReader()?.use { reader ->
                    reader.readText()
                }
                if (!jsonStr.isNullOrBlank()) {
                    viewModel.importFullBackup(jsonStr) {}
                }
            } catch (_: Exception) {
            }
        }
    }

    val importSingleRecipeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val jsonStr = context.contentResolver.openInputStream(it)?.bufferedReader()?.use { reader ->
                    reader.readText()
                }
                if (!jsonStr.isNullOrBlank()) {
                    viewModel.importSingleRecipe(jsonStr) {}
                }
            } catch (_: Exception) {
            }
        }
    }

    val feedbackBringIntoViewRequester = remember { BringIntoViewRequester() }

    var selectedSettingsTab by rememberSaveable { mutableIntStateOf(SettingsSection.ACCOUNT.id) }
    var expandedCompactSection by rememberSaveable { mutableStateOf<Int?>(null) }
    var settingsSearchQuery by rememberSaveable { mutableStateOf("") }
    var scrollToSectionRequest by remember { mutableStateOf<Int?>(null) }
    val settingsSearchResults = remember(settingsSearchQuery, AppLocaleManager.isEnglish) {
        SettingsSearchRegistry.search(settingsSearchQuery)
    }

    var keyInputText by rememberSaveable { mutableStateOf("") }
    var cloudRecipeIdInputText by rememberSaveable { mutableStateOf("") }
    var accessCodeInputText by rememberSaveable { mutableStateOf("") }
    var feedbackInputText by rememberSaveable { mutableStateOf("") }

    val currentNetSettings = remember { ExperimentalSettingsManager.getSettings(context) }
    var densityHintsEnabled by rememberSaveable { mutableStateOf(currentNetSettings.densityHintsEnabled) }
    var cookAssistantEnabled by rememberSaveable { mutableStateOf(currentNetSettings.cookAssistantEnabled) }
    var strictCommandTimersEnabled by rememberSaveable { mutableStateOf(currentNetSettings.strictCommandTimersEnabled) }
    var aiDisabled by rememberSaveable { mutableStateOf(currentNetSettings.aiDisabled) }
    var thinkingMode by rememberSaveable { mutableStateOf(currentNetSettings.assistantThinkingMode) }
    var dnsMode by rememberSaveable { mutableStateOf(currentNetSettings.dnsMode) }
    var customDnsUrl by rememberSaveable { mutableStateOf(currentNetSettings.customDnsUrl) }

    val isOnline by NetworkObserver.observeNetwork(context)
        .collectAsState(initial = NetworkObserver.isOnline(context))

    val onRequestDriveAuth: () -> Unit = {
        val activity = context as? Activity
        if (activity != null) {
            viewModel.requestDriveAuthorization(
                activity = activity,
                onResolutionRequired = { pendingIntent ->
                    driveAuthLauncher.launch(IntentSenderRequest.Builder(pendingIntent).build())
                },
                onError = { err ->
                    Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                }
            )
        }
    }

    val onDownloadSelectedModel: (String) -> Unit = { langCode ->
        coroutineScope.launch {
            isDownloadingModel = true
            MlKitLanguageManager.downloadModel(langCode)
            downloadedMlKitModels = MlKitLanguageManager.getDownloadedModels()
            isDownloadingModel = false
        }
    }

    val renderSectionBody: @Composable (SettingsSection, Boolean) -> Unit = { section, nestedInAccordion ->
        SettingsSectionContent(
            section = section,
            context = context,
            viewModel = viewModel,
            uiState = uiState,
            coroutineScope = coroutineScope,
            nestedInAccordion = nestedInAccordion,
            keyInputText = keyInputText,
            onKeyInputChange = { keyInputText = it },
            cloudRecipeIdInputText = cloudRecipeIdInputText,
            onCloudRecipeIdChange = { cloudRecipeIdInputText = it },
            accessCodeInputText = accessCodeInputText,
            onAccessCodeChange = { accessCodeInputText = it },
            feedbackInputText = feedbackInputText,
            onFeedbackInputChange = { feedbackInputText = it },
            feedbackBringIntoViewRequester = feedbackBringIntoViewRequester,
            densityHintsEnabled = densityHintsEnabled,
            onDensityHintsChange = { densityHintsEnabled = it },
            cookAssistantEnabled = cookAssistantEnabled,
            onCookAssistantChange = { cookAssistantEnabled = it },
            strictCommandTimersEnabled = strictCommandTimersEnabled,
            onStrictCommandTimersChange = { strictCommandTimersEnabled = it },
            aiDisabled = aiDisabled,
            onAiDisabledChange = { aiDisabled = it },
            thinkingMode = thinkingMode,
            onThinkingModeChange = { thinkingMode = it },
            dnsMode = dnsMode,
            onDnsModeChange = { dnsMode = it },
            customDnsUrl = customDnsUrl,
            onCustomDnsUrlChange = { customDnsUrl = it },
            downloadedMlKitModels = downloadedMlKitModels,
            isDownloadingModel = isDownloadingModel,
            onDownloadSelectedModel = onDownloadSelectedModel,
            onShowRecipeLanguageDialog = { showRecipeLanguageDialog = true },
            onRequestDeleteModel = { model -> modelToDelete = model },
            onOpenCreateDriveBackupDialog = {
                newBackupName = AppLocaleManager.formatBackupDefaultName()
                isLocalZipExportMode = false
                showCreateDriveBackupDialog = true
            },
            onRequestDriveAuth = onRequestDriveAuth,
            onLaunchExportZip = {
                newBackupName = AppLocaleManager.formatBackupDefaultName()
                isLocalZipExportMode = true
                showCreateDriveBackupDialog = true
            },
            onLaunchImportZip = {
                importZipLauncher.launch(arrayOf("application/zip", "application/octet-stream"))
            },
            onLaunchRestoreJson = { restoreBackupLauncher.launch("*/*") },
            onLaunchImportSingleRecipe = { importSingleRecipeLauncher.launch("*/*") },
            onNavigateBack = onNavigateBack,
            onRestartOnboarding = onRestartOnboarding
        )
    }

    val renderStatusBanners: @Composable () -> Unit = {
        AnimatedVisibility(
            visible = !isOnline,
            enter = cookinExpandIn(),
            exit = cookinCollapseOut()
        ) {
            AdaptiveCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = AppLocaleManager.tr(
                            "Офлайн-режим: облачный поиск, облачные данные и активация ключей временно недоступны.",
                            "Offline mode: cloud search, cloud data and key activation are temporarily unavailable."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = uiState.message != null,
            enter = cookinExpandIn(),
            exit = cookinCollapseOut()
        ) {
            uiState.message?.let { msg ->
                AdaptiveCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Text(
                        text = msg,
                        modifier = Modifier.padding(12.dp),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = uiState.error != null,
            enter = cookinExpandIn(),
            exit = cookinCollapseOut()
        ) {
            uiState.error?.let { err ->
                AdaptiveCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Text(
                        text = err,
                        modifier = Modifier.padding(12.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (onNavigateBack != null) {
            Column {
                TopAppBar(
                    title = { Text(AppLocaleManager.tr("Настройки", "Settings"), fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = AppLocaleManager.tr("Назад", "Back"))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
                AdaptiveDivider()
            }
        }

        val sectionsByGroup = remember {
            SettingsCategoryGroup.entries.map { group ->
                group to SettingsSection.entries.filter { it.group == group }
            }
        }

        if (windowLayout.isMediumOrWider) {
            val railListState = rememberLazyListState()
            val railWidth = if (windowLayout.isCompactHeight) 256.dp else 304.dp

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
            ) {
                Column(
                    modifier = Modifier
                        .width(railWidth)
                        .fillMaxHeight()
                ) {
                    SettingsSearchBar(
                        query = settingsSearchQuery,
                        onQueryChange = { settingsSearchQuery = it },
                        modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 6.dp)
                    )

                    if (settingsSearchQuery.isNotBlank()) {
                        SettingsSearchResults(
                            query = settingsSearchQuery,
                            results = settingsSearchResults,
                            onSelectItem = { item ->
                                selectedSettingsTab = item.section.id
                                expandedCompactSection = item.section.id
                                settingsSearchQuery = ""
                            },
                            onQuickQuery = { settingsSearchQuery = it },
                            bottomPadding = 24.dp,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        LazyColumn(
                            state = railListState,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                    sectionsByGroup.forEach { (group, sections) ->
                        item(key = "rail_group_${group.name}") {
                            Text(
                                text = group.label().uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 6.dp, top = 8.dp, bottom = 2.dp)
                            )
                        }
                        items(sections, key = { "rail_sec_${it.id}" }) { section ->
                            val selected = selectedSettingsTab == section.id
                            val summary = settingsSectionSummary(
                                section = section,
                                context = context,
                                uiState = uiState,
                                densityHintsEnabled = densityHintsEnabled,
                                cookAssistantEnabled = cookAssistantEnabled,
                                strictCommandTimersEnabled = strictCommandTimersEnabled,
                                aiDisabled = aiDisabled,
                                dnsMode = dnsMode,
                                thinkingMode = thinkingMode
                            )
                            val railColorSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
                            val bg by animateColorAsState(
                                targetValue = when {
                                    selected && isNothingTheme -> NdTokens.AccentRed.copy(alpha = 0.16f)
                                    selected -> MaterialTheme.colorScheme.primaryContainer
                                    isNothingTheme -> Color(0xFF141414)
                                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                animationSpec = railColorSpec,
                                label = "railBg_${section.id}"
                            )
                            val fg by animateColorAsState(
                                targetValue = when {
                                    selected && isNothingTheme -> NdTokens.AccentRed
                                    selected -> MaterialTheme.colorScheme.onPrimaryContainer
                                    else -> MaterialTheme.colorScheme.onSurface
                                },
                                animationSpec = railColorSpec,
                                label = "railFg_${section.id}"
                            )
                            val subFg by animateColorAsState(
                                targetValue = when {
                                    selected && isNothingTheme -> NdTokens.AccentRed.copy(alpha = 0.8f)
                                    selected -> MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                animationSpec = railColorSpec,
                                label = "railSubFg_${section.id}"
                            )
                            val borderColor by animateColorAsState(
                                targetValue = when {
                                    selected && isNothingTheme -> NdTokens.AccentRed.copy(alpha = 0.65f)
                                    selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                },
                                animationSpec = railColorSpec,
                                label = "railBorder_${section.id}"
                            )
                            Surface(
                                onClick = {
                                    selectedSettingsTab = section.id
                                    expandedCompactSection = section.id
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = bg,
                                border = BorderStroke(1.dp, borderColor),
                                shadowElevation = 0.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .expressivePress(pressedScale = 0.98f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(section.icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isNothingTheme) section.title().uppercase() else section.title(),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = fg,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = summary,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = subFg,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item(key = "rail_bottom_spacer") {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
                }
                }

                AdaptiveDivider(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(1.dp)
                )

                CookinTabTransition(
                    targetTab = selectedSettingsTab,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    vertical = true
                ) { displayedTab ->
                    val section = SettingsSection.fromId(displayedTab)
                    settingsStateHolder.SaveableStateProvider(displayedTab) {
                        CookinCenteredScreenBox(maxWidth = 760.dp) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                ) {
                                    Icon(
                                        section.icon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = if (isNothingTheme) section.title().uppercase() else section.title(),
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = section.group.label(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                renderStatusBanners()
                                renderSectionBody(section, false)
                                Spacer(modifier = Modifier.height(24.dp))
                            }
                        }
                    }
                }
            }
        } else {
            val compactListState = rememberLazyListState()
            val bottomPadding = if (onNavigateBack == null && !windowLayout.useNavRail) 112.dp else 24.dp

            LaunchedEffect(scrollToSectionRequest) {
                val targetId = scrollToSectionRequest ?: return@LaunchedEffect
                val hasBanner = !isOnline || uiState.message != null || uiState.error != null
                var itemIndex = if (hasBanner) 1 else 0
                var foundIndex: Int? = null
                for ((_, sections) in sectionsByGroup) {
                    itemIndex += 1 // group header
                    for (sec in sections) {
                        if (sec.id == targetId) {
                            foundIndex = itemIndex
                            break
                        }
                        itemIndex += 1
                    }
                    if (foundIndex != null) break
                }
                if (foundIndex != null) {
                    compactListState.animateScrollToItem(foundIndex)
                }
                scrollToSectionRequest = null
            }

            LaunchedEffect(expandedCompactSection) {
                val targetId = expandedCompactSection ?: return@LaunchedEffect
                val targetKey = "compact_sec_$targetId"
                val visibleItem = compactListState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == targetKey }
                if (visibleItem != null) {
                    val viewportEnd = compactListState.layoutInfo.viewportEndOffset
                    if (visibleItem.offset + visibleItem.size > viewportEnd - 64) {
                        compactListState.animateScrollToItem(visibleItem.index)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
            ) {
                if (onNavigateBack == null) {
                    Text(
                        text = if (isNothingTheme) AppLocaleManager.tr("НАСТРОЙКИ", "SETTINGS") else AppLocaleManager.tr("Настройки", "Settings"),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp)
                    )
                }

                SettingsSearchBar(
                    query = settingsSearchQuery,
                    onQueryChange = { settingsSearchQuery = it },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )

                if (settingsSearchQuery.isNotBlank()) {
                    SettingsSearchResults(
                        query = settingsSearchQuery,
                        results = settingsSearchResults,
                        onSelectItem = { item ->
                            expandedCompactSection = item.section.id
                            selectedSettingsTab = item.section.id
                            scrollToSectionRequest = item.section.id
                            settingsSearchQuery = ""
                        },
                        onQuickQuery = { settingsSearchQuery = it },
                        bottomPadding = bottomPadding,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    LazyColumn(
                        state = compactListState,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomPadding),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                if (!isOnline || uiState.message != null || uiState.error != null) {
                    item(key = "compact_status_banners") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            renderStatusBanners()
                        }
                    }
                }

                sectionsByGroup.forEach { (group, sections) ->
                    item(key = "compact_group_${group.name}") {
                        Text(
                            text = group.label().uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 2.dp)
                        )
                    }

                    items(sections, key = { "compact_sec_${it.id}" }) { section ->
                        val isExpanded = expandedCompactSection == section.id
                        val summary = settingsSectionSummary(
                            section = section,
                            context = context,
                            uiState = uiState,
                            densityHintsEnabled = densityHintsEnabled,
                            cookAssistantEnabled = cookAssistantEnabled,
                            strictCommandTimersEnabled = strictCommandTimersEnabled,
                            aiDisabled = aiDisabled,
                            dnsMode = dnsMode,
                            thinkingMode = thinkingMode
                        )
                        val chevronRotation by animateFloatAsState(
                            targetValue = if (isExpanded) 180f else 0f,
                            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                            label = "settingsChevron_${section.id}"
                        )
                        val accColorSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
                        val cardBg by animateColorAsState(
                            targetValue = if (isExpanded) {
                                if (isNothingTheme) Color(0xFF141414) else MaterialTheme.colorScheme.surfaceContainerHigh
                            } else {
                                if (isNothingTheme) Color(0xFF111111) else MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            animationSpec = accColorSpec,
                            label = "accCardBg_${section.id}"
                        )
                        val cardBorderColor by animateColorAsState(
                            targetValue = if (isExpanded) {
                                if (isNothingTheme) NdTokens.AccentRed.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            } else {
                                if (isNothingTheme) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                else Color.Transparent
                            },
                            animationSpec = accColorSpec,
                            label = "accBorder_${section.id}"
                        )
                        val iconBoxBg by animateColorAsState(
                            targetValue = if (isExpanded) {
                                if (isNothingTheme) NdTokens.AccentRed.copy(alpha = 0.16f)
                                else MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                            },
                            animationSpec = accColorSpec,
                            label = "accIconBg_${section.id}"
                        )
                        val iconTint by animateColorAsState(
                            targetValue = if (isExpanded && isNothingTheme) NdTokens.AccentRed else MaterialTheme.colorScheme.primary,
                            animationSpec = accColorSpec,
                            label = "accIconTint_${section.id}"
                        )
                        val cardBorder = if (isExpanded || isNothingTheme) {
                            BorderStroke(1.dp, cardBorderColor)
                        } else null

                        AdaptiveCard(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            border = cardBorder,
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .expressivePress(pressedScale = 0.98f)
                                        .clickable {
                                            expandedCompactSection = if (isExpanded) null else section.id
                                            selectedSettingsTab = section.id
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(iconBoxBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = section.icon,
                                            contentDescription = null,
                                            tint = iconTint,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isNothingTheme) section.title().uppercase() else section.title(),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Icon(
                                        imageVector = Icons.Default.ExpandMore,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.graphicsLayer { rotationZ = chevronRotation }
                                    )
                                }

                                AnimatedVisibility(
                                    visible = isExpanded,
                                    enter = cookinExpandIn(),
                                    exit = cookinCollapseOut()
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        AdaptiveDivider()
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            renderSectionBody(section, true)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                    }
                }
            }
        }
    }

    if (uiState.showDeviceLimitDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissDeviceLimitDialog() },
            title = { Text(AppLocaleManager.tr("Лимит устройств", "Device Limit Reached"), fontWeight = FontWeight.Bold) },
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
                    viewModel.confirmEvictOldestAndSignIn(context, onError = { err ->
                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                    })
                }) {
                    Text(AppLocaleManager.tr("Вытеснить и войти", "Evict & Sign In"))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissDeviceLimitDialog() }) {
                    Text(AppLocaleManager.tr("Отмена", "Cancel"))
                }
            }
        )
    }

    if (showCreateDriveBackupDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDriveBackupDialog = false },
            title = {
                Text(
                    if (isLocalZipExportMode) AppLocaleManager.tr("Экспорт в ZIP-архив", "Export to ZIP Archive")
                    else AppLocaleManager.tr("Создание резервной копии", "Create Backup")
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .heightIn(max = (windowLayout.heightDp * 0.68f).coerceIn(240.dp, 480.dp))
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newBackupName,
                        onValueChange = { newBackupName = it },
                        label = { Text(AppLocaleManager.tr("Имя бэкапа", "Backup Name")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (includeRecipes || includeCollections) {
                        Text(
                            AppLocaleManager.tr("Пресет сжатия медиа:", "Media preset:"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )

                        listOf(
                            MediaBackupPreset.NO_MEDIA to AppLocaleManager.tr("Без фото (только текст)", "No media (text only)"),
                            MediaBackupPreset.ECO to AppLocaleManager.tr("Эко (720p WebP 65%)", "Eco (720p WebP 65%)"),
                            MediaBackupPreset.BALANCE to AppLocaleManager.tr("Баланс (1080p WebP 80%)", "Balance (1080p WebP 80%)"),
                            MediaBackupPreset.ORIGINAL to AppLocaleManager.tr("Оригинал (без пережатия)", "Original (no compression)")
                        ).forEach { (preset, label) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedPreset = preset }
                                    .padding(vertical = 2.dp)
                            ) {
                                RadioButton(
                                    selected = selectedPreset == preset,
                                    onClick = { selectedPreset = preset }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(label, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    AdaptiveDivider()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAdvancedBackupOptions = !showAdvancedBackupOptions }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = AppLocaleManager.tr("Дополнительные настройки", "Advanced options"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = if (showAdvancedBackupOptions) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    AnimatedVisibility(visible = showAdvancedBackupOptions) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = AppLocaleManager.tr("Что включить в архив:", "What to include in archive:"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )

                            listOf(
                                Triple(includeRecipes, { v: Boolean -> includeRecipes = v }, AppLocaleManager.tr("Рецепты (с фото и шагами)", "Recipes (with photos and steps)")),
                                Triple(includeCollections, { v: Boolean -> includeCollections = v }, AppLocaleManager.tr("Подборки", "Collections")),
                                Triple(includeAuthors, { v: Boolean -> includeAuthors = v }, AppLocaleManager.tr("Избранные авторы", "Favorite authors")),
                                Triple(includeSettings, { v: Boolean -> includeSettings = v }, AppLocaleManager.tr("Настройки приложения", "App settings")),
                                Triple(includeCart, { v: Boolean -> includeCart = v }, AppLocaleManager.tr("Корзина покупок", "Shopping cart"))
                            ).forEach { (checked, onToggle, label) ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onToggle(!checked) }
                                        .padding(vertical = 2.dp)
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = onToggle
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(label, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = currentCreateOptions.hasAnySelected,
                    onClick = {
                        val finalName = newBackupName.ifBlank { AppLocaleManager.formatBackupDefaultName() }
                        newBackupName = finalName
                        showCreateDriveBackupDialog = false
                        if (isLocalZipExportMode) {
                            val fileName = "${AppLocaleManager.sanitizeBackupFileName(finalName)}.zip"
                            exportZipLauncher.launch(fileName)
                        } else {
                            viewModel.createAndUploadDriveBackup(context, finalName, selectedPreset, currentCreateOptions)
                        }
                    }
                ) {
                    Text(
                        if (isLocalZipExportMode) AppLocaleManager.tr("Сохранить", "Save")
                        else AppLocaleManager.tr("Создать", "Create")
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDriveBackupDialog = false }) {
                    Text(AppLocaleManager.tr("Отмена", "Cancel"))
                }
            }
        )
    }

    uiState.backupDiffResult?.let { diff ->
        val allDiffItems = remember(diff) { diff.newRecipes + diff.changedRecipes + diff.upToDateRecipes }
        val hasCartData = diff.cart != null && (diff.cart.customItems.isNotEmpty() || diff.cart.checkedKeys.isNotEmpty())
        val totalSelected = uiState.selectedRestoreRecipeIds.size +
            uiState.selectedRestoreCollectionIds.size +
            uiState.selectedRestoreAuthorSlugs.size +
            (if (uiState.restoreSettingsChecked && diff.settings != null) 1 else 0) +
            (if (uiState.restoreCartChecked && hasCartData) 1 else 0)

        var expandRecipes by remember(diff) { mutableStateOf(true) }
        var expandCollections by remember(diff) { mutableStateOf(true) }
        var expandAuthors by remember(diff) { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { viewModel.dismissBackupPreview() },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = AppLocaleManager.tr("Предпросмотр бэкапа", "Backup Preview"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${diff.manifest.backupName} • ${AppLocaleManager.formatBackupDefaultName(diff.manifest.createdAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .heightIn(max = (windowLayout.heightDp * 0.68f).coerceIn(240.dp, 460.dp))
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { viewModel.selectAllForRestore() }) {
                            Text(AppLocaleManager.tr("Выбрать все", "Select all"), style = MaterialTheme.typography.labelSmall)
                        }
                        TextButton(onClick = { viewModel.deselectAllForRestore() }) {
                            Text(AppLocaleManager.tr("Снять выбор", "Deselect all"), style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    // 1. Рецепты
                    if (allDiffItems.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandRecipes = !expandRecipes }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = uiState.selectedRestoreRecipeIds.size == allDiffItems.size,
                                onCheckedChange = { viewModel.toggleAllRecipesForRestore() }
                            )
                            Text(
                                text = "${AppLocaleManager.tr("Рецепты", "Recipes")} (${uiState.selectedRestoreRecipeIds.size}/${allDiffItems.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (expandRecipes) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null
                            )
                        }

                        if (expandRecipes) {
                            allDiffItems.forEach { item ->
                                val isSelected = uiState.selectedRestoreRecipeIds.contains(item.manifestItem.recipeId)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.toggleSelectRecipeForRestore(item.manifestItem.recipeId) }
                                        .padding(start = 16.dp, top = 2.dp, bottom = 2.dp)
                                ) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { viewModel.toggleSelectRecipeForRestore(item.manifestItem.recipeId) }
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.manifestItem.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        val badge = when (item.group) {
                                            RecipeDiffGroup.NEW -> AppLocaleManager.tr("Новый", "New")
                                            RecipeDiffGroup.CHANGED -> AppLocaleManager.tr("Изменён", "Changed")
                                            RecipeDiffGroup.UP_TO_DATE -> AppLocaleManager.tr("Без изменений", "Up to date")
                                        }
                                        Text(badge, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                        AdaptiveDivider()
                    }

                    // 2. Подборки
                    if (diff.collections.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandCollections = !expandCollections }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = uiState.selectedRestoreCollectionIds.size == diff.collections.size,
                                onCheckedChange = { viewModel.toggleAllCollectionsForRestore() }
                            )
                            Text(
                                text = "${AppLocaleManager.tr("Подборки", "Collections")} (${uiState.selectedRestoreCollectionIds.size}/${diff.collections.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (expandCollections) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null
                            )
                        }

                        if (expandCollections) {
                            diff.collections.forEach { col ->
                                val isSelected = uiState.selectedRestoreCollectionIds.contains(col.collectionId)
                                val rCount = col.recipeIds.size
                                val countLabel = "$rCount ${AppLocaleManager.trPlural(rCount, "рецепт", "рецепта", "рецептов", "recipe", "recipes")}"
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.toggleSelectCollectionForRestore(col.collectionId) }
                                        .padding(start = 16.dp, top = 2.dp, bottom = 2.dp)
                                ) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { viewModel.toggleSelectCollectionForRestore(col.collectionId) }
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(col.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text(countLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        AdaptiveDivider()
                    }

                    // 3. Избранные авторы
                    if (diff.authors.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandAuthors = !expandAuthors }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = uiState.selectedRestoreAuthorSlugs.size == diff.authors.size,
                                onCheckedChange = { viewModel.toggleAllAuthorsForRestore() }
                            )
                            Text(
                                text = "${AppLocaleManager.tr("Избранные авторы", "Favorite authors")} (${uiState.selectedRestoreAuthorSlugs.size}/${diff.authors.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (expandAuthors) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null
                            )
                        }

                        if (expandAuthors) {
                            diff.authors.forEach { author ->
                                val isSelected = uiState.selectedRestoreAuthorSlugs.contains(author.authorSlug)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.toggleSelectAuthorForRestore(author.authorSlug) }
                                        .padding(start = 16.dp, top = 2.dp, bottom = 2.dp)
                                ) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { viewModel.toggleSelectAuthorForRestore(author.authorSlug) }
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(author.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text("@${author.authorSlug}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        AdaptiveDivider()
                    }

                    // 4. Настройки приложения
                    diff.settings?.let { sDto ->
                        val summaryParts = buildList {
                            sDto.appTheme?.let { add(it) } ?: add(sDto.themeStyle)
                            sDto.appFont?.let { add(it) }
                            sDto.appLanguage?.let { add(it.uppercase()) }
                            sDto.aiSearchMode?.let { add("AI: $it") }
                        }.joinToString(" • ")

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.toggleRestoreSettings() }
                                .padding(vertical = 2.dp)
                        ) {
                            Checkbox(
                                checked = uiState.restoreSettingsChecked,
                                onCheckedChange = { viewModel.toggleRestoreSettings() }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = AppLocaleManager.tr("Настройки приложения", "App settings"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = summaryParts,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        AdaptiveDivider()
                    }

                    // 5. Корзина покупок
                    if (hasCartData) {
                        val cDto = diff.cart!!
                        val itemsCount = cDto.customItems.size
                        val checkedCount = cDto.checkedKeys.size
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.toggleRestoreCart() }
                                .padding(vertical = 2.dp)
                        ) {
                            Checkbox(
                                checked = uiState.restoreCartChecked,
                                onCheckedChange = { viewModel.toggleRestoreCart() }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = AppLocaleManager.tr("Корзина покупок", "Shopping cart"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = AppLocaleManager.tr(
                                        "Своих товаров: $itemsCount, отмечено: $checkedCount",
                                        "Custom items: $itemsCount, checked: $checkedCount"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.executeSelectiveRestore(context) {
                            Toast.makeText(
                                context,
                                AppLocaleManager.tr("Данные успешно восстановлены!", "Data successfully restored!"),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    enabled = totalSelected > 0 && !uiState.isRestoringSelective
                ) {
                    if (uiState.isRestoringSelective) {
                        CookinLoadingIndicator(modifier = Modifier.size(16.dp), color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Text("${AppLocaleManager.tr("Восстановить", "Restore")} ($totalSelected)")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissBackupPreview() }) {
                    Text(AppLocaleManager.tr("Отмена", "Cancel"))
                }
            }
        )
    }

    uiState.quotaAlert?.let { alert ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissQuotaAlert() },
            title = { Text(AppLocaleManager.tr("Квота Google Диска", "Drive Storage Quota"), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(AppLocaleManager.tr(alert.messageRu, alert.messageEn), style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.dismissQuotaAlert() }) {
                    Text(AppLocaleManager.tr("Понятно", "Understood"))
                }
            }
        )
    }

    if (showRecipeLanguageDialog) {
        val allLangs = remember { MlKitLanguageManager.getAllSupportedLanguages() }
        val filteredLangs = remember(recipeLanguageSearchQuery, allLangs) {
            if (recipeLanguageSearchQuery.isBlank()) {
                allLangs
            } else {
                allLangs.filter { lang ->
                    val display = MlKitLanguageManager.getLanguageDisplayName(lang, AppLocaleManager.isEnglish)
                    display.contains(recipeLanguageSearchQuery, ignoreCase = true) || lang.contains(recipeLanguageSearchQuery, ignoreCase = true)
                }
            }
        }

        AlertDialog(
            onDismissRequest = {
                showRecipeLanguageDialog = false
                recipeLanguageSearchQuery = ""
            },
            title = { Text(AppLocaleManager.tr("Выберите язык рецептов", "Select Recipe Language"), fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .heightIn(max = (windowLayout.heightDp * 0.65f).coerceIn(220.dp, 420.dp)),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = recipeLanguageSearchQuery,
                        onValueChange = { recipeLanguageSearchQuery = it },
                        placeholder = { Text(AppLocaleManager.tr("Поиск языка...", "Search language...")) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        item {
                            val isSelected = uiState.appSettings.readingLanguage.isBlank() || uiState.appSettings.readingLanguage == "system"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        coroutineScope.launch {
                                            com.aetnox.cooking.data.local.AppSettingsManager.setReadingLanguage(context, "system")
                                        }
                                        showRecipeLanguageDialog = false
                                        recipeLanguageSearchQuery = ""
                                    }
                                    .padding(vertical = 10.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = AppLocaleManager.tr("Системный (по умолчанию)", "System (default)"),
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                if (isSelected) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                            AdaptiveDivider()
                        }

                        items(filteredLangs) { langCode ->
                            val display = MlKitLanguageManager.getLanguageDisplayName(langCode, AppLocaleManager.isEnglish)
                            val isSelected = uiState.appSettings.readingLanguage == langCode
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        coroutineScope.launch {
                                            com.aetnox.cooking.data.local.AppSettingsManager.setReadingLanguage(context, langCode)
                                        }
                                        showRecipeLanguageDialog = false
                                        recipeLanguageSearchQuery = ""
                                    }
                                    .padding(vertical = 10.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = display,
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
                    showRecipeLanguageDialog = false
                    recipeLanguageSearchQuery = ""
                }) {
                    Text(AppLocaleManager.tr("Отмена", "Cancel"))
                }
            }
        )
    }

    modelToDelete?.let { model ->
        AlertDialog(
            onDismissRequest = { modelToDelete = null },
            title = { Text(AppLocaleManager.tr("Удалить языковой пакет?", "Delete language pack?"), fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    AppLocaleManager.tr(
                        "Вы действительно хотите удалить пакет ${MlKitLanguageManager.getLanguageDisplayName(model.language)} (~30 МБ)?",
                        "Are you sure you want to delete the ${MlKitLanguageManager.getLanguageDisplayName(model.language, true)} pack (~30 MB)?"
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val lang = model.language
                        modelToDelete = null
                        coroutineScope.launch {
                            MlKitLanguageManager.deleteModel(lang)
                            downloadedMlKitModels = MlKitLanguageManager.getDownloadedModels()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(AppLocaleManager.tr("Удалить", "Delete"))
                }
            },
            dismissButton = {
                TextButton(onClick = { modelToDelete = null }) {
                    Text(AppLocaleManager.tr("Отмена", "Cancel"))
                }
            }
        )
    }

    uiState.legacyTimerMigrationReport?.let { report ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissLegacyTimerMigrationReport() },
            title = {
                Text(
                    text = AppLocaleManager.tr("Миграция таймеров завершена", "Timer Migration Complete"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val scannedText = AppLocaleManager.tr(
                        "Проверено рецептов: ${report.scannedRecipesCount} (шагов: ${report.scannedStepsCount}).",
                        "Scanned recipes: ${report.scannedRecipesCount} (steps: ${report.scannedStepsCount})."
                    )
                    Text(
                        text = scannedText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (report.entries.isEmpty()) {
                        Text(
                            text = AppLocaleManager.tr(
                                "Текстовых таймеров без #[...] не обнаружено — все рецепты уже приведены к командному виду или не содержат времени.",
                                "No free-text timers without #[...] were found — all recipes already use command timers or have no durations."
                            ),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        val updatedSummary = AppLocaleManager.tr(
                            "Добавлен командный таймер #[...] в конец шага: рецептов — ${report.updatedRecipesCount}, шагов — ${report.updatedStepsCount}.",
                            "Appended command timer #[...] to the end of step: recipes — ${report.updatedRecipesCount}, steps — ${report.updatedStepsCount}."
                        )
                        Text(
                            text = updatedSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(report.entries, key = { it.recipeId }) { entry ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = entry.recipeTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        entry.steps.forEach { stepInfo ->
                                            val stepLine = AppLocaleManager.tr(
                                                "Шаг ${stepInfo.stepNumber} → ${stepInfo.addedToken}",
                                                "Step ${stepInfo.stepNumber} → ${stepInfo.addedToken}"
                                            )
                                            Text(
                                                text = stepLine,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = stepInfo.stepPreview,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.dismissLegacyTimerMigrationReport() }) {
                    Text(AppLocaleManager.tr("Готово", "Done"))
                }
            }
        )
    }
}
