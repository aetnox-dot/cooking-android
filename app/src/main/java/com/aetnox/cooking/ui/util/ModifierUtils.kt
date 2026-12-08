package com.aetnox.cooking.ui.util

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.aetnox.cooking.ui.theme.performCookinHaptic

/**
 * Модификатор механики нажатий стиля Nothing OS:
 * Легкое пружинистое сжатие масштаба (scale: 0.97f, 120-150ms) и тактильный отклик (Haptic Feedback).
 */
fun Modifier.mechanicalClickable(
    enabled: Boolean = true,
    indication: androidx.compose.foundation.Indication? = null,
    hapticType: HapticFeedbackType? = com.aetnox.cooking.ui.theme.CookinHaptic.Tap,
    interactionSource: MutableInteractionSource? = null,
    onClick: () -> Unit
): Modifier = composed {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val pressProgress = com.aetnox.cooking.ui.theme.rememberPressProgress(source, enabled)

    this
        .graphicsLayer {
            val p = pressProgress.value
            scaleX = 1f - 0.07f * p
            scaleY = 1f - 0.07f * p
        }
        .clickable(
            interactionSource = source,
            indication = indication,
            enabled = enabled,
            onClick = {
                if (hapticType != null) haptic.performCookinHaptic(hapticType)
                onClick()
            }
        )
}
