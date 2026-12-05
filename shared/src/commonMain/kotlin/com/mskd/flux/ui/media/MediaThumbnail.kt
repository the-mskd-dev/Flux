package com.mskd.flux.ui.media

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.mskd.flux.core.model.artwork.Episode
import com.mskd.flux.core.model.artwork.Media
import com.mskd.flux.core.model.artwork.Movie
import com.mskd.flux.core.model.artwork.Status
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.components.ProgressStatusBar
import com.mskd.flux.ui.components.ProgressStatusChip
import com.mskd.flux.ui.grayScale
import com.mskd.flux.ui.image.FluxImage
import com.mskd.flux.ui.image.rememberIconPlaceholderPainter
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.ic_camera
import flux.shared.generated.resources.ic_person

@Composable
fun MediaThumbnail(
    modifier: Modifier,
    media: Media,
) {

    val contentDescription = when (media) {
        is Episode -> "Season ${media.season} episode ${media.number}, ${media.title}"
        is Movie -> media.title
    }

    Box(
        modifier = modifier.aspectRatio(Design.Ratio.landscape),
        contentAlignment = Alignment.BottomCenter,
        content = {

            FluxImage(
                modifier = Modifier
                    .fillMaxSize()
                    .let { if (media.status == Status.WATCHED) it.grayScale() else it },
                media = media,
                placeholder = rememberIconPlaceholderPainter(icon = Res.drawable.ic_camera),
                contentDescription = contentDescription
            )

            ProgressStatusBar(
                modifier = Modifier.align(Alignment.BottomCenter),
                isVisible = media.status == Status.IS_WATCHING,
                progress = { media.progressPercent },
            )

            ProgressStatusChip(
                modifier = Modifier.align(Alignment.Center),
                isWatched = media.status == Status.WATCHED
            )

        }
    )

}