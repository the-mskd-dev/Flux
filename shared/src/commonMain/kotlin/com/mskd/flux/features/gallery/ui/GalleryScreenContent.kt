package com.mskd.flux.features.gallery.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.toSize
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.mskd.flux.features.gallery.domain.model.GalleryImage
import com.mskd.flux.features.gallery.domain.model.GalleryImageType
import com.mskd.flux.features.gallery.domain.model.thumbnailUrl
import com.mskd.flux.features.gallery.presentation.ArtworkImageButton
import com.mskd.flux.features.gallery.presentation.GalleryFailure
import com.mskd.flux.features.gallery.presentation.GalleryIntent
import com.mskd.flux.features.gallery.ui.viewer.GalleryViewer
import com.mskd.flux.mockups.MovieMockups
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.components.FluxScaffold
import com.mskd.flux.ui.components.buttons.FluxTextButton
import com.mskd.flux.ui.dimensions.rememberScreenDimensions
import com.mskd.flux.ui.image.Image
import com.mskd.flux.ui.plus
import com.mskd.flux.ui.text.Text
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.gallery_empty
import flux.shared.generated.resources.oups_an_error_occured
import flux.shared.generated.resources.retry
import flux.shared.generated.resources.unavailable_check_connection
import org.jetbrains.compose.resources.stringResource

@Composable
fun GalleryScreenContent(
    title: String,
    images: List<GalleryImage>,
    failure: GalleryFailure? = null,
    viewerIndex: Int? = null,
    imageDownloadRunning: Boolean = false,
    artworkImageButton: ArtworkImageButton = ArtworkImageButton.HIDDEN,
    selectedTypes: Set<GalleryImageType> = emptySet(),
    languages: List<String?> = emptyList(),
    selectedLanguages: Set<String?> = emptySet(),
    filterSheetVisible: Boolean = false,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    sendIntent: (GalleryIntent) -> Unit,
) {

    val columns = if (rememberScreenDimensions().isLarge) 3 else 2
    val gridState = rememberLazyStaggeredGridState()
    fun GalleryImage.key() = "$type$path"

    // Bounds of the thumbnails on screen, in root coordinates, so the dismissed viewer image flies back to its own.
    // Only read when the viewer closes, hence a plain map rather than a state.
    val thumbnailBounds = remember { mutableMapOf<String, Rect>() }
    // The thumbnail of the image shown in the viewer is hidden, as the viewer image stands for it
    val viewedKey = viewerIndex?.let { images.getOrNull(it) }?.key()

    // Whether the viewer closes with its image back on the thumbnail, read by the transition when it closes
    var viewerReturnedToThumbnail by remember { mutableStateOf(false) }

    // Keeps the thumbnail of the viewed image on screen, so the viewer image always has a place to go back to
    val imagesOffset = if (failure != null) 2 else 1
    LaunchedEffect(viewerIndex) {
        val itemIndex = (viewerIndex ?: return@LaunchedEffect) + imagesOffset
        if (gridState.layoutInfo.visibleItemsInfo.none { it.index == itemIndex }) gridState.scrollToItem(itemIndex)
    }

    Box(modifier = Modifier.fillMaxSize()) {

        FluxScaffold(
            title = title,
            onBackTap = { sendIntent(GalleryIntent.OnBackTap) }
        ) { innerPadding ->

            if (images.isEmpty() && failure == null) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    GalleryFilters(
                        modifier = Modifier.align(Alignment.TopEnd).fillMaxWidth().padding(horizontal = Design.Space.medium, vertical = Design.Space.small),
                        sendIntent = sendIntent
                    )
                    Text.Content.Title(
                        text = stringResource(Res.string.gallery_empty),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                return@FluxScaffold
            }

            LazyVerticalStaggeredGrid(
                state = gridState,
                modifier = Modifier
                    .fillMaxSize()
                    .consumeWindowInsets(innerPadding),
                columns = StaggeredGridCells.Fixed(columns),
                contentPadding = innerPadding.plus(
                    top = Design.Space.small,
                    bottom = Design.Space.medium,
                    horizontal = Design.Space.medium,
                ),
                horizontalArrangement = Arrangement.spacedBy(Design.Space.small),
                verticalItemSpacing = Design.Space.small,
            ) {

                item(span = StaggeredGridItemSpan.FullLine) {
                    GalleryFilters(modifier = Modifier.animateItem(), sendIntent = sendIntent)
                }

                if (failure != null) {
                    item(span = StaggeredGridItemSpan.FullLine) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text.Content.Body(
                                text = stringResource(
                                    if (failure == GalleryFailure.OFFLINE) Res.string.unavailable_check_connection
                                    else Res.string.oups_an_error_occured
                                ),
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            FluxTextButton(
                                text = stringResource(Res.string.retry),
                                onClick = { sendIntent(GalleryIntent.OnRetryTap) }
                            )
                        }
                    }
                }

                itemsIndexed(items = images, key = { _, it -> it.key() }) { index, image ->

                    val key = image.key()
                    DisposableEffect(key) { onDispose { thumbnailBounds.remove(key) } }
                    AsyncImage(
                        modifier = Modifier
                            .animateItem()
                            .fillMaxWidth()
                            .onGloballyPositioned { thumbnailBounds[key] = Rect(it.positionInRoot(), it.size.toSize()) }
                            .alpha(if (key == viewedKey) 0f else 1f)
                            .clip(Design.shapes.corners)
                            // Transparent Logos stay visible on a neutral background
                            .then(
                                if (image.type == GalleryImageType.LOGO) Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                                else Modifier
                            )
                            .clickable {
                                viewerReturnedToThumbnail = false
                                sendIntent(GalleryIntent.OnImageTap(index))
                            }
                            .aspectRatio(image.ratio.takeIf { it > 0f } ?: 1f),
                        model = ImageRequest.Builder(LocalPlatformContext.current)
                            .data(image.thumbnailUrl)
                            .crossfade(true)
                            .build(),
                        contentScale = ContentScale.Fit,
                        placeholder = Image.placeholder,
                        error = Image.error,
                        contentDescription = null
                    )

                }

            }

        }

        // Drawn over the scaffold; the grid stays composed underneath so it keeps its scroll position.
        // Keyed on visibility only, so a page change doesn't animate and the closing viewer keeps its last index while fading out
        AnimatedContent(
            targetState = viewerIndex,
            modifier = Modifier.fillMaxSize(),
            contentKey = { it != null },
            transitionSpec = {
                // Once the image is back on its thumbnail the viewer is already invisible: a fade out would only keep
                // it over the grid, swallowing the touches until it ends
                val exit = if (viewerReturnedToThumbnail) ExitTransition.None else fadeOut()
                fadeIn() togetherWith exit using null
            }
        ) { index ->
            if (index != null) {
                GalleryViewer(
                    images = images,
                    initialIndex = index,
                    imageDownloadRunning = imageDownloadRunning,
                    artworkImageButton = artworkImageButton,
                    onPageChange = { sendIntent(GalleryIntent.OnViewerPageChange(it)) },
                    onDownload = { sendIntent(GalleryIntent.OnImageDownloadTap) },
                    onUseImage = { sendIntent(GalleryIntent.OnUseImageTap) },
                    onClose = { sendIntent(GalleryIntent.OnViewerClose) },
                    onReturnedToThumbnail = {
                        viewerReturnedToThumbnail = true
                        sendIntent(GalleryIntent.OnViewerClose)
                    },
                    thumbnailShape = Design.shapes.corners,
                    thumbnailBounds = { thumbnailBounds[it.key()] },
                )
            }
        }

        GalleryFilterSheet(
            isVisible = filterSheetVisible && viewerIndex == null,
            selectedTypes = selectedTypes,
            languages = languages,
            selectedLanguages = selectedLanguages,
            sendIntent = sendIntent
        )

        // Last child of the Box so that it is drawn above the viewer overlay
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
        )

    }

}

@FluxPreview
@Composable
fun GalleryScreen_Preview() {
    FluxThemePreview {
        GalleryScreenContent(
            title = MovieMockups.yourNameArtwork.title,
            images = listOf(
                GalleryImage(path = MovieMockups.yourNameArtwork.imagePath, type = GalleryImageType.POSTER, ratio = 2f / 3f, rating = 7.0),
                GalleryImage(path = MovieMockups.yourNameArtwork.bannerPath, type = GalleryImageType.BACKDROP, ratio = 16f / 9f, rating = 6.0),
                GalleryImage(path = MovieMockups.avengersInfinityWarArtwork.bannerPath, type = GalleryImageType.BACKDROP, ratio = 16f / 9f, rating = 5.0),
            ),
            sendIntent = {}
        )
    }
}
