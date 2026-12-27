package com.mskd.flux.utils.extensions

import com.mskd.flux.report.Trace
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.justRun
import io.mockk.mockkObject
import io.mockk.unmockkObject
import io.mockk.verify
import kotlinx.datetime.LocalDate

class ParseTmdbDateTest : FunSpec({

    beforeTest {
        mockkObject(Trace)
        justRun { Trace.error(any(), any(), any()) }
    }

    afterTest {
        unmockkObject(Trace)
    }

    test("valid ISO date returns LocalDate") {
        "2026-03-16".parseTMDBDate() shouldBe LocalDate(2026, 3, 16)
        verify(exactly = 0) { Trace.error(any(), any(), any()) }
    }

    test("empty and blank strings return null without logging Trace.error") {
        "".parseTMDBDate() shouldBe null
        "   ".parseTMDBDate() shouldBe null
        verify(exactly = 0) { Trace.error(any(), any(), any()) }
    }

    test("malformed non-blank date returns null and logs Trace.error once") {
        "not-a-date".parseTMDBDate() shouldBe null
        verify(exactly = 1) { Trace.error(any(), any(), any()) }
    }

})
