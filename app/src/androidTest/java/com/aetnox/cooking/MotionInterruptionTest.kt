package com.aetnox.cooking

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.animation.AnimatedVisibility
import com.aetnox.cooking.ui.theme.cookinExpandIn
import com.aetnox.cooking.ui.theme.cookinCollapseOut
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
class MotionInterruptionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun reversingExitKeepsContentAndEventuallyRemovesIt() {
        val visible = mutableStateOf(true)
        compose.setContent {
            MaterialTheme(motionScheme = MotionScheme.expressive()) {
                Box(Modifier.size(200.dp).testTag("host")) {
                AnimatedVisibility(visible.value, enter = cookinExpandIn(), exit = cookinCollapseOut()) {
                    Box(Modifier.size(100.dp).testTag("panel"))
                }
                }
            }
        }
        compose.mainClock.autoAdvance = false
        repeat(8) {
            compose.runOnUiThread { visible.value = false }
            compose.mainClock.advanceTimeBy(48)
            compose.onNodeWithTag("panel").assertExists()
            compose.runOnUiThread { visible.value = true }
            compose.mainClock.advanceTimeBy(48)
        }
        compose.mainClock.advanceTimeBy(3000)
        compose.onNodeWithTag("panel").assertExists()
        compose.runOnUiThread { visible.value = false }
        compose.mainClock.advanceTimeBy(3000)
        compose.onNodeWithTag("panel").assertDoesNotExist()
    }
}
