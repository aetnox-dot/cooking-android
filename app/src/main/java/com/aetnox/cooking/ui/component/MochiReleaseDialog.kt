package com.aetnox.cooking.ui.component

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.aetnox.cooking.ui.theme.Button
import com.aetnox.cooking.ui.theme.Dialog
import com.aetnox.cooking.ui.theme.IconButton
import com.aetnox.cooking.ui.theme.cookinDialogEntrance
import com.aetnox.cooking.ui.theme.isNothingTheme
import com.aetnox.cooking.ui.util.AppLocaleManager
import kotlinx.coroutines.launch

object MochiReleaseTracker {
    private const val PREFS_NAME = "cooking_prefs"
    private const val KEY_SEEN_2_0_0_RC = "seen_whats_new_2_0_0_rc"

    fun hasSeenReleaseDialog(context: Context): Boolean {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_SEEN_2_0_0_RC, false)
    }

    fun markReleaseDialogSeen(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SEEN_2_0_0_RC, true)
            .apply()
    }
}

private data class ReleaseFeatureItem(
    val icon: ImageVector,
    val titleRu: String,
    val titleEn: String,
    val subtitleRu: String,
    val subtitleEn: String,
    val drawableRes: Int? = null
)

private val RELEASE_FEATURES = listOf(
    ReleaseFeatureItem(
        icon = Icons.Default.AutoAwesome,
        drawableRes = com.aetnox.cooking.R.drawable.ic_mochi_ai,
        titleRu = "ИИ-су-шеф и «Разбор полётов»",
        titleEn = "AI Sous-Chef & Post-Cook Debrief",
        subtitleRu = "Ассистент в готовке, подбор замен продуктов, таймеры и автоправка рецепта в одно касание.",
        subtitleEn = "In-cook assistant chat, ingredient swaps, timer advice, and one-tap recipe fixes."
    ),
    ReleaseFeatureItem(
        icon = Icons.Default.Search,
        titleRu = "Двухфазный ИИ-поиск и оцифровка",
        titleEn = "Two-Phase AI Search & Digitizer",
        subtitleRu = "Поиск по своей книге и облаку с подбором меню, а также авторазбор рецептов из текста и фото.",
        subtitleEn = "Hybrid local + cloud AI search, menu planning, and automatic recipe parsing from text or photos."
    ),
    ReleaseFeatureItem(
        icon = Icons.Default.Translate,
        titleRu = "Офлайн ИИ-перевод HY-MT и ML Kit",
        titleEn = "Offline HY-MT & ML Kit Translation",
        subtitleRu = "Локальная нейросеть GGUF и языковые пакеты с сохранением умных ссылок и граммовок.",
        subtitleEn = "On-device GGUF neural translation and language packs keeping ingredient links and units intact."
    ),
    ReleaseFeatureItem(
        icon = Icons.Default.Timer,
        titleRu = "Режим готовки и мульти-таймеры",
        titleEn = "Chef Mode & Multi-Timers",
        subtitleRu = "Пошаговая готовка, живой пересчёт порций, конвертер плотностей и догон таймеров после перезапуска.",
        subtitleEn = "Step-by-step cook view, dynamic servings scaler, density converter, and reboot-safe timers."
    ),
    ReleaseFeatureItem(
        icon = Icons.Default.Mic,
        titleRu = "Hands-Free голос и видео-плеер",
        titleEn = "Hands-Free Voice & Video Viewer",
        subtitleRu = "Голосовое управление («Кукин, дальше / озвучь / таймер / стоп») и видео-шаги на ExoPlayer.",
        subtitleEn = "Voice-driven cooking commands with spoken steps and Media3 ExoPlayer video instructions."
    ),
    ReleaseFeatureItem(
        icon = Icons.Default.MenuBook,
        titleRu = "Книга рецептов, корзина и печать",
        titleEn = "Recipe Book, Cart & A4 Print",
        subtitleRu = "Мгновенный FTS-поиск, 5 статусов, черновики, умная корзина покупок и печать A4 / Eco.",
        subtitleEn = "Instant FTS search, 5 recipe statuses, quick drafts, smart shopping cart, and clean A4/Eco print."
    ),
    ReleaseFeatureItem(
        icon = Icons.Default.CloudDone,
        titleRu = "Google Диск с фото и JSON-бэкапы",
        titleEn = "Google Drive Photo Sync & JSON",
        subtitleRu = "Дельта-синк рецептов, фото и обложек подборок, ZIP-архивы, выборочное восстановление и JSON.",
        subtitleEn = "Delta sync with photos & collection covers, ZIP snapshots, selective restore, and JSON export."
    ),
    ReleaseFeatureItem(
        icon = Icons.Default.Explore,
        titleRu = "Облачный Хаб, подборки и авторы",
        titleEn = "Cloud Hub, Collections & Authors",
        subtitleRu = "Каталог сообщества, публикация, доступ по 10-значному коду, любимые авторы и оценки.",
        subtitleEn = "Community catalog, sharing via 10-digit code, favorite authors without spam, and ratings."
    ),
    ReleaseFeatureItem(
        icon = Icons.Default.Devices,
        titleRu = "Адаптивный UI и стиль Nothing OS",
        titleEn = "Adaptive UI & Nothing OS Style",
        subtitleRu = "Раскладки для планшетов и раскладушек (Tabletop), 10 тем, шрифты NDot и 4 иконки приложения.",
        subtitleEn = "Tablet & foldable Tabletop layouts, 10 dynamic themes, NDot typography, and 4 launcher icons."
    ),
    ReleaseFeatureItem(
        icon = Icons.Default.Security,
        titleRu = "Аккаунт Google, DoH и локализация",
        titleEn = "Google Auth, DoH & Localization",
        subtitleRu = "Вход через Google, свой ключ Gemini API, DNS-over-HTTPS, центр уведомлений и полная RU/EN локаль.",
        subtitleEn = "Google Sign-In, custom Gemini API key, DoH networking, notification center, and full RU/EN UI."
    )
)

@Composable
fun MochiReleaseDialog(
    onDismiss: () -> Unit
) {
    val isNothing = isNothingTheme
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var timeSec by remember { mutableFloatStateOf(0f) }
    var replayGeneration by remember { mutableIntStateOf(0) }

    LaunchedEffect(replayGeneration) {
        timeSec = 0f
        repeat(2) { withFrameNanos {} }
        if (replayGeneration == 0) {
            kotlinx.coroutines.delay(180L)
        }
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.033f)
                    timeSec += dt
                }
                lastNanos = frameNanos
            }
        }
    }

    val squishAnim = remember { Animatable(0f) }

    val dialogBg = if (isNothing) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainerLow
    val dialogBorder = if (isNothing) {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
                .heightIn(max = 760.dp)
                .cookinDialogEntrance(),
            shape = RoundedCornerShape(28.dp),
            color = dialogBg,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, dialogBorder),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                // Компактная шапка: заголовок по левому краю + кнопка закрытия справа
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = AppLocaleManager.tr(
                                "Добро пожаловать",
                                "Welcome"
                            ),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Cookin 2.0.0 Mochi",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isNothing) Color(0xFFD71921) else MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = AppLocaleManager.tr("Закрыть", "Close")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Закреплённая сверху бесшовная 2D-анимация (при скролле остаётся на месте)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(1.dp, dialogBorder, RoundedCornerShape(22.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch {
                                squishAnim.snapTo(1f)
                                squishAnim.animateTo(
                                    0f,
                                    animationSpec = spring(
                                        dampingRatio = 0.35f,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    MochiAssemblyAnimation(
                        timeSec = timeSec,
                        squishFactor = squishAnim.value,
                        isNothingTheme = false, // Отключена тёмная тема анимации по просьбе
                        modifier = Modifier.fillMaxSize()
                    )

                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            replayGeneration++
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(1.dp, dialogBorder),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = AppLocaleManager.tr("Начать заново", "Replay"),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Прокручиваемый список «Что нового»
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = AppLocaleManager.tr("Что нового", "What's New"),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )

                    RELEASE_FEATURES.forEach { item ->
                        MochiFeatureRow(
                            icon = item.icon,
                            drawableRes = item.drawableRes,
                            title = AppLocaleManager.tr(item.titleRu, item.titleEn),
                            subtitle = AppLocaleManager.tr(item.subtitleRu, item.subtitleEn),
                            isNothing = isNothing
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Закреплённая внизу кнопка «Продолжить»
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape
                ) {
                    Text(
                        text = AppLocaleManager.tr("Продолжить", "Continue"),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun MochiFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isNothing: Boolean,
    drawableRes: Int? = null
) {
    val cardColor = if (isNothing) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val iconBg = if (isNothing) {
        Color(0xFFD71921).copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val iconTint = if (isNothing) {
        Color(0xFFD71921)
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(cardColor)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            if (drawableRes != null) {
                MochiAiIcon(size = 22.dp)
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = iconTint
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
