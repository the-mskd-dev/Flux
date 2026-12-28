package com.mskd.flux.features.player.data.recovery

import androidx.media3.common.C
import androidx.media3.common.Tracks

/**
 * A video Track exists and none can be played. One that only exceeds the declared capabilities of the
 * decoder often plays, so it counts as playable.
 */
fun Tracks.hasUnplayableVideo(): Boolean =
    containsType(C.TRACK_TYPE_VIDEO) && !isTypeSupported(C.TRACK_TYPE_VIDEO, /* allowExceedsCapabilities = */ true)
