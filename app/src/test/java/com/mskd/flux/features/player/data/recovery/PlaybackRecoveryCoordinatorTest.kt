package com.mskd.flux.features.player.data.recovery

import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.TrackGroup
import androidx.media3.common.Tracks
import com.mskd.flux.features.player.domain.model.DecoderMode
import com.mskd.flux.features.player.domain.model.withFirst
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe

class PlaybackRecoveryCoordinatorTest : FunSpec({

    lateinit var coordinator: PlaybackRecoveryCoordinator

    val progressive = PlaybackSourceCapabilities(isClearProgressive = true, prefersStandardReaderForSoftware = { false })
    val mp4 = PlaybackSourceCapabilities(isClearProgressive = true, prefersStandardReaderForSoftware = { true })
    val adaptive = PlaybackSourceCapabilities(isClearProgressive = false, prefersStandardReaderForSoftware = { false })

    fun pipeline(mode: DecoderMode, reader: ExtractionReader) = VideoPipeline(mode, reader)

    /** The default order with [mode] on top. */
    fun orderWithTop(mode: DecoderMode) = DecoderMode.entries.withFirst(mode)

    fun failVideo(kind: PlaybackFailureKind, capabilities: PlaybackSourceCapabilities): VideoPipeline? =
        (coordinator.onFailure(kind, positionMs = 10_000L, capabilities = capabilities) as RecoveryAction.RetryVideo?)
            ?.let { VideoPipeline(it.mode, it.reader) }

    fun group(mimeType: String, @C.FormatSupport support: Int) = Tracks.Group(
        TrackGroup(Format.Builder().setSampleMimeType(mimeType).build()),
        false,
        intArrayOf(support),
        booleanArrayOf(support == C.FORMAT_HANDLED),
    )

    fun video(@C.FormatSupport support: Int) = group(MimeTypes.VIDEO_H265, support)

    val audio = group(MimeTypes.AUDIO_AAC, C.FORMAT_HANDLED)
    val unsupportedVideo = Tracks(listOf(video(C.FORMAT_UNSUPPORTED_SUBTYPE), audio))

    fun report(
        tracks: Tracks,
        capabilities: PlaybackSourceCapabilities = progressive,
        positionMs: Long = 10_000L,
    ): VideoPipeline? = coordinator.onTracksChanged(tracks.hasUnplayableVideo(), positionMs, capabilities)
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
            val item = when (capabilities) {
                progressive -> "a progressive item"
                mp4 -> "an MP4 item"
                else -> "an adaptive item"
            }
            test("$chosen on $item starts with $expected") {
                startingVideoPipeline(orderWithTop(chosen), capabilities) shouldBe expected

                coordinator.onMediaChanged(orderWithTop(chosen), capabilities)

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
                coordinator.onMediaChanged(orderWithTop(chosen), progressive)

                fallbacks.forEach { failVideo(PlaybackFailureKind.VIDEO_DECODER, progressive) shouldBe it }

                failVideo(PlaybackFailureKind.VIDEO_DECODER, progressive).shouldBeNull()
            }
        }

        test("HW+ chosen on an adaptive item starts in HW and only has SW left") {
            coordinator.onMediaChanged(orderWithTop(DecoderMode.HW_PLUS), adaptive)

            failVideo(PlaybackFailureKind.VIDEO_DECODER, adaptive) shouldBe pipeline(DecoderMode.SW, ExtractionReader.STANDARD)
            failVideo(PlaybackFailureKind.VIDEO_DECODER, adaptive).shouldBeNull()
        }
    }

    context("rejected readers") {

        test("SW retries with the Media3 reader when FFmpeg rejects the file, then skips HW+") {
            coordinator.onMediaChanged(orderWithTop(DecoderMode.SW), progressive)

            failVideo(PlaybackFailureKind.PRIMARY_PARSER, progressive) shouldBe pipeline(DecoderMode.SW, ExtractionReader.STANDARD)
            failVideo(PlaybackFailureKind.VIDEO_DECODER, progressive) shouldBe pipeline(DecoderMode.HW, ExtractionReader.STANDARD)
            failVideo(PlaybackFailureKind.VIDEO_DECODER, progressive).shouldBeNull()
        }

        test("SW retries with the FFmpeg reader when Media3 rejects an MP4 or WebM, then skips HW") {
            coordinator.onMediaChanged(orderWithTop(DecoderMode.SW), mp4)

            failVideo(PlaybackFailureKind.PRIMARY_PARSER, mp4) shouldBe pipeline(DecoderMode.SW, ExtractionReader.FFMPEG)
            failVideo(PlaybackFailureKind.VIDEO_DECODER, mp4) shouldBe pipeline(DecoderMode.HW_PLUS, ExtractionReader.FFMPEG)
            failVideo(PlaybackFailureKind.VIDEO_DECODER, mp4).shouldBeNull()
        }

        test("SW on an adaptive item has no other reader to retry") {
            coordinator.onMediaChanged(orderWithTop(DecoderMode.SW), adaptive)

            failVideo(PlaybackFailureKind.PRIMARY_PARSER, adaptive).shouldBeNull()
        }

        test("a Media3 rejection after HW+ failed keeps SW on the FFmpeg reader") {
            coordinator.onMediaChanged(orderWithTop(DecoderMode.HW_PLUS), progressive)

            failVideo(PlaybackFailureKind.VIDEO_DECODER, progressive) shouldBe pipeline(DecoderMode.HW, ExtractionReader.STANDARD)
            failVideo(PlaybackFailureKind.PRIMARY_PARSER, progressive) shouldBe pipeline(DecoderMode.SW, ExtractionReader.FFMPEG)
        }
    }

    context("when the player cannot select its decoder, SW cannot apply") {

        val withoutSoftware = PlaybackSourceCapabilities(
            isClearProgressive = true,
            isSoftwareDecoderAvailable = false,
        )

        test("a Media with SW chosen starts in HW") {
            coordinator.onMediaChanged(orderWithTop(DecoderMode.SW), withoutSoftware)

            coordinator.currentVideoMode shouldBe DecoderMode.HW
            coordinator.currentVideoReader shouldBe ExtractionReader.STANDARD
        }

        test("the fallback stops after HW and HW+") {
            coordinator.onMediaChanged(orderWithTop(DecoderMode.HW), withoutSoftware)

            failVideo(PlaybackFailureKind.VIDEO_DECODER, withoutSoftware) shouldBe
                pipeline(DecoderMode.HW_PLUS, ExtractionReader.FFMPEG)
            failVideo(PlaybackFailureKind.VIDEO_DECODER, withoutSoftware).shouldBeNull()
        }
    }

    test("the container type is not read unless SW is considered") {
        val unreadable = PlaybackSourceCapabilities(
            isClearProgressive = true,
            prefersStandardReaderForSoftware = { error("The container type was read") },
        )

        coordinator.onMediaChanged(orderWithTop(DecoderMode.HW), unreadable)

        report(Tracks(listOf(video(C.FORMAT_HANDLED), audio)), unreadable).shouldBeNull()
        failVideo(PlaybackFailureKind.VIDEO_DECODER, unreadable) shouldBe
            pipeline(DecoderMode.HW_PLUS, ExtractionReader.FFMPEG)
    }

    test("video decoder failure ladder on clear progressive non-MP4/WebM goes HW -> HW+ -> SW (FFMPEG) -> null") {
        val capabilities = PlaybackSourceCapabilities(isClearProgressive = true, prefersStandardReaderForSoftware = { false })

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
        val capabilities = PlaybackSourceCapabilities(isClearProgressive = true, prefersStandardReaderForSoftware = { false })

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
        val capabilities = PlaybackSourceCapabilities(isClearProgressive = true, prefersStandardReaderForSoftware = { true })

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
        val capabilities = PlaybackSourceCapabilities(isClearProgressive = true, prefersStandardReaderForSoftware = { false })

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
        val capabilities = PlaybackSourceCapabilities(isClearProgressive = true, prefersStandardReaderForSoftware = { false })

        coordinator.onFailure(PlaybackFailureKind.PRIMARY_PARSER, positionMs = 1_000L, capabilities = capabilities) shouldBe
            RecoveryAction.RetryVideo(
                mode = DecoderMode.HW_PLUS,
                reader = ExtractionReader.FFMPEG,
                restartFromStart = true,
            )

        coordinator.onFailure(PlaybackFailureKind.PRIMARY_PARSER, positionMs = 1_000L, capabilities = capabilities).shouldBeNull()
    }

    test("non-clear-progressive skips HW+ directly to SW on decoder failure and returns null on primary parser failure") {
        val capabilities = PlaybackSourceCapabilities(isClearProgressive = false, prefersStandardReaderForSoftware = { false })

        coordinator.onFailure(PlaybackFailureKind.VIDEO_DECODER, positionMs = 8_000L, capabilities = capabilities) shouldBe
            RecoveryAction.RetryVideo(
                mode = DecoderMode.SW,
                reader = ExtractionReader.STANDARD,
                restartFromStart = false,
            )

        coordinator.onMediaChanged(orderWithTop(DecoderMode.HW), capabilities)
        coordinator.onFailure(PlaybackFailureKind.PRIMARY_PARSER, positionMs = 8_000L, capabilities = capabilities).shouldBeNull()
    }

    test("audio decoder fallback runs HW -> SW -> null independently without changing video mode or reader") {
        val capabilities = PlaybackSourceCapabilities(isClearProgressive = true, prefersStandardReaderForSoftware = { false })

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
        val capabilities = PlaybackSourceCapabilities(isClearProgressive = true, prefersStandardReaderForSoftware = { false })

        coordinator.onFailure(PlaybackFailureKind.OTHER, positionMs = 10_000L, capabilities = capabilities).shouldBeNull()
        coordinator.currentVideoMode shouldBe DecoderMode.HW
        coordinator.currentAudioMode shouldBe AudioPlaybackMode.HW
    }

    test("failures below 5000ms set restartFromStart true while 5000ms or later preserve position") {
        val capabilities = PlaybackSourceCapabilities(isClearProgressive = true, prefersStandardReaderForSoftware = { false })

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
        val capabilities = PlaybackSourceCapabilities(isClearProgressive = true, prefersStandardReaderForSoftware = { false })

        coordinator.onFailure(PlaybackFailureKind.VIDEO_DECODER, positionMs = 10_000L, capabilities = capabilities)
        coordinator.onFailure(PlaybackFailureKind.VIDEO_DECODER, positionMs = 10_000L, capabilities = capabilities)
        coordinator.onFailure(PlaybackFailureKind.AUDIO_DECODER, positionMs = 10_000L, capabilities = capabilities)

        coordinator.currentVideoMode shouldBe DecoderMode.SW
        coordinator.currentAudioMode shouldBe AudioPlaybackMode.SW

        coordinator.onMediaChanged(orderWithTop(DecoderMode.HW), capabilities)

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

        test("starts over from the first mode of the order, with failed modes usable again") {
            coordinator.onMediaChanged(orderWithTop(DecoderMode.HW), progressive)
            failVideo(PlaybackFailureKind.VIDEO_DECODER, progressive)
            failVideo(PlaybackFailureKind.VIDEO_DECODER, progressive)

            coordinator.onViewerOrderChange(orderWithTop(DecoderMode.HW), progressive) shouldBe
                pipeline(DecoderMode.HW, ExtractionReader.STANDARD)

            coordinator.currentVideoMode shouldBe DecoderMode.HW
            coordinator.currentVideoReader shouldBe ExtractionReader.STANDARD
            failVideo(PlaybackFailureKind.VIDEO_DECODER, progressive) shouldBe
                pipeline(DecoderMode.HW_PLUS, ExtractionReader.FFMPEG)
            failVideo(PlaybackFailureKind.VIDEO_DECODER, progressive) shouldBe
                pipeline(DecoderMode.SW, ExtractionReader.FFMPEG)
        }

        test("makes rejected readers usable again") {
            coordinator.onMediaChanged(orderWithTop(DecoderMode.HW_PLUS), progressive)
            failVideo(PlaybackFailureKind.PRIMARY_PARSER, progressive)

            coordinator.onViewerOrderChange(orderWithTop(DecoderMode.SW), progressive) shouldBe
                pipeline(DecoderMode.SW, ExtractionReader.FFMPEG)
        }

        test("keeps the audio decoder and its failure history") {
            coordinator.onMediaChanged(orderWithTop(DecoderMode.HW), progressive)
            coordinator.onFailure(PlaybackFailureKind.AUDIO_DECODER, positionMs = 10_000L, capabilities = progressive)

            coordinator.onViewerOrderChange(orderWithTop(DecoderMode.SW), progressive)

            coordinator.currentAudioMode shouldBe AudioPlaybackMode.SW
            coordinator.onFailure(PlaybackFailureKind.AUDIO_DECODER, positionMs = 10_000L, capabilities = progressive)
                .shouldBeNull()
        }
    }

    context("Decoder order") {

        val hw = pipeline(DecoderMode.HW, ExtractionReader.STANDARD)
        val hwPlus = pipeline(DecoderMode.HW_PLUS, ExtractionReader.FFMPEG)
        val sw = pipeline(DecoderMode.SW, ExtractionReader.FFMPEG)

        test("the fallback follows the order") {
            coordinator.onMediaChanged(listOf(DecoderMode.HW_PLUS, DecoderMode.SW, DecoderMode.HW), progressive)

            coordinator.currentVideoMode shouldBe DecoderMode.HW_PLUS
            failVideo(PlaybackFailureKind.VIDEO_DECODER, progressive) shouldBe sw
            failVideo(PlaybackFailureKind.VIDEO_DECODER, progressive) shouldBe hw
            failVideo(PlaybackFailureKind.VIDEO_DECODER, progressive).shouldBeNull()
        }

        test("a mode that cannot apply is skipped in the middle of the order") {
            val withoutSoftware = PlaybackSourceCapabilities(isSoftwareDecoderAvailable = false)
            coordinator.onMediaChanged(listOf(DecoderMode.HW, DecoderMode.SW, DecoderMode.HW_PLUS), withoutSoftware)

            failVideo(PlaybackFailureKind.VIDEO_DECODER, withoutSoftware) shouldBe hwPlus
        }

        test("a change that keeps the mode in use does not reload, and changes the next fallback") {
            coordinator.onMediaChanged(DecoderMode.entries, progressive)

            coordinator.onViewerOrderChange(listOf(DecoderMode.HW, DecoderMode.SW, DecoderMode.HW_PLUS), progressive)
                .shouldBeNull()

            coordinator.currentVideoMode shouldBe DecoderMode.HW
            failVideo(PlaybackFailureKind.VIDEO_DECODER, progressive) shouldBe sw
        }

        test("a change that keeps the mode in use keeps the failed modes ruled out") {
            coordinator.onMediaChanged(DecoderMode.entries, progressive)
            failVideo(PlaybackFailureKind.VIDEO_DECODER, progressive) shouldBe hwPlus

            coordinator.onViewerOrderChange(orderWithTop(DecoderMode.HW_PLUS), progressive).shouldBeNull()

            failVideo(PlaybackFailureKind.VIDEO_DECODER, progressive) shouldBe sw
            failVideo(PlaybackFailureKind.VIDEO_DECODER, progressive).shouldBeNull()
        }

        test("SW on its second reader is not reloaded while it stays first, and the reader stays rejected") {
            coordinator.onMediaChanged(orderWithTop(DecoderMode.SW), progressive)
            failVideo(PlaybackFailureKind.PRIMARY_PARSER, progressive)

            coordinator.onViewerOrderChange(listOf(DecoderMode.SW, DecoderMode.HW_PLUS, DecoderMode.HW), progressive)
                .shouldBeNull()

            coordinator.currentVideoReader shouldBe ExtractionReader.STANDARD
            // HW+ only has the rejected FFmpeg reader
            failVideo(PlaybackFailureKind.VIDEO_DECODER, progressive) shouldBe hw
        }

        test("SW on top of the order does not reload when it cannot apply and the next mode is in use") {
            val withoutSoftware = PlaybackSourceCapabilities(isSoftwareDecoderAvailable = false)
            coordinator.onMediaChanged(DecoderMode.entries, withoutSoftware)

            coordinator.onViewerOrderChange(orderWithTop(DecoderMode.SW), withoutSoftware).shouldBeNull()

            coordinator.currentVideoMode shouldBe DecoderMode.HW
        }
    }

    context("video the mode cannot play") {

        test("counts as a decoder failure of the mode in use") {
            coordinator.onMediaChanged(orderWithTop(DecoderMode.SW), progressive)

            report(unsupportedVideo) shouldBe pipeline(DecoderMode.HW, ExtractionReader.STANDARD)

            coordinator.currentVideoMode shouldBe DecoderMode.HW
        }

        listOf(
            "a video exceeding the declared capabilities" to Tracks(listOf(video(C.FORMAT_EXCEEDS_CAPABILITIES), audio)),
            "a playable video among unplayable ones" to
                Tracks(listOf(video(C.FORMAT_UNSUPPORTED_SUBTYPE), video(C.FORMAT_HANDLED), audio)),
            "a Media without video" to Tracks(listOf(audio)),
            "a Media without video, even with unplayable audio" to
                Tracks(listOf(group(MimeTypes.AUDIO_DTS, C.FORMAT_UNSUPPORTED_SUBTYPE))),
            "no Tracks yet" to Tracks.EMPTY,
        ).forEach { (description, tracks) ->
            test("$description is not a failure") {
                report(tracks).shouldBeNull()

                coordinator.currentVideoMode shouldBe DecoderMode.HW
            }
        }

        test("restarts from the beginning below 5000ms only") {
            coordinator.onTracksChanged(unsupportedVideo.hasUnplayableVideo(), positionMs = 4_999L, capabilities = progressive)
                ?.restartFromStart shouldBe true

            coordinator.onViewerOrderChange(orderWithTop(DecoderMode.HW), progressive)

            coordinator.onTracksChanged(unsupportedVideo.hasUnplayableVideo(), positionMs = 5_000L, capabilities = progressive)
                ?.restartFromStart shouldBe false
        }

        test("counts once per attempt, however often it is reported") {
            coordinator.onMediaChanged(orderWithTop(DecoderMode.HW), progressive)

            report(unsupportedVideo) shouldBe pipeline(DecoderMode.HW_PLUS, ExtractionReader.FFMPEG)
            report(unsupportedVideo).shouldBeNull()
            report(unsupportedVideo).shouldBeNull()

            coordinator.currentVideoMode shouldBe DecoderMode.HW_PLUS
        }

        test("is judged again once the next attempt has reported no Tracks") {
            coordinator.onMediaChanged(orderWithTop(DecoderMode.HW), progressive)
            report(unsupportedVideo)

            report(Tracks.EMPTY).shouldBeNull()

            report(unsupportedVideo) shouldBe pipeline(DecoderMode.SW, ExtractionReader.FFMPEG)
        }

        test("stays on the last attempt once every mode has failed this way") {
            coordinator.onMediaChanged(orderWithTop(DecoderMode.HW), progressive)
            val attempts = List(5) {
                report(Tracks.EMPTY)
                report(unsupportedVideo)
            }

            attempts shouldBe listOf(
                pipeline(DecoderMode.HW_PLUS, ExtractionReader.FFMPEG),
                pipeline(DecoderMode.SW, ExtractionReader.FFMPEG),
                null,
                null,
                null,
            )
            coordinator.currentVideoMode shouldBe DecoderMode.SW
        }

        test("is judged again after a viewer switch") {
            coordinator.onMediaChanged(orderWithTop(DecoderMode.HW), progressive)
            report(unsupportedVideo)

            coordinator.onViewerOrderChange(orderWithTop(DecoderMode.HW), progressive)

            report(unsupportedVideo) shouldBe pipeline(DecoderMode.HW_PLUS, ExtractionReader.FFMPEG)
        }

        test("is judged again for the next Media") {
            coordinator.onMediaChanged(orderWithTop(DecoderMode.HW), progressive)
            report(unsupportedVideo)

            coordinator.onMediaChanged(orderWithTop(DecoderMode.HW), progressive)

            report(unsupportedVideo) shouldBe pipeline(DecoderMode.HW_PLUS, ExtractionReader.FFMPEG)
        }
    }

    context("an error after the video could not be played") {

        val hw = pipeline(DecoderMode.HW, ExtractionReader.STANDARD)

        /** SW on an MP4: SW then HW cannot play the video, which leaves HW+. */
        fun reachHwPlus() {
            coordinator.onMediaChanged(orderWithTop(DecoderMode.SW), mp4)
            report(unsupportedVideo, mp4) shouldBe hw
            report(Tracks.EMPTY, mp4)
            report(unsupportedVideo, mp4) shouldBe pipeline(DecoderMode.HW_PLUS, ExtractionReader.FFMPEG)
            report(Tracks.EMPTY, mp4)
        }

        test("goes back to the last attempt that played the audio, and stays there") {
            reachHwPlus()

            failVideo(PlaybackFailureKind.PRIMARY_PARSER, mp4) shouldBe hw
            coordinator.currentVideoMode shouldBe DecoderMode.HW
            coordinator.currentVideoReader shouldBe ExtractionReader.STANDARD

            report(Tracks.EMPTY, mp4)
            report(unsupportedVideo, mp4).shouldBeNull()
        }

        test("gives up when that attempt raises an error too") {
            reachHwPlus()
            failVideo(PlaybackFailureKind.PRIMARY_PARSER, mp4)

            failVideo(PlaybackFailureKind.PRIMARY_PARSER, mp4).shouldBeNull()
        }

        test("gives up when the last attempt itself raises it") {
            coordinator.onMediaChanged(orderWithTop(DecoderMode.HW), adaptive)
            report(unsupportedVideo, adaptive)
            report(Tracks.EMPTY, adaptive)
            report(unsupportedVideo, adaptive).shouldBeNull()

            failVideo(PlaybackFailureKind.VIDEO_DECODER, adaptive).shouldBeNull()
        }

        test("forgets the attempts made before a viewer switch") {
            reachHwPlus()

            coordinator.onViewerOrderChange(orderWithTop(DecoderMode.SW), mp4) shouldBe
                pipeline(DecoderMode.SW, ExtractionReader.STANDARD)

            failVideo(PlaybackFailureKind.VIDEO_DECODER, mp4) shouldBe hw
            failVideo(PlaybackFailureKind.VIDEO_DECODER, mp4) shouldBe pipeline(DecoderMode.HW_PLUS, ExtractionReader.FFMPEG)
            failVideo(PlaybackFailureKind.VIDEO_DECODER, mp4).shouldBeNull()
        }

        test("leaves the audio fallback available") {
            coordinator.onMediaChanged(orderWithTop(DecoderMode.HW), adaptive)
            report(unsupportedVideo, adaptive)
            report(Tracks.EMPTY, adaptive)
            report(unsupportedVideo, adaptive)

            coordinator.onFailure(PlaybackFailureKind.AUDIO_DECODER, positionMs = 10_000L, capabilities = adaptive) shouldBe
                RecoveryAction.RetryAudio(mode = AudioPlaybackMode.SW, restartFromStart = false)
        }
    }
})
