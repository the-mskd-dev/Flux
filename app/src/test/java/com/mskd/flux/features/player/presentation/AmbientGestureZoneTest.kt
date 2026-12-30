package com.mskd.flux.features.player.presentation

import com.mskd.flux.core.model.enums.Side
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class AmbientGestureZoneTest : FunSpec({

    test("excludes touches strictly inside top and bottom minVerticalMarginPx strips and accepts boundaries") {
        val width = 1000f
        val height = 800f
        val minMargin = 120f

        // Strictly inside top margin
        resolveAmbientDragSide(touchX = 100f, touchY = 0f, width, height, minMargin) shouldBe null
        resolveAmbientDragSide(touchX = 900f, touchY = 119.9f, width, height, minMargin) shouldBe null

        // Strictly inside bottom margin
        resolveAmbientDragSide(touchX = 100f, touchY = 680.1f, width, height, minMargin) shouldBe null
        resolveAmbientDragSide(touchX = 900f, touchY = 800f, width, height, minMargin) shouldBe null

        // Exactly on top and bottom active boundaries
        resolveAmbientDragSide(touchX = 100f, touchY = 120f, width, height, minMargin) shouldBe Side.LEFT
        resolveAmbientDragSide(touchX = 900f, touchY = 120f, width, height, minMargin) shouldBe Side.RIGHT
        resolveAmbientDragSide(touchX = 100f, touchY = 680f, width, height, minMargin) shouldBe Side.LEFT
        resolveAmbientDragSide(touchX = 900f, touchY = 680f, width, height, minMargin) shouldBe Side.RIGHT
    }

    test("uses system insets when larger than minVerticalMarginPx") {
        val width = 1000f
        val height = 1000f
        val minMargin = 100f
        val topInset = 180f
        val bottomInset = 160f

        resolveAmbientDragSide(100f, 179f, width, height, minMargin, topInset, bottomInset) shouldBe null
        resolveAmbientDragSide(100f, 180f, width, height, minMargin, topInset, bottomInset) shouldBe Side.LEFT

        resolveAmbientDragSide(900f, 841f, width, height, minMargin, topInset, bottomInset) shouldBe null
        resolveAmbientDragSide(900f, 840f, width, height, minMargin, topInset, bottomInset) shouldBe Side.RIGHT
    }

    test("caps each vertical exclusion strip at 25 percent of viewport height on compact windows") {
        val width = 800f
        val height = 400f // 25% = 100f
        val minMargin = 144f

        // Excluded up to 100f from top and 100f from bottom (active range 100f..300f)
        resolveAmbientDragSide(100f, 99.9f, width, height, minMargin, topInsetPx = 200f, bottomInsetPx = 200f) shouldBe null
        resolveAmbientDragSide(100f, 100f, width, height, minMargin, topInsetPx = 200f, bottomInsetPx = 200f) shouldBe Side.LEFT
        resolveAmbientDragSide(700f, 300f, width, height, minMargin, topInsetPx = 200f, bottomInsetPx = 200f) shouldBe Side.RIGHT
        resolveAmbientDragSide(700f, 300.1f, width, height, minMargin, topInsetPx = 200f, bottomInsetPx = 200f) shouldBe null
    }

    test("enforces horizontal edge bands inside the active vertical zone") {
        val width = 1000f
        val height = 800f
        val minMargin = 100f

        resolveAmbientDragSide(249.9f, 400f, width, height, minMargin) shouldBe Side.LEFT
        resolveAmbientDragSide(250f, 400f, width, height, minMargin) shouldBe null
        resolveAmbientDragSide(500f, 400f, width, height, minMargin) shouldBe null
        resolveAmbientDragSide(750f, 400f, width, height, minMargin) shouldBe null
        resolveAmbientDragSide(750.1f, 400f, width, height, minMargin) shouldBe Side.RIGHT
    }

    test("handles degenerate dimensions, NaN coordinates, and negative or NaN margins safely") {
        resolveAmbientDragSide(100f, 400f, 0f, 800f, 100f) shouldBe null
        resolveAmbientDragSide(100f, 400f, 1000f, 0f, 100f) shouldBe null
        resolveAmbientDragSide(100f, 400f, -100f, 800f, 100f) shouldBe null
        resolveAmbientDragSide(Float.NaN, 400f, 1000f, 800f, 100f) shouldBe null
        resolveAmbientDragSide(100f, Float.NaN, 1000f, 800f, 100f) shouldBe null

        resolveAmbientDragSide(
            touchX = 100f,
            touchY = 400f,
            viewportWidth = 1000f,
            viewportHeight = 800f,
            minVerticalMarginPx = Float.NaN,
            topInsetPx = -50f,
            bottomInsetPx = Float.NaN,
        ) shouldBe Side.LEFT
    }

})
