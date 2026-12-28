package com.mskd.flux.features.player.domain.usecase

import com.mskd.flux.configs.fluxExtensions
import com.mskd.flux.core.model.language.Language
import com.mskd.flux.core.model.player.PlayerTrack
import com.mskd.flux.features.player.domain.datastore.PlayerDataStore
import com.mskd.flux.mockups.PlayerMockups
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow

class SaveTrackLanguageUseCaseTest : FunSpec({

    fluxExtensions()

    lateinit var playerDataStore: PlayerDataStore
    lateinit var saveTrackLanguage: SaveTrackLanguageUseCase

    beforeTest {

        playerDataStore = mockk(relaxed = true) {
            every { flow } returns MutableStateFlow(
                PlayerDataStore.State(
                    subtitlesLanguage = Language.ENGLISH.code,
                    audioLanguage = Language.FRENCH.code
                )
            )
        }

        saveTrackLanguage = SaveTrackLanguageUseCase(
            playerDataStore = playerDataStore
        )

    }

    test("save subtitles language") {

        // When
        saveTrackLanguage(track = PlayerMockups.Subtitles.english)

        // Then
        coVerify { playerDataStore.setSubtitlesLanguage(Language.ENGLISH.code) }
        coVerify { playerDataStore.setSubtitlesEnabled(true) }
        coVerify(exactly = 0) { playerDataStore.setAudioLanguage(any()) }

    }

    test("save audio language") {

        // When
        saveTrackLanguage(track = PlayerMockups.Audio.french)

        // Then
        coVerify { playerDataStore.setAudioLanguage(Language.FRENCH.code) }
        coVerify(exactly = 0) { playerDataStore.setSubtitlesEnabled(any()) }
        coVerify(exactly = 0) { playerDataStore.setSubtitlesLanguage(any()) }

    }

    test("no subtitles track saves subtitles as disabled and keeps language") {

        // When
        saveTrackLanguage(track = PlayerTrack.NO_SUBTITLES)

        // Then
        coVerify { playerDataStore.setSubtitlesEnabled(false) }
        coVerify(exactly = 0) { playerDataStore.setSubtitlesLanguage(any()) }
        coVerify(exactly = 0) { playerDataStore.setAudioLanguage(any()) }

    }

    test("get subtitles language returns saved locale") {
        saveTrackLanguage.getSubtitlesLanguage() shouldBe Language.ENGLISH.code
    }

    test("subtitles enabled returns saved value") {
        saveTrackLanguage.subtitlesEnabled() shouldBe true
    }

    test("get audio language returns saved locale") {
        saveTrackLanguage.getAudioLanguage() shouldBe Language.FRENCH.code
    }

})