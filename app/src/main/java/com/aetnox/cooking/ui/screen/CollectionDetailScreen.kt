package com.aetnox.cooking.ui.screen

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import com.aetnox.cooking.ui.theme.AlertDialog
import com.aetnox.cooking.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import com.aetnox.cooking.ui.theme.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import com.aetnox.cooking.ui.theme.IconButton
import androidx.compose.material3.MaterialTheme
import com.aetnox.cooking.ui.theme.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.aetnox.cooking.ui.theme.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aetnox.cooking.ui.theme.Dialog
import coil.compose.AsyncImage
import com.aetnox.cooking.data.entity.LocalCollectionEntity
import com.aetnox.cooking.data.entity.RecipeEntity
import com.aetnox.cooking.data.remote.model.AuthorRecipeDto
import com.aetnox.cooking.data.remote.model.CollectionSaveRequest
import com.aetnox.cooking.data.repository.RecipeRepository
import com.aetnox.cooking.ui.component.AdaptiveCard
import com.aetnox.cooking.ui.component.DotRatingBar
import com.aetnox.cooking.ui.component.RateRecipeDialog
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionDetailScreen(
    collectionId: String,
    accessCode: String? = null,
    repository: RecipeRepository,
    onBack: () -> Unit,
    onNavigateToRecipe: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val windowLayout = LocalCookinWindowLayout.current
    val recipesListState = rememberLazyListState()
    val recipesGridState = rememberLazyGridState()

    var isLoading by remember { mutableStateOf(true) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var coverUri by remember { mutableStateOf<String?>(null) }
    var isCloud by remember { mutableStateOf(false) }
    var isPublic by remember { mutableStateOf(true) }
    var code by remember { mutableStateOf(accessCode) }
    var collectionSlug by remember { mutableStateOf("") }
    var showShareCollectionDialog by remember { mutableStateOf(false) }
    var recipes by remember { mutableStateOf<List<AuthorRecipeDto>>(emptyList()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLocalCollection by remember { mutableStateOf(false) }

    var showEditSettingsDialog by rememberSaveable { mutableStateOf(false) }
    var showUnpublishConfirmDialog by rememberSaveable { mutableStateOf(false) }
    var showAddRecipeDialog by rememberSaveable { mutableStateOf(false) }
    var allLocalRecipes by remember { mutableStateOf<List<RecipeEntity>>(emptyList()) }
    var tempSelectedRecipeIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var isSaving by remember { mutableStateOf(false) }
    var recipeToRate by remember { mutableStateOf<AuthorRecipeDto?>(null) }
    var previewRecipeId by rememberSaveable { mutableStateOf<String?>(null) }
    var showReportDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(collectionId, accessCode) {
        isLoading = true
        // Try local collection first
        val localCol = repository.getLocalCollectionById(collectionId)
        if (localCol != null) {
            isLocalCollection = true
            title = localCol.title
            description = localCol.description
            coverUri = localCol.coverUri
            isCloud = localCol.isCloud
            isPublic = localCol.isPublic
            code = localCol.accessCode
            collectionSlug = localCol.slug
            val recipeIds = repository.getRecipeIdsForLocalCollection(collectionId)
            recipes = recipeIds.mapNotNull { rId ->
                val r = repository.getRecipeByAnyId(rId)
                r?.let {
                    AuthorRecipeDto(
                        recipeId = r.recipe.recipeId.ifBlank { "rcp_${r.recipe.id}" },
                        title = r.recipe.title,
                        totalMinutes = r.recipe.prepTimeMinutes + r.recipe.cookTimeMinutes,
                        ratingAvg = r.recipe.rating.toDouble()
                    )
                }
            }
            isLoading = false
        } else {
            isLocalCollection = false
            // Fetch from backend
            val res = if (!accessCode.isNullOrBlank()) {
                repository.getCollectionByAccessCode(accessCode)
            } else {
                repository.getCollectionDetail(collectionId)
            }
            res.onSuccess { data ->
                val col = data.collection
                if (col != null) {
                    title = col.title
                    description = col.description
                    isCloud = true
                    isPublic = col.isPublic
                    code = col.accessCode ?: accessCode
                    collectionSlug = col.slug
                }
                recipes = data.recipes
                errorMessage = null
            }.onFailure { err ->
                errorMessage = err.localizedMessage ?: AppLocaleManager.tr("Подборка не найдена", "Collection not found")
            }
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (title.isBlank()) AppLocaleManager.tr("Подборка", "Collection") else title,
                        style = if (isNothingTheme) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (!code.isNullOrBlank()) {
                        IconButton(onClick = { showShareCollectionDialog = true }) {
                            Icon(Icons.Default.Share, contentDescription = "Share")
                        }
                    }
                    if (isCloud && !isLocalCollection) {
                        IconButton(onClick = { showReportDialog = true }) {
                            Icon(Icons.Default.Flag, contentDescription = AppLocaleManager.tr("Пожаловаться", "Report"))
                        }
                    }
                    IconButton(onClick = { showEditSettingsDialog = true }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Collection Settings")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
            if (showReportDialog) {
                com.aetnox.cooking.ui.component.ReportContentDialog(
                    targetType = "collection",
                    targetId = collectionId,
                    onDismiss = { showReportDialog = false }
                )
            }
        }
    ) { padding ->
        CookinCenteredScreenBox(
            maxWidth = 1040.dp,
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
                // Header card displaying collection info & cover image
                AdaptiveCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        if (!coverUri.isNullOrBlank()) {
                            AsyncImage(
                                model = coil.request.ImageRequest.Builder(context)
                                    .data(coverUri)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        if (description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isCloud) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (isPublic)
                                            AppLocaleManager.tr("🌐 Публичная", "🌐 Public")
                                        else
                                            AppLocaleManager.tr("🔒 По коду ($code)", "🔒 Code only ($code)"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    com.aetnox.cooking.ui.theme.Switch(
                                        checked = isPublic,
                                        onCheckedChange = { newPublic ->
                                            scope.launch {
                                                val res = repository.changeCollectionVisibility(collectionId, newPublic)
                                                if (res.isSuccess) {
                                                    isPublic = newPublic
                                                    Toast.makeText(context, AppLocaleManager.tr("Видимость изменена", "Visibility changed"), Toast.LENGTH_SHORT).show()
                                                } else {
                                                    Toast.makeText(context, res.exceptionOrNull()?.localizedMessage ?: "Error", Toast.LENGTH_LONG).show()
                                                }
                                            }
                                        }
                                    )
                                }

                                TextButton(
                                    onClick = { showUnpublishConfirmDialog = true },
                                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(AppLocaleManager.tr("Убрать с сервера", "Remove from server"), style = MaterialTheme.typography.labelSmall)
                                }
                            } else {
                                Text(
                                    text = AppLocaleManager.tr("💾 Локальная", "💾 Local"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        val allRecs = repository.allRecipes.first()
                                        allLocalRecipes = allRecs.map { it.recipe }
                                        tempSelectedRecipeIds = recipes.mapNotNull { rcp ->
                                            allLocalRecipes.find { it.recipeId == rcp.recipeId || it.id.toString() == rcp.recipeId }?.id
                                        }.toSet()
                                        showAddRecipeDialog = true
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(AppLocaleManager.tr("Изменить состав", "Edit Recipes"))
                            }

                            if (!isLocalCollection) {
                                Button(
                                    onClick = {
                                        scope.launch {
                                            isSaving = true
                                            val localRecipeIds = mutableListOf<String>()
                                            for (rcp in recipes) {
                                                val existing = repository.getRecipeByAnyId(rcp.recipeId)
                                                if (existing != null) {
                                                    localRecipeIds.add(existing.recipe.recipeId.ifBlank { "rcp_${existing.recipe.id}" })
                                                } else {
                                                    val cloudData = repository.getCloudRecipe(rcp.recipeId).getOrNull()
                                                    if (cloudData != null) {
                                                        val savedId = repository.importSingleRecipeJson(cloudData.payloadJson)
                                                        repository.updateRecipeCloudInfo(savedId, cloudData.recipeId, cloudData.accessCode)
                                                        val saved = repository.getRecipeById(savedId).first()
                                                        if (saved != null) {
                                                            repository.recipeDao.updateRecipe(
                                                                saved.recipe.copy(
                                                                    status = RecipeEntity.STATUS_PLANNED,
                                                                    isFavorite = false,
                                                                    rating = 0,
                                                                    postCookNote = ""
                                                                )
                                                            )
                                                            localRecipeIds.add(saved.recipe.recipeId.ifBlank { "rcp_${saved.recipe.id}" })
                                                        }
                                                    }
                                                }
                                            }

                                            val newColId = LocalCollectionEntity.generateCollectionId()
                                            val localEntity = LocalCollectionEntity(
                                                collectionId = newColId,
                                                title = title,
                                                description = description,
                                                coverUri = coverUri,
                                                isCloud = false,
                                                isPublic = false,
                                                accessCode = null,
                                                slug = "",
                                                updatedAt = System.currentTimeMillis()
                                            )
                                            repository.saveLocalCollection(localEntity, localRecipeIds)
                                            isLocalCollection = true
                                            isCloud = false
                                            isPublic = false
                                            code = null
                                            collectionSlug = ""
                                            isSaving = false
                                            Toast.makeText(
                                                context,
                                                AppLocaleManager.tr("Подборка и рецепты сохранены в вашу библиотеку!", "Collection and recipes saved to your library!"),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    enabled = !isSaving
                                ) {
                                    if (isSaving) {
                                        com.aetnox.cooking.ui.theme.CookinLoadingIndicator(modifier = Modifier.size(16.dp), color = MaterialTheme.colorScheme.onPrimary)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(AppLocaleManager.tr("Сохранение...", "Saving..."))
                                    } else {
                                        Text(AppLocaleManager.tr("Сохранить подборку себе", "Save collection to library"))
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = AppLocaleManager.tr("Рецепты в подборке (${recipes.size}):", "Recipes in collection (${recipes.size}):"),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                if (recipes.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = AppLocaleManager.tr("В подборке пока нет рецептов", "No recipes in this collection yet"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                scope.launch {
                                    val allRecs = repository.allRecipes.first()
                                    allLocalRecipes = allRecs.map { it.recipe }
                                    tempSelectedRecipeIds = recipes.mapNotNull { rcp ->
                                        allLocalRecipes.find { it.recipeId == rcp.recipeId || it.id.toString() == rcp.recipeId }?.id
                                    }.toSet()
                                    showAddRecipeDialog = true
                                }
                            },
                            shape = CircleShape
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(AppLocaleManager.tr("Добавить рецепт", "Add Recipe"))
                        }
                    }
                } else {
                    if (windowLayout.isMediumOrWider) {
                        LazyVerticalGrid(
                            state = recipesGridState,
                            columns = GridCells.Adaptive(minSize = windowLayout.listGridMinSize(320.dp)),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            gridItemsIndexed(recipes, key = { _, it -> it.recipeId }) { cookinIdx, rcp ->
                                Box(modifier = cookinAnimateItem(withPlacement = true, withFadeIn = false).cookinStaggeredEntrance(cookinIdx)) {
                                    AdaptiveCard(
                                        onClick = {
                                            scope.launch {
                                                val local = repository.getRecipeByAnyId(rcp.recipeId)
                                                if (local != null) {
                                                    onNavigateToRecipe(local.recipe.id.toString())
                                                } else {
                                                    previewRecipeId = rcp.recipeId
                                                }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = rcp.title,
                                                    style = MaterialTheme.typography.titleSmall
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    DotRatingBar(
                                                        rating = rcp.ratingAvg.toInt(),
                                                        dotSize = 10.dp,
                                                        interactive = true,
                                                        onRatingSelected = { _ -> recipeToRate = rcp }
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    IconButton(
                                                        onClick = { recipeToRate = rcp },
                                                        modifier = Modifier.size(20.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Default.Star,
                                                            contentDescription = "Rate",
                                                            modifier = Modifier.size(14.dp),
                                                            tint = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                    if (rcp.totalMinutes > 0) {
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text(
                                                            text = "${rcp.totalMinutes} ${AppLocaleManager.tr("мин", "min")}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }

                                            IconButton(onClick = {
                                                recipes = recipes.filter { it.recipeId != rcp.recipeId }
                                            }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Remove")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                    LazyColumn(
                        state = recipesListState,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        itemsIndexed(recipes, key = { _, it -> it.recipeId }) { cookinIdx, rcp ->
Box(modifier = cookinAnimateItem(withPlacement = true, withFadeIn = false).cookinStaggeredEntrance(cookinIdx)) {
                            AdaptiveCard(
                                onClick = {
                                    scope.launch {
                                        val local = repository.getRecipeByAnyId(rcp.recipeId)
                                        if (local != null) {
                                            onNavigateToRecipe(local.recipe.id.toString())
                                        } else {
                                            previewRecipeId = rcp.recipeId
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = rcp.title,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            DotRatingBar(
                                                rating = rcp.ratingAvg.toInt(),
                                                dotSize = 10.dp,
                                                interactive = true,
                                                onRatingSelected = { _ -> recipeToRate = rcp }
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            IconButton(
                                                onClick = { recipeToRate = rcp },
                                                modifier = Modifier.size(20.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Star,
                                                    contentDescription = "Rate",
                                                    modifier = Modifier.size(14.dp),
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            if (rcp.totalMinutes > 0) {
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "${rcp.totalMinutes} ${AppLocaleManager.tr("мин", "min")}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }

                                    IconButton(onClick = {
                                        recipes = recipes.filter { it.recipeId != rcp.recipeId }
                                    }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Remove")
                                    }
                                }
                            }
                        }}
                    }
                    }
                }
            }
        }
        }
    }

    // Rating dialog for cloud/local recipe in collection
    if (recipeToRate != null) {
        val rcp = recipeToRate!!
        RateRecipeDialog(
            currentRating = rcp.ratingAvg.toInt(),
            onDismiss = { recipeToRate = null },
            onRateSubmitted = { score ->
                scope.launch {
                    val res = repository.rateRecipe(rcp.recipeId, score)
                    res.onSuccess { rateResp ->
                        recipes = recipes.map { item ->
                            if (item.recipeId == rcp.recipeId) item.copy(ratingAvg = rateResp.ratingAvg) else item
                        }
                        Toast.makeText(context, AppLocaleManager.tr("Оценка отправлена!", "Rating submitted!"), Toast.LENGTH_SHORT).show()
                    }.onFailure { err ->
                        val isSelfError = (err as? com.aetnox.cooking.data.remote.ApiException)?.errorCode == com.aetnox.cooking.data.remote.model.ApiErrorCodes.CANNOT_RATE_OWN ||
                                err.message?.contains("CANNOT_RATE_OWN", ignoreCase = true) == true
                        val msg = if (isSelfError) {
                            AppLocaleManager.tr("Нельзя оценивать свои рецепты", "Cannot rate your own recipes")
                        } else {
                            err.localizedMessage ?: AppLocaleManager.tr("Ошибка отправки оценки", "Rating error")
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }

    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    // Collection Settings Edit Dialog (Requirement 4)
    if (showEditSettingsDialog) {
        var tempTitle by remember { mutableStateOf(title) }
        var tempDesc by remember { mutableStateOf(description) }
        var tempCoverUri by remember { mutableStateOf(coverUri) }
        var tempIsCloud by remember { mutableStateOf(isCloud) }
        var tempIsPublic by remember { mutableStateOf(isPublic) }

        val editPhotoLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.GetContent()
        ) { uri: Uri? ->
            if (uri != null) {
                tempCoverUri = uri.toString()
            }
        }

        AlertDialog(
            onDismissRequest = { showEditSettingsDialog = false },
            title = { Text(AppLocaleManager.tr("Настройки подборки", "Collection Settings")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = tempTitle,
                        onValueChange = { tempTitle = it },
                        label = { Text(AppLocaleManager.tr("Название подборки", "Collection Title")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = tempDesc,
                        onValueChange = { tempDesc = it },
                        label = { Text(AppLocaleManager.tr("Описание", "Description")) },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (tempCoverUri.isNullOrBlank())
                                AppLocaleManager.tr("Обложка: не выбрана", "Cover: none")
                            else
                                AppLocaleManager.tr("Обложка: выбрана ✓", "Cover: set ✓"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = { editPhotoLauncher.launch("image/*") },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.Photo, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(AppLocaleManager.tr("Выбрать", "Select"))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = tempIsCloud,
                            onCheckedChange = { tempIsCloud = it }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = AppLocaleManager.tr("Облачная подборка", "Cloud collection"),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    if (tempIsCloud) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 24.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = tempIsPublic,
                                onCheckedChange = { tempIsPublic = it }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (tempIsPublic)
                                    AppLocaleManager.tr("Сделать публичной (видна в поиске)", "Make public (visible in search)")
                                else
                                    AppLocaleManager.tr("Доступна только по коду", "Access by code only"),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { showDeleteConfirmDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(AppLocaleManager.tr("Удалить подборку", "Delete Collection"), color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (tempTitle.isNotBlank()) {
                            scope.launch {
                                isSaving = true
                                val wasCloud = isCloud
                                val wasPublic = isPublic
                                title = tempTitle.trim()
                                description = tempDesc.trim()
                                coverUri = tempCoverUri
                                isCloud = tempIsCloud
                                isPublic = tempIsPublic

                                val localId = if (collectionId.startsWith("col_")) collectionId else LocalCollectionEntity.generateCollectionId()
                                val localEntity = LocalCollectionEntity(
                                    collectionId = localId,
                                    title = title,
                                    description = description,
                                    coverUri = coverUri,
                                    isCloud = isCloud,
                                    isPublic = isPublic,
                                    accessCode = if (isCloud) code else null,
                                    updatedAt = System.currentTimeMillis()
                                )

                                if (wasCloud && !tempIsCloud) {
                                    // Unpublish from server
                                    repository.unpublishCollectionFromServer(collectionId)
                                    code = null
                                    collectionSlug = ""
                                    isCloud = false
                                    isPublic = false
                                    repository.saveLocalCollection(
                                        localEntity.copy(
                                            isCloud = false,
                                            isPublic = false,
                                            accessCode = null,
                                            slug = ""
                                        ),
                                        recipes.map { it.recipeId }
                                    )
                                } else if (!wasCloud && tempIsCloud) {
                                    // Publish to server: uploads unpublished recipes first
                                    repository.saveLocalCollection(localEntity, recipes.map { it.recipeId })
                                    val pubRes = repository.publishCollectionToCloud(collectionId, tempIsPublic)
                                    pubRes.onSuccess { res ->
                                        code = res.accessCode
                                        collectionSlug = res.slug
                                        isCloud = true
                                        isPublic = tempIsPublic
                                    }.onFailure { err ->
                                        isCloud = false
                                        tempIsCloud = false
                                        Toast.makeText(
                                            context,
                                            "${AppLocaleManager.tr("Ошибка выгрузки подборки:", "Collection upload error:")} ${err.localizedMessage}",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                } else if (wasCloud && tempIsCloud && wasPublic != tempIsPublic) {
                                    // Change visibility
                                    repository.changeCollectionVisibility(collectionId, tempIsPublic)
                                    isPublic = tempIsPublic
                                } else {
                                    repository.saveLocalCollection(localEntity, recipes.map { it.recipeId })
                                }

                                isSaving = false
                                showEditSettingsDialog = false
                                Toast.makeText(
                                    context,
                                    AppLocaleManager.tr("Изменения применены", "Changes applied"),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    enabled = tempTitle.isNotBlank() && !isSaving,
                    shape = CircleShape
                ) {
                    Text(if (isSaving) AppLocaleManager.tr("Сохранение...", "Saving...") else AppLocaleManager.tr("Применить изменения", "Apply Changes"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditSettingsDialog = false }) {
                    Text(AppLocaleManager.tr("Отмена", "Cancel"))
                }
            }
        )
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text(AppLocaleManager.tr("Удалить подборку?", "Delete collection?")) },
            text = { Text(AppLocaleManager.tr("Подборка «$title» будет удалена с устройства. Рецепты сохранятся в вашей кулинарной книге.", "Collection '$title' will be deleted from device. Recipes will remain in your cookbook.")) },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            showDeleteConfirmDialog = false
                            showEditSettingsDialog = false
                            repository.deleteLocalCollection(collectionId)
                            Toast.makeText(context, AppLocaleManager.tr("Подборка удалена с устройства", "Collection deleted from device"), Toast.LENGTH_SHORT).show()
                            onBack()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(AppLocaleManager.tr("Удалить", "Delete"), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text(AppLocaleManager.tr("Отмена", "Cancel"))
                }
            }
        )
    }

    if (showUnpublishConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showUnpublishConfirmDialog = false },
            title = { Text(AppLocaleManager.tr("Убрать с сервера?", "Remove from server?"), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) },
            text = {
                Text(
                    AppLocaleManager.tr(
                        "Убрать подборку «$title» из облака? На телефоне она останется как локальная, рецепты не удалятся.",
                        "Remove collection '$title' from cloud? It will remain local on phone, recipes will not be deleted."
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUnpublishConfirmDialog = false
                        scope.launch {
                            val res = repository.unpublishCollectionFromServer(collectionId)
                            if (res.isSuccess) {
                                isCloud = false
                                isPublic = false
                                code = null
                                collectionSlug = ""
                                Toast.makeText(context, AppLocaleManager.tr("Подборка убрана с сервера", "Collection removed from server"), Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, res.exceptionOrNull()?.localizedMessage ?: "Error", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(AppLocaleManager.tr("Убрать с сервера", "Remove from server"), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUnpublishConfirmDialog = false }) {
                    Text(AppLocaleManager.tr("Отмена", "Cancel"))
                }
            }
        )
    }

    // Add Recipes Dialog with Search Bar (Requirement 3)
    if (showAddRecipeDialog) {
        var recipeSearchQuery by rememberSaveable { mutableStateOf("") }
        val filteredRecipes = remember(allLocalRecipes, recipeSearchQuery) {
            if (recipeSearchQuery.isBlank()) {
                allLocalRecipes
            } else {
                allLocalRecipes.filter { it.title.contains(recipeSearchQuery, ignoreCase = true) }
            }
        }

        Dialog(onDismissRequest = { showAddRecipeDialog = false }) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .heightIn(max = (windowLayout.heightDp * 0.85f).coerceAtMost(640.dp)),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = AppLocaleManager.tr("Добавление рецептов", "Add Recipes"),
                        style = if (isNothingTheme) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = recipeSearchQuery,
                        onValueChange = { recipeSearchQuery = it },
                        placeholder = {
                            Text(
                                AppLocaleManager.tr("Поиск рецепта...", "Search recipe..."),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = if (isNothingTheme) NdTokens.AccentRed else MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingIcon = {
                            if (recipeSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { recipeSearchQuery = "" }) {
                                    Icon(
                                        Icons.Default.Clear,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = if (isNothingTheme) NdTokens.AccentRed else MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            cursorColor = if (isNothingTheme) NdTokens.AccentRed else MaterialTheme.colorScheme.primary,
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    if (filteredRecipes.isEmpty()) {
                        Box(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = AppLocaleManager.tr("Рецепты не найдены", "No recipes found"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            itemsIndexed(filteredRecipes, key = { _, it -> it.id }) { cookinIdx, recipe ->
Box(modifier = cookinAnimateItem(withPlacement = true, withFadeIn = false).cookinStaggeredEntrance(cookinIdx)) {
                                val isSelected = tempSelectedRecipeIds.contains(recipe.id)
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            tempSelectedRecipeIds = if (isSelected) {
                                                tempSelectedRecipeIds - recipe.id
                                            } else {
                                                tempSelectedRecipeIds + recipe.id
                                            }
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected)
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                    else
                                        MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected)
                                            (if (isNothingTheme) NdTokens.AccentRed else MaterialTheme.colorScheme.primary).copy(alpha = 0.6f)
                                        else
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = isSelected,
                                            onCheckedChange = null,
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = if (isNothingTheme) NdTokens.AccentRed else MaterialTheme.colorScheme.primary,
                                                uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = recipe.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        val totalTime = recipe.prepTimeMinutes + recipe.cookTimeMinutes
                                        if (totalTime > 0) {
                                            Text(
                                                text = AppLocaleManager.tr("$totalTime мин", "$totalTime min"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(start = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }}
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { showAddRecipeDialog = false }) {
                            Text(
                                text = AppLocaleManager.tr("Отмена", "Cancel"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = {
                                val newRecipesList = tempSelectedRecipeIds.mapNotNull { id ->
                                    allLocalRecipes.find { it.id == id }?.let {
                                        AuthorRecipeDto(
                                            recipeId = it.recipeId.ifBlank { "rcp_${it.id}" },
                                            title = it.title,
                                            totalMinutes = it.cookTimeMinutes + it.prepTimeMinutes,
                                            ratingAvg = it.rating.toDouble()
                                        )
                                    }
                                }
                                recipes = newRecipesList
                                showAddRecipeDialog = false
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isNothingTheme) NdTokens.AccentRed else MaterialTheme.colorScheme.primary,
                                contentColor = Color.White
                            )
                        ) {
                            Text(
                                text = AppLocaleManager.tr("Сохранить (${tempSelectedRecipeIds.size})", "Save (${tempSelectedRecipeIds.size})"),
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }

    if (previewRecipeId != null) {
        com.aetnox.cooking.ui.component.CloudRecipePreviewDialog(
            recipeId = previewRecipeId!!,
            repository = repository,
            onDismiss = { previewRecipeId = null },
            onOpenLocalRecipe = { localId ->
                previewRecipeId = null
                onNavigateToRecipe(localId.toString())
            }
        )
    }

    if (showShareCollectionDialog && !code.isNullOrBlank()) {
        com.aetnox.cooking.ui.component.CloudShareDialog(
            title = title.ifBlank { AppLocaleManager.tr("Подборка", "Collection") },
            shareUrl = com.aetnox.cooking.domain.util.CookinDeepLinkParser.buildCollectionShareUrl(code!!),
            qrUrl = com.aetnox.cooking.domain.util.CookinDeepLinkParser.buildCollectionQrUrl(code!!),
            accessCode = code,
            onDismiss = { showShareCollectionDialog = false }
        )
    }
}
