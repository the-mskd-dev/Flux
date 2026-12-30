package com.mskd.flux.features.player.domain.manager

import com.mskd.flux.core.model.artwork.Media
import com.mskd.flux.core.model.player.PlayerTrack
import com.mskd.flux.features.files.domain.model.ExternalSubtitle
import com.mskd.flux.features.player.domain.model.DecoderMode
import com.mskd.flux.features.player.domain.model.MediaInfo
import com.mskd.flux.features.player.domain.model.SubtitleCue
import kotlinx.coroutines.flow.Flow

interface PlayerManager<out T> {

    sealed class State<out T> {
        data object Idle : State<Nothing>()
        data object Connecting : State<Nothing>()
        data class Ready<T>(
            val player: T,
            val isPlaying: Boolean = false,
            val isEnded: Boolean = false,
            val tracks: List<PlayerTrack> = emptyList(),
            val selectedAudio: PlayerTrack? = null,
            val selectedSubtitles: PlayerTrack? = null,
            val duration: Long = 0L,
            val playbackSpeed: Float = 1f,
            val mediaInfo: MediaInfo? = null, // Null until the Media's tracks are known, and again on a new Media
            /** Shift of the subtitles in milliseconds: positive holds them back, negative shows them early. */
            val subtitleDelayMs: Long = 0L,
            /** The player waits for data before it can show the picture: start, seek or new preparation. */
            val isBuffering: Boolean = false,
            /** The Decoder mode in use, which a fallback can move away from the first of the order. */
            val decoderMode: DecoderMode = DecoderMode.HW,
            /**
             * The viewer's Tracks are held since a switch and put back by the manager, until the next
             * [playMedia]: no automatic selection may run over them.
             */
            val keepsTrackSelection: Boolean = false,
        ) : State<T>()
        data class Error(val code: Int? = null, val name: String? = null) : State<Nothing>()
    }

    val flow: Flow<State<T>>

    /** Cues currently on screen, in the platform-independent model. */
    val subtitles: Flow<List<SubtitleCue>>

    val progress: Flow<Long>

    fun connect(sessionId: String)

    fun disconnect(sessionId: String)

    fun togglePlay()

    fun play()

    fun pause()

    fun seekTo(progress: Long, precision: SeekPrecision = SeekPrecision.EXACT)

    fun seekRewind(value: Long)

    fun seekForward(value: Long)

    fun getVolumePercent(): Int

    fun setVolumePercent(percent: Int): Int

    /**
     * Loads [media] and plays it following [decoderOrder]: it starts in the first mode that applies to the
     * file, and a fallback moves down the order.
     */
    suspend fun playMedia(
        media: Media,
        externalSubtitles: List<ExternalSubtitle> = emptyList(),
        decoderOrder: List<DecoderMode> = DecoderMode.entries,
    )

    /**
     * Applies the viewer's new [order] to the loaded Media: switches to the first mode that applies to it,
     * without reloading if that mode is already in use.
     */
    fun setDecoderOrder(order: List<DecoderMode>)

    fun selectTrack(track: PlayerTrack)

    /** Plays at [speed] times the normal rate, audio included, without restarting playback. */
    fun setPlaybackSpeed(speed: Float)

    /** Shifts the subtitles of the current Media by [delayMs]: positive holds them back, negative shows them early. */
    fun setSubtitleDelay(delayMs: Long)

}
/** FAST snaps to the closest keyframe (cheap, for scrubbing); EXACT lands on the requested position. */
enum class SeekPrecision { FAST, EXACT }
