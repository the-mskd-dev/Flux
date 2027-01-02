package com.mskd.flux.features.artwork.ui

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mskd.flux.core.model.artwork.ArtworkPageType
import com.mskd.flux.core.model.artwork.FullArtwork
import com.mskd.flux.core.model.artwork.Media
import com.mskd.flux.features.artwork.ui.composables.ArtworkFloatingPlayButton
import com.mskd.flux.features.artwork.ui.composables.ArtworkHeader
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.bleedHorizontal
import com.mskd.flux.ui.components.FluxScaffold
import com.mskd.flux.ui.plus

private val FLOATING_PLAY_BUTTON_BOTTOM_CLEARANCE = 88.dp

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun ArtworkScaffold(
    fullArtwork: FullArtwork,
    selectedMedia: Media? = null,
    pageType: ArtworkPageType,
    onBack: () -> Unit,
    onImageClick: () -> Unit = {},
    hideSpoil: Boolean = false,
    onFloatingPlay: ((Media) -> Unit)? = null,
    topBarActions: @Composable (RowScope.() -> Unit),
    buttons: @Composable ((Modifier) -> Unit)? = null,
    content: LazyListScope.(startPadding: Dp, endPadding: Dp) -> Unit,
) {
    val layoutDirection = LocalLayoutDirection.current
    val hasFloatingPlayButton = selectedMedia != null && onFloatingPlay != null
    val lazyListState = rememberLazyListState()
    var listTopInRootPx by remember { mutableFloatStateOf(0f) }
    var topBarHeightPx by remember { mutableFloatStateOf(0f) }
    var headerPlayButtonTopPx by remember { mutableStateOf<Float?>(null) }

    val showFloatingPlayButton by remember(hasFloatingPlayButton) {
        derivedStateOf {
            hasFloatingPlayButton && shouldShowFloatingPlayButton(
                firstVisibleItemIndex = lazyListState.firstVisibleItemIndex,
                headerPlayButtonTopPx = headerPlayButtonTopPx,
                topBarBottomPx = listTopInRootPx + topBarHeightPx,
            )
        }
    }

    SharedTransitionLayout {
        val sharedTransitionScope = this
        CompositionLocalProvider(
            LocalArtworkPlayButtonTransition provides ArtworkPlayButtonTransitionState(
                isFloating = showFloatingPlayButton,
                sharedTransitionScope = if (hasFloatingPlayButton) sharedTransitionScope else null,
            )
        ) {
            FluxScaffold(
                title = fullArtwork.artwork.title,
                animatedTitle = true,
                onBackTap = onBack,
                actions = topBarActions,
                floatingActionButton = {
                    if (selectedMedia != null && onFloatingPlay != null) {
                        ArtworkFloatingPlayButton(
                            visible = showFloatingPlayButton,
                            media = selectedMedia,
                            onPlay = onFloatingPlay,
                            sharedTransitionScope = sharedTransitionScope,
                        )
                    }
                },
            ) { innerPadding ->

                val density = LocalDensity.current
                val currentTopBarHeightPx = with(density) { innerPadding.calculateTopPadding().toPx() }
                SideEffect { topBarHeightPx = currentTopBarHeightPx }

                val startPadding = innerPadding.calculateStartPadding(layoutDirection)
                val endPadding = innerPadding.calculateEndPadding(layoutDirection)

                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag(ArtworkFloatingPlayButtonTags.SCROLL_LIST)
                        .onGloballyPositioned { listTopInRootPx = it.positionInRoot().y },
                    verticalArrangement = Arrangement.spacedBy(Design.Space.large),
                    contentPadding = innerPadding.plus(
                        includeTop = false,
                        horizontal = Design.Space.medium,
                        bottom = if (hasFloatingPlayButton) FLOATING_PLAY_BUTTON_BOTTOM_CLEARANCE else Design.Space.large,
                    ),
                ) {
                    item {

                        ArtworkHeader(
                            modifier = Modifier
                                .bleedHorizontal(
                                    start = startPadding,
                                    end = endPadding,
                                ),
                            fullArtwork = fullArtwork,
                            selectedMedia = selectedMedia,
                            pageType = pageType,
                            hideSpoil = hideSpoil,
                            onImageClick = onImageClick,
                            buttonsModifier = if (hasFloatingPlayButton) {
                                Modifier.onGloballyPositioned { coordinates ->
                                    headerPlayButtonTopPx = coordinates.positionInRoot().y
                                }
                            } else {
                                Modifier
                            },
                            buttons = buttons
                        )

                    }

                    content(startPadding,endPadding)

                }

            }
        }
    }

}