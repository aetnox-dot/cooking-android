package com.aetnox.cooking.ui.screen

import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle

import com.aetnox.cooking.ui.viewmodel.BackupViewModel
import com.aetnox.cooking.ui.component.CloudSectionDialog
import com.aetnox.cooking.ui.component.CulinaryConverterSheet
import com.aetnox.cooking.ui.component.NotificationBellButton
import com.aetnox.cooking.ui.component.NotificationHistorySheet
import com.aetnox.cooking.ui.component.ServerStatusBanner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Add
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.platform.testTag
import com.aetnox.cooking.ui.util.ViewModeManager

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.aetnox.cooking.ui.util.AppLocaleManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.outlined.Print
import com.aetnox.cooking.ui.util.RecipePrintHelper
import com.aetnox.cooking.ui.theme.LocalCookinWindowLayout
import com.aetnox.cooking.ui.theme.NdTokens
import com.aetnox.cooking.ui.theme.isNothingTheme
import com.aetnox.cooking.ui.theme.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import com.aetnox.cooking.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import com.aetnox.cooking.ui.theme.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import com.aetnox.cooking.ui.theme.FilledTonalButton
import com.aetnox.cooking.ui.theme.FilterChip
import com.aetnox.cooking.ui.theme.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import com.aetnox.cooking.ui.theme.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.aetnox.cooking.ui.theme.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import com.aetnox.cooking.ui.theme.SmallFloatingActionButton
import androidx.compose.material3.Surface
import com.aetnox.cooking.ui.theme.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import com.aetnox.cooking.ui.theme.TextButton
import androidx.compose.ui.text.style.TextDecoration
import com.aetnox.cooking.ui.util.CartManager
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.aetnox.cooking.ui.component.AiGenerationProgressBox
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.aetnox.cooking.data.entity.RecipeEntity
import com.aetnox.cooking.data.relation.RecipeWithDetails
import com.aetnox.cooking.data.remote.model.RecipeMeta
import com.aetnox.cooking.domain.converter.UnitConverter
import com.aetnox.cooking.domain.exporter.RecipeExporter
import com.aetnox.cooking.domain.exporter.ShoppingListExporter
import com.aetnox.cooking.domain.net.ExperimentalSettingsManager
import com.aetnox.cooking.domain.parser.ParsedRecipe
import com.aetnox.cooking.domain.parser.RecipeImportParser
import com.aetnox.cooking.ui.component.ActiveCookingTicker
import com.aetnox.cooking.ui.component.AdaptiveBottomNav
import com.aetnox.cooking.ui.component.CookingAppLogo
import com.aetnox.cooking.ui.theme.isNothingTheme
import com.aetnox.cooking.ui.component.OnboardingDialog
import com.aetnox.cooking.ui.theme.CookinLoadingIndicator
import com.aetnox.cooking.ui.theme.CookinCenteredScreenBox
import com.aetnox.cooking.ui.theme.cookinAnimateItem
import com.aetnox.cooking.ui.theme.LocalCookinFlightHidden
import com.aetnox.cooking.ui.theme.cookinSharedOverlay
import com.aetnox.cooking.ui.theme.expressivePress
import com.aetnox.cooking.ui.theme.sharedRecipeCard
import com.aetnox.cooking.ui.theme.recipeChromeMotion
import com.aetnox.cooking.ui.component.RecipeStatusChip
import com.aetnox.cooking.ui.component.SpotlightTargetKey
import com.aetnox.cooking.ui.component.SpotlightWalkthrough
import com.aetnox.cooking.ui.component.TimeAndCountBadge
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import com.aetnox.cooking.ui.util.FormatUtils
import com.aetnox.cooking.ui.util.MediaViewerUtils
import com.aetnox.cooking.ui.util.OnboardingManager
import com.aetnox.cooking.ui.viewmodel.CloudCategory
import com.aetnox.cooking.ui.viewmodel.MainTab
import com.aetnox.cooking.ui.viewmodel.RecipeItemUiModel
import com.aetnox.cooking.ui.viewmodel.RecipeListUiState
import com.aetnox.cooking.ui.viewmodel.RecipeListViewModel
import com.aetnox.cooking.ui.viewmodel.SortMode
import androidx.compose.animation.core.animate
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import kotlin.math.roundToInt
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.itemsIndexed
import com.aetnox.cooking.ui.theme.cookinTogglePop
import com.aetnox.cooking.ui.theme.cookinStaggeredEntrance

enum class MainBottomTab { COOKBOOK, AI_SEARCH, SHOPPING_LIST, SETTINGS }
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RecipeListScreen(
    viewModel: RecipeListViewModel,
    repository: com.aetnox.cooking.data.repository.RecipeRepository = com.aetnox.cooking.data.repository.RecipeRepository(
        com.aetnox.cooking.data.database.AppDatabase.getInstance(LocalContext.current).recipeDao(),
        com.aetnox.cooking.data.database.AppDatabase.getInstance(LocalContext.current).favoriteAuthorDao(),
        com.aetnox.cooking.data.database.AppDatabase.getInstance(LocalContext.current).localCollectionDao(),
        com.aetnox.cooking.data.database.AppDatabase.getInstance(LocalContext.current).syncTombstoneDao(),
        com.aetnox.cooking.data.remote.BackendRepository(LocalContext.current)
    ),
    onNavigateToEdit: (Long?) -> Unit,
    onNavigateToCookMode: (Long, String, String?) -> Unit,
    onNavigateToBackup: () -> Unit,
    onQuickDraftClick: () -> Unit,
    onImportClipboardClick: () -> Unit,
    onNavigateToAuthor: (String) -> Unit = {},
    onNavigateToFavoriteAuthors: () -> Unit = {},
    onNavigateToCollection: (String, String?) -> Unit = { _, _ -> },
    onNavigateToCloudHub: () -> Unit = {},
    onRecipeTransitionSource: (RecipeWithDetails?) -> Unit = {}
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { androidx.compose.material3.SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Сигнал скрытия хрома/скрима приходит с уровня навигации (CookingNavHost через
    // LocalCookinFlightHidden): currentBackStackEntry меняется синхронно при
    // navigate/pop и не зависит ни от EnterExitState, ни от сталых композиций
    // AnimatedContent, ни от ON_RESUME.
    val flightHidden = LocalCookinFlightHidden.current

    var activeBottomTab by rememberSaveable { mutableStateOf(MainBottomTab.COOKBOOK) }
    var settingsReturnTab by rememberSaveable { mutableStateOf(MainBottomTab.COOKBOOK) }
    val tabStateHolder = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    BackHandler(enabled = activeBottomTab != MainBottomTab.COOKBOOK) {
        activeBottomTab = if (activeBottomTab == MainBottomTab.SETTINGS) settingsReturnTab else MainBottomTab.COOKBOOK
    }
    var showCloudDialog by rememberSaveable { mutableStateOf(false) }
    var showConverterSheet by rememberSaveable { mutableStateOf(false) }
    var showNotificationSheet by rememberSaveable { mutableStateOf(false) }
    var showFilterSection by rememberSaveable { mutableStateOf(false) }
    var showChefFormatDialog by rememberSaveable { mutableStateOf(false) }
    var showCreateCollectionDialog by rememberSaveable { mutableStateOf(false) }

    var localSearchQuery by rememberSaveable { mutableStateOf(uiState.searchQuery) }
    LaunchedEffect(uiState.searchQuery) {
        if (localSearchQuery != uiState.searchQuery) {
            localSearchQuery = uiState.searchQuery
        }
    }

    var localIngredientQuery by rememberSaveable { mutableStateOf(uiState.ingredientQuery) }
    LaunchedEffect(uiState.ingredientQuery) {
        if (localIngredientQuery != uiState.ingredientQuery) {
            localIngredientQuery = uiState.ingredientQuery
        }
    }

    var aiDigitizerText by rememberSaveable { mutableStateOf("") }
    var aiSearchQueryText by rememberSaveable { mutableStateOf("") }
    var isDigitizing by remember { mutableStateOf(false) }
    var recipeToDelete by remember { mutableStateOf<RecipeItemUiModel?>(null) }
    var showShareDialogFor by remember { mutableStateOf<RecipeWithDetails?>(null) }
    var recipeForCollection by remember { mutableStateOf<RecipeWithDetails?>(null) }

    val backupViewModel: BackupViewModel = viewModel(
        factory = BackupViewModel.Factory(repository)
    )
    val currentViewMode by ViewModeManager.currentViewMode

    LaunchedEffect(Unit) {
        launch { CartManager.initAsync(context) }
        viewModel.initSettingsObserver(context)
        viewModel.checkOnboardingOnLaunch(context)
        launch {
            delay(600L)
            viewModel.repository.runLegacyTimerMigration(context)
        }
    }

    LaunchedEffect(uiState.cloudMessage) {
        uiState.cloudMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearCloudMessage()
        }
    }

    if (uiState.isShowingOnboardingDialog) {
        OnboardingDialog(
            onDismissRequest = { viewModel.dismissOnboarding(context) },
            backupViewModel = backupViewModel,
            onOpenSampleRecipe = {
                viewModel.dismissOnboarding(context)
                viewModel.openSampleRecipe { id -> onRecipeTransitionSource(null); onNavigateToCookMode(id, "OVERVIEW", null) }
            }
        )
    }

    if (showCloudDialog) {
        CloudSectionDialog(
            onDismissRequest = { showCloudDialog = false },
            context = context,
            backupViewModel = backupViewModel,
            onDownloadRecipeSuccess = { _ -> },
            repository = repository,
            onNavigateToAuthor = onNavigateToAuthor,
            onNavigateToCollection = onNavigateToCollection,
            onNavigateToFavoriteAuthors = onNavigateToFavoriteAuthors
        )
    }

    if (showConverterSheet) {
        CulinaryConverterSheet(
            onDismissRequest = { showConverterSheet = false }
        )
    }

    if (showNotificationSheet) {
        NotificationHistorySheet(
            onDismissRequest = { showNotificationSheet = false }
        )
    }

    if (showChefFormatDialog) {
        ChefFormatDialog(
            viewModel = viewModel,
            onDismiss = { showChefFormatDialog = false },
            onNavigateToEdit = { savedId ->
                showChefFormatDialog = false
                onNavigateToEdit(savedId)
            }
        )
    }

    if (showShareDialogFor != null) {
        ShareRecipeDialog(
            viewModel = viewModel,
            recipeWithDetails = showShareDialogFor!!,
            onDismiss = { showShareDialogFor = null }
        )
    }

    if (recipeForCollection != null) {
        com.aetnox.cooking.ui.component.AddToCollectionDialog(
            recipeId = recipeForCollection!!.recipe.id,
            recipeTitle = recipeForCollection!!.recipe.title,
            repository = repository,
            onDismiss = { recipeForCollection = null }
        )
    }

    if (showCreateCollectionDialog) {
        CreateCollectionDialog(
            repository = repository,
            onDismiss = { showCreateCollectionDialog = false },
            onCollectionCreated = { colId ->
                showCreateCollectionDialog = false
                onNavigateToCollection(colId, null)
            }
        )
    }

    recipeToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { recipeToDelete = null },
            title = { Text(AppLocaleManager.tr("Удалить рецепт?", "Delete recipe?")) },
            text = {
                Text(
                    AppLocaleManager.tr(
                        "«${target.recipeWithDetails.recipe.title}» будет удалён безвозвратно.",
                        "\"${target.recipeWithDetails.recipe.title}\" will be permanently deleted."
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteRecipe(target.recipeWithDetails.recipe.id)
                        recipeToDelete = null
                        scope.launch { snackbarHostState.showSnackbar(AppLocaleManager.tr("Рецепт удалён", "Recipe deleted")) }
                    }
                ) {
                    Text(AppLocaleManager.tr("Удалить", "Delete"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { recipeToDelete = null }) { Text(AppLocaleManager.tr("Отмена", "Cancel")) }
            }
        )
    }

    // --- Умное сворачивание шапки списка рецептов (EnterAlways на пружинной физике) ---
    var headerCollapseFraction by remember { mutableFloatStateOf(0f) }
    var collapsibleHeightPx by remember { mutableIntStateOf(0) }
    // Текущая полная высота плавающей шапки (замер каждый лэйаут — контент всегда
    // следует за шапкой, протухших замеров и «дыр» под свёрнутой шапкой не бывает).
    var currentHeaderHeightPx by remember { mutableIntStateOf(0) }
    val headerSnapSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

    val headerNestedScrollConnection = remember(flightHidden) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // На время полёта карточки сворачивание заморожено: список уходит под
                // скрим, и прокрутка не должна дёргать шапку в сталой композиции.
                if (flightHidden()) return Offset.Zero
                val limitPx = collapsibleHeightPx.toFloat()
                if (limitPx <= 0f) return Offset.Zero
                val old = headerCollapseFraction
                val new = (old - available.y / limitPx).coerceIn(0f, 1f)
                if (new != old) {
                    headerCollapseFraction = new
                    // Открытые расширенные фильтры скрываются при сворачивании шапки
                    if (new > old && showFilterSection) showFilterSection = false
                    return Offset(0f, (old - new) * limitPx)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (flightHidden()) return Velocity.Zero
                val current = headerCollapseFraction
                if (current > 0f && current < 1f) {
                    val target = when {
                        available.y < -100f -> 1f
                        available.y > 100f -> 0f
                        else -> if (current > 0.5f) 1f else 0f
                    }
                    animate(
                        initialValue = current,
                        targetValue = target,
                        animationSpec = headerSnapSpec
                    ) { value, _ -> headerCollapseFraction = value }
                }
                return Velocity.Zero
            }
        }
    }

    LaunchedEffect(uiState.cookbookSubTab) {
        if (headerCollapseFraction > 0f) {
            animate(
                initialValue = headerCollapseFraction,
                targetValue = 0f,
                animationSpec = headerSnapSpec
            ) { value, _ -> headerCollapseFraction = value }
        }
    }

    val windowLayout = com.aetnox.cooking.ui.theme.LocalCookinWindowLayout.current
    val useNavRail = windowLayout.useNavRail
    val listBottomPadding = if (useNavRail) 24.dp else 112.dp
    val fabBottomPadding = if (useNavRail) 16.dp else 88.dp
    val snackbarBottomPadding = if (useNavRail) 16.dp else 96.dp
    val density = LocalDensity.current
    val recipeGridState = rememberLazyGridState()
    val recipeListState = rememberLazyListState()
    val collectionsGridState = rememberLazyGridState()

    val currentNavLang = AppLocaleManager.currentLanguage.value
    val bottomNavItems = remember(currentNavLang) {
        listOf(
            com.aetnox.cooking.ui.component.NDNavItem(Icons.Default.MenuBook, AppLocaleManager.tr("Книга", "Book"), "nav_cookbook"),
            com.aetnox.cooking.ui.component.NDNavItem(Icons.Default.AutoAwesome, AppLocaleManager.tr("ИИ", "AI"), "nav_ai"),
            com.aetnox.cooking.ui.component.NDNavItem(Icons.Default.ShoppingCart, AppLocaleManager.tr("Корзина", "Cart"), "nav_cart"),
            com.aetnox.cooking.ui.component.NDNavItem(Icons.Default.Settings, AppLocaleManager.tr("Настройки", "Settings"), "nav_settings")
        )
    }

    Row(modifier = Modifier.fillMaxSize()) {
        if (useNavRail) {
            com.aetnox.cooking.ui.component.CookinNavRail(
                items = bottomNavItems,
                selectedIndex = activeBottomTab.ordinal,
                onSelect = { index ->
                    val next = MainBottomTab.entries[index]
                    if (next == MainBottomTab.SETTINGS && activeBottomTab != next) settingsReturnTab = activeBottomTab
                    activeBottomTab = next
                },
                compact = windowLayout.isCompactHeight,
                modifier = Modifier
                    .cookinSharedOverlay(zIndexInOverlay = 2f)
                    .recipeChromeMotion(flightHidden = flightHidden)
            )
        }
    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
    Scaffold(
        snackbarHost = { androidx.compose.material3.SnackbarHost(snackbarHostState, modifier = Modifier.padding(bottom = snackbarBottomPadding)) },
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(28.dp),
                tonalElevation = 3.dp,
                shadowElevation = 6.dp,
                modifier = Modifier.cookinSharedOverlay(zIndexInOverlay = 2f).recipeChromeMotion(fromTop = true, flightHidden = flightHidden).fillMaxWidth().statusBarsPadding().padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                        CookingAppLogo(size = 40.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        if (isNothingTheme) {
                            Text(
                                text = AppLocaleManager.tr("Кулинария", "Cooking").uppercase(),
                                style = TextStyle(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 19.sp, letterSpacing = 2.0.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Text(
                                text = AppLocaleManager.tr("Кулинария", "Cooking"),
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = CircleShape,
                            color = if (isNothingTheme) androidx.compose.ui.graphics.Color(0xFF141414) else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, if (isNothingTheme) androidx.compose.ui.graphics.Color(0xFF262626) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                NotificationBellButton(onClick = { showNotificationSheet = true })
                                com.aetnox.cooking.ui.component.NDSquareIcon(
                                    icon = Icons.Default.Cloud,
                                    contentDescription = AppLocaleManager.tr("Облако", "Cloud"),
                                    onClick = onNavigateToCloudHub,
                                    size = 38.dp,
                                    cornerRadius = 19.dp,
                                    modifier = Modifier.testTag("action_601")
                                )
                                com.aetnox.cooking.ui.component.NDSquareIcon(
                                    icon = Icons.Default.Calculate,
                                    contentDescription = AppLocaleManager.tr("Конвертер", "Converter"),
                                    onClick = { showConverterSheet = true },
                                    size = 38.dp,
                                    cornerRadius = 19.dp
                                )
                            }
                        }
                    }
            }
        },
        floatingActionButton = {
            if (activeBottomTab == MainBottomTab.COOKBOOK) {
                val isCollectionsSubTab = uiState.cookbookSubTab == com.aetnox.cooking.ui.viewmodel.CookbookSubTab.COLLECTIONS
                FloatingActionButton(
                    onClick = {
                        if (isCollectionsSubTab) {
                            showCreateCollectionDialog = true
                        } else {
                            onNavigateToEdit(null)
                        }
                    },
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(bottom = fabBottomPadding).cookinSharedOverlay(zIndexInOverlay = 2f).recipeChromeMotion(flightHidden = flightHidden).testTag("action_106")
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = if (isCollectionsSubTab)
                            AppLocaleManager.tr("Новая подборка", "New Collection")
                        else
                            AppLocaleManager.tr("Новый рецепт", "New Recipe")
                    )
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .clip(androidx.compose.ui.graphics.RectangleShape)
        ) {
            OfflineNoticeBanner()
            ServerStatusBanner(onOpenMessages = { showNotificationSheet = true })

            // Active Cooking Indicator
            ActiveCookingTicker(onNavigateToCookMode = { id, title ->
                onRecipeTransitionSource(null)
                onNavigateToCookMode(id, "STEP_BY_STEP", title)
            })

            com.aetnox.cooking.ui.theme.CookinTabTransition(
                targetTab = activeBottomTab,
                modifier = Modifier.weight(1f),
                vertical = useNavRail
            ) { displayedTab ->
                tabStateHolder.SaveableStateProvider(displayedTab) {
                Column(Modifier.fillMaxSize()) {
            when (displayedTab) {
                MainBottomTab.COOKBOOK -> {
                    val isCollectionsSubTab = uiState.cookbookSubTab == com.aetnox.cooking.ui.viewmodel.CookbookSubTab.COLLECTIONS
                    Box(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp).nestedScroll(headerNestedScrollConnection)) {
                        // Контент едет ВМЕСТЕ со шапкой: верхний отступ = текущая высота плавающей
                        // шапки (уменьшается по мере схлопывания через headerCollapseFraction).
                        // Переключение «Рецепты <-> Подборки» — направленный слайд на пружинных токенах.
                        val subTabSlideSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
                        val subTabFadeSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
                        AnimatedContent(
                            targetState = uiState.cookbookSubTab,
                            transitionSpec = {
(run {
                                if (targetState.ordinal > initialState.ordinal)
                                    (slideInHorizontally(subTabSlideSpec) { it / 8 } + fadeIn(subTabFadeSpec)) togetherWith
                                        (slideOutHorizontally(subTabSlideSpec) { -it / 8 } + fadeOut(subTabFadeSpec))
                                else
                                    (slideInHorizontally(subTabSlideSpec) { -it / 8 } + fadeIn(subTabFadeSpec)) togetherWith
                                        (slideOutHorizontally(subTabSlideSpec) { it / 8 } + fadeOut(subTabFadeSpec))
                            }).using(null)
},
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                // Верхний отступ = видимая высота плавающей шапки, но читается
                                // ОТЛОЖЕННО в фазе layout: перезаписи headerCollapseFraction /
                                // currentHeaderHeightPx на каждом кадре сворачивания не рекомпозируют вкладку.
                                .layout { measurable, constraints ->
                                    val headerPx = (currentHeaderHeightPx * (1f - headerCollapseFraction)).roundToInt().coerceAtLeast(0)
                                    val contentMax = if (constraints.hasBoundedHeight) (constraints.maxHeight - headerPx).coerceAtLeast(0) else constraints.maxHeight
                                    val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = contentMax))
                                    val reportedHeight = if (constraints.hasBoundedHeight) constraints.maxHeight else placeable.height
                                    layout(constraints.maxWidth, reportedHeight) {
                                        placeable.place(0, headerPx)
                                    }
                                },
                            label = "cookbookSubTabContent"
                        ) { subTab ->
                            when (subTab) {
                                com.aetnox.cooking.ui.viewmodel.CookbookSubTab.COLLECTIONS -> Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = AppLocaleManager.tr("Мои подборки (${uiState.localCollections.size})", "My Collections (${uiState.localCollections.size})"),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                if (uiState.localCollections.isEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                            .padding(32.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CollectionsBookmark,
                                            contentDescription = null,
                                            modifier = Modifier.size(48.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(
                                            text = AppLocaleManager.tr("У вас пока нет подборок", "No collections yet"),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Button(
                                            onClick = { showCreateCollectionDialog = true },
                                            shape = CircleShape
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(AppLocaleManager.tr("Создать подборку", "Create Collection"))
                                        }
                                    }
                                } else {
                                    LazyVerticalGrid(
                                        columns = GridCells.Adaptive(minSize = windowLayout.listGridMinSize(340.dp)),
                                        state = collectionsGridState,
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth().weight(1f),
                                        contentPadding = PaddingValues(bottom = listBottomPadding)
                                    ) {
                                        items(uiState.localCollections, key = { it.collectionId }) { col ->
                                            var showDeleteDialog by remember { mutableStateOf(false) }

                                            com.aetnox.cooking.ui.component.AdaptiveCard(
                                                onClick = { onNavigateToCollection(col.collectionId, col.accessCode) },
                                                modifier = cookinAnimateItem().fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(12.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    if (!col.coverUri.isNullOrBlank()) {
                                                        val colCoverRequest = remember(col.coverUri) {
                                                            coil.request.ImageRequest.Builder(context.applicationContext)
                                                                .data(col.coverUri)
                                                                .crossfade(true)
                                                                .allowRgb565(true)
                                                                .build()
                                                        }
                                                        AsyncImage(
                                                            model = colCoverRequest,
                                                            contentDescription = col.title,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier
                                                                .size(64.dp)
                                                                .clip(RoundedCornerShape(12.dp))
                                                        )
                                                        Spacer(modifier = Modifier.width(12.dp))
                                                    } else {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(64.dp)
                                                                .clip(RoundedCornerShape(12.dp))
                                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Outlined.CollectionsBookmark,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                                modifier = Modifier.size(28.dp)
                                                            )
                                                        }
                                                        Spacer(modifier = Modifier.width(12.dp))
                                                    }

                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = col.title,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        if (col.description.isNotBlank()) {
                                                            Spacer(modifier = Modifier.height(2.dp))
                                                            Text(
                                                                text = col.description,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                maxLines = 2
                                                            )
                                                        }
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            if (col.isCloud) {
                                                                Text(
                                                                    text = if (col.isPublic)
                                                                        AppLocaleManager.tr("🌐 Облачная", "🌐 Cloud")
                                                                    else
                                                                        AppLocaleManager.tr("🔒 По коду", "🔒 Code only"),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.primary
                                                                )
                                                            } else {
                                                                Text(
                                                                    text = AppLocaleManager.tr("💾 Локальная", "💾 Local"),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                            }
                                                        }
                                                    }

                                                    IconButton(onClick = { showDeleteDialog = true }) {
                                                        Icon(
                                                            Icons.Default.Delete,
                                                            contentDescription = "Delete",
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }

                                            if (showDeleteDialog) {
                                                com.aetnox.cooking.ui.theme.AlertDialog(
                                                    onDismissRequest = { showDeleteDialog = false },
                                                    title = { Text(AppLocaleManager.tr("Удалить подборку?", "Delete Collection?")) },
                                                    text = { Text(AppLocaleManager.tr("Подборка «${col.title}» будет удалена. Рецепты сохранятся в вашей кулинарной книге.", "Collection \"${col.title}\" will be deleted. Recipes will remain in your cookbook.")) },
                                                    confirmButton = {
                                                        com.aetnox.cooking.ui.theme.TextButton(
                                                            onClick = {
                                                                viewModel.deleteLocalCollection(col.collectionId)
                                                                showDeleteDialog = false
                                                            }
                                                        ) {
                                                            Text(AppLocaleManager.tr("Удалить", "Delete"), color = MaterialTheme.colorScheme.error)
                                                        }
                                                    },
                                                    dismissButton = {
                                                        com.aetnox.cooking.ui.theme.TextButton(onClick = { showDeleteDialog = false }) {
                                                            Text(AppLocaleManager.tr("Отмена", "Cancel"))
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            else -> {


                            val recipeModels = uiState.recipeUiModels

                            if (uiState.isLoading) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CookinLoadingIndicator()
                                }
                            } else if (recipeModels.isEmpty()) {
                                val hasFilters = uiState.searchQuery.isNotBlank() || uiState.statusFilter != null || uiState.selectedTags.isNotEmpty() || uiState.maxTimeMinutes != null || uiState.onlyFavorites || uiState.maxCalories != null
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    com.aetnox.cooking.ui.component.EmptyStateView(
                                        icon = Icons.Default.MenuBook,
                                        title = AppLocaleManager.tr("Рецептов не найдено", "No recipes found"),
                                        description = if (hasFilters) {
                                            AppLocaleManager.tr("Попробуйте изменить запрос или сбросить фильтры", "Try changing your search or clearing filters")
                                        } else {
                                            AppLocaleManager.tr("Создайте свой первый рецепт или оцифруйте с фото", "Create your first recipe or scan from photo")
                                        },
                                        buttonText = if (hasFilters) AppLocaleManager.tr("Сбросить фильтры", "Reset filters") else null,
                                        onButtonClick = if (hasFilters) { { viewModel.clearAllFilters() } } else null
                                    )
                                }
                            } else if (currentViewMode == com.aetnox.cooking.ui.component.ViewMode.GRID) {
                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(minSize = windowLayout.recipeGridMinSize(density.fontScale)),
                                    state = recipeGridState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(top = 8.dp, bottom = listBottomPadding),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    itemsIndexed(recipeModels, key = { _, it -> it.recipeWithDetails.recipe.id }, contentType = { _, _ -> "recipe" }) { index, item ->
                                        RecipeGridCardItem(
                                            itemUiModel = item,
                                            modifier = Modifier.sharedRecipeCard(item.recipeWithDetails.recipe.id).then(cookinAnimateItem(withPlacement = false, withFadeIn = false)).cookinStaggeredEntrance(index),
                                            onCardClick = { onRecipeTransitionSource(item.recipeWithDetails); onNavigateToCookMode(item.recipeWithDetails.recipe.id, "OVERVIEW", null) },
                                            onCookClick = { onRecipeTransitionSource(item.recipeWithDetails); onNavigateToCookMode(item.recipeWithDetails.recipe.id, "STEP_BY_STEP", null) },
                                            onEditClick = { onNavigateToEdit(item.recipeWithDetails.recipe.id) },
                                            onDeleteClick = { recipeToDelete = item },
                                            onShareClick = { showShareDialogFor = item.recipeWithDetails },
                                            onAddToCollectionClick = { recipeForCollection = item.recipeWithDetails },
                                            onFavoriteToggle = { viewModel.toggleRecipeFavorite(item.recipeWithDetails.recipe.id, !item.recipeWithDetails.recipe.isFavorite) },
                                            onCartToggle = { viewModel.toggleRecipeCartStatus(item.recipeWithDetails.recipe.id, !item.recipeWithDetails.recipe.isInCart) }
                                        )
                                    }
                                }
                            } else if (windowLayout.isTwoPane) {
                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(minSize = windowLayout.listGridMinSize(360.dp)),
                                    state = recipeGridState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(top = 8.dp, bottom = listBottomPadding),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    itemsIndexed(recipeModels, key = { _, it -> it.recipeWithDetails.recipe.id }, contentType = { _, _ -> "recipe" }) { index, item ->
                                        RecipeCardItem(
                                            itemUiModel = item,
                                            modifier = Modifier.sharedRecipeCard(item.recipeWithDetails.recipe.id).then(cookinAnimateItem(withPlacement = false, withFadeIn = false)).cookinStaggeredEntrance(index),
                                            onCardClick = { onRecipeTransitionSource(item.recipeWithDetails); onNavigateToCookMode(item.recipeWithDetails.recipe.id, "OVERVIEW", null) },
                                            onCookClick = { onRecipeTransitionSource(item.recipeWithDetails); onNavigateToCookMode(item.recipeWithDetails.recipe.id, "STEP_BY_STEP", null) },
                                            onEditClick = { onNavigateToEdit(item.recipeWithDetails.recipe.id) },
                                            onDeleteClick = { recipeToDelete = item },
                                            onShareClick = { showShareDialogFor = item.recipeWithDetails },
                                            onAddToCollectionClick = { recipeForCollection = item.recipeWithDetails },
                                            onFavoriteToggle = { viewModel.toggleRecipeFavorite(item.recipeWithDetails.recipe.id, !item.recipeWithDetails.recipe.isFavorite) },
                                            onCartToggle = { viewModel.toggleRecipeCartStatus(item.recipeWithDetails.recipe.id, !item.recipeWithDetails.recipe.isInCart) }
                                        )
                                    }
                                }
                            } else {
                                LazyColumn(
                                    state = recipeListState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(top = 8.dp, bottom = listBottomPadding),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    itemsIndexed(recipeModels, key = { _, it -> it.recipeWithDetails.recipe.id }, contentType = { _, _ -> "recipe" }) { index, item ->
                                        RecipeCardItem(
                                            itemUiModel = item,
                                            modifier = Modifier.sharedRecipeCard(item.recipeWithDetails.recipe.id).then(cookinAnimateItem(withPlacement = false, withFadeIn = false)).cookinStaggeredEntrance(index),
                                            onCardClick = { onRecipeTransitionSource(item.recipeWithDetails); onNavigateToCookMode(item.recipeWithDetails.recipe.id, "OVERVIEW", null) },
                                            onCookClick = { onRecipeTransitionSource(item.recipeWithDetails); onNavigateToCookMode(item.recipeWithDetails.recipe.id, "STEP_BY_STEP", null) },
                                            onEditClick = { onNavigateToEdit(item.recipeWithDetails.recipe.id) },
                                            onDeleteClick = { recipeToDelete = item },
                                            onShareClick = { showShareDialogFor = item.recipeWithDetails },
                                            onAddToCollectionClick = { recipeForCollection = item.recipeWithDetails },
                                            onFavoriteToggle = { viewModel.toggleRecipeFavorite(item.recipeWithDetails.recipe.id, !item.recipeWithDetails.recipe.isFavorite) },
                                            onCartToggle = { viewModel.toggleRecipeCartStatus(item.recipeWithDetails.recipe.id, !item.recipeWithDetails.recipe.isInCart) }
                                        )
                                    }
                                }
                            }
                            }
                        }
                    }
                    }

                    // Плавающая шапка: сворачиваемые вкладки+чипы, закреплённый поиск, градиентная кромка.
                    // Во время NavHost-переходов прячется вместе с прочим хромом и рисуется в
                    // overlay ВЫШЕ летящей карточки рецепта (zIndex 2 > 1) — карточка никогда
                    // не наезжает на поиск и вкладки.
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .cookinSharedOverlay(zIndexInOverlay = 2f)
                            .recipeChromeMotion(flightHidden = flightHidden)
                            .fillMaxWidth()
                            .widthIn(max = 960.dp)
                            .padding(horizontal = 14.dp)
                            .onSizeChanged { measuredSize -> currentHeaderHeightPx = measuredSize.height }
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = if (isNothingTheme) androidx.compose.ui.graphics.Color(0xFF141414) else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, if (isNothingTheme) androidx.compose.ui.graphics.Color(0xFF262626) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            shadowElevation = 0.dp,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                // Сворачиваемая зона: clipToBounds не даёт анимации закрытия уйти поверх интерфейса
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clipToBounds()
                                        .layout { measurable, constraints ->
                                            val placeable = measurable.measure(constraints.copy(minHeight = 0))
                                            val visibleHeight = (placeable.height * (1f - headerCollapseFraction)).roundToInt()
                                            layout(placeable.width, visibleHeight) {
                                                placeable.place(0, visibleHeight - placeable.height)
                                            }
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().onSizeChanged { measuredSize ->
                                            collapsibleHeightPx = measuredSize.height
                                        }
                                    ) {
                                PrimaryTabRow(
                                    selectedTabIndex = uiState.cookbookSubTab.ordinal,
                                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                                    contentColor = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(bottom = 4.dp),
                                    divider = {}
                                ) {
                                    com.aetnox.cooking.ui.viewmodel.CookbookSubTab.entries.forEach { tab ->
                                        Tab(
                                            selected = uiState.cookbookSubTab == tab,
                                            onClick = { viewModel.setCookbookSubTab(tab) },
                                            text = {
                                                Text(
                                                    text = tab.label,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = if (uiState.cookbookSubTab == tab) FontWeight.Bold else FontWeight.Normal
                                                )
                                            }
                                        )
                                    }
                                }
                                        AnimatedVisibility(
                                            visible = !isCollectionsSubTab,
                                            enter = com.aetnox.cooking.ui.theme.cookinExpandIn(),
                                            exit = com.aetnox.cooking.ui.theme.cookinCollapseOut()
                                        ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        com.aetnox.cooking.ui.component.AdaptiveFilterPill(
                                            selected = uiState.onlyFavorites,
                                            onClick = { viewModel.onOnlyFavoritesToggled(!uiState.onlyFavorites) },
                                            label = {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = if (uiState.onlyFavorites) Icons.Filled.Star else Icons.Outlined.Star,
                                                        contentDescription = null,
                                                        tint = if (uiState.onlyFavorites) NdTokens.AccentRed else MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.size(14.dp).cookinTogglePop(uiState.onlyFavorites)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(AppLocaleManager.tr("Избранное", "Favorites"), style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        )
                                        val quickCategories = listOf(
                                            null to AppLocaleManager.tr("Все", "All"),
                                            RecipeEntity.STATUS_VERIFIED to AppLocaleManager.tr("Проверено", "Verified"),
                                            RecipeEntity.STATUS_PLANNED to AppLocaleManager.tr("В планах", "Planned"),
                                            RecipeEntity.STATUS_NEEDS_WORK to AppLocaleManager.tr("Над ошибками", "Needs work"),
                                            RecipeEntity.STATUS_ARCHIVED to AppLocaleManager.tr("Архив", "Archive")
                                        )
                                        quickCategories.forEach { (stValue, stTitle) ->
                                            com.aetnox.cooking.ui.component.AdaptiveFilterPill(
                                                selected = uiState.statusFilter == stValue,
                                                onClick = { viewModel.onStatusFilterSelected(stValue) },
                                                label = { Text(stTitle, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }
                                        }
                                    }
                                }
                                AnimatedVisibility(
                                    visible = !isCollectionsSubTab,
                                    enter = com.aetnox.cooking.ui.theme.cookinExpandIn(),
                                    exit = com.aetnox.cooking.ui.theme.cookinCollapseOut()
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        com.aetnox.cooking.ui.component.AdaptiveTextField(
                                            value = localSearchQuery,
                                            onValueChange = { newValue ->
                                                localSearchQuery = newValue
                                                viewModel.onSearchQueryChanged(newValue)
                                            },
                                            placeholder = { Text(AppLocaleManager.tr("Поиск рецепта по названию...", "Search recipe title..."), style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp)) },
                                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                            trailingIcon = {
                                                if (localSearchQuery.isNotEmpty()) {
                                                    com.aetnox.cooking.ui.component.NDSquareIcon(
                                                        icon = Icons.Default.Clear,
                                                        contentDescription = null,
                                                        onClick = {
                                                            localSearchQuery = ""
                                                            viewModel.onSearchQueryChanged("")
                                                        },
                                                        size = 30.dp,
                                                        cornerRadius = 15.dp
                                                    )
                                                }
                                            },
                                            modifier = Modifier.weight(1f).testTag("input_201"),
                                            singleLine = true
                                        )

                                        // Кнопка фильтров плавно схлопывается, поиск занимает всю ширину
                                        Box(
                                            contentAlignment = Alignment.CenterEnd,
                                            modifier = Modifier
                                                .clipToBounds()
                                                .layout { measurable, constraints ->
                                                    val targetWidth = (56.dp.toPx() * (1f - headerCollapseFraction)).roundToInt().coerceAtLeast(0)
                                                    val placeable = measurable.measure(
                                                        constraints.copy(minWidth = 0, maxWidth = androidx.compose.ui.unit.Constraints.Infinity)
                                                    )
                                                    layout(targetWidth, placeable.height) {
                                                        placeable.place(targetWidth - placeable.width, 0)
                                                    }
                                                }
                                                .graphicsLayer { alpha = 1f - headerCollapseFraction }
                                        ) {
                                            com.aetnox.cooking.ui.component.NDSquareIcon(
                                                icon = Icons.Default.FilterList,
                                                contentDescription = AppLocaleManager.tr("Фильтры", "Filters"),
                                                onClick = { showFilterSection = !showFilterSection },
                                                size = 48.dp,
                                                cornerRadius = 24.dp,
                                                accent = showFilterSection
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (!isCollectionsSubTab) {
                            AnimatedVisibility(
                                visible = showFilterSection,
                                enter = com.aetnox.cooking.ui.theme.cookinExpandIn(),
                                exit = com.aetnox.cooking.ui.theme.cookinCollapseOut()
                            ) {
                                com.aetnox.cooking.ui.component.AdaptiveCard(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                                ) {
                                    Column(modifier = Modifier.padding(NdTokens.ScreenPadding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        com.aetnox.cooking.ui.component.NDSectionTitle(AppLocaleManager.tr("Фильтры", "Filters"))

                                        com.aetnox.cooking.ui.component.AdaptiveTextField(
                                            value = localIngredientQuery,
                                            onValueChange = { newValue ->
                                                localIngredientQuery = newValue
                                                viewModel.onIngredientQueryChanged(newValue)
                                            },
                                            placeholder = { Text(AppLocaleManager.tr("Фильтр по ингредиентам...", "Filter by ingredient..."), style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp)) },
                                            modifier = Modifier.fillMaxWidth().testTag("input_202"),
                                            singleLine = true
                                        )

                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            com.aetnox.cooking.ui.component.AdaptiveFilterPill(
                                                selected = uiState.onlyFavorites,
                                                onClick = { viewModel.onOnlyFavoritesToggled(!uiState.onlyFavorites) },
                                                label = {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(
                                                            imageVector = if (uiState.onlyFavorites) Icons.Filled.Star else Icons.Outlined.Star,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(14.dp).cookinTogglePop(uiState.onlyFavorites)
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(AppLocaleManager.tr("Избранное", "Favorites"), style = MaterialTheme.typography.labelSmall)
                                                    }
                                                }
                                            )

                                            val statuses = listOf(
                                                null to AppLocaleManager.tr("Все", "All"),
                                                RecipeEntity.STATUS_PLANNED to AppLocaleManager.tr("В планах", "Planned"),
                                                RecipeEntity.STATUS_VERIFIED to AppLocaleManager.tr("Проверено", "Verified"),
                                                RecipeEntity.STATUS_NEEDS_WORK to AppLocaleManager.tr("Над ошибками", "Needs work"),
                                                RecipeEntity.STATUS_ARCHIVED to AppLocaleManager.tr("Архив", "Archive")
                                            )
                                            statuses.forEach { (stValue, stTitle) ->
                                                com.aetnox.cooking.ui.component.AdaptiveFilterPill(
                                                    selected = uiState.statusFilter == stValue,
                                                    onClick = { viewModel.onStatusFilterSelected(stValue) },
                                                    label = { Text(stTitle, style = MaterialTheme.typography.labelSmall) }
                                                )
                                            }

                                            listOf(15, 30, 60).forEach { mins ->
                                                com.aetnox.cooking.ui.component.AdaptiveFilterPill(
                                                    selected = uiState.maxTimeMinutes == mins,
                                                    onClick = { viewModel.onMaxTimeFilterSelected(if (uiState.maxTimeMinutes == mins) null else mins) },
                                                    label = { Text("≤ $mins ${AppLocaleManager.tr("м", "m")}", style = MaterialTheme.typography.labelSmall) }
                                                )
                                            }

                                            listOf(300, 500, 800).forEach { cal ->
                                                com.aetnox.cooking.ui.component.AdaptiveFilterPill(
                                                    selected = uiState.maxCalories == cal,
                                                    onClick = { viewModel.onMaxCaloriesFilterSelected(if (uiState.maxCalories == cal) null else cal) },
                                                    label = { Text("≤ $cal ${AppLocaleManager.tr("ккал", "kcal")}", style = MaterialTheme.typography.labelSmall) }
                                                )
                                            }
                                        }

                                        Text(AppLocaleManager.tr("Сортировка", "Sort").uppercase(), style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 10.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().testTag("filter_202")) {
                                            SortMode.entries.forEach { mode ->
                                                com.aetnox.cooking.ui.component.AdaptiveFilterPill(
                                                    selected = uiState.sortMode == mode,
                                                    onClick = { viewModel.onSortModeSelected(mode) },
                                                    label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) }
                                                )
                                            }
                                        }

                                        com.aetnox.cooking.ui.component.AdaptiveDivider()

                                        com.aetnox.cooking.ui.component.NDPill(text = AppLocaleManager.tr("Сбросить все фильтры", "Reset all filters"), onClick = { viewModel.clearAllFilters() }, modifier = Modifier.fillMaxWidth().testTag("action_201"), small = true)
                                    }
                                }
                            }
                        }
                    }
                    }
                }
                MainBottomTab.AI_SEARCH -> {
                    AiSearchTab(
                        uiState = uiState,
                        viewModel = viewModel,
                        onOpenLocalRecipe = { id, title -> onRecipeTransitionSource(null); onNavigateToCookMode(id, "OVERVIEW", title) },
                        onOpenCloudRecipe = { cloudId -> onNavigateToCloudHub() }
                    )
                }
                MainBottomTab.SHOPPING_LIST -> {
                    ShoppingListTab(
                        recipes = uiState.recipeUiModels.map { it.recipeWithDetails },
                        onCartToggle = { id -> viewModel.toggleRecipeCartStatus(id, false) },
                        onClearCart = { viewModel.clearCart() }
                    )
                }
                MainBottomTab.SETTINGS -> {
                    SettingsTab(
                        backupViewModel = backupViewModel,
                        onRestartOnboarding = {
                            activeBottomTab = MainBottomTab.COOKBOOK
                            viewModel.showOnboarding()
                        }
                    )
                }
            }
                }
                }
            }
        }
    }

    // Скрим перенесён на уровень CookingNavHost (прямой ребёнок SharedTransitionLayout,
    // вне списковой композиции): при переходе композиция списка может быть выброшена —
    // там скрим гарантированно доезжает до конца полёта. Порядок модификаторов хрома
    // тоже изменён: cookinSharedOverlay ПЕРВЫМ, recipeChromeMotion (alpha) внутри
    // promoted-поддерева, чтобы alpha гарантированно применялась к overlay-пикселям.

    // Парящая нижняя панель навигации (на компактных экранах в портрете).
    if (!useNavRail) {
        AdaptiveBottomNav(
            items = bottomNavItems,
            selectedIndex = activeBottomTab.ordinal,
            onSelect = { index ->
                val next = MainBottomTab.entries[index]
                if (next == MainBottomTab.SETTINGS && activeBottomTab != next) settingsReturnTab = activeBottomTab
                activeBottomTab = next
            },
            modifier = Modifier.align(Alignment.BottomCenter).cookinSharedOverlay(zIndexInOverlay = 2f).recipeChromeMotion(flightHidden = flightHidden)
        )
    }
    }
    }
}

@Composable
fun ChefFormatDialog(
    viewModel: RecipeListViewModel,
    onDismiss: () -> Unit,
    onNavigateToEdit: (Long) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val windowLayout = LocalCookinWindowLayout.current
    var rawText by rememberSaveable { mutableStateOf("") }
    var isGenerating by remember { mutableStateOf(false) }
    var isCompleted by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isGenerating) onDismiss() },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(AppLocaleManager.tr("Оцифровать рецепт ИИ", "AI Recipe Digitizer"), fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = (windowLayout.heightDp * 0.65f).coerceAtMost(440.dp))
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isGenerating) {
                    AiGenerationProgressBox(
                        isCompleted = isCompleted
                    )
                } else {
                    Text(
                        text = AppLocaleManager.tr(
                            "Вставьте произвольный текст рецепта с сайта, из сообщения или из книги:",
                            "Paste raw recipe text from website, chat message or book:"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = rawText,
                        onValueChange = { rawText = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (windowLayout.isCompactHeight) 120.dp else 180.dp),
                        placeholder = { Text(AppLocaleManager.tr("Ингредиенты: 500г муки...\nШаги: 1. Смешать все...", "Ingredients: 500g flour...\nSteps: 1. Mix all...")) },
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                errorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (rawText.isBlank()) return@Button
                    isGenerating = true
                    isCompleted = false
                    errorMessage = null

                    viewModel.generateRecipeWithGemini(
                        context = context,
                        prompt = rawText.trim(),
                        imageUriStr = null,
                        onSuccess = { parsed ->
                            isCompleted = true
                            viewModel.saveParsedRecipe(parsed) { savedId ->
                                coroutineScope.launch {
                                    delay(750)
                                    onDismiss()
                                    onNavigateToEdit(savedId)
                                }
                            }
                        },
                        onError = { err ->
                            isGenerating = false
                            isCompleted = false
                            errorMessage = err
                        }
                    )
                },
                enabled = !isGenerating && rawText.isNotBlank(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(AppLocaleManager.tr("Оцифровать", "Digitize"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isGenerating) {
                Text(AppLocaleManager.tr("Отмена", "Cancel"))
            }
        }
    )
}

@Composable
fun CloudRecipeItemCard(
    item: RecipeMeta,
    isDownloaded: Boolean,
    isDownloading: Boolean,
    showDeleteButton: Boolean,
    onDownloadClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                if (item.isPublic) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ) {
                        Text(
                            text = AppLocaleManager.tr("Открытый", "Public"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Text(
                            text = AppLocaleManager.tr("По коду", "By Code"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (!item.tags.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(item.tags, key = { it }) { tag ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isDownloaded) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onTertiaryContainer)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = AppLocaleManager.tr("В вашей книге", "In Cookbook"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (showDeleteButton) {
                        IconButton(onClick = onDeleteClick) {
                            Icon(Icons.Default.Delete, contentDescription = AppLocaleManager.tr("Удалить из облака", "Delete from cloud"), tint = MaterialTheme.colorScheme.error)
                        }
                    }

                    FilledTonalButton(
                        onClick = onDownloadClick,
                        enabled = !isDownloading,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        if (isDownloading) {
                            com.aetnox.cooking.ui.theme.CookinLoadingIndicator(modifier = Modifier.size(16.dp))
                        } else {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isDownloaded) AppLocaleManager.tr("Скачать снова", "Redownload") else AppLocaleManager.tr("Скачать в книгу", "Download to Cookbook"), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DownloadCloudRecipeDialog(
    viewModel: RecipeListViewModel,
    onDismiss: () -> Unit,
    onRecipeDownloaded: (Long) -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var cloudIdInput by remember {
        val clipText = clipboardManager.getText()?.text?.trim().orEmpty()
        val isValidCode = clipText.startsWith("cloud-", ignoreCase = true) || clipText.length in 6..16
        mutableStateOf(if (isValidCode) clipText else "")
    }
    var isDownloading by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(AppLocaleManager.tr("Скачать рецепт из облака", "Download Cloud Recipe"), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = AppLocaleManager.tr(
                        "Введите или вставьте ID облачного рецепта (cloud-...) или 10-значный код доступа, полученный от автора:",
                        "Enter or paste cloud recipe ID (cloud-...) or 10-digit access code from author:"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = cloudIdInput,
                    onValueChange = { cloudIdInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(AppLocaleManager.tr("ID рецепта или код доступа", "Recipe ID or Access Code")) },
                    placeholder = { Text(AppLocaleManager.tr("cloud-123-45678 или 8392018471", "cloud-123-45678 or 8392018471")) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (cloudIdInput.isBlank()) return@Button
                    isDownloading = true
                    viewModel.downloadCloudRecipe(
                        context = context,
                        cloudId = cloudIdInput,
                        onSuccess = { localId ->
                            isDownloading = false
                            onRecipeDownloaded(localId)
                        },
                        onError = { err ->
                            isDownloading = false
                            Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                        }
                    )
                },
                enabled = !isDownloading && cloudIdInput.isNotBlank(),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isDownloading) {
                    com.aetnox.cooking.ui.theme.CookinLoadingIndicator(modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(AppLocaleManager.tr("Скачивание...", "Downloading..."))
                } else {
                    Text(AppLocaleManager.tr("Скачать рецепт", "Download Recipe"))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(AppLocaleManager.tr("Отмена", "Cancel"))
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShoppingListTab(
    recipes: List<RecipeWithDetails>,
    onCartToggle: (Long) -> Unit,
    onClearCart: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    LaunchedEffect(Unit) {
        CartManager.init(context)
    }

    val windowLayout = com.aetnox.cooking.ui.theme.LocalCookinWindowLayout.current
    var customInputText by rememberSaveable { mutableStateOf("") }
    var showCompletedAccordion by rememberSaveable { mutableStateOf(false) }

    val cartRecipes = remember(recipes) {
        recipes.filter { it.recipe.isInCart }
    }

    val recipeServingsMap = CartManager.recipeServings.toMap()
    val consolidatedIngredients = remember(cartRecipes, recipeServingsMap) {
        ShoppingListExporter.consolidateIngredients(
            recipes = cartRecipes,
            recipeServingsMap = recipeServingsMap
        )
    }

    val customItems = CartManager.customItems.value

    val totalItemsCount = consolidatedIngredients.size + customItems.size
    val checkedIngredientsCount = consolidatedIngredients.count { CartManager.isKeyChecked(it.key) }
    val checkedCustomCount = customItems.count { it.isChecked }
    val checkedTotalCount = checkedIngredientsCount + checkedCustomCount

    val progress = if (totalItemsCount > 0) checkedTotalCount.toFloat() / totalItemsCount else 0f

    val activeIngredients = remember(consolidatedIngredients, CartManager.checkedKeys.toMap()) {
        consolidatedIngredients.filter { !CartManager.isKeyChecked(it.key) }
    }
    val completedIngredients = remember(consolidatedIngredients, CartManager.checkedKeys.toMap()) {
        consolidatedIngredients.filter { CartManager.isKeyChecked(it.key) }
    }
    val activeCustom = remember(customItems) {
        customItems.filter { !it.isChecked }
    }
    val completedCustom = remember(customItems) {
        customItems.filter { it.isChecked }
    }
    val completedCount = completedIngredients.size + completedCustom.size

    val shoppingText = remember(cartRecipes, recipeServingsMap, CartManager.checkedKeys.toMap(), customItems) {
        ShoppingListExporter.generateShoppingListText(
            recipes = cartRecipes,
            recipeServingsMap = recipeServingsMap,
            checkedKeys = CartManager.checkedKeys.keys,
            customItems = customItems
        )
    }

    val footerBottomPadding = if (windowLayout.useNavRail) 12.dp else 90.dp

    val renderActionsFooter: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = footerBottomPadding),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            com.aetnox.cooking.ui.component.AdaptiveDivider(modifier = Modifier.fillMaxWidth())
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(shoppingText))
                        Toast.makeText(context, AppLocaleManager.tr("Список покупок скопирован!", "Shopping list copied!"), Toast.LENGTH_SHORT).show()
                    },
                    enabled = totalItemsCount > 0,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(AppLocaleManager.tr("Скопировать", "Copy"), maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(android.content.Intent.EXTRA_TEXT, shoppingText)
                        }
                        context.startActivity(android.content.Intent.createChooser(sendIntent, AppLocaleManager.tr("Отправить список покупок", "Share shopping list")))
                    },
                    enabled = totalItemsCount > 0,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(AppLocaleManager.tr("Поделиться", "Share"), maxLines = 1)
                }
            }

            if (totalItemsCount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { CartManager.clearCheckedKeys(context) }
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(AppLocaleManager.tr("Сбросить галочки", "Clear checks"), style = MaterialTheme.typography.labelSmall)
                    }

                    TextButton(
                        onClick = {
                            CartManager.clearAll(context)
                            onClearCart()
                        }
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(AppLocaleManager.tr("Очистить корзину", "Clear cart"), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }

    if (windowLayout.isTwoPane && (cartRecipes.isNotEmpty() || customItems.isNotEmpty())) {
        val leftListState = rememberLazyListState()
        val rightListState = rememberLazyListState()
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = NdTokens.ScreenPadding),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    com.aetnox.cooking.ui.component.NDSectionTitle(AppLocaleManager.tr("Корзина покупок", "Shopping Cart"))
                }

                if (totalItemsCount > 0) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = AppLocaleManager.tr(
                                "Куплено $checkedTotalCount из $totalItemsCount (${(progress * 100).toInt()}%)",
                                "Purchased $checkedTotalCount of $totalItemsCount (${(progress * 100).toInt()}%)"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        com.aetnox.cooking.ui.component.NDProgressBar(progress = progress)
                    }
                }

                LazyColumn(
                    state = leftListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 8.dp)
                ) {
                    if (recipes.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = AppLocaleManager.tr("Выберите рецепты:", "Select recipes:"),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        TextButton(
                                            onClick = {
                                                recipes.filter { !it.recipe.isInCart }.forEach { onCartToggle(it.recipe.id) }
                                            },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(AppLocaleManager.tr("Выбрать все", "Select all"), style = MaterialTheme.typography.labelSmall)
                                        }
                                        TextButton(
                                            onClick = {
                                                recipes.filter { it.recipe.isInCart }.forEach { onCartToggle(it.recipe.id) }
                                            },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(AppLocaleManager.tr("Сбросить", "Clear"), style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    recipes.forEach { item ->
                                        FilterChip(
                                            selected = item.recipe.isInCart,
                                            onClick = { onCartToggle(item.recipe.id) },
                                            label = {
                                                Text(
                                                    item.recipe.title,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (cartRecipes.isNotEmpty()) {
                        item {
                            Text(
                                text = AppLocaleManager.tr("Рецепты в корзине (${cartRecipes.size}):", "Recipes in cart (${cartRecipes.size}):"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(cartRecipes, key = { "left_cart_${it.recipe.id}" }) { item ->
                            val currentServings = CartManager.getRecipeServings(item.recipe.id, item.recipe.baseServings)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = if (isNothingTheme) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = item.recipe.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            val prev = (currentServings - 1.0).coerceAtLeast(1.0)
                                            CartManager.setRecipeServings(context, item.recipe.id, prev)
                                        },
                                        modifier = Modifier.size(NdTokens.CompactTouch)
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                    Text(
                                        text = UnitConverter.formatAmount(currentServings, item.recipe.yieldUnit),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(
                                        onClick = {
                                            val next = currentServings + 1.0
                                            CartManager.setRecipeServings(context, item.recipe.id, next)
                                        },
                                        modifier = Modifier.size(NdTokens.CompactTouch)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = { onCartToggle(item.recipe.id) },
                                        modifier = Modifier.size(NdTokens.CompactTouch)
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = AppLocaleManager.tr("Удалить из корзины", "Remove from cart"),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            com.aetnox.cooking.ui.component.AdaptiveTextField(
                                value = customInputText,
                                onValueChange = { customInputText = it },
                                placeholder = { Text(AppLocaleManager.tr("Свой товар (напр. салфетки)", "Custom item (e.g. napkins)")) },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            IconButton(
                                onClick = {
                                    CartManager.addCustomItem(context, customInputText)
                                    customInputText = ""
                                },
                                enabled = customInputText.isNotBlank(),
                                modifier = Modifier.size(NdTokens.CompactTouch)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = AppLocaleManager.tr("Добавить", "Add"))
                            }
                        }
                    }
                }

                renderActionsFooter()
            }

            LazyColumn(
                state = rightListState,
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
            ) {
                if (checkedTotalCount == totalItemsCount && totalItemsCount > 0) {
                    item {
                        com.aetnox.cooking.ui.component.AdaptiveCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = AppLocaleManager.tr("Всё куплено!", "All items purchased!"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = AppLocaleManager.tr("Все ингредиенты отмечены в списке.", "All ingredients checked off in list."),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                if (activeIngredients.isNotEmpty()) {
                    val groupedActive = activeIngredients.groupBy { it.groupName }
                    groupedActive.forEach { (groupName, list) ->
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = groupName,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                list.sortedBy { it.name }.forEach { ing ->
                                    val formattedAmt = UnitConverter.formatAmount(ing.totalAmount, ing.unit)
                                    val displayUnit = UnitConverter.formatUnitForDisplay(ing.unit)
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { CartManager.toggleCheckedKey(context, ing.key) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = if (isNothingTheme) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = false,
                                                onCheckedChange = { CartManager.toggleCheckedKey(context, ing.key) }
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = ing.name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                if (ing.notes.isNotEmpty()) {
                                                    Text(
                                                        text = ing.notes.joinToString(", "),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.outline
                                                    )
                                                }
                                            }
                                            if (formattedAmt.isNotEmpty() && ing.totalAmount > 0) {
                                                Text(
                                                    text = "$formattedAmt $displayUnit",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (activeCustom.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = AppLocaleManager.tr("Свои покупки", "Custom Purchases"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            activeCustom.forEach { item ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { CartManager.toggleCustomItem(context, item.id) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = if (isNothingTheme) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = false,
                                            onCheckedChange = { CartManager.toggleCustomItem(context, item.id) }
                                        )
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { CartManager.removeCustomItem(context, item.id) },
                                            modifier = Modifier.size(NdTokens.CompactTouch)
                                        ) {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = AppLocaleManager.tr("Удалить", "Remove"),
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.outline
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (completedCount > 0) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showCompletedAccordion = !showCompletedAccordion },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = AppLocaleManager.tr("Куплено ($completedCount)", "Purchased ($completedCount)"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Icon(
                                    imageVector = if (showCompletedAccordion) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (showCompletedAccordion) {
                        itemsIndexed(completedIngredients, key = { _, it -> "comp_2p_ing_${it.key}" }) { cookinIdx, ing ->
                            Box(modifier = cookinAnimateItem(withPlacement = true, withFadeIn = false).cookinStaggeredEntrance(cookinIdx)) {
                                val formattedAmt = UnitConverter.formatAmount(ing.totalAmount, ing.unit)
                                val displayUnit = UnitConverter.formatUnitForDisplay(ing.unit)
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { CartManager.toggleCheckedKey(context, ing.key) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = true,
                                            onCheckedChange = { CartManager.toggleCheckedKey(context, ing.key) }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = ing.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                textDecoration = TextDecoration.LineThrough,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                            )
                                        }
                                        if (formattedAmt.isNotEmpty() && ing.totalAmount > 0) {
                                            Text(
                                                text = "$formattedAmt $displayUnit",
                                                style = MaterialTheme.typography.bodySmall,
                                                textDecoration = TextDecoration.LineThrough,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        itemsIndexed(completedCustom, key = { _, it -> "comp_2p_cust_${it.id}" }) { cookinIdx, item ->
                            Box(modifier = cookinAnimateItem(withPlacement = true, withFadeIn = false).cookinStaggeredEntrance(cookinIdx)) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { CartManager.toggleCustomItem(context, item.id) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = true,
                                            onCheckedChange = { CartManager.toggleCustomItem(context, item.id) }
                                        )
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            textDecoration = TextDecoration.LineThrough,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { CartManager.removeCustomItem(context, item.id) },
                                            modifier = Modifier.size(NdTokens.CompactTouch)
                                        ) {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = AppLocaleManager.tr("Удалить", "Remove"),
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.outline
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return
    }

    CookinCenteredScreenBox(maxWidth = 760.dp) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = NdTokens.ScreenPadding)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            com.aetnox.cooking.ui.component.NDSectionTitle(AppLocaleManager.tr("Корзина покупок", "Shopping Cart"))
        }

        if (totalItemsCount > 0) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = AppLocaleManager.tr(
                        "Куплено $checkedTotalCount из $totalItemsCount (${(progress * 100).toInt()}%)",
                        "Purchased $checkedTotalCount of $totalItemsCount (${(progress * 100).toInt()}%)"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                com.aetnox.cooking.ui.component.NDProgressBar(progress = progress)
            }
        }

        if (cartRecipes.isEmpty() && customItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                com.aetnox.cooking.ui.component.EmptyStateView(
                    icon = Icons.Outlined.ShoppingCart,
                    title = AppLocaleManager.tr("Корзина пуста", "Cart is empty"),
                    description = AppLocaleManager.tr(
                        "Нажимайте на значок корзины на карточках рецептов, чтобы добавить ингредиенты в единый список покупок.",
                        "Tap the cart icon on recipe cards to add ingredients to your shopping list."
                    ),
                    buttonText = if (recipes.isNotEmpty()) AppLocaleManager.tr("Добавить все рецепты в корзину", "Add all recipes to cart") else null,
                    onButtonClick = if (recipes.isNotEmpty()) { { recipes.forEach { onCartToggle(it.recipe.id) } } } else null
                )
            }
        } else {
            LazyColumn(
                state = rememberLazyListState(),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp)
            ) {
                if (checkedTotalCount == totalItemsCount && totalItemsCount > 0) {
                    item {
                        com.aetnox.cooking.ui.component.AdaptiveCard(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = AppLocaleManager.tr("Всё куплено!", "All items purchased!"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = AppLocaleManager.tr("Все ингредиенты отмечены в списке.", "All ingredients checked off in list."),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                if (recipes.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = AppLocaleManager.tr("Выберите рецепты:", "Select recipes:"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(
                                        onClick = {
                                            recipes.filter { !it.recipe.isInCart }.forEach { onCartToggle(it.recipe.id) }
                                        },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(AppLocaleManager.tr("Выбрать все", "Select all"), style = MaterialTheme.typography.labelSmall)
                                    }

                                    TextButton(
                                        onClick = {
                                            recipes.filter { it.recipe.isInCart }.forEach { onCartToggle(it.recipe.id) }
                                        },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(AppLocaleManager.tr("Сбросить", "Clear"), style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(recipes, key = { it.recipe.id }) { item ->
                                    val isInCart = item.recipe.isInCart
                                    FilterChip(
                                        selected = isInCart,
                                        onClick = { onCartToggle(item.recipe.id) },
                                        label = {
                                            Text(
                                                item.recipe.title,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (cartRecipes.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = AppLocaleManager.tr("Рецепты в корзине (${cartRecipes.size}):", "Recipes in cart (${cartRecipes.size}):"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(cartRecipes, key = { it.recipe.id }) { item ->
                                    val currentServings = CartManager.getRecipeServings(item.recipe.id, item.recipe.baseServings)
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = if (isNothingTheme) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                                        modifier = Modifier.padding(vertical = 2.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = item.recipe.title,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )

                                            Spacer(modifier = Modifier.width(6.dp))

                                            IconButton(
                                                onClick = {
                                                    val prev = (currentServings - 1.0).coerceAtLeast(1.0)
                                                    CartManager.setRecipeServings(context, item.recipe.id, prev)
                                                },
                                                modifier = Modifier.size(NdTokens.CompactTouch)
                                            ) {
                                                Icon(
                                                    Icons.Default.Remove,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }

                                            Text(
                                                text = UnitConverter.formatAmount(currentServings, item.recipe.yieldUnit),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )

                                            IconButton(
                                                onClick = {
                                                    val next = currentServings + 1.0
                                                    CartManager.setRecipeServings(context, item.recipe.id, next)
                                                },
                                                modifier = Modifier.size(NdTokens.CompactTouch)
                                            ) {
                                                Icon(
                                                    Icons.Default.Add,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }

                                            Spacer(modifier = Modifier.width(4.dp))

                                            IconButton(
                                                onClick = { onCartToggle(item.recipe.id) },
                                                modifier = Modifier.size(NdTokens.CompactTouch)
                                            ) {
                                                Icon(
                                                    Icons.Default.Close,
                                                    contentDescription = AppLocaleManager.tr("Удалить из корзины", "Remove from cart"),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        com.aetnox.cooking.ui.component.AdaptiveTextField(
                            value = customInputText,
                            onValueChange = { customInputText = it },
                            placeholder = { Text(AppLocaleManager.tr("Свой товар (напр. салфетки)", "Custom item (e.g. napkins)")) },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        IconButton(
                            onClick = {
                                CartManager.addCustomItem(context, customInputText)
                                customInputText = ""
                            },
                            enabled = customInputText.isNotBlank(),
                            modifier = Modifier.size(NdTokens.CompactTouch)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = AppLocaleManager.tr("Добавить", "Add"))
                        }
                    }
                }

                if (activeIngredients.isNotEmpty()) {
                    val groupedActive = activeIngredients.groupBy { it.groupName }
                    groupedActive.forEach { (groupName, list) ->
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = groupName,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                list.sortedBy { it.name }.forEach { ing ->
                                    val formattedAmt = UnitConverter.formatAmount(ing.totalAmount, ing.unit)
                                    val displayUnit = UnitConverter.formatUnitForDisplay(ing.unit)

                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { CartManager.toggleCheckedKey(context, ing.key) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = if (isNothingTheme) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = false,
                                                onCheckedChange = { CartManager.toggleCheckedKey(context, ing.key) }
                                            )

                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = ing.name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                if (ing.notes.isNotEmpty()) {
                                                    Text(
                                                        text = ing.notes.joinToString(", "),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.outline
                                                    )
                                                }
                                            }

                                            if (formattedAmt.isNotEmpty() && ing.totalAmount > 0) {
                                                Text(
                                                    text = "$formattedAmt $displayUnit",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (activeCustom.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = AppLocaleManager.tr("Свои покупки", "Custom Purchases"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            activeCustom.forEach { item ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { CartManager.toggleCustomItem(context, item.id) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = if (isNothingTheme) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = false,
                                            onCheckedChange = { CartManager.toggleCustomItem(context, item.id) }
                                        )

                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )

                                        IconButton(
                                            onClick = { CartManager.removeCustomItem(context, item.id) },
                                            modifier = Modifier.size(NdTokens.CompactTouch)
                                        ) {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = AppLocaleManager.tr("Удалить", "Remove"),
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.outline
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (completedCount > 0) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showCompletedAccordion = !showCompletedAccordion },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = AppLocaleManager.tr("Куплено ($completedCount)", "Purchased ($completedCount)"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Icon(
                                    imageVector = if (showCompletedAccordion) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (showCompletedAccordion) {
                        itemsIndexed(completedIngredients, key = { _, it -> "comp_ing_${it.key}" }) { cookinIdx, ing ->
Box(modifier = cookinAnimateItem(withPlacement = true, withFadeIn = false).cookinStaggeredEntrance(cookinIdx)) {
                            val formattedAmt = UnitConverter.formatAmount(ing.totalAmount, ing.unit)
                            val displayUnit = UnitConverter.formatUnitForDisplay(ing.unit)

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { CartManager.toggleCheckedKey(context, ing.key) },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = true,
                                        onCheckedChange = { CartManager.toggleCheckedKey(context, ing.key) }
                                    )

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ing.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            textDecoration = TextDecoration.LineThrough,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                        )
                                    }

                                    if (formattedAmt.isNotEmpty() && ing.totalAmount > 0) {
                                        Text(
                                            text = "$formattedAmt $displayUnit",
                                            style = MaterialTheme.typography.bodySmall,
                                            textDecoration = TextDecoration.LineThrough,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                        )
                                    }
                                }
                            }
                        }}

                        itemsIndexed(completedCustom, key = { _, it -> "comp_cust_${it.id}" }) { cookinIdx, item ->
Box(modifier = cookinAnimateItem(withPlacement = true, withFadeIn = false).cookinStaggeredEntrance(cookinIdx)) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { CartManager.toggleCustomItem(context, item.id) },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = true,
                                        onCheckedChange = { CartManager.toggleCustomItem(context, item.id) }
                                    )

                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        textDecoration = TextDecoration.LineThrough,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        modifier = Modifier.weight(1f)
                                    )

                                    IconButton(
                                        onClick = { CartManager.removeCustomItem(context, item.id) },
                                        modifier = Modifier.size(NdTokens.CompactTouch)
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = AppLocaleManager.tr("Удалить", "Remove"),
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.outline
                                        )
                                    }
                                }
                            }
                        }}
                    }
                }
            }
        }

        renderActionsFooter()
    }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShoppingListDialog(
    recipes: List<RecipeWithDetails>,
    onDismiss: () -> Unit,
    onCartToggle: (Long) -> Unit,
    onClearCart: () -> Unit
) {
    ShoppingListTab(
        recipes = recipes,
        onCartToggle = onCartToggle,
        onClearCart = onClearCart
    )
}


@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecipeCardItem(
    itemUiModel: com.aetnox.cooking.ui.viewmodel.RecipeItemUiModel,
    onCardClick: () -> Unit,
    onCookClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onShareClick: () -> Unit,
    onFavoriteToggle: () -> Unit,
    onCartToggle: () -> Unit = {},
    onAddToCollectionClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    modifierForCookButton: Modifier = Modifier,
    onOpenMedia: (String) -> Unit = {}
) {
    val recipeWithDetails = itemUiModel.recipeWithDetails
    val recipe = recipeWithDetails.recipe
    val coverUri = itemUiModel.coverUri
    val context = LocalContext.current
    var showMenu by remember { mutableStateOf(false) }
    var menuLoaded by remember { mutableStateOf(false) }

    com.aetnox.cooking.ui.component.AdaptiveCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onCardClick
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                if (!coverUri.isNullOrBlank()) {
                    val coverRequest = remember(coverUri) {
                        coil.request.ImageRequest.Builder(context.applicationContext)
                            .data(coverUri)
                            .crossfade(true)
                            .allowRgb565(true)
                            .build()
                    }
                    val placeholderColor = MaterialTheme.colorScheme.surfaceVariant
                    val coverPlaceholder = remember(placeholderColor) { ColorPainter(placeholderColor) }
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onOpenMedia(coverUri) }
                    ) {
                        AsyncImage(
                            model = coverRequest,
                            placeholder = coverPlaceholder,
                            contentDescription = recipe.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = recipe.title.ifBlank { AppLocaleManager.tr("Черновик заметки", "Note Draft") },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        Spacer(modifier = Modifier.width(6.dp))

                        RecipeStatusChip(status = recipe.status)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    TimeAndCountBadge(
                        totalMinutes = itemUiModel.totalTimeMinutes,
                        ingredientsCount = itemUiModel.ingredientsCount
                    )
                }
            }

            if (recipe.postCookNote.isNotBlank() && recipe.status == RecipeEntity.STATUS_NEEDS_WORK) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Outlined.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${AppLocaleManager.tr("К доработке:", "Needs Improvement:")} ${recipe.postCookNote}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Tags flow
            if (itemUiModel.formattedTags.isNotEmpty() || !recipe.cloudAccessCode.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemUiModel.formattedTags.forEach { tagName ->
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "#$tagName",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (!recipe.cloudAccessCode.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${AppLocaleManager.tr("Код:", "Code:")} ${recipe.cloudAccessCode}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onFavoriteToggle) {
                        Icon(
                            imageVector = if (recipe.isFavorite) Icons.Default.Star else Icons.Outlined.Star,
                            contentDescription = AppLocaleManager.tr("Избранное", "Favorite"),
                            tint = if (recipe.isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.cookinTogglePop(recipe.isFavorite)
                        )
                    }
                    IconButton(onClick = onCartToggle) {
                        Icon(
                            imageVector = if (recipe.isInCart) Icons.Default.ShoppingCart else Icons.Outlined.ShoppingCart,
                            contentDescription = AppLocaleManager.tr("Корзина", "Cart"),
                            tint = if (recipe.isInCart) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.cookinTogglePop(recipe.isInCart)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Button(
                        onClick = onCookClick,
                        modifier = modifierForCookButton,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isNothingTheme) NdTokens.AccentRed else MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(AppLocaleManager.tr("Готовить", "Cook"), fontWeight = FontWeight.Bold)
                    }

                    Box {
                        IconButton(onClick = { menuLoaded = true; showMenu = true }) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = AppLocaleManager.tr("Действия", "Actions"),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (menuLoaded || showMenu) {
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (recipe.cloudId.isNullOrBlank())
                                            AppLocaleManager.tr("Поделиться", "Share")
                                        else
                                            AppLocaleManager.tr("Облако / Поделиться", "Cloud / Share")
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        if (recipe.cloudId.isNullOrBlank()) Icons.Outlined.Share else Icons.Default.Cloud,
                                        contentDescription = null,
                                        tint = if (recipe.cloudId.isNullOrBlank()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    onShareClick()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(AppLocaleManager.tr("В подборку", "Add to collection")) },
                                leadingIcon = { Icon(Icons.Outlined.CollectionsBookmark, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onAddToCollectionClick()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(AppLocaleManager.tr("Редактировать", "Edit")) },
                                leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onEditClick()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(AppLocaleManager.tr("Печать A4", "Print A4")) },
                                leadingIcon = { Icon(Icons.Outlined.Print, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    RecipePrintHelper.printRecipe(context, itemUiModel.recipeWithDetails, recipe.baseServings, isEcoMode = true)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(AppLocaleManager.tr("Удалить", "Delete"), color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    showMenu = false
                                    onDeleteClick()
                                }
                            )
                        }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecipeGridCardItem(
    itemUiModel: com.aetnox.cooking.ui.viewmodel.RecipeItemUiModel,
    onCardClick: () -> Unit,
    onCookClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onShareClick: () -> Unit,
    onFavoriteToggle: () -> Unit,
    onCartToggle: () -> Unit = {},
    onAddToCollectionClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    onOpenMedia: (String) -> Unit = {}
) {
    val recipeWithDetails = itemUiModel.recipeWithDetails
    val recipe = recipeWithDetails.recipe
    val coverUri = itemUiModel.coverUri
    val context = LocalContext.current
    var showMenu by remember { mutableStateOf(false) }
    var menuLoaded by remember { mutableStateOf(false) }

    com.aetnox.cooking.ui.component.AdaptiveCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onCardClick
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .clip(RoundedCornerShape(topStart = NdTokens.CardRadius, topEnd = NdTokens.CardRadius))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (!coverUri.isNullOrBlank()) {
                    val coverRequest = remember(coverUri) {
                        coil.request.ImageRequest.Builder(context.applicationContext)
                            .data(coverUri)
                            .crossfade(true)
                            .allowRgb565(true)
                            .build()
                    }
                    AsyncImage(
                        model = coverRequest,
                        contentDescription = recipe.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable { onOpenMedia(coverUri) }
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.RestaurantMenu,
                            contentDescription = null,
                            modifier = Modifier.size(42.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        )
                    }
                }

                // Top Left: Status Chip
                Box(
                    modifier = Modifier
                        .padding(6.dp)
                        .align(Alignment.TopStart)
                ) {
                    RecipeStatusChip(status = recipe.status)
                }

                // Top Right: Favorite Star, Cart & More Options Overflow
                val gridHaptics = androidx.compose.ui.platform.LocalHapticFeedback.current
                val favSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                val favPress = com.aetnox.cooking.ui.theme.rememberExpressivePress(favSource, true, CircleShape, pressedCornerRadius = 9.dp, pressedScale = 0.90f)
                val menuSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                val menuPress = com.aetnox.cooking.ui.theme.rememberExpressivePress(menuSource, true, CircleShape, pressedCornerRadius = 9.dp, pressedScale = 0.90f)
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = favPress.shape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .size(32.dp)
                            .then(favPress.modifier)
                            .clip(favPress.shape)
                            .clickable(
                                interactionSource = favSource,
                                indication = androidx.compose.foundation.LocalIndication.current
                            ) {
                                gridHaptics.performHapticFeedback(com.aetnox.cooking.ui.theme.CookinHaptic.Tap)
                                onFavoriteToggle()
                            }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (recipe.isFavorite) Icons.Default.Star else Icons.Outlined.Star,
                                contentDescription = AppLocaleManager.tr("Избранное", "Favorite"),
                                tint = if (recipe.isFavorite) Color(0xFFFFB800) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                modifier = Modifier.size(16.dp).cookinTogglePop(recipe.isFavorite)
                            )
                        }
                    }

                    Box {
                        Surface(
                            shape = menuPress.shape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .size(32.dp)
                                .then(menuPress.modifier)
                                .clip(menuPress.shape)
                                .clickable(
                                    interactionSource = menuSource,
                                    indication = androidx.compose.foundation.LocalIndication.current
                                ) {
                                    gridHaptics.performHapticFeedback(com.aetnox.cooking.ui.theme.CookinHaptic.Tap)
                                    menuLoaded = true
                                    showMenu = true
                                }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = AppLocaleManager.tr("Действия", "Actions"),
                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        if (menuLoaded || showMenu) {
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (recipe.isInCart) AppLocaleManager.tr("Удалить из корзины", "Remove from cart") else AppLocaleManager.tr("В корзину", "Add to cart")) },
                                leadingIcon = { Icon(Icons.Outlined.ShoppingCart, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onCartToggle()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(AppLocaleManager.tr("В подборку", "Add to collection")) },
                                leadingIcon = { Icon(Icons.Outlined.CollectionsBookmark, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onAddToCollectionClick()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(AppLocaleManager.tr("Редактировать", "Edit")) },
                                leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onEditClick()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (recipe.cloudId.isNullOrBlank())
                                            AppLocaleManager.tr("Поделиться", "Share")
                                        else
                                            AppLocaleManager.tr("Облако / Поделиться", "Cloud / Share")
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        if (recipe.cloudId.isNullOrBlank()) Icons.Outlined.Share else Icons.Default.Cloud,
                                        contentDescription = null,
                                        tint = if (recipe.cloudId.isNullOrBlank()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    onShareClick()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(AppLocaleManager.tr("Печать A4", "Print A4")) },
                                leadingIcon = { Icon(Icons.Outlined.Print, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    RecipePrintHelper.printRecipe(context, recipeWithDetails, recipe.baseServings, isEcoMode = true)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(AppLocaleManager.tr("Удалить", "Delete"), color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    showMenu = false
                                    onDeleteClick()
                                }
                            )
                        }
                        }
                    }
                }

                // Bottom Left on Image: 5-Dot Matrix Rating Scale
                if (recipe.rating > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            com.aetnox.cooking.ui.component.DotRatingBar(
                                rating = recipe.rating,
                                dotSize = 8.dp
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
            ) {
                Text(
                    text = recipe.title.ifBlank { AppLocaleManager.tr("Черновик", "Draft") },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )

                Spacer(modifier = Modifier.height(4.dp))

                val totalTime = itemUiModel.totalTimeMinutes
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (totalTime > 0) "$totalTime ${AppLocaleManager.tr("мин", "min")}" else "${itemUiModel.ingredientsCount} ${AppLocaleManager.tr("ингред.", "ingred.")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (recipe.isInCart) {
                            Icon(
                                Icons.Default.ShoppingCart,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (totalTime > 0) {
                            Text(
                                text = "${itemUiModel.ingredientsCount} ${AppLocaleManager.tr("ингред.", "ingred.")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Needs Work Note Banner
                if (recipe.postCookNote.isNotBlank() && recipe.status == RecipeEntity.STATUS_NEEDS_WORK) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Outlined.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = recipe.postCookNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Tags & Cloud Access Code Flow
                if (itemUiModel.formattedTags.isNotEmpty() || !recipe.cloudAccessCode.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        itemUiModel.formattedTags.take(2).forEach { tagName ->
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "#$tagName",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = androidx.compose.ui.unit.TextUnit(9f, androidx.compose.ui.unit.TextUnitType.Sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (!recipe.cloudAccessCode.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondaryContainer)
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = recipe.cloudAccessCode ?: "",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = androidx.compose.ui.unit.TextUnit(9f, androidx.compose.ui.unit.TextUnitType.Sp),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Actions Bar: Hero Cook Button stretched across width
                Button(
                    onClick = onCookClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isNothingTheme) NdTokens.AccentRed else MaterialTheme.colorScheme.primary
                    ),
                    contentPadding = PaddingValues(vertical = 6.dp, horizontal = 8.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        AppLocaleManager.tr("Готовить", "Cook"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun ShareRecipeDialog(
    recipeWithDetails: RecipeWithDetails,
    viewModel: RecipeListViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var isUploading by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(AppLocaleManager.tr("Поделиться рецептом", "Share recipe"), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "«${recipeWithDetails.recipe.title}»",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = AppLocaleManager.tr("Выберите удобный способ отправки:", "Choose transfer method:"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                com.aetnox.cooking.ui.component.AdaptiveCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val text = RecipeExporter.formatHumanReadableText(recipeWithDetails)
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, recipeWithDetails.recipe.title)
                                putExtra(Intent.EXTRA_TEXT, text)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, AppLocaleManager.tr("Отправить рецепт текстом", "Share recipe text")))
                            onDismiss()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Chat, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(AppLocaleManager.tr("Текстом (для сообщений и заметок)", "As Text (for messages & notes)"), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Text(AppLocaleManager.tr("Красивый читаемый текст с ингредиентами и шагами", "Formatted readable text with ingredients & steps"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                com.aetnox.cooking.ui.component.AdaptiveCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val fileUri = RecipeExporter.createRecipeShareFileUri(context, recipeWithDetails)
                            if (fileUri != null) {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_STREAM, fileUri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, AppLocaleManager.tr("Отправить файл рецепта", "Share recipe file")))
                            } else {
                                Toast.makeText(context, AppLocaleManager.tr("Не удалось создать файл рецепта", "Failed to create recipe file"), Toast.LENGTH_SHORT).show()
                            }
                            onDismiss()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.FolderZip, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(AppLocaleManager.tr("Файлом рецепта .json (100% точность)", "As .json File (100% precision)"), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Text(AppLocaleManager.tr("Передать файл другому пользователю приложения Cooking с сохранением всех деталей", "Send file to another Cooking app user with all details preserved"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                // Cloud Operations (Part 5)
                val currentCloudId = recipeWithDetails.recipe.cloudId
                val currentAccessCode = recipeWithDetails.recipe.cloudAccessCode
                var isPrivateUpload by remember { mutableStateOf(false) }
                var showDeleteCloudConfirm by remember { mutableStateOf(false) }
                var isCurrentlyPublic by remember { mutableStateOf(true) }
                var isCheckingStatus by remember { mutableStateOf(false) }

                LaunchedEffect(currentCloudId) {
                    if (!currentCloudId.isNullOrBlank()) {
                        isCheckingStatus = true
                        val myRecipes = viewModel.repository.listMyRecipes().getOrNull()?.recipes
                        val match = myRecipes?.find { it.recipeId == currentCloudId }
                        if (match != null) {
                            isCurrentlyPublic = match.isPublic
                        }
                        isCheckingStatus = false
                    }
                }

                if (currentCloudId.isNullOrBlank()) {
                    // Recipe is not in cloud yet
                    com.aetnox.cooking.ui.component.AdaptiveCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .expressivePress(pressedScale = 0.97f, enabled = !isUploading)
                                    .clickable(enabled = !isUploading) {
                                        isUploading = true
                                        viewModel.uploadRecipeToCloud(
                                            context = context,
                                            recipeId = recipeWithDetails.recipe.id,
                                            isPublic = !isPrivateUpload,
                                            onSuccess = { cloudId, accessCode ->
                                                isUploading = false
                                                val copyText = accessCode ?: cloudId
                                                clipboardManager.setText(AnnotatedString(copyText))
                                                val msg = if (accessCode != null) {
                                                    AppLocaleManager.tr("Приватный рецепт загружен! Код доступа скопирован: $accessCode", "Private recipe uploaded! Access code copied: $accessCode")
                                                } else {
                                                    AppLocaleManager.tr("Публичный рецепт загружен! ID скопирован: $cloudId", "Public recipe uploaded! ID copied: $cloudId")
                                                }
                                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                                onDismiss()
                                            },
                                            onError = { err ->
                                                isUploading = false
                                                Toast.makeText(context, "${AppLocaleManager.tr("Ошибка загрузки:", "Upload error:")} $err", Toast.LENGTH_LONG).show()
                                            }
                                        )
                                    },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isUploading) {
                                    com.aetnox.cooking.ui.theme.CookinLoadingIndicator(modifier = Modifier.size(24.dp))
                                } else {
                                    Icon(Icons.Default.Upload, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isPrivateUpload) AppLocaleManager.tr("Выложить по коду (Скрытый)", "Upload via code (Unlisted)") else AppLocaleManager.tr("Выложить в облако (Публичный)", "Upload to Cloud (Public)"),
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = if (isPrivateUpload) AppLocaleManager.tr("Доступ будет только у обладателей 10-значного кода", "Accessible only with 10-digit access code") else AppLocaleManager.tr("Рецепт появится в общем каталоге сообщества", "Recipe will appear in public community catalog"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = AppLocaleManager.tr("Сделать доступным только по коду", "Make private via access code"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Switch(
                                    checked = isPrivateUpload,
                                    onCheckedChange = { isPrivateUpload = it }
                                )
                            }
                        }
                    }
                } else {
                    // Recipe already published in cloud
                    com.aetnox.cooking.ui.component.AdaptiveCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = AppLocaleManager.tr("Статус в облаке:", "Cloud Status:"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = if (isCurrentlyPublic) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = if (isCurrentlyPublic) AppLocaleManager.tr("ПУБЛИЧНЫЙ", "PUBLIC") else AppLocaleManager.tr("ПО КОДУ", "UNLISTED"),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isCurrentlyPublic) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            if (!currentAccessCode.isNullOrBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${AppLocaleManager.tr("Код:", "Code:")} $currentAccessCode",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                    )
                                    TextButton(
                                        onClick = {
                                            clipboardManager.setText(AnnotatedString(currentAccessCode))
                                            Toast.makeText(context, AppLocaleManager.tr("Код доступа скопирован: $currentAccessCode", "Access code copied: $currentAccessCode"), Toast.LENGTH_SHORT).show()
                                        },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(AppLocaleManager.tr("Копировать код / ссылку", "Copy code / link"), style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = AppLocaleManager.tr("Публичный доступ", "Public access"),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Switch(
                                    checked = isCurrentlyPublic,
                                    enabled = !isCheckingStatus,
                                    onCheckedChange = { newPublic ->
                                        viewModel.changeRecipeCloudVisibility(
                                            recipeId = recipeWithDetails.recipe.id,
                                            cloudId = currentCloudId,
                                            isPublic = newPublic,
                                            onSuccess = {
                                                isCurrentlyPublic = newPublic
                                                Toast.makeText(context, AppLocaleManager.tr("Видимость изменена", "Visibility changed"), Toast.LENGTH_SHORT).show()
                                            },
                                            onError = { err ->
                                                Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                            }
                                        )
                                    }
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        isUploading = true
                                        viewModel.uploadRecipeToCloud(
                                            context = context,
                                            recipeId = recipeWithDetails.recipe.id,
                                            isPublic = isCurrentlyPublic,
                                            onSuccess = { _, _ ->
                                                isUploading = false
                                                Toast.makeText(context, AppLocaleManager.tr("Версия в облаке обновлена!", "Cloud version updated!"), Toast.LENGTH_SHORT).show()
                                                onDismiss()
                                            },
                                            onError = { err ->
                                                isUploading = false
                                                Toast.makeText(context, "${AppLocaleManager.tr("Ошибка обновления:", "Update error:")} $err", Toast.LENGTH_LONG).show()
                                            }
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                    enabled = !isUploading
                                ) {
                                    if (isUploading) {
                                        com.aetnox.cooking.ui.theme.CookinLoadingIndicator(modifier = Modifier.size(16.dp))
                                    } else {
                                        Text(AppLocaleManager.tr("Обновить в облаке", "Update in cloud"), style = MaterialTheme.typography.labelSmall)
                                    }
                                }

                                OutlinedButton(
                                    onClick = { showDeleteCloudConfirm = true },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(AppLocaleManager.tr("Удалить с сервера", "Delete from server"), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                if (showDeleteCloudConfirm) {
                    AlertDialog(
                        onDismissRequest = { showDeleteCloudConfirm = false },
                        title = { Text(AppLocaleManager.tr("Удалить из облака?", "Delete from cloud?"), fontWeight = FontWeight.Bold) },
                        text = {
                            Text(
                                AppLocaleManager.tr(
                                    "Удалить рецепт из облака? Локальная копия на телефоне останется в вашей библиотеке.",
                                    "Delete recipe from cloud? Local copy on phone remains intact in your library."
                                )
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    showDeleteCloudConfirm = false
                                    currentCloudId?.let { cId ->
                                        viewModel.deleteRecipeFromCloud(
                                            recipeId = recipeWithDetails.recipe.id,
                                            cloudId = cId,
                                            onSuccess = {
                                                Toast.makeText(context, AppLocaleManager.tr("Рецепт удалён из облака", "Recipe deleted from cloud"), Toast.LENGTH_SHORT).show()
                                                onDismiss()
                                            },
                                            onError = { err ->
                                                Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                            }
                                        )
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text(AppLocaleManager.tr("Удалить с сервера", "Delete from server"))
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showDeleteCloudConfirm = false }) {
                                Text(AppLocaleManager.tr("Отмена", "Cancel"))
                            }
                        }
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(AppLocaleManager.tr("Закрыть", "Close"))
            }
        }
    )
}

@Composable
fun AiSearchTab(
    uiState: RecipeListUiState,
    viewModel: RecipeListViewModel,
    onOpenLocalRecipe: (Long, String?) -> Unit,
    onOpenCloudRecipe: (String) -> Unit
) {
    val context = LocalContext.current
    val windowLayout = com.aetnox.cooking.ui.theme.LocalCookinWindowLayout.current
    var inputQuery by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) {
        viewModel.initSessionObserver(context)
    }

    CookinCenteredScreenBox(maxWidth = 760.dp) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = NdTokens.ScreenPadding)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            com.aetnox.cooking.ui.component.NDSectionTitle(AppLocaleManager.tr("ИИ-поиск", "AI Search"))
            com.aetnox.cooking.ui.component.NDSquareIcon(
                icon = Icons.Outlined.Delete,
                contentDescription = AppLocaleManager.tr("Очистить чат", "Clear chat"),
                onClick = { viewModel.clearAiSearch() },
                size = NdTokens.CompactTouch
            )
        }

        // Search Intent: Dish Search vs Generate Menu
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            com.aetnox.cooking.ui.component.AdaptiveFilterPill(
                selected = uiState.aiSearchIntent == "search",
                onClick = { viewModel.setAiSearchIntent("search") },
                label = { Text(AppLocaleManager.tr("Поиск блюд", "Dish Search"), style = MaterialTheme.typography.labelSmall) }
            )
            com.aetnox.cooking.ui.component.AdaptiveFilterPill(
                selected = uiState.aiSearchIntent == "menu",
                onClick = { viewModel.setAiSearchIntent("menu") },
                label = { Text(AppLocaleManager.tr("Собрать меню", "Generate Menu"), style = MaterialTheme.typography.labelSmall) }
            )
        }

        // Scope selection
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            com.aetnox.cooking.ui.component.AdaptiveFilterPill(
                selected = uiState.aiSearchScope == "all",
                onClick = { viewModel.setAiSearchScope("all") },
                label = { Text(AppLocaleManager.tr("Везде", "Everywhere"), style = MaterialTheme.typography.labelSmall) }
            )
            com.aetnox.cooking.ui.component.AdaptiveFilterPill(
                selected = uiState.aiSearchScope == "local",
                onClick = { viewModel.setAiSearchScope("local") },
                label = { Text(AppLocaleManager.tr("На телефоне", "On Device"), style = MaterialTheme.typography.labelSmall) }
            )
            com.aetnox.cooking.ui.component.AdaptiveFilterPill(
                selected = uiState.aiSearchScope == "cloud",
                onClick = { viewModel.setAiSearchScope("cloud") },
                label = { Text(AppLocaleManager.tr("В облаке", "In Cloud"), style = MaterialTheme.typography.labelSmall) }
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Mode selection
        val singleCost = uiState.getSingleSearchCostForecast()
        val twoPhaseCost = uiState.getTwoPhaseSearchCostForecast()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            com.aetnox.cooking.ui.component.AdaptiveFilterPill(
                selected = uiState.aiSearchMode == "auto",
                onClick = { viewModel.setAiSearchMode("auto") },
                label = { Text(AppLocaleManager.tr("Авто", "Auto"), style = MaterialTheme.typography.labelSmall) }
            )
            com.aetnox.cooking.ui.component.AdaptiveFilterPill(
                selected = uiState.aiSearchMode == "two_phase",
                onClick = { viewModel.setAiSearchMode("two_phase") },
                label = { Text("${AppLocaleManager.tr("Двухфазный", "Two-phase")} (${FormatUtils.formatVitaminAi(twoPhaseCost, short = true)})", style = MaterialTheme.typography.labelSmall) }
            )
            com.aetnox.cooking.ui.component.AdaptiveFilterPill(
                selected = uiState.aiSearchMode == "single",
                onClick = { viewModel.setAiSearchMode("single") },
                label = { Text("${AppLocaleManager.tr("Обычный", "Standard")} (${FormatUtils.formatVitaminAi(singleCost, short = true)})", style = MaterialTheme.typography.labelSmall) }
            )
        }

        // Plan info
        uiState.aiSearchPlanInfo?.let { plan ->
            val hasKeywords = plan.keywords.isNotEmpty()
            val hasIngredients = plan.ingredients.isNotEmpty()
            val hasTime = plan.maxMinutes != null || plan.minMinutes != null

            if (hasKeywords || hasIngredients || hasTime) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = if (isNothingTheme) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text(
                            text = AppLocaleManager.tr("Условия поиска из диалога:", "Search conditions from chat:"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            plan.keywords.forEach { kw ->
                                com.aetnox.cooking.ui.component.NDTag(text = kw)
                            }
                            plan.ingredients.forEach { ing ->
                                com.aetnox.cooking.ui.component.NDTag(text = ing)
                            }
                            plan.maxMinutes?.let { maxM ->
                                com.aetnox.cooking.ui.component.NDTag(text = "≤ $maxM ${AppLocaleManager.tr("мин", "min")}")
                            }
                            plan.minMinutes?.let { minM ->
                                com.aetnox.cooking.ui.component.NDTag(text = "≥ $minM ${AppLocaleManager.tr("мин", "min")}")
                            }
                        }
                    }
                }
            }
        }

        if (uiState.aiSearchError != null) {
            com.aetnox.cooking.ui.component.NDBanner(
                text = uiState.aiSearchError ?: "",
                accent = true,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            )
        }

        val chatListState = rememberLazyListState()

        LaunchedEffect(uiState.aiSearchMessages.size, uiState.aiSearchResults.size, uiState.isAiSearching) {
            val total = chatListState.layoutInfo.totalItemsCount
            if (total > 0) {
                val lastVisible = chatListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                if (total - 1 - lastVisible > 3) chatListState.scrollToItem(total - 1)
                else chatListState.animateScrollToItem(total - 1)
            }
        }

        LazyColumn(
            state = chatListState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            if (uiState.aiSearchMessages.isEmpty() && uiState.aiSearchResults.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = AppLocaleManager.tr("Умный ИИ-поиск", "Smart AI Search"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = AppLocaleManager.tr(
                                    "Напишите свои пожелания, например: Ужин до 30 минут без духовки, есть грибы и сметана",
                                    "Type what you would like to cook, e.g.: Dinner under 30 minutes no oven, have mushrooms and sour cream"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            }

            itemsIndexed(uiState.aiSearchMessages) { cookinIdx, msg ->
Box(modifier = cookinAnimateItem(withPlacement = false, withFadeIn = false).cookinStaggeredEntrance(0)) {
                val isUser = msg.role == "user"
                val bubbleColor = if (isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
                val textColor = if (isUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = bubbleColor,
                        contentColor = textColor,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = msg.content,
                            color = textColor,
                            modifier = Modifier.padding(10.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }}

            if (uiState.isAiSearching) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(8.dp)
                    ) {
                        com.aetnox.cooking.ui.theme.CookinLoadingIndicator(modifier = Modifier.size(20.dp))
                        Text(
                            AppLocaleManager.tr("ИИ подбирает подходящие рецепты...", "AI is selecting matching recipes..."),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (uiState.aiSearchResults.isNotEmpty() || uiState.aiSearchSideRecommendations.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (uiState.aiSearchIntent == "menu") AppLocaleManager.tr("Составленное меню:", "Generated Menu:") else AppLocaleManager.tr("Рекомендованные варианты:", "Recommended options:"),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall
                        )
                        OutlinedButton(
                            onClick = {
                                viewModel.saveAiSearchResultsAsCollection { colName ->
                                    android.widget.Toast.makeText(
                                        context,
                                        AppLocaleManager.tr("Меню сохранено в подборку «$colName»", "Menu saved to collection «$colName»"),
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(AppLocaleManager.tr("В подборку", "To collection"), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                itemsIndexed(uiState.aiSearchResults) { cookinIdx, result ->
Box(modifier = cookinAnimateItem(withPlacement = false, withFadeIn = false).cookinStaggeredEntrance(0)) {
                    val isHintOrSide = result.source == "hint" || result.tags.any {
                        it.contains("гарнир", ignoreCase = true) ||
                        it.contains("напиток", ignoreCase = true) ||
                        it.contains("чай", ignoreCase = true) ||
                        it.contains("подсказка", ignoreCase = true) ||
                        it.contains("side", ignoreCase = true) ||
                        it.contains("beverage", ignoreCase = true)
                    }
                    val isLocal = result.source == "local"
                    com.aetnox.cooking.ui.component.AdaptiveCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .expressivePress(pressedScale = 0.97f, enabled = !isHintOrSide)
                            .clickable(enabled = !isHintOrSide) {
                                if (isLocal) {
                                    val localId = result.id.toLongOrNull() ?: 0L
                                    onOpenLocalRecipe(localId, result.title)
                                } else {
                                    onOpenCloudRecipe(result.id)
                                }
                            }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = result.title,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                com.aetnox.cooking.ui.component.NDTag(
                                    text = when {
                                        isHintOrSide -> AppLocaleManager.tr("Гарнир / Напиток", "Side / Beverage")
                                        isLocal -> AppLocaleManager.tr("Локальный", "Local")
                                        else -> AppLocaleManager.tr("Облако", "Cloud")
                                    }
                                )
                            }
                            if (result.minutes > 0) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${result.minutes} ${AppLocaleManager.tr("мин", "min")}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (result.reason.isNotBlank()) {
                                Text(
                                    text = result.reason,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }
                }}

                if (uiState.aiSearchSideRecommendations.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = AppLocaleManager.tr("Дополнительные рекомендации:", "Side recommendations:"),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    itemsIndexed(uiState.aiSearchSideRecommendations) { cookinIdx, side ->
Box(modifier = cookinAnimateItem(withPlacement = false, withFadeIn = false).cookinStaggeredEntrance(0)) {
                        com.aetnox.cooking.ui.component.AdaptiveCard(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = side.title,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyLarge,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    val catText = when (side.category) {
                                        "sauce" -> AppLocaleManager.tr("Соус", "Sauce")
                                        "drink" -> AppLocaleManager.tr("Напиток", "Drink")
                                        else -> AppLocaleManager.tr("Гарнир", "Side")
                                    }
                                    com.aetnox.cooking.ui.component.NDTag(text = catText)
                                }
                                if (side.description.isNotBlank()) {
                                    Text(
                                        text = side.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                        }
                    }}
                }
            }
        }

        val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val netImePadding = if (imeBottom > navBottom) {
            if (windowLayout.useNavRail) (imeBottom - navBottom).coerceAtLeast(0.dp)
            else (imeBottom - navBottom - 56.dp).coerceAtLeast(0.dp)
        } else 0.dp
        val inputBottomRest = if (windowLayout.useNavRail) 12.dp else 96.dp

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .padding(bottom = netImePadding + inputBottomRest),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            com.aetnox.cooking.ui.component.AdaptiveTextField(
                value = inputQuery,
                onValueChange = { inputQuery = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text(AppLocaleManager.tr("Ингредиенты, время, диета...", "Ingredients, cook time, diet...")) },
                singleLine = true
            )

            IconButton(
                onClick = {
                    if (inputQuery.isNotBlank()) {
                        val textToSend = inputQuery
                        inputQuery = ""
                        viewModel.sendAiSearchQuery(context, textToSend)
                    }
                },
                enabled = !uiState.isAiSearching && inputQuery.isNotBlank(),
                modifier = Modifier.size(NdTokens.CompactTouch)
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = AppLocaleManager.tr("Отправить", "Send"))
            }
        }
    }
    }
}

@Composable
fun AiSearchDialog(
    uiState: RecipeListUiState,
    viewModel: RecipeListViewModel,
    onDismiss: () -> Unit,
    onOpenLocalRecipe: (Long, String?) -> Unit,
    onOpenCloudRecipe: (String) -> Unit
) {
    AiSearchTab(
        uiState = uiState,
        viewModel = viewModel,
        onOpenLocalRecipe = onOpenLocalRecipe,
        onOpenCloudRecipe = onOpenCloudRecipe
    )
}

@Composable
fun CreateCollectionDialog(
    repository: com.aetnox.cooking.data.repository.RecipeRepository,
    onDismiss: () -> Unit,
    onCollectionCreated: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var newTitle by remember { mutableStateOf("") }
    var newDesc by remember { mutableStateOf("") }
    var newCoverUri by remember { mutableStateOf<String?>(null) }
    var isCreating by remember { mutableStateOf(false) }

    val photoPickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri: android.net.Uri? ->
        if (uri != null) {
            newCoverUri = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isCreating) onDismiss() },
        title = {
            Text(
                text = AppLocaleManager.tr("Новая подборка", "New Collection"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    label = { Text(AppLocaleManager.tr("Название подборки", "Collection Title")) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newDesc,
                    onValueChange = { newDesc = it },
                    label = { Text(AppLocaleManager.tr("Описание (опционально)", "Description (optional)")) },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (newCoverUri == null)
                            AppLocaleManager.tr("Обложка: не выбрана", "Cover: none")
                        else
                            AppLocaleManager.tr("Обложка: выбрана ✓", "Cover: set ✓"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { photoPickerLauncher.launch("image/*") },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(AppLocaleManager.tr("Выбрать", "Select"), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (newTitle.isNotBlank()) {
                        scope.launch {
                            isCreating = true
                            val newId = com.aetnox.cooking.data.entity.LocalCollectionEntity.generateCollectionId()
                            val entity = com.aetnox.cooking.data.entity.LocalCollectionEntity(
                                collectionId = newId,
                                title = newTitle.trim(),
                                description = newDesc.trim(),
                                coverUri = newCoverUri,
                                isCloud = false,
                                isPublic = false,
                                accessCode = null,
                                slug = "",
                                updatedAt = System.currentTimeMillis()
                            )
                            repository.saveLocalCollection(entity, emptyList<String>())
                            isCreating = false
                            onCollectionCreated(entity.collectionId)
                        }
                    }
                },
                enabled = newTitle.isNotBlank() && !isCreating,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isNothingTheme) NdTokens.AccentRed else MaterialTheme.colorScheme.primary,
                    contentColor = Color.White
                )
            ) {
                Text(
                    if (isCreating) AppLocaleManager.tr("Создание...", "Creating...") else AppLocaleManager.tr("Создать", "Create"),
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isCreating
            ) {
                Text(AppLocaleManager.tr("Отмена", "Cancel"))
            }
        }
    )
}

@Composable
private fun OfflineNoticeBanner() {
    val appContext = LocalContext.current.applicationContext
    val networkFlow = remember(appContext) {
        com.aetnox.cooking.data.remote.NetworkObserver.observeNetwork(appContext)
    }
    val isOnline by networkFlow.collectAsState(initial = true)
    var dismissOfflineNotice by remember { mutableStateOf(false) }

    if (!isOnline && !dismissOfflineNotice) {
        com.aetnox.cooking.ui.component.AdaptiveCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = AppLocaleManager.tr("Нет подключения к сети (Wi-Fi или сотовая связь отключены). Приложение работает автономно.", "No network connection (Wi-Fi or cellular disabled). App running in offline mode."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { dismissOfflineNotice = true }, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
