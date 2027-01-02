package com.mskd.flux.features.artwork.ui.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import com.mskd.flux.core.model.artwork.ArtworkPageType
import com.mskd.flux.core.model.artwork.FullArtwork
import com.mskd.flux.core.model.artwork.Media
import com.mskd.flux.features.customization.domain.datastore.CustomizationDataStore
import com.mskd.flux.mockups.MediaMockups
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.UiCommon
import com.mskd.flux.ui.bleedHorizontal
import com.mskd.flux.ui.components.fluxSafeSystemInsets
import com.mskd.flux.ui.dimensions.rememberScreenDimensions

private const val PORTRAIT_HEIGHT_TO_WIDTH_THRESHOLD = 5f / 4f
private const val ULTRAWIDE_WIDTH_TO_HEIGHT_THRESHOLD = 4f / 3f

/**
 * Adaptive aspect ratio for the Artwork image in [ArtworkHeader]:
 * - `4:5` on compact vertical windows (phone portrait, narrow tall windows)
 * - `21:9` on wide landscape windows (phone landscape, tablet landscape, desktop/DeX)
 * - `16:9` otherwise (unfolded foldables, tablet portrait, compact square/split windows)
 */
fun artworkHeaderAspectRatio(
    widthDp: Dp,
    heightDp: Dp,
): Float = when {
    widthDp < WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND.dp &&
        heightDp >= widthDp * PORTRAIT_HEIGHT_TO_WIDTH_THRESHOLD -> Design.Ratio.portrait
    widthDp >= WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND.dp &&
        (heightDp < WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND.dp ||
            widthDp >= heightDp * ULTRAWIDE_WIDTH_TO_HEIGHT_THRESHOLD) -> Design.Ratio.ultrawide
    else -> Design.Ratio.landscape
}

/**
 * Header of an Artwork page in the regular layout: the Artwork image across the whole screen width,
 * the Artwork title over the bottom of the image, and the page [buttons] below.
 *
 * @param pageType page showing the header: with the user setting, it decides whether the blurred header is used.
 */
@Composable
fun ArtworkHeader(
    modifier: Modifier = Modifier,
    fullArtwork: FullArtwork,
    selectedMedia: Media? = null,
    pageType: ArtworkPageType,
    hideSpoil: Boolean = false,
    onImageClick: () -> Unit,
    buttonsModifier: Modifier = Modifier,
    buttons: (@Composable (Modifier) -> Unit)? = null,
) {
    val screenDimensions = rememberScreenDimensions()
    val imageAspectRatio = artworkHeaderAspectRatio(
        widthDp = screenDimensions.widthDp,
        heightDp = screenDimensions.heightDp,
    )
    val density = LocalDensity.current
    var bottomOverlayHeight by remember { mutableStateOf(0.dp) }
    val topInset = fluxSafeSystemInsets
        .only(WindowInsetsSides.Top)
        .asPaddingValues()
        .calculateTopPadding()
    val blurredPosterPadding = PaddingValues(
        top = maxOf(topInset + Design.Space.medium, Design.Space.large),
        bottom = if (bottomOverlayHeight > 0.dp) {
            bottomOverlayHeight + Design.Space.medium
        } else {
            Design.Space.large
        },
        start = Design.Space.large,
        end = Design.Space.large,
    )

    Box(
        modifier = modifier
            .bleedHorizontal()
            .fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter
    ) {

        ArtworkImage(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(imageAspectRatio),
            fullArtwork = fullArtwork,
            selectedMedia = selectedMedia,
            hideSpoil = hideSpoil,
            blurredPosterPadding = blurredPosterPadding,
            pageType = pageType,
            onClick = onImageClick
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { bottomOverlayHeight = with(density) { it.height.toDp() } },
            verticalArrangement = Arrangement.spacedBy(Design.Space.medium),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            if (pageType != ArtworkPageType.SEASON && !Design.global.oldBlurredHeader) {
                ArtworkTitle(
                    modifier = Modifier
                        .padding(horizontal = Design.Space.large)
                        .wrapContentWidth(),
                    artwork = fullArtwork.artwork,
                )
            }

            buttons?.invoke(buttonsModifier)

        }

    }

}

@FluxPreview
@Preview(
    name = "4. Phone Landscape",
    group = "Devices",
    device = "spec:parent=pixel_9_pro_xl,orientation=landscape",
    showBackground = true
)
@Composable
fun ArtworkHeader_Preview() {
    FluxThemePreview {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {

            ArtworkHeader(
                modifier = Modifier.fillMaxWidth(),
                fullArtwork = MediaMockups.fullMovie,
                selectedMedia = MediaMockups.movie,
                pageType = ArtworkPageType.MOVIE,
                onImageClick = {},
                buttons = { modifier -> ArtworkButtons(modifier = modifier, media = MediaMockups.movie, onPlay = {}, onChangeWatchStatus = {}) }
            )

        }
    }
}

@FluxPreview
@Preview(
    name = "4. Phone Landscape",
    group = "Devices",
    device = "spec:parent=pixel_9_pro_xl,orientation=landscape",
    showBackground = true
)
@Composable
fun ArtworkHeader_Blurred_Preview() {
    FluxThemePreview(
        customization = CustomizationDataStore.State(
            uiTheme = UiCommon.THEME.DARK,
            oldBlurredHeader = true,
        )
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {

            ArtworkHeader(
                modifier = Modifier.fillMaxWidth(),
                fullArtwork = MediaMockups.fullMovie,
                selectedMedia = MediaMockups.movie,
                pageType = ArtworkPageType.MOVIE,
                onImageClick = {},
                buttons = { modifier -> ArtworkButtons(modifier = modifier, media = MediaMockups.movie, onPlay = {}, onChangeWatchStatus = {}) }
            )

        }
    }
}
