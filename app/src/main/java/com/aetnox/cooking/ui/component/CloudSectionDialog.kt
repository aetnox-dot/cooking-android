package com.aetnox.cooking.ui.component

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.aetnox.cooking.ui.theme.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aetnox.cooking.data.repository.RecipeRepository
import com.aetnox.cooking.ui.screen.CloudHubScreen
import com.aetnox.cooking.ui.viewmodel.BackupViewModel

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CloudSectionDialog(
    onDismissRequest: () -> Unit,
    context: Context,
    backupViewModel: BackupViewModel,
    onDownloadRecipeSuccess: (Long) -> Unit,
    repository: RecipeRepository,
    onNavigateToAuthor: (String) -> Unit = {},
    onNavigateToCollection: (String, String?) -> Unit = { _, _ -> },
    onNavigateToRecipe: (Long) -> Unit = {},
    onNavigateToFavoriteAuthors: () -> Unit = {}
) {
    val visibility = remember { MutableTransitionState(false).apply { targetState = true } }
    val close = { visibility.targetState = false }
    // Keep the window and its content alive until the exit actually finishes.
    LaunchedEffect(visibility.isIdle, visibility.currentState, visibility.targetState) {
        if (visibility.isIdle && !visibility.currentState && !visibility.targetState) onDismissRequest()
    }
    val scheme = MaterialTheme.motionScheme
    Dialog(
        onDismissRequest = close,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        AnimatedVisibility(
            visibleState = visibility,
            modifier = Modifier.fillMaxSize(),
            enter = slideInHorizontally(scheme.defaultSpatialSpec()) { it / 12 } + fadeIn(scheme.defaultEffectsSpec()),
            exit = slideOutHorizontally(scheme.defaultSpatialSpec()) { it / 12 } + fadeOut(scheme.fastEffectsSpec())
        ) {
            CloudHubScreen(
                onNavigateBack = close,
                context = context,
                backupViewModel = backupViewModel,
                repository = repository,
                onNavigateToAuthor = onNavigateToAuthor,
                onNavigateToCollection = onNavigateToCollection,
                onNavigateToRecipe = onNavigateToRecipe,
                onNavigateToFavoriteAuthors = onNavigateToFavoriteAuthors,
                onDownloadRecipeSuccess = onDownloadRecipeSuccess
            )
        }
    }
}
