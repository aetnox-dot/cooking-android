package com.aetnox.cooking.ui.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

enum class AppIconVariant(
    private val ruLabel: String,
    private val enLabel: String,
    val aliasName: String
) {
    DEFAULT("🎨 Полноцветная фирменная", "🎨 Full Color Brand", "com.aetnox.cooking.MainActivityAliasDefault"),
    MOCHI("🥟 Шеф Моти (2.0.0)", "🥟 Chef Mochi (2.0.0)", "com.aetnox.cooking.MainActivityAliasMochi"),
    NEON("✨ Неоновая кулинария", "✨ Neon Culinary", "com.aetnox.cooking.MainActivityAliasNeon"),
    NIGHT_CHEF("🌙 Ночной Шеф", "🌙 Night Chef", "com.aetnox.cooking.MainActivityAliasNightChef"),
    NOTHING("⚫ Nothing (Dot Style)", "⚫ Nothing (Dot Style)", "com.aetnox.cooking.MainActivityAliasNothing");

    val label: String
        get() = AppLocaleManager.tr(ruLabel, enLabel)
}

object AppIconManager {
    private const val PREFS_NAME = "cooking_prefs"
    private const val KEY_APP_ICON = "app_icon_variant"
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val currentIconVariant = mutableStateOf(AppIconVariant.DEFAULT)

    fun init(context: Context) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val defaultVariant = if (com.aetnox.cooking.data.remote.DeviceUtils.isNothingDevice()) AppIconVariant.NOTHING else AppIconVariant.DEFAULT
        val name = prefs.getString(KEY_APP_ICON, defaultVariant.name)
        val variant = runCatching { AppIconVariant.valueOf(name!!) }.getOrDefault(defaultVariant)
        currentIconVariant.value = variant
        // Проверяем состояние alias-компонентов асинхронно и вызываем setComponentEnabledSetting
        // ТОЛЬКО при реальном расхождении — иначе PackageManager на каждом старте шлёт
        // системный broadcast ACTION_PACKAGE_CHANGED и вешает UI на 1-2 секунды.
        ioScope.launch {
            syncAppIconState(appContext, variant)
        }
    }

    fun setAppIcon(context: Context, variant: AppIconVariant) {
        val appContext = context.applicationContext
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_APP_ICON, variant.name)
            .apply()

        currentIconVariant.value = variant
        ioScope.launch {
            syncAppIconState(appContext, variant)
        }
    }

    private fun syncAppIconState(context: Context, activeVariant: AppIconVariant) {
        val pm = context.packageManager

        // Ensure main target activity is enabled (only write if explicitly disabled)
        runCatching {
            val mainComp = ComponentName(context.packageName, "com.aetnox.cooking.MainActivity")
            val currentMainState = pm.getComponentEnabledSetting(mainComp)
            if (currentMainState == PackageManager.COMPONENT_ENABLED_STATE_DISABLED ||
                currentMainState == PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER
            ) {
                pm.setComponentEnabledSetting(
                    mainComp,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
        }

        // Toggle launcher alias components only when their effective state actually differs
        AppIconVariant.entries.forEach { item ->
            val compName = ComponentName(context.packageName, item.aliasName)
            val shouldBeEnabled = item == activeVariant
            val currentState = runCatching { pm.getComponentEnabledSetting(compName) }
                .getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            val isCurrentlyEnabled = when (currentState) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER -> false
                else -> item == AppIconVariant.DEFAULT // В AndroidManifest по умолчанию включён только DEFAULT
            }
            if (isCurrentlyEnabled == shouldBeEnabled) return@forEach

            val targetState = if (shouldBeEnabled) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            try {
                pm.setComponentEnabledSetting(
                    compName,
                    targetState,
                    PackageManager.DONT_KILL_APP
                )
            } catch (_: Exception) {
                // Safe fallback
            }
        }
    }
}
