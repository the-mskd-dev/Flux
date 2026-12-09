package com.mskd.flux.features.artwork.ui.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.mskd.flux.core.model.artwork.ArtworkPageType
import com.mskd.flux.core.model.artwork.FullArtwork
import com.mskd.flux.core.model.artwork.Media
import com.mskd.flux.mockups.MediaMockups
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.bleedHorizontal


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
    buttons: (@Composable (Modifier) -> Unit)? = null,
) {

    Box(
        modifier = modifier
            .bleedHorizontal()
            .fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter
    ) {

        ArtworkImage(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4F/5F),
            fullArtwork = fullArtwork,
            selectedMedia = selectedMedia,
            hideSpoil = hideSpoil,
            pageType = pageType,
            onClick = onImageClick
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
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

            buttons?.invoke(Modifier)

        }

    }

}

@FluxPreview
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
