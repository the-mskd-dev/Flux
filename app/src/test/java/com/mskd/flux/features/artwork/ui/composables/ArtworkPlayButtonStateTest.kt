package com.mskd.flux.features.artwork.ui.composables

import com.mskd.flux.core.model.artwork.Status
import com.mskd.flux.mockups.MediaMockups
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class ArtworkPlayButtonStateTest : FunSpec({

    context("available media") {

        test("TO_WATCH resolves to Play action with play icon, enabled, and primary styling") {
            resolveArtworkPlayButtonState(
                status = Status.TO_WATCH,
                isAvailable = true,
            ) shouldBe ArtworkPlayButtonState(
                action = ArtworkPlayAction.PLAY,
                icon = ArtworkPlayIcon.PLAY,
                enabled = true,
                isWatchedStyle = false,
            )
        }

        test("IS_WATCHING resolves to Resume action with play icon, enabled, and primary styling") {
            resolveArtworkPlayButtonState(
                status = Status.IS_WATCHING,
                isAvailable = true,
            ) shouldBe ArtworkPlayButtonState(
                action = ArtworkPlayAction.RESUME,
                icon = ArtworkPlayIcon.PLAY,
                enabled = true,
                isWatchedStyle = false,
            )
        }

        test("WATCHED resolves to Rewatch action with replay icon, enabled, and watched styling") {
            resolveArtworkPlayButtonState(
                status = Status.WATCHED,
                isAvailable = true,
            ) shouldBe ArtworkPlayButtonState(
                action = ArtworkPlayAction.REWATCH,
                icon = ArtworkPlayIcon.REPLAY,
                enabled = true,
                isWatchedStyle = true,
            )
        }

    }

    context("unavailable media") {

        test("any status resolves to UNAVAILABLE with no icon, disabled, and non-watched styling") {
            Status.entries.forEach { status ->
                resolveArtworkPlayButtonState(
                    status = status,
                    isAvailable = false,
                ) shouldBe ArtworkPlayButtonState(
                    action = ArtworkPlayAction.UNAVAILABLE,
                    icon = null,
                    enabled = false,
                    isWatchedStyle = false,
                )
            }
        }

    }

    context("Media extension") {

        test("toArtworkPlayButtonState delegates to resolveArtworkPlayButtonState for episode and movie") {
            val episode = MediaMockups.episode1.copy(status = Status.IS_WATCHING, isAvailable = true)
            episode.toArtworkPlayButtonState() shouldBe ArtworkPlayButtonState(
                action = ArtworkPlayAction.RESUME,
                icon = ArtworkPlayIcon.PLAY,
                enabled = true,
                isWatchedStyle = false,
            )

            val unavailableMovie = MediaMockups.movie.copy(status = Status.WATCHED, isAvailable = false)
            unavailableMovie.toArtworkPlayButtonState() shouldBe ArtworkPlayButtonState(
                action = ArtworkPlayAction.UNAVAILABLE,
                icon = null,
                enabled = false,
                isWatchedStyle = false,
            )
        }

    }

})
