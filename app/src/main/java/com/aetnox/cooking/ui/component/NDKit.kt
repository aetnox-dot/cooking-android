package com.aetnox.cooking.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aetnox.cooking.ui.util.mechanicalClickable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.clickable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import com.aetnox.cooking.ui.theme.AppTheme
import com.aetnox.cooking.ui.theme.NdTokens
import com.aetnox.cooking.ui.theme.ThemeManager
import com.aetnox.cooking.ui.theme.isNothingTheme
import com.aetnox.cooking.ui.theme.CookinHaptic
import com.aetnox.cooking.ui.theme.performCookinHaptic
import com.aetnox.cooking.ui.theme.expressivePress
import kotlin.math.abs
import kotlin.math.roundToInt
import com.aetnox.cooking.ui.theme.rememberExpressivePress
import com.aetnox.cooking.ui.theme.cookinTogglePop

/**
 * NDKit — дизайн-слой «Dot-Matrix Kitchen OS».
 * Характер: чёрные поверхности, 1dp рамки, пунктирные разделители,
 * dot-matrix заголовки ALL CAPS, mono-метки, красный акцент только на живых действиях.
 * Тени запрещены. Все нажатия — механические (scale 0.97 + хаптика).
 */

// --- Текстовые стили ---

/** Dot-matrix заголовок секции: ALL CAPS mono с трекингом. */
private val NDSectionStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Bold,
    fontSize = 12.sp,
    letterSpacing = 1.6.sp
)

/** Метка-капс: мелкий mono caps. */
private val NDLabelStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.SemiBold,
    fontSize = 10.sp,
    letterSpacing = 1.1.sp
)

// --- Пунктирная линия (signature Nothing) ---

@Composable
fun NDDottedLine(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.outlineVariant,
    strokeWidth: Float = 2f,
    dash: Float = 3f,
    gap: Float = 5f
) {
    Canvas(modifier = modifier.fillMaxWidth().height(1.dp)) {
        val y = size.height / 2
        drawLine(
            color = color.copy(alpha = 0.8f),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = strokeWidth,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, gap))
        )
    }
}

/** Заголовок секции: текст caps + пунктирная линия-лидер до края. */
@Composable
fun NDSectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
    fillWidth: Boolean = true
) {
    Row(
        modifier = if (fillWidth) modifier.fillMaxWidth() else modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title.uppercase(),
            style = NDSectionStyle,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.width(10.dp))
        NDDottedLine(modifier = Modifier.weight(1f))
        if (trailing != null) {
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = trailing.uppercase(),
                style = NDLabelStyle,
                color = NdTokens.AccentRed
            )
        }
    }
}

// --- Карточка ---

/** Базовая ND-карточка: 1dp рамка, радиус 20dp, без теней, механическое нажатие. */
@Composable
fun NDCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    backgroundColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    cornerRadius: Dp = 20.dp,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit
) {
    val effectiveContentColor = if (contentColor != Color.Unspecified) contentColor else MaterialTheme.colorScheme.onSurface

    // Nothing-тема без ripple: отклик — рамка ярче и фон чуть светлее при нажатии (механично, без теней).
    val nothing = isNothingTheme
    val resolvedInteraction = if (onClick != null) (interactionSource ?: remember { MutableInteractionSource() }) else null
    val animBg: Color
    val animBorder: Color
    if (nothing && resolvedInteraction != null) {
        val pressed by resolvedInteraction.collectIsPressedAsState()
        animBg = androidx.compose.animation.animateColorAsState(
            targetValue = if (pressed) androidx.compose.ui.graphics.lerp(backgroundColor, effectiveContentColor, 0.06f) else backgroundColor,
            animationSpec = androidx.compose.animation.core.tween(durationMillis = 120),
            label = "ndCardPressBg"
        ).value
        animBorder = androidx.compose.animation.animateColorAsState(
            targetValue = if (pressed) androidx.compose.ui.graphics.lerp(borderColor, effectiveContentColor, 0.45f) else borderColor,
            animationSpec = androidx.compose.animation.core.tween(durationMillis = 120),
            label = "ndCardPressBorder"
        ).value
    } else {
        animBg = backgroundColor
        animBorder = borderColor
    }

    val cardShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val shaped = modifier
        .background(animBg, cardShape)
        .border(BorderStroke(1.dp, animBorder.copy(alpha = 0.9f)), cardShape)

    val haptic = LocalHapticFeedback.current
    CompositionLocalProvider(LocalContentColor provides effectiveContentColor) {
        if (onClick != null && resolvedInteraction != null) {
            Box(
                modifier = shaped
                    .clip(cardShape)
                    // Сжатие карточки даёт ТОЛЬКО AdaptiveCard снаружи по этому же interactionSource
                    // (без двойного scale и без «проминания» при скролле).
                    .clickable(
                        interactionSource = resolvedInteraction,
                        indication = if (nothing) null else androidx.compose.foundation.LocalIndication.current,
                        onClick = {
                            haptic.performCookinHaptic(CookinHaptic.Tap)
                            onClick()
                        }
                    )
            ) { content() }
        } else {
            Box(modifier = shaped) { content() }
        }
    }
}

// Капсулы и кнопки

/** Капсульный тег: mono caps в 1dp рамке. */
@Composable
fun NDTag(
    text: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false
) {
    val accentColor = if (isNothingTheme) NdTokens.AccentRed else MaterialTheme.colorScheme.primary
    val border = if (accent) accentColor else MaterialTheme.colorScheme.outlineVariant
    val content = if (accent) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, border.copy(alpha = 0.9f)),
        modifier = modifier
    ) {
        Text(
            text = text.uppercase(),
            style = NDLabelStyle,
            color = content,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/** Капсульная кнопка. filled = сплошная (акцент), иначе — 1dp рамка. */
@Composable
fun NDPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    drawableRes: Int? = null,
    filled: Boolean = false,
    enabled: Boolean = true,
    small: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    val nothing = isNothingTheme
    val interactionSource = remember { MutableInteractionSource() }
    val press = rememberExpressivePress(
        interactionSource = interactionSource,
        enabled = enabled,
        baseShape = CircleShape,
        pressedCornerRadius = 10.dp,
        pressedScale = 0.92f
    )

    val bg = if (filled) MaterialTheme.colorScheme.primary else Color.Transparent
    val fg = if (filled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val border = if (filled) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.9f))
    val alpha = if (enabled) 1f else 0.38f
    // Nothing-тема без ripple: при нажатии — механичная лёгкая заливка.
    val surfaceColor = if (nothing && !filled && enabled) {
        val pressed by interactionSource.collectIsPressedAsState()
        androidx.compose.animation.animateColorAsState(
            targetValue = if (pressed) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f) else bg,
            animationSpec = androidx.compose.animation.core.tween(durationMillis = 120),
            label = "ndPillPressFill"
        ).value
    } else {
        bg
    }

    Surface(
        shape = press.shape,
        color = surfaceColor,
        border = border,
        modifier = modifier
            .graphicsLayer { this.alpha = alpha }
            .then(press.modifier)
            .clip(press.shape)
            .clickable(
                interactionSource = interactionSource,
                indication = if (isNothingTheme) null else androidx.compose.foundation.LocalIndication.current,
                enabled = enabled,
                onClick = {
                    haptic.performCookinHaptic(CookinHaptic.Tap)
                    onClick()
                }
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = if (small) 12.dp else 18.dp, vertical = if (small) 6.dp else 10.dp)
        ) {
            if (drawableRes != null) {
                Image(
                    painter = painterResource(id = drawableRes),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(if (small) 16.dp else 18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(if (small) 14.dp else 16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text.uppercase(),
                style = if (small) NDLabelStyle else NDSectionStyle,
                color = fg,
                maxLines = 1
            )
        }
    }
}

/** Квадратная иконка-кнопка с 1dp рамкой и механическим нажатием. */
@Composable
fun NDSquareIcon(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    size: Dp = 42.dp,
    cornerRadius: Dp = 12.dp,
    accent: Boolean = false,
    enabled: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    val nothing = isNothingTheme
    val interactionSource = remember { MutableInteractionSource() }
    val baseShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val press = rememberExpressivePress(
        interactionSource = interactionSource,
        enabled = enabled,
        baseShape = baseShape,
        pressedCornerRadius = (cornerRadius * 0.55f).coerceAtLeast(6.dp),
        pressedScale = 0.92f
    )

    val accentColor = if (nothing) NdTokens.AccentRed else MaterialTheme.colorScheme.primary
    val effectiveTint = if (accent) accentColor else tint
    val alpha = if (enabled) 1f else 0.38f
    // Nothing-тема без ripple: при нажатии — механичная лёгкая заливка.
    val surfaceColor = if (nothing && enabled) {
        val pressed by interactionSource.collectIsPressedAsState()
        androidx.compose.animation.animateColorAsState(
            targetValue = if (pressed) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f) else Color.Transparent,
            animationSpec = androidx.compose.animation.core.tween(durationMillis = 120),
            label = "ndSquarePressFill"
        ).value
    } else {
        Color.Transparent
    }

    Surface(
        shape = press.shape,
        color = surfaceColor,
        border = BorderStroke(1.dp, (if (accent) accentColor else MaterialTheme.colorScheme.outlineVariant).copy(alpha = alpha)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .graphicsLayer { this.alpha = alpha }
            .then(press.modifier)
            .clip(press.shape)
            .clickable(
                interactionSource = interactionSource,
                indication = if (isNothingTheme) null else androidx.compose.foundation.LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    haptic.performCookinHaptic(CookinHaptic.Tap)
                    onClick()
                }
            )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = effectiveTint,
                modifier = Modifier.size(size / 2)
            )
        }
    }
}

// --- Статистика с точечным лидером ---

/** Строка «метка ......... значение» — телеметрия в стиле тех-паспорта. */
@Composable
fun NDStatRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueAccent: Boolean = false
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = NDLabelStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Spacer(modifier = Modifier.width(8.dp))
        NDDottedLine(modifier = Modifier.weight(1f), dash = 2f, gap = 4f)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 0.6.sp
            ),
            color = if (valueAccent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

// --- Квадратный чекбокс ---

@Composable
fun NDCheckbox(
    checked: Boolean,
    onCheckedChange: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .semantics {
                role = Role.Checkbox
                toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
            }
            .mechanicalClickable(hapticType = null) {
                haptic.performCookinHaptic(if (checked) CookinHaptic.ToggleOff else CookinHaptic.ToggleOn)
                onCheckedChange()
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .border(
                    BorderStroke(1.dp, if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                    RoundedCornerShape(6.dp)
                )
                .background(
                    if (checked) MaterialTheme.colorScheme.primary else Color.Transparent,
                    RoundedCornerShape(6.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = checked,
                enter = androidx.compose.animation.scaleIn(
                    animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.45f, stiffness = 700f),
                    initialScale = 0.2f
                ) + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(90)),
                exit = androidx.compose.animation.scaleOut(
                    animationSpec = androidx.compose.animation.core.tween(90),
                    targetScale = 0.4f
                ) + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(90))
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

// --- Счётчик шагов dot-matrix ---

/** «Шаг 02 / 05» в духе дисплея духового шкафа. */
@Composable
fun NDStepCounter(
    current: Int,
    total: Int,
    label: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom
    ) {
        com.aetnox.cooking.ui.theme.RollingNumberText(
            text = "%02d".format(current),
            style = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                letterSpacing = 2.sp
            ),
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = " / %02d".format(total),
            style = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                letterSpacing = 1.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 3.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label.uppercase(),
            style = NDLabelStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp)
        )
    }
}

// --- Нижняя навигация ---

data class NDNavItem(
    val icon: ImageVector,
    val label: String,
    val testTag: String = "",
    val drawableRes: Int? = null
)

/**
 * Единая капсульная нижняя панель (в духе Metrolist): цельная плавающая «пилюля»,
 * а выделение — один движущийся индикатор с эффектом инерции: пролетает чуть дальше
 * цели по ходу движения и мягко доседает обратно, слегка растягиваясь на ходу.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CookinBottomNav(
    items: List<NDNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val isNothing = isNothingTheme
    val textMeasurer = androidx.compose.ui.text.rememberTextMeasurer()
    val motionScheme = MaterialTheme.motionScheme
    val navWidthSpec = motionScheme.fastSpatialSpec<Dp>()
    val navSlideSpec = motionScheme.defaultSpatialSpec<Float>()
    val navColorSpec = motionScheme.fastEffectsSpec<Color>()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .wrapContentWidth(Alignment.CenterHorizontally)
            .widthIn(max = 560.dp)
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 14.dp, top = 4.dp)
    ) {
        val segmentWidth = maxWidth / items.size
        val segmentWidthPx = with(density) { segmentWidth.toPx() }

        val baseTextStyle = if (isNothing) {
            NDLabelStyle.copy(fontWeight = FontWeight.Bold)
        } else {
            MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
        }

        val itemIndicatorWidths = remember(items, isNothing, segmentWidth) {
            items.map { item ->
                val labelText = if (isNothing) item.label.uppercase() else item.label
                val measuredWidth = textMeasurer.measure(text = labelText, style = baseTextStyle).size.width
                val measuredWidthDp = with(density) { measuredWidth.toDp() }
                val maxIndicatorWidth = (segmentWidth - 4.dp).coerceAtLeast(0.dp)
                (measuredWidthDp + 28.dp).coerceIn(minOf(48.dp, maxIndicatorWidth), maxIndicatorWidth)
            }
        }

        val targetIndicatorWidth = itemIndicatorWidths.getOrElse(selectedIndex) { segmentWidth * 0.85f }
        val indicatorWidthAnim by animateDpAsState(
            targetValue = targetIndicatorWidth,
            animationSpec = navWidthSpec,
            label = "cookinNavWidth"
        )

        fun offsetFor(index: Int): Float {
            val targetW = with(density) { (itemIndicatorWidths.getOrElse(index) { segmentWidth * 0.85f }).toPx() }
            return index * segmentWidthPx + (segmentWidthPx - targetW) / 2f
        }

        // Упругий M3E перелёт индикатора (defaultSpatialSpec: лёгкий живой перелёт, быстрая посадка)
        val indicatorX = remember { Animatable(offsetFor(selectedIndex)) }
        LaunchedEffect(selectedIndex, segmentWidthPx) {
            indicatorX.animateTo(
                targetValue = offsetFor(selectedIndex),
                animationSpec = navSlideSpec
            )
        }

        // Плавающая капсульная панель-контейнер (в Nothing тени строго 0dp)
        Surface(
            shape = CircleShape,
            color = if (isNothing) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isNothing) 0.9f else 0.6f)),
            shadowElevation = if (isNothing) 0.dp else 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
        ) {}

        // Движущийся индикатор выделения (обводка вокруг пункта, подстраивается под текст)
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset { IntOffset(indicatorX.value.roundToInt(), 0) }
                .layout { measurable, constraints ->
                    val w = indicatorWidthAnim.roundToPx()
                    val h = 44.dp.roundToPx()
                    val p = measurable.measure(androidx.compose.ui.unit.Constraints.fixed(w, h))
                    layout(w, h) { p.place(0, 0) }
                }
                .clip(CircleShape)
                .background(
                    if (isNothing) NdTokens.AccentRed.copy(alpha = 0.18f)
                    else MaterialTheme.colorScheme.primaryContainer
                )
                .border(
                    BorderStroke(
                        1.dp,
                        if (isNothing) NdTokens.AccentRed.copy(alpha = 0.65f)
                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.40f)
                    ),
                    CircleShape
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
        ) {
            items.forEachIndexed { index, item ->
                val active = index == selectedIndex
                val interactionSource = remember { MutableInteractionSource() }
                val pressProgress = com.aetnox.cooking.ui.theme.rememberPressProgress(interactionSource, enabled = true)
                val activeScale by animateFloatAsState(
                    targetValue = if (active) 1f else 0.96f,
                    animationSpec = motionScheme.fastSpatialSpec(),
                    label = "cookinNavActive"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (active) {
                        if (isNothing) NdTokens.AccentRed else MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = navColorSpec,
                    label = "cookinNavColor"
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 64.dp)
                        .then(if (item.testTag.isNotBlank()) Modifier.testTag(item.testTag) else Modifier)
                        .semantics { selected = active }
                        .graphicsLayer {
                            val pressScale = 1f - 0.06f * pressProgress.value
                            val s = pressScale * activeScale
                            scaleX = s
                            scaleY = s
                        }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Tab
                        ) {
                            haptic.performCookinHaptic(CookinHaptic.Tap)
                            onSelect(index)
                        }
                ) {
                    if (item.drawableRes != null) {
                        Image(
                            painter = painterResource(id = item.drawableRes),
                            contentDescription = item.label,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(23.dp).cookinTogglePop(active, peak = 1.18f)
                        )
                    } else {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = contentColor,
                            modifier = Modifier.size(21.dp).cookinTogglePop(active, peak = 1.18f)
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = if (isNothing) item.label.uppercase() else item.label,
                        style = if (isNothing) {
                            NDLabelStyle.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold)
                        } else {
                            MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/** Единая капсульная нижняя панель для всех тем (сохранено имя для точек вызова). */
@Composable
fun AdaptiveBottomNav(
    items: List<NDNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    CookinBottomNav(
        items = items,
        selectedIndex = selectedIndex,
        onSelect = onSelect,
        modifier = modifier
    )
}

/**
 * Floating pill Navigation Rail for tablets, foldables and landscape phones.
 * Mirrors CookinBottomNav aesthetics and spring physics in both M3E and Nothing OS themes.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CookinNavRail(
    items: List<NDNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val isNothing = isNothingTheme
    val motionScheme = MaterialTheme.motionScheme
    val navSlideSpec = motionScheme.defaultSpatialSpec<Float>()
    val navColorSpec = motionScheme.fastEffectsSpec<Color>()

    val railWidth = if (compact) 76.dp else 88.dp
    val segmentHeight = if (compact) 54.dp else 68.dp
    val verticalPadding = 8.dp
    val totalHeight = segmentHeight * items.size + verticalPadding * 2
    val segmentHeightPx = with(density) { segmentHeight.toPx() }
    val indicatorHeight = if (compact) 46.dp else 54.dp
    val indicatorWidth = railWidth - 12.dp
    val indicatorTopOffsetPx = with(density) {
        (verticalPadding + (segmentHeight - indicatorHeight) / 2f).toPx()
    }

    fun targetY(index: Int): Float = indicatorTopOffsetPx + index * segmentHeightPx

    val indicatorY = remember { Animatable(targetY(selectedIndex)) }
    LaunchedEffect(selectedIndex, segmentHeightPx, indicatorTopOffsetPx) {
        indicatorY.animateTo(
            targetValue = targetY(selectedIndex),
            animationSpec = navSlideSpec
        )
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(railWidth)
                .height(totalHeight)
        ) {
            Surface(
                shape = RoundedCornerShape(36.dp),
                color = if (isNothing) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isNothing) 0.9f else 0.6f)
                ),
                shadowElevation = if (isNothing) 0.dp else 6.dp,
                modifier = Modifier.matchParentSize()
            ) {}

            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset { IntOffset(0, indicatorY.value.roundToInt()) }
                    .size(width = indicatorWidth, height = indicatorHeight)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        if (isNothing) NdTokens.AccentRed.copy(alpha = 0.18f)
                        else MaterialTheme.colorScheme.primaryContainer
                    )
                    .border(
                        BorderStroke(
                            1.dp,
                            if (isNothing) NdTokens.AccentRed.copy(alpha = 0.65f)
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.40f)
                        ),
                        RoundedCornerShape(24.dp)
                    )
            )

            Column(
                modifier = Modifier
                    .matchParentSize()
                    .padding(vertical = verticalPadding)
            ) {
                items.forEachIndexed { index, item ->
                    val active = index == selectedIndex
                    val interactionSource = remember { MutableInteractionSource() }
                    val pressProgress = com.aetnox.cooking.ui.theme.rememberPressProgress(interactionSource, enabled = true)
                    val activeScale by animateFloatAsState(
                        targetValue = if (active) 1f else 0.96f,
                        animationSpec = motionScheme.fastSpatialSpec(),
                        label = "cookinRailActive"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (active) {
                            if (isNothing) NdTokens.AccentRed else MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = navColorSpec,
                        label = "cookinRailColor"
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(segmentHeight)
                            .then(if (item.testTag.isNotBlank()) Modifier.testTag(item.testTag) else Modifier)
                            .semantics { selected = active }
                            .graphicsLayer {
                                val pressScale = 1f - 0.06f * pressProgress.value
                                val s = pressScale * activeScale
                                scaleX = s
                                scaleY = s
                            }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Tab
                            ) {
                                haptic.performCookinHaptic(CookinHaptic.Tap)
                                onSelect(index)
                            }
                    ) {
                        if (item.drawableRes != null) {
                            Image(
                                painter = painterResource(id = item.drawableRes),
                                contentDescription = item.label,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(if (compact) 21.dp else 23.dp)
                                    .cookinTogglePop(active, peak = 1.18f)
                            )
                        } else {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = contentColor,
                                modifier = Modifier
                                    .size(if (compact) 19.dp else 21.dp)
                                    .cookinTogglePop(active, peak = 1.18f)
                            )
                        }
                        Spacer(modifier = Modifier.height(if (compact) 2.dp else 3.dp))
                        Text(
                            text = if (isNothing) item.label.uppercase() else item.label,
                            style = if (isNothing) {
                                NDLabelStyle.copy(
                                    fontSize = if (compact) 8.5.sp else 9.sp,
                                    letterSpacing = 0.4.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold
                                )
                            } else {
                                MaterialTheme.typography.labelSmall.copy(
                                    fontSize = if (compact) 10.sp else 11.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AdaptiveCard(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(NdTokens.CardRadius),
    colors: androidx.compose.material3.CardColors = CardDefaults.elevatedCardColors(),
    elevation: androidx.compose.material3.CardElevation = CardDefaults.elevatedCardElevation(
        defaultElevation = 1.dp,
        pressedElevation = 3.dp,
        focusedElevation = 2.dp,
        hoveredElevation = 2.dp,
        draggedElevation = 8.dp
    ),
    border: BorderStroke? = null,
    onClick: (() -> Unit)? = null,
    animatePress: Boolean = true,
    content: @Composable () -> Unit
) {
    val clickableEnabled = onClick != null && enabled
    val cardInteraction = if (clickableEnabled) remember { MutableInteractionSource() } else null
    // Сжатие карточки привязано строго к её собственному interactionSource:
    //  - нажатия на дочерние кнопки (Готовить / Звезда / Корзина / Меню) НЕ сжимают карточку;
    //  - внутри LazyColumn/LazyVerticalGrid Compose сам выдерживает TapIndicationDelay (скролл не проминает);
    //  - при старте sharedRecipeCard-полёта scale мгновенно снимается, не споря с раскрытием карточки.
    val pressProgress = if (animatePress && cardInteraction != null) {
        com.aetnox.cooking.ui.theme.rememberPressProgress(
            interactionSource = cardInteraction,
            enabled = true,
            cancelOnFlight = true
        )
    } else null
    val flightHidden = if (pressProgress != null) com.aetnox.cooking.ui.theme.LocalCookinFlightHidden.current else null
    val pressModifier = if (pressProgress != null) {
        Modifier.graphicsLayer {
            val p = if (flightHidden?.invoke() == true) 0f else pressProgress.value
            val s = 1f - 0.05f * p
            scaleX = s
            scaleY = s
        }
    } else Modifier

    if (isNothingTheme) {
        val clickAction = if (clickableEnabled) onClick else null
        val bg = colors.containerColor
        val fg = colors.contentColor
        NDCard(
            modifier = modifier.then(pressModifier),
            onClick = clickAction,
            backgroundColor = if (bg != Color.Unspecified) bg else MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = if (fg != Color.Unspecified) fg else MaterialTheme.colorScheme.onSurface,
            cornerRadius = NdTokens.CardRadius,
            interactionSource = cardInteraction,
            content = content
        )
    } else {
        val haptics = LocalHapticFeedback.current
        if (onClick != null) {
            ElevatedCard(
                onClick = {
                    haptics.performCookinHaptic(CookinHaptic.Tap)
                    onClick()
                },
                enabled = enabled,
                modifier = modifier.then(pressModifier),
                shape = shape,
                colors = colors,
                elevation = elevation,
                interactionSource = cardInteraction
            ) { content() }
        } else {
            ElevatedCard(modifier = modifier, shape = shape, colors = colors, elevation = elevation) { content() }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AdaptiveFilterPill(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
    shape: androidx.compose.ui.graphics.Shape? = null
) {
    val isNothingOS = ThemeManager.currentTheme.value == AppTheme.NOTHING
    if (isNothingOS) {
        val colorSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
        val bg by animateColorAsState(
            targetValue = if (selected) NdTokens.AccentRed else Color.Transparent,
            animationSpec = colorSpec,
            label = "ndPillBg"
        )
        val fg by animateColorAsState(
            targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
            animationSpec = colorSpec,
            label = "ndPillFg"
        )
        val borderColor by animateColorAsState(
            targetValue = if (selected) NdTokens.AccentRed else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.9f),
            animationSpec = colorSpec,
            label = "ndPillBorder"
        )

        Surface(
            shape = shape ?: CircleShape,
            color = bg,
            border = BorderStroke(1.dp, borderColor),
            modifier = modifier
                .mechanicalClickable(
                    enabled = enabled,
                    hapticType = if (selected) CookinHaptic.ToggleOff else CookinHaptic.ToggleOn,
                    onClick = onClick
                )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (leadingIcon != null) {
                    CompositionLocalProvider(LocalContentColor provides fg) {
                        leadingIcon()
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalContentColor provides fg,
                    androidx.compose.material3.LocalTextStyle provides NDLabelStyle.copy(color = fg)
                ) {
                    label()
                }
            }
        }
    } else {
        com.aetnox.cooking.ui.theme.FilterChip(
            selected = selected,
            onClick = onClick,
            label = label,
            enabled = enabled,
            leadingIcon = leadingIcon,
            shape = shape,
            modifier = modifier
        )
    }
}

@Composable
fun AdaptiveTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    keyboardOptions: androidx.compose.foundation.text.KeyboardOptions = androidx.compose.foundation.text.KeyboardOptions.Default,
    keyboardActions: androidx.compose.foundation.text.KeyboardActions = androidx.compose.foundation.text.KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    shape: androidx.compose.ui.graphics.Shape = if (singleLine) CircleShape else RoundedCornerShape(24.dp)
) {
    val isNothingOS = ThemeManager.currentTheme.value == AppTheme.NOTHING
    val actualShape = if (isNothingOS) {
        if (singleLine) CircleShape else RoundedCornerShape(24.dp)
    } else shape
    val textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface)

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        label = label,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        isError = isError,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        maxLines = maxLines,
        minLines = minLines,
        shape = actualShape,
        textStyle = textStyle,
        colors = if (isNothingOS) {
            OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedBorderColor = MaterialTheme.colorScheme.primary
            )
        } else {
            OutlinedTextFieldDefaults.colors()
        }
    )
}

@Composable
fun AdaptiveTextField(
    value: androidx.compose.ui.text.input.TextFieldValue,
    onValueChange: (androidx.compose.ui.text.input.TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    keyboardOptions: androidx.compose.foundation.text.KeyboardOptions = androidx.compose.foundation.text.KeyboardOptions.Default,
    keyboardActions: androidx.compose.foundation.text.KeyboardActions = androidx.compose.foundation.text.KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    shape: androidx.compose.ui.graphics.Shape = if (singleLine) CircleShape else RoundedCornerShape(24.dp),
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation = androidx.compose.ui.text.input.VisualTransformation.None
) {
    val isNothingOS = ThemeManager.currentTheme.value == AppTheme.NOTHING
    val actualShape = if (isNothingOS) {
        if (singleLine) CircleShape else RoundedCornerShape(24.dp)
    } else shape
    val textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface)

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        label = label,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        isError = isError,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        maxLines = maxLines,
        minLines = minLines,
        shape = actualShape,
        textStyle = textStyle,
        visualTransformation = visualTransformation,
        colors = if (isNothingOS) {
            OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedBorderColor = MaterialTheme.colorScheme.primary
            )
        } else {
            OutlinedTextFieldDefaults.colors()
        }
    )
}

@Composable
fun AdaptiveDivider(modifier: Modifier = Modifier) {
    val isNothingOS = ThemeManager.currentTheme.value == AppTheme.NOTHING
    if (isNothingOS) {
        NDDottedLine(modifier = modifier)
    } else {
        HorizontalDivider(modifier = modifier, color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
fun NDProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = if (isNothingTheme) NdTokens.AccentRed else MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.outlineVariant
) {
    val animatedProgress by androidx.compose.animation.core.animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.8f, stiffness = 300f),
        label = "ndProgress"
    )
    LinearProgressIndicator(
        progress = { animatedProgress },
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp),
        color = color,
        trackColor = trackColor,
        drawStopIndicator = {}
    )
}

@Composable
fun NDBanner(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    action: (@Composable () -> Unit)? = null,
    accent: Boolean = false
) {
    val borderColor = if (accent) {
        if (isNothingTheme) NdTokens.AccentRed else MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    Surface(
        shape = RoundedCornerShape(NdTokens.InnerRadius),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = if (accent) borderColor else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(10.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (action != null) {
                Spacer(modifier = Modifier.width(8.dp))
                action()
            }
        }
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    description: String? = null,
    buttonText: String? = null,
    onButtonClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val nothing = isNothingTheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = if (nothing) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (nothing) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        if (!description.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
        if (!buttonText.isNullOrBlank() && onButtonClick != null) {
            Spacer(modifier = Modifier.height(16.dp))
            NDPill(
                text = buttonText,
                onClick = onButtonClick,
                filled = true
            )
        }
    }
}

