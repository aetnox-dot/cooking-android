package com.aetnox.cooking.data.local

import android.content.Context
import android.os.Build
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

val Context.appSettingsDataStore by preferencesDataStore(name = "cooking_app_settings")

enum class AppThemeStyle {
    NOTHING,
    MATERIAL3
}

enum class AppFont(val labelRu: String, val labelEn: String) {
    SYSTEM("Системный (Roboto)", "System (Roboto)"),
    NOTHING_DOT("Nothing (NDot)", "Nothing (NDot)"),
    MONOSPACE("Моноширинный", "Monospace"),
    SERIF("С засечками (Serif)", "Serif"),
    CURSIVE("Рукописный (Cursive)", "Cursive")
}

enum class SyncMode {
    SETTINGS_ONLY,
    RECIPES_ONLY,
    ALL
}

enum class MediaBackupPreset(val labelRu: String, val labelEn: String) {
    NO_MEDIA("Без медиа (только текст)", "No media (text only)"),
    ECO("Эко (WebP 720p, 65%)", "Eco (WebP 720p, 65%)"),
    BALANCE("Баланс (WebP 1080p, 80%)", "Balance (WebP 1080p, 80%)"),
    ORIGINAL("Оригинал (без сжатия)", "Original (uncompressed)")
}

enum class DefaultCookbookSection(val labelRu: String, val labelEn: String) {
    RECIPES("Рецепты", "Recipes"),
    COLLECTIONS("Подборки", "Collections")
}

data class AppSettings(
    val themeStyle: AppThemeStyle,
    val appFont: AppFont = AppFont.SYSTEM,
    val useCustomRecipeFont: Boolean = false,
    val syncEnabled: Boolean = false,
    val syncMode: SyncMode = SyncMode.ALL,
    val maxBackupStorageMb: Int = 200,
    val maxBackupCount: Int = 5,
    val defaultMediaPreset: MediaBackupPreset = MediaBackupPreset.BALANCE,
    val handsFreeVoiceEnabled: Boolean = true,
    val defaultCookbookSection: DefaultCookbookSection = DefaultCookbookSection.RECIPES,
    val readingLanguage: String = "",
    val aiSearchMode: String = "auto"
)

object AppSettingsManager {
    val KEY_THEME_STYLE = stringPreferencesKey("theme_style")
    val KEY_APP_FONT = stringPreferencesKey("app_font")
    val KEY_USE_CUSTOM_RECIPE_FONT = booleanPreferencesKey("use_custom_recipe_font")
    val KEY_SYNC_ENABLED = booleanPreferencesKey("sync_enabled")
    val KEY_SYNC_MODE = stringPreferencesKey("sync_mode")
    val KEY_MAX_BACKUP_STORAGE_MB = intPreferencesKey("max_backup_storage_mb")
    val KEY_MAX_BACKUP_COUNT = intPreferencesKey("max_backup_count")
    val KEY_DEFAULT_MEDIA_PRESET = stringPreferencesKey("default_media_preset")
    val KEY_HANDS_FREE_VOICE = booleanPreferencesKey("hands_free_voice_enabled")
    val KEY_DEFAULT_COOKBOOK_SECTION = stringPreferencesKey("default_cookbook_section")
    val KEY_READING_LANGUAGE = stringPreferencesKey("reading_language")
    val KEY_AI_SEARCH_MODE = stringPreferencesKey("ai_search_mode")

    /**
     * Автоопределение темы по оболочке:
     * Проверяем Build.BRAND / Build.MANUFACTURER на "nothing" (ignoreCase = true).
     */
    fun getDefaultThemeStyle(): AppThemeStyle {
        val brand = Build.BRAND ?: ""
        val manufacturer = Build.MANUFACTURER ?: ""
        val isNothing = brand.equals("nothing", ignoreCase = true) ||
                manufacturer.equals("nothing", ignoreCase = true)
        return if (isNothing) AppThemeStyle.NOTHING else AppThemeStyle.MATERIAL3
    }

    fun getSettingsFlow(context: Context): Flow<AppSettings> {
        val defaultStyle = getDefaultThemeStyle()
        return context.appSettingsDataStore.data.map { prefs ->
            val styleStr = prefs[KEY_THEME_STYLE]
            val themeStyle = styleStr?.let { runCatching { AppThemeStyle.valueOf(it) }.getOrNull() }
                ?: defaultStyle
                
            val fontStr = prefs[KEY_APP_FONT]
            val appFont = fontStr?.let { runCatching { AppFont.valueOf(it) }.getOrNull() } ?: AppFont.SYSTEM
            
            val customRecipeFont = prefs[KEY_USE_CUSTOM_RECIPE_FONT] ?: false

            val syncEnabled = prefs[KEY_SYNC_ENABLED] ?: false
            val syncModeStr = prefs[KEY_SYNC_MODE]
            val syncMode = syncModeStr?.let { runCatching { SyncMode.valueOf(it) }.getOrNull() } ?: SyncMode.ALL

            val maxStorage = prefs[KEY_MAX_BACKUP_STORAGE_MB] ?: 200
            val maxCount = prefs[KEY_MAX_BACKUP_COUNT] ?: 5

            val presetStr = prefs[KEY_DEFAULT_MEDIA_PRESET]
            val preset = presetStr?.let { runCatching { MediaBackupPreset.valueOf(it) }.getOrNull() }
                ?: MediaBackupPreset.BALANCE

            val handsFree = prefs[KEY_HANDS_FREE_VOICE] ?: true

            val sectionStr = prefs[KEY_DEFAULT_COOKBOOK_SECTION]
            val defaultSection = sectionStr?.let { runCatching { DefaultCookbookSection.valueOf(it) }.getOrNull() }
                ?: DefaultCookbookSection.RECIPES

            val readingLanguage = prefs[KEY_READING_LANGUAGE] ?: ""
            val rawAiSearchMode = prefs[KEY_AI_SEARCH_MODE]
            val aiSearchMode = if (rawAiSearchMode in setOf("auto", "two_phase", "single")) {
                rawAiSearchMode!!
            } else {
                "auto"
            }

            AppSettings(
                themeStyle = themeStyle,
                appFont = appFont,
                useCustomRecipeFont = customRecipeFont,
                syncEnabled = syncEnabled,
                syncMode = syncMode,
                maxBackupStorageMb = maxStorage,
                maxBackupCount = maxCount,
                defaultMediaPreset = preset,
                handsFreeVoiceEnabled = handsFree,
                defaultCookbookSection = defaultSection,
                readingLanguage = readingLanguage,
                aiSearchMode = aiSearchMode
            )
        }
    }

    private const val PREFS_CACHE_NAME = "cooking_prefs"
    private const val KEY_CACHED_APP_FONT = "cached_app_font"

    fun getCachedAppFont(context: Context): AppFont {
        val name = context.getSharedPreferences(PREFS_CACHE_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CACHED_APP_FONT, null)
        return name?.let { runCatching { AppFont.valueOf(it) }.getOrNull() } ?: AppFont.SYSTEM
    }

    fun getAppFontFlow(context: Context): Flow<AppFont> {
        val appContext = context.applicationContext
        return appContext.appSettingsDataStore.data.map { prefs ->
            val fontStr = prefs[KEY_APP_FONT]
            val font = fontStr?.let { runCatching { AppFont.valueOf(it) }.getOrNull() } ?: AppFont.SYSTEM
            // Синхронизируем быстрый кэш, если пользователь выбрал шрифт до этого обновления
            val prefsCache = appContext.getSharedPreferences(PREFS_CACHE_NAME, Context.MODE_PRIVATE)
            if (prefsCache.getString(KEY_CACHED_APP_FONT, null) != font.name) {
                prefsCache.edit().putString(KEY_CACHED_APP_FONT, font.name).apply()
            }
            font
        }.distinctUntilChanged()
    }

    suspend fun getSettings(context: Context): AppSettings {
        return getSettingsFlow(context).first()
    }

    suspend fun setThemeStyle(context: Context, style: AppThemeStyle) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[KEY_THEME_STYLE] = style.name
        }
    }
    
    suspend fun setAppFont(context: Context, font: AppFont) {
        context.applicationContext.getSharedPreferences(PREFS_CACHE_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CACHED_APP_FONT, font.name)
            .apply()
        context.appSettingsDataStore.edit { prefs ->
            prefs[KEY_APP_FONT] = font.name
        }
    }
    
    suspend fun setUseCustomRecipeFont(context: Context, use: Boolean) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[KEY_USE_CUSTOM_RECIPE_FONT] = use
        }
    }

    suspend fun setSyncEnabled(context: Context, enabled: Boolean) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[KEY_SYNC_ENABLED] = enabled
        }
    }

    suspend fun setSyncMode(context: Context, mode: SyncMode) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[KEY_SYNC_MODE] = mode.name
        }
    }

    suspend fun setMaxBackupStorageMb(context: Context, mb: Int) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[KEY_MAX_BACKUP_STORAGE_MB] = mb
        }
    }

    suspend fun setMaxBackupCount(context: Context, count: Int) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[KEY_MAX_BACKUP_COUNT] = count
        }
    }

    suspend fun setDefaultMediaPreset(context: Context, preset: MediaBackupPreset) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[KEY_DEFAULT_MEDIA_PRESET] = preset.name
        }
    }

    suspend fun setHandsFreeVoice(context: Context, enabled: Boolean) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[KEY_HANDS_FREE_VOICE] = enabled
        }
    }

    suspend fun setDefaultCookbookSection(context: Context, section: DefaultCookbookSection) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[KEY_DEFAULT_COOKBOOK_SECTION] = section.name
        }
    }

    suspend fun setReadingLanguage(context: Context, langCode: String) {
        context.appSettingsDataStore.edit { prefs ->
            prefs[KEY_READING_LANGUAGE] = langCode
        }
    }

    suspend fun setAiSearchMode(context: Context, mode: String) {
        val normalized = if (mode in setOf("auto", "two_phase", "single")) mode else "auto"
        context.appSettingsDataStore.edit { prefs ->
            prefs[KEY_AI_SEARCH_MODE] = normalized
        }
    }
}
