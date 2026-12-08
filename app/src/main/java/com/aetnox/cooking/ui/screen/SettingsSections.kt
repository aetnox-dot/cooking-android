package com.aetnox.cooking.ui.screen

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aetnox.cooking.BuildConfig
import com.aetnox.cooking.data.database.AppDatabase
import com.aetnox.cooking.data.local.AppFont
import com.aetnox.cooking.data.local.AppSettingsManager
import com.aetnox.cooking.data.local.AppThemeStyle
import com.aetnox.cooking.data.local.DefaultCookbookSection
import com.aetnox.cooking.data.local.MediaBackupPreset
import com.aetnox.cooking.data.local.SyncMode
import com.aetnox.cooking.data.remote.AppStartupManager
import com.aetnox.cooking.domain.ai.GeminiSettingsManager
import com.aetnox.cooking.domain.exporter.RecipeExporter
import com.aetnox.cooking.domain.net.AssistantThinkingMode
import com.aetnox.cooking.domain.net.DnsMode
import com.aetnox.cooking.domain.net.ExperimentalSettingsManager
import com.aetnox.cooking.domain.translation.MlKitLanguageManager
import com.aetnox.cooking.ui.component.AdaptiveCard
import com.aetnox.cooking.ui.component.AdaptiveDivider
import com.aetnox.cooking.ui.component.AdaptiveTextField
import com.aetnox.cooking.ui.component.NDProgressBar
import com.aetnox.cooking.ui.component.NDTag
import com.aetnox.cooking.ui.component.NotificationHistorySheet
import com.aetnox.cooking.ui.component.ThemePresetVersionSelector
import com.aetnox.cooking.ui.component.ViewMode
import com.aetnox.cooking.ui.theme.AlertDialog
import com.aetnox.cooking.ui.theme.AppTheme
import com.aetnox.cooking.ui.theme.Button
import com.aetnox.cooking.ui.theme.TextButton
import com.aetnox.cooking.ui.theme.CookinLoadingIndicator
import com.aetnox.cooking.ui.theme.CustomThemeManager
import com.aetnox.cooking.ui.theme.cookinCollapseOut
import com.aetnox.cooking.ui.theme.cookinExpandIn
import com.aetnox.cooking.ui.theme.FilterChip
import com.aetnox.cooking.ui.theme.IconButton
import com.aetnox.cooking.ui.theme.NdTokens
import com.aetnox.cooking.ui.theme.OutlinedButton
import com.aetnox.cooking.ui.theme.RadioButton
import com.aetnox.cooking.ui.theme.Switch
import com.aetnox.cooking.ui.theme.TextButton
import com.aetnox.cooking.ui.theme.ThemeManager
import com.aetnox.cooking.ui.theme.expressivePress
import com.aetnox.cooking.ui.theme.isNothingTheme
import com.aetnox.cooking.ui.util.AppIconManager
import com.aetnox.cooking.ui.util.AppIconVariant
import com.aetnox.cooking.ui.util.AppLanguage
import com.aetnox.cooking.ui.util.AppLocaleManager
import com.aetnox.cooking.ui.util.FormatUtils
import com.aetnox.cooking.ui.util.OnboardingManager
import com.aetnox.cooking.ui.util.ViewModeManager
import com.aetnox.cooking.ui.viewmodel.BackupUiState
import com.aetnox.cooking.ui.viewmodel.BackupViewModel
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class SettingsCategoryGroup {
    ACCOUNT,
    APPEARANCE,
    DATA_AND_AI,
    SYSTEM;

    fun label(): String = when (this) {
        ACCOUNT -> AppLocaleManager.tr("Аккаунт и тариф", "Account & Plan")
        APPEARANCE -> AppLocaleManager.tr("Внешний вид и язык", "Appearance & Language")
        DATA_AND_AI -> AppLocaleManager.tr("Готовка, облако и ИИ", "Cooking, Cloud & AI")
        SYSTEM -> AppLocaleManager.tr("Система и помощь", "System & Help")
    }
}

enum class SettingsSection(
    val id: Int,
    val icon: ImageVector,
    val group: SettingsCategoryGroup
) {
    ACCOUNT(0, Icons.Outlined.AccountCircle, SettingsCategoryGroup.ACCOUNT),
    SUBSCRIPTION(1, Icons.Default.Key, SettingsCategoryGroup.ACCOUNT),
    THEME_ICON(2, Icons.Default.Palette, SettingsCategoryGroup.APPEARANCE),
    FONTS_DISPLAY(3, Icons.Default.GridView, SettingsCategoryGroup.APPEARANCE),
    LANGUAGE_TRANSLATION(4, Icons.Default.Translate, SettingsCategoryGroup.APPEARANCE),
    COOKING_HINTS(5, Icons.Default.Restaurant, SettingsCategoryGroup.DATA_AND_AI),
    CLOUD_JSON(6, Icons.Default.CloudDownload, SettingsCategoryGroup.DATA_AND_AI),
    DRIVE_SYNC(7, Icons.Default.Cloud, SettingsCategoryGroup.DATA_AND_AI),
    AI_NETWORK_LAB(8, Icons.Default.Science, SettingsCategoryGroup.DATA_AND_AI),
    ABOUT_FEEDBACK(9, Icons.Default.Info, SettingsCategoryGroup.SYSTEM);

    fun title(): String = when (this) {
        ACCOUNT -> AppLocaleManager.tr("Аккаунт Google", "Google Account")
        SUBSCRIPTION -> AppLocaleManager.tr("Подписка и витамины ИИ", "Plan & AI Vitamins")
        THEME_ICON -> AppLocaleManager.tr("Тема, цвета и иконка", "Theme, Colors & Icon")
        FONTS_DISPLAY -> AppLocaleManager.tr("Шрифты и сетка", "Fonts & Layout")
        LANGUAGE_TRANSLATION -> AppLocaleManager.tr("Язык и перевод", "Language & Translation")
        COOKING_HINTS -> AppLocaleManager.tr("Готовка и помощники", "Cooking & Assistants")
        CLOUD_JSON -> AppLocaleManager.tr("Облако и JSON", "Cloud & JSON")
        DRIVE_SYNC -> AppLocaleManager.tr("Google Диск и синк", "Google Drive & Sync")
        AI_NETWORK_LAB -> AppLocaleManager.tr("Свой ИИ и сеть", "Custom AI & Network")
        ABOUT_FEEDBACK -> AppLocaleManager.tr("О приложении и отзыв", "About & Feedback")
    }

    companion object {
        fun fromId(id: Int): SettingsSection = entries.firstOrNull { it.id == id } ?: ACCOUNT
    }
}

fun settingsSectionSummary(
    section: SettingsSection,
    context: Context,
    uiState: BackupUiState,
    densityHintsEnabled: Boolean,
    cookAssistantEnabled: Boolean,
    strictCommandTimersEnabled: Boolean = false,
    aiDisabled: Boolean,
    dnsMode: DnsMode,
    thinkingMode: AssistantThinkingMode
): String {
    val session = uiState.userSession
    return when (section) {
        SettingsSection.ACCOUNT -> {
            val email = session.googleEmail
            if (session.isGoogleAccount && !email.isNullOrBlank()) {
                email
            } else {
                AppLocaleManager.tr("Гость • вход через Google", "Guest • Google Sign-In")
            }
        }
        SettingsSection.SUBSCRIPTION -> {
            val vitamins = FormatUtils.formatVitaminAi(session.aiRequestsRemaining, short = true)
            "${session.planName} • $vitamins"
        }
        SettingsSection.THEME_ICON -> {
            val themeLabel = ThemeManager.currentTheme.value.label
            val styleLabel = if (ThemeManager.currentStyle.value == AppThemeStyle.NOTHING) "Nothing" else "Material 3"
            "$styleLabel • $themeLabel"
        }
        SettingsSection.FONTS_DISPLAY -> {
            val fontLabel = if (AppLocaleManager.isEnglish) uiState.appSettings.appFont.labelEn else uiState.appSettings.appFont.labelRu
            val modeLabel = if (ViewModeManager.currentViewMode.value == ViewMode.GRID) {
                AppLocaleManager.tr("Сетка", "Grid")
            } else {
                AppLocaleManager.tr("Карточки", "Cards")
            }
            "$fontLabel • $modeLabel"
        }
        SettingsSection.LANGUAGE_TRANSLATION -> {
            val appLang = if (AppLocaleManager.isEnglish) "English" else "Русский"
            val readLang = MlKitLanguageManager.getLanguageDisplayName(
                uiState.appSettings.readingLanguage,
                AppLocaleManager.isEnglish
            )
            "$appLang • $readLang"
        }
        SettingsSection.COOKING_HINTS -> {
            val voice = if (uiState.appSettings.handsFreeVoiceEnabled) {
                AppLocaleManager.tr("Голос вкл", "Voice on")
            } else {
                AppLocaleManager.tr("Голос выкл", "Voice off")
            }
            val assistant = if (cookAssistantEnabled && !aiDisabled) {
                AppLocaleManager.tr("су-шеф вкл", "sous-chef on")
            } else {
                AppLocaleManager.tr("су-шеф выкл", "sous-chef off")
            }
            val hints = if (densityHintsEnabled) {
                AppLocaleManager.tr("плотность вкл", "density on")
            } else {
                AppLocaleManager.tr("плотность выкл", "density off")
            }
            "$voice • $assistant • $hints"
        }
        SettingsSection.CLOUD_JSON -> AppLocaleManager.tr(
            "Рецепты из облака и JSON импорт/экспорт",
            "Cloud recipes & JSON import/export"
        )
        SettingsSection.DRIVE_SYNC -> {
            if (!uiState.isDriveAuthorized) {
                AppLocaleManager.tr("Google Диск не подключён", "Google Drive not connected")
            } else if (uiState.appSettings.syncEnabled) {
                AppLocaleManager.tr(
                    "Подключён • Автосинк (${uiState.driveBackups.size})",
                    "Connected • Sync on (${uiState.driveBackups.size})"
                )
            } else {
                AppLocaleManager.tr(
                    "Подключён • Бэкапов: ${uiState.driveBackups.size}",
                    "Connected • Backups: ${uiState.driveBackups.size}"
                )
            }
        }
        SettingsSection.AI_NETWORK_LAB -> {
            val dnsLabel = when (dnsMode) {
                DnsMode.OFF -> AppLocaleManager.tr("Системный", "System")
                DnsMode.CLOUDFLARE -> "Cloudflare"
                DnsMode.GOOGLE -> "Google"
                DnsMode.QUAD9 -> "Quad9"
                DnsMode.CUSTOM -> AppLocaleManager.tr("Свой DoH", "Custom DoH")
            }
            if (aiDisabled) {
                AppLocaleManager.tr("ИИ выкл • DNS: $dnsLabel", "AI off • DNS: $dnsLabel")
            } else {
                val thinkingLabel = when (thinkingMode) {
                    AssistantThinkingMode.OFF -> AppLocaleManager.tr("Быстрый", "Fast")
                    AssistantThinkingMode.ECO -> AppLocaleManager.tr("Эконом", "Eco")
                    AssistantThinkingMode.FULL -> AppLocaleManager.tr("Глубокий", "Deep")
                }
                AppLocaleManager.tr("Gemini ($thinkingLabel) • DNS: $dnsLabel", "Gemini ($thinkingLabel) • DNS: $dnsLabel")
            }
        }
        SettingsSection.ABOUT_FEEDBACK -> {
            val vName = rememberAppVersionName(context)
            "$vName • ${AppLocaleManager.tr("версия, статус, отзыв", "version, status, feedback")}"
        }
    }
}

private fun formatDisplayVersionName(rawVersionName: String): String {
    val trimmed = rawVersionName.trim()
    return if (trimmed.startsWith("v", ignoreCase = true)) trimmed else "v$trimmed"
}

private fun rememberAppVersionName(context: Context): String = runCatching {
    formatDisplayVersionName(
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: BuildConfig.VERSION_NAME
    )
}.getOrDefault(formatDisplayVersionName(BuildConfig.VERSION_NAME))

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsSectionContent(
    section: SettingsSection,
    context: Context,
    viewModel: BackupViewModel,
    uiState: BackupUiState,
    coroutineScope: CoroutineScope,
    nestedInAccordion: Boolean,
    keyInputText: String,
    onKeyInputChange: (String) -> Unit,
    cloudRecipeIdInputText: String,
    onCloudRecipeIdChange: (String) -> Unit,
    accessCodeInputText: String,
    onAccessCodeChange: (String) -> Unit,
    feedbackInputText: String,
    onFeedbackInputChange: (String) -> Unit,
    feedbackBringIntoViewRequester: BringIntoViewRequester,
    densityHintsEnabled: Boolean,
    onDensityHintsChange: (Boolean) -> Unit,
    cookAssistantEnabled: Boolean,
    onCookAssistantChange: (Boolean) -> Unit,
    strictCommandTimersEnabled: Boolean = false,
    onStrictCommandTimersChange: (Boolean) -> Unit = {},
    aiDisabled: Boolean,
    onAiDisabledChange: (Boolean) -> Unit,
    thinkingMode: AssistantThinkingMode,
    onThinkingModeChange: (AssistantThinkingMode) -> Unit,
    dnsMode: DnsMode,
    onDnsModeChange: (DnsMode) -> Unit,
    customDnsUrl: String,
    onCustomDnsUrlChange: (String) -> Unit,
    downloadedMlKitModels: List<TranslateRemoteModel>,
    isDownloadingModel: Boolean,
    onDownloadSelectedModel: (String) -> Unit,
    onShowRecipeLanguageDialog: () -> Unit,
    onRequestDeleteModel: (TranslateRemoteModel) -> Unit,
    onOpenCreateDriveBackupDialog: () -> Unit,
    onRequestDriveAuth: () -> Unit,
    onLaunchExportZip: () -> Unit,
    onLaunchImportZip: () -> Unit,
    onLaunchRestoreJson: () -> Unit,
    onLaunchImportSingleRecipe: () -> Unit,
    onNavigateBack: (() -> Unit)?,
    onRestartOnboarding: (() -> Unit)? = null
) {
    val cardColor = if (nestedInAccordion) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val cardColors = CardDefaults.cardColors(containerColor = cardColor)
    val cardShape = RoundedCornerShape(16.dp)
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current

    when (section) {
        SettingsSection.ACCOUNT -> {
            val session = uiState.userSession
            val startupState by AppStartupManager.startupState.collectAsState()
            var showLoginOptionsDialog by remember { mutableStateOf(false) }

            AdaptiveCard(modifier = Modifier.fillMaxWidth(), colors = cardColors, shape = cardShape) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AccountCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = AppLocaleManager.tr("Профиль аккаунта", "Account Profile"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.refreshUserStatus(context) }) {
                            Icon(Icons.Default.Refresh, contentDescription = AppLocaleManager.tr("Обновить", "Refresh"))
                        }
                    }

                    if (session.isQuarantined) {
                        AdaptiveCard(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                        ) {
                            Text(
                                text = AppLocaleManager.tr(
                                    "Аккаунт находится в карантине (30 дней). Активна базовая лимитированная версия.",
                                    "Account in quarantine (30 days). Basic limited version active."
                                ),
                                modifier = Modifier.padding(12.dp),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Text(
                        text = "Account ID: ${session.accountId.ifEmpty { "—" }}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = AppLocaleManager.tr(
                            "Синхронизация профиля, облачные рецепты и тарифы привязываются к вашему Google-аккаунту (лимит до 2 активных устройств).",
                            "Profile sync, cloud recipes, and plans are linked to your Google account (up to 2 active devices)."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AdaptiveCard(modifier = Modifier.fillMaxWidth(), colors = cardColors, shape = cardShape) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = AppLocaleManager.tr("Сессия и безопасность", "Session & Security"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    if (startupState.isMaintenance || AppStartupManager.isModuleDown("auth")) {
                        val nothing = isNothingTheme
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (nothing) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                            border = if (nothing) BorderStroke(1.dp, NdTokens.AccentRed.copy(alpha = 0.7f)) else null
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Build,
                                    contentDescription = null,
                                    tint = if (nothing) NdTokens.AccentRed else MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = startupState.maintenanceMessage.ifBlank {
                                        AppLocaleManager.tr(
                                            "Раздел входа и аккаунта временно на техническом обслуживании.",
                                            "Sign-in and account services are temporarily under maintenance."
                                        )
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (nothing) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }

                    val signedInGoogle = session.isGoogleAccount && !session.googleEmail.isNullOrBlank()
                    if (signedInGoogle) {
                        Text(
                            text = "${AppLocaleManager.tr("Google Аккаунт:", "Google Account:")} ${session.googleEmail ?: ""}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )

                        var showEditSlugDialog by rememberSaveable { mutableStateOf(false) }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${AppLocaleManager.tr("Имя пользователя:", "Username:")} @${session.authorSlug.ifBlank { "—" }}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedButton(
                                onClick = { showEditSlugDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(AppLocaleManager.tr("Изменить имя", "Edit Username"), style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        if (showEditSlugDialog) {
                            com.aetnox.cooking.ui.component.EditAuthorSlugDialog(
                                currentSlug = session.authorSlug,
                                onDismiss = { showEditSlugDialog = false },
                                onSlugUpdated = { viewModel.refreshUserStatus(context) }
                            )
                        }
                    } else {
                        if (!startupState.googleAuthEnabled && startupState.configFetchFailed) {
                            LaunchedEffect(Unit) {
                                AppStartupManager.refreshAppConfig(context)
                            }
                        }
                        if (startupState.googleAuthEnabled) {
                            Button(
                                onClick = { showLoginOptionsDialog = true },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !uiState.isGoogleSigningIn,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                if (uiState.isGoogleSigningIn) {
                                    CookinLoadingIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary)
                                } else {
                                    Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(AppLocaleManager.tr("Войти", "Sign in"))
                                }
                            }
                            
                            if (showLoginOptionsDialog) {
                                com.aetnox.cooking.ui.component.LoginOptionsDialog(
                                    isSigningIn = uiState.isGoogleSigningIn,
                                    onDismissRequest = { showLoginOptionsDialog = false },
                                    onGoogleSignIn = {
                                        viewModel.signInWithGoogle(context, onError = { err ->
                                            Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                        })
                                    }
                                )
                            }
                        } else {
                            Text(
                                text = AppLocaleManager.tr(
                                    "Вход через Google временно недоступен на сервере.",
                                    "Google sign-in is temporarily unavailable on the server."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    uiState.googleSignInMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    var showPrivacySection by remember { mutableStateOf(false) }
                    var showDeleteAccountDialog by remember { mutableStateOf(false) }
                    var isDeletingAccount by remember { mutableStateOf(false) }
                    val accountScope = rememberCoroutineScope()

                    if (signedInGoogle || session.sessionToken != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        AdaptiveDivider()
                        Spacer(modifier = Modifier.height(4.dp))

                        OutlinedButton(
                            onClick = {
                                viewModel.logoutSession(context) {
                                    Toast.makeText(
                                        context,
                                        AppLocaleManager.tr(
                                            "Вы вышли из аккаунта. Облачные функции доступны после повторного входа.",
                                            "You have signed out. Cloud features are available after signing in again."
                                        ),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !uiState.isLoggingOut,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (uiState.isLoggingOut) {
                                CookinLoadingIndicator(modifier = Modifier.size(18.dp))
                            } else {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(AppLocaleManager.tr("Выйти из аккаунта", "Sign out of account"))
                            }
                        }
                    }

                    // Неприметный разворачиваемый пункт «Конфиденциальность»
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showPrivacySection = !showPrivacySection }
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PrivacyTip,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = AppLocaleManager.tr("Конфиденциальность", "Privacy"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (uiState.isUpdatingAnalytics) {
                                CookinLoadingIndicator(modifier = Modifier.size(14.dp))
                            }
                        }
                        Icon(
                            imageVector = if (showPrivacySection) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    AnimatedVisibility(
                        visible = showPrivacySection,
                        enter = cookinExpandIn(),
                        exit = cookinCollapseOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = AppLocaleManager.tr(
                                    "Диагностика и статистика",
                                    "Diagnostics & Usage"
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            com.aetnox.cooking.ui.component.AnalyticsLevelSelector(
                                selectedLevel = session.analyticsLevel,
                                enabled = !uiState.isUpdatingAnalytics,
                                onSelectLevel = { level ->
                                    viewModel.updateAnalyticsLevel(context, level)
                                }
                            )

                            if (session.pendingAnalyticsSync && session.sessionToken != null) {
                                Text(
                                    text = AppLocaleManager.tr(
                                        "Ожидает синхронизации с сервером.",
                                        "Waiting to sync with server."
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            uiState.analyticsStatusMessage?.let { statusMsg ->
                                Text(
                                    text = statusMsg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            if (signedInGoogle || session.sessionToken != null) {
                                AdaptiveDivider()
                                TextButton(
                                    onClick = { showDeleteAccountDialog = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = AppLocaleManager.tr("Удалить аккаунт", "Delete account"),
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }

                    if (showDeleteAccountDialog) {
                        AlertDialog(
                            onDismissRequest = { if (!isDeletingAccount) showDeleteAccountDialog = false },
                            title = { Text(AppLocaleManager.tr("Удалить аккаунт?", "Delete account?")) },
                            text = {
                                Text(
                                    AppLocaleManager.tr(
                                        "Все ваши облачные рецепты, подборки и данные профиля будут безвозвратно удалены. Локальные рецепты на устройстве останутся.",
                                        "All your cloud recipes, collections, and profile data will be permanently deleted. Local recipes on your device will remain."
                                    )
                                )
                            },
                            confirmButton = {
                                Button(
                                    enabled = !isDeletingAccount,
                                    onClick = {
                                        isDeletingAccount = true
                                        accountScope.launch {
                                            val res = com.aetnox.cooking.data.remote.BackendRepository(context.applicationContext).deleteAccount()
                                            isDeletingAccount = false
                                            res.onSuccess {
                                                showDeleteAccountDialog = false
                                                Toast.makeText(context, AppLocaleManager.tr("Аккаунт удалён", "Account deleted"), Toast.LENGTH_SHORT).show()
                                            }.onFailure { err ->
                                                Toast.makeText(context, err.message ?: AppLocaleManager.tr("Ошибка удаления", "Delete failed"), Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                ) {
                                    Text(AppLocaleManager.tr("Удалить", "Delete"))
                                }
                            },
                            dismissButton = {
                                TextButton(enabled = !isDeletingAccount, onClick = { showDeleteAccountDialog = false }) {
                                    Text(AppLocaleManager.tr("Отмена", "Cancel"))
                                }
                            }
                        )
                    }
                }
            }
        }

        SettingsSection.SUBSCRIPTION -> {
            val session = uiState.userSession

            AdaptiveCard(modifier = Modifier.fillMaxWidth(), colors = cardColors, shape = cardShape) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = AppLocaleManager.tr("Текущий тариф", "Current Plan"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.refreshUserStatus(context) }) {
                            Icon(Icons.Default.Refresh, contentDescription = AppLocaleManager.tr("Обновить", "Refresh"))
                        }
                    }

                    Text(
                        text = "${AppLocaleManager.tr("Тариф", "Plan")}: ${session.planName} (${AppLocaleManager.tr("Уровень", "Level")} ${session.planLevel})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    val subUntilText = if (session.subscriptionUntil > 0) {
                        val currentLocale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0] ?: Locale.US
                        SimpleDateFormat("dd.MM.yyyy HH:mm", currentLocale).format(Date(session.subscriptionUntil * 1000))
                    } else {
                        AppLocaleManager.tr("Бессрочно / Free", "Lifetime / Free")
                    }
                    Text(
                        text = "${AppLocaleManager.tr("Подписка активна до:", "Subscription active until:")} $subUntilText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AdaptiveCard(modifier = Modifier.fillMaxWidth(), colors = cardColors, shape = cardShape) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = AppLocaleManager.tr("Лимиты и квоты тарифа", "Plan Limits & Quotas"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                AppLocaleManager.tr("Витамины ИИ (Оцифровка + Ассистент)", "AI Vitamins (Digitization + Assistant)"),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            if (session.aiRequestsMonthlyLimit > 0) {
                                Text(
                                    "${session.aiRequestsUsedThisMonth} / ${session.aiRequestsMonthlyLimit}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            text = "${AppLocaleManager.tr("Остаток", "Remaining")}: ${FormatUtils.formatVitaminAi(session.aiRequestsRemaining)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (session.aiRequestsMonthlyLimit > 0) {
                            val aiProgress = (session.aiRequestsUsedThisMonth.toFloat() / session.aiRequestsMonthlyLimit.toFloat()).coerceIn(0f, 1f)
                            NDProgressBar(progress = aiProgress)
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                AppLocaleManager.tr("Сканирование по фото (в месяц)", "Photo Scans (per month)"),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            if (session.photosMonthlyLimit > 0) {
                                Text(
                                    "${session.photosUsedThisMonth} / ${session.photosMonthlyLimit}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Text(
                                    if (session.allowPhotos) AppLocaleManager.tr("Включено", "Enabled")
                                    else AppLocaleManager.tr("Нужен Pro/Ultra", "Requires Pro/Ultra"),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        Text(
                            text = if (session.photosMonthlyLimit > 0) {
                                "${AppLocaleManager.tr("Остаток", "Remaining")}: ${session.photosRemaining}"
                            } else if (session.allowPhotos) {
                                AppLocaleManager.tr("Доступно по тарифу", "Included in plan")
                            } else {
                                AppLocaleManager.tr("0 фото", "0 photos")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (session.photosMonthlyLimit > 0) {
                            val photoProgress = (session.photosUsedThisMonth.toFloat() / session.photosMonthlyLimit.toFloat()).coerceIn(0f, 1f)
                            NDProgressBar(progress = photoProgress)
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                AppLocaleManager.tr("Рецептов в облаке", "Cloud Recipes"),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            if (session.cloudLimit > 0) {
                                Text(
                                    "${session.cloudUsedTotal} / ${session.cloudLimit}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Text(
                                    "${session.cloudUsedTotal} ${AppLocaleManager.tr("рецептов", "recipes")}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        if (session.cloudLimit > 0) {
                            Text(
                                text = "${AppLocaleManager.tr("Остаток", "Remaining")}: ${session.cloudRemaining} ${AppLocaleManager.tr("рецептов", "recipes")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val cloudProgress = (session.cloudUsedTotal.toFloat() / session.cloudLimit.toFloat()).coerceIn(0f, 1f)
                            NDProgressBar(progress = cloudProgress)
                        }
                    }

                    if (session.monthlyResetsAt > 0L) {
                        val resetDateText = SimpleDateFormat("dd.MM.yyyy HH:mm 'UTC'", Locale.US)
                            .format(Date(session.monthlyResetsAt * 1000))
                        Text(
                            text = "${AppLocaleManager.tr("Сброс месячных квот:", "Monthly quotas reset:")} $resetDateText",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    AdaptiveDivider()
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = AppLocaleManager.tr("Расценки действий (витаминов ИИ):", "Action costs (AI vitamins):"),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        val costs = session.aiCosts
                        Text("• ${AppLocaleManager.tr("Вопрос су-шефу:", "Question to sous-chef:")} ${FormatUtils.formatVitaminAi(costs.assistant, short = true)}", style = MaterialTheme.typography.labelSmall)
                        Text("• ${AppLocaleManager.tr("Оцифровка текстом:", "Text digitization:")} ${FormatUtils.formatVitaminAi(costs.parse, short = true)}", style = MaterialTheme.typography.labelSmall)
                        Text("• ${AppLocaleManager.tr("Оцифровка по фото:", "Photo digitization:")} ${FormatUtils.formatVitaminAi(costs.parsePhoto, short = true)} (+1 ${AppLocaleManager.tr("фото", "photo")})", style = MaterialTheme.typography.labelSmall)
                        Text("• ${AppLocaleManager.tr("Двухфазный поиск (план / финиш):", "Two-phase search (plan / finish):")} ${FormatUtils.formatVitaminAi(costs.searchPlan, short = true)} / ${FormatUtils.formatVitaminAi(costs.searchFinish, short = true)}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            AdaptiveCard(modifier = Modifier.fillMaxWidth(), colors = cardColors, shape = cardShape) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = AppLocaleManager.tr("Активация кода доступа", "Access Code Activation"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = AppLocaleManager.tr(
                            "Введите код доступа (например: RECIPE-7K9A-B2X4).",
                            "Enter your access code (e.g.: RECIPE-7K9A-B2X4)."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    AdaptiveTextField(
                        value = keyInputText,
                        onValueChange = onKeyInputChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(AppLocaleManager.tr("Код доступа", "Access code")) },
                        placeholder = { Text("RECIPE-XXXX-XXXX") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    Button(
                        onClick = { viewModel.activateKey(context, keyInputText) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !uiState.isActivatingKey && keyInputText.isNotBlank(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (uiState.isActivatingKey) {
                            CookinLoadingIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(AppLocaleManager.tr("Активация...", "Activating..."))
                        } else {
                            Text(AppLocaleManager.tr("Активировать ключ", "Activate key"))
                        }
                    }

                    uiState.keyActivationMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (msg.startsWith("❌")) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

        }

        SettingsSection.THEME_ICON -> {
            val activeTheme = ThemeManager.currentTheme.value

            AdaptiveCard(modifier = Modifier.fillMaxWidth(), colors = cardColors, shape = cardShape) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = AppLocaleManager.tr("Стиль и цветовая схема", "Theme Style & Colors"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ThemeCard(
                            title = AppLocaleManager.tr("Nothing Style", "Nothing Style"),
                            subtitle = AppLocaleManager.tr("Dot Matrix, #000000, #D71921", "Dot Matrix, #000000, #D71921"),
                            selected = activeTheme == AppTheme.NOTHING,
                            modifier = Modifier.weight(1f),
                            onClick = { ThemeManager.setThemeStyle(context, AppThemeStyle.NOTHING) }
                        )
                        ThemeCard(
                            title = AppLocaleManager.tr("Material 3", "Material 3"),
                            subtitle = AppLocaleManager.tr("Динамические цвета", "Dynamic colors"),
                            selected = activeTheme == AppTheme.SYSTEM,
                            modifier = Modifier.weight(1f),
                            onClick = { ThemeManager.setThemeStyle(context, AppThemeStyle.MATERIAL3) }
                        )
                    }

                    ThemePresetVersionSelector(
                        activeTheme = activeTheme,
                        onSelectTheme = { ThemeManager.setTheme(context, it) }
                    )

                    if (activeTheme == AppTheme.CUSTOM) {
                        AdaptiveDivider(modifier = Modifier.padding(vertical = 2.dp))
                        Text(
                            text = AppLocaleManager.tr("Основной цвет палитры:", "Primary Palette Color:"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CustomThemeManager.presetColors.forEach { color ->
                                val selected = CustomThemeManager.customPrimary.value == color
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
                                            shape = CircleShape
                                        )
                                        .clickable { CustomThemeManager.setPrimaryColor(context, color) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }

                        Text(
                            text = AppLocaleManager.tr("Акцентный цвет палитры:", "Secondary Palette Color:"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CustomThemeManager.presetColors.forEach { color ->
                                val selected = CustomThemeManager.customSecondary.value == color
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
                                            shape = CircleShape
                                        )
                                        .clickable { CustomThemeManager.setSecondaryColor(context, color) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AdaptiveCard(modifier = Modifier.fillMaxWidth(), colors = cardColors, shape = cardShape) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = AppLocaleManager.tr("Иконка на рабочем столе", "Launcher App Icon"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = AppLocaleManager.tr(
                            "Смена иконки лаунчера может примениться с небольшой задержкой системой.",
                            "Launcher icon updates may take a few seconds to refresh on your home screen."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val activeIcon = AppIconManager.currentIconVariant.value
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppIconVariant.entries.forEach { variant ->
                            FilterChip(
                                selected = activeIcon == variant,
                                onClick = { AppIconManager.setAppIcon(context, variant) },
                                label = { Text(variant.label, style = MaterialTheme.typography.labelSmall) },
                                shape = CircleShape
                            )
                        }
                    }
                }
            }

        }

        SettingsSection.FONTS_DISPLAY -> {
            val signedInGoogle = uiState.userSession.isGoogleAccount && !uiState.userSession.googleEmail.isNullOrBlank()

            if (!signedInGoogle) {
                AdaptiveCard(modifier = Modifier.fillMaxWidth(), colors = cardColors, shape = cardShape) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = AppLocaleManager.tr("Настройка шрифтов ограничена", "Font Settings Restricted"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = AppLocaleManager.tr(
                                "Выбор шрифта интерфейса и шрифтов рецептов доступен только после входа через Google.",
                                "Interface and recipe font customization is available only after signing in with Google."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                AdaptiveCard(modifier = Modifier.fillMaxWidth(), colors = cardColors, shape = cardShape) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = AppLocaleManager.tr("Типографика приложения", "App Typography"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AppFont.entries.forEach { font ->
                                FilterChip(
                                    selected = uiState.appSettings.appFont == font,
                                    onClick = {
                                        coroutineScope.launch {
                                            AppSettingsManager.setAppFont(context, font)
                                        }
                                    },
                                    label = {
                                        Text(
                                            if (AppLocaleManager.isEnglish) font.labelEn else font.labelRu,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    shape = CircleShape
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = AppLocaleManager.tr("Использовать шрифт в рецептах", "Use Custom Font in Recipes"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = AppLocaleManager.tr("Применить выбранный шрифт к шагам рецепта", "Apply selected font to cooking steps"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = uiState.appSettings.useCustomRecipeFont,
                                onCheckedChange = { checked ->
                                    coroutineScope.launch {
                                        AppSettingsManager.setUseCustomRecipeFont(context, checked)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            AdaptiveCard(modifier = Modifier.fillMaxWidth(), colors = cardColors, shape = cardShape) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.GridView, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = AppLocaleManager.tr("Режим отображения списка", "List View Mode"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            ViewMode.GRID to AppLocaleManager.tr("Сетка", "Grid"),
                            ViewMode.LIST to AppLocaleManager.tr("Карточки", "Cards")
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = ViewModeManager.currentViewMode.value == mode,
                                onClick = { ViewModeManager.setViewMode(context, mode) },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                shape = CircleShape
                            )
                        }
                    }
                }
            }

            AdaptiveCard(modifier = Modifier.fillMaxWidth(), colors = cardColors, shape = cardShape) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Restaurant, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = AppLocaleManager.tr("Раздел по умолчанию при запуске", "Default section on launch"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DefaultCookbookSection.entries.forEach { defaultSection ->
                            val isSelected = uiState.appSettings.defaultCookbookSection == defaultSection
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    coroutineScope.launch {
                                        AppSettingsManager.setDefaultCookbookSection(context, defaultSection)
                                    }
                                },
                                label = {
                                    Text(
                                        if (AppLocaleManager.isEnglish) defaultSection.labelEn else defaultSection.labelRu,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                shape = CircleShape
                            )
                        }
                    }
                }
            }

        }

        SettingsSection.LANGUAGE_TRANSLATION -> {
            var engineMode by remember { mutableStateOf(com.aetnox.cooking.domain.translation.HyTranslationModelManager.getEngineMode(context)) }
            var actualModelSizeBytes by remember { mutableStateOf(com.aetnox.cooking.domain.translation.HyTranslationModelManager.getActualModelSize(context)) }
            var partialModelSizeBytes by remember { mutableStateOf(com.aetnox.cooking.domain.translation.HyTranslationModelManager.getPartialDownloadSize(context)) }
            val hyDownloadState by com.aetnox.cooking.domain.translation.HyTranslationModelManager.downloadState.collectAsState()
            val modelConfig = remember { com.aetnox.cooking.domain.translation.HyTranslationModelManager.getModelConfig(context) }

            LaunchedEffect(hyDownloadState) {
                actualModelSizeBytes = com.aetnox.cooking.domain.translation.HyTranslationModelManager.getActualModelSize(context)
                partialModelSizeBytes = com.aetnox.cooking.domain.translation.HyTranslationModelManager.getPartialDownloadSize(context)
            }

            AdaptiveCard(modifier = Modifier.fillMaxWidth(), colors = cardColors, shape = cardShape) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = AppLocaleManager.tr("Язык интерфейса", "App Interface Language"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !AppLocaleManager.isEnglish,
                            onClick = {
                                AppLocaleManager.setLanguage(context, AppLanguage.RUSSIAN)
                                (context as? Activity)?.recreate()
                            },
                            label = { Text("Русский") },
                            shape = CircleShape
                        )
                        FilterChip(
                            selected = AppLocaleManager.isEnglish,
                            onClick = {
                                AppLocaleManager.setLanguage(context, AppLanguage.ENGLISH)
                                (context as? Activity)?.recreate()
                            },
                            label = { Text("English") },
                            shape = CircleShape
                        )
                    }
                }
            }

            // 1. Движок перевода (ML Kit vs HY-MT GGUF)
            AdaptiveCard(modifier = Modifier.fillMaxWidth(), colors = cardColors, shape = cardShape) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (engineMode == com.aetnox.cooking.domain.translation.TranslationEngineMode.QUALITY_HY_MT) {
                            com.aetnox.cooking.ui.component.MochiAiIcon(size = 24.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Default.Translate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = AppLocaleManager.tr("Движок перевода рецептов", "Translation Engine"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = engineMode == com.aetnox.cooking.domain.translation.TranslationEngineMode.FAST_ML_KIT,
                            onClick = {
                                engineMode = com.aetnox.cooking.domain.translation.TranslationEngineMode.FAST_ML_KIT
                                com.aetnox.cooking.domain.translation.HyTranslationModelManager.setEngineMode(context, engineMode)
                            },
                            label = { Text(AppLocaleManager.tr("Быстрый (ML Kit)", "Fast (ML Kit)")) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = engineMode == com.aetnox.cooking.domain.translation.TranslationEngineMode.QUALITY_HY_MT,
                            onClick = {
                                engineMode = com.aetnox.cooking.domain.translation.TranslationEngineMode.QUALITY_HY_MT
                                com.aetnox.cooking.domain.translation.HyTranslationModelManager.setEngineMode(context, engineMode)
                            },
                            label = { Text(AppLocaleManager.tr("Качественный ИИ", "Quality AI (HY-MT)")) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        text = if (engineMode == com.aetnox.cooking.domain.translation.TranslationEngineMode.FAST_ML_KIT) {
                            AppLocaleManager.tr(
                                "Перевод через защищённый серверный шлюз Cookin с кэшированием. Языковые пакеты ML Kit (~30 МБ) используются как аварийный офлайн-резерв без сети.",
                                "Translation via Cookin's secure server gateway with caching. ML Kit language packs (~30 MB) act as an offline fallback when there is no connection."
                            )
                        } else {
                            AppLocaleManager.tr(
                                "Локальная нейросеть HY-MT 1.5 (1.8B, 2-bit GGUF) через llama.cpp. Сохраняет кулинарный стиль и ссылки ингредиентов.",
                                "Local HY-MT 1.5 neural model (1.8B, 2-bit GGUF) via llama.cpp. Preserves culinary tone and ingredient references."
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (engineMode == com.aetnox.cooking.domain.translation.TranslationEngineMode.QUALITY_HY_MT) {
                        val expectedMb = ((modelConfig.sizeBytes.takeIf { it > 0L } ?: 601_882_624L) / (1024.0 * 1024.0)).toInt()
                        val actualMb = (actualModelSizeBytes / (1024.0 * 1024.0)).toInt()

                        if (actualModelSizeBytes > 1024L) {
                            Text(
                                text = AppLocaleManager.tr(
                                    "Модель загружена: $actualMb МБ (.gguf)",
                                    "Model downloaded: $actualMb MB (.gguf)"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            OutlinedButton(
                                onClick = {
                                    com.aetnox.cooking.domain.translation.HyTranslationModelManager.deleteModel(context)
                                    actualModelSizeBytes = com.aetnox.cooking.domain.translation.HyTranslationModelManager.getActualModelSize(context)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(AppLocaleManager.tr("Удалить модель", "Delete Model"))
                            }
                        } else {
                            Text(
                                text = AppLocaleManager.tr(
                                    "Размер модели: ~$expectedMb МБ",
                                    "Model size: ~$expectedMb MB"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            when (val st = hyDownloadState) {
                                is com.aetnox.cooking.domain.translation.HyModelDownloadState.Downloading -> {
                                    val dlMb = (st.downloadedBytes / (1024.0 * 1024.0)).toInt()
                                    val totMb = (st.totalBytes.takeIf { it > 0L } ?: modelConfig.sizeBytes)
                                        .let { (it / (1024.0 * 1024.0)).toInt().coerceAtLeast(1) }
                                    LinearProgressIndicator(
                                        progress = { st.progress },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        text = AppLocaleManager.tr(
                                            "$dlMb / $totMb МБ (${(st.progress * 100).toInt()}%) • Загрузка идёт в фоне, экран можно закрыть",
                                            "$dlMb / $totMb MB (${(st.progress * 100).toInt()}%) • Downloading in background, safe to leave"
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            com.aetnox.cooking.domain.translation.HyTranslationModelManager.cancelBackgroundDownload(context)
                                            partialModelSizeBytes = com.aetnox.cooking.domain.translation.HyTranslationModelManager.getPartialDownloadSize(context)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(AppLocaleManager.tr("Приостановить загрузку", "Pause Download"))
                                    }
                                }

                                is com.aetnox.cooking.domain.translation.HyModelDownloadState.Verifying -> {
                                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                    Text(
                                        text = AppLocaleManager.tr(
                                            "Проверка целостности файла (SHA-256)…",
                                            "Verifying file integrity (SHA-256)…"
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                else -> {
                                    if (st is com.aetnox.cooking.domain.translation.HyModelDownloadState.Error) {
                                        Text(
                                            text = st.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                    val partialMb = (partialModelSizeBytes / (1024.0 * 1024.0)).toInt()
                                    Button(
                                        onClick = {
                                            com.aetnox.cooking.domain.translation.HyTranslationModelManager.startBackgroundDownload(context)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            if (partialModelSizeBytes > 1024L) {
                                                AppLocaleManager.tr(
                                                    "Продолжить загрузку ($partialMb / $expectedMb МБ)",
                                                    "Resume Download ($partialMb / $expectedMb MB)"
                                                )
                                            } else {
                                                AppLocaleManager.tr(
                                                    "Скачать модель (~$expectedMb МБ)",
                                                    "Download Model (~$expectedMb MB)"
                                                )
                                            }
                                        )
                                    }
                                    if (partialModelSizeBytes > 1024L) {
                                        OutlinedButton(
                                            onClick = {
                                                com.aetnox.cooking.domain.translation.HyTranslationModelManager.clearPartialDownload(context)
                                                partialModelSizeBytes = 0L
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(AppLocaleManager.tr("Сбросить незавершённую загрузку", "Discard Partial Download"))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Язык чтения рецептов
            AdaptiveCard(modifier = Modifier.fillMaxWidth(), colors = cardColors, shape = cardShape) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = AppLocaleManager.tr("Язык чтения рецептов", "Recipe Reading Language"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = AppLocaleManager.tr(
                            "Рецепты, написанные на других языках, будут предлагаться к переводу на этот язык.",
                            "Recipes written in other languages will be offered for translation into this language."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val currentReadingLang = uiState.appSettings.readingLanguage
                    val selectedLangDisplayName = MlKitLanguageManager.getLanguageDisplayName(
                        currentReadingLang,
                        AppLocaleManager.isEnglish
                    )
                    val isDownloaded = remember(currentReadingLang, downloadedMlKitModels) {
                        if (currentReadingLang.isBlank() || currentReadingLang == "system" || currentReadingLang == TranslateLanguage.ENGLISH) {
                            true
                        } else {
                            downloadedMlKitModels.any { it.language == currentReadingLang }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        OutlinedButton(
                            onClick = onShowRecipeLanguageDialog,
                            shape = CircleShape
                        ) {
                            Text(
                                text = "${AppLocaleManager.tr("Язык", "Lang")}: $selectedLangDisplayName",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        if (engineMode == com.aetnox.cooking.domain.translation.TranslationEngineMode.QUALITY_HY_MT) {
                            val isHyReady = actualModelSizeBytes > 1024L
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isHyReady) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                Text(
                                    text = if (isHyReady) {
                                        AppLocaleManager.tr("ИИ HY-MT готов", "HY-MT AI ready")
                                    } else {
                                        AppLocaleManager.tr("Скачайте модель выше", "Download model above")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isHyReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else if (currentReadingLang.isNotBlank() && currentReadingLang != "system" && currentReadingLang != TranslateLanguage.ENGLISH) {
                            if (isDownloaded) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = AppLocaleManager.tr("Скачан", "Downloaded"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            } else {
                                Button(
                                    onClick = { onDownloadSelectedModel(currentReadingLang) },
                                    enabled = !isDownloadingModel,
                                    shape = CircleShape
                                ) {
                                    if (isDownloadingModel) {
                                        CookinLoadingIndicator(modifier = Modifier.size(16.dp))
                                    } else {
                                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(AppLocaleManager.tr("Скачать (~30 МБ)", "Download (~30 MB)"))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Скачанные языковые пакеты (ML Kit) - показываем для ML Kit
            if (engineMode == com.aetnox.cooking.domain.translation.TranslationEngineMode.FAST_ML_KIT) {
                AdaptiveCard(modifier = Modifier.fillMaxWidth(), colors = cardColors, shape = cardShape) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = AppLocaleManager.tr("Скачанные языковые пакеты (ML Kit)", "Downloaded Language Packs (ML Kit)"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        if (downloadedMlKitModels.isEmpty()) {
                            Text(
                                text = AppLocaleManager.tr("Нет скачанных языковых пакетов.", "No downloaded language packs."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            downloadedMlKitModels.forEach { model ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = MlKitLanguageManager.getLanguageDisplayName(model.language, AppLocaleManager.isEnglish),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "~30 МБ",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onRequestDeleteModel(model) }) {
                                        Icon(Icons.Default.Delete, contentDescription = AppLocaleManager.tr("Удалить", "Delete"), tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }

        }

        SettingsSection.COOKING_HINTS -> {
            AdaptiveCard(modifier = Modifier.fillMaxWidth(), colors = cardColors, shape = cardShape) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = AppLocaleManager.tr("Голосовой Hands-Free помощник", "Hands-Free Voice Assistant"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = AppLocaleManager.tr(
                                    "Управление шагами и таймером голосом («Кукин, дальше / озвучь / таймер / стоп»).",
                                    "Control cooking steps and timers by voice ('Cookin, next / read / timer / stop')."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = uiState.appSettings.handsFreeVoiceEnabled,
                            onCheckedChange = { checked ->
                                coroutineScope.launch {
                                    AppSettingsManager.setHandsFreeVoice(context, checked)
                                }
                            }
                        )
                    }

                    AdaptiveDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        com.aetnox.cooking.ui.component.MochiAiIcon(size = 24.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = AppLocaleManager.tr("ИИ-су-шеф в режиме готовки", "In-Cooking AI Sous-Chef"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = AppLocaleManager.tr(
                                    "Показывать кнопку чата с ассистентом, пересчёт порций и «разбор полётов» на экране готовки.",
                                    "Show assistant chat button, portion scaling and post-cook helper on the cooking screen."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = cookAssistantEnabled,
                            onCheckedChange = { checked ->
                                onCookAssistantChange(checked)
                                ExperimentalSettingsManager.saveCookAssistantEnabled(context, checked)
                            }
                        )
                    }

                    AdaptiveDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Science, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = AppLocaleManager.tr("Умные подсказки плотности продуктов", "Smart Ingredient Density Hints"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = AppLocaleManager.tr(
                                    "В редакторе ингредиентов подсвечивает стандартные справочные единицы (например: 1 ст. л. = 15г).",
                                    "Highlights standard reference units in ingredient editor (e.g. 1 tbsp = 15g)."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = densityHintsEnabled,
                            onCheckedChange = { checked ->
                                onDensityHintsChange(checked)
                                ExperimentalSettingsManager.saveDensityHintsEnabled(context, checked)
                            }
                        )
                    }
                }
            }

            AdaptiveCard(modifier = Modifier.fillMaxWidth(), colors = cardColors, shape = cardShape) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = AppLocaleManager.tr("Ссылки ингредиентов", "Ingredient References"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = AppLocaleManager.tr(
                            "Приведёт старые ссылки вида @[Название] в шагах к стабильному формату @[#refId].",
                            "Converts legacy @[Name] step references to stable @[#refId] tokens."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { viewModel.migrateLegacyIngredientReferences() },
                        enabled = !uiState.isMigratingIngredientRefs,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (uiState.isMigratingIngredientRefs) {
                            CookinLoadingIndicator(
                                modifier = Modifier.size(16.dp),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(AppLocaleManager.tr("Обновление ссылок...", "Migrating references..."))
                        } else {
                            Text(AppLocaleManager.tr("Обновить ссылки ингредиентов", "Migrate Ingredient References"))
                        }
                    }
                }
            }

        }

        SettingsSection.CLOUD_JSON -> {
            AdaptiveCard(modifier = Modifier.fillMaxWidth(), colors = cardColors, shape = cardShape) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CloudDownload, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = AppLocaleManager.tr("Скачать рецепт из облака", "Download Cloud Recipe"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = AppLocaleManager.tr("1. По 10-значному коду доступа (приватный рецепт):", "1. By 10-digit access code (private recipe):"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )

                    AdaptiveTextField(
                        value = accessCodeInputText,
                        onValueChange = onAccessCodeChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(AppLocaleManager.tr("10-значный код доступа", "10-digit access code")) },
                        placeholder = { Text(AppLocaleManager.tr("например: Xx9Ab3a7K2", "e.g.: Xx9Ab3a7K2")) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    Button(
                        onClick = {
                            viewModel.downloadRecipeByAccessCode(context, accessCodeInputText) {
                                Toast.makeText(context, AppLocaleManager.tr("Рецепт успешно скачан по коду!", "Recipe downloaded successfully!"), Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !uiState.isDownloadingCloud && accessCodeInputText.isNotBlank(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (uiState.isDownloadingCloud) {
                            CookinLoadingIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(AppLocaleManager.tr("Скачивание...", "Downloading..."))
                        } else {
                            Text(AppLocaleManager.tr("Скачать по коду доступа", "Download by access code"))
                        }
                    }

                    AdaptiveDivider(modifier = Modifier.padding(vertical = 4.dp))

                    Text(
                        text = AppLocaleManager.tr("2. По ID рецепта в облаке:", "2. By cloud recipe ID:"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )

                    AdaptiveTextField(
                        value = cloudRecipeIdInputText,
                        onValueChange = onCloudRecipeIdChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(AppLocaleManager.tr("ID рецепта в облаке", "Cloud Recipe ID")) },
                        placeholder = { Text("cloud-123-456") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedButton(
                        onClick = {
                            viewModel.downloadCloudRecipe(context, cloudRecipeIdInputText) {
                                Toast.makeText(context, AppLocaleManager.tr("Рецепт скачан из облака!", "Recipe downloaded from cloud!"), Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !uiState.isDownloadingCloud && cloudRecipeIdInputText.isNotBlank(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(AppLocaleManager.tr("Скачать по ID рецепта", "Download by Recipe ID"))
                    }

                    uiState.cloudDownloadMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (msg.startsWith("❌")) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            AdaptiveCard(modifier = Modifier.fillMaxWidth(), colors = cardColors, shape = cardShape) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = AppLocaleManager.tr("Экспорт и импорт JSON", "JSON Export & Import"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = AppLocaleManager.tr(
                            "Полный бэкап книги рецептов (.json), восстановление и импорт отдельных рецептов.",
                            "Full cookbook backup (.json), full restore, or single recipe import."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = {
                            viewModel.exportFullBackup { jsonStr ->
                                val fileUri = RecipeExporter.createBackupShareFileUri(context, jsonStr)
                                if (fileUri != null) {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/json"
                                        putExtra(Intent.EXTRA_STREAM, fileUri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, AppLocaleManager.tr("Сохранить/поделиться файлом бэкапа", "Save/share backup file")))
                                } else {
                                    Toast.makeText(context, AppLocaleManager.tr("Ошибка создания файла бэкапа", "Failed to create backup file"), Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(AppLocaleManager.tr("Экспортировать файл бэкапа (.json)", "Export backup file (.json)"))
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onLaunchRestoreJson,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(AppLocaleManager.tr("Восстановить бэкап", "Load backup"), style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = onLaunchImportSingleRecipe,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(AppLocaleManager.tr("Импорт рецепта", "Import recipe"), style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    var showPasteJsonDialog by remember { mutableStateOf(false) }
                    var pastedJsonText by remember { mutableStateOf("") }
                    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current

                    OutlinedButton(
                        onClick = {
                            pastedJsonText = clipboardManager.getText()?.text?.trim().orEmpty()
                            showPasteJsonDialog = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(AppLocaleManager.tr("Вставить JSON", "Paste JSON"))
                    }

                    if (showPasteJsonDialog) {
                        AlertDialog(
                            onDismissRequest = { showPasteJsonDialog = false },
                            title = { Text(AppLocaleManager.tr("Импорт рецепта из JSON", "Import Recipe from JSON")) },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = AppLocaleManager.tr(
                                            "Вставьте JSON-текст рецепта:",
                                            "Paste recipe JSON text:"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedTextField(
                                        value = pastedJsonText,
                                        onValueChange = { pastedJsonText = it },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 140.dp, max = 260.dp),
                                        placeholder = { Text("{ \"title\": \"...\", ... }") },
                                        maxLines = 12,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                }
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        val payload = pastedJsonText.trim()
                                        if (payload.isNotBlank()) {
                                            showPasteJsonDialog = false
                                            viewModel.importSingleRecipe(payload) {}
                                        }
                                    },
                                    enabled = pastedJsonText.isNotBlank()
                                ) {
                                    Text(AppLocaleManager.tr("Импортировать", "Import"))
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showPasteJsonDialog = false }) {
                                    Text(AppLocaleManager.tr("Отмена", "Cancel"))
                                }
                            }
                        )
                    }

                    AdaptiveDivider(modifier = Modifier.padding(vertical = 2.dp))

                    OutlinedButton(
                        onClick = { viewModel.addSampleDemoRecipe() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(AppLocaleManager.tr("Загрузить рецепт-образец («Брауни»)", "Add sample recipe ('Brownie')"))
                    }
                }
            }

        }

        SettingsSection.DRIVE_SYNC -> {
            AdaptiveCard(modifier = Modifier.fillMaxWidth(), colors = cardColors, shape = cardShape) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Cloud, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = AppLocaleManager.tr("Google Диск: Резервные копии", "Google Drive Backups"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = AppLocaleManager.tr(
                            "Создание сжатых ZIP-архивов в защищённом пространстве appDataFolder с пресетами медиа (WebP) и выборочным восстановлением.",
                            "Creating compressed ZIP archives in private appDataFolder with media presets (WebP) and selective restore."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!uiState.isDriveAuthorized) {
                        Button(
                            onClick = onRequestDriveAuth,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Cloud, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(AppLocaleManager.tr("Подключить Google Диск", "Connect Google Drive"))
                        }
                    } else {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onOpenCreateDriveBackupDialog,
                                modifier = Modifier.weight(1f),
                                enabled = !uiState.isUploadingDriveBackup,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                if (uiState.isUploadingDriveBackup) {
                                    CookinLoadingIndicator(modifier = Modifier.size(16.dp), color = MaterialTheme.colorScheme.onPrimary)
                                } else {
                                    Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(AppLocaleManager.tr("Создать бэкап", "Create Backup"))
                                }
                            }

                            IconButton(
                                onClick = { viewModel.loadDriveBackups(context) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = AppLocaleManager.tr("Обновить список", "Refresh list"))
                            }
                        }

                        uiState.driveBackupProgressText?.let { progressText ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(progressText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                NDProgressBar(progress = uiState.driveBackupProgressFraction.coerceIn(0f, 1f))
                            }
                        }

                        if (uiState.driveBackups.isNotEmpty()) {
                            Text(
                                text = AppLocaleManager.tr("Сохранённые бэкапы на Диске:", "Backups on Drive:"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                uiState.driveBackups.forEach { fileItem ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(fileItem.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                                                val sizeKb = fileItem.sizeBytes / 1024
                                                val timeStr = fileItem.modifiedTime.take(16).replace("T", " ")
                                                Text("$timeStr • $sizeKb KB", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }

                                            TextButton(onClick = { viewModel.previewDriveBackup(context, fileItem) }) {
                                                Text(AppLocaleManager.tr("Выбрать...", "Select..."))
                                            }

                                            IconButton(onClick = { viewModel.deleteDriveBackup(context, fileItem.id) }) {
                                                Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AdaptiveDivider(modifier = Modifier.padding(vertical = 4.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onLaunchExportZip,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(AppLocaleManager.tr("Экспорт ZIP (SAF)", "Export ZIP (SAF)"), style = MaterialTheme.typography.labelSmall)
                        }

                        OutlinedButton(
                            onClick = onLaunchImportZip,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(AppLocaleManager.tr("Импорт ZIP (SAF)", "Import ZIP (SAF)"), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            AdaptiveCard(modifier = Modifier.fillMaxWidth(), colors = cardColors, shape = cardShape) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = AppLocaleManager.tr("Лимиты и пресет архивов", "Archive Limits & Preset"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = AppLocaleManager.tr("Максимум копий на Диске:", "Max Drive backup copies:"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(3, 5, 10).forEach { count ->
                            FilterChip(
                                selected = uiState.appSettings.maxBackupCount == count,
                                onClick = {
                                    coroutineScope.launch { AppSettingsManager.setMaxBackupCount(context, count) }
                                },
                                label = { Text("$count", style = MaterialTheme.typography.labelSmall) },
                                shape = CircleShape
                            )
                        }
                    }

                    Text(
                        text = AppLocaleManager.tr("Лимит места на Диске (МБ):", "Drive storage limit (MB):"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(100, 200, 500, 1000).forEach { mb ->
                            FilterChip(
                                selected = uiState.appSettings.maxBackupStorageMb == mb,
                                onClick = {
                                    coroutineScope.launch { AppSettingsManager.setMaxBackupStorageMb(context, mb) }
                                },
                                label = { Text("$mb MB", style = MaterialTheme.typography.labelSmall) },
                                shape = CircleShape
                            )
                        }
                    }

                    Text(
                        text = AppLocaleManager.tr("Качество медиа для синка:", "Default media compression:"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MediaBackupPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = uiState.appSettings.defaultMediaPreset == preset,
                                onClick = {
                                    coroutineScope.launch { AppSettingsManager.setDefaultMediaPreset(context, preset) }
                                },
                                label = {
                                    Text(
                                        if (AppLocaleManager.isEnglish) preset.labelEn else preset.labelRu,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                shape = CircleShape
                            )
                        }
                    }
                }
            }

            AdaptiveCard(modifier = Modifier.fillMaxWidth(), colors = cardColors, shape = cardShape) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = AppLocaleManager.tr("Синхронизация Google Диска", "Google Drive Sync"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Switch(
                            checked = uiState.appSettings.syncEnabled,
                            onCheckedChange = { checked -> viewModel.setSyncEnabled(context, checked) }
                        )
                    }

                    Text(
                        text = AppLocaleManager.tr(
                            "Периодическая фоновая синхронизация рецептов, настроек и медиа в пространство appDataFolder/sync/.",
                            "Periodic background synchronization of recipes, settings, and media to appDataFolder/sync/."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (uiState.appSettings.syncEnabled) {
                        Text(
                            text = AppLocaleManager.tr("Режим синхронизации:", "Sync mode:"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Column {
                            listOf(
                                SyncMode.SETTINGS_ONLY to AppLocaleManager.tr("Только настройки", "Settings only"),
                                SyncMode.RECIPES_ONLY to AppLocaleManager.tr("Только рецепты", "Recipes only"),
                                SyncMode.ALL to AppLocaleManager.tr("Все данные (настройки + рецепты + фото)", "All data (settings + recipes + photos)")
                            ).forEach { (mode, label) ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.setSyncMode(context, mode) }
                                        .padding(vertical = 2.dp)
                                ) {
                                    RadioButton(
                                        selected = uiState.appSettings.syncMode == mode,
                                        onClick = { viewModel.setSyncMode(context, mode) }
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(label, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }

                        Button(
                            onClick = { viewModel.performDriveSync(context) },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !uiState.isSyncing,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (uiState.isSyncing) {
                                CookinLoadingIndicator(modifier = Modifier.size(16.dp), color = MaterialTheme.colorScheme.onPrimary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(AppLocaleManager.tr("Синхронизация...", "Syncing..."))
                            } else {
                                Icon(Icons.Default.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(AppLocaleManager.tr("Синхронизировать сейчас", "Sync now"))
                            }
                        }
                    }

                    uiState.syncResultMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (msg.startsWith("❌")) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

        }

        SettingsSection.AI_NETWORK_LAB -> {
            AdaptiveCard(modifier = Modifier.fillMaxWidth(), colors = cardColors, shape = cardShape) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = AppLocaleManager.tr("Отключить все ИИ-функции", "Disable All AI Features"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = AppLocaleManager.tr(
                                    "Скрывает ИИ-ассистента, ИИ-оцифровку и прямые запросы Gemini для чистого оффлайн-опыта.",
                                    "Hides AI assistant, AI digitization, and direct Gemini queries for a clean offline experience."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = aiDisabled,
                            onCheckedChange = { checked ->
                                onAiDisabledChange(checked)
                                ExperimentalSettingsManager.saveAiDisabled(context, checked)
                            }
                        )
                    }
                }
            }

            AdaptiveCard(modifier = Modifier.fillMaxWidth(), colors = cardColors, shape = cardShape) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = AppLocaleManager.tr("Свой ИИ (Прямой Gemini API)", "Custom AI (Direct Gemini API)"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        NDTag(text = AppLocaleManager.tr("В разработке", "In development"), accent = true)
                    }
                    Text(
                        text = AppLocaleManager.tr(
                            "Прямой запрос к личному API-ключу Gemini в обход сервера. Штатные запросы идут через защищённый сервер.",
                            "Direct requests to your personal Gemini API key bypassing the server. Standard AI requests route via server."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val currentGemini = remember { GeminiSettingsManager.getSettings(context) }
                    var geminiKeyInput by rememberSaveable { mutableStateOf(currentGemini.apiKey) }
                    var selectedModel by rememberSaveable { mutableStateOf(currentGemini.model) }
                    var geminiKeyVisible by remember { mutableStateOf(false) }

                    OutlinedTextField(
                        value = geminiKeyInput,
                        onValueChange = { geminiKeyInput = it },
                        placeholder = { Text(AppLocaleManager.tr("API-ключ Gemini", "Gemini API key")) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        visualTransformation = if (geminiKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { geminiKeyVisible = !geminiKeyVisible }) {
                                Icon(
                                    imageVector = if (geminiKeyVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (geminiKeyVisible) AppLocaleManager.tr("Скрыть ключ", "Hide key") else AppLocaleManager.tr("Показать ключ", "Show key")
                                )
                            }
                        }
                    )

                    val modelOptions = uiState.fetchedModels?.takeIf { it.isNotEmpty() } ?: GeminiSettingsManager.AVAILABLE_MODELS
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        modelOptions.forEach { m ->
                            FilterChip(
                                selected = selectedModel == m.id,
                                onClick = { selectedModel = m.id },
                                label = { Text(m.id, style = MaterialTheme.typography.labelSmall) },
                                shape = CircleShape
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { viewModel.fetchModels(context) },
                        enabled = !uiState.isFetchingModels,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        if (uiState.isFetchingModels) {
                            CookinLoadingIndicator(modifier = Modifier.size(16.dp))
                        } else {
                            Text(AppLocaleManager.tr("Загрузить модели с сервера", "Fetch available models"), style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    uiState.fetchedModelsMessage?.let { msg ->
                        Text(text = msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    AdaptiveDivider(modifier = Modifier.padding(vertical = 2.dp))

                    Text(
                        text = AppLocaleManager.tr("Уровень размышлений Gemini (Thinking)", "Gemini Thinking Depth"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = AppLocaleManager.tr(
                            "Чем больше бюджет рассуждений — тем глубже рассуждения ИИ, но дороже каждый запрос.",
                            "Higher reasoning budget enables deeper AI reasoning, but each request costs more."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AssistantThinkingMode.entries.forEach { mode ->
                            FilterChip(
                                selected = thinkingMode == mode,
                                onClick = {
                                    onThinkingModeChange(mode)
                                    ExperimentalSettingsManager.saveAssistantThinkingMode(context, mode)
                                },
                                label = { Text("${mode.name} (${mode.budget})", style = MaterialTheme.typography.labelSmall) },
                                shape = CircleShape
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { viewModel.testGeminiConnection(context) },
                            enabled = !uiState.isTestingGemini,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(AppLocaleManager.tr("Тест связи", "Test connection"), style = MaterialTheme.typography.labelSmall)
                        }
                        Button(
                            onClick = {
                                GeminiSettingsManager.saveSettings(context, geminiKeyInput, selectedModel)
                                Toast.makeText(context, AppLocaleManager.tr("Настройки Gemini сохранены", "Gemini settings saved"), Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(AppLocaleManager.tr("Сохранить", "Save"), style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    uiState.geminiTestMessage?.let { msg ->
                        Text(text = msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            AdaptiveCard(modifier = Modifier.fillMaxWidth(), colors = cardColors, shape = cardShape) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Dns, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = AppLocaleManager.tr("DNS-over-HTTPS (DoH)", "DNS-over-HTTPS (DoH)"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = AppLocaleManager.tr(
                            "Защищённый DNS (DoH) — помогает при сбоях системного DNS для сетевых запросов и прямого канала ИИ.",
                            "Encrypted DNS (DoH) — helps resolve system DNS issues for network requests and direct AI channel."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        DnsMode.entries.forEach { mode ->
                            FilterChip(
                                selected = dnsMode == mode,
                                onClick = {
                                    onDnsModeChange(mode)
                                    ExperimentalSettingsManager.saveDnsMode(context, mode)
                                },
                                label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                                shape = CircleShape
                            )
                        }
                    }

                    if (dnsMode == DnsMode.CUSTOM) {
                        AdaptiveTextField(
                            value = customDnsUrl,
                            onValueChange = {
                                onCustomDnsUrlChange(it)
                                ExperimentalSettingsManager.saveCustomDnsUrl(context, it)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(AppLocaleManager.tr("URL DoH-сервера", "Custom DoH URL")) },
                            placeholder = { Text("https://1.1.1.1/dns-query") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    OutlinedButton(
                        onClick = { viewModel.testDnsResolution(context) },
                        enabled = !uiState.isTestingDns,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        if (uiState.isTestingDns) {
                            CookinLoadingIndicator(modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(AppLocaleManager.tr("Проверка DNS...", "Testing DNS..."))
                        } else {
                            Text(AppLocaleManager.tr("Проверить разрешение DNS", "Test DNS resolution"))
                        }
                    }

                    uiState.dnsTestMessage?.let { msg ->
                        Text(text = msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

        }

        SettingsSection.ABOUT_FEEDBACK -> {
            val startupState by AppStartupManager.startupState.collectAsState()
            val unreadCount by remember(context) {
                AppDatabase.getInstance(context.applicationContext)
                    .serverNotificationDao()
                    .getUnreadCount()
            }.collectAsState(initial = 0)
            var showMessagesSheet by rememberSaveable { mutableStateOf(false) }
            var isCheckingServer by remember { mutableStateOf(false) }

            val downModules = AppStartupManager.downModules()
            val isMaint = startupState.isMaintenance || downModules.isNotEmpty()
            val isOfflineOrDown = !startupState.isOnline || startupState.isServerUnavailable
            val nothing = isNothingTheme

            AdaptiveCard(modifier = Modifier.fillMaxWidth(), colors = cardColors, shape = cardShape) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isMaint) Icons.Default.Build else Icons.Default.Notifications,
                            contentDescription = null,
                            tint = if (isMaint) {
                                if (nothing) NdTokens.AccentRed else MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = AppLocaleManager.tr("Сообщения и статус сервера", "Messages & Server Status"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        if (unreadCount > 0) {
                            Surface(
                                shape = CircleShape,
                                color = if (nothing) NdTokens.AccentRed else MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = unreadCount.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (nothing) Color.White else MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    val statusLabel = when {
                        startupState.isMaintenance -> AppLocaleManager.tr(
                            "Статус: идут глобальные технические работы",
                            "Status: global maintenance in progress"
                        )
                        downModules.isNotEmpty() -> {
                            val names = downModules.joinToString(", ") { AppStartupManager.moduleTitle(it) }
                            AppLocaleManager.tr("Статус: техработы в разделах — ", "Status: maintenance in — ") + names
                        }
                        !startupState.isOnline -> AppLocaleManager.tr(
                            "Статус: нет подключения к интернету",
                            "Status: offline"
                        )
                        startupState.isServerUnavailable -> AppLocaleManager.tr(
                            "Статус: сервер временно недоступен",
                            "Status: server temporarily unavailable"
                        )
                        else -> AppLocaleManager.tr(
                            "Статус: все сервисы работают штатно",
                            "Status: all services operating normally"
                        )
                    }
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = when {
                            isMaint -> if (nothing) NdTokens.AccentRed else MaterialTheme.colorScheme.error
                            isOfflineOrDown -> MaterialTheme.colorScheme.onSurfaceVariant
                            else -> MaterialTheme.colorScheme.primary
                        }
                    )

                    if (isMaint && startupState.maintenanceMessage.isNotBlank()) {
                        Text(
                            text = startupState.maintenanceMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Text(
                        text = if (unreadCount > 0) {
                            AppLocaleManager.tr(
                                "Непрочитанных сообщений и объявлений: $unreadCount",
                                "Unread messages & announcements: $unreadCount"
                            )
                        } else {
                            AppLocaleManager.tr(
                                "История уведомлений и техработ сохраняется в центре сообщений.",
                                "Notification and maintenance history is saved in the message center."
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (!isCheckingServer) {
                                    coroutineScope.launch {
                                        isCheckingServer = true
                                        AppStartupManager.refreshAppConfig(context)
                                        isCheckingServer = false
                                    }
                                }
                            },
                            enabled = !isCheckingServer,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (isCheckingServer) {
                                CookinLoadingIndicator(modifier = Modifier.size(16.dp))
                            } else {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(AppLocaleManager.tr("Проверить", "Check"))
                        }

                        Button(
                            onClick = { showMessagesSheet = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(AppLocaleManager.tr("Сообщения", "Messages"))
                        }
                    }
                }
            }

            if (showMessagesSheet) {
                NotificationHistorySheet(onDismissRequest = { showMessagesSheet = false })
            }

            AdaptiveCard(modifier = Modifier.fillMaxWidth(), colors = cardColors, shape = cardShape) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Feedback, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(AppLocaleManager.tr("Обратная связь", "Feedback"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    Text(
                        AppLocaleManager.tr("Напишите сообщение или отзыв разработчикам:", "Write a message or feedback to developers:"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    AdaptiveTextField(
                        value = feedbackInputText,
                        onValueChange = { if (it.length <= 2000) onFeedbackInputChange(it) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .bringIntoViewRequester(feedbackBringIntoViewRequester)
                            .onFocusEvent { focusState ->
                                if (focusState.isFocused) {
                                    coroutineScope.launch {
                                        feedbackBringIntoViewRequester.bringIntoView()
                                    }
                                }
                            },
                        label = { Text(AppLocaleManager.tr("Сообщение (до 2000 символов)", "Message (up to 2000 chars)")) },
                        shape = RoundedCornerShape(12.dp)
                    )

                    Button(
                        onClick = {
                            viewModel.sendFeedback(context, feedbackInputText)
                            onFeedbackInputChange("")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !uiState.isSendingFeedback && feedbackInputText.isNotBlank(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (uiState.isSendingFeedback) {
                            CookinLoadingIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(AppLocaleManager.tr("Отправка...", "Sending..."))
                        } else {
                            Text(AppLocaleManager.tr("Отправить отзыв", "Send feedback"))
                        }
                    }

                    uiState.feedbackStatusMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (msg.startsWith("❌")) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            AdaptiveCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                shape = cardShape
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.School, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = AppLocaleManager.tr("Обучение и гид по интерфейсу", "Tutorial & Interface Walkthrough"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = AppLocaleManager.tr(
                            "Запустить интерактивное знакомство с возможностями приложения",
                            "Launch interactive walkthrough of app features"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            OnboardingManager.resetOnboarding(context)
                            Toast.makeText(
                                context,
                                AppLocaleManager.tr("Обучение включено! Запускаем знакомство...", "Tutorial enabled! Launching walkthrough..."),
                                Toast.LENGTH_SHORT
                            ).show()
                            if (onRestartOnboarding != null) {
                                onRestartOnboarding()
                            } else {
                                onNavigateBack?.invoke()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(AppLocaleManager.tr("Пройти обучение заново", "Restart tutorial"))
                    }
                }
            }

            AdaptiveCard(modifier = Modifier.fillMaxWidth(), colors = cardColors, shape = cardShape) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = AppLocaleManager.tr("Информация о приложении", "App Information"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = AppLocaleManager.tr("Версия приложения", "App Version"),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        val appVersionText = remember(context) {
                            try {
                                val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
                                val vName = formatDisplayVersionName(pInfo.versionName ?: BuildConfig.VERSION_NAME)
                                @Suppress("DEPRECATION")
                                val vCode = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                                    pInfo.longVersionCode
                                } else {
                                    pInfo.versionCode.toLong()
                                }
                                AppLocaleManager.tr("$vName (сборка $vCode)", "$vName (build $vCode)")
                            } catch (_: Exception) {
                                val fallbackName = formatDisplayVersionName(BuildConfig.VERSION_NAME)
                                AppLocaleManager.tr(
                                    "$fallbackName (сборка ${BuildConfig.VERSION_CODE})",
                                    "$fallbackName (build ${BuildConfig.VERSION_CODE})"
                                )
                            }
                        }

                        var showMochiReleaseDialog by rememberSaveable { mutableStateOf(false) }

                        Surface(
                            onClick = { showMochiReleaseDialog = true },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = appVersionText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        if (showMochiReleaseDialog) {
                            com.aetnox.cooking.ui.component.MochiReleaseDialog(
                                onDismiss = { showMochiReleaseDialog = false }
                            )
                        }
                    }

                    AdaptiveDivider()

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = AppLocaleManager.tr(
                                "Правовая информация и лицензии",
                                "Legal & Third-Party Notices"
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = AppLocaleManager.tr(
                                "Офлайн-перевод использует Google ML Kit (языковые пакеты загружаются с серверов Google) и опциональную модель Tencent HY-MT1.5.",
                                "Offline translation uses Google ML Kit (language packs are downloaded from Google servers) and the optional Tencent HY-MT1.5 model."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    val legalLinks = listOf(
                        AppLocaleManager.tr("Политика конфиденциальности", "Privacy Policy") to "https://cooking.aetnox.workers.dev/privacy",
                        AppLocaleManager.tr("Условия использования", "Terms of Service") to "https://cooking.aetnox.workers.dev/terms",
                        AppLocaleManager.tr("Лицензии (MIT, Google ML Kit, HY-MT)", "Licenses & Notices (MIT, ML Kit, HY-MT)") to "https://cooking.aetnox.workers.dev/license"
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        legalLinks.forEach { (label, url) ->
                            Surface(
                                onClick = {
                                    try {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    } catch (_: Exception) {
                                        Toast.makeText(
                                            context,
                                            AppLocaleManager.tr("Не удалось открыть ссылку", "Could not open link"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.Default.Language,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        var showOssDialog by remember { mutableStateOf(false) }
                        OutlinedButton(
                            onClick = { showOssDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(AppLocaleManager.tr("Лицензии открытого ПО (офлайн)", "Open-Source Licenses (Offline)"))
                        }

                        if (showOssDialog) {
                            AlertDialog(
                                onDismissRequest = { showOssDialog = false },
                                title = { Text(AppLocaleManager.tr("Лицензии и уведомления", "Licenses & Notices")) },
                                text = {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 360.dp)
                                            .verticalScroll(androidx.compose.foundation.rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("Cookin Application — MIT License\nCopyright (c) 2026 aetnox", style = MaterialTheme.typography.bodySmall)
                                        Text("llama.cpp — MIT License\nCopyright (c) 2023-2026 The ggml authors", style = MaterialTheme.typography.bodySmall)
                                        Text("Tencent HY-MT1.5 — Tencent HY Community License Agreement\nCopyright © 2025 Tencent. All Rights Reserved.", style = MaterialTheme.typography.bodySmall)
                                        Text("Google ML Kit — Google ML Kit Terms & Translation Usage Guidelines", style = MaterialTheme.typography.bodySmall)
                                        Text("Apache License 2.0 components: AndroidX, Jetpack Compose, Room, Media3 (ExoPlayer), OkHttp, Retrofit, Coil, ZXing, Kotlinx.", style = MaterialTheme.typography.bodySmall)
                                    }
                                },
                                confirmButton = {
                                    TextButton(onClick = { showOssDialog = false }) {
                                        Text(AppLocaleManager.tr("Закрыть", "Close"))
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

/** Выборочная карточка темы: рамка-акцент при выборе, механическое нажатие. */
@Composable
internal fun ThemeCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        label = "optionBorderColor"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (selected) 2.dp else 1.dp,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "optionBorderWidth"
    )
    Column(
        modifier = modifier
            .expressivePress(pressedScale = 0.97f)
            .border(BorderStroke(borderWidth, borderColor), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Text(
            text = title.uppercase(),
            style = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 1.2.sp
            ),
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
