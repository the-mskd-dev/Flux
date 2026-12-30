package com.mskd.flux.ui.motion

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class RollingNumberTest : FunSpec({

    context("rollingDigitSlots") {

        test("aligns single-digit values to the rightmost slot") {
            rollingDigitSlots(value = 0) shouldBe listOf(null, null, '0')
            rollingDigitSlots(value = 5) shouldBe listOf(null, null, '5')
        }

        test("keeps ones digit in the rightmost slot across 9 to 10 transition") {
            rollingDigitSlots(value = 9) shouldBe listOf(null, null, '9')
            rollingDigitSlots(value = 10) shouldBe listOf(null, '1', '0')
        }

        test("aligns two-digit and three-digit values") {
            rollingDigitSlots(value = 42) shouldBe listOf(null, '4', '2')
            rollingDigitSlots(value = 100) shouldBe listOf('1', '0', '0')
        }

        test("expands beyond minSlotCount when value has more digits") {
            rollingDigitSlots(value = 1234, minSlotCount = 3) shouldBe listOf('1', '2', '3', '4')
        }
    }

    context("RollingDirectionTracker") {

        test("reports increasing when value rises") {
            val tracker = RollingDirectionTracker(initialValue = 41)

            tracker.update(42) shouldBe true
            tracker.update(50) shouldBe true
        }

        test("reports decreasing when value drops") {
            val tracker = RollingDirectionTracker(initialValue = 50)

            tracker.update(49) shouldBe false
            tracker.update(41) shouldBe false
        }

        test("preserves last direction when value is unchanged") {
            val tracker = RollingDirectionTracker(initialValue = 42)

            tracker.update(41) shouldBe false
            tracker.update(41) shouldBe false

            tracker.update(42) shouldBe true
            tracker.update(42) shouldBe true
        }
    }
})
