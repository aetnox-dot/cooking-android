package com.aetnox.cooking.ui.component

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import com.aetnox.cooking.ui.theme.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aetnox.cooking.data.remote.ApiException
import com.aetnox.cooking.data.remote.SessionManager
import com.aetnox.cooking.data.remote.UserSessionData
import com.aetnox.cooking.data.repository.RecipeRepository
import com.aetnox.cooking.ui.util.AppLocaleManager
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun CloudRatingCard(
    cloudId: String,
    repository: RecipeRepository,
    modifier: Modifier = Modifier,
    authorSlug: String? = null,
    initialRatingAvg: Double = 0.0,
    initialRatingCount: Int = 0,
    initialMyRating: Int? = null,
    isSelf: Boolean = false
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val ratingsMap by repository.cloudRatings.collectAsState()
    val cached = ratingsMap[cloudId]

    var currentRatingAvg by remember(cached, initialRatingAvg) {
        mutableDoubleStateOf(cached?.ratingAvg ?: initialRatingAvg)
    }
    var currentRatingCount by remember(cached, initialRatingCount) {
        mutableIntStateOf(cached?.ratingCount ?: initialRatingCount)
    }
    var currentMyRating by remember(cached, initialMyRating) {
        mutableStateOf(cached?.myRating ?: initialMyRating)
    }

    var isRatingUpdating by remember { mutableStateOf(false) }
    var showGoogleAuthPrompt by remember { mutableStateOf(false) }

    val userSession by SessionManager.getSessionFlow(context).collectAsState(initial = UserSessionData())

    LaunchedEffect(cloudId) {
        if (cached == null && cloudId.isNotBlank()) {
            repository.getCloudRecipe(cloudId).onSuccess { resp ->
                repository.updateRatingCache(cloudId, resp.ratingAvg, resp.ratingCount, resp.myRating)
                currentRatingAvg = resp.ratingAvg
                currentRatingCount = resp.ratingCount
                currentMyRating = resp.myRating
            }
        }
    }

    val isRecipeSelf = isSelf || (authorSlug != null && userSession.isSelfAuthor(authorSlug))

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DotRatingBar(
                        rating = currentRatingAvg.roundToInt(),
                        dotSize = 10.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    val avgFormatted = String.format(java.util.Locale.US, "%.1f", currentRatingAvg)
                    Text(
                        text = if (currentRatingCount > 0) "$avgFormatted ($currentRatingCount)" else AppLocaleManager.tr("Нет оценок", "No ratings"),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (isRatingUpdating) {
                    com.aetnox.cooking.ui.theme.CookinLoadingIndicator(modifier = Modifier.size(14.dp))
                }
            }

            if (isRecipeSelf) {
                Text(
                    text = AppLocaleManager.tr("Ваш рецепт (оценка скрыта)", "Your recipe (rating disabled)"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (currentMyRating != null)
                            AppLocaleManager.tr("Ваша оценка: $currentMyRating ★", "Your rating: $currentMyRating ★")
                        else
                            AppLocaleManager.tr("Оцените рецепт:", "Rate this recipe:"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    DotRatingBar(
                        rating = currentMyRating ?: 0,
                        dotSize = 18.dp,
                        interactive = !isRatingUpdating,
                        onRatingSelected = { score ->
                            if (!userSession.isGoogleAccount && userSession.googleEmail.isNullOrBlank()) {
                                showGoogleAuthPrompt = true
                                return@DotRatingBar
                            }
                            scope.launch {
                                isRatingUpdating = true
                                if (currentMyRating == score) {
                                    val res = repository.removeRecipeRating(cloudId)
                                    res.onSuccess { resp ->
                                        currentRatingAvg = resp.ratingAvg
                                        currentRatingCount = resp.ratingCount
                                        currentMyRating = resp.myRating
                                    }.onFailure { err ->
                                        Toast.makeText(context, err.localizedMessage, Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    val res = repository.rateRecipe(cloudId, score)
                                    res.onSuccess { resp ->
                                        currentRatingAvg = resp.ratingAvg
                                        currentRatingCount = resp.ratingCount
                                        currentMyRating = resp.myRating
                                    }.onFailure { err ->
                                        if (err is ApiException && err.httpCode == 403 && err.errorCode == "GOOGLE_AUTH_REQUIRED") {
                                            showGoogleAuthPrompt = true
                                        } else {
                                            Toast.makeText(context, err.localizedMessage, Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                                isRatingUpdating = false
                            }
                        }
                    )
                }
            }
        }
    }

    if (showGoogleAuthPrompt) {
        AlertDialog(
            onDismissRequest = { showGoogleAuthPrompt = false },
            title = {
                Text(
                    text = AppLocaleManager.tr("Требуется вход через Google", "Google Sign-In Required"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = AppLocaleManager.tr(
                        "Чтобы оценивать облачные рецепты, войдите через Google в настройках профиля.",
                        "To rate cloud recipes, please sign in with Google in your profile settings."
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showGoogleAuthPrompt = false }) {
                    Text(AppLocaleManager.tr("Понятно", "Got it"))
                }
            }
        )
    }
}
