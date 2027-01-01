package com.mskd.flux.ui.dimensions

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.ExperimentalMediaQueryApi
import androidx.compose.ui.UiMediaScope
import androidx.compose.ui.derivedMediaQuery
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.window.core.layout.WindowSizeClass
import com.mskd.flux.ui.Design

private const val MAX_PORTRAIT_HEADER_HEIGHT_FRACTION = 0.70f
private const val MAX_TWO_PANE_HEADER_WIDTH_FRACTION = 0.45f
private val TARGET_SEASON_CARD_WIDTH = 140.dp
private const val MAX_SEASONS_COLUMNS = 5

/**
 * Returns true when the window is intersected by a half-opened vertical hinge (book posture).
 */
@OptIn(ExperimentalMediaQueryApi::class)
fun isBookPosture(posture: UiMediaScope.WindowPosture): Boolean =
    posture.folds.any {
        it.state == UiMediaScope.FoldState.HalfOpened &&
            it.orientation == UiMediaScope.FoldOrientation.Vertical
    }

/**
 * Determines whether an Artwork page should render in 2-pane mode (fixed left Poster pane + scrollable
 * right content pane) based on window dimensions and foldable book posture.
 */
fun shouldUseTwoPaneArtworkLayout(
    widthDp: Dp,
    heightDp: Dp,
    isBookPosture: Boolean = false,
): Boolean =
    isBookPosture ||
        widthDp >= WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND.dp ||
        (widthDp > heightDp && widthDp >= WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND.dp)

/**
 * Observes [UiMediaScope] via [derivedMediaQuery] and returns whether the Artwork page should use
 * the 2-pane layout.
 */
@OptIn(ExperimentalMediaQueryApi::class)
@Composable
fun rememberIsTwoPaneArtworkLayout(): Boolean {
    val isTwoPane by derivedMediaQuery {
        shouldUseTwoPaneArtworkLayout(
            widthDp = windowWidth,
            heightDp = windowHeight,
            isBookPosture = isBookPosture(windowPosture),
        )
    }
    return isTwoPane
}

/**
 * Computes the height of the portrait Artwork header: full-width 2:3 Poster capped at 70% of the
 * window height so content below remains visible on wider portrait displays.
 */
fun portraitArtworkHeaderHeight(widthDp: Dp, heightDp: Dp): Dp =
    minOf(widthDp / Design.Dimension.itemRatio, heightDp * MAX_PORTRAIT_HEADER_HEIGHT_FRACTION)

/**
 * Computes the width of the fixed left Artwork header pane in 2-pane mode: full-height 2:3 Poster
 * capped at 45% of the container width so the right content pane keeps sufficient space.
 */
fun twoPaneArtworkHeaderWidth(containerWidth: Dp, containerHeight: Dp): Dp =
    minOf(containerHeight * Design.Dimension.itemRatio, containerWidth * MAX_TWO_PANE_HEADER_WIDTH_FRACTION)

/**
 * Computes the number of season columns from the measured container width, targeting ~140dp per card
 * and clamping cleanly between [defaultColumns] (at least 1) and 5.
 */
fun seasonsColumnsForWidth(containerWidthDp: Dp, defaultColumns: Int): Int {
    val minColumns = defaultColumns.coerceAtLeast(1)
    if (!containerWidthDp.isSpecified || containerWidthDp <= 0.dp) return minColumns
    val maxColumns = maxOf(minColumns, MAX_SEASONS_COLUMNS)
    val computed = (containerWidthDp / TARGET_SEASON_CARD_WIDTH).toInt()
    return computed.coerceIn(minColumns, maxColumns)
}
