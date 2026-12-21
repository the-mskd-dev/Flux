package com.mskd.flux.features.player.data.recovery

/** Video decoding pipeline mode managed by [PlaybackRecoveryCoordinator]. */
enum class VideoPlaybackMode {
    HW,
    HW_PLUS,
    SW,
}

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
    val isClearProgressive: Boolean = true,
    val requiresStandardReaderForSoftware: Boolean = false,
)

/** Recovery action returned by [PlaybackRecoveryCoordinator] for a single failure. */
sealed interface RecoveryAction {
    val restartFromStart: Boolean

    data class RetryVideo(
        val mode: VideoPlaybackMode,
        val reader: ExtractionReader,
        override val restartFromStart: Boolean,
    ) : RecoveryAction

    data class RetryAudio(
        val mode: AudioPlaybackMode,
        override val restartFromStart: Boolean,
    ) : RecoveryAction
}

/**
 * Pure-Kotlin state machine governing automatic `HW -> HW+ -> SW` video fallback
 * and independent `HW -> SW` audio fallback per Media.
 */
class PlaybackRecoveryCoordinator {

    companion object {
        const val RESTART_THRESHOLD_MS = 5_000L
    }

    var currentVideoMode: VideoPlaybackMode = VideoPlaybackMode.HW
        private set

    var currentVideoReader: ExtractionReader = ExtractionReader.STANDARD
        private set

    var currentAudioMode: AudioPlaybackMode = AudioPlaybackMode.HW
        private set

    private val failedVideoModes = mutableSetOf<VideoPlaybackMode>()
    private var standardParserFailed = false
    private var ffmpegReaderRejected = false
    private var audioSwAttempted = false

    /** Resets all failure state and restores HW defaults for a new Media. */
    fun onMediaChanged() {
        currentVideoMode = VideoPlaybackMode.HW
        currentVideoReader = ExtractionReader.STANDARD
        currentAudioMode = AudioPlaybackMode.HW
        failedVideoModes.clear()
        standardParserFailed = false
        ffmpegReaderRejected = false
        audioSwAttempted = false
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
            PlaybackFailureKind.PRIMARY_PARSER -> handlePrimaryParserFailure(restartFromStart, capabilities)
            PlaybackFailureKind.VIDEO_DECODER -> handleVideoDecoderFailure(restartFromStart, capabilities)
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

    private fun handlePrimaryParserFailure(
        restartFromStart: Boolean,
        capabilities: PlaybackSourceCapabilities,
    ): RecoveryAction? {
        return when (currentVideoReader) {
            ExtractionReader.STANDARD -> {
                standardParserFailed = true
                failedVideoModes += VideoPlaybackMode.HW
                if (!capabilities.isClearProgressive || ffmpegReaderRejected || VideoPlaybackMode.HW_PLUS in failedVideoModes) {
                    null
                } else {
                    currentVideoMode = VideoPlaybackMode.HW_PLUS
                    currentVideoReader = ExtractionReader.FFMPEG
                    RecoveryAction.RetryVideo(
                        mode = VideoPlaybackMode.HW_PLUS,
                        reader = ExtractionReader.FFMPEG,
                        restartFromStart = restartFromStart,
                    )
                }
            }

            ExtractionReader.FFMPEG -> {
                ffmpegReaderRejected = true
                failedVideoModes += VideoPlaybackMode.HW_PLUS
                if (standardParserFailed) return null

                val nextMode = when {
                    VideoPlaybackMode.HW !in failedVideoModes -> VideoPlaybackMode.HW
                    VideoPlaybackMode.SW !in failedVideoModes -> VideoPlaybackMode.SW
                    else -> return null
                }
                currentVideoMode = nextMode
                currentVideoReader = ExtractionReader.STANDARD
                RecoveryAction.RetryVideo(
                    mode = nextMode,
                    reader = ExtractionReader.STANDARD,
                    restartFromStart = restartFromStart,
                )
            }
        }
    }

    private fun handleVideoDecoderFailure(
        restartFromStart: Boolean,
        capabilities: PlaybackSourceCapabilities,
    ): RecoveryAction? {
        failedVideoModes += currentVideoMode

        return when (currentVideoMode) {
            VideoPlaybackMode.HW -> {
                if (capabilities.isClearProgressive && !ffmpegReaderRejected && VideoPlaybackMode.HW_PLUS !in failedVideoModes) {
                    currentVideoMode = VideoPlaybackMode.HW_PLUS
                    currentVideoReader = ExtractionReader.FFMPEG
                    RecoveryAction.RetryVideo(
                        mode = VideoPlaybackMode.HW_PLUS,
                        reader = ExtractionReader.FFMPEG,
                        restartFromStart = restartFromStart,
                    )
                } else if (VideoPlaybackMode.SW !in failedVideoModes) {
                    switchToSoftware(restartFromStart, capabilities)
                } else {
                    null
                }
            }

            VideoPlaybackMode.HW_PLUS -> {
                if (VideoPlaybackMode.HW !in failedVideoModes && !standardParserFailed) {
                    currentVideoMode = VideoPlaybackMode.HW
                    currentVideoReader = ExtractionReader.STANDARD
                    RecoveryAction.RetryVideo(
                        mode = VideoPlaybackMode.HW,
                        reader = ExtractionReader.STANDARD,
                        restartFromStart = restartFromStart,
                    )
                } else if (VideoPlaybackMode.SW !in failedVideoModes) {
                    switchToSoftware(restartFromStart, capabilities)
                } else {
                    null
                }
            }

            VideoPlaybackMode.SW -> null
        }
    }

    private fun switchToSoftware(
        restartFromStart: Boolean,
        capabilities: PlaybackSourceCapabilities,
    ): RecoveryAction.RetryVideo {
        val reader = if (standardParserFailed && !ffmpegReaderRejected && !capabilities.requiresStandardReaderForSoftware) {
            ExtractionReader.FFMPEG
        } else {
            ExtractionReader.STANDARD
        }
        currentVideoMode = VideoPlaybackMode.SW
        currentVideoReader = reader
        return RecoveryAction.RetryVideo(
            mode = VideoPlaybackMode.SW,
            reader = reader,
            restartFromStart = restartFromStart,
        )
    }
}
