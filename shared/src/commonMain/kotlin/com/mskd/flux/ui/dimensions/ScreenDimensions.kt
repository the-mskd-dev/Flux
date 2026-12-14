package com.mskd.flux.ui.dimensions

import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.window.core.layout.WindowSizeClass


data class ScreenDimensions(
    val widthDp: Dp,
    val heightDp: Dp,
    val isLarge: Boolean,
)

@Composable
fun rememberScreenDimensions(): ScreenDimensions {

    val containerSize = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    val widthDp = with(density) { containerSize.width.toDp() }
    val heightDp = with(density) { containerSize.height.toDp() }
    val isLarge = currentWindowAdaptiveInfoV2().windowSizeClass
        .isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)

    return ScreenDimensions(
        widthDp = widthDp,
        heightDp = heightDp,
        isLarge = isLarge,
    )
}