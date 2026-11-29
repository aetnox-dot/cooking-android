package com.aetnox.cooking.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aetnox.cooking.R
import com.aetnox.cooking.ui.util.AppLocaleManager
import com.aetnox.cooking.ui.util.LogoColorOption
import com.aetnox.cooking.ui.util.LogoManager
import com.aetnox.cooking.ui.util.LogoStyle

@Composable
fun CookingAppLogo(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    val style = LogoManager.currentStyle.value
    val colorOpt = LogoManager.currentColorOption.value
    val tintColor = colorOpt.color ?: MaterialTheme.colorScheme.primary
    val logoDesc = AppLocaleManager.tr("Логотип Cooking", "Cooking Logo")

    // Adaptive icon drawables use a 108dp canvas with ~40% transparent margin around the chef hat;
    // scaling inside clipped bounds makes the actual emblem fill the requested size.
    when (style) {
        LogoStyle.ORIGINAL -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clipToBounds(),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                    contentDescription = logoDesc,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(scaleX = 1.65f, scaleY = 1.65f)
                )
            }
        }
        LogoStyle.MONOCHROME -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clipToBounds(),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_monochrome),
                    contentDescription = logoDesc,
                    colorFilter = ColorFilter.tint(tintColor),
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(scaleX = 1.65f, scaleY = 1.65f)
                )
            }
        }
        LogoStyle.SURFACE_BADGE -> {
            Surface(
                shape = CircleShape,
                color = tintColor.copy(alpha = 0.15f),
                modifier = modifier.size(size)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding((size * 0.1f).coerceAtLeast(3.dp))
                        .clipToBounds(),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_monochrome),
                        contentDescription = logoDesc,
                        colorFilter = ColorFilter.tint(tintColor),
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(scaleX = 1.55f, scaleY = 1.55f)
                    )
                }
            }
        }
    }
}
