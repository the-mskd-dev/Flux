package com.mskd.flux.utils.extensions

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class NumberExtensionsTest : FunSpec({

    test("timeDescription formats zero duration with and without seconds") {
        0L.timeDescription(withoutSeconds = false) shouldBe "0sec"
        0L.timeDescription(withoutSeconds = true) shouldBe ""
    }

    test("timeDescription clamps negative duration to zero") {
        (-5_000L).timeDescription(withoutSeconds = false) shouldBe "0sec"
        (-5_000L).timeDescription(withoutSeconds = true) shouldBe ""
    }

    test("timeDescription formats seconds only") {
        45_000L.timeDescription(withoutSeconds = false) shouldBe "45sec"
        45_000L.timeDescription(withoutSeconds = true) shouldBe ""
    }

    test("timeDescription formats minutes and seconds") {
        125_000L.timeDescription(withoutSeconds = false) shouldBe "2min 5sec"
        125_000L.timeDescription(withoutSeconds = true) shouldBe "2min"
    }

    test("timeDescription formats hours, minutes, and seconds") {
        3_661_000L.timeDescription(withoutSeconds = false) shouldBe "1h 1min 1sec"
        3_661_000L.timeDescription(withoutSeconds = true) shouldBe "1h 1min"
    }

    test("timeDescription omits zero seconds when hours or minutes are present") {
        3_600_000L.timeDescription(withoutSeconds = false) shouldBe "1h"
    }
})
