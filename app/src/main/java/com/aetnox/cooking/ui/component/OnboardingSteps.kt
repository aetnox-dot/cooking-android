package com.aetnox.cooking.ui.component

import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SoupKitchen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aetnox.cooking.data.local.AppSettings
import com.aetnox.cooking.data.local.AppSettingsManager
import com.aetnox.cooking.data.local.AppThemeStyle
import com.aetnox.cooking.ui.theme.AppTheme
import com.aetnox.cooking.ui.theme.Button
import com.aetnox.cooking.ui.theme.CookinHaptic
import com.aetnox.cooking.ui.theme.CookinLoadingIndicator
import com.aetnox.cooking.ui.theme.FilledTonalButton
import com.aetnox.cooking.ui.theme.NdTokens
import com.aetnox.cooking.ui.theme.OutlinedButton
import com.aetnox.cooking.ui.theme.ThemeManager
import com.aetnox.cooking.ui.theme.expressivePress
import com.aetnox.cooking.ui.theme.isNothingTheme
import com.aetnox.cooking.ui.util.AppLanguage
import com.aetnox.cooking.ui.util.AppLocaleManager
import com.aetnox.cooking.ui.viewmodel.BackupUiState
import com.aetnox.cooking.ui.viewmodel.BackupViewModel
import kotlinx.coroutines.launch

// ─── Шаг 1: Язык и вид ───────────────────────────────────────────────────────

@Composable
internal fun OnboardingWelcomeStep(
    appSettings: AppSettings
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val currentAppLang = AppLocaleManager.currentLanguage.value

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = AppLocaleManager.tr("Язык интерфейса", "App language"),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AppLanguage.entries.forEach { lang ->
                val selected = currentAppLang == lang
                val borderColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    label = "onboardingLangBorder"
                )
                val bgColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                    label = "onboardingLangBg"
                )

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = bgColor,
                    border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .expressivePress(pressedScale = 0.96f)
                        .clickable {
                            haptic.performHapticFeedback(CookinHaptic.Tap)
                            if (currentAppLang != lang) {
                                AppLocaleManager.setLanguage(context, lang)
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (lang == AppLanguage.RUSSIAN) "🇷🇺" else "🇬🇧",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = if (lang == AppLanguage.RUSSIAN) "Русский" else "English",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = AppLocaleManager.tr("Стиль оформления", "Look & feel"),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val isNothingSelected = appSettings.themeStyle == AppThemeStyle.NOTHING
            OnboardingStyleChoiceCard(
                title = AppLocaleManager.tr("Классика", "Classic"),
                subtitle = AppLocaleManager.tr("Тёплые карточки Mochi", "Warm Mochi cards"),
                selected = !isNothingSelected,
                onClick = {
                    haptic.performHapticFeedback(CookinHaptic.Tap)
                    ThemeManager.setTheme(context, AppTheme.MOCHI)
                    scope.launch { AppSettingsManager.setThemeStyle(context, AppThemeStyle.MATERIAL3) }
                },
                modifier = Modifier.weight(1f)
            )
            OnboardingStyleChoiceCard(
                title = "Nothing OS",
                subtitle = AppLocaleManager.tr("Контраст и монохром", "High-contrast dark"),
                selected = isNothingSelected,
                onClick = {
                    haptic.performHapticFeedback(CookinHaptic.Tap)
                    ThemeManager.setTheme(context, AppTheme.NOTHING)
                    scope.launch { AppSettingsManager.setThemeStyle(context, AppThemeStyle.NOTHING) }
                },
                modifier = Modifier.weight(1f)
            )
        }

        Text(
            text = AppLocaleManager.tr(
                "Остальные темы, шрифты и перевод рецептов можно настроить позже в Настройках.",
                "More themes, fonts, and recipe translation are available anytime in Settings."
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun OnboardingStyleChoiceCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        label = "styleChoiceBorder"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
        label = "styleChoiceBg"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .expressivePress(pressedScale = 0.96f)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ─── Шаг 2: 3 простые суперсилы ─────────────────────────────────────────────

@Composable
internal fun OnboardingBasicsStep() {
    val accentColor = if (isNothingTheme) NdTokens.AccentRed else MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OnboardingSimpleFeatureCard(
            icon = Icons.Default.AddCircleOutline,
            accent = accentColor,
            title = AppLocaleManager.tr("Добавляй как удобно", "Save recipes effortlessly"),
            description = AppLocaleManager.tr(
                "Создай вручную, вставь текст из интернета или просто сфотографируй рецепт — приложение само разложит его по полочкам.",
                "Write from scratch, paste text from the web, or snap a photo — Cookin neatly organizes ingredients and steps."
            )
        )
        OnboardingSimpleFeatureCard(
            icon = Icons.Default.SoupKitchen,
            accent = MaterialTheme.colorScheme.secondary,
            title = AppLocaleManager.tr("Готовь без суеты", "Cook step-by-step"),
            description = AppLocaleManager.tr(
                "Крупные шаги, таймеры прямо в тексте и мгновенный пересчёт ингредиентов на нужное число порций.",
                "Clear step-by-step view, tappable timers built into steps, and instant serving scaling."
            )
        )
        OnboardingSimpleFeatureCard(
            icon = Icons.Default.ShoppingCart,
            accent = MaterialTheme.colorScheme.tertiary,
            title = AppLocaleManager.tr("Покупки и идеи в одном месте", "Groceries & community"),
            description = AppLocaleManager.tr(
                "Отправляй продукты из рецептов в Корзину в один тап, а новые идеи ищи в Облаке.",
                "Send recipe ingredients to your Cart in one tap, and discover community dishes in Cloud."
            )
        )
    }
}

@Composable
private fun OnboardingSimpleFeatureCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    description: String
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ─── Шаг 3: Финал и быстрый старт ────────────────────────────────────────────

@Composable
internal fun OnboardingReadyStep(
    backupViewModel: BackupViewModel?,
    backupUiState: BackupUiState,
    onStartTour: () -> Unit,
    onOpenSampleRecipe: () -> Unit,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val session = backupUiState.userSession
    val isSignedIn = session.isGoogleAccount && session.accountId.isNotBlank()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Компактный опциональный блок входа через Google
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = if (isSignedIn) Icons.Default.CheckCircle else Icons.Default.CloudQueue,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isSignedIn) {
                            AppLocaleManager.tr("Google подключён", "Google connected")
                        } else {
                            AppLocaleManager.tr("Облако и синхронизация", "Cloud & sync (optional)")
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isSignedIn) {
                            session.googleEmail.orEmpty().ifBlank { session.accountId }
                        } else {
                            AppLocaleManager.tr(
                                "Все рецепты работают и без входа. Аккаунт можно подключить позже в Настройках.",
                                "Everything works offline too. You can connect Google later in Settings."
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!isSignedIn && backupViewModel != null) {
                    if (backupUiState.isGoogleSigningIn) {
                        CookinLoadingIndicator(modifier = Modifier.size(24.dp))
                    } else {
                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(CookinHaptic.Tap)
                                backupViewModel.signInWithGoogle(
                                    context = context,
                                    onError = { err -> Toast.makeText(context, err, Toast.LENGTH_LONG).show() }
                                )
                            },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(AppLocaleManager.tr("Войти", "Sign in"), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Главный призыв — короткий живой тур прямо по главному экрану
        Button(
            onClick = {
                haptic.performHapticFeedback(CookinHaptic.Tap)
                onStartTour()
            },
            shape = CircleShape,
            contentPadding = PaddingValues(vertical = 14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Explore, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = AppLocaleManager.tr("Показать, где что на экране", "Show me around the app"),
                fontWeight = FontWeight.Bold
            )
        }

        FilledTonalButton(
            onClick = {
                haptic.performHapticFeedback(CookinHaptic.Tap)
                onOpenSampleRecipe()
            },
            shape = CircleShape,
            contentPadding = PaddingValues(vertical = 12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = AppLocaleManager.tr("Открыть демо-рецепт", "Try sample recipe"),
                fontWeight = FontWeight.SemiBold
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .clickable {
                    haptic.performHapticFeedback(CookinHaptic.Tap)
                    onFinish()
                }
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = AppLocaleManager.tr("Сразу в книгу рецептов", "Go straight to cookbook"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
