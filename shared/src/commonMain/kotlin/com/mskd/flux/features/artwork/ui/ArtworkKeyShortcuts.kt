package com.mskd.flux.features.artwork.ui

import androidx.compose.foundation.focusable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type

/**
 * Keyboard shortcut actions supported on artwork detail screens.
 */
enum class ArtworkKeyAction {
    PLAY,
    PREVIOUS_EPISODE,
    NEXT_EPISODE,
}

/**
 * Resolves a keyboard event into an [ArtworkKeyAction], or `null` if the event should not be handled.
 */
fun resolveArtworkKeyAction(
    key: Key,
    type: KeyEventType,
    isBlocked: Boolean,
    canPlay: Boolean,
    canNavigateEpisodes: Boolean,
): ArtworkKeyAction? {
    if (type != KeyEventType.KeyDown || isBlocked) return null
    return when (key) {
        Key.Enter, Key.NumPadEnter -> if (canPlay) ArtworkKeyAction.PLAY else null
        Key.DirectionLeft -> if (canNavigateEpisodes) ArtworkKeyAction.PREVIOUS_EPISODE else null
        Key.DirectionRight -> if (canNavigateEpisodes) ArtworkKeyAction.NEXT_EPISODE else null
        else -> null
    }
}

/**
 * Requests focus when [isBlocked] is `false` and intercepts hardware keyboard shortcuts
 * (Enter / NumPadEnter to play, Left / Right arrows to navigate episodes when provided).
 */
@Composable
fun Modifier.artworkKeyShortcuts(
    isBlocked: Boolean,
    canPlay: Boolean,
    onPlay: () -> Unit,
    onPreviousEpisode: (() -> Unit)? = null,
    onNextEpisode: (() -> Unit)? = null,
): Modifier {
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(isBlocked) {
        if (!isBlocked) focusRequester.requestFocus()
    }

    val canNavigateEpisodes = onPreviousEpisode != null || onNextEpisode != null

    return this
        .onPreviewKeyEvent { keyEvent ->
            when (
                resolveArtworkKeyAction(
                    key = keyEvent.key,
                    type = keyEvent.type,
                    isBlocked = isBlocked,
                    canPlay = canPlay,
                    canNavigateEpisodes = canNavigateEpisodes,
                )
            ) {
                ArtworkKeyAction.PLAY -> {
                    onPlay()
                    true
                }

                ArtworkKeyAction.PREVIOUS_EPISODE -> onPreviousEpisode?.let {
                    it()
                    true
                } ?: false

                ArtworkKeyAction.NEXT_EPISODE -> onNextEpisode?.let {
                    it()
                    true
                } ?: false

                null -> false
            }
        }
        .focusRequester(focusRequester)
        .focusable()
}
