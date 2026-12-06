package com.aetnox.cooking.ui.theme

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.flow.collectLatest

/**
 * Движение плавающих панелей списка при перелёте рецепта.
 * Применяется после cookinSharedOverlay: promoted-слой движется из-за края экрана.
 */
@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Modifier.recipeChromeMotion(
    fromTop: Boolean = false,
    flightHidden: (() -> Boolean)? = null
): Modifier {
    // Keep the modifier chain stable while the shared container is in flight.
    val visibility = LocalCookinAnimatedVisibilityScope.current
    val shown = androidx.compose.runtime.remember {
        val entering = visibility?.transition?.currentState == androidx.compose.animation.EnterExitState.PreEnter
        androidx.compose.animation.core.Animatable(if (entering || flightHidden?.invoke() == true) 0f else 1f)
    }
    val hideSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val showSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    androidx.compose.runtime.LaunchedEffect(flightHidden, visibility) {
        androidx.compose.runtime.snapshotFlow {
            flightHidden?.invoke() ?: (visibility?.transition?.targetState == androidx.compose.animation.EnterExitState.PostExit)
        }.collectLatest { hidden ->
            // Seed recreated chrome offscreen, then return concurrently with sharedBounds.
            if (hidden) shown.animateTo(0f, hideSpec) else shown.animateTo(1f, showSpec)
        }
    }
    return this
        .pointerInput(flightHidden) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val hidden = flightHidden?.invoke()
                        ?: (visibility?.transition?.targetState == androidx.compose.animation.EnterExitState.PostExit)
                    if (hidden) event.changes.forEach { it.consume() }
                }
            }
        }
        .graphicsLayer {
            val p = shown.value.coerceIn(0f, 1f)
            translationY = (if (fromTop) -1f else 1f) * size.height * (1f - p)
            alpha = p
        }
}
