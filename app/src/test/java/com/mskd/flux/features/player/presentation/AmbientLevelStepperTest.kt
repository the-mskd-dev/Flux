package com.mskd.flux.features.player.presentation

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class AmbientLevelStepperTest : FunSpec({

    test("accumulates sub-1% upward deltas and steps cleanly 1% at a time") {
        val stepper = AmbientLevelStepper(initialPercent = 50, minPercent = 1, maxPercent = 100)

        val steps = List(10) { stepper.step(0.004f) }

        steps shouldBe listOf(50, 51, 51, 52, 52, 52, 53, 53, 54, 54)
        stepper.currentPercent shouldBe 54
    }

    test("accumulates sub-1% downward deltas and steps cleanly 1% at a time") {
        val stepper = AmbientLevelStepper(initialPercent = 50, minPercent = 0, maxPercent = 100)

        val steps = List(10) { stepper.step(-0.004f) }

        steps shouldBe listOf(50, 49, 49, 48, 48, 48, 47, 47, 46, 46)
        stepper.currentPercent shouldBe 46
    }

    test("full-height drag spans 100 percentage points at 1x sensitivity") {
        val volumeStepper = AmbientLevelStepper(initialPercent = 0, minPercent = 0, maxPercent = 100)
        volumeStepper.step(1f) shouldBe 100
        volumeStepper.step(-1f) shouldBe 0

        val brightnessStepper = AmbientLevelStepper(initialPercent = 1, minPercent = 1, maxPercent = 100)
        brightnessStepper.step(0.99f) shouldBe 100
        brightnessStepper.step(-0.99f) shouldBe 1
    }

    test("clamps initial value and steps to brightness bounds 1..100") {
        AmbientLevelStepper(initialPercent = 0, minPercent = 1).currentPercent shouldBe 1
        AmbientLevelStepper(initialPercent = -20, minPercent = 1).currentPercent shouldBe 1
        AmbientLevelStepper(initialPercent = 150, minPercent = 1).currentPercent shouldBe 100

        val stepper = AmbientLevelStepper(initialPercent = 5, minPercent = 1)
        stepper.step(-0.5f) shouldBe 1
        stepper.step(2f) shouldBe 100
    }

    test("clamps initial value and steps to volume bounds 0..100") {
        AmbientLevelStepper(initialPercent = -10, minPercent = 0).currentPercent shouldBe 0
        AmbientLevelStepper(initialPercent = 150, minPercent = 0).currentPercent shouldBe 100

        val stepper = AmbientLevelStepper(initialPercent = 5, minPercent = 0)
        stepper.step(-0.5f) shouldBe 0
        stepper.step(2f) shouldBe 100
    }

    test("reverses immediately after hitting upper bound without an overshoot dead zone") {
        val stepper = AmbientLevelStepper(initialPercent = 98, minPercent = 1, maxPercent = 100)

        stepper.step(0.5f) shouldBe 100
        stepper.step(-0.01f) shouldBe 99

        stepper.step(0.5f) shouldBe 100
        stepper.step(-0.004f) shouldBe 100
        stepper.step(-0.004f) shouldBe 99
    }

    test("reverses immediately after hitting lower bound without an overshoot dead zone") {
        val brightness = AmbientLevelStepper(initialPercent = 3, minPercent = 1, maxPercent = 100)
        brightness.step(-0.5f) shouldBe 1
        brightness.step(0.01f) shouldBe 2
        brightness.step(-0.5f) shouldBe 1
        brightness.step(0.004f) shouldBe 1
        brightness.step(0.004f) shouldBe 2

        val volume = AmbientLevelStepper(initialPercent = 3, minPercent = 0, maxPercent = 100)
        volume.step(-0.5f) shouldBe 0
        volume.step(0.01f) shouldBe 1
    }

    test("zero and NaN deltas leave currentPercent unchanged") {
        val stepper = AmbientLevelStepper(initialPercent = 42, minPercent = 1)

        stepper.step(0f) shouldBe 42
        stepper.step(Float.NaN) shouldBe 42
        stepper.currentPercent shouldBe 42
    }

})
