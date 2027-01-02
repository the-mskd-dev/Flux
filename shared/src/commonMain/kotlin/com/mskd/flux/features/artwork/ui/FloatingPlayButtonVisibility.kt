package com.mskd.flux.features.artwork.ui

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.compositionLocalOf

internal const val ARTWORK_PLAY_BUTTON_SHARED_KEY = "artwork_play_button"

@OptIn(ExperimentalSharedTransitionApi::class)
internal data class ArtworkPlayButtonTransitionState(
    val isFloating: Boolean = false,
    val sharedTransitionScope: SharedTransitionScope? = null,
)

@OptIn(ExperimentalSharedTransitionApi::class)
internal val LocalArtworkPlayButtonTransition = compositionLocalOf {
    ArtworkPlayButtonTransitionState()
}

object ArtworkFloatingPlayButtonTags {
    const val FLOATING_PLAY_BUTTON = "artwork_floating_play_button"
    const val SCROLL_LIST = "artwork_scroll_list"
}

/**
 * Determines whether the floating play button should be visible based on the scroll state
 * and the header play button's top edge relative to the top app bar's bottom edge.
 */
fun shouldShowFloatingPlayButton(
    firstVisibleItemIndex: Int,
    headerPlayButtonTopPx: Float?,
    topBarBottomPx: Float,
): Boolean {
    if (firstVisibleItemIndex > 0) return true
    val buttonTop = headerPlayButtonTopPx ?: return false
    return buttonTop <= topBarBottomPx
}
