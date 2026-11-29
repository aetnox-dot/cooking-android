package com.aetnox.cooking.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.separatingHorizontalHingeBounds
import androidx.compose.material3.adaptive.separatingVerticalHingeBounds
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.toComposeRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker

enum class CookinWidthClass {
    COMPACT,
    MEDIUM,
    EXPANDED
}

@Immutable
data class CookinWindowLayout(
    val widthClass: CookinWidthClass = CookinWidthClass.COMPACT,
    val widthDp: Dp = 411.dp,
    val heightDp: Dp = 891.dp,
    val isCompactHeight: Boolean = false,
    val useNavRail: Boolean = false,
    val isMediumOrWider: Boolean = false,
    val isTwoPane: Boolean = false,
    val isTabletop: Boolean = false,
    val isBookMode: Boolean = false,
    val isSeparatingFold: Boolean = false,
    val horizontalHingeBounds: Rect? = null,
    val verticalHingeBounds: Rect? = null
) {
    /**
     * Optimal minimum column width for recipe/collection grid cards.
     * Preserves 2 columns on standard phones (~360-412dp), scales to 3-5 on foldables/tablets,
     * and prevents cramped cards on very narrow windows or large accessibility font scales.
     */
    fun recipeGridMinSize(fontScale: Float = 1f): Dp {
        val base = when {
            widthDp < 340.dp -> 200.dp
            widthClass == CookinWidthClass.EXPANDED -> 190.dp
            else -> 160.dp
        }
        val extraScale = ((fontScale - 1.15f).coerceAtLeast(0f)) * 70f
        return base + extraScale.dp
    }

    /**
     * Optimal minimum column width for wider horizontal list cards / catalog items / theme tiles.
     */
    fun listGridMinSize(baseMinWidth: Dp = 320.dp): Dp =
        if (widthDp < baseMinWidth) widthDp else baseMinWidth
}

val LocalCookinWindowLayout = staticCompositionLocalOf { CookinWindowLayout() }

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun rememberCookinWindowLayout(): CookinWindowLayout {
    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val windowLayoutInfo by remember(context, activity) {
        if (activity != null) {
            WindowInfoTracker.getOrCreate(context).windowLayoutInfo(activity)
        } else {
            kotlinx.coroutines.flow.flowOf(null)
        }
    }.collectAsStateWithLifecycle(initialValue = null)

    val density = LocalDensity.current
    val containerSize = LocalWindowInfo.current.containerSize
    val windowDpSize = with(density) { containerSize.toSize().toDpSize() }
    val sizeClass = adaptiveInfo.windowSizeClass
    val posture = adaptiveInfo.windowPosture

    val activeFoldingFeature = remember(windowLayoutInfo) {
        windowLayoutInfo?.displayFeatures?.filterIsInstance<FoldingFeature>()?.firstOrNull()
    }

    val widthClass = when {
        sizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND) ->
            CookinWidthClass.EXPANDED
        sizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND) ->
            CookinWidthClass.MEDIUM
        else -> CookinWidthClass.COMPACT
    }
    val isCompactHeight = !sizeClass.isHeightAtLeastBreakpoint(WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND)

    val isTabletop = (activeFoldingFeature?.state == FoldingFeature.State.HALF_OPENED &&
        activeFoldingFeature.orientation == FoldingFeature.Orientation.HORIZONTAL) ||
        posture.isTabletop
    val isBookMode = activeFoldingFeature?.state == FoldingFeature.State.HALF_OPENED &&
        activeFoldingFeature.orientation == FoldingFeature.Orientation.VERTICAL
    val isSeparatingFold = activeFoldingFeature?.isSeparating == true ||
        posture.separatingHorizontalHingeBounds.isNotEmpty() ||
        posture.separatingVerticalHingeBounds.isNotEmpty()

    val horizontalHinge = when {
        activeFoldingFeature != null && activeFoldingFeature.orientation == FoldingFeature.Orientation.HORIZONTAL ->
            activeFoldingFeature.bounds.toComposeRect()
        else -> posture.separatingHorizontalHingeBounds.firstOrNull()
    }
    val verticalHinge = when {
        activeFoldingFeature != null && activeFoldingFeature.orientation == FoldingFeature.Orientation.VERTICAL ->
            activeFoldingFeature.bounds.toComposeRect()
        else -> posture.separatingVerticalHingeBounds.firstOrNull()
    }

    return remember(
        widthClass,
        windowDpSize.width,
        windowDpSize.height,
        isCompactHeight,
        isTabletop,
        isBookMode,
        isSeparatingFold,
        horizontalHinge,
        verticalHinge
    ) {
        CookinWindowLayout(
            widthClass = widthClass,
            widthDp = windowDpSize.width,
            heightDp = windowDpSize.height,
            isCompactHeight = isCompactHeight,
            useNavRail = widthClass != CookinWidthClass.COMPACT || isCompactHeight,
            isMediumOrWider = widthClass != CookinWidthClass.COMPACT,
            isTwoPane = widthClass == CookinWidthClass.EXPANDED ||
                (widthClass == CookinWidthClass.MEDIUM && windowDpSize.width >= 700.dp),
            isTabletop = isTabletop,
            isBookMode = isBookMode,
            isSeparatingFold = isSeparatingFold,
            horizontalHingeBounds = horizontalHinge,
            verticalHingeBounds = verticalHinge
        )
    }
}

/**
 * Centers content on wide screens while keeping full width on compact phones.
 */
@Composable
fun CookinCenteredContent(
    modifier: Modifier = Modifier,
    maxWidth: Dp = 760.dp,
    contentAlignment: Alignment = Alignment.TopCenter,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = contentAlignment
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth(),
            content = content
        )
    }
}

@Composable
fun CookinCenteredScreenBox(
    modifier: Modifier = Modifier,
    maxWidth: Dp = 840.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = maxWidth)
                .fillMaxSize(),
            content = content
        )
    }
}

@Preview(name = "Phone", device = Devices.PHONE)
@Preview(name = "Phone Landscape", device = "spec:width=891dp,height=411dp,dpi=420")
@Preview(name = "Foldable", device = Devices.FOLDABLE)
@Preview(name = "Tablet", device = Devices.TABLET)
annotation class CookinFormFactorPreviews
