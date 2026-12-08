package com.aetnox.cooking

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import com.aetnox.cooking.ui.navigation.CookingNavHost
import com.aetnox.cooking.ui.theme.CookingTheme
import com.aetnox.cooking.ui.theme.ThemeManager
import com.aetnox.cooking.ui.util.ActiveCookingManager
import com.aetnox.cooking.ui.util.LogoManager
import com.aetnox.cooking.ui.util.ViewModeManager

class MainActivity : ComponentActivity() {

    private var initialRecipeId by mutableStateOf<Long?>(null)
    private var initialStepIndex by mutableStateOf<Int?>(null)
    private var pendingCloudDeepLink by mutableStateOf<com.aetnox.cooking.domain.util.CookinDeepLink?>(null)

    override fun attachBaseContext(newBase: android.content.Context) {
        val prefs = newBase.getSharedPreferences("cooking_prefs", MODE_PRIVATE)
        val code = prefs.getString("app_language", "ru") ?: "ru"
        val locale = java.util.Locale.forLanguageTag(code)
        java.util.Locale.setDefault(locale)
        // Сохраняем newBase как baseContext (у него outerContext == this Activity и isUiContext == true,
        // иначе PrintManager.print падает с IllegalStateException("Can print only from an activity")),
        // а локаль накладываем через applyOverrideConfiguration до создания ресурсов.
        super.attachBaseContext(newBase)
        val overrideConfig = android.content.res.Configuration().apply {
            setLocale(locale)
        }
        applyOverrideConfiguration(overrideConfig)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.init(this)
        val isStartupDark = ThemeManager.isStartupDark(this)
        val startupBgArgb = ThemeManager.resolveStartupBackgroundColor(this).toArgb()
        setTheme(if (isStartupDark) R.style.Theme_Cooking_BaseDark else R.style.Theme_Cooking_BaseLight)
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(startupBgArgb))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                splashScreen.setOnExitAnimationListener { splashView ->
                    runCatching {
                        splashView.setBackgroundColor(startupBgArgb)
                        splashView.animate()
                            .alpha(0f)
                            .setDuration(180L)
                            .withEndAction {
                                runCatching {
                                    if (splashView.parent != null) {
                                        splashView.remove()
                                    }
                                }
                            }
                            .start()
                    }.onFailure {
                        runCatching {
                            if (splashView.parent != null) {
                                splashView.remove()
                            }
                        }
                    }
                }
            }
        }
        com.aetnox.cooking.ui.theme.CookinAnimationSettings.refreshAsync(this)
        ViewModeManager.init(this)
        LogoManager.init(this)
        com.aetnox.cooking.ui.util.AppIconManager.init(this)
        com.aetnox.cooking.ui.util.AppLocaleManager.init(this)
        ActiveCookingManager.init(this)
        enableEdgeToEdge()
        window.isNavigationBarContrastEnforced = false

        checkNotificationPermission()
        handleDeepLinkIntent(intent)

        setContent {
            CookingTheme {
                val backgroundColor = androidx.compose.material3.MaterialTheme.colorScheme.background
                androidx.compose.runtime.LaunchedEffect(backgroundColor) {
                    window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(backgroundColor.toArgb()))
                }
                androidx.compose.material3.Surface(
                    color = backgroundColor,
                    modifier = androidx.compose.ui.Modifier.fillMaxSize()
                ) {
                    CookingNavHost(
                        initialRecipeId = initialRecipeId,
                        initialStepIndex = initialStepIndex,
                        onNavigatedToDeepLink = {
                            initialRecipeId = null
                            initialStepIndex = null
                        },
                        pendingCloudDeepLink = pendingCloudDeepLink,
                        onConsumedCloudDeepLink = {
                            pendingCloudDeepLink = null
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        com.aetnox.cooking.ui.theme.CookinAnimationSettings.refreshAsync(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLinkIntent(intent)
    }

    private fun checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        val recipeId = intent?.getLongExtra("OPEN_RECIPE_ID", -1L) ?: -1L
        val stepIndex = intent?.getIntExtra("OPEN_STEP_INDEX", -1) ?: -1
        if (recipeId > 0) {
            initialRecipeId = recipeId
            initialStepIndex = if (stepIndex >= 0) stepIndex else 0
            return
        }

        val uriStr = intent?.data?.toString()
            ?: intent?.getStringExtra(Intent.EXTRA_TEXT)
        val parsed = com.aetnox.cooking.domain.util.CookinDeepLinkParser.parse(uriStr)
        if (parsed != null) {
            pendingCloudDeepLink = parsed
        }
    }
}
