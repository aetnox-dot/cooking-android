package com.aetnox.cooking.ui.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Резервный BroadcastReceiver для AlarmManager: срабатывает точно в момент истечения таймера,
 * даже если процесс был заморожен или выгружен системой.
 */
class TimerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_TIMER_ALARM) return
        val recipeId = intent.getLongExtra(EXTRA_RECIPE_ID, -1L)
        val stepNumber = intent.getIntExtra(EXTRA_STEP_NUMBER, -1)
        if (recipeId > 0L && stepNumber >= 0) {
            ActiveCookingManager.onAlarmTriggered(context, recipeId, stepNumber)
        }
    }

    companion object {
        const val ACTION_TIMER_ALARM = "com.aetnox.cooking.TIMER_ALARM"
        const val EXTRA_RECIPE_ID = "RECIPE_ID"
        const val EXTRA_STEP_NUMBER = "STEP_NUMBER"
    }
}
