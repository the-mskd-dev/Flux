package com.mskd.flux.features.player.data.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import app.cash.turbine.test
import com.mskd.flux.core.datastore.InMemoryPreferencesDataStore
import com.mskd.flux.core.model.language.Language
import com.mskd.flux.features.player.domain.datastore.PlayerDataStore
import com.mskd.flux.features.player.domain.model.DecoderMode
import com.mskd.flux.features.player.domain.model.ScreenFormat
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow

class PlayerDataStoreImplTest : FunSpec({

    lateinit var preferencesDataStore: InMemoryPreferencesDataStore
    lateinit var playerDataStore: PlayerDataStore

    beforeTest {
        preferencesDataStore = InMemoryPreferencesDataStore()
        playerDataStore = PlayerDataStoreImpl(
            playerDataStore = preferencesDataStore,
        )
    }

    test("initial state matches default PlayerDataStore.State") {
        playerDataStore.flow.test {
            awaitItem() shouldBe PlayerDataStore.State()
            cancelAndConsumeRemainingEvents()
        }
    }

    test("setters update flow state") {
        playerDataStore.flow.test {
            awaitItem() shouldBe PlayerDataStore.State()

            playerDataStore.setRewindValue(30)
            awaitItem().rewindValue shouldBe 30

            playerDataStore.setForwardValue(45)
            awaitItem().forwardValue shouldBe 45

            playerDataStore.setSubtitlesLanguage(Language.FRENCH.code)
            awaitItem().subtitlesLanguage shouldBe Language.FRENCH.code

            playerDataStore.setSubtitlesEnabled(false)
            awaitItem().subtitlesEnabled shouldBe false

            playerDataStore.setAudioLanguage(Language.ENGLISH.code)
            awaitItem().audioLanguage shouldBe Language.ENGLISH.code

            playerDataStore.setExternalPlayer(true)
            awaitItem().externalPlayer shouldBe true

            playerDataStore.setEnablePip(false)
            awaitItem().pipIsEnabled shouldBe false

            playerDataStore.setAutoPlayNextEpisode(false)
            awaitItem().autoPlayNextEpisode shouldBe false

            playerDataStore.setAutoPlayCountdown(5)
            awaitItem().autoPlayCountdown shouldBe 5

            playerDataStore.setWaveProgress(false)
            awaitItem().waveProgress shouldBe false

            playerDataStore.setScreenFormat(ScreenFormat.CROP)
            awaitItem().screenFormat shouldBe ScreenFormat.CROP

            playerDataStore.setScreenFormat(ScreenFormat.STRETCH)
            awaitItem().screenFormat shouldBe ScreenFormat.STRETCH

            cancelAndConsumeRemainingEvents()
        }
    }

    test("externalPlayerIsEnabled reflects persisted value") {
        playerDataStore.externalPlayerIsEnabled() shouldBe false

        playerDataStore.setExternalPlayer(true)
        playerDataStore.externalPlayerIsEnabled() shouldBe true
    }

    test("IOException while reading emits default PlayerDataStore.State") {
        val failingDataStore = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = flow { throw IOException("disk read failure") }
            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
                emptyPreferences()
        }
        val store = PlayerDataStoreImpl(playerDataStore = failingDataStore)

        store.flow.first() shouldBe PlayerDataStore.State()
    }

    test("unknown stored screen_format falls back to FIT") {
        preferencesDataStore.updateData { prefs ->
            prefs.toMutablePreferences().apply {
                this[PlayerDataStoreImpl.Keys.SCREEN_FORMAT] = "INVALID_FORMAT"
            }
        }

        playerDataStore.flow.first().screenFormat shouldBe ScreenFormat.FIT
    }

    test("Decoder mode is HW by default") {
        playerDataStore.flow.first().decoderMode shouldBe DecoderMode.HW
    }

    test("saved Decoder mode is read back by a new store") {
        DecoderMode.entries.forEach { mode ->
            playerDataStore.setDecoderMode(mode)

            val restartedStore = PlayerDataStoreImpl(playerDataStore = preferencesDataStore)
            restartedStore.flow.first().decoderMode shouldBe mode
        }
    }

    test("unknown stored decoder_mode falls back to HW") {
        preferencesDataStore.updateData { prefs ->
            prefs.toMutablePreferences().apply {
                this[stringPreferencesKey("decoder_mode")] = "INVALID_MODE"
            }
        }

        playerDataStore.flow.first().decoderMode shouldBe DecoderMode.HW
    }

})
