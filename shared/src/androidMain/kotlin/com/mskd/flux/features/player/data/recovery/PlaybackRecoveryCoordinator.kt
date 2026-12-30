package com.mskd.flux.features.player.data.recovery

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

/** Item and player characteristics that constrain fallback transitions. */
class PlaybackSourceCapabilities(
    /** Only clear progressive items can be read by FFmpeg. */
    val isClearProgressive: Boolean = true,
    /** False when the player cannot select its video decoder: SW cannot apply then. */
    val isSoftwareDecoderAvailable: Boolean = true,
    prefersStandardReaderForSoftware: () -> Boolean = { false },
) {
    /**
     * MP4 and WebM: SW reads them with Media3 first. Looked up only when SW is considered, as finding the
     * container can mean asking its provider on the main thread.
     */
    val prefersStandardReaderForSoftware: Boolean by lazy(prefersStandardReaderForSoftware)
}

/** Video decoder mode together with the reader that feeds it. */
data class VideoPipeline(val mode: DecoderMode, val reader: ExtractionReader)

/**
 * The pipeline playing [mode] on this item, or null when [mode] cannot apply: its decoder cannot be
 * selected, the item does not support its readers, or they are all in [rejectedReaders].
 */
fun videoPipeline(
    mode: DecoderMode,
    capabilities: PlaybackSourceCapabilities,
    rejectedReaders: Set<ExtractionReader> = emptySet(),
): VideoPipeline? {
    if (mode == DecoderMode.SW && !capabilities.isSoftwareDecoderAvailable) return null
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

/** The pipeline a Media starts with: the first mode of the Decoder [order] able to apply to the item. */
fun startingVideoPipeline(order: List<DecoderMode>, capabilities: PlaybackSourceCapabilities): VideoPipeline =
    // HW applies to every item and an order holds every mode, so there is always one
    order.firstNotNullOf { videoPipeline(it, capabilities) }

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
 * Video follows the viewer's Decoder order, a list holding every [DecoderMode]. A decoder
 * failure, raised as an error or seen in the Tracks, rules out the mode. A reader rejection rules out
 * the reader only, so SW tries its other reader before giving way. Rejections are expected: NextLib's
 * FFmpeg reader refuses a whole file, not just a Track, when a codec is unknown to it (VC-1) or the
 * video is HDR.
 */
class PlaybackRecoveryCoordinator {

    companion object {
        const val RESTART_THRESHOLD_MS = 5_000L
    }

    private var order: List<DecoderMode> = DecoderMode.entries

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

    /** Resets all failure state and starts the new Media from the top of [order]. */
    fun onMediaChanged(order: List<DecoderMode>, capabilities: PlaybackSourceCapabilities) {
        restartVideo(order, capabilities)
        currentAudioMode = AudioPlaybackMode.HW
        audioSwAttempted = false
    }

    /**
     * Takes the viewer's new [order] for the loaded Media. When the first mode able to apply is not the one
     * in use, the video starts over and its pipeline is returned: the video failure history is forgotten, so
     * a mode that failed can be tried again, and audio is left as it is. Otherwise returns null: playback
     * goes on, the history is kept and later fallbacks follow [order].
     */
    fun onViewerOrderChange(order: List<DecoderMode>, capabilities: PlaybackSourceCapabilities): VideoPipeline? {
        if (startingVideoPipeline(order, capabilities).mode == currentVideoMode) {
            this.order = order
            return null
        }
        return restartVideo(order, capabilities)
    }

    private fun restartVideo(order: List<DecoderMode>, capabilities: PlaybackSourceCapabilities): VideoPipeline {
        val start = startingVideoPipeline(order, capabilities)
        this.order = order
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
        hasUnplayableVideo: Boolean,
        positionMs: Long,
        capabilities: PlaybackSourceCapabilities,
    ): RecoveryAction.RetryVideo? {
        if (!hasUnplayableVideo) {
            isUnplayableVideoCounted = false
            return null
        }
        if (isUnplayableVideoCounted) return null
        isUnplayableVideoCounted = true
        audioOnlyPipeline = VideoPipeline(currentVideoMode, currentVideoReader)
        return onVideoDecoderFailure(restartFromStart = positionMs < RESTART_THRESHOLD_MS, capabilities)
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
            PlaybackFailureKind.VIDEO_DECODER -> onVideoDecoderFailure(restartFromStart, capabilities)
        }
    }

    private fun onVideoDecoderFailure(
        restartFromStart: Boolean,
        capabilities: PlaybackSourceCapabilities,
    ): RecoveryAction.RetryVideo? {
        failedVideoModes += currentVideoMode
        return retryVideo(restartFromStart, capabilities)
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
        val next = order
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
