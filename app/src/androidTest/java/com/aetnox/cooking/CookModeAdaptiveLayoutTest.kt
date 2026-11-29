package com.aetnox.cooking

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.aetnox.cooking.data.database.AppDatabase
import com.aetnox.cooking.data.entity.IngredientEntity
import com.aetnox.cooking.data.entity.RecipeEntity
import com.aetnox.cooking.data.entity.StepEntity
import com.aetnox.cooking.data.repository.RecipeRepository
import com.aetnox.cooking.ui.screen.CookModeScreen
import com.aetnox.cooking.ui.screen.CookViewTab
import com.aetnox.cooking.ui.theme.CookinWidthClass
import com.aetnox.cooking.ui.theme.CookinWindowLayout
import com.aetnox.cooking.ui.theme.CookingTheme
import com.aetnox.cooking.ui.theme.LocalCookinWindowLayout
import com.aetnox.cooking.ui.util.ActiveCookingManager
import com.aetnox.cooking.ui.util.AppLocaleManager
import com.aetnox.cooking.ui.viewmodel.CookModeViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class CookModeAdaptiveLayoutTest {

    @get:Rule
    val compose = createComposeRule()

    private lateinit var db: AppDatabase
    private lateinit var repository: RecipeRepository
    private var recipeId: Long = 0L

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = RecipeRepository(db.recipeDao())

        recipeId = runBlocking {
            db.recipeDao().saveFullRecipe(
                recipe = RecipeEntity(
                    title = "Адаптивная паста",
                    prepTimeMinutes = 10,
                    cookTimeMinutes = 15,
                    servingsEnabled = true,
                    baseServings = 4.0,
                    yieldUnit = "порций",
                    chefHeatingType = "Средний огонь",
                    chefTemperature = "180°C",
                    chefTiming = "10 мин",
                    chefReadinessSign = "Золотистая корочка",
                    notes = "Подавать горячей"
                ),
                ingredients = listOf(
                    IngredientEntity(
                        recipeId = 0,
                        name = "Спагетти",
                        amount = 300.0,
                        unit = "г",
                        groupName = "Основа"
                    ),
                    IngredientEntity(
                        recipeId = 0,
                        name = "Оливковое масло",
                        amount = 30.0,
                        unit = "мл",
                        groupName = "Соус"
                    ),
                    IngredientEntity(
                        recipeId = 0,
                        name = "Чеснок",
                        amount = 2.0,
                        unit = "шт",
                        groupName = "Соус"
                    )
                ),
                steps = listOf(
                    StepEntity(
                        recipeId = 0,
                        stepNumber = 1,
                        instructionText = "Отварите [Спагетти] в кипящей воде в течение {{Таймер:8 минут}}."
                    ),
                    StepEntity(
                        recipeId = 0,
                        stepNumber = 2,
                        instructionText = "Прогрейте [Оливковое масло] с [Чеснок] на сковороде 2 минуты."
                    )
                ),
                tags = listOf("Итальянская", "Быстро")
            )
        }
    }

    @After
    fun tearDown() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        compose.runOnUiThread {
            ActiveCookingManager.clearSession(context, recipeId)
        }
        db.close()
    }

    private fun setCookModeContent(
        widthDp: Dp,
        heightDp: Dp,
        layoutBuilder: (windowBounds: Rect, hingeThicknessPx: Float) -> CookinWindowLayout,
        initialTab: CookViewTab = CookViewTab.STEP_BY_STEP
    ): CookModeViewModel {
        val viewModel = CookModeViewModel(repository, recipeId)
        compose.setContent {
            CookingTheme {
                var containerBounds by remember { mutableStateOf<Rect?>(null) }
                val hingePx = with(LocalDensity.current) { 12.dp.toPx() }
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopStart
                ) {
                    Box(
                        modifier = Modifier
                            .requiredSize(widthDp, heightDp)
                            .onGloballyPositioned { coords ->
                                containerBounds = coords.boundsInWindow()
                            }
                    ) {
                        val bounds = containerBounds
                        if (bounds != null && bounds.width > 0f && bounds.height > 0f) {
                            val windowLayout = layoutBuilder(bounds, hingePx)
                            CompositionLocalProvider(LocalCookinWindowLayout provides windowLayout) {
                                CookModeScreen(
                                    viewModel = viewModel,
                                    initialTab = initialTab,
                                    onNavigateBack = {},
                                    onNavigateToEdit = {},
                                    recipeId = recipeId
                                )
                            }
                        }
                    }
                }
            }
        }
        compose.waitUntil(timeoutMillis = 5000) {
            compose.onAllNodesWithText("Адаптивная паста").fetchSemanticsNodes().isNotEmpty()
        }
        return viewModel
    }

    @Test
    fun compactPhone_singleColumnPrepPinnedButtonAndModalIngredientsPreservesTimer() {
        val viewModel = setCookModeContent(
            widthDp = 390.dp,
            heightDp = 844.dp,
            layoutBuilder = { _, _ ->
                CookinWindowLayout(
                    widthClass = CookinWidthClass.COMPACT,
                    widthDp = 390.dp,
                    heightDp = 844.dp,
                    isMediumOrWider = false,
                    isTwoPane = false
                )
            }
        )

        // Prep step (0): single column (no left prep pane), pinned start button
        compose.onNodeWithTag("cook_left_prep_pane").assertDoesNotExist()
        compose.onNodeWithTag("cook_bottom_nav_bar").assertIsDisplayed()
        compose.onNodeWithText(AppLocaleManager.tr("Начать готовку", "Start cooking")).performClick()
        compose.waitForIdle()

        assertEquals(1, viewModel.uiState.value.activeStepIndex)
        compose.onNodeWithTag("cook_ingredients_overlay_chip").assertIsDisplayed()

        // Start timer before opening ingredients sheet
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        compose.runOnUiThread {
            viewModel.startOrPauseStepTimer(context, stepNumber = 1, durationSeconds = 480, running = true)
        }
        compose.waitForIdle()
        assertTrue(viewModel.uiState.value.stepTimers[1]?.isRunning == true)

        // Open ingredients modal bottom sheet and verify step & timer are preserved
        compose.onNodeWithTag("cook_ingredients_overlay_chip").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("cook_ingredients_modal_sheet").assertIsDisplayed()
        assertEquals(1, viewModel.uiState.value.activeStepIndex)
        assertTrue(viewModel.uiState.value.stepTimers[1]?.isRunning == true)
    }

    @Test
    fun mediumFoldableUnfolded_prepTwoColumnsCollapsesOnActiveAndReopensOnPrepChip() {
        val viewModel = setCookModeContent(
            widthDp = 673.dp,
            heightDp = 841.dp,
            layoutBuilder = { _, _ ->
                CookinWindowLayout(
                    widthClass = CookinWidthClass.MEDIUM,
                    widthDp = 673.dp,
                    heightDp = 841.dp,
                    isMediumOrWider = true,
                    isTwoPane = false
                )
            }
        )

        // Prep step (0): 2-column layout with left ingredients pane + right start card
        compose.onNodeWithTag("cook_left_prep_pane").assertIsDisplayed()
        compose.onNodeWithText(AppLocaleManager.tr("Всё готово к старту", "Ready to cook")).assertIsDisplayed()
        compose.onNodeWithText(AppLocaleManager.tr("Начать готовку", "Start cooking")).performClick()

        compose.waitUntil(timeoutMillis = 5000) {
            compose.onAllNodesWithText(AppLocaleManager.tr("ШАГ 1 ИЗ 2", "STEP 1 OF 2"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitForIdle()

        // Left pane collapsed, step container <= 720dp, bottom nav pinned, ingredients chip visible
        assertEquals(1, viewModel.uiState.value.activeStepIndex)
        compose.onNodeWithTag("cook_left_prep_pane").assertDoesNotExist()
        compose.onNodeWithTag("cook_step_card_container_1").assertIsDisplayed()
        compose.onNodeWithTag("cook_bottom_nav_bar").assertIsDisplayed()
        compose.onNodeWithTag("cook_ingredients_overlay_chip").assertIsDisplayed()

        // Clicking Preparation pill smoothly restores left pane
        compose.onNodeWithText(AppLocaleManager.tr("Подготовка", "Preparation")).performClick()
        compose.waitUntil(timeoutMillis = 5000) {
            viewModel.uiState.value.activeStepIndex == 0
        }
        compose.waitForIdle()
        compose.onNodeWithTag("cook_left_prep_pane").assertIsDisplayed()
    }

    @Test
    fun expandedTablet_capsStepWidthAt720dpOpensSideSheetWithoutResettingAndOverviewIsTwoPane() {
        val viewModel = setCookModeContent(
            widthDp = 1280.dp,
            heightDp = 800.dp,
            layoutBuilder = { _, _ ->
                CookinWindowLayout(
                    widthClass = CookinWidthClass.EXPANDED,
                    widthDp = 1280.dp,
                    heightDp = 800.dp,
                    useNavRail = true,
                    isMediumOrWider = true,
                    isTwoPane = true
                )
            }
        )

        compose.onNodeWithTag("cook_left_prep_pane").assertIsDisplayed()
        compose.onNodeWithText(AppLocaleManager.tr("Начать готовку", "Start cooking")).performClick()
        compose.waitUntil(timeoutMillis = 5000) {
            viewModel.uiState.value.activeStepIndex == 1
        }
        compose.waitForIdle()

        val density = InstrumentationRegistry.getInstrumentation().targetContext.resources.displayMetrics.density
        val stepNode = compose.onNodeWithTag("cook_step_card_container_1").fetchSemanticsNode()
        val stepWidthDp = stepNode.size.width / density
        assertTrue("Expected step container width <= 725dp, was ${stepWidthDp}dp", stepWidthDp <= 725f)
        val navRowWidthDp = compose.onNodeWithTag("cook_bottom_nav_bar").fetchSemanticsNode().size.width / density
        assertTrue("Expected bottom nav container >= 720dp on tablet, was ${navRowWidthDp}dp", navRowWidthDp >= 720f)

        // Start timer, then open Expanded side sheet (not modal bottom sheet)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        compose.runOnUiThread {
            viewModel.startOrPauseStepTimer(context, stepNumber = 1, durationSeconds = 480, running = true)
        }
        compose.onNodeWithTag("cook_ingredients_overlay_chip").performClick()
        compose.waitForIdle()

        compose.onNodeWithTag("cook_expanded_side_sheet").assertExists()
        val sheetBounds = compose.onNodeWithTag("cook_expanded_side_sheet").fetchSemanticsNode().boundsInRoot
        val sheetWidthDp = sheetBounds.width / density
        assertTrue("Expected side sheet width in 340..425dp, was ${sheetWidthDp}dp", sheetWidthDp in 340f..425f)
        compose.onNodeWithTag("cook_ingredients_modal_sheet").assertDoesNotExist()
        assertEquals(1, viewModel.uiState.value.activeStepIndex)
        assertTrue(viewModel.uiState.value.stepTimers[1]?.isRunning == true)

        // Close Expanded side sheet and verify step & timer are still preserved
        compose.onNode(
            androidx.compose.ui.test.hasContentDescription(AppLocaleManager.tr("Закрыть", "Close"))
        ).performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("cook_expanded_side_sheet").assertDoesNotExist()
        assertEquals(1, viewModel.uiState.value.activeStepIndex)
        assertTrue(viewModel.uiState.value.stepTimers[1]?.isRunning == true)

        // Switch to Overview tab and verify 2-column layout
        compose.onNodeWithText(AppLocaleManager.tr("Обзор рецепта", "Overview")).performClick()
        compose.waitUntil(timeoutMillis = 5000) {
            compose.onAllNodes(androidx.compose.ui.test.hasTestTag("cook_overview_left_pane"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitForIdle()
        compose.onNodeWithTag("cook_overview_left_pane").assertIsDisplayed()
        compose.onNodeWithTag("cook_overview_right_pane").assertIsDisplayed()
    }

    @Test
    fun tabletopFoldable_splitsStepTextAboveHingeAndControlsTimerBelowHinge() {
        var hingeRect: Rect? = null
        val viewModel = setCookModeContent(
            widthDp = 673.dp,
            heightDp = 841.dp,
            layoutBuilder = { bounds, hingePx ->
                val midY = bounds.top + bounds.height * 0.52f
                val hRect = Rect(bounds.left, midY - hingePx, bounds.right, midY + hingePx)
                hingeRect = hRect
                CookinWindowLayout(
                    widthClass = CookinWidthClass.MEDIUM,
                    widthDp = 673.dp,
                    heightDp = 841.dp,
                    isMediumOrWider = true,
                    isTwoPane = false,
                    isTabletop = true,
                    isSeparatingFold = true,
                    horizontalHingeBounds = hRect
                )
            }
        )

        compose.runOnUiThread {
            viewModel.setActiveStepIndex(1)
        }
        compose.waitForIdle()

        val hRect = hingeRect!!
        compose.onNodeWithTag("cook_tabletop_top_pane").assertIsDisplayed()
        compose.onNodeWithTag("cook_tabletop_bottom_pane").assertIsDisplayed()

        val topPaneBounds = compose.onNodeWithTag("cook_tabletop_top_pane").fetchSemanticsNode().boundsInWindow
        val bottomPaneBounds = compose.onNodeWithTag("cook_tabletop_bottom_pane").fetchSemanticsNode().boundsInWindow

        assertTrue(
            "Top pane bottom (${topPaneBounds.bottom}) must stay above hinge top (${hRect.top})",
            topPaneBounds.bottom <= hRect.top + 2f
        )
        assertTrue(
            "Bottom pane top (${bottomPaneBounds.top}) must stay below hinge bottom (${hRect.bottom})",
            bottomPaneBounds.top >= hRect.bottom - 2f
        )

        // Speak step & Ingredients quick buttons on bottom half
        compose.onNodeWithText(AppLocaleManager.tr("Озвучить шаг", "Speak step")).assertIsDisplayed()
        compose.onNodeWithText(AppLocaleManager.tr("Назад", "Back")).assertIsDisplayed()
        compose.onNodeWithText(AppLocaleManager.tr("Вперёд", "Next")).assertIsDisplayed()
    }

    @Test
    fun bookModeFoldable_alignsColumnsToVerticalHingeInPrepActiveAndOverview() {
        var hingeRect: Rect? = null
        val viewModel = setCookModeContent(
            widthDp = 841.dp,
            heightDp = 673.dp,
            layoutBuilder = { bounds, hingePx ->
                val midX = bounds.left + bounds.width * 0.5f
                val vRect = Rect(midX - hingePx, bounds.top, midX + hingePx, bounds.bottom)
                hingeRect = vRect
                CookinWindowLayout(
                    widthClass = CookinWidthClass.EXPANDED,
                    widthDp = 841.dp,
                    heightDp = 673.dp,
                    useNavRail = true,
                    isMediumOrWider = true,
                    isTwoPane = true,
                    isBookMode = true,
                    isSeparatingFold = true,
                    verticalHingeBounds = vRect
                )
            }
        )

        val vRect = hingeRect!!
        // Prep stage: left pane strictly left of vertical hinge
        val prepLeftBounds = compose.onNodeWithTag("cook_left_prep_pane").fetchSemanticsNode().boundsInWindow
        assertTrue(
            "Prep left pane right (${prepLeftBounds.right}) must not cross hinge left (${vRect.left})",
            prepLeftBounds.right <= vRect.left + 2f
        )

        // Active cooking stage with separating fold: step text left of hinge, timer/nav right of hinge
        compose.runOnUiThread {
            viewModel.setActiveStepIndex(1)
        }
        compose.waitForIdle()
        val bookLeftBounds = compose.onNodeWithTag("cook_book_active_left_pane").fetchSemanticsNode().boundsInWindow
        val bookRightBounds = compose.onNodeWithTag("cook_book_active_right_pane").fetchSemanticsNode().boundsInWindow
        assertTrue(bookLeftBounds.right <= vRect.left + 2f)
        assertTrue(bookRightBounds.left >= vRect.right - 2f)

        // Overview stage: strictly aligned to vertical hinge
        compose.onNodeWithText(AppLocaleManager.tr("Обзор рецепта", "Overview")).performClick()
        compose.waitForIdle()
        val ovLeftBounds = compose.onNodeWithTag("cook_overview_left_pane").fetchSemanticsNode().boundsInWindow
        val ovRightBounds = compose.onNodeWithTag("cook_overview_right_pane").fetchSemanticsNode().boundsInWindow
        assertTrue(
            "Overview left pane right (${ovLeftBounds.right}) must not cross hinge left (${vRect.left})",
            ovLeftBounds.right <= vRect.left + 2f
        )
        assertTrue(
            "Overview right pane left (${ovRightBounds.left}) must not cross hinge right (${vRect.right})",
            ovRightBounds.left >= vRect.right - 2f
        )
    }
}
