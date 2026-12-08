package com.aetnox.cooking.ui.theme

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonElevation
import androidx.compose.material3.ChipColors
import androidx.compose.material3.ChipElevation
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.FloatingActionButtonElevation
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.SelectableChipElevation
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidatePlacement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.min

/**
 * Expressive-слой Cookin: эталонный Material 3 Expressive отклик.
 *
 * Ключевые принципы:
 *  1) Морфинг формы читает прогресс строго в фазе отрисовки (`createOutline`) — ноль рекомпозиций.
 *  2) Морфинг всегда идёт по спецификации M3E: пилюля -> скруглённый прямоугольник (~10dp),
 *     скруглённый прямоугольник -> ещё более собранные углы (никогда не выворачивается в овал).
 *  3) Поток `interactionSource.interactions` обрабатывается напрямую (а не через `collectIsPressedAsState`),
 *     поэтому даже сверхбыстрые тапы внутри `LazyColumn`/`LazyRow`/`verticalScroll` (где `TapIndicationDelay`
 *     отправляет `Press` и `Release` в одном кадре) гарантированно проигрывают чистый импульс нажатия.
 *  4) Пружины откалиброваны под `ExpressiveMotionTokens`: мгновенный вход (`PressIn`), собранный
 *     упругий возврат (`PressOut` без резинового болтания), уважение системного `ANIMATOR_DURATION_SCALE`.
 */

object CookinSpring {
    /** Нажатие: мгновенное, успевает проявиться до отрыва пальца при обычном тапе. */
    val PressIn = spring<Float>(dampingRatio = 0.78f, stiffness = 1800f)

    /** Импульс пика для сверхбыстрых тапов (включая списки с TapIndicationDelay). */
    val QuickTapPeak = spring<Float>(dampingRatio = 0.85f, stiffness = 2600f)

    /** Отпускание: фирменный упругий M3E-возврат, живой но без резинового дребезга. */
    val PressOut = spring<Float>(dampingRatio = 0.62f, stiffness = 750f)

    /** Собранный «поп» для иконок, звёзд, чекбоксов и активных вкладок. */
    val Pop = spring<Float>(dampingRatio = 0.52f, stiffness = 680f)
}

// ---------------------------------------------------------------------------
// Прогресс нажатия 0..1 напрямую из потока Interaction (устойчив к быстрым тапам в скролле)
// ---------------------------------------------------------------------------

@Composable
fun rememberPressProgress(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    cancelOnFlight: Boolean = false
): Animatable<Float, AnimationVector1D> {
    val animationsEnabled = rememberCookinAnimationsEnabled()
    val flightHidden = LocalCookinFlightHidden.current
    val progress = remember { Animatable(0f) }

    LaunchedEffect(interactionSource, enabled, animationsEnabled, cancelOnFlight) {
        if (!enabled || !animationsEnabled) {
            progress.snapTo(0f)
            return@LaunchedEffect
        }
        var animJob: Job? = null
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    if (cancelOnFlight && flightHidden()) return@collect
                    animJob?.cancel()
                    animJob = this@LaunchedEffect.launch {
                        progress.animateTo(1f, CookinSpring.PressIn)
                    }
                }
                is PressInteraction.Release -> {
                    if (cancelOnFlight && flightHidden()) {
                        animJob?.cancel()
                        progress.snapTo(0f)
                        return@collect
                    }
                    animJob?.cancel()
                    animJob = this@LaunchedEffect.launch {
                        // Даже если Press + Release пришли в одном кадре (TapIndicationDelay в скролле),
                        // доводим импульс до пика и упруго возвращаемся в 0.
                        if (progress.value < 0.85f) {
                            progress.animateTo(1f, CookinSpring.QuickTapPeak)
                        }
                        if (cancelOnFlight && flightHidden()) {
                            progress.snapTo(0f)
                            return@launch
                        }
                        progress.animateTo(0f, CookinSpring.PressOut)
                    }
                }
                is PressInteraction.Cancel -> {
                    animJob?.cancel()
                    if (progress.value != 0f) {
                        animJob = this@LaunchedEffect.launch {
                            progress.animateTo(0f, CookinSpring.PressOut)
                        }
                    }
                }
            }
        }
    }
    return progress
}

// ---------------------------------------------------------------------------
// Морфинг углов M3E в фазе draw (0 рекомпозиций)
// ---------------------------------------------------------------------------

@Stable
class MorphingCornerShape(
    private val base: CornerBasedShape,
    private val progressProvider: () -> Float,
    private val squarePx: Float,
    private val minRectCornerPx: Float = squarePx * 0.6f
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val fraction = progressProvider()
        val half = min(size.width, size.height) / 2f

        fun corner(c: CornerSize): Float {
            val rest = c.toPx(size, density).coerceAtMost(half)
            if (rest < 1f) return rest // прямые углы остаются прямыми
            val isPill = rest >= half * 0.80f
            val target = if (isPill) {
                squarePx.coerceAtMost(half)
            } else {
                // Прямоугольная кнопка при нажатии чуть подбирает углы, а не раздувается в круг.
                (rest * 0.55f).coerceAtLeast(min(minRectCornerPx, rest))
            }
            return (rest + (target - rest) * fraction).coerceIn(0f, half)
        }

        val ts = corner(base.topStart)
        val te = corner(base.topEnd)
        val be = corner(base.bottomEnd)
        val bs = corner(base.bottomStart)
        val ltr = layoutDirection == LayoutDirection.Ltr
        val tl = if (ltr) ts else te
        val tr = if (ltr) te else ts
        val br = if (ltr) be else bs
        val bl = if (ltr) bs else be
        return Outline.Rounded(
            RoundRect(
                left = 0f,
                top = 0f,
                right = size.width,
                bottom = size.height,
                topLeftCornerRadius = CornerRadius(tl),
                topRightCornerRadius = CornerRadius(tr),
                bottomRightCornerRadius = CornerRadius(br),
                bottomLeftCornerRadius = CornerRadius(bl)
            )
        )
    }
}

@Stable
class ExpressivePressState(val shape: Shape, val modifier: Modifier)

/**
 * Единая точка M3E-отклика: морфящаяся форма (в фазе draw, 0 рекомпозиций) +
 * равномерное собранное сжатие (без искажения пропорций текста).
 */
@Composable
fun rememberExpressivePress(
    interactionSource: MutableInteractionSource,
    enabled: Boolean,
    baseShape: Shape,
    pressedCornerRadius: Dp = 10.dp,
    pressedScale: Float = 0.96f
): ExpressivePressState {
    val progress = rememberPressProgress(interactionSource, enabled)
    val density = LocalDensity.current
    val squarePx = with(density) { pressedCornerRadius.toPx() }
    val minRectPx = with(density) { 6.dp.toPx() }
    val shape: Shape = remember(baseShape, squarePx, minRectPx, progress) {
        if (baseShape is CornerBasedShape) {
            MorphingCornerShape(baseShape, { progress.value }, squarePx, minRectPx)
        } else {
            baseShape
        }
    }
    val delta = 1f - pressedScale
    return remember(shape, progress, delta) {
        val scaleModifier = Modifier.graphicsLayer {
            val s = 1f - delta * progress.value
            scaleX = s
            scaleY = s
        }
        ExpressivePressState(shape, scaleModifier)
    }
}

// ---------------------------------------------------------------------------
// Drop-in кнопки (замена androidx.compose.material3.*)
// ---------------------------------------------------------------------------

@Composable
private fun adaptiveButtonPadding(
    requested: PaddingValues,
    defaultPadding: PaddingValues,
    compactHorizontalDp: Dp
): PaddingValues {
    if (requested != defaultPadding) return requested
    val isNarrow = LocalCookinWindowLayout.current.widthDp < 380.dp
    if (!isNarrow) return requested
    return PaddingValues(
        start = compactHorizontalDp,
        top = requested.calculateTopPadding(),
        end = compactHorizontalDp,
        bottom = requested.calculateBottomPadding()
    )
}

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.shape,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    elevation: ButtonElevation? = ButtonDefaults.buttonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val press = rememberExpressivePress(source, enabled, shape)
    val effectiveElevation = if (isNothingTheme) null else elevation
    val resolvedPadding = adaptiveButtonPadding(contentPadding, ButtonDefaults.ContentPadding, 14.dp)
    androidx.compose.material3.Button(
        onClick = {
            haptics.performCookinHaptic(CookinHaptic.Tap)
            onClick()
        },
        modifier = modifier.then(press.modifier),
        enabled = enabled,
        shape = press.shape,
        colors = colors,
        elevation = effectiveElevation,
        border = border,
        contentPadding = resolvedPadding,
        interactionSource = source,
        content = content
    )
}

@Composable
fun FilledTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.filledTonalShape,
    colors: ButtonColors = ButtonDefaults.filledTonalButtonColors(),
    elevation: ButtonElevation? = ButtonDefaults.filledTonalButtonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val press = rememberExpressivePress(source, enabled, shape)
    val effectiveElevation = if (isNothingTheme) null else elevation
    val resolvedPadding = adaptiveButtonPadding(contentPadding, ButtonDefaults.ContentPadding, 14.dp)
    androidx.compose.material3.FilledTonalButton(
        onClick = {
            haptics.performCookinHaptic(CookinHaptic.Tap)
            onClick()
        },
        modifier = modifier.then(press.modifier),
        enabled = enabled,
        shape = press.shape,
        colors = colors,
        elevation = effectiveElevation,
        border = border,
        contentPadding = resolvedPadding,
        interactionSource = source,
        content = content
    )
}

@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.outlinedShape,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = ButtonDefaults.outlinedButtonBorder(enabled),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val press = rememberExpressivePress(source, enabled, shape)
    val resolvedPadding = adaptiveButtonPadding(contentPadding, ButtonDefaults.ContentPadding, 14.dp)
    androidx.compose.material3.OutlinedButton(
        onClick = {
            haptics.performCookinHaptic(CookinHaptic.Tap)
            onClick()
        },
        modifier = modifier.then(press.modifier),
        enabled = enabled,
        shape = press.shape,
        colors = colors,
        elevation = if (isNothingTheme) null else elevation,
        border = border,
        contentPadding = resolvedPadding,
        interactionSource = source,
        content = content
    )
}

@Composable
fun TextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.textShape,
    colors: ButtonColors = ButtonDefaults.textButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val press = rememberExpressivePress(source, enabled, shape, pressedScale = 0.95f)
    val resolvedPadding = adaptiveButtonPadding(contentPadding, ButtonDefaults.TextButtonContentPadding, 8.dp)
    androidx.compose.material3.TextButton(
        onClick = {
            haptics.performCookinHaptic(CookinHaptic.Tap)
            onClick()
        },
        modifier = modifier.then(press.modifier),
        enabled = enabled,
        shape = press.shape,
        colors = colors,
        elevation = if (isNothingTheme) null else elevation,
        border = border,
        contentPadding = resolvedPadding,
        interactionSource = source,
        content = content
    )
}

/**
 * Иконка-кнопка без контейнера: мягкое собранное сжатие (`0.90f`) + тактильный отклик.
 */
@Composable
fun IconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconButtonColors = IconButtonDefaults.iconButtonColors(),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val progress = rememberPressProgress(source, enabled)
    androidx.compose.material3.IconButton(
        onClick = {
            haptics.performCookinHaptic(CookinHaptic.Tap)
            onClick()
        },
        modifier = modifier.graphicsLayer {
            val s = 1f - 0.10f * progress.value
            scaleX = s
            scaleY = s
        },
        enabled = enabled,
        colors = colors,
        interactionSource = source,
        content = content
    )
}

// ---------------------------------------------------------------------------
// Drop-in FAB (M3E shape morphing + мгновенное сжатие + хаптика)
// ---------------------------------------------------------------------------

@Composable
fun FloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = FloatingActionButtonDefaults.shape,
    containerColor: Color = FloatingActionButtonDefaults.containerColor,
    contentColor: Color = contentColorFor(containerColor),
    elevation: FloatingActionButtonElevation = FloatingActionButtonDefaults.elevation(),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val press = rememberExpressivePress(
        interactionSource = source,
        enabled = true,
        baseShape = shape,
        pressedCornerRadius = 14.dp,
        pressedScale = 0.93f
    )
    val effectiveElevation = if (isNothingTheme) {
        FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp)
    } else {
        elevation
    }
    androidx.compose.material3.FloatingActionButton(
        onClick = {
            haptics.performCookinHaptic(CookinHaptic.Tap)
            onClick()
        },
        modifier = modifier.then(press.modifier),
        shape = press.shape,
        containerColor = containerColor,
        contentColor = contentColor,
        elevation = effectiveElevation,
        interactionSource = source,
        content = content
    )
}

@Composable
fun SmallFloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = FloatingActionButtonDefaults.smallShape,
    containerColor: Color = FloatingActionButtonDefaults.containerColor,
    contentColor: Color = contentColorFor(containerColor),
    elevation: FloatingActionButtonElevation = FloatingActionButtonDefaults.elevation(),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val press = rememberExpressivePress(
        interactionSource = source,
        enabled = true,
        baseShape = shape,
        pressedCornerRadius = 10.dp,
        pressedScale = 0.92f
    )
    val effectiveElevation = if (isNothingTheme) {
        FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp)
    } else {
        elevation
    }
    androidx.compose.material3.SmallFloatingActionButton(
        onClick = {
            haptics.performCookinHaptic(CookinHaptic.Tap)
            onClick()
        },
        modifier = modifier.then(press.modifier),
        shape = press.shape,
        containerColor = containerColor,
        contentColor = contentColor,
        elevation = effectiveElevation,
        interactionSource = source,
        content = content
    )
}

// ---------------------------------------------------------------------------
// Drop-in чипы (M3E shape morphing при выборе и нажатии + хаптика)
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    shape: Shape? = null,
    colors: SelectableChipColors = FilterChipDefaults.filterChipColors(),
    elevation: SelectableChipElevation? = FilterChipDefaults.filterChipElevation(),
    border: BorderStroke? = FilterChipDefaults.filterChipBorder(enabled, selected),
    interactionSource: MutableInteractionSource? = null
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    // M3E: невыбранный чип — мягкий прямоугольник (10dp), выбранный — капсула (20dp).
    val animatedCorner by animateDpAsState(
        targetValue = if (selected) 20.dp else 10.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "cookinFilterChipCorner"
    )
    val baseShape: Shape = shape ?: RoundedCornerShape(animatedCorner)
    val press = rememberExpressivePress(
        interactionSource = source,
        enabled = enabled,
        baseShape = baseShape,
        pressedCornerRadius = 8.dp,
        pressedScale = 0.95f
    )
    androidx.compose.material3.FilterChip(
        selected = selected,
        onClick = {
            haptics.performCookinHaptic(if (selected) CookinHaptic.ToggleOff else CookinHaptic.ToggleOn)
            onClick()
        },
        label = label,
        modifier = modifier.then(press.modifier),
        enabled = enabled,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        shape = press.shape,
        colors = colors,
        elevation = if (isNothingTheme) null else elevation,
        border = border,
        interactionSource = source
    )
}

@Composable
fun AssistChip(
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    shape: Shape = AssistChipDefaults.shape,
    colors: ChipColors = AssistChipDefaults.assistChipColors(),
    elevation: ChipElevation? = AssistChipDefaults.assistChipElevation(),
    border: BorderStroke? = AssistChipDefaults.assistChipBorder(enabled),
    interactionSource: MutableInteractionSource? = null
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val press = rememberExpressivePress(
        interactionSource = source,
        enabled = enabled,
        baseShape = shape,
        pressedCornerRadius = 6.dp,
        pressedScale = 0.95f
    )
    androidx.compose.material3.AssistChip(
        onClick = {
            haptics.performCookinHaptic(CookinHaptic.Tap)
            onClick()
        },
        label = label,
        modifier = modifier.then(press.modifier),
        enabled = enabled,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        shape = press.shape,
        colors = colors,
        elevation = if (isNothingTheme) null else elevation,
        border = border,
        interactionSource = source
    )
}

@Composable
fun SuggestionChip(
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: @Composable (() -> Unit)? = null,
    shape: Shape = SuggestionChipDefaults.shape,
    colors: ChipColors = SuggestionChipDefaults.suggestionChipColors(),
    elevation: ChipElevation? = SuggestionChipDefaults.suggestionChipElevation(),
    border: BorderStroke? = SuggestionChipDefaults.suggestionChipBorder(enabled),
    interactionSource: MutableInteractionSource? = null
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val press = rememberExpressivePress(
        interactionSource = source,
        enabled = enabled,
        baseShape = shape,
        pressedCornerRadius = 6.dp,
        pressedScale = 0.95f
    )
    androidx.compose.material3.SuggestionChip(
        onClick = {
            haptics.performCookinHaptic(CookinHaptic.Tap)
            onClick()
        },
        label = label,
        modifier = modifier.then(press.modifier),
        enabled = enabled,
        icon = icon,
        shape = press.shape,
        colors = colors,
        elevation = if (isNothingTheme) null else elevation,
        border = border,
        interactionSource = source
    )
}

// ---------------------------------------------------------------------------
// Мини-анимации состояний
// ---------------------------------------------------------------------------

/**
 * «Поп» при смене значения (избранное, выбранная вкладка): быстро надувается и пружинно
 * садится обратно. На первой композиции ничего не делает — реализовано на Modifier.Node,
 * поэтому до первого переключения не создаёт ни Animatable, ни LaunchedEffect, ни graphicsLayer.
 */
fun Modifier.cookinTogglePop(key: Any?, peak: Float = 1.24f): Modifier =
    this then TogglePopElement(key, peak)

private data class TogglePopElement(
    val key: Any?,
    val peak: Float
) : ModifierNodeElement<TogglePopNode>() {
    override fun create() = TogglePopNode(key, peak)

    override fun update(node: TogglePopNode) {
        node.peak = peak
        if (node.lastKey != key) {
            node.lastKey = key
            node.triggerPop()
        }
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "cookinTogglePop"
        properties["key"] = key
        properties["peak"] = peak
    }
}

private class TogglePopNode(
    var lastKey: Any?,
    var peak: Float
) : Modifier.Node(), LayoutModifierNode {
    private var scaleAnim: Animatable<Float, AnimationVector1D>? = null
    private var popJob: Job? = null

    fun triggerPop() {
        if (!isAttached || !CookinAnimationSettings.animationsEnabled.value) return
        val anim = scaleAnim ?: Animatable(1f).also {
            scaleAnim = it
            invalidatePlacement()
        }
        popJob?.cancel()
        popJob = coroutineScope.launch {
            anim.animateTo(peak, tween(durationMillis = 65))
            anim.animateTo(1f, CookinSpring.Pop)
        }
    }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        val anim = scaleAnim
        return layout(placeable.width, placeable.height) {
            if (anim != null) {
                placeable.placeWithLayer(0, 0) {
                    val s = anim.value
                    scaleX = s
                    scaleY = s
                }
            } else {
                placeable.place(0, 0)
            }
        }
    }
}

/** Появление диалога: благородный пружинный вход M3E из 92% с быстрым фейдом. */
@Composable
fun Modifier.cookinDialogEntrance(): Modifier {
    val animationsEnabled = rememberCookinAnimationsEnabled()
    val progress = remember { Animatable(if (animationsEnabled) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (animationsEnabled) {
            progress.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 480f))
        }
    }
    return this.graphicsLayer {
        val p = progress.value
        val s = 0.92f + 0.08f * p
        scaleX = s
        scaleY = s
        alpha = (p * 2.4f).coerceIn(0f, 1f)
    }
}

/**
 * Каскадное появление первых карточек списка. Короткий шаг (18мс, до 5 элементов),
 * играет один раз на элемент (rememberSaveable), не мешает быстрому взаимодействию.
 * Для элементов вне каскада (index >= maxStaggered) и уже проигранных элементов — нулевой оверхед.
 */
@Composable
fun Modifier.cookinStaggeredEntrance(index: Int, maxStaggered: Int = 5): Modifier {
    if (index >= maxStaggered) return this
    val animationsEnabled = rememberCookinAnimationsEnabled()
    if (!animationsEnabled) return this
    var played by rememberSaveable { mutableStateOf(false) }
    if (played) return this
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index.coerceIn(0, maxStaggered) * 18L)
        progress.animateTo(1f, spring(dampingRatio = 0.88f, stiffness = 480f))
        played = true
    }
    return this.graphicsLayer {
        val p = progress.value
        alpha = (p * 1.9f).coerceIn(0f, 1f)
        translationY = (1f - p) * 8.dp.toPx()
        val s = 0.985f + 0.015f * p
        scaleX = s
        scaleY = s
    }
}

// ---------------------------------------------------------------------------
// AlertDialog с пружинным появлением (drop-in)
// ---------------------------------------------------------------------------

@Composable
fun AlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    shape: Shape = AlertDialogDefaults.shape,
    containerColor: Color = AlertDialogDefaults.containerColor,
    iconContentColor: Color = AlertDialogDefaults.iconContentColor,
    titleContentColor: Color = AlertDialogDefaults.titleContentColor,
    textContentColor: Color = AlertDialogDefaults.textContentColor,
    tonalElevation: Dp = AlertDialogDefaults.TonalElevation,
    properties: DialogProperties = DialogProperties()
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        modifier = modifier.cookinDialogEntrance(),
        dismissButton = dismissButton,
        icon = icon,
        title = title,
        text = text,
        shape = shape,
        containerColor = containerColor,
        iconContentColor = iconContentColor,
        titleContentColor = titleContentColor,
        textContentColor = textContentColor,
        tonalElevation = if (isNothingTheme) 0.dp else tonalElevation,
        properties = properties
    )
}

/** Кастомный Dialog с тем же пружинным появлением (drop-in для androidx.compose.ui.window.Dialog). */
@Composable
fun Dialog(
    onDismissRequest: () -> Unit,
    properties: DialogProperties = DialogProperties(),
    content: @Composable () -> Unit
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismissRequest, properties = properties) {
        androidx.compose.foundation.layout.Box(modifier = Modifier.cookinDialogEntrance()) {
            content()
        }
    }
}

// ---------------------------------------------------------------------------
// Переключатели: хаптика + нативная M3E анимация thumb + анимированная иконка
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    thumbContent: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    colors: androidx.compose.material3.SwitchColors = androidx.compose.material3.SwitchDefaults.colors(),
    interactionSource: MutableInteractionSource? = null
) {
    val haptics = LocalHapticFeedback.current
    val scheme = MaterialTheme.motionScheme
    val spatialSpec = scheme.fastSpatialSpec<Float>()
    val effectsSpec = scheme.fastEffectsSpec<Float>()
    // M3E: нативная анимация thumb (без раздувания всего трека) + плавный морф иконки внутри.
    val defaultThumb: @Composable () -> Unit = {
        AnimatedContent(
            targetState = checked,
            transitionSpec = {
                (scaleIn(spatialSpec, initialScale = 0.5f) + fadeIn(effectsSpec)) togetherWith
                    (scaleOut(effectsSpec, targetScale = 0.5f) + fadeOut(effectsSpec))
            },
            label = "cookinSwitchThumbIcon"
        ) { isChecked ->
            androidx.compose.material3.Icon(
                imageVector = if (isChecked) Icons.Filled.Check else Icons.Filled.Close,
                contentDescription = null,
                modifier = Modifier.size(androidx.compose.material3.SwitchDefaults.IconSize)
            )
        }
    }
    androidx.compose.material3.Switch(
        checked = checked,
        onCheckedChange = onCheckedChange?.let { cb ->
            { value: Boolean ->
                haptics.performCookinHaptic(if (value) CookinHaptic.ToggleOn else CookinHaptic.ToggleOff)
                cb(value)
            }
        },
        modifier = modifier,
        thumbContent = thumbContent ?: defaultThumb,
        enabled = enabled,
        colors = colors,
        interactionSource = interactionSource
    )
}

@Composable
fun Checkbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: androidx.compose.material3.CheckboxColors = androidx.compose.material3.CheckboxDefaults.colors(),
    interactionSource: MutableInteractionSource? = null
) {
    val haptics = LocalHapticFeedback.current
    androidx.compose.material3.Checkbox(
        checked = checked,
        onCheckedChange = onCheckedChange?.let { cb ->
            { value: Boolean ->
                haptics.performCookinHaptic(if (value) CookinHaptic.ToggleOn else CookinHaptic.ToggleOff)
                cb(value)
            }
        },
        modifier = modifier.cookinTogglePop(checked, peak = 1.15f),
        enabled = enabled,
        colors = colors,
        interactionSource = interactionSource
    )
}

@Composable
fun RadioButton(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: androidx.compose.material3.RadioButtonColors = androidx.compose.material3.RadioButtonDefaults.colors(),
    interactionSource: MutableInteractionSource? = null
) {
    val haptics = LocalHapticFeedback.current
    androidx.compose.material3.RadioButton(
        selected = selected,
        onClick = onClick?.let { cb ->
            {
                haptics.performCookinHaptic(CookinHaptic.ToggleOn)
                cb()
            }
        },
        modifier = modifier.cookinTogglePop(selected, peak = 1.14f),
        enabled = enabled,
        colors = colors,
        interactionSource = interactionSource
    )
}
