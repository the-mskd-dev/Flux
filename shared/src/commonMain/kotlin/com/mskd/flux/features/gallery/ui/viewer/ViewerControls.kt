package com.mskd.flux.features.gallery.ui.viewer

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mskd.flux.features.gallery.domain.model.GalleryImageType
import com.mskd.flux.features.gallery.presentation.ArtworkImageButton
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.components.buttons.ExpressiveButton
import com.mskd.flux.ui.components.buttons.SmallButton
import com.mskd.flux.ui.components.containers.ExpressiveRow
import com.mskd.flux.ui.text.Text
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.gallery_current_backdrop
import flux.shared.generated.resources.gallery_current_logo
import flux.shared.generated.resources.gallery_current_poster
import flux.shared.generated.resources.gallery_image_download
import flux.shared.generated.resources.gallery_use_as_backdrop
import flux.shared.generated.resources.gallery_use_as_logo
import flux.shared.generated.resources.gallery_use_as_poster
import flux.shared.generated.resources.ic_download
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The viewer controls, centred at the bottom of the screen above the navigation bar, fading in and out with
 * [visible]: Use as Poster/Backdrop/Logo and Image Download in a split button, or Image Download alone when Use as
 * Poster/Backdrop is hidden.
 */
@Composable
fun BoxScope.ViewerControls(
    visible: Boolean,
    imageType: GalleryImageType?,
    artworkImageButton: ArtworkImageButton,
    imageDownloadRunning: Boolean,
    onUseImage: () -> Unit,
    onDownload: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible && imageType != null,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .padding(bottom = 16.dp),
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        // Keeps the content empty if the image vanishes mid fade-out
        if (imageType == null) return@AnimatedVisibility
        if (artworkImageButton == ArtworkImageButton.HIDDEN) {
            DownloadButton(
                imageDownloadRunning = imageDownloadRunning,
                onClick = onDownload,
            )
        } else {
            UseImageSplitButton(
                imageType = imageType,
                artworkImageButton = artworkImageButton,
                imageDownloadRunning = imageDownloadRunning,
                onUseImage = onUseImage,
                onDownload = onDownload,
            )
        }
    }
}

@Composable
private fun UseImageSplitButton(
    imageType: GalleryImageType,
    artworkImageButton: ArtworkImageButton,
    imageDownloadRunning: Boolean,
    onUseImage: () -> Unit,
    onDownload: () -> Unit,
) {

    val isEnabled = artworkImageButton == ArtworkImageButton.AVAILABLE
    val containerColor by animateColorAsState(
        targetValue = if (isEnabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
    )
    val contentColor by animateColorAsState(
        targetValue = if (isEnabled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
    )
    val downloadDescription = stringResource(Res.string.gallery_image_download)

    ExpressiveRow(
        horizontalArrangement = Arrangement.spacedBy(Design.Space.small)
    ) {

        val [leading, trailing] = createRefs()

        ExpressiveButton(
            modifier = Modifier.expressiveSideBounce(
                ref = leading,
                right = trailing
            ),
            onClick = onUseImage,
            containerColor = containerColor,
            contentColor = contentColor,
            enabled = artworkImageButton == ArtworkImageButton.AVAILABLE,
            content = {
                AnimatedContent(
                    targetState = useImageLabel(imageType, artworkImageButton)
                ) { resId ->
                    Text.Button.Default(text = stringResource(resId))
                }
            }
        )

        DownloadButton(
            modifier = Modifier
                .semantics { contentDescription = downloadDescription }
                .expressiveSideBounce(
                    ref = trailing,
                    left = leading
                ),
            imageDownloadRunning = imageDownloadRunning,
            onClick = onDownload,
        )

    }

}

private fun useImageLabel(type: GalleryImageType, state: ArtworkImageButton): StringResource {
    val current = state == ArtworkImageButton.CURRENT
    return when (type) {
        GalleryImageType.POSTER -> if (current) Res.string.gallery_current_poster else Res.string.gallery_use_as_poster
        GalleryImageType.BACKDROP -> if (current) Res.string.gallery_current_backdrop else Res.string.gallery_use_as_backdrop
        GalleryImageType.LOGO -> if (current) Res.string.gallery_current_logo else Res.string.gallery_use_as_logo
    }
}

/** Standalone Image Download button, shown in place of the split button when Use as Poster/Backdrop/Logo is hidden. */
@Composable
private fun DownloadButton(
    modifier: Modifier = Modifier,
    imageDownloadRunning: Boolean, onClick: () -> Unit
) {

    val downloadDescription = stringResource(Res.string.gallery_image_download)

    SmallButton(
        modifier = modifier.semantics { contentDescription = downloadDescription },
        onClick = onClick,
        painter = painterResource(Res.drawable.ic_download),
        enabled = !imageDownloadRunning,
        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        contentDescription = downloadDescription
    )

}
