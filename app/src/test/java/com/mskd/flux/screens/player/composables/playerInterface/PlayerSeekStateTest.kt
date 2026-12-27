package com.mskd.flux.screens.player.composables.playerInterface

import com.mskd.flux.features.player.domain.manager.SeekPrecision
import com.mskd.flux.features.player.presentation.PlayerIntent
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe

class PlayerSeekStateTest : FunSpec({

    test("formatProgressDuration formats standard minutes and seconds") {
        formatProgressDuration(65_000L, 2_700_000L) shouldBe "01:05 / 45:00"
    }

    test("formatProgressDuration formats hours when present") {
        formatProgressDuration(3_661_000L, 7_200_000L) shouldBe "01:01:01 / 02:00:00"
    }

    test("formatProgressDuration coerces negative values to 00:00") {
        formatProgressDuration(-5_000L, -100L) shouldBe "00:00 / 00:00"
    }

    test("idle state tracks progress lambda dynamically") {
        var currentProgress = 12_000L
        val state = PlayerSeekState(
            progress = { currentProgress },
            sendIntent = {},
            uptimeMillis = { 0L },
        )

        state.isScrubbing shouldBe false
        state.scrubPosition.shouldBeNull()
        state.displayedPosition shouldBe 12_000f

        currentProgress = 25_000L
        state.displayedPosition shouldBe 25_000f
    }

    test("onValueChange updates displayedPosition and throttles FAST seeks to 150ms") {
        var now = 0L
        val intents = mutableListOf<PlayerIntent>()
        val state = PlayerSeekState(
            progress = { 10_000L },
            sendIntent = { intents += it },
            uptimeMillis = { now },
        )

        state.onValueChange(20_000f)
        state.isScrubbing shouldBe true
        state.displayedPosition shouldBe 20_000f
        intents.shouldContainExactly(PlayerIntent.SeekTo(20_000L, SeekPrecision.FAST))

        now = 100L
        state.onValueChange(30_000f)
        state.displayedPosition shouldBe 30_000f
        intents.size shouldBe 1

        now = 150L
        state.onValueChange(40_000f)
        state.displayedPosition shouldBe 40_000f
        intents.shouldContainExactly(
            PlayerIntent.SeekTo(20_000L, SeekPrecision.FAST),
            PlayerIntent.SeekTo(40_000L, SeekPrecision.FAST),
        )
    }

    test("onValueChangeFinished emits EXACT seek and holds displayedPosition until clearScrub") {
        var now = 0L
        val intents = mutableListOf<PlayerIntent>()
        val state = PlayerSeekState(
            progress = { 10_000L },
            sendIntent = { intents += it },
            uptimeMillis = { now },
        )

        state.onValueChange(50_000f)
        now = 50L
        state.onValueChange(55_000f)
        state.onValueChangeFinished()

        state.isScrubbing shouldBe false
        state.displayedPosition shouldBe 55_000f
        intents.shouldContainExactly(
            PlayerIntent.SeekTo(50_000L, SeekPrecision.FAST),
            PlayerIntent.SeekTo(55_000L, SeekPrecision.EXACT),
        )

        state.clearScrub()
        state.scrubPosition.shouldBeNull()
        state.displayedPosition shouldBe 10_000f
    }

    test("onValueChangeFinished without prior scrub emits nothing") {
        val intents = mutableListOf<PlayerIntent>()
        val state = PlayerSeekState(
            progress = { 10_000L },
            sendIntent = { intents += it },
        )

        state.onValueChangeFinished()

        state.isScrubbing shouldBe false
        intents.shouldBeEmpty()
    }

    test("isSettled requires not scrubbing and progress within tolerance") {
        val state = PlayerSeekState(
            progress = { 10_000L },
            sendIntent = {},
            uptimeMillis = { 0L },
        )

        state.onValueChange(50_000f)
        state.isSettled(50_000L) shouldBe false

        state.onValueChangeFinished()
        state.isSettled(48_500L) shouldBe false
        state.isSettled(49_000L) shouldBe true
        state.isSettled(51_000L) shouldBe true
        state.isSettled(51_500L) shouldBe false
    }
})
