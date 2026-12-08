package com.aetnox.cooking.ui.util

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object OnboardingManager {
    private const val PREFS_NAME = "cooking_prefs"
    private const val KEY_ONBOARDING_COMPLETED = "is_onboarding_completed"
    private const val KEY_TOUR_COMPLETED = "is_main_tour_completed"
    private const val KEY_RECIPE_EDIT_TOUR_COMPLETED = "is_recipe_edit_tour_completed"
    private const val KEY_QUICK_START_DISMISSED = "is_quick_start_dismissed"

    private val _onboardingCompletedFlow = MutableStateFlow<Boolean?>(null)
    val onboardingCompletedFlow: StateFlow<Boolean?> = _onboardingCompletedFlow.asStateFlow()

    private val _tourActiveFlow = MutableStateFlow(false)
    val tourActiveFlow: StateFlow<Boolean> = _tourActiveFlow.asStateFlow()

    private val _quickStartDismissedFlow = MutableStateFlow<Boolean?>(null)
    val quickStartDismissedFlow: StateFlow<Boolean?> = _quickStartDismissedFlow.asStateFlow()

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

    fun isTourCompleted(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_TOUR_COMPLETED, false)
    }

    fun startTour() {
        _tourActiveFlow.value = true
    }

    fun completeTour(context: Context) {
        getPrefs(context).edit().putBoolean(KEY_TOUR_COMPLETED, true).apply()
        _tourActiveFlow.value = false
    }

    fun isRecipeEditTourCompleted(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_RECIPE_EDIT_TOUR_COMPLETED, false)
    }

    fun completeRecipeEditTour(context: Context) {
        getPrefs(context).edit().putBoolean(KEY_RECIPE_EDIT_TOUR_COMPLETED, true).apply()
    }

    fun isQuickStartDismissed(context: Context): Boolean {
        val dismissed = getPrefs(context).getBoolean(KEY_QUICK_START_DISMISSED, false)
        _quickStartDismissedFlow.value = dismissed
        return dismissed
    }

    fun setQuickStartDismissed(context: Context, dismissed: Boolean = true) {
        getPrefs(context).edit().putBoolean(KEY_QUICK_START_DISMISSED, dismissed).apply()
        _quickStartDismissedFlow.value = dismissed
    }

    fun resetOnboarding(context: Context) {
        getPrefs(context).edit()
            .putBoolean(KEY_ONBOARDING_COMPLETED, false)
            .putBoolean(KEY_TOUR_COMPLETED, false)
            .putBoolean(KEY_RECIPE_EDIT_TOUR_COMPLETED, false)
            .putBoolean(KEY_QUICK_START_DISMISSED, false)
            .apply()
        _onboardingCompletedFlow.value = false
        _quickStartDismissedFlow.value = false
        _tourActiveFlow.value = false
    }
}
