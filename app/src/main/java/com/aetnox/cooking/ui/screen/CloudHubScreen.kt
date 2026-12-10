package com.aetnox.cooking.ui.screen

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Bolt
import com.aetnox.cooking.ui.theme.AlertDialog
import com.aetnox.cooking.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import com.aetnox.cooking.ui.theme.IconButton
import androidx.compose.material3.MaterialTheme
import com.aetnox.cooking.ui.theme.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import com.aetnox.cooking.ui.theme.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import com.aetnox.cooking.ui.theme.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aetnox.cooking.data.remote.ApiException
import com.aetnox.cooking.data.remote.SessionManager
import com.aetnox.cooking.data.remote.UserSessionData
import com.aetnox.cooking.data.remote.model.AuthorCatalogItemDto
import com.aetnox.cooking.data.remote.model.CollectionDto
import com.aetnox.cooking.data.remote.model.PublicCollectionItemDto
import com.aetnox.cooking.data.remote.model.RecipeMeta
import com.aetnox.cooking.data.repository.RecipeRepository
import com.aetnox.cooking.ui.component.BatchActionMode
import com.aetnox.cooking.ui.component.CloudRatingCard
import com.aetnox.cooking.ui.component.CloudRecipePreviewDialog
import com.aetnox.cooking.ui.component.DotRatingBar
import com.aetnox.cooking.ui.component.MultiRecipeBatchDialog
import com.aetnox.cooking.ui.component.NDPill
import com.aetnox.cooking.ui.component.NotificationBellButton
import com.aetnox.cooking.ui.component.NotificationHistorySheet
import com.aetnox.cooking.ui.component.ServerStatusBanner
import com.aetnox.cooking.ui.theme.CookinCenteredContent
import com.aetnox.cooking.ui.theme.CookinCenteredScreenBox
import com.aetnox.cooking.ui.theme.LocalCookinWindowLayout
import com.aetnox.cooking.ui.theme.cookinCollapseOut
import com.aetnox.cooking.ui.theme.cookinExpandIn
import com.aetnox.cooking.ui.theme.isNothingTheme
import com.aetnox.cooking.ui.util.AppLocaleManager
import com.aetnox.cooking.ui.util.FormatUtils
import com.aetnox.cooking.ui.viewmodel.BackupViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.aetnox.cooking.ui.theme.cookinAnimateItem
import com.aetnox.cooking.ui.theme.cookinStaggeredEntrance
import androidx.compose.foundation.lazy.itemsIndexed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloudHubScreen(
    onNavigateBack: () -> Unit,
    context: Context = LocalContext.current,
    backupViewModel: BackupViewModel,
    repository: RecipeRepository,
    onNavigateToAuthor: (String) -> Unit = {},
    onNavigateToCollection: (String, String?) -> Unit = { _, _ -> },
    onNavigateToRecipe: (Long) -> Unit = {},
    onNavigateToFavoriteAuthors: () -> Unit = {},
    onDownloadRecipeSuccess: (Long) -> Unit = {}
) {
    val uiState by backupViewModel.uiState.collectAsState()
    val userSession by SessionManager.getSessionFlow(context).collectAsState(initial = UserSessionData())
    val ratingsCache by repository.cloudRatings.collectAsState()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0: Catalog, 1: Collections, 2: Authors, 3: My Publications

    val tabState = androidx.compose.runtime.saveable.rememberSaveableStateHolder()

    // Preview Dialog State
    var previewRecipeId by rememberSaveable { mutableStateOf<String?>(null) }
    var showNotificationSheet by rememberSaveable { mutableStateOf(false) }

    val isNothingTheme = isNothingTheme

    val isSignedIn = userSession.isGoogleAccount || !userSession.googleEmail.isNullOrBlank()

    LaunchedEffect(Unit) {
        backupViewModel.initSessionObserver(context)
        backupViewModel.loadPublicCloudRecipes(context)
        val startup = com.aetnox.cooking.data.remote.AppStartupManager.startupState.value
        if (!startup.googleAuthEnabled && startup.configFetchFailed) {
            com.aetnox.cooking.data.remote.AppStartupManager.refreshAppConfig(context)
        }
    }

    LaunchedEffect(isSignedIn) {
        if (isSignedIn) {
            backupViewModel.loadMyCloudRecipes(context)
            backupViewModel.loadMyCloudCollections(context)
        }
    }

    Scaffold(
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp
            ) {
                CookinCenteredContent(maxWidth = 1120.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(onClick = onNavigateBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = AppLocaleManager.tr("Назад", "Back")
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Cloud,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                if (isNothingTheme) {
                                    Text(
                                        text = AppLocaleManager.tr("ОБЛАЧНЫЙ ХАБ", "CLOUD HUB"),
                                        style = TextStyle(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp,
                                            letterSpacing = 1.5.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else {
                                    Text(
                                        text = AppLocaleManager.tr("ОБЛАЧНЫЙ ХАБ", "CLOUD HUB"),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                val authorTag = when {
                                    userSession.authorSlug.isNotBlank() -> "@${userSession.authorSlug}"
                                    !userSession.googleEmail.isNullOrBlank() -> userSession.googleEmail!!
                                    isSignedIn -> AppLocaleManager.tr("Аккаунт Google", "Google Account")
                                    else -> AppLocaleManager.tr("Гость", "Guest")
                                }
                                if (authorTag.isNotBlank()) {
                                    Text(
                                        text = authorTag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSignedIn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("indicator_601")
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            NotificationBellButton(
                                onClick = { showNotificationSheet = true },
                                size = 34.dp
                            )

                            // Quota Indicator (Vitamin AI)
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                                modifier = Modifier.testTag("indicator_602")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Bolt,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${AppLocaleManager.tr("Баланс:", "Balance:")} ${FormatUtils.formatVitaminAi(uiState.userSession.aiRequestsRemaining, short = true)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    // 4 Tabs: Catalog, Collections, Authors, My Publications
                    val tabs = listOf(
                        AppLocaleManager.tr("Каталог", "Catalog"),
                        AppLocaleManager.tr("Подборки", "Collections"),
                        AppLocaleManager.tr("Авторы", "Authors"),
                        AppLocaleManager.tr("Моё", "My")
                    )

                    PrimaryTabRow(
                        selectedTabIndex = selectedTab,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("filter_601")
                    ) {
                        tabs.forEachIndexed { index, title ->
                            Tab(
                                selected = selectedTab == index,
                                onClick = {
                                    selectedTab = index
                                    if (index == 3 && (userSession.isGoogleAccount || !userSession.googleEmail.isNullOrBlank())) {
                                        backupViewModel.loadMyCloudRecipes(context)
                                        backupViewModel.loadMyCloudCollections(context)
                                    }
                                },
                                text = { Text(title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            CookinCenteredContent(maxWidth = 1120.dp) {
                ServerStatusBanner(onOpenMessages = { showNotificationSheet = true })
            }
            CookinCenteredScreenBox(
                maxWidth = 1120.dp,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                com.aetnox.cooking.ui.theme.CookinTabTransition(selectedTab, Modifier.fillMaxSize()) { targetTab ->
                    tabState.SaveableStateProvider(targetTab) {
                    when (targetTab) {
                        0 -> CatalogTab(
                            repository = repository,
                            ratingsCache = ratingsCache,
                            onOpenRecipePreview = { recipeId -> previewRecipeId = recipeId },
                            onNavigateToAuthor = onNavigateToAuthor
                        )
                        1 -> CollectionsTab(
                            repository = repository,
                            onNavigateToAuthor = onNavigateToAuthor,
                            onNavigateToCollection = onNavigateToCollection
                        )
                        2 -> AuthorsTab(
                            repository = repository,
                            onNavigateToAuthor = onNavigateToAuthor
                        )
                        3 -> MyPublicationsTab(
                            context = context,
                            backupViewModel = backupViewModel,
                            repository = repository,
                            userSession = userSession,
                            onDownloadRecipeSuccess = onDownloadRecipeSuccess
                        )
                    }
                }
            }
        }
        }
    }

    if (showNotificationSheet) {
        NotificationHistorySheet(onDismissRequest = { showNotificationSheet = false })
    }

    // Full Recipe Preview Dialog
    if (previewRecipeId != null) {
        CloudRecipePreviewDialog(
            recipeId = previewRecipeId!!,
            repository = repository,
            onDismiss = { previewRecipeId = null },
            onOpenLocalRecipe = { localId ->
                previewRecipeId = null
                onNavigateToRecipe(localId)
                onDownloadRecipeSuccess(localId)
            },
            onNavigateToAuthor = { slug ->
                previewRecipeId = null
                onNavigateToAuthor(slug)
            },
            onGoogleSignInRequest = {
                backupViewModel.signInWithGoogle(context, onError = { err ->
                    Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                })
            }
        )
    }
}

// ─── TAB 1: CATALOG (Рецепты сообщества) ───

@Composable
internal fun CatalogTab(
    repository: RecipeRepository,
    ratingsCache: Map<String, RecipeRepository.CloudRatingState>,
    onOpenRecipePreview: (String) -> Unit,
    onNavigateToAuthor: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val windowLayout = LocalCookinWindowLayout.current
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var recipes by remember { mutableStateOf<List<RecipeMeta>>(emptyList()) }
    var currentPage by remember { mutableIntStateOf(0) }
    var hasMore by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var showOpenByCodeDialog by rememberSaveable { mutableStateOf(false) }
    var translatedSearchLabel by remember { mutableStateOf<String?>(null) }
    var searchNeedsAiRetry by remember { mutableStateOf(false) }

    suspend fun loadFeed(page: Int, reset: Boolean = false, forceAi: Boolean = false) {
        isLoading = true
        val query = searchQuery.trim()
        val res = if (query.isNotBlank()) {
            repository.searchCloudRecipes(query, page, forceAiTranslation = forceAi)
        } else {
            repository.listPublicRecipes(page, 20)
        }

        res.onSuccess { resp ->
            val list = if (resp is com.aetnox.cooking.data.remote.model.RecipeSearchResponse) resp.results else (resp as com.aetnox.cooking.data.remote.model.RecipesListResponse).recipes
            recipes = (if (reset) list else recipes + list).distinctBy { it.recipeId }
            hasMore = if (resp is com.aetnox.cooking.data.remote.model.RecipeSearchResponse) resp.hasMore else (resp as com.aetnox.cooking.data.remote.model.RecipesListResponse).hasMore
            currentPage = page
            if (resp is com.aetnox.cooking.data.remote.model.RecipeSearchResponse) {
                translatedSearchLabel = resp.translatedQuery
                searchNeedsAiRetry = resp.translationNeedsAiRetry
            } else {
                translatedSearchLabel = null
                searchNeedsAiRetry = false
            }
        }.onFailure { err ->
            if (forceAi) {
                Toast.makeText(
                    context,
                    err.localizedMessage ?: AppLocaleManager.tr("Не удалось перевести запрос через ИИ", "AI query translation failed"),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
        isLoading = false
    }

    LaunchedEffect(Unit) {
        loadFeed(0, reset = true)
    }

    // Debounce search
    LaunchedEffect(searchQuery) {
        if (searchQuery.isBlank()) {
            translatedSearchLabel = null
            searchNeedsAiRetry = false
        }
        delay(380)
        currentPage = 0
        loadFeed(0, reset = true)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(AppLocaleManager.tr("Поиск рецептов сообщества...", "Search community recipes...")) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("input_601"),
                singleLine = true,
                shape = CircleShape
            )
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(
                onClick = { showOpenByCodeDialog = true },
                shape = CircleShape,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp)
            ) {
                Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(AppLocaleManager.tr("По коду", "By Code"), style = MaterialTheme.typography.labelSmall)
            }
        }

        AnimatedVisibility(
            visible = searchQuery.isNotBlank() && (translatedSearchLabel != null || searchNeedsAiRetry),
            enter = cookinExpandIn(),
            exit = cookinCollapseOut()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (translatedSearchLabel != null) {
                    Text(
                        text = AppLocaleManager.tr(
                            "Поиск по-английски: «$translatedSearchLabel»",
                            "Searching in English: \"$translatedSearchLabel\""
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else if (searchNeedsAiRetry) {
                    Text(
                        text = AppLocaleManager.tr(
                            "Локальный перевод не нашёл английский аналог",
                            "Local translator couldn't translate this query"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    NDPill(
                        text = AppLocaleManager.tr("Перевести через ИИ", "Translate with AI"),
                        drawableRes = com.aetnox.cooking.R.drawable.ic_mochi_ai,
                        filled = true,
                        small = true,
                        enabled = !isLoading,
                        onClick = { scope.launch { loadFeed(0, reset = true, forceAi = true) } }
                    )
                }
            }
        }

        if (isLoading && recipes.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                com.aetnox.cooking.ui.theme.CookinLoadingIndicator()
            }
        } else if (recipes.isEmpty()) {
            CloudEmptyState(
                icon = Icons.Default.Search,
                title = AppLocaleManager.tr("Рецепты не найдены", "No recipes found"),
                subtitle = AppLocaleManager.tr("Попробуйте изменить поисковый запрос или открыть рецепт по коду", "Try another search query or open recipe by code")
            )
        } else {
            val renderRecipeCard: @Composable (RecipeMeta, Modifier) -> Unit = { item, itemModifier ->
                Box(modifier = itemModifier) {
                    val cached = ratingsCache[item.recipeId]
                    val ratingAvg = cached?.ratingAvg ?: item.ratingAvg
                    val ratingCount = cached?.ratingCount ?: item.ratingCount

                    val myRating = cached?.myRating ?: item.myRating

                    com.aetnox.cooking.ui.component.AdaptiveCard(
                        onClick = { onOpenRecipePreview(item.recipeId) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )

                                if (myRating != null) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.padding(start = 6.dp)
                                    ) {
                                        Text(
                                            text = "★ $myRating",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            if (!item.authorSlug.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "@${item.authorSlug}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.clickable { onNavigateToAuthor(item.authorSlug) }
                                )
                            }

                            if (!item.tags.isNullOrEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = item.tags.joinToString(", "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (ratingAvg > 0.0) {
                                        DotRatingBar(
                                            rating = ratingAvg.roundToInt(),
                                            dotSize = 8.dp
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = String.format(java.util.Locale.US, "%.1f", ratingAvg),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (ratingCount > 0) {
                                            Text(
                                                text = " ($ratingCount)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = AppLocaleManager.tr("Без оценок", "No ratings"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Text(
                                    text = AppLocaleManager.tr("Просмотр ›", "Preview ›"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            if (windowLayout.isMediumOrWider) {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(minSize = windowLayout.listGridMinSize(320.dp)),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    gridItemsIndexed(recipes, key = { _, it -> it.recipeId }) { cookinIdx, item ->
                        renderRecipeCard(item, cookinAnimateItem(withPlacement = true, withFadeIn = false).cookinStaggeredEntrance(cookinIdx))
                    }
                    if (hasMore) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isLoading) {
                                    com.aetnox.cooking.ui.theme.CookinLoadingIndicator(modifier = Modifier.size(24.dp))
                                } else {
                                    OutlinedButton(
                                        onClick = { scope.launch { loadFeed(currentPage + 1) } },
                                        shape = CircleShape
                                    ) {
                                        Text(AppLocaleManager.tr("Загрузить ещё", "Load more"))
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    itemsIndexed(recipes, key = { _, it -> it.recipeId }) { cookinIdx, item ->
                        renderRecipeCard(item, cookinAnimateItem(withPlacement = true, withFadeIn = false).cookinStaggeredEntrance(cookinIdx))
                    }

                    if (hasMore) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isLoading) {
                                    com.aetnox.cooking.ui.theme.CookinLoadingIndicator(modifier = Modifier.size(24.dp))
                                } else {
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch { loadFeed(currentPage + 1) }
                                        },
                                        shape = CircleShape
                                    ) {
                                        Text(AppLocaleManager.tr("Загрузить ещё", "Load more"))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showOpenByCodeDialog) {
        OpenRecipeByCodeDialog(
            repository = repository,
            onDismiss = { showOpenByCodeDialog = false },
            onRecipeFound = { rId ->
                showOpenByCodeDialog = false
                onOpenRecipePreview(rId)
            }
        )
    }
}

// ─── TAB 2: COLLECTIONS (Подборки сообщества) ───

@Composable
internal fun CollectionsTab(
    repository: RecipeRepository,
    onNavigateToAuthor: (String) -> Unit,
    onNavigateToCollection: (String, String?) -> Unit
) {
    val scope = rememberCoroutineScope()
    val windowLayout = LocalCookinWindowLayout.current
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var collections by remember { mutableStateOf<List<PublicCollectionItemDto>>(emptyList()) }
    var currentPage by remember { mutableIntStateOf(0) }
    var hasMore by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var showOpenByCodeDialog by rememberSaveable { mutableStateOf(false) }

    suspend fun loadCollections(page: Int, reset: Boolean = false) {
        isLoading = true
        val res = repository.getPublicCollections(page = page, limit = 20, query = searchQuery.trim())
        res.onSuccess { resp ->
            collections = (if (reset) resp.collections else collections + resp.collections).distinctBy { it.collectionId }
            hasMore = resp.hasMore
            currentPage = page
        }
        isLoading = false
    }

    LaunchedEffect(Unit) {
        loadCollections(0, reset = true)
    }

    LaunchedEffect(searchQuery) {
        delay(380)
        currentPage = 0
        loadCollections(0, reset = true)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(AppLocaleManager.tr("Поиск публичных подборок...", "Search public collections...")) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                modifier = Modifier.weight(1f),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(
                onClick = { showOpenByCodeDialog = true },
                shape = RoundedCornerShape(12.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp)
            ) {
                Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(AppLocaleManager.tr("По коду", "By Code"), style = MaterialTheme.typography.labelSmall)
            }
        }

        if (isLoading && collections.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                com.aetnox.cooking.ui.theme.CookinLoadingIndicator()
            }
        } else if (collections.isEmpty()) {
            CloudEmptyState(
                icon = Icons.Default.Search,
                title = AppLocaleManager.tr("Подборки не найдены", "No collections found"),
                subtitle = AppLocaleManager.tr("В сообществе пока нет таких подборок или попробуйте код доступа", "No matching collections yet or try entering an access code")
            )
        } else {
            val renderCollectionCard: @Composable (PublicCollectionItemDto, Modifier) -> Unit = { col, itemModifier ->
                Box(modifier = itemModifier) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToCollection(col.collectionId, col.accessCode) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = col.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )

                            if (!col.authorSlug.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "@${col.authorSlug}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.clickable { onNavigateToAuthor(col.authorSlug) }
                                )
                            }

                            if (col.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = col.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = AppLocaleManager.tr("Блюд: ${col.recipeCount}", "Recipes: ${col.recipeCount}"),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (col.ratingAvg > 0.0) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        DotRatingBar(
                                            rating = col.ratingAvg.roundToInt(),
                                            dotSize = 8.dp
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = String.format(java.util.Locale.US, "%.1f", col.ratingAvg),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Text(
                                    text = AppLocaleManager.tr("Открыть ›", "Open ›"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            if (windowLayout.isMediumOrWider) {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(minSize = windowLayout.listGridMinSize(320.dp)),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    gridItemsIndexed(collections, key = { _, it -> it.collectionId }) { cookinIdx, col ->
                        renderCollectionCard(col, cookinAnimateItem(withPlacement = true, withFadeIn = false).cookinStaggeredEntrance(cookinIdx))
                    }
                    if (hasMore) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isLoading) {
                                    com.aetnox.cooking.ui.theme.CookinLoadingIndicator(modifier = Modifier.size(24.dp))
                                } else {
                                    OutlinedButton(
                                        onClick = { scope.launch { loadCollections(currentPage + 1) } },
                                        shape = CircleShape
                                    ) {
                                        Text(AppLocaleManager.tr("Загрузить ещё", "Load more"))
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    itemsIndexed(collections, key = { _, it -> it.collectionId }) { cookinIdx, col ->
                        renderCollectionCard(col, cookinAnimateItem(withPlacement = true, withFadeIn = false).cookinStaggeredEntrance(cookinIdx))
                    }

                    if (hasMore) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isLoading) {
                                    com.aetnox.cooking.ui.theme.CookinLoadingIndicator(modifier = Modifier.size(24.dp))
                                } else {
                                    OutlinedButton(
                                        onClick = { scope.launch { loadCollections(currentPage + 1) } },
                                        shape = CircleShape
                                    ) {
                                        Text(AppLocaleManager.tr("Загрузить ещё", "Load more"))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showOpenByCodeDialog) {
        OpenCollectionByCodeDialog(
            repository = repository,
            onDismiss = { showOpenByCodeDialog = false },
            onCollectionFound = { cId, code ->
                showOpenByCodeDialog = false
                onNavigateToCollection(cId, code)
            }
        )
    }
}

// ─── TAB 3: AUTHORS (Авторы) ───

@Composable
internal fun AuthorsTab(
    repository: RecipeRepository,
    onNavigateToAuthor: (String) -> Unit
) {
    val segmentState = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    var authorSegment by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(0) } // 0: All Authors (server), 1: Favorites (local)

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PrimaryTabRow(
            selectedTabIndex = authorSegment,
            modifier = Modifier.fillMaxWidth()
        ) {
            Tab(
                selected = authorSegment == 0,
                onClick = { authorSegment = 0 },
                text = { Text(AppLocaleManager.tr("Все авторы", "All Authors"), fontWeight = FontWeight.SemiBold) }
            )
            Tab(
                selected = authorSegment == 1,
                onClick = { authorSegment = 1 },
                text = { Text(AppLocaleManager.tr("Избранные", "Favorites"), fontWeight = FontWeight.SemiBold) }
            )
        }
        com.aetnox.cooking.ui.theme.CookinTabTransition(authorSegment, Modifier.weight(1f)) { segment ->
            segmentState.SaveableStateProvider(segment) {
                if (segment == 0) {
                    AllAuthorsSegment(repository, onNavigateToAuthor)
                } else {
                    FavoriteAuthorsSegment(repository, onNavigateToAuthor)
                }
            }
        }
    }
}

@Composable
internal fun AllAuthorsSegment(
    repository: RecipeRepository,
    onNavigateToAuthor: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val windowLayout = LocalCookinWindowLayout.current
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var authors by remember { mutableStateOf<List<AuthorCatalogItemDto>>(emptyList()) }
    val favoriteAuthors by repository.getAllFavoriteAuthors().collectAsState(initial = emptyList())
    val favoriteSlugs = favoriteAuthors.map { it.authorSlug }.toSet()
    var currentPage by remember { mutableIntStateOf(0) }
    var hasMore by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }

    suspend fun loadAuthors(page: Int, reset: Boolean = false) {
        isLoading = true

        // Favorites are observed continuously, including during interrupted transitions.

        val res = repository.getAuthors(page = page, limit = 20, query = searchQuery.trim())
        res.onSuccess { resp ->
            authors = (if (reset) resp.authors else authors + resp.authors).distinctBy { it.authorSlug }
            hasMore = resp.hasMore
            currentPage = page
        }
        isLoading = false
    }

    LaunchedEffect(Unit) {
        loadAuthors(0, reset = true)
    }

    LaunchedEffect(searchQuery) {
        delay(380)
        currentPage = 0
        loadAuthors(0, reset = true)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(AppLocaleManager.tr("Поиск автора по слагу...", "Search authors by slug...")) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        if (isLoading && authors.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                com.aetnox.cooking.ui.theme.CookinLoadingIndicator()
            }
        } else if (authors.isEmpty()) {
            CloudEmptyState(
                icon = Icons.Default.People,
                title = AppLocaleManager.tr("Авторы не найдены", "No authors found"),
                subtitle = AppLocaleManager.tr("Попробуйте другой запрос", "Try another search query")
            )
        } else {
            val renderAuthorCard: @Composable (AuthorCatalogItemDto, Modifier) -> Unit = { author, itemModifier ->
                Box(modifier = itemModifier) {
                    val isFav = favoriteSlugs.contains(author.authorSlug)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToAuthor(author.authorSlug) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = author.authorSlug.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "@${author.authorSlug}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = AppLocaleManager.tr(
                                        "Рецептов: ${author.publicRecipesCount} • Подборок: ${author.publicCollectionsCount}",
                                        "Recipes: ${author.publicRecipesCount} • Collections: ${author.publicCollectionsCount}"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                val ratingToShow = if (author.maxRecipeRating > 0.0) author.maxRecipeRating else author.avgRecipeRating
                                if (ratingToShow > 0.0) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        DotRatingBar(
                                            rating = ratingToShow.roundToInt(),
                                            dotSize = 8.dp
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "${String.format(java.util.Locale.US, "%.1f", ratingToShow)} (${author.totalRatingsCount})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = {
                                    scope.launch {
                                        repository.toggleFavoriteAuthor(author.authorSlug, author.authorSlug)
                                        // The favorites flow updates both author segments.
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (isFav) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    contentDescription = "Favorite",
                                    tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (windowLayout.isMediumOrWider) {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(minSize = windowLayout.listGridMinSize(300.dp)),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    gridItemsIndexed(authors, key = { _, it -> it.authorSlug }) { cookinIdx, author ->
                        renderAuthorCard(author, cookinAnimateItem(withPlacement = true, withFadeIn = false).cookinStaggeredEntrance(cookinIdx))
                    }
                    if (hasMore) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isLoading) {
                                    com.aetnox.cooking.ui.theme.CookinLoadingIndicator(modifier = Modifier.size(24.dp))
                                } else {
                                    OutlinedButton(
                                        onClick = { scope.launch { loadAuthors(currentPage + 1) } },
                                        shape = CircleShape
                                    ) {
                                        Text(AppLocaleManager.tr("Загрузить ещё", "Load more"))
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    itemsIndexed(authors, key = { _, it -> it.authorSlug }) { cookinIdx, author ->
                        renderAuthorCard(author, cookinAnimateItem(withPlacement = true, withFadeIn = false).cookinStaggeredEntrance(cookinIdx))
                    }

                    if (hasMore) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isLoading) {
                                    com.aetnox.cooking.ui.theme.CookinLoadingIndicator(modifier = Modifier.size(24.dp))
                                } else {
                                    OutlinedButton(
                                        onClick = { scope.launch { loadAuthors(currentPage + 1) } },
                                        shape = CircleShape
                                    ) {
                                        Text(AppLocaleManager.tr("Загрузить ещё", "Load more"))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun FavoriteAuthorsSegment(
    repository: RecipeRepository,
    onNavigateToAuthor: (String) -> Unit
) {
    val favorites by repository.getAllFavoriteAuthors().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val windowLayout = LocalCookinWindowLayout.current
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()

    if (favorites.isEmpty()) {
        CloudEmptyState(
            icon = Icons.Default.BookmarkBorder,
            title = AppLocaleManager.tr("Нет избранных авторов", "No favorite authors"),
            subtitle = AppLocaleManager.tr("Добавляйте авторов через каталог или их профиль", "Add authors from catalog or their profile")
        )
    } else {
        val renderFavAuthorCard: @Composable (com.aetnox.cooking.data.entity.FavoriteAuthorEntity, Modifier) -> Unit = { author, itemModifier ->
            Box(modifier = itemModifier) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToAuthor(author.authorSlug) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = author.authorSlug.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = author.displayName.ifBlank { "@${author.authorSlug}" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "@${author.authorSlug}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        IconButton(
                            onClick = {
                                scope.launch {
                                    repository.toggleFavoriteAuthor(author.authorSlug, author.displayName)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bookmark,
                                contentDescription = "Remove Favorite",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        if (windowLayout.isMediumOrWider) {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Adaptive(minSize = windowLayout.listGridMinSize(300.dp)),
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                gridItemsIndexed(favorites, key = { _, it -> it.authorSlug }) { cookinIdx, author ->
                    renderFavAuthorCard(author, cookinAnimateItem(withPlacement = true, withFadeIn = false).cookinStaggeredEntrance(cookinIdx))
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                itemsIndexed(favorites, key = { _, it -> it.authorSlug }) { cookinIdx, author ->
                    renderFavAuthorCard(author, cookinAnimateItem(withPlacement = true, withFadeIn = false).cookinStaggeredEntrance(cookinIdx))
                }
            }
        }
    }
}

// ─── TAB 4: MY PUBLICATIONS (Мои публикации) ───

@Composable
internal fun MyPublicationsTab(
    context: Context,
    backupViewModel: BackupViewModel,
    repository: RecipeRepository,
    userSession: UserSessionData,
    onDownloadRecipeSuccess: (Long) -> Unit
) {
    val uiState by backupViewModel.uiState.collectAsState()
    val clipboardManager = LocalClipboardManager.current
    val windowLayout = LocalCookinWindowLayout.current
    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()

    var recipeToDelete by remember { mutableStateOf<RecipeMeta?>(null) }
    var collectionToDelete by remember { mutableStateOf<CollectionDto?>(null) }
    var showBatchCloudUpload by remember { mutableStateOf(false) }
    val localBookRecipes by repository.allRecipes.collectAsState(initial = emptyList())

    val renderMyRecipeCard: @Composable (RecipeMeta, Modifier) -> Unit = { item, itemModifier ->
        Box(modifier = itemModifier) {
            var isLocallyPresent by remember { mutableStateOf(true) }

            LaunchedEffect(item.recipeId) {
                val local = repository.getRecipeByAnyId(item.recipeId)
                isLocallyPresent = (local != null)
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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

                        Surface(
                            shape = CircleShape,
                            color = if (item.isPublic) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = if (item.isPublic) AppLocaleManager.tr("ПУБЛИЧНЫЙ", "PUBLIC") else AppLocaleManager.tr("ПО КОДУ", "UNLISTED"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (item.isPublic) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (!item.accessCode.isNullOrBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${AppLocaleManager.tr("Код доступа:", "Access code:")} ${item.accessCode}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace
                            )
                            TextButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(item.accessCode))
                                    Toast.makeText(context, AppLocaleManager.tr("Код доступа скопирован", "Access code copied"), Toast.LENGTH_SHORT).show()
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(AppLocaleManager.tr("Копировать", "Copy"), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (item.isPublic) AppLocaleManager.tr("Публичный", "Public") else AppLocaleManager.tr("По коду", "Unlisted"),
                                style = MaterialTheme.typography.bodySmall
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Switch(
                                checked = item.isPublic,
                                onCheckedChange = { isPub ->
                                    backupViewModel.changeRecipeVisibility(context, item.recipeId, isPub)
                                }
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (!isLocallyPresent) {
                                IconButton(
                                    onClick = {
                                        backupViewModel.downloadCloudRecipe(context, item.recipeId) { localId ->
                                            isLocallyPresent = true
                                            onDownloadRecipeSuccess(localId)
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.CloudDownload, contentDescription = "Download to phone", tint = MaterialTheme.colorScheme.primary)
                                }
                            }

                            IconButton(
                                onClick = { recipeToDelete = item }
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete from cloud", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    val renderMyCollectionCard: @Composable (CollectionDto, Modifier) -> Unit = { col, itemModifier ->
        Box(modifier = itemModifier) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = col.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = AppLocaleManager.tr("Блюд: ${col.recipeCount}", "Recipes: ${col.recipeCount}"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = if (col.isPublic) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = if (col.isPublic) AppLocaleManager.tr("ПУБЛИЧНАЯ", "PUBLIC") else AppLocaleManager.tr("ПО КОДУ", "UNLISTED"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (col.isPublic) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (!col.accessCode.isNullOrBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${AppLocaleManager.tr("Код доступа:", "Access code:")} ${col.accessCode}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace
                            )
                            TextButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(col.accessCode))
                                    Toast.makeText(context, AppLocaleManager.tr("Код доступа скопирован", "Access code copied"), Toast.LENGTH_SHORT).show()
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(AppLocaleManager.tr("Копировать", "Copy"), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (col.isPublic) AppLocaleManager.tr("Публичная", "Public") else AppLocaleManager.tr("По коду", "Unlisted"),
                                style = MaterialTheme.typography.bodySmall
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Switch(
                                checked = col.isPublic,
                                onCheckedChange = { isPub ->
                                    backupViewModel.changeCollectionVisibility(context, col.collectionId, isPub)
                                }
                            )
                        }

                        IconButton(
                            onClick = { collectionToDelete = col }
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove from cloud", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    val isSignedIn = userSession.isGoogleAccount || !userSession.googleEmail.isNullOrBlank()
    if (!isSignedIn) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudUpload,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = AppLocaleManager.tr("Войдите через Google", "Sign in with Google"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = AppLocaleManager.tr(
                            "Войдите в аккаунт Google, чтобы сохранять, публиковать свои рецепты и управлять подборками в облаке.",
                            "Sign in with Google to save, publish your recipes, and manage cloud collections."
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = {
                            backupViewModel.signInWithGoogle(context, onError = { err ->
                                Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                            })
                        },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(AppLocaleManager.tr("Войти через Google", "Sign in with Google"))
                    }
                }
            }
        }
        return
    }

    if (windowLayout.isMediumOrWider) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Adaptive(minSize = windowLayout.listGridMinSize(320.dp)),
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = AppLocaleManager.tr("Мои рецепты в облаке (${uiState.myCloudRecipes.size})", "My Recipes in Cloud (${uiState.myCloudRecipes.size})"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (uiState.isLoadingMyCloudRecipes) {
                            com.aetnox.cooking.ui.theme.CookinLoadingIndicator(modifier = Modifier.size(16.dp))
                        }
                        if (localBookRecipes.isNotEmpty()) {
                            TextButton(
                                onClick = { showBatchCloudUpload = true },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(AppLocaleManager.tr("Выгрузить из книги", "Upload from book"), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
            if (uiState.myCloudRecipes.isEmpty() && !uiState.isLoadingMyCloudRecipes) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = AppLocaleManager.tr("У вас пока нет рецептов в облаке", "No recipes in the cloud yet"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                gridItemsIndexed(uiState.myCloudRecipes, key = { _, it -> it.recipeId }) { cookinIdx, item ->
                    renderMyRecipeCard(item, cookinAnimateItem(withPlacement = true, withFadeIn = false).cookinStaggeredEntrance(cookinIdx))
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    Spacer(modifier = Modifier.height(6.dp))
                    com.aetnox.cooking.ui.component.AdaptiveDivider()
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = AppLocaleManager.tr("Мои подборки в облаке (${uiState.myCloudCollections.size})", "My Collections in Cloud (${uiState.myCloudCollections.size})"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (uiState.isLoadingMyCloudCollections) {
                            com.aetnox.cooking.ui.theme.CookinLoadingIndicator(modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
            if (uiState.myCloudCollections.isEmpty() && !uiState.isLoadingMyCloudCollections) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = AppLocaleManager.tr("У вас пока нет подборок в облаке", "No collections in the cloud yet"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                gridItemsIndexed(uiState.myCloudCollections, key = { _, it -> it.collectionId }) { cookinIdx, col ->
                    renderMyCollectionCard(col, cookinAnimateItem(withPlacement = true, withFadeIn = false).cookinStaggeredEntrance(cookinIdx))
                }
            }
        }
    } else {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        // Section A: My Recipes in Cloud
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = AppLocaleManager.tr("Мои рецепты в облаке (${uiState.myCloudRecipes.size})", "My Recipes in Cloud (${uiState.myCloudRecipes.size})"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (uiState.isLoadingMyCloudRecipes) {
                        com.aetnox.cooking.ui.theme.CookinLoadingIndicator(modifier = Modifier.size(16.dp))
                    }
                    if (localBookRecipes.isNotEmpty()) {
                        TextButton(
                            onClick = { showBatchCloudUpload = true },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(AppLocaleManager.tr("Выгрузить из книги", "Upload from book"), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        if (uiState.myCloudRecipes.isEmpty() && !uiState.isLoadingMyCloudRecipes) {
            item {
                Text(
                    text = AppLocaleManager.tr("У вас пока нет рецептов в облаке", "No recipes in the cloud yet"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            itemsIndexed(uiState.myCloudRecipes, key = { _, it -> it.recipeId }) { cookinIdx, item ->
                renderMyRecipeCard(item, cookinAnimateItem(withPlacement = true, withFadeIn = false).cookinStaggeredEntrance(cookinIdx))
            }
        }

        // Section B: My Collections in Cloud
        item {
            Spacer(modifier = Modifier.height(10.dp))
            com.aetnox.cooking.ui.component.AdaptiveDivider()
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = AppLocaleManager.tr("Мои подборки в облаке (${uiState.myCloudCollections.size})", "My Collections in Cloud (${uiState.myCloudCollections.size})"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (uiState.isLoadingMyCloudCollections) {
                    com.aetnox.cooking.ui.theme.CookinLoadingIndicator(modifier = Modifier.size(16.dp))
                }
            }
        }

        if (uiState.myCloudCollections.isEmpty() && !uiState.isLoadingMyCloudCollections) {
            item {
                Text(
                    text = AppLocaleManager.tr("У вас пока нет подборок в облаке", "No collections in the cloud yet"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            itemsIndexed(uiState.myCloudCollections, key = { _, it -> it.collectionId }) { cookinIdx, col ->
                renderMyCollectionCard(col, cookinAnimateItem(withPlacement = true, withFadeIn = false).cookinStaggeredEntrance(cookinIdx))
            }
        }
    }
    }

    if (showBatchCloudUpload) {
        MultiRecipeBatchDialog(
            recipes = localBookRecipes,
            repository = repository,
            initialMode = BatchActionMode.CLOUD,
            onCloudUpdated = { backupViewModel.loadMyCloudRecipes(context) },
            onDismiss = { showBatchCloudUpload = false }
        )
    }

    // Delete Recipe Dialog Confirmation
    if (recipeToDelete != null) {
        val r = recipeToDelete!!
        AlertDialog(
            onDismissRequest = { recipeToDelete = null },
            title = { Text(AppLocaleManager.tr("Удалить из облака?", "Delete from cloud?"), fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    AppLocaleManager.tr(
                        "Удалить рецепт «${r.title}» из облака? Локальная копия на телефоне останется в вашей библиотеке.",
                        "Delete recipe \"${r.title}\" from cloud? Local copy on phone remains intact in your library."
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val idToDelete = r.recipeId
                        recipeToDelete = null
                        backupViewModel.deleteMyCloudRecipe(context, idToDelete)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(AppLocaleManager.tr("Удалить с сервера", "Delete from server"))
                }
            },
            dismissButton = {
                TextButton(onClick = { recipeToDelete = null }) {
                    Text(AppLocaleManager.tr("Отмена", "Cancel"))
                }
            }
        )
    }

    // Delete Collection Dialog Confirmation
    if (collectionToDelete != null) {
        val c = collectionToDelete!!
        AlertDialog(
            onDismissRequest = { collectionToDelete = null },
            title = { Text(AppLocaleManager.tr("Убрать с сервера?", "Remove from server?"), fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    AppLocaleManager.tr(
                        "Убрать подборку «${c.title}» из облака? На телефоне она останется как локальная, рецепты не удалятся.",
                        "Remove collection \"${c.title}\" from cloud? It will remain as local on phone, recipes will not be deleted."
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val idToDelete = c.collectionId
                        collectionToDelete = null
                        backupViewModel.deleteMyCloudCollection(context, idToDelete)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(AppLocaleManager.tr("Убрать с сервера", "Remove from server"))
                }
            },
            dismissButton = {
                TextButton(onClick = { collectionToDelete = null }) {
                    Text(AppLocaleManager.tr("Отмена", "Cancel"))
                }
            }
        )
    }
}

// ─── DIALOGS ДЛЯ ОТКРЫТИЯ ПО КОДУ ───

@Composable
internal fun OpenRecipeByCodeDialog(
    repository: RecipeRepository,
    onDismiss: () -> Unit,
    onRecipeFound: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var codeInput by remember { mutableStateOf("") }
    var isChecking by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isChecking) onDismiss() },
        title = { Text(AppLocaleManager.tr("Открыть рецепт по коду", "Open Recipe by Code"), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = AppLocaleManager.tr("Введите 10-значный код доступа к скрытому рецепту:", "Enter 10-character recipe access code:"),
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = {
                        codeInput = it.filter { c -> c.isLetterOrDigit() }.take(10)
                        errorText = null
                    },
                    placeholder = { Text("ABC123XYZ9") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                if (errorText != null) {
                    Text(
                        text = errorText ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = codeInput.trim()
                    if (clean.length < 10) {
                        errorText = AppLocaleManager.tr("Код доступа должен содержать 10 символов", "Access code must be 10 characters")
                        return@Button
                    }
                    scope.launch {
                        isChecking = true
                        val res = repository.getRecipeByAccessCode(clean)
                        res.onSuccess { cloudResp ->
                            isChecking = false
                            onRecipeFound(cloudResp.recipeId)
                        }.onFailure { err ->
                            isChecking = false
                            errorText = if (err is ApiException && err.httpCode == 404) {
                                AppLocaleManager.tr("Рецепт по этому коду не найден", "Recipe with this code not found")
                            } else {
                                err.localizedMessage ?: AppLocaleManager.tr("Ошибка поиска по коду", "Search error")
                            }
                        }
                    }
                },
                enabled = codeInput.length == 10 && !isChecking,
                shape = CircleShape
            ) {
                if (isChecking) {
                    com.aetnox.cooking.ui.theme.CookinLoadingIndicator(modifier = Modifier.size(16.dp), color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text(AppLocaleManager.tr("Открыть", "Open"))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isChecking) {
                Text(AppLocaleManager.tr("Отмена", "Cancel"))
            }
        }
    )
}

@Composable
internal fun OpenCollectionByCodeDialog(
    repository: RecipeRepository,
    onDismiss: () -> Unit,
    onCollectionFound: (String, String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var codeInput by remember { mutableStateOf("") }
    var isChecking by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isChecking) onDismiss() },
        title = { Text(AppLocaleManager.tr("Открыть подборку по коду", "Open Collection by Code"), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = AppLocaleManager.tr("Введите 10-значный код доступа к скрытой подборке:", "Enter 10-character collection access code:"),
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = {
                        codeInput = it.filter { c -> c.isLetterOrDigit() }.take(10)
                        errorText = null
                    },
                    placeholder = { Text("ABC123XYZ9") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                if (errorText != null) {
                    Text(
                        text = errorText ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = codeInput.trim()
                    if (clean.length < 10) {
                        errorText = AppLocaleManager.tr("Код доступа должен содержать 10 символов", "Access code must be 10 characters")
                        return@Button
                    }
                    scope.launch {
                        isChecking = true
                        val res = repository.getCollectionByAccessCode(clean)
                        res.onSuccess { data ->
                            isChecking = false
                            val colId = data.collection?.collectionId ?: clean
                            onCollectionFound(colId, clean)
                        }.onFailure { err ->
                            isChecking = false
                            errorText = if (err is ApiException && err.httpCode == 404) {
                                AppLocaleManager.tr("Подборка по этому коду не найдена", "Collection with this code not found")
                            } else {
                                err.localizedMessage ?: AppLocaleManager.tr("Ошибка поиска по коду", "Search error")
                            }
                        }
                    }
                },
                enabled = codeInput.length == 10 && !isChecking,
                shape = CircleShape
            ) {
                if (isChecking) {
                    com.aetnox.cooking.ui.theme.CookinLoadingIndicator(modifier = Modifier.size(16.dp), color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text(AppLocaleManager.tr("Открыть", "Open"))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isChecking) {
                Text(AppLocaleManager.tr("Отмена", "Cancel"))
            }
        }
    )
}

@Composable
internal fun CloudEmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(modifier = Modifier.height(48.dp))
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.size(80.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(36.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}
