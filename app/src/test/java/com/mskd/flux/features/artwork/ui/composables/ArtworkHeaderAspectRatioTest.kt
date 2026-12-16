package com.mskd.flux.features.artwork.ui.composables

import androidx.compose.ui.unit.dp
import com.mskd.flux.ui.Design
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class ArtworkHeaderAspectRatioTest : FunSpec({

    context("portrait ratio (4:5)") {

        test("small phone in portrait") {
            artworkHeaderAspectRatio(widthDp = 393.dp, heightDp = 851.dp) shouldBe Design.Ratio.portrait
        }

        test("large phone in portrait") {
            artworkHeaderAspectRatio(widthDp = 448.dp, heightDp = 998.dp) shouldBe Design.Ratio.portrait
        }

        test("narrow tall desktop window") {
            artworkHeaderAspectRatio(widthDp = 420.dp, heightDp = 800.dp) shouldBe Design.Ratio.portrait
        }

    }

    context("landscape ratio (16:9)") {

        test("unfolded foldable in portrait") {
            artworkHeaderAspectRatio(widthDp = 691.dp, heightDp = 840.dp) shouldBe Design.Ratio.landscape
        }

        test("unfolded foldable near square") {
            artworkHeaderAspectRatio(widthDp = 852.dp, heightDp = 825.dp) shouldBe Design.Ratio.landscape
        }

        test("tablet in portrait") {
            artworkHeaderAspectRatio(widthDp = 800.dp, heightDp = 1280.dp) shouldBe Design.Ratio.landscape
        }

        test("phone vertical split-screen window") {
            artworkHeaderAspectRatio(widthDp = 448.dp, heightDp = 490.dp) shouldBe Design.Ratio.landscape
        }

        test("small square resized window") {
            artworkHeaderAspectRatio(widthDp = 500.dp, heightDp = 450.dp) shouldBe Design.Ratio.landscape
        }

        test("large square desktop window") {
            artworkHeaderAspectRatio(widthDp = 900.dp, heightDp = 900.dp) shouldBe Design.Ratio.landscape
        }

    }

    context("ultrawide ratio (21:9)") {

        test("small phone in landscape") {
            artworkHeaderAspectRatio(widthDp = 720.dp, heightDp = 360.dp) shouldBe Design.Ratio.ultrawide
        }

        test("large phone in landscape") {
            artworkHeaderAspectRatio(widthDp = 998.dp, heightDp = 448.dp) shouldBe Design.Ratio.ultrawide
        }

        test("tablet in landscape") {
            artworkHeaderAspectRatio(widthDp = 1280.dp, heightDp = 800.dp) shouldBe Design.Ratio.ultrawide
        }

        test("medium landscape DeX window") {
            artworkHeaderAspectRatio(widthDp = 1000.dp, heightDp = 700.dp) shouldBe Design.Ratio.ultrawide
        }

        test("wide desktop DeX window") {
            artworkHeaderAspectRatio(widthDp = 1600.dp, heightDp = 900.dp) shouldBe Design.Ratio.ultrawide
        }

    }

})
