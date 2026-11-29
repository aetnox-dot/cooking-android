package com.aetnox.cooking

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.platform.app.InstrumentationRegistry
import com.aetnox.cooking.ui.component.ActiveCookingTicker
import com.aetnox.cooking.ui.theme.CookinTabTransition
import com.aetnox.cooking.ui.util.ActiveCookingManager
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
class CookingControlsRegressionTest {
    @get:Rule val compose = createComposeRule()
    private enum class Tab { BOOK, SETTINGS }

    @Test fun rapidTabReversalsKeepTheFinalDestination() {
        val tab = mutableStateOf(Tab.BOOK)
        compose.setContent {
            MaterialTheme(motionScheme = MotionScheme.expressive()) {
                val stateHolder = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
                CookinTabTransition(tab.value) { current ->
                    stateHolder.SaveableStateProvider(current) { Text(current.name) }
                }
            }
        }
        compose.mainClock.autoAdvance = false
        repeat(10) {
            compose.runOnUiThread { tab.value = Tab.SETTINGS }
            compose.mainClock.advanceTimeBy(48)
            compose.runOnUiThread { tab.value = Tab.BOOK }
            compose.mainClock.advanceTimeBy(48)
        }
        compose.mainClock.advanceTimeBy(3000)
        compose.onNodeWithText("BOOK").assertExists()
        compose.onNodeWithText("SETTINGS").assertDoesNotExist()
    }

    @Test fun dismissKeepsTickerContentUntilExitCompletes() {
        val context = InstrumentationRegistry.getInstrumentation().context
        val id = -901L
        compose.runOnUiThread {
            ActiveCookingManager.saveProgress(context, id, "Regression cooking", 0, 2, emptySet(), emptySet(), 4.0)
        }
        try {
            compose.setContent {
                MaterialTheme(motionScheme = MotionScheme.expressive()) { ActiveCookingTicker({ _, _ -> }) }
            }
            compose.onNodeWithText("Regression cooking").assertExists()
            compose.mainClock.autoAdvance = false
            compose.runOnUiThread { ActiveCookingManager.clearSession(context, id) }
            compose.mainClock.advanceTimeBy(48)
            compose.onNodeWithText("Regression cooking").assertExists()
            compose.mainClock.advanceTimeBy(3000)
            compose.onNodeWithText("Regression cooking").assertDoesNotExist()
        } finally {
            compose.runOnUiThread { ActiveCookingManager.clearSession(context, id) }
        }
    }

    @Test fun timerAcceptsRapidStartPauseAndAddBeforeFirstStart() {
        val context = InstrumentationRegistry.getInstrumentation().context
        val id = -902L
        compose.runOnUiThread {
            try {
                ActiveCookingManager.saveProgress(context, id, "Timer regression", 0, 2, emptySet(), emptySet(), 4.0)
                ActiveCookingManager.ensureTimer(context, id, 1, 120)
                ActiveCookingManager.addSecondsToTimer(context, id, 1, 60)
                assertEquals(180, ActiveCookingManager.getSessionForRecipe(id)!!.activeTimers[1]!!.secondsRemaining)
                repeat(20) {
                    ActiveCookingManager.startOrPauseTimer(context, id, 1, 180)
                    assertTrue(ActiveCookingManager.getSessionForRecipe(id)!!.activeTimers[1]!!.isRunning)
                    ActiveCookingManager.startOrPauseTimer(context, id, 1, 180)
                    assertFalse(ActiveCookingManager.getSessionForRecipe(id)!!.activeTimers[1]!!.isRunning)
                }
            } finally {
                ActiveCookingManager.clearSession(context, id)
            }
        }
    }
}
