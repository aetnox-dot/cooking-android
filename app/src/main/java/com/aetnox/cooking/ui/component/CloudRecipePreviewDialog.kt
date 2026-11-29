package com.aetnox.cooking.ui.component

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Star
import com.aetnox.cooking.ui.theme.AlertDialog
import com.aetnox.cooking.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import com.aetnox.cooking.ui.theme.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.aetnox.cooking.ui.theme.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aetnox.cooking.ui.theme.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aetnox.cooking.data.entity.RecipeEntity
import com.aetnox.cooking.data.relation.RecipeWithDetails
import com.aetnox.cooking.data.remote.ApiException
import com.aetnox.cooking.data.remote.SessionManager
import com.aetnox.cooking.data.remote.UserSessionData
import com.aetnox.cooking.data.remote.model.CloudRecipeResponse
import com.aetnox.cooking.data.repository.RecipeRepository
import com.aetnox.cooking.domain.exporter.RecipeExporter
import com.aetnox.cooking.ui.theme.LocalCookinWindowLayout
import com.aetnox.cooking.ui.theme.NdTokens
import com.aetnox.cooking.ui.theme.isNothingTheme
import com.aetnox.cooking.ui.util.AppLocaleManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun CloudRecipePreviewDialog(
    recipeId: String,
    repository: RecipeRepository,
    onDismiss: () -> Unit,
    onOpenLocalRecipe: (Long) -> Unit = {},
    onNavigateToAuthor: (String) -> Unit = {},
    onGoogleSignInRequest: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val windowLayout = LocalCookinWindowLayout.current
    val userSession by SessionManager.getSessionFlow(context).collectAsState(initial = UserSessionData())

    var isLoading by remember { mutableStateOf(true) }
    var cloudData by remember { mutableStateOf<CloudRecipeResponse?>(null) }
    var parsedRecipe by remember { mutableStateOf<RecipeWithDetails?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSavingToLibrary by remember { mutableStateOf(false) }
    var localMatchId by remember { mutableStateOf<Long?>(null) }

    // Rating state
    var currentRatingAvg by remember { mutableDoubleStateOf(0.0) }
    var currentRatingCount by remember { mutableIntStateOf(0) }
    var currentMyRating by remember { mutableStateOf<Int?>(null) }
    var showGoogleAuthPrompt by remember { mutableStateOf(false) }

    val ratingsCache by repository.cloudRatings.collectAsState()

    LaunchedEffect(recipeId) {
        isLoading = true
        errorMessage = null

        // Check local match
        val local = repository.getRecipeByAnyId(recipeId)
        if (local != null) {
            localMatchId = local.recipe.id
        }

        // Fetch from backend
        val res = repository.getCloudRecipe(recipeId)
        res.onSuccess { data ->
            cloudData = data
            currentRatingAvg = data.ratingAvg
            currentRatingCount = data.ratingCount
            currentMyRating = data.myRating

            // Check if rating is cached
            ratingsCache[recipeId]?.let { cached ->
                currentRatingAvg = cached.ratingAvg
                currentRatingCount = cached.ratingCount
                currentMyRating = cached.myRating
            }

            try {
                parsedRecipe = RecipeExporter.importSingleRecipeFromJson(data.payloadJson)
            } catch (e: Exception) {
                errorMessage = AppLocaleManager.tr("Ошибка обработки данных рецепта", "Failed to parse recipe data")
            }
        }.onFailure { err ->
            if (err is ApiException && err.httpCode == 404) {
                repository.handleRecipe404(recipeId)
                errorMessage = AppLocaleManager.tr("Рецепт не найден на сервере (возможно, был удалён автором)", "Recipe not found on server (may have been deleted)")
            } else {
                errorMessage = err.localizedMessage ?: AppLocaleManager.tr("Не удалось загрузить рецепт", "Failed to load recipe")
            }
        }
        isLoading = false
    }

    // Keep rating in sync with repository rating cache
    LaunchedEffect(ratingsCache) {
        ratingsCache[recipeId]?.let { cached ->
            currentRatingAvg = cached.ratingAvg
            currentRatingCount = cached.ratingCount
            currentMyRating = cached.myRating
        }
    }

    Dialog(
        onDismissRequest = { if (!isSavingToLibrary) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 600.dp)
                .heightIn(max = (windowLayout.heightDp * 0.88f).coerceAtMost(720.dp)),
            shape = RoundedCornerShape(NdTokens.CardRadius),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = AppLocaleManager.tr("ПРЕДПРОСМОТР РЕЦЕПТА", "RECIPE PREVIEW"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        com.aetnox.cooking.ui.theme.CookinLoadingIndicator(modifier = Modifier.size(36.dp))
                    }
                } else if (errorMessage != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = errorMessage ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                } else {
                    val recipe = parsedRecipe?.recipe
                    val ingredients = parsedRecipe?.ingredients ?: emptyList()
                    val steps = parsedRecipe?.steps ?: emptyList()
                    val authorSlug = cloudData?.authorSlug
                    val isSelf = userSession.isSelfAuthor(authorSlug)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Title
                        Text(
                            text = cloudData?.title ?: recipe?.title ?: "",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )

                        // Author
                        if (!authorSlug.isNullOrBlank()) {
                            Row(
                                modifier = Modifier
                                    .clickable {
                                        onDismiss()
                                        onNavigateToAuthor(authorSlug)
                                    }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "@$authorSlug",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        // Rating Section (Part 4)
                        CloudRatingCard(
                            cloudId = recipeId,
                            repository = repository,
                            authorSlug = authorSlug,
                            initialRatingAvg = currentRatingAvg,
                            initialRatingCount = currentRatingCount,
                            initialMyRating = currentMyRating,
                            isSelf = isSelf,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Time & Servings info
                        val totalMin = (recipe?.prepTimeMinutes ?: 0) + (recipe?.cookTimeMinutes ?: 0)
                        if (totalMin > 0 || (recipe?.baseServings ?: 0.0) > 0.0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                if (totalMin > 0) {
                                    Text(
                                        text = "⏱ $totalMin ${AppLocaleManager.tr("мин", "min")}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                if ((recipe?.baseServings ?: 0.0) > 0.0) {
                                    val servText = if (recipe?.baseServings?.let { it % 1.0 == 0.0 } == true)
                                        "${recipe.baseServings.toInt()} ${recipe.yieldUnit}"
                                    else
                                        "${recipe?.baseServings} ${recipe?.yieldUnit}"
                                    Text(
                                        text = "🍽 $servText",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                        // Ingredients
                        Text(
                            text = AppLocaleManager.tr("Ингредиенты (${ingredients.size}):", "Ingredients (${ingredients.size}):"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        ingredients.forEach { ing ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "• ${ing.name}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                val amountStr = if (ing.amount > 0) {
                                    val amt = if (ing.amount % 1.0 == 0.0) ing.amount.toInt().toString() else ing.amount.toString()
                                    "$amt ${ing.unit}"
                                } else ""
                                if (amountStr.isNotBlank()) {
                                    Text(
                                        text = amountStr,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                        // Steps
                        Text(
                            text = AppLocaleManager.tr("Шаги приготовления (${steps.size}):", "Preparation Steps (${steps.size}):"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        steps.sortedBy { it.stepNumber }.forEach { step ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = step.stepNumber.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                                Text(
                                    text = com.aetnox.cooking.domain.parser.StepTokenParser.cleanText(step.instructionText),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Chef notes if present
                        if (!recipe?.notes.isNullOrBlank() || !recipe?.chefHeatingType.isNullOrBlank()) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Text(
                                text = AppLocaleManager.tr("Заметки шефа:", "Chef's Notes:"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (!recipe?.notes.isNullOrBlank()) {
                                Text(
                                    text = recipe?.notes ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Google Translation Attribution
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = AppLocaleManager.tr("Переведено с помощью Google", "Translated by Google"),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Bottom actions
                if (!isLoading && errorMessage == null && cloudData != null) {
                    val isAlreadyLocal = localMatchId != null
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(AppLocaleManager.tr("Закрыть", "Close"))
                        }

                        if (isAlreadyLocal) {
                            Button(
                                onClick = {
                                    onDismiss()
                                    localMatchId?.let { onOpenLocalRecipe(it) }
                                },
                                modifier = Modifier.weight(2f),
                                shape = CircleShape
                            ) {
                                Icon(Icons.Default.RestaurantMenu, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(AppLocaleManager.tr("Открыть рецепт", "Open Recipe"))
                            }
                        } else {
                            Button(
                                onClick = {
                                    val data = cloudData
                                    if (data != null) {
                                        scope.launch {
                                            isSavingToLibrary = true
                                            try {
                                                val localId = repository.importSingleRecipeJson(data.payloadJson)
                                                repository.updateRecipeCloudInfo(localId, data.recipeId, data.accessCode)
                                                val saved = repository.getRecipeById(localId).first()
                                                if (saved != null) {
                                                    repository.recipeDao.updateRecipe(
                                                        saved.recipe.copy(
                                                            status = RecipeEntity.STATUS_PLANNED,
                                                            isFavorite = false,
                                                            rating = 0,
                                                            postCookNote = ""
                                                        )
                                                    )
                                                }
                                                isSavingToLibrary = false
                                                localMatchId = localId
                                                Toast.makeText(
                                                    context,
                                                    AppLocaleManager.tr("Рецепт сохранён в вашу книгу!", "Recipe saved to your book!"),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                                onDismiss()
                                                onOpenLocalRecipe(localId)
                                            } catch (e: Exception) {
                                                isSavingToLibrary = false
                                                Toast.makeText(
                                                    context,
                                                    e.localizedMessage ?: "Error saving",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    }
                                },
                                enabled = !isSavingToLibrary,
                                modifier = Modifier.weight(2f),
                                shape = CircleShape
                            ) {
                                if (isSavingToLibrary) {
                                    com.aetnox.cooking.ui.theme.CookinLoadingIndicator(modifier = Modifier.size(16.dp), color = MaterialTheme.colorScheme.onPrimary)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(AppLocaleManager.tr("Сохранение...", "Saving..."))
                                } else {
                                    Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(AppLocaleManager.tr("Сохранить в мою книгу", "Save to My Book"))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showGoogleAuthPrompt) {
        AlertDialog(
            onDismissRequest = { showGoogleAuthPrompt = false },
            title = {
                Text(
                    text = AppLocaleManager.tr("Требуется вход через Google", "Google Sign In Required"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = AppLocaleManager.tr(
                        "Чтобы оценивать облачные рецепты и защитить рейтинг от накрутки, войдите через Google-аккаунт.",
                        "To rate cloud recipes and prevent rating spam, please sign in with your Google account."
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showGoogleAuthPrompt = false
                        onGoogleSignInRequest?.invoke()
                    }
                ) {
                    Text(AppLocaleManager.tr("Войти через Google", "Sign in with Google"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showGoogleAuthPrompt = false }) {
                    Text(AppLocaleManager.tr("Позже", "Later"))
                }
            }
        )
    }
}
