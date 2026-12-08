package com.aetnox.cooking.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.aetnox.cooking.data.database.AppDatabase
import com.aetnox.cooking.data.remote.AppStartupManager
import com.aetnox.cooking.data.repository.RecipeRepository
import com.aetnox.cooking.ui.screen.CookViewTab
import com.aetnox.cooking.ui.component.AnnouncementDialog
import com.aetnox.cooking.ui.component.ForcedUpdateDialog
import com.aetnox.cooking.ui.component.MaintenanceDialog
import com.aetnox.cooking.ui.component.NotificationHistorySheet
import com.aetnox.cooking.ui.component.SoftUpdateDialog
import com.aetnox.cooking.ui.screen.BackupScreen
import com.aetnox.cooking.ui.screen.CookModeScreen
import com.aetnox.cooking.ui.screen.RecipeEditScreen
import com.aetnox.cooking.ui.screen.RecipeListScreen
import com.aetnox.cooking.ui.util.AppLogger
import com.aetnox.cooking.ui.viewmodel.BackupViewModel
import com.aetnox.cooking.ui.viewmodel.CookModeViewModel
import com.aetnox.cooking.ui.viewmodel.RecipeEditViewModel
import com.aetnox.cooking.ui.viewmodel.RecipeListViewModel

object CookingRoutes {
    const val RECIPE_LIST = "recipe_list"
    const val RECIPE_EDIT = "recipe_edit"
    const val COOK_MODE = "cook_mode"
    const val BACKUP = "backup"
    const val CLOUD_HUB = "cloud_hub"
    const val AUTHOR_PROFILE = "author_profile/{slug}"
    const val FAVORITE_AUTHORS = "favorite_authors"
    const val COLLECTION_DETAIL = "collection_detail/{collectionId}?accessCode={accessCode}"
}

@OptIn(ExperimentalSharedTransitionApi::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CookingNavHost(
    navController: NavHostController = rememberNavController(),
    initialRecipeId: Long? = null,
    initialStepIndex: Int? = null,
    onNavigatedToDeepLink: () -> Unit = {},
    pendingCloudDeepLink: com.aetnox.cooking.domain.util.CookinDeepLink? = null,
    onConsumedCloudDeepLink: () -> Unit = {}
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val recipeTransitionSource = androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf<com.aetnox.cooking.data.relation.RecipeWithDetails?>(null)
    }
    val repository = androidx.compose.runtime.remember(appContext) {
        val database = AppDatabase.getInstance(appContext)
        val backendRepo = com.aetnox.cooking.data.remote.BackendRepository(appContext)
        RecipeRepository(
            recipeDao = database.recipeDao(),
            favoriteAuthorDao = database.favoriteAuthorDao(),
            localCollectionDao = database.localCollectionDao(),
            syncTombstoneDao = database.syncTombstoneDao(),
            backendRepo = backendRepo,
            translatedRecipeCacheDao = database.translatedRecipeCacheDao()
        )
    }

    // Пружинная физика Material 3 Expressive для всех переходов между экранами
    val motionScheme = androidx.compose.material3.MaterialTheme.motionScheme

    LaunchedEffect(Unit) {
        AppStartupManager.checkAppLaunch(appContext)
    }

    var deepLinkPreviewRecipeId by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf<String?>(null)
    }

    LaunchedEffect(initialRecipeId, initialStepIndex) {
        if (initialRecipeId != null && initialRecipeId > 0) {
            val stepParam = initialStepIndex ?: 0
            AppLogger.d("NAV", "Handling DeepLink intent to recipeId=$initialRecipeId, step=$stepParam")
            navController.navigate("${CookingRoutes.COOK_MODE}/$initialRecipeId?stepIndex=$stepParam&initialTab=STEP_BY_STEP")
            onNavigatedToDeepLink()
        }
    }

    LaunchedEffect(pendingCloudDeepLink) {
        val dl = pendingCloudDeepLink ?: return@LaunchedEffect
        when (dl) {
            is com.aetnox.cooking.domain.util.CookinDeepLink.CloudRecipe -> {
                deepLinkPreviewRecipeId = dl.idOrCode
            }
            is com.aetnox.cooking.domain.util.CookinDeepLink.CloudCollection -> {
                val colArg = android.net.Uri.encode(dl.idOrCode)
                val codeArg = android.net.Uri.encode(dl.accessCode ?: "")
                navController.navigate("collection_detail/$colArg?accessCode=$codeArg")
            }
            is com.aetnox.cooking.domain.util.CookinDeepLink.AuthorProfile -> {
                navController.navigate("author_profile/${android.net.Uri.encode(dl.slug)}")
            }
        }
        onConsumedCloudDeepLink()
    }

    // Диалоги статуса запуска изолированы в отдельный Composable: обновления startupState
    // (isChecking/isSessionReady/флаги) на старте НЕ рекомпозируют NavHost и список рецептов.
    StartupStatusDialogs(context = appContext)

    SharedTransitionLayout {
        val cookinSharedTransitionScope = this

        // Сигнал скрытия хрома и скрима — из СОСТОЯНИЯ НАВИГАЦИИ, а не из клик-флага:
        // меняется синхронно с navigate/pop, не зависит от AnimatedContent,
        // EnterExitState и lifecycle-сбросов. Лямбда создаётся ОДИН РАЗ (remember по
        // стабильному State-объекту) и захватывает State, не вычисленный Boolean:
        // у LocalCookinFlightHidden тогда НИКОГДА не меняется инстанс значения, и
        // сталые композиции (внутри AnimatedContent при полёте) НЕ рекомпозируют
        // середину перехода — пересборка modifier-цепочек хрома (detach/attach
        // promoted-узлов overlay) посреди полёта = призрачные дублh слоёв на девайсе.
        val currentEntryState = navController.currentBackStackEntryAsState()
        val cookinFlightHidden = androidx.compose.runtime.remember(currentEntryState) {
            { currentEntryState.value?.destination?.route != CookingRoutes.RECIPE_LIST }
        }
        LaunchedEffect(currentEntryState) {
            androidx.compose.runtime.snapshotFlow {
                currentEntryState.value?.destination?.route == CookingRoutes.RECIPE_LIST
            }.collect { isTop ->
                AppLogger.d("CookinFlight", "listIsTop=$isTop")
            }
        }
        LaunchedEffect(currentEntryState) {
            androidx.compose.runtime.snapshotFlow {
                currentEntryState.value?.destination?.route
            }.collect { route ->
                if (!route.isNullOrBlank()) {
                    val cleanScreen = route.substringBefore("/").substringBefore("?")
                    com.aetnox.cooking.domain.analytics.AnalyticsManager.trackScreen(cleanScreen)
                }
            }
        }

        NavHost(
            navController = navController,
            startDestination = CookingRoutes.RECIPE_LIST,
            enterTransition = {
                slideIntoContainer(
                    AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = com.aetnox.cooking.ui.theme.CookinNavMotion.navigationSpatial(),
                    initialOffset = { it / 10 }
                ) + fadeIn(animationSpec = motionScheme.defaultEffectsSpec())
            },
            exitTransition = { fadeOut(animationSpec = motionScheme.fastEffectsSpec()) },
            popEnterTransition = { fadeIn(animationSpec = motionScheme.defaultEffectsSpec()) },
            popExitTransition = {
                slideOutOfContainer(
                    AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = com.aetnox.cooking.ui.theme.CookinNavMotion.navigationSpatial(),
                    targetOffset = { it / 10 }
                ) + fadeOut(animationSpec = motionScheme.fastEffectsSpec())
            }
        ) {
            composable(
                CookingRoutes.RECIPE_LIST,
                exitTransition = {
                    if (targetState.destination.route?.startsWith(CookingRoutes.COOK_MODE) == true &&
                        recipeTransitionSource.value?.recipe?.id == targetState.arguments?.getLong("recipeId"))
                        androidx.compose.animation.ExitTransition.None
                    else fadeOut(animationSpec = motionScheme.fastEffectsSpec())
                },
                popEnterTransition = {
                    if (initialState.destination.route?.startsWith(CookingRoutes.COOK_MODE) == true &&
                        recipeTransitionSource.value?.recipe?.id == initialState.arguments?.getLong("recipeId"))
                        androidx.compose.animation.EnterTransition.None
                    else fadeIn(animationSpec = motionScheme.defaultEffectsSpec())
                }
            ) {
                val viewModel: RecipeListViewModel = viewModel(
                    factory = RecipeListViewModel.Factory(repository)
                )
                CompositionLocalProvider(
                    com.aetnox.cooking.ui.theme.LocalCookinSharedTransitionScope provides cookinSharedTransitionScope,
                    com.aetnox.cooking.ui.theme.LocalCookinAnimatedVisibilityScope provides this,
                    com.aetnox.cooking.ui.theme.LocalCookinFlightHidden provides cookinFlightHidden
                ) {
                    RecipeListScreen(
                        viewModel = viewModel,
                        repository = repository,
                        onRecipeTransitionSource = { recipeTransitionSource.value = it },
                        onNavigateToEdit = { recipeId ->
                            if (recipeId != null && recipeId > 0) {
                                AppLogger.d("NAV", "Navigating to Edit Screen for recipeId=$recipeId")
                                navController.navigateWithMotion("${CookingRoutes.RECIPE_EDIT}?recipeId=$recipeId")
                            } else {
                                AppLogger.d("NAV", "Navigating to New Recipe Creation Screen")
                                navController.navigateWithMotion(CookingRoutes.RECIPE_EDIT)
                            }
                        },
                        onNavigateToCookMode = { recipeId, initialTab, title ->
                            AppLogger.d("NAV", "Navigating to CookModeScreen for recipeId=$recipeId, initialTab=$initialTab")
                            val titleArg = title?.takeIf { it.isNotBlank() }?.let { "&title=${android.net.Uri.encode(it)}" } ?: ""
                            navController.navigateWithMotion("${CookingRoutes.COOK_MODE}/$recipeId?initialTab=$initialTab$titleArg")
                        },
                        onNavigateToBackup = {
                            AppLogger.d("NAV", "Navigating to Backup & Settings Screen")
                            navController.navigateWithMotion(CookingRoutes.BACKUP)
                        },
                        onNavigateToCloudHub = {
                            AppLogger.d("NAV", "Navigating to Cloud Hub Screen")
                            navController.navigateWithMotion(CookingRoutes.CLOUD_HUB)
                        },
                        onQuickDraftClick = {
                            AppLogger.d("NAV", "Navigating to Quick Draft Creation")
                            navController.navigateWithMotion("${CookingRoutes.RECIPE_EDIT}?draft=true")
                        },
                        onImportClipboardClick = {
                            AppLogger.d("NAV", "Navigating to Recipe Import from Clipboard")
                            navController.navigateWithMotion(CookingRoutes.RECIPE_EDIT)
                        },
                        onNavigateToAuthor = { slug ->
                            AppLogger.d("NAV", "Navigating to Author Profile: $slug")
                            navController.navigateWithMotion("author_profile/$slug")
                        },
                        onNavigateToFavoriteAuthors = {
                            navController.navigateWithMotion(CookingRoutes.FAVORITE_AUTHORS)
                        },
                        onNavigateToCollection = { colId, accessCode ->
                            navController.navigateWithMotion("collection_detail/$colId?accessCode=${accessCode ?: ""}")
                        }
                    )
                }
            }

            composable(
                route = "${CookingRoutes.RECIPE_EDIT}?recipeId={recipeId}&draft={draft}",
                arguments = listOf(
                    navArgument("recipeId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                    navArgument("draft") {
                        type = NavType.BoolType
                        defaultValue = false
                    }
                ),
                enterTransition = {
                    androidx.compose.animation.slideInVertically(com.aetnox.cooking.ui.theme.CookinNavMotion.navigationSpatial()) { it / 12 } +
                        fadeIn(animationSpec = motionScheme.defaultEffectsSpec())
                },
                exitTransition = { fadeOut(animationSpec = motionScheme.fastEffectsSpec()) },
                popEnterTransition = { fadeIn(animationSpec = motionScheme.defaultEffectsSpec()) },
                popExitTransition = {
                    androidx.compose.animation.slideOutVertically(com.aetnox.cooking.ui.theme.CookinNavMotion.navigationSpatial()) { it / 12 } +
                        fadeOut(animationSpec = motionScheme.fastEffectsSpec())
                }
            ) { backStackEntry ->
                val recipeId = backStackEntry.arguments?.getLong("recipeId") ?: -1L
                val isDraft = backStackEntry.arguments?.getBoolean("draft") ?: false

                val editId = if (recipeId > 0) recipeId else null
                val viewModel: RecipeEditViewModel = viewModel(
                    factory = RecipeEditViewModel.Factory(repository, editId)
                )

                if (isDraft && editId == null) {
                    viewModel.setQuickDraftMode(true)
                }

                CompositionLocalProvider(
                    com.aetnox.cooking.ui.theme.LocalCookinSharedTransitionScope provides cookinSharedTransitionScope,
                    com.aetnox.cooking.ui.theme.LocalCookinAnimatedVisibilityScope provides this
                ) {
                    RecipeEditScreen(
                        viewModel = viewModel,
                        onNavigateBack = {
                            AppLogger.d("NAV", "Popping back stack from RecipeEditScreen")
                            navController.popWithMotion()
                        },
                        onRecipeSaved = { savedId ->
                            AppLogger.d("NAV", "Recipe saved successfully (id=$savedId), popping back stack")
                            navController.popBackStack()
                        }
                    )
                }
            }

            composable(
                route = "${CookingRoutes.COOK_MODE}/{recipeId}?stepIndex={stepIndex}&initialTab={initialTab}&title={title}",
                arguments = listOf(
                    navArgument("recipeId") { type = NavType.LongType },
                    navArgument("stepIndex") {
                        type = NavType.IntType
                        defaultValue = -1
                    },
                    navArgument("initialTab") {
                        type = NavType.StringType
                        defaultValue = "STEP_BY_STEP"
                    },
                    navArgument("title") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                ),
                // Shared bounds owns visibility when a local card is the source. A parent
                // fade multiplies its alpha and exposes the list through the moving surface.
                enterTransition = {
                    if (initialState.destination.route == CookingRoutes.RECIPE_LIST &&
                        recipeTransitionSource.value?.recipe?.id == targetState.arguments?.getLong("recipeId"))
                        androidx.compose.animation.EnterTransition.None
                    else scaleIn(
                        initialScale = 0.96f,
                        animationSpec = com.aetnox.cooking.ui.theme.CookinNavMotion.navigationSpatial()
                    ) + fadeIn(animationSpec = motionScheme.defaultEffectsSpec())
                },
                exitTransition = { fadeOut(animationSpec = motionScheme.fastEffectsSpec()) },
                popEnterTransition = { fadeIn(animationSpec = motionScheme.defaultEffectsSpec()) },
                popExitTransition = {
                    if (targetState.destination.route == CookingRoutes.RECIPE_LIST &&
                        recipeTransitionSource.value?.recipe?.id == initialState.arguments?.getLong("recipeId"))
                        androidx.compose.animation.ExitTransition.None
                    else scaleOut(
                        targetScale = 0.96f,
                        animationSpec = com.aetnox.cooking.ui.theme.CookinNavMotion.navigationSpatial()
                    ) + fadeOut(animationSpec = motionScheme.fastEffectsSpec())
                }
            ) { backStackEntry ->
                val recipeId = backStackEntry.arguments?.getLong("recipeId") ?: 0L
                val stepIndexParam = backStackEntry.arguments?.getInt("stepIndex") ?: -1
                val initialTabParam = backStackEntry.arguments?.getString("initialTab") ?: "STEP_BY_STEP"
                val titleParam = backStackEntry.arguments?.getString("title")

                val viewModel: CookModeViewModel = viewModel(
                    factory = CookModeViewModel.Factory(
                        repository,
                        recipeId,
                        recipeTransitionSource.value?.takeIf { it.recipe.id == recipeId },
                        context.applicationContext
                    )
                )

                LaunchedEffect(stepIndexParam) {
                    if (stepIndexParam >= 0) {
                        viewModel.setActiveStepIndex(stepIndexParam)
                    }
                }

                CompositionLocalProvider(
                    com.aetnox.cooking.ui.theme.LocalCookinSharedTransitionScope provides cookinSharedTransitionScope,
                    com.aetnox.cooking.ui.theme.LocalCookinAnimatedVisibilityScope provides this
                ) {
                    CookModeScreen(
                        viewModel = viewModel,
                        initialTab = if (initialTabParam == "OVERVIEW") CookViewTab.OVERVIEW else CookViewTab.STEP_BY_STEP,
                        recipeId = recipeId,
                        initialTitle = titleParam?.takeIf { it.isNotBlank() }
                            ?: recipeTransitionSource.value?.takeIf { it.recipe.id == recipeId }?.recipe?.title,
                        onNavigateBack = {
                            AppLogger.d("NAV", "Popping back stack from CookModeScreen")
                            navController.popWithMotion(backStackEntry)
                        },
                        onNavigateToEdit = { editId ->
                            AppLogger.d("NAV", "Navigating to Edit Screen from CookModeScreen for recipeId=$editId")
                            navController.navigateWithMotion("${CookingRoutes.RECIPE_EDIT}?recipeId=$editId")
                        }
                    )
                }
            }

            composable(CookingRoutes.BACKUP) {
                val viewModel: BackupViewModel = viewModel(
                    factory = BackupViewModel.Factory(repository)
                )
                BackupScreen(
                    viewModel = viewModel,
                    onNavigateBack = {
                        AppLogger.d("NAV", "Popping back stack from BackupScreen")
                        navController.popWithMotion()
                    }
                )
            }

            composable(CookingRoutes.CLOUD_HUB) {
                val viewModel: BackupViewModel = viewModel(
                    factory = BackupViewModel.Factory(repository)
                )
                CompositionLocalProvider(
                    com.aetnox.cooking.ui.theme.LocalCookinSharedTransitionScope provides cookinSharedTransitionScope,
                    com.aetnox.cooking.ui.theme.LocalCookinAnimatedVisibilityScope provides this
                ) {
                    com.aetnox.cooking.ui.screen.CloudHubScreen(
                        onNavigateBack = {
                            AppLogger.d("NAV", "Popping back stack from CloudHubScreen")
                            navController.popWithMotion()
                        },
                        context = context,
                        backupViewModel = viewModel,
                        repository = repository,
                        onNavigateToAuthor = { slug ->
                            AppLogger.d("NAV", "Navigating to Author Profile: $slug")
                            navController.navigateWithMotion("author_profile/$slug")
                        },
                        onNavigateToCollection = { colId, accessCode ->
                            AppLogger.d("NAV", "Navigating to Collection Detail: $colId")
                            navController.navigateWithMotion("collection_detail/$colId?accessCode=${accessCode ?: ""}")
                        },
                        onNavigateToRecipe = { recipeId ->
                            AppLogger.d("NAV", "Navigating to Recipe Overview: $recipeId")
                            recipeTransitionSource.value = null
                            navController.navigateWithMotion("${CookingRoutes.COOK_MODE}/$recipeId?initialTab=OVERVIEW")
                        },
                        onNavigateToFavoriteAuthors = {
                            AppLogger.d("NAV", "Navigating to Favorite Authors Screen")
                            navController.navigateWithMotion(CookingRoutes.FAVORITE_AUTHORS)
                        }
                    )
                }
            }

            composable(
                route = CookingRoutes.AUTHOR_PROFILE,
                arguments = listOf(navArgument("slug") { type = NavType.StringType })
            ) { backStackEntry ->
                val slug = backStackEntry.arguments?.getString("slug") ?: ""
                CompositionLocalProvider(
                    com.aetnox.cooking.ui.theme.LocalCookinSharedTransitionScope provides cookinSharedTransitionScope,
                    com.aetnox.cooking.ui.theme.LocalCookinAnimatedVisibilityScope provides this
                ) {
                    com.aetnox.cooking.ui.screen.AuthorProfileScreen(
                        authorSlug = slug,
                        repository = repository,
                        onBack = { navController.popWithMotion(backStackEntry) },
                        onNavigateToRecipe = { recipeIdOrRoute: String ->
                            val targetRoute = if (recipeIdOrRoute.startsWith("cook_mode/")) recipeIdOrRoute else "cook_mode/$recipeIdOrRoute?initialTab=OVERVIEW"
                            AppLogger.d("NAV", "AuthorProfile -> Recipe $targetRoute")
                            recipeTransitionSource.value = null
                            navController.navigateWithMotion(targetRoute)
                        },
                        onNavigateToCollection = { colId ->
                            navController.navigateWithMotion("collection_detail/$colId")
                        }
                    )
                }
            }

            composable(CookingRoutes.FAVORITE_AUTHORS) { backStackEntry ->
                com.aetnox.cooking.ui.screen.FavoriteAuthorsScreen(
                    repository = repository,
                    onBack = { navController.popWithMotion(backStackEntry) },
                    onNavigateToAuthor = { slug ->
                        navController.navigateWithMotion("author_profile/$slug")
                    }
                )
            }

            composable(
                route = CookingRoutes.COLLECTION_DETAIL,
                arguments = listOf(
                    navArgument("collectionId") { type = NavType.StringType },
                    navArgument("accessCode") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { backStackEntry ->
                val colId = backStackEntry.arguments?.getString("collectionId") ?: ""
                val accessCode = backStackEntry.arguments?.getString("accessCode")
                CompositionLocalProvider(
                    com.aetnox.cooking.ui.theme.LocalCookinSharedTransitionScope provides cookinSharedTransitionScope,
                    com.aetnox.cooking.ui.theme.LocalCookinAnimatedVisibilityScope provides this
                ) {
                    com.aetnox.cooking.ui.screen.CollectionDetailScreen(
                        collectionId = colId,
                        accessCode = accessCode,
                        repository = repository,
                        onBack = { navController.popWithMotion(backStackEntry) },
                        onNavigateToRecipe = { recipeId ->
                            AppLogger.d("NAV", "CollectionDetail -> Recipe $recipeId")
                            val longId = recipeId.toLongOrNull()
                            if (longId != null && longId > 0) {
                                recipeTransitionSource.value = null
                                navController.navigateWithMotion("${CookingRoutes.COOK_MODE}/$longId?initialTab=OVERVIEW")
                            } else {
                                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
                                    runCatching {
                                        val r = repository.getRecipeByAnyId(recipeId)
                                        if (r != null) {
                                            recipeTransitionSource.value = null
                                            navController.navigateWithMotion("${CookingRoutes.COOK_MODE}/${r.recipe.id}?initialTab=OVERVIEW")
                                        }
                                    }.onFailure { e ->
                                        AppLogger.w("NAV", "CollectionDetail -> Recipe lookup failed for $recipeId", e)
                                    }
                                }
                            }
                        }
                    )
                }
            }
        }


        if (deepLinkPreviewRecipeId != null) {
            com.aetnox.cooking.ui.component.CloudRecipePreviewDialog(
                recipeId = deepLinkPreviewRecipeId!!,
                repository = repository,
                onDismiss = { deepLinkPreviewRecipeId = null },
                onOpenLocalRecipe = { localId ->
                    deepLinkPreviewRecipeId = null
                    recipeTransitionSource.value = null
                    navController.navigate("${CookingRoutes.COOK_MODE}/$localId?initialTab=OVERVIEW")
                },
                onNavigateToAuthor = { slug ->
                    deepLinkPreviewRecipeId = null
                    navController.navigate("author_profile/${android.net.Uri.encode(slug)}")
                }
            )
        }

        AnalyticsConsentHost(context = appContext)
    }
}

@Composable
private fun AnalyticsConsentHost(context: android.content.Context) {
    val session by com.aetnox.cooking.data.remote.SessionManager.getSessionFlow(context)
        .collectAsState(initial = com.aetnox.cooking.data.remote.UserSessionData())
    val startupState by AppStartupManager.startupState.collectAsState()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var isSaving by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

    val showTelemetryNudge by com.aetnox.cooking.domain.analytics.AnalyticsManager.showTelemetryNudge.collectAsState()

    val shouldShow = startupState.isSessionReady &&
        !startupState.isUpdateRequired &&
        !startupState.showMaintenanceDialog &&
        !session.sessionToken.isNullOrBlank() &&
        session.isGoogleAccount &&
        session.accountId.isNotBlank() &&
        !session.hasExplicitAnalyticsChoice

    if (shouldShow) {
        com.aetnox.cooking.ui.component.AnalyticsConsentDialog(
            initialLevel = com.aetnox.cooking.domain.analytics.AnalyticsLevel.NONE,
            isSaving = isSaving,
            onConfirm = { chosenLevel ->
                if (isSaving) return@AnalyticsConsentDialog
                isSaving = true
                scope.launch {
                    com.aetnox.cooking.data.remote.BackendRepository(context.applicationContext)
                        .updateAnalyticsPreferences(chosenLevel, hasExplicitChoice = true)
                    com.aetnox.cooking.domain.analytics.AnalyticsManager.dismissTelemetryNudge(context)
                    isSaving = false
                }
            }
        )
    } else if (showTelemetryNudge &&
        session.analyticsLevel == com.aetnox.cooking.domain.analytics.AnalyticsLevel.NONE &&
        !startupState.isUpdateRequired &&
        !startupState.showMaintenanceDialog
    ) {
        com.aetnox.cooking.ui.component.TelemetryNudgeDialog(
            isSaving = isSaving,
            onSelectLevel = { chosenLevel ->
                if (isSaving) return@TelemetryNudgeDialog
                isSaving = true
                scope.launch {
                    if (!session.sessionToken.isNullOrBlank()) {
                        com.aetnox.cooking.data.remote.BackendRepository(context.applicationContext)
                            .updateAnalyticsPreferences(chosenLevel, hasExplicitChoice = true)
                    } else {
                        com.aetnox.cooking.data.remote.SessionManager.saveAnalyticsPreferences(
                            context = context,
                            level = chosenLevel,
                            hasExplicitChoice = true,
                            syncedWithServer = false
                        )
                        com.aetnox.cooking.domain.analytics.AnalyticsManager.onProfileInitialized(
                            context = context,
                            level = chosenLevel,
                            accountId = null
                        )
                    }
                    com.aetnox.cooking.domain.analytics.AnalyticsManager.dismissTelemetryNudge(context)
                    isSaving = false
                }
            },
            onDismiss = {
                com.aetnox.cooking.domain.analytics.AnalyticsManager.dismissTelemetryNudge(context)
            }
        )
    }
}

@Composable
private fun StartupStatusDialogs(context: android.content.Context) {
    val startupState by AppStartupManager.startupState.collectAsState()
    val downModules = AppStartupManager.downModules()
    var showMessagesSheet by androidx.compose.runtime.saveable.rememberSaveable {
        androidx.compose.runtime.mutableStateOf(false)
    }

    if (showMessagesSheet) {
        NotificationHistorySheet(
            onDismissRequest = { showMessagesSheet = false }
        )
    }

    if (startupState.isUpdateRequired) {
        ForcedUpdateDialog(
            updateUrl = startupState.updateUrl,
            minVersionCode = startupState.minVersionCode
        )
    } else if (startupState.showMaintenanceDialog && (startupState.isMaintenance || downModules.isNotEmpty())) {
        val defaultMsg = com.aetnox.cooking.ui.util.AppLocaleManager.tr(
            "На сервере идут плановые технические работы. Пожалуйста, попробуйте позже.",
            "Scheduled maintenance is in progress on the server. Please try again later."
        )
        val downNames = downModules
            .joinToString(", ") { AppStartupManager.moduleTitle(it) }
        val maintenanceText = if (startupState.isMaintenance) {
            startupState.maintenanceMessage.ifBlank { defaultMsg }
        } else {
            (startupState.maintenanceMessage.takeIf { it.isNotBlank() }?.plus(" ") ?: "") +
                com.aetnox.cooking.ui.util.AppLocaleManager.tr(
                    "Временно недоступны разделы: ",
                    "Sections temporarily unavailable: "
                ) + downNames
        }
        MaintenanceDialog(
            message = maintenanceText,
            onDismiss = { AppStartupManager.dismissMaintenance() },
            onOpenMessages = {
                AppStartupManager.dismissMaintenance()
                showMessagesSheet = true
            }
        )
    } else if (startupState.showAnnouncementDialog && startupState.activeAnnouncement != null) {
        val ann = startupState.activeAnnouncement!!
        AnnouncementDialog(
            announcement = ann,
            onDismiss = { AppStartupManager.dismissAnnouncementDialog(context, markAsRead = true) },
            onOpenMessages = {
                AppStartupManager.dismissAnnouncementDialog(context, markAsRead = true)
                showMessagesSheet = true
            }
        )
    } else if (startupState.isSoftUpdateAvailable) {
        SoftUpdateDialog(
            updateUrl = startupState.updateUrl,
            latestVersionCode = startupState.latestVersionCode,
            onDismiss = { AppStartupManager.dismissSoftUpdate() }
        )
    }

    if (startupState.isServerUnavailable && !startupState.isMaintenance && downModules.isEmpty()) {
        com.aetnox.cooking.ui.theme.AlertDialog(
            onDismissRequest = { AppStartupManager.dismissServerUnavailable() },
            title = {
                androidx.compose.material3.Text(
                    text = com.aetnox.cooking.ui.util.AppLocaleManager.tr("Сервер недоступен", "Server Unavailable"),
                    style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                )
            },
            text = {
                androidx.compose.material3.Text(
                    text = com.aetnox.cooking.ui.util.AppLocaleManager.tr(
                        "Подключение к интернету есть, но сервер Cookin временно не отвечает. Локальные рецепты и готовка работают в штатном режиме.",
                        "Internet is available, but the Cookin server is temporarily unreachable. Local recipes and cooking remain fully functional."
                    ),
                    style = androidx.compose.material3.MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                com.aetnox.cooking.ui.theme.TextButton(onClick = { AppStartupManager.dismissServerUnavailable() }) {
                    androidx.compose.material3.Text(com.aetnox.cooking.ui.util.AppLocaleManager.tr("Понятно", "Got it"))
                }
            }
        )
    }

    if (startupState.accountNotFound) {
        val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
        com.aetnox.cooking.ui.theme.AlertDialog(
            onDismissRequest = { AppStartupManager.dismissAccountNotFound() },
            title = {
                androidx.compose.material3.Text(
                    text = com.aetnox.cooking.ui.util.AppLocaleManager.tr("Аккаунт не найден", "Account Not Found"),
                    style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                )
            },
            text = {
                androidx.compose.material3.Text(
                    text = com.aetnox.cooking.ui.util.AppLocaleManager.tr(
                        "Сервер сообщил, что текущий аккаунт не существует или был удален. Локальная сессия будет сброшена — войдите заново через Google-аккаунт в настройках.",
                        "The server reported that your account does not exist or was deleted. The local session will be cleared — sign in again with your Google account in Settings."
                    ),
                    style = androidx.compose.material3.MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                com.aetnox.cooking.ui.theme.Button(
                    onClick = {
                        coroutineScope.launch {
                            AppStartupManager.resetDeletedAccount(context)
                        }
                    }
                ) {
                    androidx.compose.material3.Text(com.aetnox.cooking.ui.util.AppLocaleManager.tr("Понятно", "Got it"))
                }
            },
            dismissButton = {
                com.aetnox.cooking.ui.theme.TextButton(onClick = { AppStartupManager.dismissAccountNotFound() }) {
                    androidx.compose.material3.Text(com.aetnox.cooking.ui.util.AppLocaleManager.tr("Позже", "Later"))
                }
            }
        )
    }
}

