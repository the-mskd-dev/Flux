package com.mskd.flux.features.artwork.ui.composables

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.painter.Painter
import com.mskd.flux.core.model.artwork.Media
import com.mskd.flux.core.model.artwork.Status
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.content_unavailable
import flux.shared.generated.resources.ic_play
import flux.shared.generated.resources.ic_replay
import flux.shared.generated.resources.play
import flux.shared.generated.resources.resume
import flux.shared.generated.resources.rewatch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

enum class ArtworkPlayAction {
    PLAY,
    RESUME,
    REWATCH,
    UNAVAILABLE,
}

enum class ArtworkPlayIcon {
    PLAY,
    REPLAY,
}

@Immutable
data class ArtworkPlayButtonState(
    val action: ArtworkPlayAction,
    val icon: ArtworkPlayIcon?,
    val enabled: Boolean,
    val isWatchedStyle: Boolean,
)

/**
 * Resolves the shared presentation state for both the header play button and the floating play button.
 */
fun resolveArtworkPlayButtonState(
    status: Status,
    isAvailable: Boolean,
): ArtworkPlayButtonState {
    if (!isAvailable) {
        return ArtworkPlayButtonState(
            action = ArtworkPlayAction.UNAVAILABLE,
            icon = null,
            enabled = false,
            isWatchedStyle = false,
        )
    }

    return when (status) {
        Status.TO_WATCH -> ArtworkPlayButtonState(
            action = ArtworkPlayAction.PLAY,
            icon = ArtworkPlayIcon.PLAY,
            enabled = true,
            isWatchedStyle = false,
        )

        Status.IS_WATCHING -> ArtworkPlayButtonState(
            action = ArtworkPlayAction.RESUME,
            icon = ArtworkPlayIcon.PLAY,
            enabled = true,
            isWatchedStyle = false,
        )

        Status.WATCHED -> ArtworkPlayButtonState(
            action = ArtworkPlayAction.REWATCH,
            icon = ArtworkPlayIcon.REPLAY,
            enabled = true,
            isWatchedStyle = true,
        )
    }
}

fun Media.toArtworkPlayButtonState(): ArtworkPlayButtonState =
    resolveArtworkPlayButtonState(status = status, isAvailable = isAvailable)

@Composable
fun ArtworkPlayAction.label(): String = when (this) {
    ArtworkPlayAction.PLAY -> stringResource(Res.string.play)
    ArtworkPlayAction.RESUME -> stringResource(Res.string.resume)
    ArtworkPlayAction.REWATCH -> stringResource(Res.string.rewatch)
    ArtworkPlayAction.UNAVAILABLE -> stringResource(Res.string.content_unavailable)
}

@Composable
fun ArtworkPlayIcon.painter(): Painter = when (this) {
    ArtworkPlayIcon.PLAY -> painterResource(Res.drawable.ic_play)
    ArtworkPlayIcon.REPLAY -> painterResource(Res.drawable.ic_replay)
}
