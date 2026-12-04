package com.mskd.flux.features.player.domain.model

import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

class SubtitleStyleTest : FunSpec({

    context("defaults and derived properties") {

        test("default instance uses default size and background opacity") {
            val style = SubtitleStyle()

            style.sizePercent shouldBe SubtitleStyle.DEFAULT_SIZE_PERCENT
            style.backgroundOpacityPercent shouldBe SubtitleStyle.DEFAULT_BACKGROUND_OPACITY_PERCENT
            style.isDefault shouldBe true
            style.sizeScale shouldBe (1f plusOrMinus 0.0001f)
            style.backgroundAlpha shouldBe (0.5f plusOrMinus 0.0001f)
            style.shadowAlpha shouldBe (0.425f plusOrMinus 0.0001f)
        }

        test("isDefault is false when size or background opacity differs from default") {
            SubtitleStyle(sizePercent = 120).isDefault shouldBe false
            SubtitleStyle(backgroundOpacityPercent = 0).isDefault shouldBe false
            SubtitleStyle(sizePercent = 150, backgroundOpacityPercent = 80).isDefault shouldBe false
        }

        test("formatSummary formats size and background opacity percentages") {
            SubtitleStyle().formatSummary() shouldBe "100% · 50%"
            SubtitleStyle(sizePercent = 150, backgroundOpacityPercent = 0).formatSummary() shouldBe "150% · 0%"
            SubtitleStyle(sizePercent = 50, backgroundOpacityPercent = 100).formatSummary() shouldBe "50% · 100%"
        }

    }

    context("shadowAlpha") {

        withData(
            nameFn = { (opacity, _) -> "opacity $opacity%" },
            0 to SubtitleStyle.MAX_SHADOW_ALPHA,
            20 to 0.68f,
            50 to 0.425f,
            80 to 0.17f,
            100 to 0f,
            -20 to SubtitleStyle.MAX_SHADOW_ALPHA,
            150 to 0f,
        ) { (opacity, expectedShadowAlpha) ->
            SubtitleStyle(backgroundOpacityPercent = opacity).shadowAlpha shouldBe
                (expectedShadowAlpha plusOrMinus 0.0001f)
        }

    }

    context("clampSizePercent") {

        withData(
            nameFn = { (input, expected) -> "$input -> $expected" },
            Int.MIN_VALUE to 50,
            -10 to 50,
            0 to 50,
            49 to 50,
            50 to 50,
            54 to 50,
            55 to 60,
            100 to 100,
            104 to 100,
            105 to 110,
            195 to 200,
            200 to 200,
            201 to 200,
            500 to 200,
            Int.MAX_VALUE to 200,
        ) { (input, expected) ->
            SubtitleStyle.clampSizePercent(input) shouldBe expected
        }

    }

    context("clampBackgroundOpacityPercent") {

        withData(
            nameFn = { (input, expected) -> "$input -> $expected" },
            Int.MIN_VALUE to 0,
            -50 to 0,
            0 to 0,
            4 to 0,
            5 to 10,
            50 to 50,
            54 to 50,
            55 to 60,
            95 to 100,
            100 to 100,
            101 to 100,
            250 to 100,
            Int.MAX_VALUE to 100,
        ) { (input, expected) ->
            SubtitleStyle.clampBackgroundOpacityPercent(input) shouldBe expected
        }

    }

    context("resolveFontSizeDp") {

        data class FontSizeCase(
            val label: String,
            val frameHeightDp: Float,
            val sizePercent: Int = SubtitleStyle.DEFAULT_SIZE_PERCENT,
            val minBaseFontSizeDp: Float = SubtitleStyle.DEFAULT_MIN_BASE_FONT_SIZE_DP,
            val expectedDp: Float,
        )

        withData(
            nameFn = { it.label },
            FontSizeCase(
                label = "phone portrait 16:9 frame (220dp) at 100%",
                frameHeightDp = 220f,
                expectedDp = 11f,
            ),
            FontSizeCase(
                label = "phone landscape (360dp) at 100%",
                frameHeightDp = 360f,
                expectedDp = 18f,
            ),
            FontSizeCase(
                label = "phone landscape (360dp) at 150%",
                frameHeightDp = 360f,
                sizePercent = 150,
                expectedDp = 27f,
            ),
            FontSizeCase(
                label = "foldable unfolded (600dp) at 100%",
                frameHeightDp = 600f,
                expectedDp = 30f,
            ),
            FontSizeCase(
                label = "tablet (800dp) at 100%",
                frameHeightDp = 800f,
                expectedDp = 40f,
            ),
            FontSizeCase(
                label = "tablet (800dp) at 200%",
                frameHeightDp = 800f,
                sizePercent = 200,
                expectedDp = 80f,
            ),
            FontSizeCase(
                label = "ultra-wide short frame (140dp) enforces default min base 10dp",
                frameHeightDp = 140f,
                expectedDp = 10f,
            ),
            FontSizeCase(
                label = "ultra-wide short frame (140dp) at 50% scales from min base 10dp",
                frameHeightDp = 140f,
                sizePercent = 50,
                expectedDp = 5f,
            ),
            FontSizeCase(
                label = "16:9 preview box (160dp) without min base scales proportionally",
                frameHeightDp = 160f,
                minBaseFontSizeDp = 0f,
                expectedDp = 8f,
            ),
            FontSizeCase(
                label = "16:9 preview box (160dp) at 200% without min base",
                frameHeightDp = 160f,
                sizePercent = 200,
                minBaseFontSizeDp = 0f,
                expectedDp = 16f,
            ),
            FontSizeCase(
                label = "zero frame height falls back to minBaseFontSizeDp scaled by sizePercent",
                frameHeightDp = 0f,
                sizePercent = 150,
                expectedDp = 15f,
            ),
            FontSizeCase(
                label = "negative frame height falls back to minBaseFontSizeDp",
                frameHeightDp = -100f,
                sizePercent = 50,
                expectedDp = 5f,
            ),
            FontSizeCase(
                label = "zero frame height with zero minBase clamps to 1dp floor",
                frameHeightDp = 0f,
                sizePercent = 100,
                minBaseFontSizeDp = 0f,
                expectedDp = 1f,
            ),
            FontSizeCase(
                label = "tiny preview frame clamps to 1dp floor",
                frameHeightDp = 10f,
                sizePercent = 50,
                minBaseFontSizeDp = 0f,
                expectedDp = 1f,
            ),
        ) { case ->
            SubtitleStyle.resolveFontSizeDp(
                frameHeightDp = case.frameHeightDp,
                sizePercent = case.sizePercent,
                minBaseFontSizeDp = case.minBaseFontSizeDp,
            ) shouldBe (case.expectedDp plusOrMinus 0.0001f)
        }

    }

})
