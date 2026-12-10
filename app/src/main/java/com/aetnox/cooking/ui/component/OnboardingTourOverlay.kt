package com.aetnox.cooking.ui.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.aetnox.cooking.ui.theme.Button
import com.aetnox.cooking.ui.theme.CookinHaptic
import com.aetnox.cooking.ui.theme.IconButton
import com.aetnox.cooking.ui.theme.NdTokens
import com.aetnox.cooking.ui.theme.OutlinedButton
import com.aetnox.cooking.ui.theme.TextButton
import com.aetnox.cooking.ui.theme.expressivePress
import com.aetnox.cooking.ui.theme.isNothingTheme
import com.aetnox.cooking.ui.util.AppLocaleManager
import kotlin.math.roundToInt

enum class TourTargetId {
    ADD_RECIPE,
    SEARCH,
    FIRST_RECIPE,
    NAVIGATION
}

enum class RecipeEditTourTargetId {
    AI_FILL,
    ADD_INGREDIENT,
    STEPS_AND_TIMERS
}

private data class TourStep<T>(
    val targetId: T,
    val icon: ImageVector,
    val titleRu: String,
    val titleEn: String,
    val bodyRu: String,
    val bodyEn: String
)

private val MAIN_TOUR_STEPS = listOf(
    TourStep(
        targetId = TourTargetId.ADD_RECIPE,
        icon = Icons.Default.Add,
        titleRu = "Добавляй рецепты за секунду",
        titleEn = "Add recipes in a second",
        bodyRu = "Нажми «+», чтобы создать свой рецепт, вставить текст из интернета или распознать блюдо с фото.",
        bodyEn = "Tap '+' to create your own recipe, paste text from the web, or scan one from a photo."
    ),
    TourStep(
        targetId = TourTargetId.SEARCH,
        icon = Icons.Default.Search,
        titleRu = "Быстрый поиск по книге",
        titleEn = "Quick cookbook search",
        bodyRu = "Ищи по названию, продуктам или тегам — даже если соберёшь сотни любимых рецептов.",
        bodyEn = "Search by title, ingredients, or tags — even when you have hundreds of saved recipes."
    ),
    TourStep(
        targetId = TourTargetId.FIRST_RECIPE,
        icon = Icons.Default.Restaurant,
        titleRu = "Открой и готовь по шагам",
        titleEn = "Open & cook step-by-step",
        bodyRu = "Нажми на карточку, чтобы пересчитать порции, добавить продукты в корзину или включить режим готовки с таймерами.",
        bodyEn = "Tap any recipe card to scale servings, add items to your cart, or start guided cooking with timers."
    ),
    TourStep(
        targetId = TourTargetId.NAVIGATION,
        icon = Icons.Default.ViewCarousel,
        titleRu = "Всё остальное — в этих вкладках",
        titleEn = "Everything else lives here",
        bodyRu = "В Книге — ваши рецепты, в ИИ — умный поиск, в Корзине — список покупок, а в Настройках — темы, перевод и резервные копии.",
        bodyEn = "Cookbook holds your recipes, AI helps you search, Cart keeps your grocery list, and Settings lets you pick themes, translation, and backups."
    )
)

private val RECIPE_EDIT_TOUR_STEPS = listOf(
    TourStep(
        targetId = RecipeEditTourTargetId.AI_FILL,
        icon = Icons.Default.AutoAwesome,
        titleRu = "Быстрое заполнение через ИИ",
        titleEn = "Quick fill with AI",
        bodyRu = "Нажмите эту кнопку, чтобы вставить текст рецепта или выбрать фото — ИИ сам разложит ингредиенты, шаги и таймеры.",
        bodyEn = "Tap here to paste recipe text or pick a photo — AI will parse ingredients, steps, and timers for you."
    ),
    TourStep(
        targetId = RecipeEditTourTargetId.ADD_INGREDIENT,
        icon = Icons.Default.Add,
        titleRu = "Добавляйте продукты сюда",
        titleEn = "Add ingredients here",
        bodyRu = "Заполните список ингредиентов — затем их можно быстро вставлять в текст шагов кнопкой «@ Ингредиент».",
        bodyEn = "Add your ingredients here — then insert them right into cooking steps via '@ Ingredient'."
    ),
    TourStep(
        targetId = RecipeEditTourTargetId.STEPS_AND_TIMERS,
        icon = Icons.Default.Timer,
        titleRu = "Шаги и встроенные таймеры",
        titleEn = "Steps and built-in timers",
        bodyRu = "Добавляйте шаги и нажимайте «+ Таймер» (или «Таймер» на нижней панели), чтобы запускать таймер прямо во время готовки.",
        bodyEn = "Add steps and tap '+ Timer' (or 'Timer' on the bottom bar) to start timers right while cooking."
    )
)

/**
 * Полноэкранный живой тур поверх главного экрана с подсветкой реальных элементов интерфейса.
 */
@Composable
fun OnboardingTourOverlay(
    targets: Map<TourTargetId, Rect>,
    onFinish: () -> Unit
) {
    val steps = remember(targets) {
        MAIN_TOUR_STEPS.filter { step ->
            step.targetId != TourTargetId.FIRST_RECIPE || targets[TourTargetId.FIRST_RECIPE] != null
        }
    }
    SpotlightTourOverlay(
        steps = steps,
        targets = targets,
        onFinish = onFinish
    )
}

/**
 * Краткий 3-шаговый тур при первом открытии экрана создания рецепта.
 */
@Composable
fun RecipeEditTourOverlay(
    targets: Map<RecipeEditTourTargetId, Rect>,
    onFinish: () -> Unit
) {
    val steps = remember(targets) {
        RECIPE_EDIT_TOUR_STEPS.filter { step ->
            targets[step.targetId] != null
        }.ifEmpty { RECIPE_EDIT_TOUR_STEPS }
    }
    SpotlightTourOverlay(
        steps = steps,
        targets = targets,
        onFinish = onFinish
    )
}

@Composable
private fun <T> SpotlightTourOverlay(
    steps: List<TourStep<T>>,
    targets: Map<T, Rect>,
    onFinish: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val isNothing = isNothingTheme
    val density = LocalDensity.current

    var stepIndex by rememberSaveable { mutableIntStateOf(0) }
    val safeIndex = stepIndex.coerceIn(0, (steps.size - 1).coerceAtLeast(0))
    val currentStep = steps[safeIndex]

    val rawTargetRect = targets[currentStep.targetId]
    val padPx = with(density) { 8.dp.toPx() }
    val paddedTarget = rawTargetRect?.let {
        Rect(
            left = (it.left - padPx).coerceAtLeast(0f),
            top = (it.top - padPx).coerceAtLeast(0f),
            right = it.right + padPx,
            bottom = it.bottom + padPx
        )
    }

    val fallbackRect = Rect(0f, 0f, 0f, 0f)
    val animatedRect by animateRectAsState(
        targetValue = paddedTarget ?: fallbackRect,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 320f),
        label = "tourHighlightRect"
    )
    val hasTarget = paddedTarget != null
    val accentColor = if (isNothing) NdTokens.AccentRed else MaterialTheme.colorScheme.primary

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { /* перехватываем клики фона */ }
    ) {
        val screenHeightPx = with(density) { maxHeight.toPx() }
        val screenWidthPx = with(density) { maxWidth.toPx() }

        // Затемнение с прозрачным вырезом вокруг подсвеченного элемента
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.70f))
            if (hasTarget && animatedRect.width > 4f && animatedRect.height > 4f) {
                val corner = 22.dp.toPx()
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = Offset(animatedRect.left, animatedRect.top),
                    size = Size(animatedRect.width, animatedRect.height),
                    cornerRadius = CornerRadius(corner, corner),
                    blendMode = BlendMode.Clear
                )
                drawRoundRect(
                    color = accentColor,
                    topLeft = Offset(animatedRect.left, animatedRect.top),
                    size = Size(animatedRect.width, animatedRect.height),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }
        }

        // Умное расположение карточки с учётом реальной высоты и системных отступов
        val placeAbove = hasTarget && animatedRect.center.y > screenHeightPx * 0.52f
        val marginPx = with(density) { 16.dp.toPx() }
        val topInsetPx = WindowInsets.systemBars.getTop(density).toFloat()
        val bottomInsetPx = WindowInsets.systemBars.getBottom(density).toFloat()
        var measuredCardHeightPx by remember { mutableIntStateOf(0) }
        val cardHeightPx = if (measuredCardHeightPx > 0) {
            measuredCardHeightPx.toFloat()
        } else {
            with(density) { 260.dp.toPx() }
        }
        val minY = topInsetPx + marginPx
        val maxY = (screenHeightPx - bottomInsetPx - cardHeightPx - marginPx).coerceAtLeast(minY)

        val targetOffsetY = when {
            !hasTarget -> ((screenHeightPx - cardHeightPx) / 2f).coerceIn(minY, maxY).roundToInt()
            placeAbove -> (animatedRect.top - cardHeightPx - marginPx).coerceIn(minY, maxY).roundToInt()
            else -> (animatedRect.bottom + marginPx).coerceIn(minY, maxY).roundToInt()
        }

        Box(modifier = Modifier.fillMaxSize()) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(
                    1.dp,
                    if (isNothing) MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                ),
                tonalElevation = if (isNothing) 0.dp else 8.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset {
                        IntOffset(
                            x = 0,
                            y = if (screenWidthPx > 0f) targetOffsetY.coerceAtLeast(0) else 0
                        )
                    }
                    .onSizeChanged { measuredCardHeightPx = it.height }
                    .padding(horizontal = 16.dp)
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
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
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(accentColor.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = currentStep.icon,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = AppLocaleManager.tr(
                                    "Шаг ${safeIndex + 1} из ${steps.size}",
                                    "Step ${safeIndex + 1} of ${steps.size}"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            )
                        }
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(CookinHaptic.Tap)
                                onFinish()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = AppLocaleManager.tr("Закрыть подсказки", "Close tour")
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = currentStep,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "tourStepContent"
                    ) { step ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = AppLocaleManager.tr(step.titleRu, step.titleEn),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = AppLocaleManager.tr(step.bodyRu, step.bodyEn),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (safeIndex > 0) {
                            OutlinedButton(
                                onClick = {
                                    haptic.performHapticFeedback(CookinHaptic.Tap)
                                    stepIndex = safeIndex - 1
                                },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = AppLocaleManager.tr("Назад", "Back"),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        } else {
                            TextButton(
                                onClick = {
                                    haptic.performHapticFeedback(CookinHaptic.Tap)
                                    onFinish()
                                },
                                shape = CircleShape
                            ) {
                                Text(
                                    text = AppLocaleManager.tr("Пропустить", "Skip"),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Button(
                            onClick = {
                                haptic.performHapticFeedback(CookinHaptic.Tap)
                                if (safeIndex < steps.lastIndex) {
                                    stepIndex = safeIndex + 1
                                } else {
                                    onFinish()
                                }
                            },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                        ) {
                            val isLast = safeIndex == steps.lastIndex
                            Text(
                                text = if (isLast) {
                                    AppLocaleManager.tr("Всё понятно!", "Got it!")
                                } else {
                                    AppLocaleManager.tr("Далее", "Next")
                                },
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                            if (!isLast) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Компактная карточка «С чего начать» на главном экране для новых пользователей.
 */
@Composable
fun QuickStartCard(
    onAddRecipeClick: () -> Unit,
    onOpenSampleClick: () -> Unit,
    onStartTourClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isNothing = isNothingTheme
    val accentColor = if (isNothing) NdTokens.AccentRed else MaterialTheme.colorScheme.primary

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = if (isNothing) MaterialTheme.colorScheme.surfaceContainerLow
        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f),
        border = BorderStroke(
            1.dp,
            if (isNothing) MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppLocaleManager.tr("С чего начать?", "Where to start?"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = AppLocaleManager.tr(
                            "Три быстрых шага, чтобы освоиться",
                            "Three quick actions to get going"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(CookinHaptic.Tap)
                        onDismiss()
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = AppLocaleManager.tr("Скрыть подсказку", "Dismiss"),
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                QuickStartActionRow(
                    icon = Icons.Default.Add,
                    accent = accentColor,
                    title = AppLocaleManager.tr("Добавить свой рецепт", "Add your first recipe"),
                    subtitle = AppLocaleManager.tr("Сфотографировать, вставить текст или создать с нуля", "Snap a photo, paste text, or build from scratch"),
                    onClick = {
                        haptic.performHapticFeedback(CookinHaptic.Tap)
                        onAddRecipeClick()
                    }
                )
                QuickStartActionRow(
                    icon = Icons.Default.PlayArrow,
                    accent = MaterialTheme.colorScheme.secondary,
                    title = AppLocaleManager.tr("Попробовать демо-рецепт", "Try the sample recipe"),
                    subtitle = AppLocaleManager.tr("Посмотреть шаги, порции и встроенные таймеры", "Explore steps, serving scaling, and built-in timers"),
                    onClick = {
                        haptic.performHapticFeedback(CookinHaptic.Tap)
                        onOpenSampleClick()
                    }
                )
                QuickStartActionRow(
                    icon = Icons.Default.Explore,
                    accent = MaterialTheme.colorScheme.tertiary,
                    title = AppLocaleManager.tr("Показать где что на экране", "Take a 30-sec screen tour"),
                    subtitle = AppLocaleManager.tr("Короткий гид по кнопкам и вкладкам", "Quick visual guide to buttons and tabs"),
                    onClick = {
                        haptic.performHapticFeedback(CookinHaptic.Tap)
                        onStartTourClick()
                    }
                )
            }
        }
    }
}

@Composable
private fun QuickStartActionRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .expressivePress(pressedScale = 0.98f)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
