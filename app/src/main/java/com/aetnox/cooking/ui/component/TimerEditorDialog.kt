package com.aetnox.cooking.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import com.aetnox.cooking.ui.theme.Button
import com.aetnox.cooking.ui.theme.TextButton
import com.aetnox.cooking.ui.theme.OutlinedButton
import com.aetnox.cooking.ui.theme.IconButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aetnox.cooking.domain.timer.RecipeTimer
import com.aetnox.cooking.domain.timer.TimerPhase
import com.aetnox.cooking.ui.theme.NdTokens
import com.aetnox.cooking.ui.theme.isNothingTheme
import com.aetnox.cooking.ui.theme.CookinHaptic
import com.aetnox.cooking.ui.theme.rememberExpressivePress
import com.aetnox.cooking.ui.util.AppLocaleManager
import kotlin.math.*

@Composable
fun TimerEditorDialog(
    initialTimer: RecipeTimer?,
    onDismiss: () -> Unit,
    onSave: (RecipeTimer) -> Unit
) {
    var phases by remember { mutableStateOf(initialTimer?.phases ?: listOf(TimerPhase(15, null))) }
    var currentPhaseIndex by remember { mutableIntStateOf(0) }

    val currentPhase = phases.getOrNull(currentPhaseIndex) ?: TimerPhase(15, null)
    val accentColor = if (isNothingTheme) NdTokens.AccentRed else MaterialTheme.colorScheme.primary
    val handleCoreColor = MaterialTheme.colorScheme.surface

    val nothing = isNothingTheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(if (nothing) NdTokens.CardRadius else 28.dp),
        color = if (nothing) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceVariant,
        border = if (nothing) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
        tonalElevation = if (nothing) 0.dp else 6.dp
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Phase selection pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val phaseHaptics = androidx.compose.ui.platform.LocalHapticFeedback.current
                phases.forEachIndexed { index, _ ->
                    val phaseSource = remember(index) { androidx.compose.foundation.interaction.MutableInteractionSource() }
                    val phasePress = rememberExpressivePress(
                        interactionSource = phaseSource,
                        enabled = true,
                        baseShape = CircleShape,
                        pressedCornerRadius = 10.dp,
                        pressedScale = 0.94f
                    )
                    Surface(
                        selected = index == currentPhaseIndex,
                        onClick = {
                            phaseHaptics.performHapticFeedback(CookinHaptic.Tap)
                            currentPhaseIndex = index
                        },
                        shape = phasePress.shape,
                        interactionSource = phaseSource,
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .then(phasePress.modifier),
                        color = if (index == currentPhaseIndex) accentColor else MaterialTheme.colorScheme.surface,
                        contentColor = if (index == currentPhaseIndex) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    ) {
                        Text(
                            text = "${AppLocaleManager.tr("Фаза", "Phase")} ${index + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                if (phases.size < 5) {
                    IconButton(
                        onClick = {
                            phases = phases + TimerPhase(15, null)
                            currentPhaseIndex = phases.size - 1
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Add Phase",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (phases.size > 1) {
                    IconButton(
                        onClick = {
                            val mutable = phases.toMutableList()
                            mutable.removeAt(currentPhaseIndex)
                            phases = mutable
                            currentPhaseIndex = currentPhaseIndex.coerceAtMost(phases.size - 1)
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Remove Phase",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Rotary Dial State & Controls
            var hours by remember(currentPhaseIndex) {
                mutableIntStateOf(currentPhase.timeMinutes / 60)
            }
            var dragAngle by remember(currentPhaseIndex) {
                mutableFloatStateOf(((currentPhase.timeMinutes % 60) / 60f) * 360f)
            }
            // Во время перетаскивания цифры обновляются мгновенно простым Text (tnum),
            // RollingNumberText работает только для нажатий +30 мин / +1 ч
            var isDragging by remember(currentPhaseIndex) { mutableStateOf(false) }

            @OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
            val scheme = MaterialTheme.motionScheme
            val animatedDragAngle by androidx.compose.animation.core.animateFloatAsState(
                targetValue = dragAngle,
                animationSpec = if (isDragging) {
                    androidx.compose.animation.core.snap()
                } else {
                    scheme.defaultSpatialSpec<Float>()
                },
                label = "animatedDragAngle"
            )

            val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)

            val updatedCurrentPhaseIndex by rememberUpdatedState(currentPhaseIndex)
            val updatedPhases by rememberUpdatedState(phases)

            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(220.dp)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(currentPhaseIndex) {
                            detectDragGestures(
                                onDragStart = { isDragging = true },
                                onDragEnd = { isDragging = false },
                                onDragCancel = { isDragging = false }
                            ) { change, _ ->
                                change.consume()
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val pos = change.position

                                // Angle from 12 o'clock (top): 0..360 deg
                                var angle = (atan2(pos.y - center.y, pos.x - center.x) * 180 / PI).toFloat() + 90f
                                if (angle < 0) angle += 360f

                                val prevAngle = dragAngle
                                dragAngle = angle

                                // Detect full rotation across top (12 o'clock)
                                if (prevAngle > 300f && angle < 60f) {
                                    hours = (hours + 1).coerceAtMost(12)
                                } else if (prevAngle < 60f && angle > 300f) {
                                    hours = (hours - 1).coerceAtLeast(0)
                                }

                                val minutes = ((angle / 360f) * 60f).roundToInt().coerceIn(0, 59)
                                var totalMin = hours * 60 + minutes
                                if (totalMin <= 0) totalMin = 1 // Min 1 minute

                                val list = updatedPhases.toMutableList()
                                val idx = updatedCurrentPhaseIndex
                                if (idx in list.indices) {
                                    list[idx] = list[idx].copy(timeMinutes = totalMin)
                                    phases = list
                                }
                            }
                        }
                ) {
                    val trackStrokeWidth = 24.dp.toPx()
                    val radius = (size.width / 2f) - (trackStrokeWidth / 2f) - 6.dp.toPx()

                    // Thick background track circle (slightly lighter/dimmer than surface background)
                    drawCircle(
                        color = trackColor,
                        radius = radius,
                        center = center,
                        style = Stroke(width = trackStrokeWidth)
                    )

                    // Thick active arc from 12 o'clock to the handle position
                    if (animatedDragAngle > 0.5f) {
                        drawArc(
                            color = accentColor,
                            startAngle = -90f,
                            sweepAngle = animatedDragAngle,
                            useCenter = false,
                            topLeft = Offset(center.x - radius, center.y - radius),
                            size = Size(radius * 2f, radius * 2f),
                            style = Stroke(width = trackStrokeWidth, cap = StrokeCap.Round)
                        )
                    }

                    // Handle ball centered exactly ON the radius and filling the ring thickness
                    val handleRadiusAngleRad = (animatedDragAngle - 90f) * (PI / 180f)
                    val handleX = center.x + radius * cos(handleRadiusAngleRad).toFloat()
                    val handleY = center.y + radius * sin(handleRadiusAngleRad).toFloat()
                    val handleCenter = Offset(handleX, handleY)

                    val ballRadius = (trackStrokeWidth / 2f) - 1.dp.toPx()

                    // Soft accent glow behind the handle
                    drawCircle(
                        color = accentColor.copy(alpha = 0.18f),
                        radius = ballRadius * 1.9f,
                        center = handleCenter
                    )
                    drawCircle(
                        color = accentColor.copy(alpha = 0.32f),
                        radius = ballRadius * 1.35f,
                        center = handleCenter
                    )

                    drawCircle(
                        color = accentColor,
                        radius = ballRadius,
                        center = handleCenter
                    )

                    // Inner core for readability on the thick ring
                    drawCircle(
                        color = handleCoreColor,
                        radius = ballRadius * 0.42f,
                        center = handleCenter
                    )
                }

                // Digital Time in center
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val totalMinutes = currentPhase.timeMinutes
                    val displayHours = totalMinutes / 60
                    val displayMins = totalMinutes % 60
                    val minLabel = AppLocaleManager.tr("мин", "min")
                    val hourLabel = AppLocaleManager.tr("ч", "h")

                    val mainTimeText = if (displayHours > 0) {
                        String.format(java.util.Locale.ROOT, "%02d:%02d", displayHours, displayMins)
                    } else {
                        "$displayMins $minLabel"
                    }

                    if (isDragging) {
                        // Мгновенное обновление без наложения/обрезки цифр при быстром вращении
                        Text(
                            text = mainTimeText,
                            color = MaterialTheme.colorScheme.onSurface,
                            style = androidx.compose.ui.text.TextStyle(
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.sp,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    } else {
                        com.aetnox.cooking.ui.theme.RollingNumberText(
                            text = mainTimeText,
                            color = MaterialTheme.colorScheme.onSurface,
                            style = androidx.compose.ui.text.TextStyle(
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.sp
                            )
                        )
                    }

                    if (displayHours > 0) {
                        val secondaryTimeText = "$displayHours $hourLabel $displayMins $minLabel"
                        if (isDragging) {
                            Text(
                                text = secondaryTimeText,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = androidx.compose.ui.text.TextStyle(
                                    fontSize = 13.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        } else {
                            com.aetnox.cooking.ui.theme.RollingNumberText(
                                text = secondaryTimeText,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = androidx.compose.ui.text.TextStyle(
                                    fontSize = 13.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Preset adjustment buttons (+30 мин, +1 ч)
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    30 to AppLocaleManager.tr("+30 мин", "+30 min"),
                    60 to AppLocaleManager.tr("+1 ч", "+1 h")
                ).forEach { (addMin, label) ->
                    OutlinedButton(
                        onClick = {
                            val totalMin = (currentPhase.timeMinutes + addMin).coerceAtMost(720)
                            hours = totalMin / 60
                            dragAngle = ((totalMin % 60) / 60f) * 360f
                            val updatedPhases = phases.toMutableList()
                            updatedPhases[currentPhaseIndex] = currentPhase.copy(timeMinutes = totalMin)
                            phases = updatedPhases
                        },
                        shape = CircleShape,
                        modifier = Modifier.height(34.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
                    ) {
                        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Phase name input
            OutlinedTextField(
                value = currentPhase.name ?: "",
                onValueChange = { name ->
                    val updated = phases.toMutableList()
                    updated[currentPhaseIndex] = currentPhase.copy(name = name.takeIf { it.isNotBlank() })
                    phases = updated
                },
                label = { Text(AppLocaleManager.tr("Название фазы (необязательно)", "Phase name (optional)")) },
                placeholder = { Text(AppLocaleManager.tr("напр. Запекание, Варка", "e.g. Baking, Boiling")) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentColor,
                    focusedLabelColor = accentColor
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text(AppLocaleManager.tr("Отмена", "Cancel"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Button(
                    onClick = { onSave(RecipeTimer(phases)) },
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    shape = CircleShape
                ) {
                    Text(
                        text = AppLocaleManager.tr("Сохранить", "Save"),
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
