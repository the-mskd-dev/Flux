package com.mskd.flux.features.player.data.recovery

import com.mskd.flux.features.player.domain.model.DecoderMode
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe

class PlaybackRecoveryCoordinatorTest : FunSpec({

    lateinit var coordinator: PlaybackRecoveryCoordinator

    val progressive = PlaybackSourceCapabilities(isClearProgressive = true, prefersStandardReaderForSoftware = false)
    val mp4 = PlaybackSourceCapabilities(isClearProgressive = true, prefersStandardReaderForSoftware = true)
    val adaptive = PlaybackSourceCapabilities(isClearProgressive = false, prefersStandardReaderForSoftware = false)

    fun pipeline(mode: DecoderMode, reader: ExtractionReader) = VideoPipeline(mode, reader)

    fun failVideo(kind: PlaybackFailureKind, capabilities: PlaybackSourceCapabilities): VideoPipeline? =
        (coordinator.onFailure(kind, positionMs = 10_000L, capabilities = capabilities) as RecoveryAction.RetryVideo?)
            ?.let { VideoPipeline(it.mode, it.reader) }

    beforeTest {
        coordinator = PlaybackRecoveryCoordinator()
    }

    test("initial state per Media starts in HW video with STANDARD reader and HW audio") {
        coordinator.currentVideoMode shouldBe DecoderMode.HW
        coordinator.currentVideoReader shouldBe ExtractionReader.STANDARD
        coordinator.currentAudioMode shouldBe AudioPlaybackMode.HW
    }

    context("starting pipeline") {

        listOf(
            Triple(DecoderMode.HW, progressive, pipeline(DecoderMode.HW, ExtractionReader.STANDARD)),
            Triple(DecoderMode.HW_PLUS, progressive, pipeline(DecoderMode.HW_PLUS, ExtractionReader.FFMPEG)),
            Triple(DecoderMode.SW, progressive, pipeline(DecoderMode.SW, ExtractionReader.FFMPEG)),
            Triple(DecoderMode.HW, mp4, pipeline(DecoderMode.HW, ExtractionReader.STANDARD)),
            Triple(DecoderMode.HW_PLUS, mp4, pipeline(DecoderMode.HW_PLUS, ExtractionReader.FFMPEG)),
            Triple(DecoderMode.SW, mp4, pipeline(DecoderMode.SW, ExtractionReader.STANDARD)),
            Triple(DecoderMode.HW, adaptive, pipeline(DecoderMode.HW, ExtractionReader.STANDARD)),
            // HW+ cannot apply, so the Media starts in the next mode
            Triple(DecoderMode.HW_PLUS, adaptive, pipeline(DecoderMode.HW, ExtractionReader.STANDARD)),
            Triple(DecoderMode.SW, adaptive, pipeline(DecoderMode.SW, ExtractionReader.STANDARD)),
        ).forEach { (chosen, capabilities, expected) ->
            test("$chosen on $capabilities starts with $expected") {
                startingVideoPipeline(chosen, capabilities) shouldBe expected

                coordinator.onMediaChanged(chosen, capabilities)

                coordinator.currentVideoMode shouldBe expected.mode
                coordinator.currentVideoReader shouldBe expected.reader
            }
        }
    }

    context("fallback order") {

        val hw = pipeline(DecoderMode.HW, ExtractionReader.STANDARD)
        val hwPlus = pipeline(DecoderMode.HW_PLUS, ExtractionReader.FFMPEG)
        val sw = pipeline(DecoderMode.SW, ExtractionReader.FFMPEG)

        listOf(
            DecoderMode.HW to listOf(hwPlus, sw),
            DecoderMode.HW_PLUS to listOf(hw, sw),
            DecoderMode.SW to listOf(hw, hwPlus),
        ).forEach { (chosen, fallbacks) ->
            test("from $chosen, decoder failures try $fallbacks then give up") {
                coordinator.onMediaChanged(chosen, progressive)

                fallbacks.forEach { failVideo(PlaybackFailureKind.VIDEO_DECODER, progressive) shouldBe it }

                failVideo(PlaybackFailureKind.VIDEO_DECODER, progressive).shouldBeNull()
            }
        }

        test("HW+ chosen on an adaptive item starts in HW and only has SW left") {
            coordinator.onMediaChanged(DecoderMode.HW_PLUS, adaptive)

            failVideo(PlaybackFailureKind.VIDEO_DECODER, adaptive) shouldBe pipeline(DecoderMode.SW, ExtractionReader.STANDARD)
            failVideo(PlaybackFailureKind.VIDEO_DECODER, adaptive).shouldBeNull()
        }
    }

    context("rejected readers") {

        test("SW retries with the Media3 reader when FFmpeg rejects the file, then skips HW+") {
            coordinator.onMediaChanged(DecoderMode.SW, progressive)

            failVideo(PlaybackFailureKind.PRIMARY_PARSER, progressive) shouldBe pipeline(DecoderMode.SW, ExtractionReader.STANDARD)
            failVideo(PlaybackFailureKind.VIDEO_DECODER, progressive) shouldBe pipeline(DecoderMode.HW, ExtractionReader.STANDARD)
            failVideo(PlaybackFailureKind.VIDEO_DECODER, progressive).shouldBeNull()
        }

        test("SW retries with the FFmpeg reader when Media3 rejects an MP4 or WebM, then skips HW") {
            coordinator.onMediaChanged(DecoderMode.SW, mp4)

            failVideo(PlaybackFailureKind.PRIMARY_PARSER, mp4) shouldBe pipeline(DecoderMode.SW, ExtractionReader.FFMPEG)
            failVideo(PlaybackFailureKind.VIDEO_DECODER, mp4) shouldBe pipeline(DecoderMode.HW_PLUS, ExtractionReader.FFMPEG)
            failVideo(PlaybackFailureKind.VIDEO_DECODER, mp4).shouldBeNull()
        }

        test("SW on an adaptive item has no other reader to retry") {
            coordinator.onMediaChanged(DecoderMode.SW, adaptive)

            failVideo(PlaybackFailureKind.PRIMARY_PARSER, adaptive).shouldBeNull()
        }

        test("a Media3 rejection after HW+ failed keeps SW on the FFmpeg reader") {
            coordinator.onMediaChanged(DecoderMode.HW_PLUS, progressive)

            failVideo(PlaybackFailureKind.VIDEO_DECODER, progressive) shouldBe pipeline(DecoderMode.HW, ExtractionReader.STANDARD)
            failVideo(PlaybackFailureKind.PRIMARY_PARSER, progressive) shouldBe pipeline(DecoderMode.SW, ExtractionReader.FFMPEG)
        }
    }

    test("video decoder failure ladder on clear progressive non-MP4/WebM goes HW -> HW+ -> SW (FFMPEG) -> null") {
        val capabilities = PlaybackSourceCapabilities(isClearProgressive = true, prefersStandardReaderForSoftware = false)

        val step1 = coordinator.onFailure(PlaybackFailureKind.VIDEO_DECODER, positionMs = 10_000L, capabilities = capabilities)
        step1 shouldBe RecoveryAction.RetryVideo(
            mode = DecoderMode.HW_PLUS,
            reader = ExtractionReader.FFMPEG,
            restartFromStart = false,
        )
        coordinator.currentVideoMode shouldBe DecoderMode.HW_PLUS
        coordinator.currentVideoReader shouldBe ExtractionReader.FFMPEG

        val step2 = coordinator.onFailure(PlaybackFailureKind.VIDEO_DECODER, positionMs = 10_000L, capabilities = capabilities)
        step2 shouldBe RecoveryAction.RetryVideo(
            mode = DecoderMode.SW,
            reader = ExtractionReader.FFMPEG,
            restartFromStart = false,
        )
        coordinator.currentVideoMode shouldBe DecoderMode.SW
        coordinator.currentVideoReader shouldBe ExtractionReader.FFMPEG

        val step3 = coordinator.onFailure(PlaybackFailureKind.VIDEO_DECODER, positionMs = 10_000L, capabilities = capabilities)
        step3.shouldBeNull()
    }

    test("primary parser failure in HW switches to HW+, then video decoder failure keeps FFMPEG reader in SW when non-MP4/WebM") {
        val capabilities = PlaybackSourceCapabilities(isClearProgressive = true, prefersStandardReaderForSoftware = false)

        val step1 = coordinator.onFailure(PlaybackFailureKind.PRIMARY_PARSER, positionMs = 2_000L, capabilities = capabilities)
        step1 shouldBe RecoveryAction.RetryVideo(
            mode = DecoderMode.HW_PLUS,
            reader = ExtractionReader.FFMPEG,
            restartFromStart = true,
        )

        val step2 = coordinator.onFailure(PlaybackFailureKind.VIDEO_DECODER, positionMs = 2_000L, capabilities = capabilities)
        step2 shouldBe RecoveryAction.RetryVideo(
            mode = DecoderMode.SW,
            reader = ExtractionReader.FFMPEG,
            restartFromStart = true,
        )
        coordinator.currentVideoMode shouldBe DecoderMode.SW
        coordinator.currentVideoReader shouldBe ExtractionReader.FFMPEG

        val step3 = coordinator.onFailure(PlaybackFailureKind.VIDEO_DECODER, positionMs = 2_000L, capabilities = capabilities)
        step3.shouldBeNull()
    }

    test("MP4 or WebM keeps the FFMPEG reader in SW when the standard parser previously failed") {
        val capabilities = PlaybackSourceCapabilities(isClearProgressive = true, prefersStandardReaderForSoftware = true)

        coordinator.onFailure(PlaybackFailureKind.PRIMARY_PARSER, positionMs = 12_000L, capabilities = capabilities) shouldBe
            RecoveryAction.RetryVideo(
                mode = DecoderMode.HW_PLUS,
                reader = ExtractionReader.FFMPEG,
                restartFromStart = false,
            )

        coordinator.onFailure(PlaybackFailureKind.VIDEO_DECODER, positionMs = 12_000L, capabilities = capabilities) shouldBe
            RecoveryAction.RetryVideo(
                mode = DecoderMode.SW,
                reader = ExtractionReader.FFMPEG,
                restartFromStart = false,
            )
    }

    test("rejected FFMPEG reader while in HW+ falls back to SW with STANDARD reader when HW already failed") {
        val capabilities = PlaybackSourceCapabilities(isClearProgressive = true, prefersStandardReaderForSoftware = false)

        // HW decoder fails -> moves to HW+
        coordinator.onFailure(PlaybackFailureKind.VIDEO_DECODER, positionMs = 6_000L, capabilities = capabilities) shouldBe
            RecoveryAction.RetryVideo(
                mode = DecoderMode.HW_PLUS,
                reader = ExtractionReader.FFMPEG,
                restartFromStart = false,
            )

        // FFMPEG reader rejects source in HW+ -> falls back to SW with STANDARD reader
        coordinator.onFailure(PlaybackFailureKind.PRIMARY_PARSER, positionMs = 6_000L, capabilities = capabilities) shouldBe
            RecoveryAction.RetryVideo(
                mode = DecoderMode.SW,
                reader = ExtractionReader.STANDARD,
                restartFromStart = false,
            )
    }

    test("rejected FFMPEG reader returns null when both STANDARD and FFMPEG parsers failed") {
        val capabilities = PlaybackSourceCapabilities(isClearProgressive = true, prefersStandardReaderForSoftware = false)

        coordinator.onFailure(PlaybackFailureKind.PRIMARY_PARSER, positionMs = 1_000L, capabilities = capabilities) shouldBe
            RecoveryAction.RetryVideo(
                mode = DecoderMode.HW_PLUS,
                reader = ExtractionReader.FFMPEG,
                restartFromStart = true,
            )

        coordinator.onFailure(PlaybackFailureKind.PRIMARY_PARSER, positionMs = 1_000L, capabilities = capabilities).shouldBeNull()
    }

    test("non-clear-progressive skips HW+ directly to SW on decoder failure and returns null on primary parser failure") {
        val capabilities = PlaybackSourceCapabilities(isClearProgressive = false, prefersStandardReaderForSoftware = false)

        coordinator.onFailure(PlaybackFailureKind.VIDEO_DECODER, positionMs = 8_000L, capabilities = capabilities) shouldBe
            RecoveryAction.RetryVideo(
                mode = DecoderMode.SW,
                reader = ExtractionReader.STANDARD,
                restartFromStart = false,
            )

        coordinator.onMediaChanged(DecoderMode.HW, capabilities)
        coordinator.onFailure(PlaybackFailureKind.PRIMARY_PARSER, positionMs = 8_000L, capabilities = capabilities).shouldBeNull()
    }

    test("audio decoder fallback runs HW -> SW -> null independently without changing video mode or reader") {
        val capabilities = PlaybackSourceCapabilities(isClearProgressive = true, prefersStandardReaderForSoftware = false)

        coordinator.onFailure(PlaybackFailureKind.AUDIO_DECODER, positionMs = 10_000L, capabilities = capabilities) shouldBe
            RecoveryAction.RetryAudio(
                mode = AudioPlaybackMode.SW,
                restartFromStart = false,
            )
        coordinator.currentAudioMode shouldBe AudioPlaybackMode.SW
        coordinator.currentVideoMode shouldBe DecoderMode.HW
        coordinator.currentVideoReader shouldBe ExtractionReader.STANDARD

        coordinator.onFailure(PlaybackFailureKind.AUDIO_DECODER, positionMs = 10_000L, capabilities = capabilities).shouldBeNull()
    }

    test("OTHER failure returns null immediately without retry") {
        val capabilities = PlaybackSourceCapabilities(isClearProgressive = true, prefersStandardReaderForSoftware = false)

        coordinator.onFailure(PlaybackFailureKind.OTHER, positionMs = 10_000L, capabilities = capabilities).shouldBeNull()
        coordinator.currentVideoMode shouldBe DecoderMode.HW
        coordinator.currentAudioMode shouldBe AudioPlaybackMode.HW
    }

    test("failures below 5000ms set restartFromStart true while 5000ms or later preserve position") {
        val capabilities = PlaybackSourceCapabilities(isClearProgressive = true, prefersStandardReaderForSoftware = false)

        coordinator.onFailure(PlaybackFailureKind.VIDEO_DECODER, positionMs = 4_999L, capabilities = capabilities) shouldBe
            RecoveryAction.RetryVideo(
                mode = DecoderMode.HW_PLUS,
                reader = ExtractionReader.FFMPEG,
                restartFromStart = true,
            )

        coordinator.onFailure(PlaybackFailureKind.VIDEO_DECODER, positionMs = 5_000L, capabilities = capabilities) shouldBe
            RecoveryAction.RetryVideo(
                mode = DecoderMode.SW,
                reader = ExtractionReader.FFMPEG,
                restartFromStart = false,
            )
    }

    test("onMediaChanged resets all failure state and restores HW / STANDARD / HW") {
        val capabilities = PlaybackSourceCapabilities(isClearProgressive = true, prefersStandardReaderForSoftware = false)

        coordinator.onFailure(PlaybackFailureKind.VIDEO_DECODER, positionMs = 10_000L, capabilities = capabilities)
        coordinator.onFailure(PlaybackFailureKind.VIDEO_DECODER, positionMs = 10_000L, capabilities = capabilities)
        coordinator.onFailure(PlaybackFailureKind.AUDIO_DECODER, positionMs = 10_000L, capabilities = capabilities)

        coordinator.currentVideoMode shouldBe DecoderMode.SW
        coordinator.currentAudioMode shouldBe AudioPlaybackMode.SW

        coordinator.onMediaChanged(DecoderMode.HW, capabilities)

        coordinator.currentVideoMode shouldBe DecoderMode.HW
        coordinator.currentVideoReader shouldBe ExtractionReader.STANDARD
        coordinator.currentAudioMode shouldBe AudioPlaybackMode.HW

        coordinator.onFailure(PlaybackFailureKind.VIDEO_DECODER, positionMs = 10_000L, capabilities = capabilities) shouldBe
            RecoveryAction.RetryVideo(
                mode = DecoderMode.HW_PLUS,
                reader = ExtractionReader.FFMPEG,
                restartFromStart = false,
            )
    }

    context("viewer switch") {

        test("starts over from the chosen mode, with failed modes usable again") {
            coordinator.onMediaChanged(DecoderMode.HW, progressive)
            failVideo(PlaybackFailureKind.VIDEO_DECODER, progressive)
            failVideo(PlaybackFailureKind.VIDEO_DECODER, progressive)

            coordinator.onViewerSwitch(DecoderMode.HW, progressive) shouldBe
                pipeline(DecoderMode.HW, ExtractionReader.STANDARD)

            coordinator.currentVideoMode shouldBe DecoderMode.HW
            coordinator.currentVideoReader shouldBe ExtractionReader.STANDARD
            failVideo(PlaybackFailureKind.VIDEO_DECODER, progressive) shouldBe
                pipeline(DecoderMode.HW_PLUS, ExtractionReader.FFMPEG)
            failVideo(PlaybackFailureKind.VIDEO_DECODER, progressive) shouldBe
                pipeline(DecoderMode.SW, ExtractionReader.FFMPEG)
        }

        test("makes rejected readers usable again") {
            coordinator.onMediaChanged(DecoderMode.HW_PLUS, progressive)
            failVideo(PlaybackFailureKind.PRIMARY_PARSER, progressive)

            coordinator.onViewerSwitch(DecoderMode.SW, progressive) shouldBe
                pipeline(DecoderMode.SW, ExtractionReader.FFMPEG)
        }

        test("keeps the audio decoder and its failure history") {
            coordinator.onMediaChanged(DecoderMode.HW, progressive)
            coordinator.onFailure(PlaybackFailureKind.AUDIO_DECODER, positionMs = 10_000L, capabilities = progressive)

            coordinator.onViewerSwitch(DecoderMode.SW, progressive)

            coordinator.currentAudioMode shouldBe AudioPlaybackMode.SW
            coordinator.onFailure(PlaybackFailureKind.AUDIO_DECODER, positionMs = 10_000L, capabilities = progressive)
                .shouldBeNull()
        }
    }
})
