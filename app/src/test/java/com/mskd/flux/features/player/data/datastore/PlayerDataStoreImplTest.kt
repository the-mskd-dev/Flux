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

            playerDataStore.setBrightness(42)
            awaitItem().brightness shouldBe 42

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

    test("Decoder order is HW, HW+, SW by default") {
        playerDataStore.flow.first().decoderOrder shouldBe listOf(DecoderMode.HW, DecoderMode.HW_PLUS, DecoderMode.SW)
    }

    test("saved Decoder order is read back by a new store") {
        val order = listOf(DecoderMode.SW, DecoderMode.HW_PLUS, DecoderMode.HW)

        playerDataStore.setDecoderOrder(order)

        val restartedStore = PlayerDataStoreImpl(playerDataStore = preferencesDataStore)
        restartedStore.flow.first().decoderOrder shouldBe order
    }

    listOf(
        "SW,INVALID_MODE,HW_PLUS" to listOf(DecoderMode.SW, DecoderMode.HW_PLUS, DecoderMode.HW),
        "SW" to listOf(DecoderMode.SW, DecoderMode.HW, DecoderMode.HW_PLUS),
        "SW,SW,HW" to listOf(DecoderMode.SW, DecoderMode.HW, DecoderMode.HW_PLUS),
        "" to DecoderMode.entries.toList(),
    ).forEach { (stored, expected) ->
        test("stored decoder_order '$stored' is read as $expected") {
            preferencesDataStore.updateData { prefs ->
                prefs.toMutablePreferences().apply {
                    this[stringPreferencesKey("decoder_order")] = stored
                }
            }

            playerDataStore.flow.first().decoderOrder shouldBe expected
        }
    }

    test("brightness is null by default") {
        playerDataStore.flow.first().brightness shouldBe null
    }

    test("setBrightness persists and reads back across store instances") {
        playerDataStore.setBrightness(42)

        val restartedStore = PlayerDataStoreImpl(playerDataStore = preferencesDataStore)
        restartedStore.flow.first().brightness shouldBe 42
    }

    listOf(
        0 to 1,
        -10 to 1,
        1 to 1,
        100 to 100,
        150 to 100,
    ).forEach { (input, expected) ->
        test("setBrightness($input) clamps written value to $expected") {
            playerDataStore.setBrightness(input)

            preferencesDataStore.data.first()[PlayerDataStoreImpl.Keys.BRIGHTNESS] shouldBe expected
            playerDataStore.flow.first().brightness shouldBe expected
        }
    }

    listOf(
        0 to 1,
        -10 to 1,
        150 to 100,
    ).forEach { (stored, expected) ->
        test("stored brightness $stored is clamped to $expected on read") {
            preferencesDataStore.updateData { prefs ->
                prefs.toMutablePreferences().apply {
                    this[PlayerDataStoreImpl.Keys.BRIGHTNESS] = stored
                }
            }

            playerDataStore.flow.first().brightness shouldBe expected
        }
    }

})
