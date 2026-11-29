package com.aetnox.cooking.ui.theme

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.animateFloat
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import kotlinx.coroutines.flow.collectLatest

/**
 * Движение хрома списка (topBar / шапка / FAB / нижняя навигация).
 *
 * ВАЖНО: применять ПОСЛЕ cookinSharedOverlay(...) в цепочке модификаторов:
 *   Modifier.cookinSharedOverlay(2f).recipeChromeMotion(...)
 * Во время полёта хром рисуется overlay-слоем SharedTransitionLayout; alpha и
 * translationY должны находиться ВНУТРИ promoted-поддерева, иначе они не
 * управляют пикселями, которые рисует overlay.
 *
 * [flightHidden] — сигнал уровня навигации (LocalCookinFlightHidden):
 * читается и в композиции (семантика/блокировка касаний), и отложенно в
 * graphicsLayer (alpha/translation). Скрытие на открытии — мгновенное;
 * возврат на закрытии — по EnterExitState-прогрессу поверх сжимающейся карточки.
 */
@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Modifier.recipeChromeMotion(
    fromTop: Boolean = false,
    flightHidden: (() -> Boolean)? = null
): Modifier {
    // Цепочка модификаторов СТАТИЧНА: никаких условных then(...) — иначе пересборка
    // посреди полёта пере-промоутит узел в overlay и даёт призрачные дубли слоёв.
    val shown = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(1f) }
    val hideSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val showSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    if (flightHidden != null) {
        androidx.compose.runtime.LaunchedEffect(Unit) {
            androidx.compose.runtime.snapshotFlow { flightHidden() }.collectLatest { hidden ->
                // Уход со списка: сверхбыстрое плавное растворение (fastEffectsSpec, ~80мс)
                // вместо мгновенного snapTo(0f) — нажатые кнопки (FAB, Облако) успевают
                // показать тактильный морфинг, а хром всё равно успевает уйти с пути карточки.
                // Возврат: хром (в overlay, z выше карточки) плавно возвращается поверх карточки.
                if (hidden) shown.animateTo(0f, hideSpec) else shown.animateTo(1f, showSpec)
            }
        }
    }
    return this
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (flightHidden?.invoke() == true) event.changes.forEach { it.consume() }
                }
            }
        }
        .graphicsLayer {
            val p = shown.value.coerceIn(0f, 1f)
            translationY = (if (fromTop) -1f else 1f) * size.height * 0.35f * (1f - p)
            alpha = p
        }
}
