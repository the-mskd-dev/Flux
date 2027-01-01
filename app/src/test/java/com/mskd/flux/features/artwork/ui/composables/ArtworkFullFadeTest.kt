package com.mskd.flux.features.artwork.ui.composables

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.floats.shouldBeWithinPercentageOf
import io.kotest.matchers.shouldBe

class ArtworkFullFadeTest : FunSpec({

    context("portrait layout") {

        test("selects a vertical bottom fade regardless of layout direction") {
            val ltrSpec = fullArtworkFadeSpec(isTwoPane = false, isRtl = false)
            val rtlSpec = fullArtworkFadeSpec(isTwoPane = false, isRtl = true)

            ltrSpec.orientation shouldBe ArtworkFadeOrientation.VERTICAL
            rtlSpec.orientation shouldBe ArtworkFadeOrientation.VERTICAL
            rtlSpec shouldBe ltrSpec
        }

        test("keeps the upper 75% transparent and eases in gently to full background opacity") {
            val spec = fullArtworkFadeSpec(isTwoPane = false)

            spec.stops.first() shouldBe (0.75f to 0f)
            spec.stops.last() shouldBe (1f to 1f)
            spec.stops shouldBe listOf(
                0.75f to 0f,
                0.83f to 0.12f,
                0.90f to 0.38f,
                0.95f to 0.72f,
                1f to 1f,
            )

            spec.stops.zipWithNext().forEach { (prev, next) ->
                (next.first > prev.first) shouldBe true
                (next.second > prev.second) shouldBe true
            }
        }

    }

    context("two-pane layout (LTR)") {

        test("selects a horizontal trailing-edge fade with no bottom fade") {
            val spec = fullArtworkFadeSpec(isTwoPane = true, isRtl = false)

            spec.orientation shouldBe ArtworkFadeOrientation.HORIZONTAL
            spec.stops.first() shouldBe (0.80f to 0f)
            spec.stops.last() shouldBe (1f to 1f)
            spec.stops shouldBe listOf(
                0.80f to 0f,
                0.88f to 0.25f,
                0.95f to 0.7f,
                1f to 1f,
            )
        }

    }

    context("two-pane layout (RTL)") {

        test("selects a horizontal leading-edge fade mirroring LTR with no bottom fade") {
            val ltrSpec = fullArtworkFadeSpec(isTwoPane = true, isRtl = false)
            val rtlSpec = fullArtworkFadeSpec(isTwoPane = true, isRtl = true)

            rtlSpec.orientation shouldBe ArtworkFadeOrientation.HORIZONTAL
            rtlSpec.stops.first() shouldBe (0f to 1f)
            rtlSpec.stops.last() shouldBe (0.20f to 0f)
            rtlSpec.stops shouldBe listOf(
                0f to 1f,
                0.05f to 0.7f,
                0.12f to 0.25f,
                0.20f to 0f,
            )

            rtlSpec.stops.size shouldBe ltrSpec.stops.size
            rtlSpec.stops.zip(ltrSpec.stops.asReversed()).forEach { (rtl, ltr) ->
                val expectedStop = 1f - ltr.first
                if (expectedStop == 0f) {
                    rtl.first shouldBe 0f
                } else {
                    rtl.first.shouldBeWithinPercentageOf(expectedStop, 0.01)
                }
                rtl.second shouldBe ltr.second
            }
        }

    }

})
