package com.mskd.flux.features.player.data.recovery

import androidx.media3.common.C
import androidx.media3.common.Tracks
import com.mskd.flux.features.player.domain.model.DecoderMode

/** Audio decoding pipeline mode managed by [PlaybackRecoveryCoordinator]. */
enum class AudioPlaybackMode {
    HW,
    SW,
}

/** Container extraction reader used for the primary media item. */
enum class ExtractionReader {
    STANDARD,
    FFMPEG,
}

/** Categorized playback failure observed by the service. */
enum class PlaybackFailureKind {
    VIDEO_DECODER,
    AUDIO_DECODER,
    PRIMARY_PARSER,
    OTHER,
}

/** Container and stream characteristics that constrain fallback transitions. */
data class PlaybackSourceCapabilities(
    /** Only clear progressive items can be read by FFmpeg. */
    val isClearProgressive: Boolean = true,
    /** MP4 and WebM: SW reads them with Media3 first. */
    val prefersStandardReaderForSoftware: Boolean = false,
)

/** Video decoder mode together with the reader that feeds it. */
data class VideoPipeline(val mode: DecoderMode, val reader: ExtractionReader)

/**
 * The pipeline playing [mode] on this item, or null when [mode] cannot apply: the item does not
 * support its readers, or they are all in [rejectedReaders].
 */
fun videoPipeline(
    mode: DecoderMode,
    capabilities: PlaybackSourceCapabilities,
    rejectedReaders: Set<ExtractionReader> = emptySet(),
): VideoPipeline? {
    val readers = when (mode) {
        DecoderMode.HW -> listOf(ExtractionReader.STANDARD)
        DecoderMode.HW_PLUS -> listOf(ExtractionReader.FFMPEG)
        DecoderMode.SW -> if (capabilities.prefersStandardReaderForSoftware) {
            listOf(ExtractionReader.STANDARD, ExtractionReader.FFMPEG)
        } else {
            listOf(ExtractionReader.FFMPEG, ExtractionReader.STANDARD)
        }
    }
    return readers
        .firstOrNull { it !in rejectedReaders && (it == ExtractionReader.STANDARD || capabilities.isClearProgressive) }
        ?.let { VideoPipeline(mode, it) }
}

/** The chosen mode, then the others in the order HW, HW+, SW. */
private fun fallbackOrder(chosenMode: DecoderMode): List<DecoderMode> =
    (listOf(chosenMode) + DecoderMode.entries).distinct()

/** The pipeline a Media starts with: [chosenMode], or the next mode able to apply to the item. */
fun startingVideoPipeline(chosenMode: DecoderMode, capabilities: PlaybackSourceCapabilities): VideoPipeline =
    // HW applies to every item, so there is always one
    fallbackOrder(chosenMode).firstNotNullOf { videoPipeline(it, capabilities) }

/**
 * A video Track exists and none can be played. One that only exceeds the declared capabilities of the
 * decoder often plays, so it counts as playable.
 */
private fun Tracks.hasUnplayableVideo(): Boolean =
    containsType(C.TRACK_TYPE_VIDEO) && !isTypeSupported(C.TRACK_TYPE_VIDEO, /* allowExceedsCapabilities = */ true)

/** Recovery action returned by [PlaybackRecoveryCoordinator] for a single failure. */
sealed interface RecoveryAction {
    val restartFromStart: Boolean

    data class RetryVideo(
        val mode: DecoderMode,
        val reader: ExtractionReader,
        override val restartFromStart: Boolean,
    ) : RecoveryAction

    data class RetryAudio(
        val mode: AudioPlaybackMode,
        override val restartFromStart: Boolean,
    ) : RecoveryAction
}

/**
 * State machine, independent of the player, governing the automatic video fallback and the independent
 * `HW -> SW` audio fallback per Media.
 *
 * Video starts from the chosen [DecoderMode]; the others follow in the order HW, HW+, SW. A decoder
 * failure, raised as an error or read from the Tracks, rules out the mode. A reader rejection rules out
 * the reader only, so SW tries its other reader before giving way. Rejections are expected: NextLib's
 * FFmpeg reader refuses a whole file, not just a Track, when a codec is unknown to it (VC-1) or the
 * video is HDR.
 */
class PlaybackRecoveryCoordinator {

    companion object {
        const val RESTART_THRESHOLD_MS = 5_000L
    }

    private var chosenMode = DecoderMode.HW

    var currentVideoMode: DecoderMode = DecoderMode.HW
        private set

    var currentVideoReader: ExtractionReader = ExtractionReader.STANDARD
        private set

    var currentAudioMode: AudioPlaybackMode = AudioPlaybackMode.HW
        private set

    private val failedVideoModes = mutableSetOf<DecoderMode>()
    private val rejectedReaders = mutableSetOf<ExtractionReader>()
    private var audioSwAttempted = false

    /** Set once the attempt in progress is counted for its video, until a new one is under way. */
    private var isUnplayableVideoCounted = false

    /** The last attempt that failed only because of its video: it was still playing the audio. */
    private var audioOnlyPipeline: VideoPipeline? = null

    /** Resets all failure state and starts the new Media from [chosenMode]. */
    fun onMediaChanged(chosenMode: DecoderMode, capabilities: PlaybackSourceCapabilities) {
        onViewerSwitch(chosenMode, capabilities)
        currentAudioMode = AudioPlaybackMode.HW
        audioSwAttempted = false
    }

    /**
     * Starts the loaded Media over from [chosenMode] and returns the pipeline to apply. Only the video
     * failure history is forgotten, so a mode that failed can be tried again: audio is left as it is.
     */
    fun onViewerSwitch(chosenMode: DecoderMode, capabilities: PlaybackSourceCapabilities): VideoPipeline {
        val start = startingVideoPipeline(chosenMode, capabilities)
        this.chosenMode = chosenMode
        currentVideoMode = start.mode
        currentVideoReader = start.reader
        failedVideoModes.clear()
        rejectedReaders.clear()
        isUnplayableVideoCounted = false
        audioOnlyPipeline = null
        return start
    }

    /**
     * Judges the Tracks of the attempt in progress: a video that cannot be played raises no error, so it
     * counts as a decoder failure here, once per attempt. A new attempt first reports no Tracks, which is
     * why every restart must reload the item.
     */
    fun onTracksChanged(
        tracks: Tracks,
        positionMs: Long,
        capabilities: PlaybackSourceCapabilities,
    ): RecoveryAction.RetryVideo? {
        if (!tracks.hasUnplayableVideo()) {
            isUnplayableVideoCounted = false
            return null
        }
        if (isUnplayableVideoCounted) return null
        isUnplayableVideoCounted = true
        audioOnlyPipeline = VideoPipeline(currentVideoMode, currentVideoReader)
        return onFailure(PlaybackFailureKind.VIDEO_DECODER, positionMs, capabilities) as RecoveryAction.RetryVideo?
    }

    /** Evaluates a failure and returns the next [RecoveryAction], or null when exhausted/unrecoverable. */
    fun onFailure(
        kind: PlaybackFailureKind,
        positionMs: Long,
        capabilities: PlaybackSourceCapabilities,
    ): RecoveryAction? {
        val restartFromStart = positionMs < RESTART_THRESHOLD_MS

        return when (kind) {
            PlaybackFailureKind.OTHER -> null
            PlaybackFailureKind.AUDIO_DECODER -> handleAudioFailure(restartFromStart)
            PlaybackFailureKind.PRIMARY_PARSER -> {
                rejectedReaders += currentVideoReader
                retryVideo(restartFromStart, capabilities)
            }
            PlaybackFailureKind.VIDEO_DECODER -> {
                failedVideoModes += currentVideoMode
                retryVideo(restartFromStart, capabilities)
            }
        }
    }

    private fun handleAudioFailure(restartFromStart: Boolean): RecoveryAction? {
        if (currentAudioMode == AudioPlaybackMode.SW || audioSwAttempted) return null
        audioSwAttempted = true
        currentAudioMode = AudioPlaybackMode.SW
        return RecoveryAction.RetryAudio(
            mode = AudioPlaybackMode.SW,
            restartFromStart = restartFromStart,
        )
    }

    private fun retryVideo(
        restartFromStart: Boolean,
        capabilities: PlaybackSourceCapabilities,
    ): RecoveryAction.RetryVideo? {
        val failed = VideoPipeline(currentVideoMode, currentVideoReader)
        val next = fallbackOrder(chosenMode)
            .filterNot { it in failedVideoModes }
            .firstNotNullOfOrNull { videoPipeline(it, capabilities, rejectedReaders) }
            // Nothing left to try: audio without a picture is better than the error screen
            ?: audioOnlyPipeline?.takeIf { it != failed && it.reader !in rejectedReaders }
            ?: return null

        currentVideoMode = next.mode
        currentVideoReader = next.reader
        return RecoveryAction.RetryVideo(
            mode = next.mode,
            reader = next.reader,
            restartFromStart = restartFromStart,
        )
    }
}
