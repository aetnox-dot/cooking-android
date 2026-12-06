package com.aetnox.cooking.ui.component

import android.widget.Toast
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SoupKitchen
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aetnox.cooking.data.local.AppFont
import com.aetnox.cooking.data.local.AppSettings
import com.aetnox.cooking.data.local.AppSettingsManager
import com.aetnox.cooking.data.local.AppThemeStyle
import com.aetnox.cooking.data.remote.AppStartupManager
import com.aetnox.cooking.domain.translation.MlKitLanguageManager
import com.aetnox.cooking.ui.theme.AlertDialog
import com.aetnox.cooking.ui.theme.AppTheme
import com.aetnox.cooking.ui.theme.Button
import com.aetnox.cooking.ui.theme.CookinHaptic
import com.aetnox.cooking.ui.theme.CookinLoadingIndicator
import com.aetnox.cooking.ui.theme.CustomThemeManager
import com.aetnox.cooking.ui.theme.FilledTonalButton
import com.aetnox.cooking.ui.theme.NdTokens
import com.aetnox.cooking.ui.theme.OutlinedButton
import com.aetnox.cooking.ui.theme.RollingNumberText
import com.aetnox.cooking.ui.theme.Switch
import com.aetnox.cooking.ui.theme.TextButton
import com.aetnox.cooking.ui.theme.ThemeManager
import com.aetnox.cooking.ui.theme.expressivePress
import com.aetnox.cooking.ui.theme.isNothingTheme
import com.aetnox.cooking.ui.util.AppLanguage
import com.aetnox.cooking.ui.util.AppLocaleManager
import com.aetnox.cooking.ui.util.FormatUtils
import com.aetnox.cooking.ui.viewmodel.BackupUiState
import com.aetnox.cooking.ui.viewmodel.BackupViewModel
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import kotlinx.coroutines.launch

// ─── Шаг 1: Язык и перевод ──────────────────────────────────────────────────

@Composable
internal fun OnboardingLanguageStep(
    appSettings: AppSettings,
    downloadedModels: List<TranslateRemoteModel>,
    downloadingLangCode: String?,
    statusMessage: String?,
    onDownloadPack: (String) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val currentAppLang = AppLocaleManager.currentLanguage.value
    var showAllLanguagesDialog by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val selectedReadingLang = appSettings.readingLanguage.ifBlank { "system" }
    val effectivePackLang = if (selectedReadingLang == "system") currentAppLang.code else selectedReadingLang
    val isPackDownloaded = remember(effectivePackLang, downloadedModels) {
        effectivePackLang == TranslateLanguage.ENGLISH ||
            downloadedModels.any { it.language == effectivePackLang }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Крупные тактильные плитки выбора языка интерфейса
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AppLanguage.entries.forEach { lang ->
                val selected = currentAppLang == lang
                val borderColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    label = "onboardingLangBorder"
                )
                val bgColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerLow,
                    label = "onboardingLangBg"
                )

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = bgColor,
                    border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
                    modifier = Modifier
                        .weight(1f)
                        .expressivePress(0.95f)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable {
                            haptic.performHapticFeedback(CookinHaptic.Tap)
                            AppLocaleManager.setLanguage(context, lang)
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = lang.code.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            if (selected) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = lang.label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Компактная карточка офлайн-перевода рецептов
        AdaptiveCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Default.Translate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                        Column {
                            Text(
                                text = AppLocaleManager.tr("Перевод рецептов", "Recipe Translation"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = MlKitLanguageManager.getLanguageDisplayName(selectedReadingLang, AppLocaleManager.isEnglish),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    FilledTonalButton(
                        onClick = { showAllLanguagesDialog = true },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = AppLocaleManager.tr("Изменить", "Change"),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                AdaptiveDivider()

                val packDisplay = MlKitLanguageManager.getLanguageDisplayName(effectivePackLang, AppLocaleManager.isEnglish)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = AppLocaleManager.tr("Офлайн-пакет: $packDisplay", "Offline pack: $packDisplay"),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = when {
                                effectivePackLang == TranslateLanguage.ENGLISH ->
                                    AppLocaleManager.tr("Встроен в систему", "Built-in base language")
                                isPackDownloaded ->
                                    AppLocaleManager.tr("Скачан • перевод работает без интернета", "Downloaded • works offline")
                                downloadingLangCode == effectivePackLang ->
                                    AppLocaleManager.tr("Загружается в фоне...", "Downloading in background...")
                                else ->
                                    AppLocaleManager.tr("Опционально (~30 МБ) для облака", "Optional (~30 MB) for cloud recipes")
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
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                if (downloadingLangCode == effectivePackLang) {
                                    CookinLoadingIndicator(modifier = Modifier.size(16.dp))
                                } else {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = AppLocaleManager.tr("Скачать", "Download"),
                                        style = MaterialTheme.typography.labelSmall
                                    )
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
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(AppLocaleManager.tr("Поиск языка...", "Search language...")) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (searchQuery.isBlank()) {
                            item {
                                LanguagePickerRow(
                                    label = MlKitLanguageManager.getLanguageDisplayName("system", AppLocaleManager.isEnglish),
                                    selected = selectedReadingLang == "system",
                                    onClick = {
                                        scope.launch { AppSettingsManager.setReadingLanguage(context, "system") }
                                        showAllLanguagesDialog = false
                                        searchQuery = ""
                                    }
                                )
                            }
                        }
                        items(filtered, key = { it }) { code ->
                            LanguagePickerRow(
                                label = MlKitLanguageManager.getLanguageDisplayName(code, AppLocaleManager.isEnglish),
                                selected = selectedReadingLang == code,
                                onClick = {
                                    scope.launch { AppSettingsManager.setReadingLanguage(context, code) }
                                    showAllLanguagesDialog = false
                                    searchQuery = ""
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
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

@Composable
private fun LanguagePickerRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            if (selected) {
                Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

// ─── Шаг 2: Стиль, палитры и шрифт ───────────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OnboardingStyleStep(
    appSettings: AppSettings
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val activeTheme = ThemeManager.currentTheme.value
    val activeStyle = ThemeManager.currentStyle.value
    val activeFont = appSettings.appFont

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Живое превью карточки в выбранной палитре и шрифте
        OnboardingLiveRecipePreview(useCustomRecipeFont = appSettings.useCustomRecipeFont)

        // Два базовых стиля: Material 3 и Nothing OS
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StylePillCard(
                title = "Material 3",
                subtitle = AppLocaleManager.tr("Мягкий Expressive", "Soft Expressive"),
                selected = activeStyle == AppThemeStyle.MATERIAL3,
                onClick = { ThemeManager.setThemeStyle(context, AppThemeStyle.MATERIAL3) },
                modifier = Modifier.weight(1f)
            )
            StylePillCard(
                title = "Nothing Style",
                subtitle = AppLocaleManager.tr("Монохром, Dot Matrix", "Monochrome, Dot Matrix"),
                selected = activeStyle == AppThemeStyle.NOTHING,
                onClick = { ThemeManager.setThemeStyle(context, AppThemeStyle.NOTHING) },
                modifier = Modifier.weight(1f)
            )
        }

        // Разделение цветовых палитр на 2.0.0 и 1.0.0
        AdaptiveCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ThemePresetVersionSelector(
                    activeTheme = activeTheme,
                    onSelectTheme = { ThemeManager.setTheme(context, it) }
                )

                if (activeTheme == AppTheme.CUSTOM) {
                    AdaptiveDivider()
                    Text(
                        text = AppLocaleManager.tr("Свои акценты палитры", "Custom Palette Accents"),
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
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CustomThemeManager.presetColors.forEach { color ->
                            val selected = CustomThemeManager.customSecondary.value == color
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
                                    .clickable { CustomThemeManager.setSecondaryColor(context, color) },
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

        // Шрифт приложения
        AdaptiveCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = AppLocaleManager.tr("Шрифт интерфейса", "Interface Font"),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppFont.entries.forEach { font ->
                        AdaptiveFilterPill(
                            selected = activeFont == font,
                            onClick = { scope.launch { AppSettingsManager.setAppFont(context, font) } },
                            label = {
                                Text(
                                    text = AppLocaleManager.tr(font.labelRu, font.labelEn),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = AppLocaleManager.tr("Применять шрифт и внутри рецептов", "Also apply inside recipes"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = appSettings.useCustomRecipeFont,
                        onCheckedChange = { enabled ->
                            scope.launch { AppSettingsManager.setUseCustomRecipeFont(context, enabled) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingLiveRecipePreview(useCustomRecipeFont: Boolean) {
    val isNothing = isNothingTheme
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    Icons.Default.Restaurant,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = AppLocaleManager.tr("Шведские булочки с корицей", "Swedish Cinnamon Buns"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontFamily = if (useCustomRecipeFont) MaterialTheme.typography.titleSmall.fontFamily else FontFamily.Default
                )
                Text(
                    text = AppLocaleManager.tr("45 мин • 8 ингр. • #выпечка", "45 min • 8 ingr. • #bakery"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = CircleShape,
                color = if (isNothing) NdTokens.AccentRed else MaterialTheme.colorScheme.primary
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = if (isNothing) Color.White else MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = AppLocaleManager.tr("Готовить", "Cook"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isNothing) Color.White else MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun StylePillCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        label = "styleBorder"
    )
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .expressivePress(0.95f)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// ─── Шаг 3: Интерактивный обзор возможностей ────────────────────────────────

@Composable
internal fun OnboardingFeaturesStep() {
    var servings by rememberSaveable { mutableIntStateOf(2) }
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Мини-демо живого пересчёта порций
        AdaptiveCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)),
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = AppLocaleManager.tr("Живой пересчёт порций", "Live Portion Scaling"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = AppLocaleManager.tr("Попробуйте прямо сейчас", "Try it right now"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            onClick = {
                                if (servings > 1) {
                                    haptic.performHapticFeedback(CookinHaptic.Tap)
                                    servings--
                                }
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                        RollingNumberText(
                            text = "$servings",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            onClick = {
                                if (servings < 8) {
                                    haptic.performHapticFeedback(CookinHaptic.Tap)
                                    servings++
                                }
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = AppLocaleManager.tr("Мука: ${servings * 100} г", "Flour: ${servings * 100} g"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = AppLocaleManager.tr("Молоко: ${servings * 125} мл", "Milk: ${servings * 125} ml"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        FeatureHighlightCard(
            icon = Icons.Default.SoupKitchen,
            title = AppLocaleManager.tr("Пошаговая готовка и Hands-Free", "Step-by-Step Cook & Hands-Free"),
            subtitle = AppLocaleManager.tr(
                "Мульти-таймеры с догоном, голосовые команды и встроенный конвертер граммов.",
                "Multi-timers with background catch-up, voice control, and unit converter."
            )
        )
        FeatureHighlightCard(
            icon = Icons.Default.AutoAwesome,
            drawableRes = com.aetnox.cooking.R.drawable.ic_mochi_ai,
            title = AppLocaleManager.tr("ИИ-су-шеф и оцифровка рецептов", "AI Sous-Chef & Recipe Digitizer"),
            subtitle = AppLocaleManager.tr(
                "Разбор рецептов из фото и текста, умный подбор меню и автоправки во время готовки.",
                "Scan recipes from text/photos, smart menu planner, and live cooking assistant."
            )
        )
        FeatureHighlightCard(
            icon = Icons.Default.Public,
            title = AppLocaleManager.tr("Облачный хаб и офлайн-перевод", "Cloud Hub & Offline Translation"),
            subtitle = AppLocaleManager.tr(
                "Публикация, доступ по 10-значному коду и локальный перевод на ваш язык.",
                "Share collections via 10-digit code and translate community recipes offline."
            )
        )
        FeatureHighlightCard(
            icon = Icons.Default.ShoppingCart,
            title = AppLocaleManager.tr("Корзина покупок и Google Диск", "Shopping Cart & Google Drive"),
            subtitle = AppLocaleManager.tr(
                "Автосуммирование ингредиентов по отделам, ZIP-архивы и дельта-синхронизация.",
                "Auto-grouped grocery list, ZIP snapshots, and delta sync via Google Drive."
            )
        )
    }
}

@Composable
private fun FeatureHighlightCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    drawableRes: Int? = null
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(38.dp)
            ) {
                if (drawableRes != null) {
                    Box(contentAlignment = Alignment.Center) {
                        MochiAiIcon(size = 24.dp)
                    }
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(9.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ─── Шаг 4: Аккаунт и облако ─────────────────────────────────────────────────

@Composable
internal fun OnboardingAccountStep(
    backupViewModel: BackupViewModel?,
    backupUiState: BackupUiState,
    onContinueWithoutAccount: () -> Unit
) {
    val context = LocalContext.current
    val startupState by AppStartupManager.startupState.collectAsState()

    LaunchedEffect(startupState.googleAuthEnabled, startupState.configFetchFailed) {
        if (!startupState.googleAuthEnabled && startupState.configFetchFailed) {
            AppStartupManager.refreshAppConfig(context)
        }
    }

    val session = backupUiState.userSession
    val googleEmail = session.googleEmail
    val isSignedIn = session.isGoogleAccount && !googleEmail.isNullOrBlank()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isSignedIn) {
            AdaptiveCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(22.dp)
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
                            fontWeight = FontWeight.Bold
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
            FeatureHighlightCard(
                icon = Icons.Default.Backup,
                title = AppLocaleManager.tr("Облачные бэкапы и Google Диск", "Cloud Backups & Google Drive"),
                subtitle = AppLocaleManager.tr(
                    "Синхронизация рецептов и фото в скрытой папке appDataFolder между устройствами.",
                    "Sync recipes and photos across devices in your private Google Drive appDataFolder."
                )
            )
            FeatureHighlightCard(
                icon = Icons.Default.CloudSync,
                title = AppLocaleManager.tr("Облачный хаб и ИИ-квоты", "Cloud Hub & AI Quotas"),
                subtitle = AppLocaleManager.tr(
                    "Делитесь подборками, оценивайте рецепты и храните подписку в безопасности.",
                    "Share collections, rate recipes, and keep your subscription synced safely."
                )
            )

            Spacer(modifier = Modifier.height(2.dp))

            if (startupState.googleAuthEnabled) {
                Button(
                    onClick = {
                        backupViewModel?.signInWithGoogle(
                            context = context,
                            onError = { err -> Toast.makeText(context, err, Toast.LENGTH_LONG).show() }
                        )
                    },
                    enabled = !backupUiState.isGoogleSigningIn && backupViewModel != null,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (backupUiState.isGoogleSigningIn) {
                        CookinLoadingIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(AppLocaleManager.tr("Выполняется вход...", "Signing in..."))
                    } else {
                        Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(AppLocaleManager.tr("Войти через Google", "Sign in with Google"))
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = AppLocaleManager.tr(
                            "Авторизация через Google временно недоступна. Можно продолжить офлайн и войти позже в Настройках.",
                            "Google sign-in is temporarily unavailable. You can continue offline and sign in later in Settings."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            backupUiState.googleSignInMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            TextButton(
                onClick = onContinueWithoutAccount,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(AppLocaleManager.tr("Продолжить без аккаунта", "Continue without account"))
            }
        }
    }
}

// ─── Шаг 5: Готово к работе ──────────────────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OnboardingReadyStep(
    backupUiState: BackupUiState,
    onFinish: () -> Unit,
    onOpenSampleRecipe: () -> Unit
) {
    val activeLang = AppLocaleManager.currentLanguage.value
    val activeTheme = ThemeManager.currentTheme.value
    val session = backupUiState.userSession
    val accountLabel = if (session.isGoogleAccount && !session.googleEmail.isNullOrBlank()) {
        session.googleEmail
    } else {
        AppLocaleManager.tr("Офлайн", "Offline")
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SummaryBadge(label = activeLang.label)
            SummaryBadge(label = activeTheme.label)
            SummaryBadge(label = accountLabel)
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onFinish,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = AppLocaleManager.tr("Открыть книгу рецептов", "Open Cookbook"),
                    fontWeight = FontWeight.Bold
                )
            }
            OutlinedButton(
                onClick = onOpenSampleRecipe,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Restaurant, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(AppLocaleManager.tr("Попробовать демо-рецепт", "Try Sample Recipe"))
            }
        }
    }
}

@Composable
private fun SummaryBadge(label: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}
