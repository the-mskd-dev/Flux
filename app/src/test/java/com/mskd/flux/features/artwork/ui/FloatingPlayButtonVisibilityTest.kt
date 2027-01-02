package com.mskd.flux.features.artwork.ui

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class FloatingPlayButtonVisibilityTest : FunSpec({

    val topBarBottom = 180f

    context("at the top of the list (firstVisibleItemIndex == 0)") {

        test("stays hidden before initial layout measurement") {
            shouldShowFloatingPlayButton(
                firstVisibleItemIndex = 0,
                headerPlayButtonTopPx = null,
                topBarBottomPx = topBarBottom,
            ) shouldBe false
        }

        test("stays hidden when header play button is below the top app bar") {
            shouldShowFloatingPlayButton(
                firstVisibleItemIndex = 0,
                headerPlayButtonTopPx = 420f,
                topBarBottomPx = topBarBottom,
            ) shouldBe false
        }

        test("becomes visible as soon as header play button top reaches the top app bar bottom") {
            shouldShowFloatingPlayButton(
                firstVisibleItemIndex = 0,
                headerPlayButtonTopPx = 180f,
                topBarBottomPx = topBarBottom,
            ) shouldBe true
        }

        test("stays visible when header play button top is above the top app bar (including negative)") {
            listOf(120f, 0f, -45f).forEach { topPx ->
                shouldShowFloatingPlayButton(
                    firstVisibleItemIndex = 0,
                    headerPlayButtonTopPx = topPx,
                    topBarBottomPx = topBarBottom,
                ) shouldBe true
            }
        }

    }

    context("scrolled past the header item (firstVisibleItemIndex > 0)") {

        test("stays visible even when header bounds are null or stale positive") {
            shouldShowFloatingPlayButton(
                firstVisibleItemIndex = 1,
                headerPlayButtonTopPx = null,
                topBarBottomPx = topBarBottom,
            ) shouldBe true

            shouldShowFloatingPlayButton(
                firstVisibleItemIndex = 3,
                headerPlayButtonTopPx = 420f,
                topBarBottomPx = topBarBottom,
            ) shouldBe true
        }

    }

    context("scrolling back up or resizing") {

        test("hides again when header returns to composition with top below top app bar") {
            shouldShowFloatingPlayButton(
                firstVisibleItemIndex = 0,
                headerPlayButtonTopPx = 260f,
                topBarBottomPx = topBarBottom,
            ) shouldBe false
        }

    }

})
