package com.aetnox.cooking.ui.theme

import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.carousel.CarouselItemScope
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import kotlinx.coroutines.launch

/**
 * Cookin Motion — единая система физики движения Material 3 Expressive.
 *
 * Все пространственные анимации идут на пружинных токенах `MaterialTheme.motionScheme`:
 *  - Spatial specs (позиция, размер, масштаб, форма) — могут иметь отскок.
 *  - Effects specs (цвет, alpha) — строго без отскока.
 */

// ---------------------------------------------------------------------------
// Уважение системных настроек: при отключённых анимациях (ANIMATOR_DURATION_SCALE == 0)
// декоративные пружинные эффекты выключаются.
// Значение кэшируется и обновляется асинхронно на Dispatchers.IO (в MainActivity.onCreate/onResume),
// чтобы не делать 50+ синхронных Binder IPC к SettingsProvider на главном потоке в первом кадре.
// ---------------------------------------------------------------------------

object CookinAnimationSettings {
    val animationsEnabled = mutableStateOf(true)

    private val ioScope = kotlinx.coroutines.CoroutineScope(
        kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO
    )

    fun refreshAsync(context: android.content.Context) {
        val appContext = context.applicationContext
        ioScope.launch {
            val enabled = runCatching {
                Settings.Global.getFloat(
                    appContext.contentResolver,
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f
                )
            }.getOrDefault(1f) > 0f
            if (animationsEnabled.value != enabled) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    animationsEnabled.value = enabled
                }
            }
        }
    }
}

@Composable
fun rememberCookinAnimationsEnabled(): Boolean = CookinAnimationSettings.animationsEnabled.value

// ---------------------------------------------------------------------------
// SharedTransitionLayout locals (карточка рецепта -> экран рецепта)
// ---------------------------------------------------------------------------

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalCookinSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

val LocalCookinAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * «Список рецептов не является текущим экраном» — единственный источник правды
 * для скрытия хрома и скрима. Вычисляется в CookingNavHost из текущего back stack
 * (меняется синхронно при navigate/pop), не зависит от EnterExitState,
 * AnimatedContent и LocalLifecycleOwner.
 */
val LocalCookinFlightHidden = compositionLocalOf<() -> Boolean> { { false } }

/** Контейнер карточки рецепта <-> контент экрана рецепта (sharedBounds). */
@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Modifier.sharedRecipeCard(
    recipeId: Long,
    cornerRadius: Dp = NdTokens.CardRadius
): Modifier {
    val transitionScope = LocalCookinSharedTransitionScope.current
    val visibilityScope = LocalCookinAnimatedVisibilityScope.current
    val scheme = MaterialTheme.motionScheme
    val spatialSpec = CookinNavMotion.sharedBoundsSpatial<androidx.compose.ui.geometry.Rect>()
    val effectsSpec = scheme.defaultEffectsSpec<Float>()
    return if (transitionScope != null && visibilityScope != null) {
        with(transitionScope) {
            val sharedState = rememberSharedContentState(key = "recipe_card_$recipeId")
            this@sharedRecipeCard
                .sharedBounds(
                    sharedContentState = sharedState,
                    animatedVisibilityScope = visibilityScope,
                    enter = fadeIn(animationSpec = effectsSpec),
                    exit = fadeOut(animationSpec = effectsSpec),
                    boundsTransform = { _, _ -> spatialSpec },
                    zIndexInOverlay = 1f,
                    clipInOverlayDuringTransition = OverlayClip(RoundedCornerShape(cornerRadius)),
                    resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
                        contentScale = ContentScale.FillBounds,
                        alignment = Alignment.TopCenter
                    )
                )
        }
    } else {
        this
    }
}

/** Заголовок рецепта: scaleToBounds убирает «прыгающий» перенос строк при перелёте. */
@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Modifier.sharedRecipeTitle(recipeId: Long): Modifier {
    val transitionScope = LocalCookinSharedTransitionScope.current
    val visibilityScope = LocalCookinAnimatedVisibilityScope.current
    val spatialSpec = CookinNavMotion.sharedBoundsSpatial<androidx.compose.ui.geometry.Rect>()
    return if (transitionScope != null && visibilityScope != null) {
        with(transitionScope) {
            // scaleToBounds: убирает «прыгающий» перенос строк текста во время перехода
            this@sharedRecipeTitle.sharedBounds(
                sharedContentState = rememberSharedContentState(key = "recipe_title_$recipeId"),
                animatedVisibilityScope = visibilityScope,
                boundsTransform = { _, _ -> spatialSpec },
                resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
                    contentScale = ContentScale.FillWidth,
                    alignment = Alignment.CenterStart
                )
            )
        }
    } else {
        this
    }
}

/** Панели (TopBar / BottomBar / FAB), поверх которых летит shared-элемент. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.cookinSharedOverlay(zIndexInOverlay: Float = 0f): Modifier {
    val transitionScope = LocalCookinSharedTransitionScope.current
    return if (transitionScope != null) {
        with(transitionScope) {
            this@cookinSharedOverlay.renderInSharedTransitionScopeOverlay(
                zIndexInOverlay = zIndexInOverlay
            )
        }
    } else {
        this
    }
}

// ---------------------------------------------------------------------------
// animateItem для списков и сеток на токенах MotionScheme
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LazyItemScope.cookinAnimateItem(withPlacement: Boolean = true, withFadeIn: Boolean = true): Modifier {
    val scheme = MaterialTheme.motionScheme
    return Modifier.animateItem(
        fadeInSpec = if (withFadeIn) scheme.fastEffectsSpec<Float>() else null,
        placementSpec = if (withPlacement) scheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>() else null,
        fadeOutSpec = scheme.fastEffectsSpec<Float>()
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LazyGridItemScope.cookinAnimateItem(withPlacement: Boolean = true, withFadeIn: Boolean = true): Modifier {
    val scheme = MaterialTheme.motionScheme
    return Modifier.animateItem(
        fadeInSpec = if (withFadeIn) scheme.fastEffectsSpec<Float>() else null,
        placementSpec = if (withPlacement) scheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>() else null,
        fadeOutSpec = scheme.fastEffectsSpec<Float>()
    )
}

// ---------------------------------------------------------------------------
// expressivePress — пружинное прожатие + тактильный отклик (без перехвата кликов)
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun Modifier.expressivePress(
    pressedScale: Float = 0.96f,
    enabled: Boolean = true,
    hapticFeedback: Boolean = true
): Modifier = composed {
    if (!enabled) return@composed this
    val animationsEnabled = rememberCookinAnimationsEnabled()
    val haptics = LocalHapticFeedback.current
    val flightHidden = LocalCookinFlightHidden.current
    var pressed by remember { mutableStateOf(false) }
    var flash by remember { mutableStateOf(false) }
    // Если стартовал навигационный полёт (например, sharedRecipeCard раскрывает карточку),
    // мгновенно снимаем сжатие, чтобы карточка не сжималась во время расширения.
    LaunchedEffect(flightHidden) {
        androidx.compose.runtime.snapshotFlow { flightHidden() }.collect { hidden ->
            if (hidden) {
                pressed = false
                flash = false
            }
        }
    }
    // Короткое касание: показываем «прожатие» на ~110мс, как ripple на быстром тапе.
    LaunchedEffect(flash) {
        if (flash) {
            kotlinx.coroutines.delay(110)
            flash = false
        }
    }
    val scale by animateFloatAsState(
        targetValue = if ((pressed || flash) && animationsEnabled && !flightHidden()) pressedScale else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "cookinExpressivePressScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(enabled, hapticFeedback) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                var released = false
                // Как у M3-ripple: нажатие показываем после tapTimeout, чтобы начало
                // скролла по списку не «проминало» карточки под пальцем.
                // AwaitPointerEventScope — restricted suspension: withTimeoutOrNull
                // здесь запрещён, поэтому окно tapTimeout отслеживаем по uptimeMillis
                // событий (как в androidx awaitLongPressOrCancellation).
                val tapDeadline = down.uptimeMillis + android.view.ViewConfiguration.getTapTimeout()
                var quick: Boolean? = null
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Final)
                    if (event.changes.all { !it.pressed }) {
                        // Тап завершился внутри окна tapTimeout.
                        released = true
                        quick = true
                        break
                    }
                    if (event.changes.any {
                            val p = it.position
                            it.isConsumed || p.x < 0f || p.y < 0f || p.x > size.width || p.y > size.height
                        }
                    ) {
                        // Жест перехвачен скроллом/драгом — awaitTapRelease вернул бы false.
                        quick = true
                        break
                    }
                    if (event.changes.maxOf { it.uptimeMillis } >= tapDeadline) {
                        // Окно tapTimeout истекло — quick остаётся null, переходим в фазу «нажато».
                        break
                    }
                }
                if (quick == null) {
                    pressed = true
                    try {
                        released = awaitTapRelease()
                    } finally {
                        pressed = false
                    }
                } else if (released && !flightHidden()) {
                    flash = true
                }
                // Тактильный отклик — на отпускании (подтверждённый тап), а не на касании.
                if (released && hapticFeedback) haptics.performCookinHaptic(CookinHaptic.Tap)
            }
        }
}

/**
 * Морфинг углов при нажатии (Shape Morphing): пилюля «подтягивает» углы
 * с нормального радиуса к [pressedCornerRadius] на fastSpatialSpec.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun Modifier.expressiveShapeMorph(
    normalCornerRadius: Dp,
    pressedCornerRadius: Dp = 12.dp,
    enabled: Boolean = true
): Modifier = composed {
    if (!enabled) return@composed this
    val animationsEnabled = rememberCookinAnimationsEnabled()
    var pressed by remember { mutableStateOf(false) }
    val corner by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (pressed && animationsEnabled) pressedCornerRadius else normalCornerRadius,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "cookinExpressiveCornerMorph"
    )
    this
        .clip(RoundedCornerShape(corner))
        .pointerInput(enabled) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                pressed = true
                try {
                    waitForUpOrCancellation(pass = PointerEventPass.Initial)
                } finally {
                    pressed = false
                }
            }
        }
}

// ---------------------------------------------------------------------------
// RollingNumberText — механический счётчик цифр (старая уезжает, новая выезжает)
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RollingNumberText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = androidx.compose.material3.LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null
) {
    val scheme = MaterialTheme.motionScheme
    val animationsEnabled = rememberCookinAnimationsEnabled()
    val tabularStyle = remember(style) { style.copy(fontFeatureSettings = "tnum") }
    androidx.compose.foundation.layout.Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        text.forEach { ch ->
            if (!ch.isDigit() || !animationsEnabled) {
                Text(
                    text = ch.toString(),
                    style = tabularStyle,
                    color = color,
                    fontWeight = fontWeight,
                    textAlign = textAlign
                )
            } else {
                AnimatedContent(
                    targetState = ch,
                    transitionSpec = {
                        val increasing = targetState > initialState
                        if (increasing) {
                            (slideInVertically(scheme.fastSpatialSpec()) { h -> h / 2 } + fadeIn(scheme.fastEffectsSpec())) togetherWith
                                    (slideOutVertically(scheme.fastSpatialSpec()) { h -> -h / 2 } + fadeOut(scheme.fastEffectsSpec()))
                        } else {
                            (slideInVertically(scheme.fastSpatialSpec()) { h -> -h / 2 } + fadeIn(scheme.fastEffectsSpec())) togetherWith
                                    (slideOutVertically(scheme.fastSpatialSpec()) { h -> h / 2 } + fadeOut(scheme.fastEffectsSpec()))
                        }
                    },
                    label = "cookinRollingDigit"
                ) { digit ->
                    Text(
                        text = digit.toString(),
                        style = tabularStyle,
                        color = color,
                        fontWeight = fontWeight,
                        textAlign = textAlign
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Карусель Material 3 со сплющиванием по краям (эффект Metrolist)
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> CookinCarousel(
    items: List<T>,
    modifier: Modifier = Modifier,
    preferredItemWidth: Dp = 220.dp,
    itemSpacing: Dp = 10.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp),
    itemContent: @Composable CarouselItemScope.(T) -> Unit
) {
    val carouselState = rememberCarouselState { items.count() }
    HorizontalMultiBrowseCarousel(
        state = carouselState,
        modifier = modifier,
        preferredItemWidth = preferredItemWidth,
        itemSpacing = itemSpacing,
        contentPadding = contentPadding
    ) { index ->
        // maskClip: плавное маскирование и скругление углов при сжатии у края экрана
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.maskClip(MaterialTheme.shapes.extraLarge)
        ) {
            itemContent(items[index])
        }
    }
}

/**
 * Параллакс внутри элемента карусели: читается строго в фазе отрисовки
 * (graphicsLayer), без рекомпозиции на каждом пикселе скролла.
 */
@OptIn(ExperimentalMaterial3Api::class)
fun Modifier.carouselParallax(
    scope: CarouselItemScope,
    factor: Float = 0.35f
): Modifier = this.graphicsLayer {
    translationX = scope.carouselItemDrawInfo.maskRect.left * factor
}

// ---------------------------------------------------------------------------
// Индикаторы загрузки Material 3 Expressive
// ---------------------------------------------------------------------------

/** LoadingIndicator с морфингом геометрических форм (короткие загрузки). */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CookinLoadingIndicator(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    if (isNothingTheme) {
        CircularProgressIndicator(modifier = modifier, color = color, strokeWidth = 3.dp)
    } else {
        LoadingIndicator(modifier = modifier, color = color)
    }
}

/** Волнистый линейный прогресс (длительные процессы с известным прогрессом). В Nothing — строгий линейный. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CookinWavyLinearProgress(
    progress: () -> Float,
    modifier: Modifier = Modifier
) {
    if (isNothingTheme) {
        LinearProgressIndicator(progress = progress, modifier = modifier)
    } else {
        LinearWavyProgressIndicator(progress = progress, modifier = modifier)
    }
}

/** Волнистый линейный прогресс (бегущие процессы без известного процента, напр. таймер). В Nothing — строгий линейный. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CookinWavyLinearProgress(
    modifier: Modifier = Modifier
) {
    if (isNothingTheme) {
        LinearProgressIndicator(modifier = modifier)
    } else {
        LinearWavyProgressIndicator(modifier = modifier)
    }
}

// ---------------------------------------------------------------------------
// Пружинное появление плашек (обновления, уведомления)
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Modifier.cookinSpringPopIn(): Modifier {
    val scheme = MaterialTheme.motionScheme
    val animationsEnabled = rememberCookinAnimationsEnabled()
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    val target = if (visible || !animationsEnabled) 1f else 0f
    val scale by animateFloatAsState(
        targetValue = if (visible || !animationsEnabled) 1f else 0.92f,
        animationSpec = scheme.defaultSpatialSpec(),
        label = "cookinPopScale"
    )
    val alpha by animateFloatAsState(
        targetValue = target,
        animationSpec = scheme.defaultEffectsSpec(),
        label = "cookinPopAlpha"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
        this.alpha = alpha
    }
}

// ---------------------------------------------------------------------------
// Схема движения Cookin: настоящий Material 3 Expressive (`MotionScheme.expressive()`)
// для всех нативных компонентов (Switch, Chip, TabRow, animateItem, RollingNumberText),
// плюс выделенные токены `CookinNavMotion` для полноэкранной навигации и sharedBounds
// без затянутого хвоста `transition.isRunning`.
// ---------------------------------------------------------------------------

object CookinNavMotion {
    /** Переходы между экранами: живая упругость, короткий хвост, без дребезга. */
    fun <T> navigationSpatial(): androidx.compose.animation.core.FiniteAnimationSpec<T> =
        androidx.compose.animation.core.spring(dampingRatio = 0.90f, stiffness = 560f)

    /** Container-transform (sharedRecipeCard / sharedRecipeTitle): чёткий полёт без колебаний границ. */
    fun <T> sharedBoundsSpatial(): androidx.compose.animation.core.FiniteAnimationSpec<T> =
        androidx.compose.animation.core.spring(dampingRatio = 0.88f, stiffness = 520f)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
class CookinMotionScheme(
    private val base: androidx.compose.material3.MotionScheme = androidx.compose.material3.MotionScheme.expressive()
) : androidx.compose.material3.MotionScheme by base

/**
 * Ждёт завершения жеста в Final-проходе (после потомков).
 * true — палец отпущен (тап/удержание), false — жест перехвачен скроллом/драгом или ушёл за границы.
 */
private suspend fun androidx.compose.ui.input.pointer.AwaitPointerEventScope.awaitTapRelease(): Boolean {
    while (true) {
        val event = awaitPointerEvent(PointerEventPass.Final)
        if (event.changes.all { !it.pressed }) return true
        if (event.changes.any {
                val p = it.position
                it.isConsumed || p.x < 0f || p.y < 0f || p.x > size.width || p.y > size.height
            }
        ) return false
    }
}

/** Единая карта тактильных откликов с динамической проверкой версии Android (API < 33 безопасный фолбэк). */
object CookinHaptic {
    val Tap: HapticFeedbackType
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            HapticFeedbackType.ContextClick
        } else {
            HapticFeedbackType.TextHandleMove
        }

    val ToggleOn: HapticFeedbackType
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            HapticFeedbackType.ToggleOn
        } else {
            HapticFeedbackType.TextHandleMove
        }

    val ToggleOff: HapticFeedbackType
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            HapticFeedbackType.ToggleOff
        } else {
            HapticFeedbackType.TextHandleMove
        }
}

/** Безопасный вызов тактильного отклика: защищает от фатальных вылетов вендорских прошивок OS (MIUI, OneUI на Android 12). */
fun HapticFeedback.performCookinHaptic(hapticType: HapticFeedbackType) {
    runCatching {
        performHapticFeedback(hapticType)
    }
}
