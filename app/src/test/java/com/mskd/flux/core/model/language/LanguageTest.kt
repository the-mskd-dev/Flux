package com.mskd.flux.core.model.language

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class LanguageTest : FunSpec({

    test("fromCode resolves Turkish and formats region") {
        Language.fromCode("tr") shouldBe Language.TURKISH
        Language.TURKISH.toString() shouldBe "tr-TR"
    }

    test("fromCode round-trips every Language entry") {
        Language.entries.forEach { language ->
            Language.fromCode(language.code) shouldBe language
        }
    }

    test("fromCode falls back to English for unknown code") {
        Language.fromCode("xx") shouldBe Language.ENGLISH
    }
})
