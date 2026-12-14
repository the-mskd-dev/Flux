package com.mskd.flux.features.artwork.ui.composables

import androidx.compose.ui.unit.dp
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class BlurredArtworkPosterHeightTest : FunSpec({

    context("phone portrait (4:5)") {

        test("small phone with movie buttons") {
            blurredArtworkPosterHeight(
                containerWidth = 393.dp,
                containerHeight = 491.dp,
                topPadding = 40.dp,
                bottomPadding = 136.dp,
                horizontalPadding = 48.dp,
            ) shouldBe 315.dp
        }

        test("small phone with movie watching buttons") {
            blurredArtworkPosterHeight(
                containerWidth = 393.dp,
                containerHeight = 491.dp,
                topPadding = 40.dp,
                bottomPadding = 160.dp,
                horizontalPadding = 48.dp,
            ) shouldBe 291.dp
        }

        test("small phone without buttons (show)") {
            blurredArtworkPosterHeight(
                containerWidth = 393.dp,
                containerHeight = 491.dp,
                topPadding = 40.dp,
                bottomPadding = 24.dp,
                horizontalPadding = 48.dp,
            ) shouldBe (491.dp * 0.65f)
        }

        test("large phone with movie buttons is capped at 340.dp") {
            blurredArtworkPosterHeight(
                containerWidth = 448.dp,
                containerHeight = 560.dp,
                topPadding = 40.dp,
                bottomPadding = 136.dp,
                horizontalPadding = 48.dp,
            ) shouldBe 340.dp
        }

        test("large phone without buttons is capped at 340.dp") {
            blurredArtworkPosterHeight(
                containerWidth = 448.dp,
                containerHeight = 560.dp,
                topPadding = 40.dp,
                bottomPadding = 24.dp,
                horizontalPadding = 48.dp,
            ) shouldBe 340.dp
        }

    }

    context("phone landscape (21:9)") {

        test("small phone landscape with movie buttons") {
            blurredArtworkPosterHeight(
                containerWidth = 720.dp,
                containerHeight = 309.dp,
                topPadding = 24.dp,
                bottomPadding = 136.dp,
                horizontalPadding = 48.dp,
            ) shouldBe 149.dp
        }

        test("small phone landscape without buttons (show)") {
            blurredArtworkPosterHeight(
                containerWidth = 720.dp,
                containerHeight = 309.dp,
                topPadding = 24.dp,
                bottomPadding = 24.dp,
                horizontalPadding = 48.dp,
            ) shouldBe (309.dp * 0.65f)
        }

        test("large phone landscape with movie buttons") {
            blurredArtworkPosterHeight(
                containerWidth = 998.dp,
                containerHeight = 428.dp,
                topPadding = 24.dp,
                bottomPadding = 136.dp,
                horizontalPadding = 48.dp,
            ) shouldBe 268.dp
        }

        test("large phone landscape without buttons (show)") {
            blurredArtworkPosterHeight(
                containerWidth = 998.dp,
                containerHeight = 428.dp,
                topPadding = 24.dp,
                bottomPadding = 24.dp,
                horizontalPadding = 48.dp,
            ) shouldBe (428.dp * 0.65f)
        }

    }

    context("foldable (16:9)") {

        test("foldable portrait with movie buttons") {
            blurredArtworkPosterHeight(
                containerWidth = 691.dp,
                containerHeight = 389.dp,
                topPadding = 40.dp,
                bottomPadding = 136.dp,
                horizontalPadding = 48.dp,
            ) shouldBe 213.dp
        }

        test("foldable portrait without buttons (show)") {
            blurredArtworkPosterHeight(
                containerWidth = 691.dp,
                containerHeight = 389.dp,
                topPadding = 40.dp,
                bottomPadding = 24.dp,
                horizontalPadding = 48.dp,
            ) shouldBe (389.dp * 0.65f)
        }

        test("unfolded foldable with movie buttons") {
            blurredArtworkPosterHeight(
                containerWidth = 852.dp,
                containerHeight = 479.dp,
                topPadding = 40.dp,
                bottomPadding = 136.dp,
                horizontalPadding = 48.dp,
            ) shouldBe 303.dp
        }

        test("unfolded foldable without buttons (show)") {
            blurredArtworkPosterHeight(
                containerWidth = 852.dp,
                containerHeight = 479.dp,
                topPadding = 40.dp,
                bottomPadding = 24.dp,
                horizontalPadding = 48.dp,
            ) shouldBe (479.dp * 0.65f)
        }

    }

    context("tablet and desktop") {

        test("tablet portrait with movie buttons") {
            blurredArtworkPosterHeight(
                containerWidth = 800.dp,
                containerHeight = 450.dp,
                topPadding = 40.dp,
                bottomPadding = 136.dp,
                horizontalPadding = 48.dp,
            ) shouldBe 274.dp
        }

        test("tablet portrait without buttons (show)") {
            blurredArtworkPosterHeight(
                containerWidth = 800.dp,
                containerHeight = 450.dp,
                topPadding = 40.dp,
                bottomPadding = 24.dp,
                horizontalPadding = 48.dp,
            ) shouldBe (450.dp * 0.65f)
        }

        test("tablet landscape with movie buttons is capped at 340.dp") {
            blurredArtworkPosterHeight(
                containerWidth = 1280.dp,
                containerHeight = 549.dp,
                topPadding = 40.dp,
                bottomPadding = 136.dp,
                horizontalPadding = 48.dp,
            ) shouldBe 340.dp
        }

        test("wide desktop DeX without buttons is capped at 340.dp") {
            blurredArtworkPosterHeight(
                containerWidth = 1600.dp,
                containerHeight = 686.dp,
                topPadding = 40.dp,
                bottomPadding = 24.dp,
                horizontalPadding = 48.dp,
            ) shouldBe 340.dp
        }

    }

    context("edge cases") {

        test("narrow window width constrains poster height") {
            blurredArtworkPosterHeight(
                containerWidth = 300.dp,
                containerHeight = 600.dp,
                topPadding = 24.dp,
                bottomPadding = 24.dp,
                horizontalPadding = 48.dp,
            ) shouldBe 247.5.dp
        }

        test("degenerate container where padding exceeds height returns 0.dp") {
            blurredArtworkPosterHeight(
                containerWidth = 300.dp,
                containerHeight = 120.dp,
                topPadding = 40.dp,
                bottomPadding = 136.dp,
                horizontalPadding = 48.dp,
            ) shouldBe 0.dp
        }

    }

})
