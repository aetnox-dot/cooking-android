package com.aetnox.cooking.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.aetnox.cooking.domain.analytics.AnalyticsLevel
import com.aetnox.cooking.ui.theme.Button
import com.aetnox.cooking.ui.theme.CookinHaptic
import com.aetnox.cooking.ui.theme.CookinLoadingIndicator
import com.aetnox.cooking.ui.theme.Dialog
import com.aetnox.cooking.ui.theme.LocalCookinWindowLayout
import com.aetnox.cooking.ui.theme.NdTokens
import com.aetnox.cooking.ui.theme.cookinCollapseOut
import com.aetnox.cooking.ui.theme.cookinExpandIn
import com.aetnox.cooking.ui.theme.expressivePress
import com.aetnox.cooking.ui.theme.isNothingTheme
import com.aetnox.cooking.ui.util.AppLocaleManager

private const val PRIVACY_POLICY_URL = "https://cooking.aetnox.workers.dev/privacy"

/**
 * Однократный диалог выбора уровня сбора аналитики после первого успешного входа в аккаунт.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyticsConsentDialog(
    initialLevel: AnalyticsLevel = AnalyticsLevel.NONE,
    isSaving: Boolean = false,
    onConfirm: (AnalyticsLevel) -> Unit
) {
    val windowLayout = LocalCookinWindowLayout.current
    val isNothing = isNothingTheme
    val haptic = LocalHapticFeedback.current
    val uriHandler = LocalUriHandler.current
    var selectedLevel by remember(initialLevel) { mutableStateOf(initialLevel) }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        val maxDialogHeight = (windowLayout.heightDp * 0.88f).coerceAtLeast(360.dp)
        Surface(
            shape = RoundedCornerShape(if (isNothing) NdTokens.CardRadius else 28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = if (isNothing) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
            tonalElevation = if (isNothing) 0.dp else 6.dp,
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .widthIn(max = 520.dp)
                .heightIn(max = maxDialogHeight)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PrivacyTip,
                        contentDescription = null,
                        tint = if (isNothing) NdTokens.AccentRed else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = AppLocaleManager.tr(
                            "Приватность и аналитика",
                            "Privacy & Analytics"
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = AppLocaleManager.tr(
                        "Выберите, какими техническими данными вы готовы делиться. Решение привяжется к вашему аккаунту и его можно изменить в любой момент в Настройках.",
                        "Choose which technical data you are comfortable sharing. Your choice is saved to your account and can be changed anytime in Settings."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                AnalyticsLevelSelector(
                    selectedLevel = selectedLevel,
                    enabled = !isSaving,
                    onSelectLevel = { level ->
                        haptic.performHapticFeedback(CookinHaptic.Tap)
                        selectedLevel = level
                    }
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = AppLocaleManager.tr(
                            "Политика конфиденциальности",
                            "Privacy Policy"
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(
                            textDecoration = TextDecoration.Underline
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                runCatching { uriHandler.openUri(PRIVACY_POLICY_URL) }
                            }
                            .padding(vertical = 4.dp, horizontal = 2.dp)
                    )

                    Button(
                        onClick = {
                            haptic.performHapticFeedback(CookinHaptic.Tap)
                            onConfirm(selectedLevel)
                        },
                        enabled = !isSaving,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        if (isSaving) {
                            CookinLoadingIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = AppLocaleManager.tr("Сохранить и продолжить", "Save & Continue"),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Переиспользуемый селектор трёх уровней аналитики (Полный / Базовый / Отключён)
 * с информационным блоком благодарности разработчика для режима Full.
 */
@Composable
fun AnalyticsLevelSelector(
    selectedLevel: AnalyticsLevel,
    enabled: Boolean = true,
    onSelectLevel: (AnalyticsLevel) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AnalyticsLevelOptionCard(
            level = AnalyticsLevel.FULL,
            icon = Icons.Default.Analytics,
            title = AppLocaleManager.tr("Диагностика с привязкой к аккаунту", "Account-linked Diagnostics"),
            subtitle = AppLocaleManager.tr(
                "Отправка диагностических событий и отчётов об ошибках с привязкой к аккаунту. Это очень сильно помогает проекту.",
                "Diagnostic events and error reports linked to your account. This helps the project a lot."
            ),
            badge = AppLocaleManager.tr("Помощь проекту", "Helps Cookin grow"),
            selected = selectedLevel == AnalyticsLevel.FULL,
            enabled = enabled,
            onClick = { onSelectLevel(AnalyticsLevel.FULL) },
            extraContent = {
                AnimatedVisibility(
                    visible = selectedLevel == AnalyticsLevel.FULL,
                    enter = cookinExpandIn(),
                    exit = cookinCollapseOut()
                ) {
                    DeveloperGratitudeNotice(
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }
        )

        AnalyticsLevelOptionCard(
            level = AnalyticsLevel.BASIC,
            icon = Icons.Default.Shield,
            title = AppLocaleManager.tr("Анонимная диагностика", "Anonymous Diagnostics"),
            subtitle = AppLocaleManager.tr(
                "Те же технические данные и ошибки, но анонимно — под случайным псевдонимом, без привязки к аккаунту.",
                "The same technical data and crash reports, sent anonymously under a random alias with no account link."
            ),
            badge = null,
            selected = selectedLevel == AnalyticsLevel.BASIC,
            enabled = enabled,
            onClick = { onSelectLevel(AnalyticsLevel.BASIC) }
        )

        AnalyticsLevelOptionCard(
            level = AnalyticsLevel.NONE,
            icon = Icons.Default.VisibilityOff,
            title = AppLocaleManager.tr("Отключено (по умолчанию)", "Disabled (Default)"),
            subtitle = AppLocaleManager.tr(
                "Сервер знает только базовую информацию, необходимую для безопасности и работы аккаунта. Диагностика не отправляется.",
                "The server only keeps essential info needed for account security and operation. No diagnostics are sent."
            ),
            badge = null,
            selected = selectedLevel == AnalyticsLevel.NONE,
            enabled = enabled,
            onClick = { onSelectLevel(AnalyticsLevel.NONE) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnalyticsLevelOptionCard(
    level: AnalyticsLevel,
    icon: ImageVector,
    title: String,
    subtitle: String,
    badge: String?,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    extraContent: (@Composable () -> Unit)? = null
) {
    val isNothing = isNothingTheme
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            if (isNothing && level == AnalyticsLevel.FULL) NdTokens.AccentRed else MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        },
        label = "analyticsBorder_${level.wireValue}"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            if (isNothing) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        label = "analyticsBg_${level.wireValue}"
    )
    val shape = RoundedCornerShape(if (isNothing) 20.dp else 18.dp)

    Surface(
        shape = shape,
        color = bgColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .expressivePress(pressedScale = 0.98f)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        itemVerticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (!badge.isNullOrBlank()) {
                            NDTag(
                                text = badge,
                                accent = selected
                            )
                        }
                    }
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = if (isNothing && level == AnalyticsLevel.FULL) NdTokens.AccentRed else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            extraContent?.invoke()
        }
    }
}

@Composable
fun DeveloperGratitudeNotice(
    modifier: Modifier = Modifier
) {
    val isNothing = isNothingTheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isNothing) {
            NdTokens.AccentRed.copy(alpha = 0.12f)
        } else {
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isNothing) NdTokens.AccentRed.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Favorite,
                contentDescription = null,
                tint = if (isNothing) NdTokens.AccentRed else MaterialTheme.colorScheme.tertiary,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = AppLocaleManager.tr(
                        "Спасибо от разработчика!",
                        "Thank you from the developer!"
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = AppLocaleManager.tr(
                        "Это очень важно для ранних этапов развития приложения, и я был бы очень сильно благодарен вам за выбор этого режима. Огромное спасибо!",
                        "This is really important in the early stages of the app, and I would be deeply grateful if you choose this mode. Thank you so much!"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Мягкое одноразовое напоминание о телеметрии для активных пользователей с отключённым сбором.
 */
@Composable
fun TelemetryNudgeDialog(
    isSaving: Boolean = false,
    onSelectLevel: (AnalyticsLevel) -> Unit,
    onDismiss: () -> Unit
) {
    val isNothing = isNothingTheme
    var picked by remember { mutableStateOf(AnalyticsLevel.BASIC) }

    Dialog(onDismissRequest = { if (!isSaving) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(if (isNothing) NdTokens.CardRadius else 24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = if (isNothing) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = null,
                        tint = if (isNothing) NdTokens.AccentRed else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = AppLocaleManager.tr("Небольшая просьба от автора", "A small request from the author"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = AppLocaleManager.tr(
                        "Вижу, вы уже освоились в Cookin! Разработчику было бы очень приятно, если бы вы включили хотя бы анонимную диагностику, а в идеале — с привязкой к аккаунту. Это сильно помогает развивать приложение.",
                        "Looks like you enjoy using Cookin! It would mean a lot if you enabled at least anonymous diagnostics, or ideally account-linked diagnostics. It really helps improve the app."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                AnalyticsLevelOptionCard(
                    level = AnalyticsLevel.FULL,
                    icon = Icons.Default.Analytics,
                    title = AppLocaleManager.tr("С привязкой к аккаунту", "Account-linked"),
                    subtitle = AppLocaleManager.tr(
                        "Самая полезная помощь в поиске багов и развитии проекта.",
                        "The best way to help catch bugs and grow Cookin."
                    ),
                    badge = AppLocaleManager.tr("Идеально", "Ideal"),
                    selected = picked == AnalyticsLevel.FULL,
                    enabled = !isSaving,
                    onClick = { picked = AnalyticsLevel.FULL }
                )

                AnalyticsLevelOptionCard(
                    level = AnalyticsLevel.BASIC,
                    icon = Icons.Default.Shield,
                    title = AppLocaleManager.tr("Анонимная диагностика", "Anonymous Diagnostics"),
                    subtitle = AppLocaleManager.tr(
                        "Без привязки к аккаунту, только под случайным псевдонимом.",
                        "No account link, random alias only."
                    ),
                    badge = null,
                    selected = picked == AnalyticsLevel.BASIC,
                    enabled = !isSaving,
                    onClick = { picked = AnalyticsLevel.BASIC }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    androidx.compose.material3.TextButton(
                        enabled = !isSaving,
                        onClick = onDismiss
                    ) {
                        Text(
                            text = AppLocaleManager.tr("Не сейчас", "Not now"),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        enabled = !isSaving,
                        shape = CircleShape,
                        onClick = { onSelectLevel(picked) }
                    ) {
                        if (isSaving) {
                            CookinLoadingIndicator(
                                modifier = Modifier.size(16.dp),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = AppLocaleManager.tr("Включить", "Enable"),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}
