package com.aetnox.cooking.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aetnox.cooking.ui.component.AdaptiveCard
import com.aetnox.cooking.ui.component.AdaptiveTextField
import com.aetnox.cooking.ui.component.EmptyStateView
import com.aetnox.cooking.ui.component.NDTag
import com.aetnox.cooking.ui.theme.FilterChip
import com.aetnox.cooking.ui.theme.IconButton
import com.aetnox.cooking.ui.theme.NdTokens
import com.aetnox.cooking.ui.theme.expressivePress
import com.aetnox.cooking.ui.theme.isNothingTheme
import com.aetnox.cooking.ui.util.AppLocaleManager

/**
 * Элемент поискового индекса настроек.
 * Позволяет находить конкретные параметры и переходить прямо в нужный раздел.
 */
data class SettingsSearchItem(
    val id: String,
    val section: SettingsSection,
    val icon: ImageVector,
    val title: () -> String,
    val subtitle: () -> String,
    val keywords: List<String>
)

object SettingsSearchRegistry {
    val items: List<SettingsSearchItem> = listOf(
        // Аккаунт
        SettingsSearchItem(
            id = "google_account",
            section = SettingsSection.ACCOUNT,
            icon = Icons.Outlined.AccountCircle,
            title = { AppLocaleManager.tr("Вход через Google и профиль", "Google Sign-In & Profile") },
            subtitle = { AppLocaleManager.tr("Авторизация, статус сессии и выход из аккаунта", "Sign in, session status, and sign out") },
            keywords = listOf("аккаунт", "google", "вход", "войти", "выйти", "профиль", "сессия", "account", "sign in", "login", "logout", "profile")
        ),
        SettingsSearchItem(
            id = "author_slug",
            section = SettingsSection.ACCOUNT,
            icon = Icons.Default.Person,
            title = { AppLocaleManager.tr("Имя автора в облаке", "Cloud Author Handle") },
            subtitle = { AppLocaleManager.tr("Публичный никнейм для ваших рецептов и подборок", "Public handle for your shared recipes and collections") },
            keywords = listOf("автор", "ник", "никнейм", "slug", "author", "handle", "публикации")
        ),
        SettingsSearchItem(
            id = "analytics_privacy",
            section = SettingsSection.ACCOUNT,
            icon = Icons.Default.PrivacyTip,
            title = { AppLocaleManager.tr("Конфиденциальность и диагностика", "Privacy & Diagnostics") },
            subtitle = { AppLocaleManager.tr("Выбор режима диагностики и удаление аккаунта", "Choose diagnostics mode and account deletion") },
            keywords = listOf("конфиденциальность", "диагностика", "аналитика", "приватность", "телеметрия", "удалить аккаунт", "сбор данных", "diagnostics", "analytics", "privacy", "telemetry", "delete account")
        ),

        // Подписка и витамины ИИ
        SettingsSearchItem(
            id = "quotas_vitamins",
            section = SettingsSection.SUBSCRIPTION,
            icon = Icons.Default.AutoAwesome,
            title = { AppLocaleManager.tr("Тариф и витамины ИИ", "Plan & AI Vitamins") },
            subtitle = { AppLocaleManager.tr("Остаток ИИ-запросов, фото и облачных слотов", "Remaining AI requests, photos, and cloud slots") },
            keywords = listOf("подписка", "тариф", "квота", "квоты", "витамины", "лимит", "ии", "plan", "subscription", "quota", "vitamins", "ai")
        ),
        SettingsSearchItem(
            id = "license_key",
            section = SettingsSection.SUBSCRIPTION,
            icon = Icons.Default.Key,
            title = { AppLocaleManager.tr("Активация ключа подписки", "Activate License Key") },
            subtitle = { AppLocaleManager.tr("Ввод промокода или лицензионного ключа", "Enter a license key or promo code") },
            keywords = listOf("ключ", "лицензия", "промокод", "активация", "key", "license", "activate")
        ),
        SettingsSearchItem(
            id = "transfer_subscription",
            section = SettingsSection.SUBSCRIPTION,
            icon = Icons.Default.SwapHoriz,
            title = { AppLocaleManager.tr("Перенос подписки", "Transfer Subscription") },
            subtitle = { AppLocaleManager.tr("Код для переноса тарифа на другое устройство", "Generate or claim a transfer code") },
            keywords = listOf("перенос", "устройство", "код переноса", "transfer", "device")
        ),

        // Тема, цвета и иконка
        SettingsSearchItem(
            id = "theme_style",
            section = SettingsSection.THEME_ICON,
            icon = Icons.Default.Palette,
            title = { AppLocaleManager.tr("Стиль: Nothing OS или Material 3", "Style: Nothing OS or Material 3") },
            subtitle = { AppLocaleManager.tr("Переключение визуального языка интерфейса", "Switch between Nothing OS and Material 3 styles") },
            keywords = listOf("стиль", "тема", "nothing", "material", "оформление", "дизайн", "theme", "style", "dark", "тёмная")
        ),
        SettingsSearchItem(
            id = "color_palette",
            section = SettingsSection.THEME_ICON,
            icon = Icons.Default.Palette,
            title = { AppLocaleManager.tr("Цветовая схема и палитра", "Color Scheme & Presets") },
            subtitle = { AppLocaleManager.tr("Темы Моти, классические палитры и свои цвета", "Mochi, classic presets, and custom colors") },
            keywords = listOf("цвет", "цвета", "палитра", "моти", "mochi", "неон", "шоколад", "color", "palette", "preset", "custom")
        ),
        SettingsSearchItem(
            id = "launcher_icon",
            section = SettingsSection.THEME_ICON,
            icon = Icons.Default.PhoneAndroid,
            title = { AppLocaleManager.tr("Иконка на рабочем столе", "Launcher App Icon") },
            subtitle = { AppLocaleManager.tr("Выбор значка приложения (Шеф Моти, Nothing, Неон и др.)", "Choose app icon variant (Chef Mochi, Nothing, Neon, etc.)") },
            keywords = listOf("иконка", "значок", "ярлык", "лаунчер", "рабочий стол", "icon", "launcher", "alias")
        ),

        // Шрифты и сетка
        SettingsSearchItem(
            id = "app_font",
            section = SettingsSection.FONTS_DISPLAY,
            icon = Icons.Default.GridView,
            title = { AppLocaleManager.tr("Шрифт приложения и рецептов", "App & Recipe Typography") },
            subtitle = { AppLocaleManager.tr("Системный, Nothing Dot, моноширинный, с засечками", "System, Nothing Dot, monospace, serif") },
            keywords = listOf("шрифт", "типографика", "текст", "font", "typography", "dot", "monospace", "serif")
        ),
        SettingsSearchItem(
            id = "list_view_mode",
            section = SettingsSection.FONTS_DISPLAY,
            icon = Icons.Default.GridView,
            title = { AppLocaleManager.tr("Вид списка: сетка или карточки", "List View: Grid or Cards") },
            subtitle = { AppLocaleManager.tr("Как отображаются рецепты на главном экране", "How recipes are displayed on the main screen") },
            keywords = listOf("вид", "сетка", "карточки", "список", "колонки", "grid", "cards", "list", "view")
        ),
        SettingsSearchItem(
            id = "default_launch_section",
            section = SettingsSection.FONTS_DISPLAY,
            icon = Icons.Default.GridView,
            title = { AppLocaleManager.tr("Стартовый раздел при запуске", "Default Launch Section") },
            subtitle = { AppLocaleManager.tr("Открывать сразу «Рецепты» или «Подборки»", "Open Recipes or Collections on startup") },
            keywords = listOf("старт", "запуск", "раздел", "подборки", "вкладка", "launch", "default", "collections")
        ),

        // Язык и перевод
        SettingsSearchItem(
            id = "app_language",
            section = SettingsSection.LANGUAGE_TRANSLATION,
            icon = Icons.Default.Language,
            title = { AppLocaleManager.tr("Язык интерфейса", "App Interface Language") },
            subtitle = { AppLocaleManager.tr("Переключение между русским и английским", "Switch between Russian and English") },
            keywords = listOf("язык", "русский", "английский", "локализация", "language", "english", "russian", "locale")
        ),
        SettingsSearchItem(
            id = "translation_engine",
            section = SettingsSection.LANGUAGE_TRANSLATION,
            icon = Icons.Default.Translate,
            title = { AppLocaleManager.tr("Движок перевода (ML Kit / HY-MT)", "Translation Engine (ML Kit / HY-MT)") },
            subtitle = { AppLocaleManager.tr("Быстрый офлайн-перевод или локальная нейросеть HY-MT", "Fast offline translation or local HY-MT AI model") },
            keywords = listOf("перевод", "движок", "ml kit", "hy-mt", "gguf", "нейросеть", "модель", "translate", "translation", "engine")
        ),
        SettingsSearchItem(
            id = "reading_language",
            section = SettingsSection.LANGUAGE_TRANSLATION,
            icon = Icons.Default.Translate,
            title = { AppLocaleManager.tr("Язык чтения рецептов и пакеты", "Recipe Reading Language & Packs") },
            subtitle = { AppLocaleManager.tr("Целевой язык перевода и офлайн-пакеты ML Kit", "Target translation language and offline ML Kit packs") },
            keywords = listOf("чтение", "пакеты", "скачать язык", "reading", "language pack", "offline")
        ),

        // Готовка и помощники
        SettingsSearchItem(
            id = "voice_assistant",
            section = SettingsSection.COOKING_HINTS,
            icon = Icons.Default.RecordVoiceOver,
            title = { AppLocaleManager.tr("Голосовой Hands-Free помощник", "Hands-Free Voice Assistant") },
            subtitle = { AppLocaleManager.tr("Управление шагами и таймерами голосом без рук", "Control cooking steps and timers by voice") },
            keywords = listOf("голос", "голосовой", "микрофон", "hands-free", "кукин", "voice", "assistant", "таймер")
        ),
        SettingsSearchItem(
            id = "ai_sous_chef",
            section = SettingsSection.COOKING_HINTS,
            icon = Icons.Default.SmartToy,
            title = { AppLocaleManager.tr("ИИ-су-шеф в режиме готовки", "In-Cooking AI Sous-Chef") },
            subtitle = { AppLocaleManager.tr("Чат с ассистентом, замена продуктов и разбор полётов", "Assistant chat, substitutions, and post-cook review") },
            keywords = listOf("су-шеф", "ассистент", "готовка", "чат", "разбор", "sous-chef", "cooking", "assistant")
        ),
        SettingsSearchItem(
            id = "density_hints",
            section = SettingsSection.COOKING_HINTS,
            icon = Icons.Default.Restaurant,
            title = { AppLocaleManager.tr("Подсказки плотности продуктов", "Ingredient Density Hints") },
            subtitle = { AppLocaleManager.tr("Справочные граммы для ложек и стаканов в редакторе", "Reference grams for spoons and cups in editor") },
            keywords = listOf("плотность", "граммы", "ложки", "стакан", "конвертер", "density", "hints", "units")
        ),
        SettingsSearchItem(
            id = "migrate_refs",
            section = SettingsSection.COOKING_HINTS,
            icon = Icons.Default.Restaurant,
            title = { AppLocaleManager.tr("Обновление ссылок ингредиентов", "Migrate Ingredient References") },
            subtitle = { AppLocaleManager.tr("Конвертация старых @[Название] в стабильный формат", "Convert legacy @[Name] tokens to stable references") },
            keywords = listOf("ссылки", "ингредиенты", "токены", "миграция", "references", "migrate", "tokens")
        ),

        // Облако и JSON
        SettingsSearchItem(
            id = "download_cloud_recipe",
            section = SettingsSection.CLOUD_JSON,
            icon = Icons.Default.CloudDownload,
            title = { AppLocaleManager.tr("Скачать рецепт по коду или ID", "Download Recipe by Code or ID") },
            subtitle = { AppLocaleManager.tr("Загрузка приватного или публичного рецепта из облака", "Fetch private or public recipe from cloud") },
            keywords = listOf("скачать", "код доступа", "облако", "id", "приватный", "download", "cloud", "access code")
        ),
        SettingsSearchItem(
            id = "json_backup",
            section = SettingsSection.CLOUD_JSON,
            icon = Icons.Default.Code,
            title = { AppLocaleManager.tr("Экспорт и импорт JSON", "JSON Export & Import") },
            subtitle = { AppLocaleManager.tr("Локальная резервная копия базы или одного рецепта", "Local backup of database or single recipe") },
            keywords = listOf("json", "экспорт", "импорт", "бэкап", "файл", "копия", "export", "import", "backup")
        ),

        // Google Диск и автосинк
        SettingsSearchItem(
            id = "drive_backup",
            section = SettingsSection.DRIVE_SYNC,
            icon = Icons.Default.Cloud,
            title = { AppLocaleManager.tr("Резервные копии на Google Диске", "Google Drive Backups") },
            subtitle = { AppLocaleManager.tr("ZIP-архивы с фото, лимиты хранения и восстановление", "ZIP archives with photos, storage limits, and restore") },
            keywords = listOf("диск", "google drive", "гугл диск", "zip", "архив", "восстановление", "бэкап", "drive", "backup", "restore")
        ),
        SettingsSearchItem(
            id = "auto_sync",
            section = SettingsSection.DRIVE_SYNC,
            icon = Icons.Default.Sync,
            title = { AppLocaleManager.tr("Дельта-синхронизация", "Delta Auto-Sync") },
            subtitle = { AppLocaleManager.tr("Синхронизация рецептов и настроек между устройствами", "Sync recipes and settings across devices") },
            keywords = listOf("синк", "синхронизация", "автосинк", "дельта", "sync", "delta")
        ),

        // Свой ИИ и сеть
        SettingsSearchItem(
            id = "disable_ai",
            section = SettingsSection.AI_NETWORK_LAB,
            icon = Icons.Default.Science,
            title = { AppLocaleManager.tr("Отключить все ИИ-функции", "Disable All AI Features") },
            subtitle = { AppLocaleManager.tr("Чистый офлайн-режим без ИИ-подсказок и генерации", "Pure offline experience without AI features") },
            keywords = listOf("отключить ии", "выключить ии", "офлайн", "без ии", "disable ai", "offline")
        ),
        SettingsSearchItem(
            id = "custom_gemini_api",
            section = SettingsSection.AI_NETWORK_LAB,
            icon = Icons.Default.AutoAwesome,
            title = { AppLocaleManager.tr("Свой API-ключ Gemini и Thinking", "Custom Gemini API Key & Thinking") },
            subtitle = { AppLocaleManager.tr("Личный ключ, выбор модели и глубина размышлений", "Personal key, model selection, and thinking depth") },
            keywords = listOf("gemini", "api", "ключ", "модель", "thinking", "размышления", "свой ии", "direct", "custom ai")
        ),
        SettingsSearchItem(
            id = "dns_doh",
            section = SettingsSection.AI_NETWORK_LAB,
            icon = Icons.Default.Dns,
            title = { AppLocaleManager.tr("DNS-over-HTTPS (DoH)", "DNS-over-HTTPS (DoH)") },
            subtitle = { AppLocaleManager.tr("Cloudflare, Google, Quad9 или свой DoH для стабильной сети", "Cloudflare, Google, Quad9, or custom DoH server") },
            keywords = listOf("dns", "doh", "cloudflare", "quad9", "сеть", "блокировка", "network", "тест")
        ),

        // О приложении и отзыв
        SettingsSearchItem(
            id = "server_notifications",
            section = SettingsSection.ABOUT_FEEDBACK,
            icon = Icons.Default.Notifications,
            title = { AppLocaleManager.tr("Статус сервера и уведомления", "Server Status & Notifications") },
            subtitle = { AppLocaleManager.tr("Проверка доступности, техработы и объявления", "Check availability, maintenance, and announcements") },
            keywords = listOf("сервер", "статус", "техработы", "уведомления", "сообщения", "server", "status", "maintenance", "notifications")
        ),
        SettingsSearchItem(
            id = "send_feedback",
            section = SettingsSection.ABOUT_FEEDBACK,
            icon = Icons.Default.Feedback,
            title = { AppLocaleManager.tr("Обратная связь", "Send Feedback") },
            subtitle = { AppLocaleManager.tr("Написать разработчикам об ошибке или идее", "Send a bug report or feature idea") },
            keywords = listOf("отзыв", "обратная связь", "баг", "ошибка", "написать", "feedback", "support", "bug")
        ),
        SettingsSearchItem(
            id = "restart_onboarding",
            section = SettingsSection.ABOUT_FEEDBACK,
            icon = Icons.Default.School,
            title = { AppLocaleManager.tr("Пройти обучение заново", "Restart Tutorial") },
            subtitle = { AppLocaleManager.tr("Повторный запуск стартового онбординга", "Re-launch the welcome onboarding flow") },
            keywords = listOf("обучение", "онбординг", "гид", "туториал", "заново", "onboarding", "tutorial", "guide")
        ),
        SettingsSearchItem(
            id = "app_version_whats_new",
            section = SettingsSection.ABOUT_FEEDBACK,
            icon = Icons.Default.Info,
            title = { AppLocaleManager.tr("Версия и что нового (2.0.0 Mochi-rc)", "Version & What's New (2.0.0 Mochi-rc)") },
            subtitle = { AppLocaleManager.tr("Сборка, анимация Моти и список изменений релиза", "Build info, Mochi animation, and release changelog") },
            keywords = listOf("версия", "сборка", "обновление", "что нового", "моти", "rc", "2.0", "2.0.0", "version", "build", "changelog", "mochi")
        )
    )

    fun search(query: String): List<SettingsSearchItem> {
        val tokens = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return emptyList()

        return items.mapNotNull { item ->
            val titleLower = item.title().lowercase()
            val subtitleLower = item.subtitle().lowercase()
            val sectionLower = item.section.title().lowercase()
            val keywordsLower = item.keywords.joinToString(" ").lowercase()

            var score = 0
            val allTokensMatch = tokens.all { token ->
                val inTitle = titleLower.contains(token)
                val inSection = sectionLower.contains(token)
                val inSubtitle = subtitleLower.contains(token)
                val inKeywords = keywordsLower.contains(token)
                if (inTitle) score += 10
                if (inKeywords) score += 6
                if (inSection) score += 4
                if (inSubtitle) score += 2
                inTitle || inKeywords || inSection || inSubtitle
            }

            if (allTokensMatch) item to score else null
        }.sortedByDescending { it.second }.map { it.first }
    }
}

@Composable
fun SettingsSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isNothing = isNothingTheme
    AdaptiveTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = {
            Text(
                text = AppLocaleManager.tr("Поиск по настройкам...", "Search settings..."),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = if (query.isNotBlank() && isNothing) NdTokens.AccentRed else MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = AppLocaleManager.tr("Очистить поиск", "Clear search")
                    )
                }
            }
        },
        singleLine = true,
        shape = CircleShape
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsSearchResults(
    query: String,
    results: List<SettingsSearchItem>,
    onSelectItem: (SettingsSearchItem) -> Unit,
    onQuickQuery: (String) -> Unit,
    bottomPadding: androidx.compose.ui.unit.Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    val isNothing = isNothingTheme
    val suggestions = remember {
        listOf(
            AppLocaleManager.tr("Тема", "Theme"),
            AppLocaleManager.tr("Голос", "Voice"),
            "Gemini",
            AppLocaleManager.tr("Бэкап", "Backup"),
            AppLocaleManager.tr("Язык", "Language"),
            "DNS"
        )
    }

    if (results.isEmpty()) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            EmptyStateView(
                icon = Icons.Default.Search,
                title = AppLocaleManager.tr("Ничего не найдено", "Nothing found"),
                description = AppLocaleManager.tr(
                    "По запросу «$query» нет подходящих параметров. Попробуйте популярные запросы:",
                    "No settings match \"$query\". Try popular queries:"
                )
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                suggestions.forEach { hint ->
                    FilterChip(
                        selected = false,
                        onClick = { onQuickQuery(hint) },
                        label = { Text(hint, style = MaterialTheme.typography.labelMedium) },
                        shape = CircleShape
                    )
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "search_results_count") {
            Text(
                text = AppLocaleManager.tr(
                    "Найдено параметров: ${results.size}",
                    "Found settings: ${results.size}"
                ).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
            )
        }

        items(results, key = { "search_${it.id}" }) { item ->
            val cardBg = if (isNothing) Color(0xFF141414) else MaterialTheme.colorScheme.surfaceContainerLow
            val border = if (isNothing) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)) else null
            val iconBg = if (isNothing) NdTokens.AccentRed.copy(alpha = 0.14f) else MaterialTheme.colorScheme.primaryContainer
            val iconTint = if (isNothing) NdTokens.AccentRed else MaterialTheme.colorScheme.primary

            AdaptiveCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = border,
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .expressivePress(pressedScale = 0.98f)
                        .clickable { onSelectItem(item) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(iconBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = item.title(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.subtitle(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        NDTag(text = item.section.title(), accent = false)
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
