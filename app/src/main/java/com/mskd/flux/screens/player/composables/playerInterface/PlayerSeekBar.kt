package com.mskd.flux.screens.player.composables.playerInterface

import android.os.SystemClock
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import com.mskd.flux.features.player.domain.manager.SeekPrecision
import com.mskd.flux.features.player.domain.model.VideoChapter
import com.mskd.flux.features.player.presentation.PlayerIntent
import com.mskd.flux.features.player.ui.ChapterSlider
import com.mskd.flux.ui.LocalUiPlayer
import com.mskd.flux.utils.extensions.formatMinSec
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs

private const val FAST_SEEK_INTERVAL_MS = 150L
private const val SETTLE_TOLERANCE_MS = 1_000L
private const val SETTLE_TIMEOUT_MS = 1_000L

internal fun formatProgressDuration(positionMs: Long, durationMs: Long): String =
    "${positionMs.coerceAtLeast(0L).formatMinSec()} / ${durationMs.coerceAtLeast(0L).formatMinSec()}"

@Stable
class PlayerSeekState(
    private val progress: () -> Long,
    private val sendIntent: (PlayerIntent) -> Unit,
    private val uptimeMillis: () -> Long = SystemClock::uptimeMillis,
) {
    // Finger position while scrubbing (and until the player catches up after release).
    var scrubPosition by mutableStateOf<Float?>(null)
        private set

    var isScrubbing by mutableStateOf(false)
        private set

    private var lastFastSeekAt: Long = -FAST_SEEK_INTERVAL_MS

    val displayedPosition: Float
        get() = scrubPosition ?: progress().toFloat()

    fun onValueChange(position: Float) {
        isScrubbing = true
        scrubPosition = position
        val now = uptimeMillis()
        if (now - lastFastSeekAt >= FAST_SEEK_INTERVAL_MS) {
            lastFastSeekAt = now
            sendIntent(PlayerIntent.SeekTo(position.toLong(), SeekPrecision.FAST))
        }
    }

    fun onValueChangeFinished() {
        isScrubbing = false
        scrubPosition?.let { sendIntent(PlayerIntent.SeekTo(it.toLong(), SeekPrecision.EXACT)) }
    }

    internal fun isSettled(currentProgress: Long): Boolean {
        val target = scrubPosition ?: return false
        return !isScrubbing && abs(currentProgress - target) <= SETTLE_TOLERANCE_MS
    }

    internal fun clearScrub() {
        scrubPosition = null
    }
}

@Composable
fun rememberPlayerSeekState(
    progress: () -> Long,
    sendIntent: (PlayerIntent) -> Unit,
): PlayerSeekState {
    val currentProgress by rememberUpdatedState(progress)
    val currentSendIntent by rememberUpdatedState(sendIntent)
    val state = remember {
        PlayerSeekState(
            progress = { currentProgress() },
            sendIntent = { currentSendIntent(it) },
        )
    }

    LaunchedEffect(state.isScrubbing, state.scrubPosition) {
        if (state.isScrubbing || state.scrubPosition == null) return@LaunchedEffect
        withTimeoutOrNull(SETTLE_TIMEOUT_MS) {
            snapshotFlow { currentProgress() }.first { state.isSettled(it) }
        }
        state.clearScrub()
    }

    return state
}

@Composable
fun PlayerSeekBar(
    modifier: Modifier = Modifier,
    state: PlayerSeekState,
    isPlaying: Boolean,
    duration: Long,
    enabled: Boolean,
    showWave: Boolean,
    chapters: List<VideoChapter>,
) {
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }

    ChapterSlider(
        modifier = modifier.fillMaxWidth(),
        value = { state.displayedPosition },
        onValueChange = state::onValueChange,
        onValueChangeFinished = state::onValueChangeFinished,
        interactionSource = interactionSource,
        isPlaying = isPlaying,
        duration = duration.coerceAtLeast(0L),
        chapters = chapters,
        isScrubbing = state.isScrubbing,
        enabled = enabled,
        showWave = showWave,
        waveAnimated = LocalUiPlayer.current.waveProgress,
    )
}
