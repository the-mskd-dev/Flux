package com.mskd.flux.features.player.presentation

import androidx.compose.ui.unit.IntSize
import androidx.media3.common.VideoSize
import com.mskd.flux.features.player.domain.model.ScreenFormat
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe

class PlayerScaleEffectsTest : FunSpec({

    val landscapePhone = IntSize(width = 2400, height = 1080)
    val portraitPhone = IntSize(width = 1080, height = 2400)

    test("ScreenFormat cycles FIT -> CROP -> STRETCH -> FIT") {
        ScreenFormat.FIT.next() shouldBe ScreenFormat.CROP
        ScreenFormat.CROP.next() shouldBe ScreenFormat.STRETCH
        ScreenFormat.STRETCH.next() shouldBe ScreenFormat.FIT
    }

    test("ScreenFormat.fromName resolves valid names and falls back to FIT") {
        ScreenFormat.fromName("FIT") shouldBe ScreenFormat.FIT
        ScreenFormat.fromName("CROP") shouldBe ScreenFormat.CROP
        ScreenFormat.fromName("STRETCH") shouldBe ScreenFormat.STRETCH
        ScreenFormat.fromName(null) shouldBe ScreenFormat.FIT
        ScreenFormat.fromName("UNKNOWN") shouldBe ScreenFormat.FIT
    }

    test("unknown video size has no display ratio and returns identity scale for all formats") {
        VideoSize.UNKNOWN.displayAspectRatio.shouldBeNull()
        ScreenFormat.entries.forEach { format ->
            calculatePlayerScale(
                videoSize = VideoSize.UNKNOWN,
                containerSize = landscapePhone,
                screenFormat = format,
            ) shouldBe VideoScale.Identity
        }
    }

    test("square pixels keep the coded ratio") {
        VideoSize(1440, 1080).displayAspectRatio shouldBe (4f / 3f plusOrMinus 0.0001f)
    }

    test("anamorphic pixels widen the display ratio") {
        // NTSC DVD widescreen: 720x480 coded, displayed 16:9
        VideoSize(720, 480, 32f / 27f).displayAspectRatio shouldBe (16f / 9f plusOrMinus 0.0001f)
    }

    test("FIT returns identity scale in both landscape and portrait") {
        calculatePlayerScale(
            videoSize = VideoSize(1920, 1080),
            containerSize = landscapePhone,
            screenFormat = ScreenFormat.FIT,
        ) shouldBe VideoScale.Identity

        calculatePlayerScale(
            videoSize = VideoSize(1920, 1080),
            containerSize = portraitPhone,
            screenFormat = ScreenFormat.FIT,
        ) shouldBe VideoScale.Identity
    }

    test("CROP scales uniformly to fill a landscape container") {
        val expectedFill = (2400f / 1080f) / (4f / 3f)
        val scale = calculatePlayerScale(
            videoSize = VideoSize(1440, 1080),
            containerSize = landscapePhone,
            screenFormat = ScreenFormat.CROP,
        )

        scale.scaleX shouldBe (expectedFill plusOrMinus 0.0001f)
        scale.scaleY shouldBe (expectedFill plusOrMinus 0.0001f)
    }

    test("CROP uses anamorphic display ratio rather than coded size") {
        val expectedFill = (2400f / 1080f) / (16f / 9f)
        val scale = calculatePlayerScale(
            videoSize = VideoSize(720, 480, 32f / 27f),
            containerSize = landscapePhone,
            screenFormat = ScreenFormat.CROP,
        )

        scale.scaleX shouldBe (expectedFill plusOrMinus 0.0001f)
        scale.scaleY shouldBe (expectedFill plusOrMinus 0.0001f)
    }

    test("CROP scales uniformly to fill a portrait container") {
        val expectedFill = (16f / 9f) / (1080f / 2400f)
        val scale = calculatePlayerScale(
            videoSize = VideoSize(1920, 1080),
            containerSize = portraitPhone,
            screenFormat = ScreenFormat.CROP,
        )

        scale.scaleX shouldBe (expectedFill plusOrMinus 0.0001f)
        scale.scaleY shouldBe (expectedFill plusOrMinus 0.0001f)
    }

    test("STRETCH widens only X when pillarboxed") {
        val expectedX = (2400f / 1080f) / (4f / 3f)
        val scale = calculatePlayerScale(
            videoSize = VideoSize(1440, 1080),
            containerSize = landscapePhone,
            screenFormat = ScreenFormat.STRETCH,
        )

        scale.scaleX shouldBe (expectedX plusOrMinus 0.0001f)
        scale.scaleY shouldBe 1f
    }

    test("STRETCH stretches only Y when letterboxed in landscape or portrait") {
        val landscape16by9 = IntSize(width = 1920, height = 1080)
        val expectedLandscapeY = (21f / 9f) / (16f / 9f)
        val landscapeScale = calculatePlayerScale(
            videoSize = VideoSize(2520, 1080),
            containerSize = landscape16by9,
            screenFormat = ScreenFormat.STRETCH,
        )
        landscapeScale.scaleX shouldBe 1f
        landscapeScale.scaleY shouldBe (expectedLandscapeY plusOrMinus 0.0001f)

        val expectedPortraitY = (16f / 9f) / (1080f / 2400f)
        val portraitScale = calculatePlayerScale(
            videoSize = VideoSize(1920, 1080),
            containerSize = portraitPhone,
            screenFormat = ScreenFormat.STRETCH,
        )
        portraitScale.scaleX shouldBe 1f
        portraitScale.scaleY shouldBe (expectedPortraitY plusOrMinus 0.0001f)
    }

    test("Picture-in-Picture forces identity scale regardless of ScreenFormat") {
        ScreenFormat.entries.forEach { format ->
            calculatePlayerScale(
                videoSize = VideoSize(1440, 1080),
                containerSize = landscapePhone,
                screenFormat = format,
                isInPip = true,
            ) shouldBe VideoScale.Identity
        }
    }
})
