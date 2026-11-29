package com.aetnox.cooking.ui.util

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object OnboardingManager {
    private const val PREFS_NAME = "cooking_prefs"
    private const val KEY_ONBOARDING_COMPLETED = "is_onboarding_completed"

    private val _onboardingCompletedFlow = MutableStateFlow<Boolean?>(null)
    val onboardingCompletedFlow: StateFlow<Boolean?> = _onboardingCompletedFlow.asStateFlow()

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun isOnboardingCompleted(context: Context): Boolean {
        val completed = getPrefs(context).getBoolean(KEY_ONBOARDING_COMPLETED, false)
        _onboardingCompletedFlow.value = completed
        return completed
    }

    fun setOnboardingCompleted(context: Context, completed: Boolean = true) {
        getPrefs(context).edit().putBoolean(KEY_ONBOARDING_COMPLETED, completed).apply()
        _onboardingCompletedFlow.value = completed
    }

    fun resetOnboarding(context: Context) {
        setOnboardingCompleted(context, false)
    }
}
