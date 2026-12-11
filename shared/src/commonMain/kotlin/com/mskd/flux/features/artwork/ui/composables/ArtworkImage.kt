package com.mskd.flux.features.artwork.ui.composables

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.mskd.flux.core.model.artwork.ArtworkHeaderMode
import com.mskd.flux.core.model.artwork.ArtworkPageType
import com.mskd.flux.core.model.artwork.Episode
import com.mskd.flux.core.model.artwork.FullArtwork
import com.mskd.flux.core.model.artwork.Media
import com.mskd.flux.core.model.artwork.artworkImagePath
import com.mskd.flux.mockups.MediaMockups
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.blurContent
import com.mskd.flux.ui.dimensions.rememberScreenDimensions
import com.mskd.flux.ui.image.FluxImage
import com.mskd.flux.ui.image.Image
import com.mskd.flux.ui.theme.FluxTheme
import com.mskd.flux.utils.extensions.tmdbImage

private const val MAX_BLURRED_POSTER_HEIGHT_FRACTION = 0.65f
private const val MAX_BLURRED_POSTER_WIDTH_FRACTION = 0.55f
private val MAX_BLURRED_POSTER_HEIGHT = 340.dp

/**
 * Computes the height of the frontal Poster in [ArtworkImageBlurred] for a container of
 * [containerWidth] by [containerHeight], keeping the Poster within the unobstructed area defined
 * by [topPadding], [bottomPadding] and [horizontalPadding] and capped so proportions stay balanced
 * across phones, foldables, tablets and landscape windows.
 */
fun blurredArtworkPosterHeight(
    containerWidth: Dp,
    containerHeight: Dp,
    topPadding: Dp = 0.dp,
    bottomPadding: Dp = 0.dp,
    horizontalPadding: Dp = 0.dp,
    posterRatio: Float = Design.Dimension.itemRatio,
): Dp {
    val availableHeight = (containerHeight - topPadding - bottomPadding).coerceAtLeast(0.dp)
    val availableWidth = (containerWidth - horizontalPadding).coerceAtLeast(0.dp)
    val maxWidth = minOf(availableWidth, containerWidth * MAX_BLURRED_POSTER_WIDTH_FRACTION)
    val maxHeightFromWidth = maxWidth / posterRatio
    val maxHeightFromContainer = containerHeight * MAX_BLURRED_POSTER_HEIGHT_FRACTION

    return minOf(
        availableHeight,
        maxHeightFromWidth,
        maxHeightFromContainer,
        MAX_BLURRED_POSTER_HEIGHT,
    )
}

@Composable
fun ArtworkImage(
    modifier: Modifier,
    fullArtwork: FullArtwork,
    selectedMedia: Media? = null,
    orientation: Orientation = Orientation.Vertical,
    hideSpoil: Boolean = false,
    blurredPosterPadding: PaddingValues = PaddingValues(Design.Space.large),
    /** Page showing the image: with the user setting, it decides whether the blurred header is used. */
    pageType: ArtworkPageType,
    onClick: (() -> Unit)? = null
) {

    val clickableModifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier

    when (ArtworkHeaderMode.of(pageType = pageType, blurredHeader = Design.global.oldBlurredHeader)) {
        ArtworkHeaderMode.BLURRED -> ArtworkImageBlurred(
            modifier = clickableModifier,
            fullArtwork = fullArtwork,
            posterPadding = blurredPosterPadding,
        )
        ArtworkHeaderMode.NORMAL -> ArtworkImageFull(
            modifier = clickableModifier,
            fullArtwork = fullArtwork,
            selectedMedia = selectedMedia,
            orientation = orientation,
            hideSpoil = hideSpoil
        )
    }

}

@Composable
fun ArtworkImageFull(
    modifier: Modifier,
    fullArtwork: FullArtwork,
    selectedMedia: Media? = null,
    orientation: Orientation = Orientation.Vertical,
    hideSpoil: Boolean = false
) {

    val episode = selectedMedia as? Episode
    val imagePath = episode?.imagePath ?: fullArtwork.artwork.artworkImagePath(ArtworkHeaderMode.NORMAL)
    var imageSize by remember { mutableIntStateOf(0) }

    Box(modifier = modifier.onSizeChanged { imageSize = if (orientation == Orientation.Vertical) it.height else it.width }) {

        FluxImage(
            modifier = Modifier
                .matchParentSize()
                // Stronger than the Episode thumbnails: the image is much larger, a light blur still shows the scene.
                .blurContent(blurred = hideSpoil, radius = 24.dp)
                .alpha(.8f),
            path = imagePath,
            contentDescription = "background ${fullArtwork.artwork.title}"
        )

        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (orientation == Orientation.Vertical) {
                        Modifier.background(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    MaterialTheme.colorScheme.background.copy(alpha = .1f),
                                    MaterialTheme.colorScheme.background.copy(alpha = .3f),
                                    MaterialTheme.colorScheme.background.copy(alpha = .5f),
                                    MaterialTheme.colorScheme.background.copy(alpha = .7f),
                                    MaterialTheme.colorScheme.background.copy(alpha = .9f),
                                    MaterialTheme.colorScheme.background,
                                ),
                                startY = imageSize * .6f,
                                endY = Float.POSITIVE_INFINITY
                            )
                        )
                    } else {
                        Modifier
                    }
                )
        )

    }

}

@Composable
fun ArtworkImageBlurred(
    modifier: Modifier,
    fullArtwork: FullArtwork,
    ratio: Float = Design.Dimension.itemRatio,
    posterPadding: PaddingValues = PaddingValues(Design.Space.large),
) {

    val imageUrl = fullArtwork.artwork.artworkImagePath(ArtworkHeaderMode.BLURRED).tmdbImage
    val layoutDirection = LocalLayoutDirection.current

    var imageHeight by remember { mutableIntStateOf(0) }
    val imageRequest = ImageRequest.Builder(LocalPlatformContext.current)
        .data(imageUrl)
        .crossfade(true)
        .build()

    BoxWithConstraints(modifier = modifier.onSizeChanged { imageHeight = it.height }) {
        val horizontalPadding =
            posterPadding.calculateStartPadding(layoutDirection) +
                posterPadding.calculateEndPadding(layoutDirection)
        val posterHeight = blurredArtworkPosterHeight(
            containerWidth = maxWidth,
            containerHeight = maxHeight,
            topPadding = posterPadding.calculateTopPadding(),
            bottomPadding = posterPadding.calculateBottomPadding(),
            horizontalPadding = horizontalPadding,
            posterRatio = ratio,
        )

        AsyncImage(
            modifier = Modifier
                .matchParentSize()
                .blur(radius = 15.dp),
            model = imageRequest,
            contentScale = ContentScale.Crop,
            placeholder = Image.placeholder,
            error = Image.error,
            alpha = .9f,
            contentDescription = "background ${fullArtwork.artwork.title}"
        )

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            MaterialTheme.colorScheme.background.copy(alpha = .6f),
                            MaterialTheme.colorScheme.background.copy(alpha = .9f),
                            MaterialTheme.colorScheme.background,
                        ),
                        startY = imageHeight * .7f,
                        endY = Float.POSITIVE_INFINITY
                    )
                )
        )

        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(posterPadding),
            contentAlignment = Alignment.Center,
        ) {
            if (posterHeight > 0.dp) {
                AsyncImage(
                    modifier = Modifier
                        .height(posterHeight)
                        .aspectRatio(ratio, matchHeightConstraintsFirst = true)
                        .clip(Design.shapes.corners),
                    model = imageRequest,
                    contentScale = ContentScale.Crop,
                    placeholder = Image.placeholder,
                    error = Image.error,
                    contentDescription = fullArtwork.artwork.title
                )
            }
        }

    }

}

@FluxPreview
@Composable
fun ArtworkImage_Full_Preview() {
    FluxTheme {
        ArtworkImageFull(
            modifier = Modifier.aspectRatio(6f / 5f),
            fullArtwork = MediaMockups.fullShow,
            selectedMedia = MediaMockups.fullShow.episodes.first(),
        )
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
fun ArtworkImage_Blurred_Preview() {
    FluxThemePreview {
        val screenDimensions = rememberScreenDimensions()
        val imageAspectRatio = artworkHeaderAspectRatio(
            widthDp = screenDimensions.widthDp,
            heightDp = screenDimensions.heightDp,
        )
        ArtworkImageBlurred(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(imageAspectRatio),
            fullArtwork = MediaMockups.fullShow,
        )
    }
}