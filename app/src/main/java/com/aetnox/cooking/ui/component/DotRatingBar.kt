package com.aetnox.cooking.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import com.aetnox.cooking.ui.theme.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.aetnox.cooking.ui.theme.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aetnox.cooking.ui.theme.NdTokens
import com.aetnox.cooking.ui.theme.isNothingTheme
import com.aetnox.cooking.ui.util.AppLocaleManager

/**
 * Матричный рейтинг в виде 5 точек (••••• / •••◦◦).
 * Отображает 5 кругов-точек. При нажатии (если interactive = true) позволяет выбрать оценку 1..5.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DotRatingBar(
    rating: Int,
    modifier: Modifier = Modifier,
    maxRating: Int = 5,
    dotSize: Dp = 10.dp,
    activeColor: Color? = null,
    inactiveColor: Color? = null,
    interactive: Boolean = false,
    showNumericLabel: Boolean = false,
    onRatingSelected: ((Int) -> Unit)? = null
) {
    val isNothing = isNothingTheme
    val effectiveActiveColor = activeColor ?: if (isNothing) NdTokens.AccentRed else MaterialTheme.colorScheme.primary
    val effectiveInactiveColor = inactiveColor ?: MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 1..maxRating) {
            val isFilled = i <= rating
            val dotColor = if (isFilled) effectiveActiveColor else effectiveInactiveColor
            
            var targetScale by remember { androidx.compose.runtime.mutableStateOf(1f) }
            val scheme = MaterialTheme.motionScheme
            val animatedScale by androidx.compose.animation.core.animateFloatAsState(
                targetValue = targetScale,
                animationSpec = scheme.fastSpatialSpec<Float>(),
                label = "scale"
            )
            
            androidx.compose.runtime.LaunchedEffect(rating) {
                if (interactive && isFilled) {
                    kotlinx.coroutines.delay((i * 25).toLong())
                    targetScale = 1.3f
                    kotlinx.coroutines.delay(100)
                    targetScale = 1f
                }
            }

            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .size(dotSize)
                    .graphicsLayer(
                        scaleX = animatedScale,
                        scaleY = animatedScale
                    )
                    .then(
                        if (interactive && onRatingSelected != null) {
                            Modifier.clickable(
                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                indication = null
                            ) {
                                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                onRatingSelected(i) 
                            }
                        } else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.foundation.Canvas(modifier = Modifier.size(dotSize)) {
                    if (isFilled) {
                        drawCircle(color = dotColor)
                    } else {
                        drawCircle(
                            color = dotColor,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
                        )
                    }
                }
            }
        }
        if (showNumericLabel) {
            Text(
                text = "$rating/$maxRating",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 2.dp)
            )
        }
    }
}

/**
 * Интерактивный диалог голосования (1..5 точек).
 */
@Composable
fun RateRecipeDialog(
    currentRating: Int,
    onDismiss: () -> Unit,
    onRateSubmitted: (Int) -> Unit
) {
    var selectedScore by remember { mutableIntStateOf(if (currentRating in 1..5) currentRating else 5) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = AppLocaleManager.tr("Оценить рецепт", "Rate Recipe"),
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Row(
                modifier = Modifier
                    .padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DotRatingBar(
                    rating = selectedScore,
                    dotSize = 24.dp,
                    interactive = true,
                    onRatingSelected = { selectedScore = it }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onRateSubmitted(selectedScore)
                    onDismiss()
                }
            ) {
                Text(AppLocaleManager.tr("Оценить", "Submit"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(AppLocaleManager.tr("Отмена", "Cancel"))
            }
        }
    )
}
