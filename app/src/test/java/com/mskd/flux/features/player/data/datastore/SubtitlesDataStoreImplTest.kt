package com.mskd.flux.features.player.data.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import app.cash.turbine.test
import com.mskd.flux.core.datastore.InMemoryPreferencesDataStore
import com.mskd.flux.features.player.domain.datastore.SubtitlesDataStore
import com.mskd.flux.features.player.domain.model.SubtitleStyle
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow

class SubtitlesDataStoreImplTest : FunSpec({

    lateinit var preferencesDataStore: InMemoryPreferencesDataStore
    lateinit var subtitlesDataStore: SubtitlesDataStore

    beforeTest {
        preferencesDataStore = InMemoryPreferencesDataStore()
        subtitlesDataStore = SubtitlesDataStoreImpl(
            subtitlesDataStore = preferencesDataStore,
        )
    }

    test("initial state matches default SubtitleStyle") {
        subtitlesDataStore.flow.test {
            awaitItem() shouldBe SubtitleStyle()
            cancelAndConsumeRemainingEvents()
        }
    }

    test("setSizePercent updates flow with clamped and snapped value") {
        subtitlesDataStore.flow.test {
            awaitItem() shouldBe SubtitleStyle()

            subtitlesDataStore.setSizePercent(134)
            awaitItem().sizePercent shouldBe 130

            subtitlesDataStore.setSizePercent(136)
            awaitItem().sizePercent shouldBe 140

            subtitlesDataStore.setSizePercent(10)
            awaitItem().sizePercent shouldBe SubtitleStyle.MIN_SIZE_PERCENT

            subtitlesDataStore.setSizePercent(350)
            awaitItem().sizePercent shouldBe SubtitleStyle.MAX_SIZE_PERCENT

            cancelAndConsumeRemainingEvents()
        }
    }

    test("setBackgroundOpacityPercent updates flow with clamped and snapped value") {
        subtitlesDataStore.flow.test {
            awaitItem() shouldBe SubtitleStyle()

            subtitlesDataStore.setBackgroundOpacityPercent(80)
            awaitItem().backgroundOpacityPercent shouldBe 80

            subtitlesDataStore.setBackgroundOpacityPercent(26)
            awaitItem().backgroundOpacityPercent shouldBe 30

            subtitlesDataStore.setBackgroundOpacityPercent(-25)
            awaitItem().backgroundOpacityPercent shouldBe SubtitleStyle.MIN_BACKGROUND_OPACITY_PERCENT

            subtitlesDataStore.setBackgroundOpacityPercent(180)
            awaitItem().backgroundOpacityPercent shouldBe SubtitleStyle.MAX_BACKGROUND_OPACITY_PERCENT

            cancelAndConsumeRemainingEvents()
        }
    }

    test("out-of-range persisted preferences are clamped and snapped on read") {
        preferencesDataStore.edit { preferences ->
            preferences[SubtitlesDataStoreImpl.Keys.SUBTITLE_SIZE_PERCENT] = 999
            preferences[SubtitlesDataStoreImpl.Keys.SUBTITLE_BACKGROUND_OPACITY_PERCENT] = 17
        }

        subtitlesDataStore.flow.first() shouldBe SubtitleStyle(
            sizePercent = SubtitleStyle.MAX_SIZE_PERCENT,
            backgroundOpacityPercent = 20,
        )
    }

    test("reset removes stored preferences and restores defaults") {
        subtitlesDataStore.flow.test {
            awaitItem() shouldBe SubtitleStyle()

            subtitlesDataStore.setSizePercent(170)
            awaitItem() shouldBe SubtitleStyle(sizePercent = 170, backgroundOpacityPercent = 50)

            subtitlesDataStore.setBackgroundOpacityPercent(10)
            awaitItem() shouldBe SubtitleStyle(sizePercent = 170, backgroundOpacityPercent = 10)

            subtitlesDataStore.reset()
            awaitItem() shouldBe SubtitleStyle()

            cancelAndConsumeRemainingEvents()
        }

        val stored = preferencesDataStore.data.first()
        stored[SubtitlesDataStoreImpl.Keys.SUBTITLE_SIZE_PERCENT] shouldBe null
        stored[SubtitlesDataStoreImpl.Keys.SUBTITLE_BACKGROUND_OPACITY_PERCENT] shouldBe null
    }

    test("IOException while reading emits default SubtitleStyle") {
        val failingDataStore = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = flow { throw IOException("disk read failure") }
            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
                emptyPreferences()
        }
        val store = SubtitlesDataStoreImpl(subtitlesDataStore = failingDataStore)

        store.flow.first() shouldBe SubtitleStyle()
    }

})
