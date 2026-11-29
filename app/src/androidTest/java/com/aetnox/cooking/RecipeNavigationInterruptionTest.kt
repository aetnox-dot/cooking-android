package com.aetnox.cooking

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.aetnox.cooking.ui.navigation.popWithMotion
import com.aetnox.cooking.ui.theme.LocalCookinAnimatedVisibilityScope
import com.aetnox.cooking.ui.theme.LocalCookinSharedTransitionScope
import com.aetnox.cooking.ui.theme.sharedRecipeCard
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Exercise real Navigation lifecycles, not just a Boolean AnimatedContent. */
@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3ExpressiveApi::class)
class RecipeNavigationInterruptionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun backDuringExpansionReversesAndStaleBackDoesNotPopParent() {
        lateinit var nav: NavHostController
        var detailOwner: NavBackStackEntry? = null
        compose.setContent {
            MaterialTheme(motionScheme = MotionScheme.expressive()) {
                nav = rememberNavController()
                SharedTransitionLayout {
                    val shared = this
                    NavHost(nav, startDestination = "book",
                        enterTransition = { EnterTransition.None },
                        exitTransition = { ExitTransition.None }) {
                        composable("book") {
                            CompositionLocalProvider(LocalCookinSharedTransitionScope provides shared,
                                LocalCookinAnimatedVisibilityScope provides this) {
                                Box(Modifier.size(120.dp).sharedRecipeCard(42).testTag("book"))
                            }
                        }
                        composable("recipe") { owner ->
                            detailOwner = owner
                            CompositionLocalProvider(LocalCookinSharedTransitionScope provides shared,
                                LocalCookinAnimatedVisibilityScope provides this) {
                                Box(Modifier.fillMaxSize().sharedRecipeCard(42).testTag("recipe"))
                            }
                        }
                    }
                }
            }
        }
        compose.mainClock.autoAdvance = false
        repeat(5) {
            compose.runOnUiThread { nav.navigate("recipe") }
            compose.mainClock.advanceTimeBy(64)
            compose.runOnUiThread {
                nav.popWithMotion(detailOwner)
                nav.popWithMotion(detailOwner)
                assertEquals("book", nav.currentDestination?.route)
            }
            compose.mainClock.advanceTimeBy(3000)
            compose.onNodeWithTag("book").assertExists()
            compose.onNodeWithTag("recipe").assertDoesNotExist()
        }
    }
}
