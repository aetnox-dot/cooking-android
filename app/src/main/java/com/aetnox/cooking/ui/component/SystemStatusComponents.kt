package com.aetnox.cooking.ui.component

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aetnox.cooking.data.database.AppDatabase
import com.aetnox.cooking.data.remote.AppStartupManager
import com.aetnox.cooking.data.remote.model.ServerAnnouncementDto
import com.aetnox.cooking.ui.theme.AlertDialog
import com.aetnox.cooking.ui.theme.Button
import com.aetnox.cooking.ui.theme.NdTokens
import com.aetnox.cooking.ui.theme.TextButton
import com.aetnox.cooking.ui.theme.cookinCollapseOut
import com.aetnox.cooking.ui.theme.cookinExpandIn
import com.aetnox.cooking.ui.theme.expressivePress
import com.aetnox.cooking.ui.theme.isNothingTheme
import com.aetnox.cooking.ui.util.AppLocaleManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MaintenanceDialog(
    message: String,
    onDismiss: () -> Unit,
    onOpenMessages: (() -> Unit)? = null
) {
    val nothing = isNothingTheme
    val fallbackText = AppLocaleManager.tr(
        "На сервере ведутся плановые технические работы. Облачный каталог и синхронизация временно недоступны. Локальные рецепты и готовка работают в штатном режиме.",
        "Server is undergoing scheduled maintenance. Cloud catalog and sync are temporarily unavailable. Local recipes and cooking remain fully functional."
    )
    val displayBody = if (message.isNotBlank() && message != AppLocaleManager.tr("Технические работы", "Maintenance")) {
        message
    } else {
        fallbackText
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = if (nothing) RoundedCornerShape(24.dp) else androidx.compose.material3.AlertDialogDefaults.shape,
        containerColor = if (nothing) MaterialTheme.colorScheme.surfaceContainerLow else androidx.compose.material3.AlertDialogDefaults.containerColor,
        tonalElevation = if (nothing) 0.dp else androidx.compose.material3.AlertDialogDefaults.TonalElevation,
        icon = {
            Icon(
                imageVector = Icons.Default.Build,
                contentDescription = null,
                modifier = Modifier.size(36.dp),
                tint = if (nothing) NdTokens.AccentRed else MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = if (nothing) {
                    AppLocaleManager.tr("ТЕХНИЧЕСКИЕ РАБОТЫ", "SERVER MAINTENANCE")
                } else {
                    AppLocaleManager.tr("🛠 Технические работы на сервере", "🛠 Server Maintenance")
                },
                style = if (nothing) {
                    TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 18.sp, letterSpacing = 1.2.sp)
                } else {
                    MaterialTheme.typography.headlineSmall
                },
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Text(
                text = displayBody,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = CircleShape
            ) {
                Text(AppLocaleManager.tr("Понятно", "Got it"))
            }
        },
        dismissButton = if (onOpenMessages != null) {
            {
                TextButton(onClick = onOpenMessages) {
                    Text(AppLocaleManager.tr("Сообщения", "Messages"))
                }
            }
        } else null
    )
}

@Composable
fun AnnouncementDialog(
    announcement: ServerAnnouncementDto,
    onDismiss: () -> Unit,
    onOpenMessages: () -> Unit
) {
    val nothing = isNothingTheme
    val isWarning = announcement.type.equals("warning", ignoreCase = true)
    val accentColor = when {
        isWarning && nothing -> NdTokens.AccentRed
        isWarning -> MaterialTheme.colorScheme.error
        nothing -> NdTokens.AccentRed
        else -> MaterialTheme.colorScheme.primary
    }
    val dateStr = remember(announcement.createdAt) {
        val rawTs = announcement.createdAt ?: 0L
        if (rawTs > 0L) {
            val ms = if (rawTs < 10_000_000_000L) rawTs * 1000L else rawTs
            SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(ms))
        } else null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = if (nothing) RoundedCornerShape(24.dp) else androidx.compose.material3.AlertDialogDefaults.shape,
        containerColor = if (nothing) MaterialTheme.colorScheme.surfaceContainerLow else androidx.compose.material3.AlertDialogDefaults.containerColor,
        tonalElevation = if (nothing) 0.dp else androidx.compose.material3.AlertDialogDefaults.TonalElevation,
        icon = {
            Icon(
                imageVector = if (isWarning) Icons.Outlined.Warning else Icons.Default.Notifications,
                contentDescription = null,
                modifier = Modifier.size(34.dp),
                tint = accentColor
            )
        },
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = if (nothing) 0.16f else 0.14f),
                    border = if (nothing) BorderStroke(1.dp, accentColor.copy(alpha = 0.7f)) else null
                ) {
                    Text(
                        text = if (isWarning) {
                            AppLocaleManager.tr("ВАЖНОЕ СООБЩЕНИЕ", "IMPORTANT NOTICE")
                        } else {
                            AppLocaleManager.tr("СООБЩЕНИЕ ОТ СЕРВЕРА", "SERVER ANNOUNCEMENT")
                        },
                        style = TextStyle(
                            fontFamily = if (nothing) FontFamily.Monospace else FontFamily.Default,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = if (nothing) 1.0.sp else 0.4.sp
                        ),
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = if (nothing) announcement.title.uppercase() else announcement.title,
                    style = if (nothing) {
                        TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 17.sp, letterSpacing = 1.0.sp)
                    } else {
                        MaterialTheme.typography.titleLarge
                    },
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = announcement.body,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!dateStr.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = dateStr,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = CircleShape
            ) {
                Text(AppLocaleManager.tr("Понятно", "Got it"))
            }
        },
        dismissButton = {
            TextButton(onClick = onOpenMessages) {
                Text(AppLocaleManager.tr("Все сообщения", "All messages"))
            }
        }
    )
}

/**
 * Компактный живой баннер активных техработ или непрочитанного серверного объявления.
 * Нажатие открывает центр сообщений (`NotificationHistorySheet`).
 */
@Composable
fun ServerStatusBanner(
    onOpenMessages: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current.applicationContext
    val startupState by AppStartupManager.startupState.collectAsState()
    val notifications by remember(context) {
        AppDatabase.getInstance(context).serverNotificationDao().getAllNotifications()
    }.collectAsState(initial = emptyList())

    val downModules = AppStartupManager.downModules()
    val hasMaintenance = startupState.isMaintenance || downModules.isNotEmpty()
    val activeAnn = startupState.activeAnnouncement
    val hasUnreadActiveAnn = activeAnn != null && notifications.any { it.id == activeAnn.id && !it.isRead }
    val showBanner = hasMaintenance || hasUnreadActiveAnn

    AnimatedVisibility(
        visible = showBanner,
        enter = cookinExpandIn(),
        exit = cookinCollapseOut(),
        modifier = modifier
    ) {
    if (showBanner) {
    val nothing = isNothingTheme
    val isWarning = hasMaintenance || activeAnn?.type.equals("warning", ignoreCase = true)
    val accentColor = when {
        nothing && isWarning -> NdTokens.AccentRed
        isWarning -> MaterialTheme.colorScheme.error
        nothing -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.primary
    }
    val containerColor = when {
        nothing -> MaterialTheme.colorScheme.surfaceContainerLow
        hasMaintenance -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
        isWarning -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
        else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
    }
    val contentColor = when {
        nothing -> MaterialTheme.colorScheme.onSurface
        hasMaintenance || isWarning -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }
    val border = if (nothing) {
        BorderStroke(1.dp, if (isWarning) NdTokens.AccentRed.copy(alpha = 0.75f) else MaterialTheme.colorScheme.outlineVariant)
    } else null

    val titleText: String
    val subtitleText: String
    if (hasMaintenance) {
        titleText = if (startupState.isMaintenance) {
            AppLocaleManager.tr("Технические работы на сервере", "Server maintenance")
        } else {
            val names = downModules.joinToString(", ") { AppStartupManager.moduleTitle(it) }
            AppLocaleManager.tr("Техработы: ", "Maintenance: ") + names
        }
        subtitleText = startupState.maintenanceMessage.ifBlank {
            AppLocaleManager.tr("Нажмите, чтобы открыть сообщения", "Tap to view messages")
        }
    } else {
        titleText = activeAnn!!.title.ifBlank {
            AppLocaleManager.tr("Сообщение от сервера", "Server message")
        }
        subtitleText = activeAnn.body
    }

    Surface(
        shape = RoundedCornerShape(if (nothing) NdTokens.InnerRadius else 16.dp),
        color = containerColor,
        border = border,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .expressivePress(pressedScale = 0.98f)
            .clickable(onClick = onOpenMessages)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (hasMaintenance) Icons.Default.Build else if (isWarning) Icons.Outlined.Warning else Icons.Default.Notifications,
                contentDescription = null,
                tint = if (nothing) accentColor else contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (nothing) titleText.uppercase() else titleText,
                    style = if (nothing) {
                        TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 0.7.sp)
                    } else {
                        MaterialTheme.typography.labelLarge
                    },
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitleText.isNotBlank()) {
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (nothing) MaterialTheme.colorScheme.onSurfaceVariant else contentColor.copy(alpha = 0.9f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = CircleShape,
                color = if (nothing) accentColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                border = if (nothing) BorderStroke(1.dp, accentColor.copy(alpha = 0.6f)) else null
            ) {
                Text(
                    text = AppLocaleManager.tr("Открыть", "Open"),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (nothing) accentColor else contentColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
    }
    }
}

@Composable
fun ForcedUpdateDialog(
    updateUrl: String,
    minVersionCode: Int
) {
    val context = LocalContext.current
    val nothing = isNothingTheme

    AlertDialog(
        onDismissRequest = { /* Non-dismissible */ },
        shape = if (nothing) RoundedCornerShape(24.dp) else androidx.compose.material3.AlertDialogDefaults.shape,
        containerColor = if (nothing) MaterialTheme.colorScheme.surfaceContainerLow else androidx.compose.material3.AlertDialogDefaults.containerColor,
        tonalElevation = if (nothing) 0.dp else androidx.compose.material3.AlertDialogDefaults.TonalElevation,
        icon = {
            Icon(
                imageVector = Icons.Default.SystemUpdate,
                contentDescription = null,
                modifier = Modifier.size(36.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = AppLocaleManager.tr("Требуется обновление", "Update Required"),
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Text(
                text = AppLocaleManager.tr(
                    "Ваша версия приложения устарела (минимальная требуемая версия: $minVersionCode). Пожалуйста, обновите приложение для продолжения работы.",
                    "Your app version is outdated (minimum required version: $minVersionCode). Please update the app to continue."
                ),
                textAlign = TextAlign.Center
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    if (updateUrl.isNotBlank()) {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(updateUrl))
                        context.startActivity(intent)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = if (nothing) CircleShape else RoundedCornerShape(12.dp)
            ) {
                Text(AppLocaleManager.tr("Обновить приложение", "Update app"))
            }
        }
    )
}

@Composable
fun SoftUpdateDialog(
    updateUrl: String,
    latestVersionCode: Int,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val nothing = isNothingTheme

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = if (nothing) RoundedCornerShape(24.dp) else androidx.compose.material3.AlertDialogDefaults.shape,
        containerColor = if (nothing) MaterialTheme.colorScheme.surfaceContainerLow else androidx.compose.material3.AlertDialogDefaults.containerColor,
        tonalElevation = if (nothing) 0.dp else androidx.compose.material3.AlertDialogDefaults.TonalElevation,
        icon = {
            Icon(
                imageVector = Icons.Default.SystemUpdate,
                contentDescription = null,
                modifier = Modifier.size(36.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = AppLocaleManager.tr("Доступно обновление", "Update Available"),
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Text(
                text = AppLocaleManager.tr(
                    "Доступна новая версия приложения ($latestVersionCode).",
                    "A new version of the app is available ($latestVersionCode)."
                ),
                textAlign = TextAlign.Center
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    if (updateUrl.isNotBlank()) {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(updateUrl))
                        context.startActivity(intent)
                    }
                    onDismiss()
                },
                shape = if (nothing) CircleShape else RoundedCornerShape(12.dp)
            ) {
                Text(AppLocaleManager.tr("Обновить", "Update"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(AppLocaleManager.tr("Закрыть", "Close"))
            }
        }
    )
}
