package com.mskd.flux.features.player.presentation

import androidx.compose.runtime.Immutable
import com.mskd.flux.features.player.domain.model.ScreenFormat

@Immutable
data class VideoScale(
    val scaleX: Float,
    val scaleY: Float,
) {
    companion object {
        val Identity = VideoScale(scaleX = 1f, scaleY = 1f)
    }
}

/**
 * Computes the independent X/Y scale factors to apply to a video fitted inside its container
 * according to [screenFormat]. Picture-in-Picture always forces [VideoScale.Identity].
 */
fun calculateVideoScale(
    videoAspectRatio: Float?,
    containerWidth: Int,
    containerHeight: Int,
    screenFormat: ScreenFormat,
    isInPip: Boolean = false,
): VideoScale {
    if (isInPip || screenFormat == ScreenFormat.FIT || videoAspectRatio == null || videoAspectRatio <= 0f || containerWidth <= 0 || containerHeight <= 0) {
        return VideoScale.Identity
    }

    val containerRatio = containerWidth.toFloat() / containerHeight.toFloat()

    return when (screenFormat) {
        ScreenFormat.FIT -> VideoScale.Identity
        ScreenFormat.CROP -> {
            val fill = maxOf(videoAspectRatio / containerRatio, containerRatio / videoAspectRatio)
            VideoScale(scaleX = fill, scaleY = fill)
        }
        ScreenFormat.STRETCH -> {
            if (containerRatio >= videoAspectRatio) {
                VideoScale(scaleX = containerRatio / videoAspectRatio, scaleY = 1f)
            } else {
                VideoScale(scaleX = 1f, scaleY = videoAspectRatio / containerRatio)
            }
        }
    }
}
