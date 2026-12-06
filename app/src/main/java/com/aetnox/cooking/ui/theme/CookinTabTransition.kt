package com.aetnox.cooking.ui.theme

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Retargetable Material 3 transition; outgoing content stays composed until exit ends. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
inline fun <reified T : Enum<T>> CookinTabTransition(
    targetTab: T,
    modifier: Modifier = Modifier,
    vertical: Boolean = false,
    crossinline content: @Composable (T) -> Unit
) {
    val entries = enumValues<T>()
    CookinTabTransition(targetTab.ordinal, modifier, vertical = vertical) { index ->
        val safeIndex = index.coerceIn(0, entries.lastIndex)
        content(entries[safeIndex])
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CookinTabTransition(
    targetTab: Int,
    modifier: Modifier = Modifier,
    vertical: Boolean = false,
    content: @Composable (Int) -> Unit
) {
    val scheme = MaterialTheme.motionScheme
    AnimatedContent(
        targetState = targetTab,
        modifier = modifier,
        transitionSpec = {
(run {
            val direction = if (targetState > initialState) 1 else -1
            if (vertical) {
                (slideInVertically(scheme.defaultSpatialSpec()) { direction * it / 10 } +
                    fadeIn(scheme.defaultEffectsSpec())) togetherWith
                    (slideOutVertically(scheme.defaultSpatialSpec()) { -direction * it / 10 } +
                        fadeOut(scheme.fastEffectsSpec()))
            } else {
                (slideInHorizontally(scheme.defaultSpatialSpec()) { direction * it / 12 } +
                    fadeIn(scheme.defaultEffectsSpec())) togetherWith
                    (slideOutHorizontally(scheme.defaultSpatialSpec()) { -direction * it / 12 } +
                        fadeOut(scheme.fastEffectsSpec()))
            }
        }).using(null)
},
        label = "mainTab"
    ) { tab -> content(tab) }
}
