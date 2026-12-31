package com.mskd.flux.ui

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class HorizontalFadingEdgeTest : FunSpec({

    context("empty, fitting, and invalid lists") {

        test("returns inactive edges for an empty list") {
            val edges = computeHorizontalFadeEdges(
                firstVisibleItemIndex = 0,
                firstVisibleItemScrollOffset = 0,
                lastVisibleItemIndex = null,
                lastVisibleItemEndOffset = null,
                totalItemsCount = 0,
                viewportEndOffset = 1000,
                afterContentPadding = 16,
                fadeWidthPx = 64f,
            )

            edges shouldBe HorizontalFadeEdges(leftFraction = 0f, rightFraction = 0f)
            edges.isActive shouldBe false
        }

        test("returns inactive edges when all items fit within the viewport") {
            val edges = computeHorizontalFadeEdges(
                firstVisibleItemIndex = 0,
                firstVisibleItemScrollOffset = 0,
                lastVisibleItemIndex = 1,
                lastVisibleItemEndOffset = 700,
                totalItemsCount = 2,
                viewportEndOffset = 1000,
                afterContentPadding = 16,
                fadeWidthPx = 64f,
            )

            edges shouldBe HorizontalFadeEdges(leftFraction = 0f, rightFraction = 0f)
            edges.isActive shouldBe false
        }

        test("returns inactive edges when fadeWidthPx is zero or negative") {
            val zeroWidth = computeHorizontalFadeEdges(
                firstVisibleItemIndex = 1,
                firstVisibleItemScrollOffset = 20,
                lastVisibleItemIndex = 3,
                lastVisibleItemEndOffset = 1200,
                totalItemsCount = 8,
                viewportEndOffset = 1000,
                afterContentPadding = 16,
                fadeWidthPx = 0f,
            )
            val negativeWidth = computeHorizontalFadeEdges(
                firstVisibleItemIndex = 1,
                firstVisibleItemScrollOffset = 20,
                lastVisibleItemIndex = 3,
                lastVisibleItemEndOffset = 1200,
                totalItemsCount = 8,
                viewportEndOffset = 1000,
                afterContentPadding = 16,
                fadeWidthPx = -10f,
            )

            zeroWidth shouldBe HorizontalFadeEdges(leftFraction = 0f, rightFraction = 0f)
            negativeWidth shouldBe HorizontalFadeEdges(leftFraction = 0f, rightFraction = 0f)
        }

    }

    context("LTR scroll progression") {

        test("keeps leading edge inactive and trailing edge full when scrolled to start with overflow") {
            val edges = computeHorizontalFadeEdges(
                firstVisibleItemIndex = 0,
                firstVisibleItemScrollOffset = 0,
                lastVisibleItemIndex = 3,
                lastVisibleItemEndOffset = 1100,
                totalItemsCount = 8,
                viewportEndOffset = 1000,
                afterContentPadding = 16,
                fadeWidthPx = 64f,
            )

            edges shouldBe HorizontalFadeEdges(leftFraction = 0f, rightFraction = 1f)
            edges.isActive shouldBe true
        }

        test("scales leading edge linearly 1:1 with scroll offset over fadeWidthPx") {
            val quarter = computeHorizontalFadeEdges(
                firstVisibleItemIndex = 0,
                firstVisibleItemScrollOffset = 16,
                lastVisibleItemIndex = 4,
                lastVisibleItemEndOffset = 1100,
                totalItemsCount = 8,
                viewportEndOffset = 1000,
                afterContentPadding = 16,
                fadeWidthPx = 64f,
            )
            val half = computeHorizontalFadeEdges(
                firstVisibleItemIndex = 0,
                firstVisibleItemScrollOffset = 32,
                lastVisibleItemIndex = 4,
                lastVisibleItemEndOffset = 1100,
                totalItemsCount = 8,
                viewportEndOffset = 1000,
                afterContentPadding = 16,
                fadeWidthPx = 64f,
            )
            val saturated = computeHorizontalFadeEdges(
                firstVisibleItemIndex = 0,
                firstVisibleItemScrollOffset = 96,
                lastVisibleItemIndex = 4,
                lastVisibleItemEndOffset = 1100,
                totalItemsCount = 8,
                viewportEndOffset = 1000,
                afterContentPadding = 16,
                fadeWidthPx = 64f,
            )

            quarter shouldBe HorizontalFadeEdges(leftFraction = 0.25f, rightFraction = 1f)
            half shouldBe HorizontalFadeEdges(leftFraction = 0.5f, rightFraction = 1f)
            saturated shouldBe HorizontalFadeEdges(leftFraction = 1f, rightFraction = 1f)
        }

        test("saturates leading edge at 1f when scrolled past the first item") {
            val edges = computeHorizontalFadeEdges(
                firstVisibleItemIndex = 2,
                firstVisibleItemScrollOffset = 0,
                lastVisibleItemIndex = 5,
                lastVisibleItemEndOffset = 1100,
                totalItemsCount = 8,
                viewportEndOffset = 1000,
                afterContentPadding = 16,
                fadeWidthPx = 64f,
            )

            edges shouldBe HorizontalFadeEdges(leftFraction = 1f, rightFraction = 1f)
        }

        test("ramps trailing edge down linearly to 0f when approaching and reaching the end") {
            val approachingEnd = computeHorizontalFadeEdges(
                firstVisibleItemIndex = 3,
                firstVisibleItemScrollOffset = 12,
                lastVisibleItemIndex = 7,
                lastVisibleItemEndOffset = 1000,
                totalItemsCount = 8,
                viewportEndOffset = 1000,
                afterContentPadding = 16,
                fadeWidthPx = 64f,
            )
            val atEnd = computeHorizontalFadeEdges(
                firstVisibleItemIndex = 3,
                firstVisibleItemScrollOffset = 28,
                lastVisibleItemIndex = 7,
                lastVisibleItemEndOffset = 984,
                totalItemsCount = 8,
                viewportEndOffset = 1000,
                afterContentPadding = 16,
                fadeWidthPx = 64f,
            )

            approachingEnd shouldBe HorizontalFadeEdges(leftFraction = 1f, rightFraction = 0.25f)
            atEnd shouldBe HorizontalFadeEdges(leftFraction = 1f, rightFraction = 0f)
        }

    }

    context("RTL mirroring") {

        test("swaps leading and trailing fractions across physical left and right edges") {
            val atStartRtl = computeHorizontalFadeEdges(
                firstVisibleItemIndex = 0,
                firstVisibleItemScrollOffset = 0,
                lastVisibleItemIndex = 3,
                lastVisibleItemEndOffset = 1100,
                totalItemsCount = 8,
                viewportEndOffset = 1000,
                afterContentPadding = 16,
                fadeWidthPx = 64f,
                isRtl = true,
            )
            val partwayRtl = computeHorizontalFadeEdges(
                firstVisibleItemIndex = 0,
                firstVisibleItemScrollOffset = 16,
                lastVisibleItemIndex = 4,
                lastVisibleItemEndOffset = 1100,
                totalItemsCount = 8,
                viewportEndOffset = 1000,
                afterContentPadding = 16,
                fadeWidthPx = 64f,
                isRtl = true,
            )

            atStartRtl shouldBe HorizontalFadeEdges(leftFraction = 1f, rightFraction = 0f)
            partwayRtl shouldBe HorizontalFadeEdges(leftFraction = 1f, rightFraction = 0.25f)
        }

    }

    context("ease-out alpha curve") {

        test("starts at 0f, passes through 0.75f at midpoint, rises monotonically, and ends at 1f") {
            HORIZONTAL_FADE_EASE_OUT_STOPS.first() shouldBe (0f to 0f)
            HORIZONTAL_FADE_EASE_OUT_STOPS.contains(0.5f to 0.75f) shouldBe true
            HORIZONTAL_FADE_EASE_OUT_STOPS.last() shouldBe (1f to 1f)

            HORIZONTAL_FADE_EASE_OUT_STOPS.zipWithNext().forEach { (prev, next) ->
                (next.first > prev.first) shouldBe true
                (next.second > prev.second) shouldBe true
            }
        }

    }

})
