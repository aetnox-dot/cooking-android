package com.aetnox.cooking.ui.component

import com.aetnox.cooking.ui.theme.cookinSharedOverlay
import com.aetnox.cooking.ui.theme.expressivePress
import com.aetnox.cooking.ui.theme.recipeChromeMotion
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import com.aetnox.cooking.ui.theme.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.outlined.Restaurant
import com.aetnox.cooking.ui.theme.NdTokens
import com.aetnox.cooking.ui.theme.isNothingTheme
import com.aetnox.cooking.ui.util.ActiveCookingManager
import com.aetnox.cooking.ui.util.AppLocaleManager
import com.aetnox.cooking.ui.viewmodel.StepTimerParser

@OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
@Composable
fun ActiveCookingTicker(
    onNavigateToCookMode: (Long, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sessionsMap by ActiveCookingManager.activeSessionsMap
    val navigation = com.aetnox.cooking.ui.theme.LocalCookinAnimatedVisibilityScope.current?.transition
    val shared = com.aetnox.cooking.ui.theme.LocalCookinSharedTransitionScope.current
    val settled = shared?.isTransitionActive != true && (navigation == null || (!navigation.isRunning &&
        navigation.currentState == androidx.compose.animation.EnterExitState.Visible &&
        navigation.targetState == androidx.compose.animation.EnterExitState.Visible))
    // Navigation disposes the list after exit. Restore its previous ticker membership on
    // return, not the newly-created cooking session: otherwise the card's target jumps.
    var displayedIds by androidx.compose.runtime.saveable.rememberSaveable {
        androidx.compose.runtime.mutableStateOf(sessionsMap.keys.toList())
    }
    var displayedSessions by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(displayedIds.mapNotNull { sessionsMap[it] })
    }
    androidx.compose.runtime.LaunchedEffect(settled, sessionsMap) {
        if (settled) {
            displayedIds = sessionsMap.keys.toList()
            displayedSessions = sessionsMap.values.toList()
        }
    }
    val liveSessions = displayedSessions
    // Keep the last frame alive while AnimatedVisibility finishes its exit.
    var retainedSessions by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(liveSessions)
    }
    androidx.compose.runtime.SideEffect {
        if (liveSessions.isNotEmpty()) retainedSessions = liveSessions
    }
    val sessionsList = liveSessions.ifEmpty { retainedSessions }

    AnimatedVisibility(
        visible = liveSessions.isNotEmpty(),
        enter = com.aetnox.cooking.ui.theme.cookinExpandIn(),
        exit = com.aetnox.cooking.ui.theme.cookinCollapseOut(),
        // Как и остальной хром списка: рисуется в overlay выше летящей карточки рецепта
        modifier = modifier
            .cookinSharedOverlay(zIndexInOverlay = 2f)
            .recipeChromeMotion(
                fromTop = true,
                flightHidden = com.aetnox.cooking.ui.theme.LocalCookinFlightHidden.current
            )
    ) {
        if (sessionsList.isNotEmpty()) {
            val pagerState = rememberPagerState(initialPage = 0, pageCount = { sessionsList.size })

            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalPager(
                    state = pagerState,
                    key = { sessionsList[it].recipeId },
                    modifier = Modifier.fillMaxWidth()
                ) { page ->
                    val session = sessionsList.getOrNull(page) ?: return@HorizontalPager
                    val runningTimers = session.activeTimers.values.filter { it.isRunning || it.isFinished }
                    val activeTimer = runningTimers.firstOrNull { it.isRunning } ?: runningTimers.firstOrNull()
                    val isNothing = isNothingTheme

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .expressivePress(pressedScale = 0.97f)
                            .clickable { onNavigateToCookMode(session.recipeId, session.recipeTitle) },
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        shape = RoundedCornerShape(NdTokens.CardRadius),
                        border = if (isNothing) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                        elevation = CardDefaults.cardElevation(defaultElevation = if (isNothing) 0.dp else 4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Restaurant,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(8.dp).size(20.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = session.recipeTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    val stepSubtitle = if (session.activeStepIndex == 0) {
                                        AppLocaleManager.tr("Подготовка ингредиентов", "Ingredients preparation")
                                    } else {
                                        AppLocaleManager.tr("Шаг ${session.activeStepIndex} из ${session.totalSteps}", "Step ${session.activeStepIndex} of ${session.totalSteps}")
                                    }

                                    Text(
                                        text = stepSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // TIMER TICKER CHIP
                            activeTimer?.let { timer ->
                                val chipBg by androidx.compose.animation.animateColorAsState(
                                    targetValue = if (timer.isFinished) MaterialTheme.colorScheme.errorContainer
                                    else MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                    label = "tickerChipBg"
                                )
                                val chipIconTint by androidx.compose.animation.animateColorAsState(
                                    targetValue = if (timer.isFinished) MaterialTheme.colorScheme.onErrorContainer
                                    else if (isNothing) NdTokens.AccentRed
                                    else MaterialTheme.colorScheme.primary,
                                    label = "tickerChipIconTint"
                                )
                                val chipTextColor by androidx.compose.animation.animateColorAsState(
                                    targetValue = if (timer.isFinished) MaterialTheme.colorScheme.onErrorContainer
                                    else MaterialTheme.colorScheme.onSurface,
                                    label = "tickerChipTextColor"
                                )
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = chipBg,
                                    border = if (isNothing) BorderStroke(1.dp, if (timer.isFinished || timer.isRunning) NdTokens.AccentRed.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant) else null,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Timer,
                                            contentDescription = null,
                                            tint = chipIconTint,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (timer.isFinished) AppLocaleManager.tr("Готово!", "Done!") else StepTimerParser.formatTime(timer.secondsRemaining),
                                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Bold,
                                            color = chipTextColor
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        IconButton(
                                            onClick = {
                                                ActiveCookingManager.startOrPauseTimer(
                                                    context,
                                                    session.recipeId,
                                                    timer.stepNumber,
                                                    timer.totalSeconds,
                                                    timer.label
                                                )
                                            },
                                            modifier = Modifier.size(NdTokens.CompactTouch)
                                        ) {
                                            Icon(
                                                imageVector = if (timer.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = AppLocaleManager.tr("Пауза/Старт", "Pause/Start"),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            IconButton(
                                onClick = { ActiveCookingManager.clearSession(context, session.recipeId) },
                                modifier = Modifier.size(NdTokens.CompactTouch)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = AppLocaleManager.tr("Скрыть", "Dismiss"),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                if (sessionsList.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        sessionsList.indices.forEach { index ->
                            val isSelected = pagerState.currentPage == index
                            val dotWidth by androidx.compose.animation.core.animateDpAsState(
                                targetValue = if (isSelected) 14.dp else 5.dp,
                                label = "tickerDotWidth"
                            )
                            val dotColor by androidx.compose.animation.animateColorAsState(
                                targetValue = if (isSelected) {
                                    if (isNothingTheme) NdTokens.AccentRed else MaterialTheme.colorScheme.primary
                                } else MaterialTheme.colorScheme.outlineVariant,
                                label = "tickerDotColor"
                            )
                            Surface(
                                shape = CircleShape,
                                color = dotColor,
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .size(width = dotWidth, height = 5.dp)
                            ) {}
                        }
                    }
                }
            }
        }
    }
}
