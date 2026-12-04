package com.aetnox.cooking.ui.component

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aetnox.cooking.ui.theme.AppTheme
import com.aetnox.cooking.ui.theme.ThemeVersionGroup
import com.aetnox.cooking.ui.theme.themePreviewSwatches
import com.aetnox.cooking.ui.util.AppLocaleManager

/**
 * Удобный переключатель цветовых палитр с разделением на линейки 2.0.0 (новые) и 1.0.0 (классические).
 * Базовые стили (Nothing OS и Material 3) остаются отдельными карточками выше.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemePresetVersionSelector(
    activeTheme: AppTheme,
    onSelectTheme: (AppTheme) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedGroup by rememberSaveable {
        mutableStateOf(
            if (activeTheme.versionGroup == ThemeVersionGroup.V1_0_0) {
                ThemeVersionGroup.V1_0_0
            } else {
                ThemeVersionGroup.V2_0_0
            }
        )
    }

    LaunchedEffect(activeTheme) {
        if (activeTheme.versionGroup == ThemeVersionGroup.V1_0_0 ||
            activeTheme.versionGroup == ThemeVersionGroup.V2_0_0
        ) {
            selectedGroup = activeTheme.versionGroup
        }
    }

    val v2Themes = remember { AppTheme.byVersionGroup(ThemeVersionGroup.V2_0_0) }
    val v1Themes = remember { AppTheme.byVersionGroup(ThemeVersionGroup.V1_0_0) }
    val visibleThemes = if (selectedGroup == ThemeVersionGroup.V2_0_0) v2Themes else v1Themes

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = AppLocaleManager.tr("Цветовые палитры", "Color Palettes"),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VersionTabPill(
                        label = AppLocaleManager.tr("2.0.0 • Новые", "2.0.0 • New"),
                        selected = selectedGroup == ThemeVersionGroup.V2_0_0,
                        onClick = { selectedGroup = ThemeVersionGroup.V2_0_0 }
                    )
                    VersionTabPill(
                        label = AppLocaleManager.tr("1.0.0 • Старые", "1.0.0 • Legacy"),
                        selected = selectedGroup == ThemeVersionGroup.V1_0_0,
                        onClick = { selectedGroup = ThemeVersionGroup.V1_0_0 }
                    )
                }
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            visibleThemes.forEach { theme ->
                val swatches = remember(theme) { themePreviewSwatches(theme) }
                AdaptiveFilterPill(
                    selected = activeTheme == theme,
                    onClick = { onSelectTheme(theme) },
                    leadingIcon = {
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            swatches.take(3).forEach { swatchColor ->
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = 0.5.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                                            shape = CircleShape
                                        )
                                )
                            }
                        }
                    },
                    label = {
                        Text(
                            text = theme.label,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                )
            }
        }

        if (activeTheme in visibleThemes) {
            Text(
                text = activeTheme.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun VersionTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
        label = "versionTabBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "versionTabFg"
    )

    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1
        )
    }
}
