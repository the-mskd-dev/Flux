package com.mskd.flux.features.artwork.ui

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class ArtworkKeyShortcutsTest : FunSpec({

    context("play shortcut") {

        test("Enter on KeyDown launches playback when media is available") {
            resolveArtworkKeyAction(
                key = Key.Enter,
                type = KeyEventType.KeyDown,
                isBlocked = false,
                canPlay = true,
                canNavigateEpisodes = false,
            ) shouldBe ArtworkKeyAction.PLAY
        }

        test("NumPadEnter on KeyDown launches playback when media is available") {
            resolveArtworkKeyAction(
                key = Key.NumPadEnter,
                type = KeyEventType.KeyDown,
                isBlocked = false,
                canPlay = true,
                canNavigateEpisodes = true,
            ) shouldBe ArtworkKeyAction.PLAY
        }

        test("Enter and NumPadEnter do nothing when media is unavailable") {
            listOf(Key.Enter, Key.NumPadEnter).forEach { key ->
                resolveArtworkKeyAction(
                    key = key,
                    type = KeyEventType.KeyDown,
                    isBlocked = false,
                    canPlay = false,
                    canNavigateEpisodes = true,
                ) shouldBe null
            }
        }

        test("Enter on KeyUp does nothing") {
            resolveArtworkKeyAction(
                key = Key.Enter,
                type = KeyEventType.KeyUp,
                isBlocked = false,
                canPlay = true,
                canNavigateEpisodes = false,
            ) shouldBe null
        }

    }

    context("episode navigation") {

        test("DirectionLeft selects the previous episode when enabled") {
            resolveArtworkKeyAction(
                key = Key.DirectionLeft,
                type = KeyEventType.KeyDown,
                isBlocked = false,
                canPlay = true,
                canNavigateEpisodes = true,
            ) shouldBe ArtworkKeyAction.PREVIOUS_EPISODE
        }

        test("DirectionRight selects the next episode when enabled") {
            resolveArtworkKeyAction(
                key = Key.DirectionRight,
                type = KeyEventType.KeyDown,
                isBlocked = false,
                canPlay = true,
                canNavigateEpisodes = true,
            ) shouldBe ArtworkKeyAction.NEXT_EPISODE
        }

        test("arrow keys do nothing when episode navigation is disabled") {
            listOf(Key.DirectionLeft, Key.DirectionRight).forEach { key ->
                resolveArtworkKeyAction(
                    key = key,
                    type = KeyEventType.KeyDown,
                    isBlocked = false,
                    canPlay = true,
                    canNavigateEpisodes = false,
                ) shouldBe null
            }
        }

    }

    context("blocked and unhandled keys") {

        test("all shortcuts are ignored when blocked by a menu or dialog") {
            listOf(Key.Enter, Key.NumPadEnter, Key.DirectionLeft, Key.DirectionRight).forEach { key ->
                resolveArtworkKeyAction(
                    key = key,
                    type = KeyEventType.KeyDown,
                    isBlocked = true,
                    canPlay = true,
                    canNavigateEpisodes = true,
                ) shouldBe null
            }
        }

        test("unhandled keys return null") {
            listOf(Key.Spacebar, Key.Escape).forEach { key ->
                resolveArtworkKeyAction(
                    key = key,
                    type = KeyEventType.KeyDown,
                    isBlocked = false,
                    canPlay = true,
                    canNavigateEpisodes = true,
                ) shouldBe null
            }
        }

    }

})
