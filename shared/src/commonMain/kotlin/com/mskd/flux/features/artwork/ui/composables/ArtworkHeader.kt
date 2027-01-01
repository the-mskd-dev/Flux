package com.mskd.flux.features.artwork.ui.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import com.mskd.flux.core.model.artwork.ArtworkPageType
import com.mskd.flux.core.model.artwork.FullArtwork
import com.mskd.flux.features.customization.domain.datastore.CustomizationDataStore
import com.mskd.flux.mockups.MediaMockups
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.UiCommon
import com.mskd.flux.ui.bleedHorizontal
import com.mskd.flux.ui.components.fluxSafeSystemInsets
import com.mskd.flux.ui.dimensions.portraitArtworkHeaderHeight
import com.mskd.flux.ui.dimensions.rememberIsTwoPaneArtworkLayout
import com.mskd.flux.ui.dimensions.rememberScreenDimensions
import com.mskd.flux.ui.dimensions.twoPaneArtworkHeaderWidth

/**
 * Header of an Artwork page: renders the Poster across the top in portrait mode or pinned
 * edge-to-edge in the left pane in two-pane mode, with the Artwork title and page [buttons]
 * overlaid at the bottom.
 *
 * @param pageType page showing the header: with the user setting, it decides whether the blurred header is used.
 */
@Composable
fun ArtworkHeader(
    modifier: Modifier = Modifier,
    fullArtwork: FullArtwork,
    posterPath: String? = null,
    pageType: ArtworkPageType,
    isTwoPane: Boolean = false,
    onImageClick: () -> Unit,
    buttons: (@Composable (Modifier) -> Unit)? = null,
) {
    val screenDimensions = rememberScreenDimensions()
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    var bottomOverlayHeight by remember { mutableStateOf(0.dp) }

    val safeInsets = fluxSafeSystemInsets.asPaddingValues()
    val topInset = safeInsets.calculateTopPadding()
    val startInset = safeInsets.calculateStartPadding(layoutDirection)
    val bottomInset = safeInsets.calculateBottomPadding()

    val showTitle = pageType != ArtworkPageType.SEASON && !Design.global.oldBlurredHeader && fullArtwork.artwork.showLogo
    val hasOverlayContent = showTitle || buttons != null

    val blurredPosterPadding = PaddingValues(
        top = maxOf(topInset + Design.Space.medium, Design.Space.large),
        bottom = if (hasOverlayContent && bottomOverlayHeight > 0.dp) {
            bottomOverlayHeight + Design.Space.medium
        } else if (isTwoPane) {
            bottomInset + Design.Space.large
        } else {
            Design.Space.large
        },
        start = if (isTwoPane) {
            maxOf(startInset + Design.Space.medium, Design.Space.large)
        } else {
            Design.Space.large
        },
        end = Design.Space.large,
    )

    Box(
        modifier = if (isTwoPane) {
            modifier.fillMaxSize()
        } else {
            modifier
                .bleedHorizontal()
                .fillMaxWidth()
        },
        contentAlignment = Alignment.BottomCenter,
    ) {
        ArtworkImage(
            modifier = if (isTwoPane) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxWidth()
                    .height(
                        portraitArtworkHeaderHeight(
                            widthDp = screenDimensions.widthDp,
                            heightDp = screenDimensions.heightDp,
                        )
                    )
            },
            fullArtwork = fullArtwork,
            posterPath = posterPath,
            isTwoPane = isTwoPane,
            blurredPosterPadding = blurredPosterPadding,
            pageType = pageType,
            onClick = onImageClick,
        )

        if (hasOverlayContent) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { bottomOverlayHeight = with(density) { it.height.toDp() } }
                    .padding(
                        start = if (isTwoPane) startInset + Design.Space.medium else Design.Space.medium,
                        end = Design.Space.medium,
                        bottom = if (isTwoPane) bottomInset + Design.Space.medium else 0.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(Design.Space.medium),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (showTitle) {
                    ArtworkTitle(
                        modifier = Modifier
                            .padding(horizontal = Design.Space.small)
                            .wrapContentWidth(),
                        artwork = fullArtwork.artwork,
                    )
                }

                buttons?.invoke(Modifier)
            }
        }
    }
}

@FluxPreview
@Composable
fun ArtworkHeader_Preview() {
    FluxThemePreview {
        ArtworkHeaderPreviewContainer()
    }
}

@FluxPreview
@Composable
fun ArtworkHeader_Blurred_Preview() {
    FluxThemePreview(
        customization = CustomizationDataStore.State(
            uiTheme = UiCommon.THEME.DARK,
            oldBlurredHeader = true,
        )
    ) {
        ArtworkHeaderPreviewContainer()
    }
}

@Composable
private fun ArtworkHeaderPreviewContainer() {
    val screenDimensions = rememberScreenDimensions()
    val isTwoPane = rememberIsTwoPaneArtworkLayout()
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = if (isTwoPane) Alignment.TopStart else Alignment.TopCenter,
    ) {
        ArtworkHeader(
            modifier = if (isTwoPane) {
                Modifier
                    .width(
                        twoPaneArtworkHeaderWidth(
                            containerWidth = screenDimensions.widthDp,
                            containerHeight = screenDimensions.heightDp,
                        )
                    )
                    .fillMaxHeight()
            } else {
                Modifier.fillMaxWidth()
            },
            fullArtwork = MediaMockups.fullMovie,
            pageType = ArtworkPageType.MOVIE,
            isTwoPane = isTwoPane,
            onImageClick = {},
            buttons = { modifier ->
                ArtworkButtons(
                    modifier = modifier,
                    media = MediaMockups.movie,
                    onPlay = {},
                    onChangeWatchStatus = {},
                )
            },
        )
    }
}
