package com.aetnox.cooking.ui.component

import androidx.compose.animation.AnimatedVisibility
import com.aetnox.cooking.ui.theme.performCookinHaptic
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import com.aetnox.cooking.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import com.aetnox.cooking.ui.theme.FilledTonalButton
import androidx.compose.material3.Icon
import com.aetnox.cooking.ui.theme.IconButton
import androidx.compose.material3.MaterialTheme
import com.aetnox.cooking.ui.theme.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aetnox.cooking.data.entity.RecipeEntity
import com.aetnox.cooking.ui.theme.StatusArchivedColor
import com.aetnox.cooking.ui.theme.StatusNeedsWorkColor
import com.aetnox.cooking.ui.theme.StatusPlannedColor
import com.aetnox.cooking.ui.theme.StatusVerifiedColor
import com.aetnox.cooking.ui.theme.isNothingTheme
import com.aetnox.cooking.ui.theme.NdTokens
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.outlined.Warning
import com.aetnox.cooking.ui.util.AppLocaleManager
import java.util.Locale
import com.aetnox.cooking.ui.theme.cookinTogglePop

enum class ViewMode {
    LIST, GRID
}

@Composable
fun RecipeStatusChip(
    status: String,
    modifier: Modifier = Modifier
) {
    if (isNothingTheme) {
        val (borderColor, textColor, chipIcon) = when (status) {
            RecipeEntity.STATUS_VERIFIED -> Triple(MaterialTheme.colorScheme.onSurface, MaterialTheme.colorScheme.onSurface, Icons.Default.Check)
            RecipeEntity.STATUS_PLANNED -> Triple(MaterialTheme.colorScheme.outlineVariant, MaterialTheme.colorScheme.onSurfaceVariant, null)
            RecipeEntity.STATUS_NEEDS_WORK -> Triple(NdTokens.AccentRed, NdTokens.AccentRed, Icons.Outlined.Warning)
            RecipeEntity.STATUS_ARCHIVED -> Triple(MaterialTheme.colorScheme.outlineVariant, MaterialTheme.colorScheme.outline, null)
            else -> Triple(MaterialTheme.colorScheme.outlineVariant, MaterialTheme.colorScheme.onSurfaceVariant, null)
        }
        val label = when (status) {
            RecipeEntity.STATUS_PLANNED -> AppLocaleManager.tr("В планах", "Planned")
            RecipeEntity.STATUS_VERIFIED -> AppLocaleManager.tr("Проверено", "Verified")
            RecipeEntity.STATUS_NEEDS_WORK -> AppLocaleManager.tr("Над ошибками", "Needs work")
            RecipeEntity.STATUS_ARCHIVED -> AppLocaleManager.tr("Архив", "Archive")
            else -> status
        }
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(6.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (chipIcon != null) {
                    Icon(
                        imageVector = chipIcon,
                        contentDescription = null,
                        tint = textColor,
                        modifier = Modifier.size(10.dp)
                    )
                }
                Text(
                    text = label.uppercase(),
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    ),
                    color = textColor
                )
            }
        }
    } else {
        val (color, icon, text) = when (status) {
            RecipeEntity.STATUS_PLANNED -> Triple(StatusPlannedColor, Icons.Default.HourglassTop, AppLocaleManager.tr("В планах", "Planned"))
            RecipeEntity.STATUS_VERIFIED -> Triple(StatusVerifiedColor, Icons.Default.CheckCircle, AppLocaleManager.tr("Проверено", "Verified"))
            RecipeEntity.STATUS_NEEDS_WORK -> Triple(StatusNeedsWorkColor, Icons.Default.Build, AppLocaleManager.tr("Над ошибками", "Needs work"))
            RecipeEntity.STATUS_ARCHIVED -> Triple(StatusArchivedColor, Icons.Default.Archive, AppLocaleManager.tr("Архив", "Archive"))
            else -> Triple(MaterialTheme.colorScheme.primary, Icons.Default.CheckCircle, status)
        }

        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(10.dp),
            color = color.copy(alpha = 0.15f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelSmall,
                    color = color,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun TimeAndCountBadge(
    totalMinutes: Int,
    ingredientsCount: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (totalMinutes > 0) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
            ) {
                Text(
                    text = "$totalMinutes ${AppLocaleManager.tr("мин", "min")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        if (ingredientsCount > 0) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)
            ) {
                Text(
                    text = "$ingredientsCount ${AppLocaleManager.tr("ингред.", "ingred.")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
fun StarRatingBar(
    rating: Int,
    modifier: Modifier = Modifier,
    onRatingChanged: ((Int) -> Unit)? = null,
    starSize: Int = 20
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        (1..5).forEach { starIndex ->
            val isSelected = starIndex <= rating
            IconButton(
                onClick = { onRatingChanged?.invoke(if (rating == starIndex) 0 else starIndex) },
                enabled = onRatingChanged != null,
                modifier = Modifier.size((starSize + 8).dp)
            ) {
                Icon(
                    imageVector = if (isSelected) Icons.Default.Star else Icons.Outlined.Star,
                    contentDescription = "$starIndex ${AppLocaleManager.tr("звезд", "stars")}",
                    tint = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.size(starSize.dp).cookinTogglePop(isSelected)
                )
            }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpandableSectionCard(
    title: String,
    icon: ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    content: @Composable () -> Unit
) {
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        haptics.performCookinHaptic(com.aetnox.cooking.ui.theme.CookinHaptic.Tap)
                        onToggle()
                    },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                val arrowRotation by androidx.compose.animation.core.animateFloatAsState(
                    targetValue = if (expanded) 180f else 0f,
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    label = "sectionArrow"
                )
                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.graphicsLayer { rotationZ = arrowRotation }
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = com.aetnox.cooking.ui.theme.cookinExpandIn(),
                exit = com.aetnox.cooking.ui.theme.cookinCollapseOut()
            ) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    content()
                }
            }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ViewModeToggle(
    currentMode: ViewMode,
    onModeSelected: (ViewMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
    val listBg by androidx.compose.animation.animateColorAsState(
        targetValue = if (currentMode == ViewMode.LIST) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        animationSpec = colorSpec,
        label = "viewModeListBg"
    )
    val gridBg by androidx.compose.animation.animateColorAsState(
        targetValue = if (currentMode == ViewMode.GRID) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        animationSpec = colorSpec,
        label = "viewModeGridBg"
    )
    val listTint by androidx.compose.animation.animateColorAsState(
        targetValue = if (currentMode == ViewMode.LIST) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = colorSpec,
        label = "viewModeListTint"
    )
    val gridTint by androidx.compose.animation.animateColorAsState(
        targetValue = if (currentMode == ViewMode.GRID) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = colorSpec,
        label = "viewModeGridTint"
    )
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(modifier = Modifier.padding(2.dp)) {
            IconButton(
                onClick = { onModeSelected(ViewMode.LIST) },
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(listBg)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ViewList,
                    contentDescription = AppLocaleManager.tr("Список", "List"),
                    tint = listTint,
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(
                onClick = { onModeSelected(ViewMode.GRID) },
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(gridBg)
            ) {
                Icon(
                    imageVector = Icons.Default.GridView,
                    contentDescription = AppLocaleManager.tr("Сетка", "Grid"),
                    tint = gridTint,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Круглая кнопка-переключатель (Избранное, Корзина) с плавным цветом,
 * сжатием всего круга (без double-scale) и адаптацией под Nothing OS.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CookinCircleToggleIcon(
    active: Boolean,
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    iconSize: Dp = 18.dp,
    activeContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    activeContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    inactiveContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    inactiveContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    activeBorderColor: Color = if (isNothingTheme) NdTokens.AccentRed else Color.Transparent
) {
    val nothing = isNothingTheme
    val colorSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
    val bg by androidx.compose.animation.animateColorAsState(
        targetValue = if (active) activeContainerColor else inactiveContainerColor,
        animationSpec = colorSpec,
        label = "toggleCircleBg"
    )
    val fg by androidx.compose.animation.animateColorAsState(
        targetValue = if (active) activeContentColor else inactiveContentColor,
        animationSpec = colorSpec,
        label = "toggleCircleFg"
    )
    val borderCol by androidx.compose.animation.animateColorAsState(
        targetValue = if (active) activeBorderColor else MaterialTheme.colorScheme.outlineVariant,
        animationSpec = colorSpec,
        label = "toggleCircleBorder"
    )

    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val source = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val press = com.aetnox.cooking.ui.theme.rememberExpressivePress(
        interactionSource = source,
        enabled = true,
        baseShape = CircleShape,
        pressedCornerRadius = (size * 0.28f).coerceAtLeast(8.dp),
        pressedScale = 0.90f
    )

    Surface(
        shape = press.shape,
        color = bg,
        border = if (nothing) BorderStroke(1.dp, borderCol) else null,
        shadowElevation = 0.dp,
        modifier = modifier
            .size(size)
            .then(press.modifier)
            .clip(press.shape)
            .clickable(
                interactionSource = source,
                indication = if (nothing) null else androidx.compose.foundation.LocalIndication.current,
                onClick = {
                    haptics.performCookinHaptic(
                        if (active) com.aetnox.cooking.ui.theme.CookinHaptic.ToggleOff
                        else com.aetnox.cooking.ui.theme.CookinHaptic.ToggleOn
                    )
                    onClick()
                }
            )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = fg,
                modifier = Modifier
                    .size(iconSize)
                    .cookinTogglePop(active, peak = 1.22f)
            )
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StepTimerCard(
    secondsRemaining: Int,
    isRunning: Boolean,
    isFinished: Boolean,
    onStartPause: () -> Unit,
    onReset: () -> Unit,
    onAddSeconds: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val nothing = isNothingTheme
    val hrs = secondsRemaining / 3600
    val mins = (secondsRemaining % 3600) / 60
    val secs = secondsRemaining % 60
    val timeFormatted = if (hrs > 0) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.getDefault(), "%02d:%02d", mins, secs)
    }

    val colorSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val targetBg = when {
        nothing && isFinished -> NdTokens.AccentRed.copy(alpha = 0.16f)
        nothing -> MaterialTheme.colorScheme.surfaceContainerLow
        isFinished -> MaterialTheme.colorScheme.errorContainer
        isRunning -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val targetText = when {
        nothing && (isFinished || isRunning) -> NdTokens.AccentRed
        nothing -> MaterialTheme.colorScheme.onSurface
        isFinished -> MaterialTheme.colorScheme.onErrorContainer
        isRunning -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val targetBorder = when {
        isFinished || isRunning -> NdTokens.AccentRed
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    val cardBg by androidx.compose.animation.animateColorAsState(targetBg, animationSpec = colorSpec, label = "timerBg")
    val textColor by androidx.compose.animation.animateColorAsState(targetText, animationSpec = colorSpec, label = "timerText")
    val borderColor by androidx.compose.animation.animateColorAsState(targetBorder, animationSpec = colorSpec, label = "timerBorder")

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(if (nothing) NdTokens.InnerRadius else 16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = if (nothing) BorderStroke(1.dp, borderColor) else null,
        elevation = if (nothing) CardDefaults.cardElevation(0.dp, 0.dp, 0.dp, 0.dp) else CardDefaults.cardElevation()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isFinished) AppLocaleManager.tr("ТАЙМЕР ЗАВЕРШЁН!", "TIMER COMPLETED!") else if (isRunning) AppLocaleManager.tr("ИДЁТ ОТСЧЁТ...", "COUNTING DOWN...") else AppLocaleManager.tr("ТАЙМЕР", "TIMER"),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedButton(
                        onClick = { onAddSeconds(60) },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(AppLocaleManager.tr("+1 мин", "+1 min"), style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = { onAddSeconds(300) },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(AppLocaleManager.tr("+5 мин", "+5 min"), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = timeFormatted,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.ExtraBold,
                color = if (nothing && !isFinished && !isRunning) MaterialTheme.colorScheme.onSurface else textColor
            )

            AnimatedVisibility(
                visible = isRunning && !isFinished,
                enter = com.aetnox.cooking.ui.theme.cookinExpandIn(),
                exit = com.aetnox.cooking.ui.theme.cookinCollapseOut()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(modifier = Modifier.height(10.dp))
                    com.aetnox.cooking.ui.theme.CookinWavyLinearProgress(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isFinished) {
                    Button(
                        onClick = onReset,
                        shape = if (nothing) CircleShape else RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (nothing) NdTokens.AccentRed else MaterialTheme.colorScheme.error
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(AppLocaleManager.tr("Готово (Сбросить)", "Done (Reset)"), fontWeight = FontWeight.Bold)
                    }
                } else {
                    FilledTonalButton(
                        onClick = onStartPause,
                        shape = if (nothing) CircleShape else RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isRunning) AppLocaleManager.tr("Пауза", "Pause") else AppLocaleManager.tr("Старт", "Start"))
                    }

                    IconButton(
                        onClick = onReset,
                        modifier = Modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = AppLocaleManager.tr("Сброс", "Reset")
                        )
                    }
                }
            }
        }
    }
}
