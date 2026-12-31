package com.mskd.flux.features.artwork.ui.composables

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.mskd.flux.core.model.artwork.ArtworkHeaderMode
import com.mskd.flux.core.model.artwork.ArtworkPageType
import com.mskd.flux.core.model.artwork.FullArtwork
import com.mskd.flux.core.model.artwork.headerPosterPath
import com.mskd.flux.mockups.MediaMockups
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.dimensions.portraitArtworkHeaderHeight
import com.mskd.flux.ui.dimensions.rememberIsTwoPaneArtworkLayout
import com.mskd.flux.ui.dimensions.rememberScreenDimensions
import com.mskd.flux.ui.dimensions.twoPaneArtworkHeaderWidth
import com.mskd.flux.ui.image.FluxImage
import com.mskd.flux.ui.image.Image
import com.mskd.flux.utils.extensions.tmdbImage

private const val MAX_BLURRED_POSTER_HEIGHT_FRACTION = 0.65f
private const val MAX_BLURRED_POSTER_WIDTH_FRACTION = 0.55f
private val MAX_BLURRED_POSTER_HEIGHT = 340.dp

private val BOTTOM_FULL_FADE_STOPS = listOf(
    0.75f to 0f,
    0.83f to 0.12f,
    0.90f to 0.38f,
    0.95f to 0.72f,
    1f to 1f,
)

/**
 * Axis along which the full-bleed Artwork header fades into the page background.
 */
enum class ArtworkFadeOrientation {
    VERTICAL,
    HORIZONTAL,
}

/**
 * Describes the fade gradient applied over [ArtworkImageFull]: its [orientation] and normalized
 * `(stop, alpha)` pairs.
 */
data class ArtworkFadeSpec(
    val orientation: ArtworkFadeOrientation,
    val stops: List<Pair<Float, Float>>,
)

private fun trailingEdgeFadeStops(isRtl: Boolean): List<Pair<Float, Float>> = if (isRtl) {
    listOf(
        0f to 1f,
        0.05f to 0.7f,
        0.12f to 0.25f,
        0.20f to 0f,
    )
} else {
    listOf(
        0.80f to 0f,
        0.88f to 0.25f,
        0.95f to 0.7f,
        1f to 1f,
    )
}

/**
 * Resolves the fade gradient specification for [ArtworkImageFull] based on layout mode:
 * portrait uses a bottom vertical ease-in fade starting at 75% height, while two-pane mode uses
 * only the trailing-edge horizontal fade (right in LTR, left in RTL).
 */
fun fullArtworkFadeSpec(
    isTwoPane: Boolean,
    isRtl: Boolean = false,
): ArtworkFadeSpec = if (isTwoPane) {
    ArtworkFadeSpec(
        orientation = ArtworkFadeOrientation.HORIZONTAL,
        stops = trailingEdgeFadeStops(isRtl = isRtl),
    )
} else {
    ArtworkFadeSpec(
        orientation = ArtworkFadeOrientation.VERTICAL,
        stops = BOTTOM_FULL_FADE_STOPS,
    )
}

private fun ArtworkFadeSpec.toBrush(background: Color): Brush {
    val colorStops = stops.map { (stop, alpha) ->
        stop to if (alpha == 0f) Color.Transparent else background.copy(alpha = alpha)
    }.toTypedArray()
    return when (orientation) {
        ArtworkFadeOrientation.VERTICAL -> Brush.verticalGradient(*colorStops)
        ArtworkFadeOrientation.HORIZONTAL -> Brush.horizontalGradient(*colorStops)
    }
}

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
    posterPath: String? = null,
    isTwoPane: Boolean = false,
    blurredPosterPadding: PaddingValues = PaddingValues(Design.Space.large),
    /** Page showing the image: with the user setting, it decides whether the blurred header is used. */
    pageType: ArtworkPageType,
    onClick: (() -> Unit)? = null,
) {
    val clickableModifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier

    when (ArtworkHeaderMode.of(pageType = pageType, blurredHeader = Design.global.oldBlurredHeader)) {
        ArtworkHeaderMode.BLURRED -> ArtworkImageBlurred(
            modifier = clickableModifier,
            fullArtwork = fullArtwork,
            posterPath = posterPath,
            isTwoPane = isTwoPane,
            posterPadding = blurredPosterPadding,
        )
        ArtworkHeaderMode.NORMAL -> ArtworkImageFull(
            modifier = clickableModifier,
            fullArtwork = fullArtwork,
            posterPath = posterPath,
            isTwoPane = isTwoPane,
        )
    }
}

@Composable
fun ArtworkImageFull(
    modifier: Modifier,
    fullArtwork: FullArtwork,
    posterPath: String? = null,
    isTwoPane: Boolean = false,
) {
    val imagePath = fullArtwork.artwork.headerPosterPath(seasonPosterPath = posterPath)
    val background = MaterialTheme.colorScheme.background
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val fadeBrush = fullArtworkFadeSpec(isTwoPane = isTwoPane, isRtl = isRtl).toBrush(background)

    Box(modifier = modifier) {
        FluxImage(
            modifier = Modifier.matchParentSize(),
            path = imagePath,
            contentDescription = fullArtwork.artwork.title,
        )

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(brush = fadeBrush)
        )
    }
}

@Composable
fun ArtworkImageBlurred(
    modifier: Modifier,
    fullArtwork: FullArtwork,
    posterPath: String? = null,
    isTwoPane: Boolean = false,
    ratio: Float = Design.Dimension.itemRatio,
    posterPadding: PaddingValues = PaddingValues(Design.Space.large),
) {
    val imageUrl = fullArtwork.artwork.headerPosterPath(seasonPosterPath = posterPath).tmdbImage
    val layoutDirection = LocalLayoutDirection.current
    val background = MaterialTheme.colorScheme.background
    val isRtl = layoutDirection == LayoutDirection.Rtl

    val imageRequest = ImageRequest.Builder(LocalPlatformContext.current)
        .data(imageUrl)
        .crossfade(true)
        .build()

    BoxWithConstraints(modifier = modifier) {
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
            contentDescription = null,
        )

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(brush = bottomBlurredGradient(background))
        )

        if (isTwoPane) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(brush = trailingEdgeGradient(background = background, isRtl = isRtl))
            )
        }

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
                    contentDescription = fullArtwork.artwork.title,
                )
            }
        }
    }
}

private fun bottomBlurredGradient(background: Color): Brush = Brush.verticalGradient(
    0.70f to Color.Transparent,
    0.80f to background.copy(alpha = .6f),
    0.90f to background.copy(alpha = .9f),
    1f to background,
)

private fun trailingEdgeGradient(
    background: Color,
    isRtl: Boolean,
): Brush = ArtworkFadeSpec(
    orientation = ArtworkFadeOrientation.HORIZONTAL,
    stops = trailingEdgeFadeStops(isRtl = isRtl),
).toBrush(background)

@FluxPreview
@Composable
fun ArtworkImage_Full_Preview() {
    FluxThemePreview {
        val screenDimensions = rememberScreenDimensions()
        val isTwoPane = rememberIsTwoPaneArtworkLayout()
        ArtworkImageFull(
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
                Modifier
                    .fillMaxWidth()
                    .height(
                        portraitArtworkHeaderHeight(
                            widthDp = screenDimensions.widthDp,
                            heightDp = screenDimensions.heightDp,
                        )
                    )
            },
            fullArtwork = MediaMockups.fullShow,
            isTwoPane = isTwoPane,
        )
    }
}

@FluxPreview
@Composable
fun ArtworkImage_Blurred_Preview() {
    FluxThemePreview {
        val screenDimensions = rememberScreenDimensions()
        val isTwoPane = rememberIsTwoPaneArtworkLayout()
        ArtworkImageBlurred(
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
                Modifier
                    .fillMaxWidth()
                    .height(
                        portraitArtworkHeaderHeight(
                            widthDp = screenDimensions.widthDp,
                            heightDp = screenDimensions.heightDp,
                        )
                    )
            },
            fullArtwork = MediaMockups.fullShow,
            isTwoPane = isTwoPane,
        )
    }
}
