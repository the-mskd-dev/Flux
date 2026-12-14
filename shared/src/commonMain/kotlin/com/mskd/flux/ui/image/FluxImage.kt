package com.mskd.flux.ui.image

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.compose.LocalPlatformContext
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.mskd.flux.core.model.artwork.Episode
import com.mskd.flux.core.model.artwork.Media
import com.mskd.flux.core.model.artwork.Status
import com.mskd.flux.features.images.data.videoFrame
import com.mskd.flux.utils.extensions.tmdbImage
import com.mskd.flux.utils.extensions.tmdbImageLarge

@Composable
fun FluxImage(
    modifier: Modifier = Modifier,
    path: String,
    contentDescription: String,
    contentScale: ContentScale = ContentScale.Crop,
    onSuccess: ((AsyncImagePainter.State.Success) -> Unit)? = null,
    placeholder: Painter? = Image.placeholder,
    error: Painter? = Image.error,
) {
    val context = LocalPlatformContext.current
    val urlLow = path.tmdbImage
    val urlHigh = path.tmdbImageLarge

    val hdPainter = rememberAsyncImagePainter(
        model = ImageRequest.Builder(context)
            .data(urlHigh)
            .memoryCacheKey(urlHigh)
            .diskCacheKey(urlHigh)
            .crossfade(false)
            .build()
    )

    val hdState by hdPainter.state.collectAsState()

    Box(modifier = modifier) {

        AsyncImage(
            modifier = Modifier.matchParentSize(),
            model = ImageRequest.Builder(context)
                .data(urlLow)
                .crossfade(true)
                .build(),
            placeholder = placeholder,
            error = error,
            contentDescription = contentDescription,
            contentScale = contentScale,
            onSuccess = onSuccess
        )

        AnimatedVisibility(
            modifier = Modifier.matchParentSize(),
            visible = hdState is AsyncImagePainter.State.Success,
            enter = fadeIn()
        ) {
            Image(
                modifier = Modifier.fillMaxSize(),
                painter = hdPainter,
                contentDescription = contentDescription,
                contentScale = contentScale
            )
        }

    }

}

@Composable
fun FluxImage(
    modifier: Modifier,
    media: Media,
    contentScale: ContentScale = ContentScale.Crop,
    contentDescription: String,
    placeholder: Painter? = Image.placeholder,
    videoFrame: Boolean = false,
) {

    if (media is Episode && media.imagePath.isNotBlank() && !videoFrame) {
        FluxImage(
            modifier = modifier,
            path = media.imagePath,
            contentScale = contentScale,
            contentDescription = contentDescription
        )
    } else {
        AsyncImage(
            modifier = modifier.graphicsLayer {
                scaleX = 1.06f
                scaleY = 1.06f
                translationY = -(size.height * 0.03f)
            },
            model = ImageRequest.Builder(LocalPlatformContext.current)
                .data(media.file.path)
                .videoFrame(
                    currentTimeMillis = media.currentTime.takeIf { media.status == Status.IS_WATCHING },
                    fallbackPercent = .05
                )
                .crossfade(true)
                .build(),
            contentScale = contentScale,
            placeholder = placeholder,
            error = placeholder,
            contentDescription = contentDescription
        )
    }
}

object Image {

    val placeholder: ColorPainter @Composable get() = ColorPainter(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = .4f))

    val error: ColorPainter @Composable get() = ColorPainter(MaterialTheme.colorScheme.error.copy(alpha = .4f))

}