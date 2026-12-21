package com.mskd.flux.features.player.data.recovery

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe

class PlaybackRecoveryCoordinatorTest : FunSpec({

    lateinit var coordinator: PlaybackRecoveryCoordinator

    beforeTest {
        coordinator = PlaybackRecoveryCoordinator()
    }

    test("initial state per Media starts in HW video with STANDARD reader and HW audio") {
        coordinator.currentVideoMode shouldBe VideoPlaybackMode.HW
        coordinator.currentVideoReader shouldBe ExtractionReader.STANDARD
        coordinator.currentAudioMode shouldBe AudioPlaybackMode.HW
    }

    test("video decoder failure ladder on clear progressive non-MP4/WebM goes HW -> HW+ -> SW (STANDARD) -> null") {
        val capabilities = PlaybackSourceCapabilities(isClearProgressive = true, requiresStandardReaderForSoftware = false)

        val step1 = coordinator.onFailure(PlaybackFailureKind.VIDEO_DECODER, positionMs = 10_000L, capabilities = capabilities)
        step1 shouldBe RecoveryAction.RetryVideo(
            mode = VideoPlaybackMode.HW_PLUS,
            reader = ExtractionReader.FFMPEG,
            restartFromStart = false,
        )
        coordinator.currentVideoMode shouldBe VideoPlaybackMode.HW_PLUS
        coordinator.currentVideoReader shouldBe ExtractionReader.FFMPEG

        val step2 = coordinator.onFailure(PlaybackFailureKind.VIDEO_DECODER, positionMs = 10_000L, capabilities = capabilities)
        step2 shouldBe RecoveryAction.RetryVideo(
            mode = VideoPlaybackMode.SW,
            reader = ExtractionReader.STANDARD,
            restartFromStart = false,
        )
        coordinator.currentVideoMode shouldBe VideoPlaybackMode.SW
        coordinator.currentVideoReader shouldBe ExtractionReader.STANDARD

        val step3 = coordinator.onFailure(PlaybackFailureKind.VIDEO_DECODER, positionMs = 10_000L, capabilities = capabilities)
        step3.shouldBeNull()
    }

    test("primary parser failure in HW switches to HW+, then video decoder failure keeps FFMPEG reader in SW when non-MP4/WebM") {
        val capabilities = PlaybackSourceCapabilities(isClearProgressive = true, requiresStandardReaderForSoftware = false)

        val step1 = coordinator.onFailure(PlaybackFailureKind.PRIMARY_PARSER, positionMs = 2_000L, capabilities = capabilities)
        step1 shouldBe RecoveryAction.RetryVideo(
            mode = VideoPlaybackMode.HW_PLUS,
            reader = ExtractionReader.FFMPEG,
            restartFromStart = true,
        )

        val step2 = coordinator.onFailure(PlaybackFailureKind.VIDEO_DECODER, positionMs = 2_000L, capabilities = capabilities)
        step2 shouldBe RecoveryAction.RetryVideo(
            mode = VideoPlaybackMode.SW,
            reader = ExtractionReader.FFMPEG,
            restartFromStart = true,
        )
        coordinator.currentVideoMode shouldBe VideoPlaybackMode.SW
        coordinator.currentVideoReader shouldBe ExtractionReader.FFMPEG

        val step3 = coordinator.onFailure(PlaybackFailureKind.VIDEO_DECODER, positionMs = 2_000L, capabilities = capabilities)
        step3.shouldBeNull()
    }

    test("MP4 or WebM reverts to STANDARD reader in SW even if standard parser previously failed") {
        val capabilities = PlaybackSourceCapabilities(isClearProgressive = true, requiresStandardReaderForSoftware = true)

        coordinator.onFailure(PlaybackFailureKind.PRIMARY_PARSER, positionMs = 12_000L, capabilities = capabilities) shouldBe
            RecoveryAction.RetryVideo(
                mode = VideoPlaybackMode.HW_PLUS,
                reader = ExtractionReader.FFMPEG,
                restartFromStart = false,
            )

        coordinator.onFailure(PlaybackFailureKind.VIDEO_DECODER, positionMs = 12_000L, capabilities = capabilities) shouldBe
            RecoveryAction.RetryVideo(
                mode = VideoPlaybackMode.SW,
                reader = ExtractionReader.STANDARD,
                restartFromStart = false,
            )
    }

    test("rejected FFMPEG reader while in HW+ falls back to SW with STANDARD reader when HW already failed") {
        val capabilities = PlaybackSourceCapabilities(isClearProgressive = true, requiresStandardReaderForSoftware = false)

        // HW decoder fails -> moves to HW+
        coordinator.onFailure(PlaybackFailureKind.VIDEO_DECODER, positionMs = 6_000L, capabilities = capabilities) shouldBe
            RecoveryAction.RetryVideo(
                mode = VideoPlaybackMode.HW_PLUS,
                reader = ExtractionReader.FFMPEG,
                restartFromStart = false,
            )

        // FFMPEG reader rejects source in HW+ -> falls back to SW with STANDARD reader
        coordinator.onFailure(PlaybackFailureKind.PRIMARY_PARSER, positionMs = 6_000L, capabilities = capabilities) shouldBe
            RecoveryAction.RetryVideo(
                mode = VideoPlaybackMode.SW,
                reader = ExtractionReader.STANDARD,
                restartFromStart = false,
            )
    }

    test("rejected FFMPEG reader returns null when both STANDARD and FFMPEG parsers failed") {
        val capabilities = PlaybackSourceCapabilities(isClearProgressive = true, requiresStandardReaderForSoftware = false)

        coordinator.onFailure(PlaybackFailureKind.PRIMARY_PARSER, positionMs = 1_000L, capabilities = capabilities) shouldBe
            RecoveryAction.RetryVideo(
                mode = VideoPlaybackMode.HW_PLUS,
                reader = ExtractionReader.FFMPEG,
                restartFromStart = true,
            )

        coordinator.onFailure(PlaybackFailureKind.PRIMARY_PARSER, positionMs = 1_000L, capabilities = capabilities).shouldBeNull()
    }

    test("non-clear-progressive skips HW+ directly to SW on decoder failure and returns null on primary parser failure") {
        val capabilities = PlaybackSourceCapabilities(isClearProgressive = false, requiresStandardReaderForSoftware = false)

        coordinator.onFailure(PlaybackFailureKind.VIDEO_DECODER, positionMs = 8_000L, capabilities = capabilities) shouldBe
            RecoveryAction.RetryVideo(
                mode = VideoPlaybackMode.SW,
                reader = ExtractionReader.STANDARD,
                restartFromStart = false,
            )

        coordinator.onMediaChanged()
        coordinator.onFailure(PlaybackFailureKind.PRIMARY_PARSER, positionMs = 8_000L, capabilities = capabilities).shouldBeNull()
    }

    test("audio decoder fallback runs HW -> SW -> null independently without changing video mode or reader") {
        val capabilities = PlaybackSourceCapabilities(isClearProgressive = true, requiresStandardReaderForSoftware = false)

        coordinator.onFailure(PlaybackFailureKind.AUDIO_DECODER, positionMs = 10_000L, capabilities = capabilities) shouldBe
            RecoveryAction.RetryAudio(
                mode = AudioPlaybackMode.SW,
                restartFromStart = false,
            )
        coordinator.currentAudioMode shouldBe AudioPlaybackMode.SW
        coordinator.currentVideoMode shouldBe VideoPlaybackMode.HW
        coordinator.currentVideoReader shouldBe ExtractionReader.STANDARD

        coordinator.onFailure(PlaybackFailureKind.AUDIO_DECODER, positionMs = 10_000L, capabilities = capabilities).shouldBeNull()
    }

    test("OTHER failure returns null immediately without retry") {
        val capabilities = PlaybackSourceCapabilities(isClearProgressive = true, requiresStandardReaderForSoftware = false)

        coordinator.onFailure(PlaybackFailureKind.OTHER, positionMs = 10_000L, capabilities = capabilities).shouldBeNull()
        coordinator.currentVideoMode shouldBe VideoPlaybackMode.HW
        coordinator.currentAudioMode shouldBe AudioPlaybackMode.HW
    }

    test("failures below 5000ms set restartFromStart true while 5000ms or later preserve position") {
        val capabilities = PlaybackSourceCapabilities(isClearProgressive = true, requiresStandardReaderForSoftware = false)

        coordinator.onFailure(PlaybackFailureKind.VIDEO_DECODER, positionMs = 4_999L, capabilities = capabilities) shouldBe
            RecoveryAction.RetryVideo(
                mode = VideoPlaybackMode.HW_PLUS,
                reader = ExtractionReader.FFMPEG,
                restartFromStart = true,
            )

        coordinator.onFailure(PlaybackFailureKind.VIDEO_DECODER, positionMs = 5_000L, capabilities = capabilities) shouldBe
            RecoveryAction.RetryVideo(
                mode = VideoPlaybackMode.SW,
                reader = ExtractionReader.STANDARD,
                restartFromStart = false,
            )
    }

    test("onMediaChanged resets all failure state and restores HW / STANDARD / HW") {
        val capabilities = PlaybackSourceCapabilities(isClearProgressive = true, requiresStandardReaderForSoftware = false)

        coordinator.onFailure(PlaybackFailureKind.VIDEO_DECODER, positionMs = 10_000L, capabilities = capabilities)
        coordinator.onFailure(PlaybackFailureKind.VIDEO_DECODER, positionMs = 10_000L, capabilities = capabilities)
        coordinator.onFailure(PlaybackFailureKind.AUDIO_DECODER, positionMs = 10_000L, capabilities = capabilities)

        coordinator.currentVideoMode shouldBe VideoPlaybackMode.SW
        coordinator.currentAudioMode shouldBe AudioPlaybackMode.SW

        coordinator.onMediaChanged()

        coordinator.currentVideoMode shouldBe VideoPlaybackMode.HW
        coordinator.currentVideoReader shouldBe ExtractionReader.STANDARD
        coordinator.currentAudioMode shouldBe AudioPlaybackMode.HW

        coordinator.onFailure(PlaybackFailureKind.VIDEO_DECODER, positionMs = 10_000L, capabilities = capabilities) shouldBe
            RecoveryAction.RetryVideo(
                mode = VideoPlaybackMode.HW_PLUS,
                reader = ExtractionReader.FFMPEG,
                restartFromStart = false,
            )
    }
})
