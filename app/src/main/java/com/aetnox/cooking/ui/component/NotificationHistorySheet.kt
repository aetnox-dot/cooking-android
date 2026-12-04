package com.aetnox.cooking.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.offset
import com.aetnox.cooking.data.database.AppDatabase
import com.aetnox.cooking.data.entity.ServerNotificationEntity
import com.aetnox.cooking.data.remote.AppStartupManager
import com.aetnox.cooking.ui.theme.CookinLoadingIndicator
import com.aetnox.cooking.ui.theme.IconButton
import com.aetnox.cooking.ui.theme.NdTokens
import com.aetnox.cooking.ui.theme.cookinAnimateItem
import com.aetnox.cooking.ui.theme.isNothingTheme
import com.aetnox.cooking.ui.util.AppLocaleManager
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NotificationBellButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp
) {
    val appContext = LocalContext.current.applicationContext
    val unreadCount by remember(appContext) {
        AppDatabase.getInstance(appContext)
            .serverNotificationDao()
            .getUnreadCount()
    }.collectAsState(initial = 0)

    Box(modifier = modifier) {
        NDSquareIcon(
            icon = Icons.Default.Notifications,
            contentDescription = AppLocaleManager.tr("Сообщения", "Messages"),
            onClick = onClick,
            size = size,
            cornerRadius = size / 2
        )
        AnimatedVisibility(
            visible = unreadCount > 0,
            enter = scaleIn(initialScale = 0.4f) + fadeIn(),
            exit = scaleOut(targetScale = 0.4f) + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 2.dp, y = (-2).dp)
        ) {
            val badgeText = if (unreadCount > 9) "9+" else unreadCount.toString()
            Surface(
                shape = CircleShape,
                color = NdTokens.AccentRed
            ) {
                Text(
                    text = badgeText,
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = androidx.compose.ui.graphics.Color.White,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationHistorySheet(
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val db = remember { AppDatabase.getInstance(context) }
    val dao = remember { db.serverNotificationDao() }

    val notifications by dao.getAllNotifications().collectAsState(initial = emptyList())
    val startupState by AppStartupManager.startupState.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    val nothing = isNothingTheme

    var isRefreshing by remember { mutableStateOf(false) }
    var selectedFilter by remember { mutableIntStateOf(0) } // 0: All, 1: Maintenance, 2: Announcements
    var initialUnreadIds by remember { mutableStateOf<Set<String>?>(null) }

    LaunchedEffect(notifications) {
        if (initialUnreadIds == null && notifications.isNotEmpty()) {
            initialUnreadIds = notifications.filter { !it.isRead }.map { it.id }.toSet()
        }
        if (notifications.any { !it.isRead }) {
            dao.markAllAsRead()
        }
    }

    val downModules = AppStartupManager.downModules()
    val hasActiveMaintenance = startupState.isMaintenance || downModules.isNotEmpty()
    val unreadHighlightIds = initialUnreadIds.orEmpty()

    val filteredNotifications = remember(notifications, selectedFilter) {
        when (selectedFilter) {
            1 -> notifications.filter { it.type.equals("maintenance", ignoreCase = true) }
            2 -> notifications.filter { !it.type.equals("maintenance", ignoreCase = true) }
            else -> notifications
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = if (nothing) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface,
        tonalElevation = if (nothing) 0.dp else BottomSheetDefaults.Elevation,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = null,
                        tint = if (nothing) NdTokens.AccentRed else MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (nothing) {
                            AppLocaleManager.tr("СООБЩЕНИЯ", "MESSAGES")
                        } else {
                            AppLocaleManager.tr("Сообщения", "Messages")
                        },
                        style = if (nothing) {
                            TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                letterSpacing = 1.4.sp
                            )
                        } else {
                            MaterialTheme.typography.titleLarge
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        enabled = !isRefreshing,
                        onClick = {
                            coroutineScope.launch {
                                isRefreshing = true
                                AppStartupManager.refreshAppConfig(context)
                                isRefreshing = false
                            }
                        }
                    ) {
                        if (isRefreshing) {
                            CookinLoadingIndicator(modifier = Modifier.size(18.dp))
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = AppLocaleManager.tr("Обновить статус", "Refresh status")
                            )
                        }
                    }

                    if (notifications.isNotEmpty()) {
                        IconButton(onClick = { coroutineScope.launch { dao.deleteAll() } }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = AppLocaleManager.tr("Очистить всё", "Clear All"),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            if (hasActiveMaintenance || !startupState.isOnline) {
                Spacer(modifier = Modifier.height(10.dp))
                val statusBorder = if (nothing) {
                    BorderStroke(
                        1.dp,
                        if (hasActiveMaintenance) NdTokens.AccentRed.copy(alpha = 0.75f)
                        else MaterialTheme.colorScheme.outlineVariant
                    )
                } else null
                val statusBg = when {
                    nothing -> MaterialTheme.colorScheme.surface
                    hasActiveMaintenance -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                }
                val statusTextColor = if (!nothing && hasActiveMaintenance) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                }

                Surface(
                    shape = RoundedCornerShape(if (nothing) NdTokens.InnerRadius else 14.dp),
                    color = statusBg,
                    border = statusBorder,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (hasActiveMaintenance) Icons.Default.Build else Icons.Outlined.Warning,
                                contentDescription = null,
                                tint = if (hasActiveMaintenance) {
                                    if (nothing) NdTokens.AccentRed else statusTextColor
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (hasActiveMaintenance) {
                                    if (nothing) {
                                        AppLocaleManager.tr("АКТИВНЫЕ ТЕХРАБОТЫ", "ACTIVE MAINTENANCE")
                                    } else {
                                        AppLocaleManager.tr("Сейчас идут техработы", "Active maintenance")
                                    }
                                } else {
                                    AppLocaleManager.tr("Нет подключения к сети", "Offline mode")
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = statusTextColor
                            )
                        }

                        if (hasActiveMaintenance) {
                            val affected = if (startupState.isMaintenance) {
                                AppLocaleManager.tr("Затронут весь сервер", "All server services affected")
                            } else {
                                AppLocaleManager.tr("Разделы: ", "Modules: ") +
                                    downModules.joinToString(", ") { AppStartupManager.moduleTitle(it) }
                            }
                            Text(
                                text = affected,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = statusTextColor
                            )
                            if (startupState.maintenanceMessage.isNotBlank()) {
                                Text(
                                    text = startupState.maintenanceMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (nothing) MaterialTheme.colorScheme.onSurfaceVariant else statusTextColor.copy(alpha = 0.9f)
                                )
                            }
                        } else {
                            Text(
                                text = AppLocaleManager.tr(
                                    "Новые сообщения и статус техработ появятся после подключения к интернету.",
                                    "New messages and maintenance status will load once you are back online."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (notifications.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val maintCount = notifications.count { it.type.equals("maintenance", ignoreCase = true) }
                    val annCount = notifications.size - maintCount
                    AdaptiveFilterPill(
                        selected = selectedFilter == 0,
                        onClick = { selectedFilter = 0 },
                        label = { Text("${AppLocaleManager.tr("Все", "All")} (${notifications.size})") }
                    )
                    AdaptiveFilterPill(
                        selected = selectedFilter == 1,
                        onClick = { selectedFilter = 1 },
                        label = { Text("${AppLocaleManager.tr("Техработы", "Maintenance")} ($maintCount)") }
                    )
                    AdaptiveFilterPill(
                        selected = selectedFilter == 2,
                        onClick = { selectedFilter = 2 },
                        label = { Text("${AppLocaleManager.tr("Объявления", "Notices")} ($annCount)") }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (filteredNotifications.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (notifications.isEmpty()) {
                            AppLocaleManager.tr("Нет сообщений", "No messages yet")
                        } else {
                            AppLocaleManager.tr("В этом разделе пока пусто", "Nothing in this filter")
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    items(filteredNotifications, key = { it.id }) { notif ->
                        NotificationItem(
                            notification = notif,
                            isNewInSession = unreadHighlightIds.contains(notif.id),
                            onDelete = {
                                coroutineScope.launch { dao.deleteById(notif.id) }
                            },
                            modifier = cookinAnimateItem()
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationItem(
    notification: ServerNotificationEntity,
    modifier: Modifier = Modifier,
    isNewInSession: Boolean = false,
    onDelete: (() -> Unit)? = null
) {
    val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }
    val dateStr = remember(notification.receivedAt) { dateFormat.format(Date(notification.receivedAt)) }
    val nothing = isNothingTheme
    val isMaintenance = notification.type.equals("maintenance", ignoreCase = true)
    val isWarning = notification.type.equals("warning", ignoreCase = true)

    val badgeText = when {
        isMaintenance -> AppLocaleManager.tr("ТЕХРАБОТЫ", "MAINTENANCE")
        isWarning -> AppLocaleManager.tr("ВАЖНО", "IMPORTANT")
        else -> AppLocaleManager.tr("СООБЩЕНИЕ", "NOTICE")
    }
    val accentColor = when {
        (isMaintenance || isWarning) && nothing -> NdTokens.AccentRed
        isMaintenance || isWarning -> MaterialTheme.colorScheme.error
        nothing -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (nothing) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant
        ),
        border = if (nothing) {
            BorderStroke(
                1.dp,
                if (isNewInSession || isMaintenance || isWarning) accentColor.copy(alpha = 0.6f)
                else MaterialTheme.colorScheme.outlineVariant
            )
        } else null,
        elevation = if (nothing) CardDefaults.cardElevation(0.dp, 0.dp, 0.dp, 0.dp) else CardDefaults.cardElevation(),
        shape = RoundedCornerShape(if (nothing) NdTokens.InnerRadius else 14.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = accentColor.copy(alpha = 0.14f),
                        border = if (nothing) BorderStroke(1.dp, accentColor.copy(alpha = 0.6f)) else null
                    ) {
                        Text(
                            text = badgeText,
                            style = TextStyle(
                                fontFamily = if (nothing) FontFamily.Monospace else FontFamily.Default,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = if (nothing) 0.7.sp else 0.3.sp
                            ),
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    if (isNewInSession) {
                        Surface(
                            shape = CircleShape,
                            color = NdTokens.AccentRed
                        ) {
                            Text(
                                text = AppLocaleManager.tr("НОВОЕ", "NEW"),
                                style = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = androidx.compose.ui.graphics.Color.White,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = dateStr,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (onDelete != null) {
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = AppLocaleManager.tr("Удалить сообщение", "Delete message"),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = notification.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (notification.body.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = notification.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
