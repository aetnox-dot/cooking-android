package com.aetnox.cooking

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.aetnox.cooking.ui.theme.LocalCookinAnimatedVisibilityScope
import com.aetnox.cooking.ui.theme.LocalCookinSharedTransitionScope
import com.aetnox.cooking.ui.theme.recipeChromeMotion
import com.aetnox.cooking.ui.theme.sharedRecipeCard
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3ExpressiveApi::class)
class RecipeContainerMotionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun chromeReturnsBeforeContainerHasFinishedCollapsing() {
        val opened = mutableStateOf(false)
        compose.setContent {
            MaterialTheme(motionScheme = MotionScheme.expressive()) {
                SharedTransitionLayout {
                    val shared = this
                    AnimatedContent(opened.value, transitionSpec = { fadeIn() togetherWith fadeOut() }) { detail ->
                        CompositionLocalProvider(
                            LocalCookinSharedTransitionScope provides shared,
                            LocalCookinAnimatedVisibilityScope provides this
                        ) {
                            Box(Modifier.fillMaxSize()) {
                                Box(Modifier.size(if (detail) 300.dp else 120.dp)
                                    .sharedRecipeCard(42).background(Color.Blue))
                                if (!detail) Box(Modifier.size(40.dp).recipeChromeMotion().testTag("chrome"))
                            }
                        }
                    }
                }
            }
        }
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { opened.value = true }
        compose.mainClock.advanceTimeBy(3000)
        compose.runOnUiThread { opened.value = false }
        compose.mainClock.advanceTimeBy(160)
        val enteringTop = compose.onNodeWithTag("chrome").fetchSemanticsNode().boundsInRoot.top
        org.junit.Assert.assertTrue("Chrome should still be moving in from the bottom", enteringTop > 0f)
        compose.mainClock.advanceTimeBy(3000)
        val settledTop = compose.onNodeWithTag("chrome").fetchSemanticsNode().boundsInRoot.top
        org.junit.Assert.assertEquals(0f, settledTop, 1f)
    }

    @Test fun sharedContainerSurvivesRapidReversalsAndRestoresChrome() {
        val opened = mutableStateOf(false)
        compose.setContent {
            MaterialTheme(motionScheme = MotionScheme.expressive()) {
                SharedTransitionLayout {
                    val shared = this
                    AnimatedContent(opened.value, transitionSpec = { fadeIn() togetherWith fadeOut() }) { detail ->
                        CompositionLocalProvider(
                            LocalCookinSharedTransitionScope provides shared,
                            LocalCookinAnimatedVisibilityScope provides this
                        ) {
                            Box(Modifier.fillMaxSize()) {
                                Box(Modifier.size(if (detail) 300.dp else 120.dp)
                                    .sharedRecipeCard(42).background(Color.Blue)
                                    .testTag(if (detail) "detail" else "card"))
                                if (!detail) Box(Modifier.size(40.dp).recipeChromeMotion().testTag("chrome"))
                            }
                        }
                    }
                }
            }
        }
        compose.mainClock.autoAdvance = false
        repeat(8) {
            compose.runOnUiThread { opened.value = true }
            compose.mainClock.advanceTimeBy(64)
            compose.runOnUiThread { opened.value = false }
            compose.mainClock.advanceTimeBy(64)
        }
        compose.mainClock.advanceTimeBy(3000)
        compose.onNodeWithTag("card").assertExists()
        compose.onNodeWithTag("chrome").assertExists()
        org.junit.Assert.assertEquals(
            "Chrome must return to its resting position after rapid reversals",
            0f, compose.onNodeWithTag("chrome").fetchSemanticsNode().boundsInRoot.top, 1f
        )
        compose.onNodeWithTag("detail").assertDoesNotExist()
        compose.runOnUiThread { opened.value = true }
        compose.mainClock.advanceTimeBy(3000)
        compose.onNodeWithTag("detail").assertExists()
        compose.onNodeWithTag("card").assertDoesNotExist()
    }
}
