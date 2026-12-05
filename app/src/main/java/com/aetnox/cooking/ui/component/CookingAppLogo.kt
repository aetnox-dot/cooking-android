package com.aetnox.cooking.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aetnox.cooking.R

/**
 * Фирменный векторный логотип-вордмарк для шапки приложения.
 * Без фона под буквами и без опции перевода/смены.
 */
@Composable
fun CookingAppLogo(
    modifier: Modifier = Modifier,
    height: Dp = 36.dp
) {
    val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val drawableRes = if (isDarkSurface) {
        R.drawable.ic_cookin_wordmark_dark
    } else {
        R.drawable.ic_cookin_wordmark
    }

    Image(
        painter = painterResource(id = drawableRes),
        contentDescription = "cookin",
        contentScale = ContentScale.Fit,
        alignment = Alignment.CenterStart,
        modifier = modifier
            .height(height)
            .widthIn(max = 152.dp)
    )
}

/**
 * Иконка ИИ-маскота: моти в поварском колпаке.
 */
@Composable
fun MochiAiIcon(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    contentDescription: String? = null
) {
    Image(
        painter = painterResource(id = R.drawable.ic_mochi_ai),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}
