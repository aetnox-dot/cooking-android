package com.aetnox.cooking.ui.theme

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment

/** Retargetable, paired motion for inline panels; content lives until exit completes. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun cookinExpandIn(): EnterTransition =
    expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec(), expandFrom = Alignment.Top) +
        fadeIn(MaterialTheme.motionScheme.fastEffectsSpec())

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun cookinCollapseOut(): ExitTransition =
    shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec(), shrinkTowards = Alignment.Top) +
        fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())
