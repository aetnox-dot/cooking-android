package com.aetnox.cooking.ui.screen

import android.widget.Toast
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Flag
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
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import com.aetnox.cooking.ui.theme.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aetnox.cooking.data.remote.SessionManager
import com.aetnox.cooking.data.remote.UserSessionData
import com.aetnox.cooking.data.remote.model.AuthorProfileResponse
import com.aetnox.cooking.data.remote.model.AuthorRecipeDto
import com.aetnox.cooking.data.remote.model.CloudRecipeResponse
import com.aetnox.cooking.data.remote.model.CollectionDto
import com.aetnox.cooking.data.repository.RecipeRepository
import com.aetnox.cooking.ui.component.DotRatingBar
import com.aetnox.cooking.ui.theme.CookinCenteredScreenBox
import com.aetnox.cooking.ui.theme.LocalCookinWindowLayout
import com.aetnox.cooking.ui.theme.NdTokens
import com.aetnox.cooking.ui.theme.isNothingTheme
import com.aetnox.cooking.ui.util.AppLocaleManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.aetnox.cooking.ui.theme.cookinAnimateItem
import com.aetnox.cooking.ui.theme.cookinStaggeredEntrance
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.itemsIndexed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthorProfileScreen(
    authorSlug: String,
    repository: RecipeRepository,
    onBack: () -> Unit,
    onNavigateToRecipe: (String) -> Unit,
    onNavigateToCollection: (String) -> Unit
) {
    val context = LocalContext.current
    val windowLayout = LocalCookinWindowLayout.current
    val density = LocalDensity.current
    val userSession by SessionManager.getSessionFlow(context).collectAsState(initial = UserSessionData())
    val isSelfAuthor = userSession.isSelfAuthor(authorSlug)

    var isLoading by remember { mutableStateOf(true) }
    var profileResponse by remember { mutableStateOf<AuthorProfileResponse?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isFavoriteAuthor by remember { mutableStateOf(false) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Recipes, 1 = Collections
    val scope = rememberCoroutineScope()
    val recipesGridState = rememberLazyGridState()
    val collectionsGridState = rememberLazyGridState()
    val collectionsListState = rememberLazyListState()

    var previewRecipeId by rememberSaveable { mutableStateOf<String?>(null) }
    var showReportDialog by rememberSaveable { mutableStateOf(false) }
    var isBlockedAuthor by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(authorSlug) {
        isLoading = true
        isFavoriteAuthor = repository.isAuthorFavorite(authorSlug)
        val res = repository.getAuthorProfile(authorSlug)
        res.onSuccess {
            profileResponse = it
            errorMessage = null
        }.onFailure { err ->
            errorMessage = err.localizedMessage ?: AppLocaleManager.tr("Автор не найден", "Author not found")
        }
        isLoading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = profileResponse?.author?.slug?.let { "@$it" } ?: authorSlug,
                        style = if (isNothingTheme) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (!isSelfAuthor) {
                        if (userSession.sessionToken != null) {
                            IconButton(onClick = {
                                scope.launch {
                                    val repo = com.aetnox.cooking.data.remote.BackendRepository(context.applicationContext)
                                    val res = if (isBlockedAuthor) repo.unblockAuthor(authorSlug) else repo.blockAuthor(authorSlug)
                                    res.onSuccess {
                                        isBlockedAuthor = !isBlockedAuthor
                                        android.widget.Toast.makeText(
                                            context,
                                            if (isBlockedAuthor) AppLocaleManager.tr("Автор заблокирован", "Author blocked")
                                            else AppLocaleManager.tr("Автор разблокирован", "Author unblocked"),
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }) {
                                Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Default.Block,
                                    contentDescription = AppLocaleManager.tr("Заблокировать автора", "Block author"),
                                    tint = if (isBlockedAuthor) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        IconButton(onClick = { showReportDialog = true }) {
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.Default.Flag,
                                contentDescription = AppLocaleManager.tr("Пожаловаться", "Report")
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
            if (showReportDialog) {
                val authorCtx = remember(authorSlug) {
                    buildJsonObject {
                        put("author_slug", authorSlug)
                    }
                }
                com.aetnox.cooking.ui.component.ReportContentDialog(
                    targetType = "author",
                    targetId = authorSlug,
                    reportContext = authorCtx,
                    onDismiss = { showReportDialog = false }
                )
            }
        }
    ) { padding ->
        CookinCenteredScreenBox(
            maxWidth = 1080.dp,
            modifier = Modifier.padding(padding)
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    com.aetnox.cooking.ui.theme.CookinLoadingIndicator()
                }
            } else if (errorMessage != null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = errorMessage ?: "",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            } else {
                val author = profileResponse?.author
                val recipes = profileResponse?.recipes ?: emptyList()
                val collections = profileResponse?.collections ?: emptyList()

                // Header info
                com.aetnox.cooking.ui.component.AdaptiveCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    shape = RoundedCornerShape(NdTokens.CardRadius),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Card(
                            shape = CircleShape,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        ) {
                            Box(
                                modifier = Modifier.size(52.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = (author?.slug ?: authorSlug).first().uppercaseChar().toString(),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = author?.slug ?: authorSlug,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = AppLocaleManager.tr(
                                    "Рецептов: ${recipes.size} • Подборок: ${collections.size}",
                                    "Recipes: ${recipes.size} • Collections: ${collections.size}"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            val ratedRecipes = recipes.filter { it.ratingAvg > 0.0 }
                            val avgRating = if (ratedRecipes.isNotEmpty()) ratedRecipes.map { it.ratingAvg }.average() else 0.0
                            if (avgRating > 0.0) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    DotRatingBar(
                                        rating = avgRating.toInt(),
                                        dotSize = 8.dp
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = String.format(java.util.Locale.US, "%.1f", avgRating),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (!isSelfAuthor) {
                            @OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
                            val subColorSpec = MaterialTheme.motionScheme.fastEffectsSpec<androidx.compose.ui.graphics.Color>()
                            val subContainerColor by animateColorAsState(
                                targetValue = if (isFavoriteAuthor) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primary,
                                animationSpec = subColorSpec,
                                label = "authorSubBg"
                            )
                            val subContentColor by animateColorAsState(
                                targetValue = if (isFavoriteAuthor) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimary,
                                animationSpec = subColorSpec,
                                label = "authorSubFg"
                            )
                            Button(
                                onClick = {
                                    scope.launch {
                                        val newFav = repository.toggleFavoriteAuthor(
                                            authorSlug = authorSlug,
                                            displayName = author?.slug ?: authorSlug
                                        )
                                        isFavoriteAuthor = newFav
                                    }
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = subContainerColor,
                                    contentColor = subContentColor
                                )
                            ) {
                                Icon(
                                    if (isFavoriteAuthor) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    contentDescription = null,
                                    modifier = Modifier.padding(end = 4.dp)
                                )
                                Text(
                                    text = if (isFavoriteAuthor)
                                        AppLocaleManager.tr("В избранных", "Subscribed")
                                    else
                                        AppLocaleManager.tr("В избранные авторы", "Subscribe")
                                )
                            }
                        }
                    }
                }

                // 2-tab navigation
                PrimaryTabRow(
                    selectedTabIndex = selectedTab,
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text(AppLocaleManager.tr("Рецепты (${recipes.size})", "Recipes (${recipes.size})")) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(AppLocaleManager.tr("Подборки (${collections.size})", "Collections (${collections.size})")) }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                @OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
                val scheme = MaterialTheme.motionScheme
                val spatial = scheme.fastSpatialSpec<androidx.compose.ui.unit.IntOffset>()
                val effect = scheme.defaultEffectsSpec<Float>()
                androidx.compose.animation.AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
(run {
                        if (targetState > initialState) {
                            (androidx.compose.animation.slideInHorizontally(spatial) { width -> width } + androidx.compose.animation.fadeIn(effect)).togetherWith(
                                androidx.compose.animation.slideOutHorizontally(spatial) { width -> -width } + androidx.compose.animation.fadeOut(effect)
                            )
                        } else {
                            (androidx.compose.animation.slideInHorizontally(spatial) { width -> -width } + androidx.compose.animation.fadeIn(effect)).togetherWith(
                                androidx.compose.animation.slideOutHorizontally(spatial) { width -> width } + androidx.compose.animation.fadeOut(effect)
                            )
                        }
                    }).using(null)
},
                    label = "AuthorProfileTabs"
                ) { targetTab ->
                    if (targetTab == 0) {
                        if (recipes.isEmpty()) {
                            AuthorEmptyState(
                                text = AppLocaleManager.tr("У автора пока нет публичных рецептов", "No public recipes yet")
                            )
                        } else {
                            LazyVerticalGrid(
                                state = recipesGridState,
                                columns = GridCells.Adaptive(minSize = windowLayout.recipeGridMinSize(density.fontScale)),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 24.dp)
                            ) {
                                itemsIndexed(recipes, key = { _, it -> it.recipeId }) { cookinIdx, rcp ->
Box(modifier = cookinAnimateItem(withPlacement = true, withFadeIn = false).cookinStaggeredEntrance(cookinIdx)) {
                                    AuthorRecipeCard(
                                        recipe = rcp,
                                        onClick = {
                                            scope.launch {
                                                val localMatch = repository.getRecipeByAnyId(rcp.recipeId)
                                                if (localMatch != null) {
                                                    onNavigateToRecipe(localMatch.recipe.id.toString())
                                                } else {
                                                    previewRecipeId = rcp.recipeId
                                                }
                                            }
                                        }
                                    )
                                }}
                            }
                        }
                    } else {
                        if (collections.isEmpty()) {
                            AuthorEmptyState(
                                text = AppLocaleManager.tr("У автора нет публичных подборок", "No public collections yet")
                            )
                        } else if (windowLayout.isMediumOrWider) {
                            LazyVerticalGrid(
                                state = collectionsGridState,
                                columns = GridCells.Adaptive(minSize = windowLayout.listGridMinSize(320.dp)),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 24.dp)
                            ) {
                                itemsIndexed(collections, key = { _, it -> it.collectionId }) { cookinIdx, col ->
                                    Box(modifier = cookinAnimateItem(withPlacement = true, withFadeIn = false).cookinStaggeredEntrance(cookinIdx)) {
                                        AuthorCollectionCard(
                                            collection = col,
                                            onClick = { onNavigateToCollection(col.collectionId) }
                                        )
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                state = collectionsListState,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 24.dp)
                            ) {
                                itemsIndexed(collections, key = { _, it -> it.collectionId }) { cookinIdx, col ->
Box(modifier = cookinAnimateItem(withPlacement = true, withFadeIn = false).cookinStaggeredEntrance(cookinIdx)) {
                                    AuthorCollectionCard(
                                        collection = col,
                                        onClick = { onNavigateToCollection(col.collectionId) }
                                    )
                                }}
                            }
                        }
                    }
                }
            }
        }
        }

        // Preview & Download Dialog for Cloud Recipe
        if (previewRecipeId != null) {
            com.aetnox.cooking.ui.component.CloudRecipePreviewDialog(
                recipeId = previewRecipeId!!,
                repository = repository,
                onDismiss = { previewRecipeId = null },
                onOpenLocalRecipe = { localId ->
                    previewRecipeId = null
                    onNavigateToRecipe(localId.toString())
                },
                onNavigateToAuthor = {}
            )
        }
    }
}

@Composable
fun AuthorRecipeCard(
    recipe: AuthorRecipeDto,
    onClick: () -> Unit
) {
    com.aetnox.cooking.ui.component.AdaptiveCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = recipe.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DotRatingBar(
                    rating = recipe.ratingAvg.toInt(),
                    dotSize = 8.dp
                )
                if (recipe.totalMinutes > 0) {
                    Text(
                        text = "${recipe.totalMinutes} ${AppLocaleManager.tr("мин", "min")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun AuthorCollectionCard(
    collection: CollectionDto,
    onClick: () -> Unit
) {
    com.aetnox.cooking.ui.component.AdaptiveCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = collection.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            if (collection.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = collection.description,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = AppLocaleManager.tr("Рецептов в подборке: ${collection.recipeCount}", "Recipes in collection: ${collection.recipeCount}"),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun AuthorEmptyState(text: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Card(
            shape = CircleShape,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
        ) {
            Box(
                modifier = Modifier.size(72.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.BookmarkBorder,
                    contentDescription = null,
                    modifier = Modifier.size(30.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
