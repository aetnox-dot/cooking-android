package com.aetnox.cooking.ui.theme

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.launch
import androidx.compose.ui.text.font.FontFamily
import com.aetnox.cooking.data.local.AppFont
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue

/**
 * Группа тем в интерфейсе выбора (базовые, линейка 1.0.0, линейка 2.0.0).
 */
enum class ThemeVersionGroup {
    CORE,
    V1_0_0,
    V2_0_0
}

/**
 * Доступные темы оформления.
 */
enum class AppTheme(
    private val ruLabel: String,
    private val enLabel: String,
    private val ruDesc: String,
    private val enDesc: String,
    val alwaysDark: Boolean = false,
    val versionGroup: ThemeVersionGroup = ThemeVersionGroup.V1_0_0
) {
    SYSTEM("Системная (Material You)", "System (Material You)", "Подстраивается под цвета вашего телефона", "Adapts to your device colors", versionGroup = ThemeVersionGroup.CORE),
    NOTHING("Nothing (Dot Style)", "Nothing (Dot Style)", "Черный монохром #000000, Dot Matrix шрифт и акцентный красный #D71921", "Monochrome black #000000, Dot Matrix font and #D71921 red accent", alwaysDark = true, versionGroup = ThemeVersionGroup.CORE),
    MOCHI("Кремовый моти", "Creamy Mochi", "Молочный крем, пудровый розовый и тёплое какао", "Milk cream, dusty rose and warm cocoa", versionGroup = ThemeVersionGroup.V2_0_0),
    HERBAL("Травяная кухня", "Herbal Kitchen", "Изумруд, янтарь и терракота — фирменная палитра", "Emerald, amber and terracotta signature palette"),
    BAKERY("Светлая пекарня", "Light Bakery", "Сливки, карамель и корица", "Cream, caramel and cinnamon"),
    GARDEN("Утренний сад", "Morning Garden", "Свежая зелень и прохладная роса", "Fresh greenery and cool dew"),
    OCEAN("Морская глубина", "Deep Ocean", "Бирюза, глубокая вода и закатный коралл", "Turquoise, deep water and sunset coral"),
    NIGHT_CHEF("Ночной шеф", "Night Chef", "Уголь, тлеющий янтарь и сталь", "Charcoal, glowing amber and steel", alwaysDark = true),
    CHOCOLATE("Шоколад и карамель", "Chocolate & Caramel", "Тёмный какао с молочной пеной", "Dark cocoa with milk foam", alwaysDark = true),
    NEON("Неоновая кухня", "Neon Kitchen", "Кибер-кухня: мятный неон и маджента", "Cyber-kitchen: mint neon and magenta", alwaysDark = true),
    CUSTOM("✨ Кастомная тема", "✨ Custom Theme", "Собственные акцентные цвета оформления", "Custom accent theme colors");

    companion object {
        fun byVersionGroup(group: ThemeVersionGroup): List<AppTheme> =
            entries.filter { it.versionGroup == group }
    }

    val label: String
        get() = com.aetnox.cooking.ui.util.AppLocaleManager.tr(ruLabel, enLabel)

    val description: String
        get() = com.aetnox.cooking.ui.util.AppLocaleManager.tr(ruDesc, enDesc)

    fun lightPalette(): ThemePalette = when (this) {
        NOTHING -> NothingLightPalette
        SYSTEM, HERBAL -> HerbalLightPalette
        MOCHI -> MochiLightPalette
        BAKERY -> BakeryLightPalette
        GARDEN -> GardenLightPalette
        OCEAN -> OceanLightPalette
        NIGHT_CHEF -> NightChefPalette
        CHOCOLATE -> ChocolatePalette
        NEON -> NeonPalette
        CUSTOM -> buildCustomPalette(CustomThemeManager.customPrimary.value, CustomThemeManager.customSecondary.value, false)
    }

    fun darkPalette(): ThemePalette = when (this) {
        NOTHING -> NothingDarkPalette
        SYSTEM, HERBAL -> HerbalDarkPalette
        MOCHI -> MochiDarkPalette
        BAKERY -> BakeryDarkPalette
        GARDEN -> GardenDarkPalette
        OCEAN -> OceanDarkPalette
        NIGHT_CHEF -> NightChefPalette
        CHOCOLATE -> ChocolatePalette
        NEON -> NeonPalette
        CUSTOM -> buildCustomPalette(CustomThemeManager.customPrimary.value, CustomThemeManager.customSecondary.value, true)
    }
}

object CustomThemeManager {
    private const val PREFS_NAME = "cooking_prefs"
    private const val KEY_CUSTOM_PRIMARY = "custom_primary_color"
    private const val KEY_CUSTOM_SECONDARY = "custom_secondary_color"

    val customPrimary = mutableStateOf(Color(0xFF1B6B42))
    val customSecondary = mutableStateOf(Color(0xFFFFB800))

    val presetColors = listOf(
        Color(0xFF1B6B42), // Изумрудный
        Color(0xFF673AB7), // Пурпурный
        Color(0xFFE65100), // Апельсин
        Color(0xFF00838F), // Бирюзовый
        Color(0xFFC62828), // Рубиновый
        Color(0xFF1565C0), // Синий
        Color(0xFFD4AF37), // Золотой
        Color(0xFFC2185B)  // Розовый
    )

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val pInt = runCatching {
            prefs.getInt(KEY_CUSTOM_PRIMARY, 0xFF1B6B42.toInt())
        }.getOrElse {
            runCatching { prefs.getLong(KEY_CUSTOM_PRIMARY, 0xFF1B6B42).toInt() }.getOrDefault(0xFF1B6B42.toInt())
        }

        val sInt = runCatching {
            prefs.getInt(KEY_CUSTOM_SECONDARY, 0xFFFFB800.toInt())
        }.getOrElse {
            runCatching { prefs.getLong(KEY_CUSTOM_SECONDARY, 0xFFFFB800).toInt() }.getOrDefault(0xFFFFB800.toInt())
        }

        customPrimary.value = Color(pInt)
        customSecondary.value = Color(sInt)
    }

    fun setPrimaryColor(context: Context, color: Color) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_CUSTOM_PRIMARY, color.toArgb())
            .apply()
        customPrimary.value = color
    }

    fun setSecondaryColor(context: Context, color: Color) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_CUSTOM_SECONDARY, color.toArgb())
            .apply()
        customSecondary.value = color
    }
}

object ThemeManager {
    private const val PREFS_NAME = "cooking_prefs"
    private const val KEY_THEME = "app_theme"

    val currentTheme = mutableStateOf(if (com.aetnox.cooking.data.local.AppSettingsManager.getDefaultThemeStyle() == com.aetnox.cooking.data.local.AppThemeStyle.NOTHING) AppTheme.NOTHING else AppTheme.MOCHI)
    val currentStyle = mutableStateOf(com.aetnox.cooking.data.local.AppSettingsManager.getDefaultThemeStyle())

    fun init(context: Context) {
        currentTheme.value = read(context)
        currentStyle.value = if (currentTheme.value == AppTheme.NOTHING) {
            com.aetnox.cooking.data.local.AppThemeStyle.NOTHING
        } else {
            com.aetnox.cooking.data.local.AppThemeStyle.MATERIAL3
        }
        CustomThemeManager.init(context)
    }

    fun read(context: Context): AppTheme {
        val name = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_THEME, null)
        val defaultStyle = com.aetnox.cooking.data.local.AppSettingsManager.getDefaultThemeStyle()
        val defaultTheme = if (defaultStyle == com.aetnox.cooking.data.local.AppThemeStyle.NOTHING) AppTheme.NOTHING else AppTheme.MOCHI
        return name?.let { runCatching { AppTheme.valueOf(it) }.getOrNull() } ?: defaultTheme
    }

    fun setTheme(context: Context, theme: AppTheme) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME, theme.name)
            .apply()
        currentTheme.value = theme

        val style = if (theme == AppTheme.NOTHING) {
            com.aetnox.cooking.data.local.AppThemeStyle.NOTHING
        } else {
            com.aetnox.cooking.data.local.AppThemeStyle.MATERIAL3
        }
        currentStyle.value = style

        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            com.aetnox.cooking.data.local.AppSettingsManager.setThemeStyle(context, style)
        }

        if (theme == AppTheme.NOTHING) {
            com.aetnox.cooking.ui.util.AppIconManager.setAppIcon(context, com.aetnox.cooking.ui.util.AppIconVariant.NOTHING)
        }
    }

    fun setThemeStyle(context: Context, style: com.aetnox.cooking.data.local.AppThemeStyle) {
        currentStyle.value = style
        val targetTheme = if (style == com.aetnox.cooking.data.local.AppThemeStyle.NOTHING) AppTheme.NOTHING else AppTheme.SYSTEM
        setTheme(context, targetTheme)
    }

    fun isStartupDark(context: Context): Boolean {
        val theme = read(context)
        val systemDark = (context.resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        return theme.alwaysDark || systemDark
    }

    fun resolveStartupBackgroundColor(context: Context): Color {
        val theme = read(context)
        val dark = isStartupDark(context)
        return when (theme) {
            AppTheme.SYSTEM -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (dark) dynamicDarkColorScheme(context).background else dynamicLightColorScheme(context).background
            } else {
                if (dark) HerbalDarkPalette.surface else HerbalLightPalette.surface
            }
            else -> if (dark) theme.darkPalette().surface else theme.lightPalette().surface
        }
    }
}

val isNothingTheme: Boolean
    @Composable
    get() = ThemeManager.currentTheme.value == AppTheme.NOTHING

/** Три цвета-образца для превью в настройках */
fun themePreviewSwatches(theme: AppTheme): List<Color> = when (theme) {
    AppTheme.SYSTEM -> listOf(
        Color(0xFF1B6B42),
        Color(0xFF725C00),
        Color(0xFFFBFBF6)
    )
    AppTheme.NOTHING -> listOf(
        Color(0xFF000000),
        Color(0xFFD71921),
        Color(0xFF141414)
    )
    AppTheme.CUSTOM -> listOf(
        CustomThemeManager.customPrimary.value,
        CustomThemeManager.customSecondary.value,
        Color(0xFFFBFBFD)
    )
    else -> listOf(
        theme.lightPalette().primary,
        theme.lightPalette().secondary,
        theme.lightPalette().surface
    )
}

// Тёплые «дневные» темы дышат шире — чуть разреженный набор
private val TypographyPlayful = Typography.copy(
    displayLarge = Typography.displayLarge.copy(letterSpacing = 0.5.sp),
    displayMedium = Typography.displayMedium.copy(letterSpacing = 0.4.sp),
    headlineMedium = Typography.headlineMedium.copy(letterSpacing = 0.3.sp),
    titleMedium = Typography.titleMedium.copy(letterSpacing = 0.4.sp),
    bodyLarge = Typography.bodyLarge.copy(letterSpacing = 0.6.sp),
    bodyMedium = Typography.bodyMedium.copy(letterSpacing = 0.4.sp)
)

// Тёмные «вечерние» темы — плотнее и технoчнее: разреженные подписи, плотные заголовки
private val TypographyNight = Typography.copy(
    labelLarge = Typography.labelLarge.copy(letterSpacing = 1.0.sp),
    labelMedium = Typography.labelMedium.copy(letterSpacing = 0.8.sp),
    labelSmall = Typography.labelSmall.copy(letterSpacing = 0.7.sp),
    titleMedium = Typography.titleMedium.copy(letterSpacing = 0.5.sp),
    displayMedium = Typography.displayMedium.copy(letterSpacing = (-0.2).sp),
    headlineMedium = Typography.headlineMedium.copy(letterSpacing = (-0.1).sp)
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CookingTheme(content: @Composable () -> Unit) {
    val theme = ThemeManager.currentTheme.value
    val systemDark = isSystemInDarkTheme()
    val darkTheme = theme.alwaysDark || systemDark

    val context = LocalContext.current

    // Подписка ТОЛЬКО на шрифт (а не на весь AppSettings), с кэшированным initial:
    // загрузка остальных настроек из DataStore на старте не рекомпозирует всё дерево приложения.
    val initialFont = androidx.compose.runtime.remember(context) {
        com.aetnox.cooking.data.local.AppSettingsManager.getCachedAppFont(context)
    }
    val appFontFlow = androidx.compose.runtime.remember(context) {
        com.aetnox.cooking.data.local.AppSettingsManager.getAppFontFlow(context)
    }
    val appFont by appFontFlow.collectAsState(initial = initialFont)

    val customPrimary = if (theme == AppTheme.CUSTOM) CustomThemeManager.customPrimary.value else Color.Unspecified
    val customSecondary = if (theme == AppTheme.CUSTOM) CustomThemeManager.customSecondary.value else Color.Unspecified

    val rawColorScheme = androidx.compose.runtime.remember(theme, darkTheme, customPrimary, customSecondary) {
        when (theme) {
            AppTheme.SYSTEM -> when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
                    if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                darkTheme -> HerbalDarkPalette.toDarkScheme()
                else -> HerbalLightPalette.toLightScheme()
            }
            AppTheme.CUSTOM ->
                if (darkTheme) theme.darkPalette().toDarkScheme()
                else theme.lightPalette().toLightScheme()
            else ->
                if (darkTheme) theme.darkPalette().toDarkScheme()
                else theme.lightPalette().toLightScheme()
        }
    }

    val animationsEnabled = rememberCookinAnimationsEnabled()
    val colorScheme = if (animationsEnabled) {
        val animatedPrimary by androidx.compose.animation.animateColorAsState(rawColorScheme.primary, label = "primary")
        val animatedBackground by androidx.compose.animation.animateColorAsState(rawColorScheme.background, label = "bg")
        val animatedSurface by androidx.compose.animation.animateColorAsState(rawColorScheme.surface, label = "surface")
        val animatedOnSurface by androidx.compose.animation.animateColorAsState(rawColorScheme.onSurface, label = "onSurface")

        androidx.compose.runtime.remember(
            rawColorScheme,
            animatedPrimary,
            animatedBackground,
            animatedSurface,
            animatedOnSurface
        ) {
            rawColorScheme.copy(
                primary = animatedPrimary,
                background = animatedBackground,
                surface = animatedSurface,
                onSurface = animatedOnSurface
            )
        }
    } else {
        rawColorScheme
    }

    // Переопределяем семейство шрифтов для всей Typography, если выбран нестандартный шрифт
    val typography = androidx.compose.runtime.remember(theme, appFont) {
        val baseTypography = when (theme) {
            AppTheme.NOTHING -> TypographyNothing
            AppTheme.MOCHI, AppTheme.BAKERY, AppTheme.GARDEN -> TypographyPlayful
            AppTheme.NIGHT_CHEF, AppTheme.CHOCOLATE, AppTheme.NEON -> TypographyNight
            else -> Typography
        }
        if (appFont != AppFont.SYSTEM) {
            val selectedFontFamily = when (appFont) {
                AppFont.SYSTEM -> FontFamily.Default
                AppFont.NOTHING_DOT -> NDotFontFamily
                AppFont.MONOSPACE -> FontFamily.Monospace
                AppFont.SERIF -> FontFamily.Serif
                AppFont.CURSIVE -> FontFamily.Cursive
            }
            androidx.compose.material3.Typography(
                displayLarge = baseTypography.displayLarge.copy(fontFamily = selectedFontFamily),
                displayMedium = baseTypography.displayMedium.copy(fontFamily = selectedFontFamily),
                displaySmall = baseTypography.displaySmall.copy(fontFamily = selectedFontFamily),
                headlineLarge = baseTypography.headlineLarge.copy(fontFamily = selectedFontFamily),
                headlineMedium = baseTypography.headlineMedium.copy(fontFamily = selectedFontFamily),
                headlineSmall = baseTypography.headlineSmall.copy(fontFamily = selectedFontFamily),
                titleLarge = baseTypography.titleLarge.copy(fontFamily = selectedFontFamily),
                titleMedium = baseTypography.titleMedium.copy(fontFamily = selectedFontFamily),
                titleSmall = baseTypography.titleSmall.copy(fontFamily = selectedFontFamily),
                bodyLarge = baseTypography.bodyLarge.copy(fontFamily = selectedFontFamily),
                bodyMedium = baseTypography.bodyMedium.copy(fontFamily = selectedFontFamily),
                bodySmall = baseTypography.bodySmall.copy(fontFamily = selectedFontFamily),
                labelLarge = baseTypography.labelLarge.copy(fontFamily = selectedFontFamily),
                labelMedium = baseTypography.labelMedium.copy(fontFamily = selectedFontFamily),
                labelSmall = baseTypography.labelSmall.copy(fontFamily = selectedFontFamily),
            )
        } else {
            baseTypography
        }
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    // One Material 3 Expressive motion language, independent of the chosen palette.
    val motionScheme = androidx.compose.runtime.remember { CookinMotionScheme() }
    val windowLayout = rememberCookinWindowLayout()

    androidx.compose.runtime.CompositionLocalProvider(
        LocalCookinWindowLayout provides windowLayout
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            motionScheme = motionScheme,
            content = content
        )
    }
}
