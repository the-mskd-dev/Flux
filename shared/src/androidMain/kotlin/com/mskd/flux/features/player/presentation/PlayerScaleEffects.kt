package com.mskd.flux.features.player.presentation

import androidx.compose.ui.unit.IntSize
import androidx.media3.common.VideoSize
import com.mskd.flux.features.player.domain.model.ScreenFormat

fun calculatePlayerScale(
    videoSize: VideoSize,
    containerSize: IntSize,
    screenFormat: ScreenFormat,
    isInPip: Boolean = false,
): VideoScale = calculateVideoScale(
    videoAspectRatio = videoSize.displayAspectRatio,
    containerWidth = containerSize.width,
    containerHeight = containerSize.height,
    screenFormat = screenFormat,
    isInPip = isInPip,
)
