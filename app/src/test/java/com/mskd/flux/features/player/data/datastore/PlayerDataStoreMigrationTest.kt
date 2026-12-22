package com.mskd.flux.features.player.data.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mskd.flux.core.datastore.InMemoryPreferencesDataStore
import com.mskd.flux.features.player.data.datastore.PlayerDataStoreImpl.Keys
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow

class PlayerDataStoreMigrationTest : FunSpec({

    lateinit var settingsDataStore: InMemoryPreferencesDataStore
    lateinit var customizationDataStore: InMemoryPreferencesDataStore
    lateinit var migration: PlayerDataStoreMigration

    val nonPlayerSettingsKey = stringPreferencesKey("data_language")
    val nonPlayerCustomizationKey = stringPreferencesKey("ui_theme")

    beforeTest {
        settingsDataStore = InMemoryPreferencesDataStore()
        customizationDataStore = InMemoryPreferencesDataStore()
        migration = PlayerDataStoreMigration(
            settingsDataStore = settingsDataStore,
            customizationDataStore = customizationDataStore,
        )
    }

    test("shouldMigrate returns false when both legacy stores are empty or have only non-player keys") {
        settingsDataStore.edit { it[nonPlayerSettingsKey] = "en" }
        customizationDataStore.edit { it[nonPlayerCustomizationKey] = "DARK" }

        migration.shouldMigrate(emptyPreferences()) shouldBe false
    }

    test("shouldMigrate returns true when any legacy player key exists in settingsDataStore") {
        settingsDataStore.edit { it[Keys.PLAYER_REWIND] = 20 }

        migration.shouldMigrate(emptyPreferences()) shouldBe true
    }

    test("shouldMigrate returns true when wave_progress exists in customizationDataStore") {
        customizationDataStore.edit { it[Keys.WAVE_PROGRESS] = false }

        migration.shouldMigrate(emptyPreferences()) shouldBe true
    }

    test("full migration copies all 9 settings keys and wave_progress into target") {
        settingsDataStore.edit { prefs ->
            prefs[Keys.PLAYER_REWIND] = 25
            prefs[Keys.PLAYER_FORWARD] = 35
            prefs[Keys.SUBTITLES_LANGUAGE] = "fr"
            prefs[Keys.SUBTITLES_ENABLED] = false
            prefs[Keys.AUDIO_LANGUAGE] = "ja"
            prefs[Keys.EXTERNAL_PLAYER] = true
            prefs[Keys.PIP_IS_ENABLED] = false
            prefs[Keys.AUTO_PLAY_NEXT_EPISODE] = false
            prefs[Keys.AUTO_PLAY_COUNTDOWN] = 5
            prefs[nonPlayerSettingsKey] = "fr"
        }
        customizationDataStore.edit { prefs ->
            prefs[Keys.WAVE_PROGRESS] = false
            prefs[nonPlayerCustomizationKey] = "LIGHT"
        }

        val migrated = migration.migrate(emptyPreferences())

        migrated[Keys.PLAYER_REWIND] shouldBe 25
        migrated[Keys.PLAYER_FORWARD] shouldBe 35
        migrated[Keys.SUBTITLES_LANGUAGE] shouldBe "fr"
        migrated[Keys.SUBTITLES_ENABLED] shouldBe false
        migrated[Keys.AUDIO_LANGUAGE] shouldBe "ja"
        migrated[Keys.EXTERNAL_PLAYER] shouldBe true
        migrated[Keys.PIP_IS_ENABLED] shouldBe false
        migrated[Keys.AUTO_PLAY_NEXT_EPISODE] shouldBe false
        migrated[Keys.AUTO_PLAY_COUNTDOWN] shouldBe 5
        migrated[Keys.WAVE_PROGRESS] shouldBe false
        migrated[nonPlayerSettingsKey] shouldBe null
        migrated[nonPlayerCustomizationKey] shouldBe null
    }

    test("partial migration copies only present keys") {
        settingsDataStore.edit { prefs ->
            prefs[Keys.EXTERNAL_PLAYER] = true
            prefs[Keys.AUTO_PLAY_COUNTDOWN] = 15
        }

        val migrated = migration.migrate(emptyPreferences())

        migrated[Keys.EXTERNAL_PLAYER] shouldBe true
        migrated[Keys.AUTO_PLAY_COUNTDOWN] shouldBe 15
        migrated[Keys.PLAYER_REWIND] shouldBe null
        migrated[Keys.WAVE_PROGRESS] shouldBe null
    }

    test("migrate does not overwrite keys already present in target currentData") {
        settingsDataStore.edit { prefs ->
            prefs[Keys.PLAYER_REWIND] = 30
            prefs[Keys.PLAYER_FORWARD] = 45
        }
        customizationDataStore.edit { prefs ->
            prefs[Keys.WAVE_PROGRESS] = false
        }

        val existingTarget = preferencesOf(
            Keys.PLAYER_REWIND to 15,
            Keys.WAVE_PROGRESS to true,
        )

        val migrated = migration.migrate(existingTarget)

        migrated[Keys.PLAYER_REWIND] shouldBe 15
        migrated[Keys.PLAYER_FORWARD] shouldBe 45
        migrated[Keys.WAVE_PROGRESS] shouldBe true
    }

    test("cleanUp removes migrated keys while preserving non-player keys") {
        settingsDataStore.edit { prefs ->
            prefs[Keys.PLAYER_REWIND] = 25
            prefs[Keys.PLAYER_FORWARD] = 35
            prefs[Keys.SUBTITLES_LANGUAGE] = "fr"
            prefs[Keys.SUBTITLES_ENABLED] = false
            prefs[Keys.AUDIO_LANGUAGE] = "ja"
            prefs[Keys.EXTERNAL_PLAYER] = true
            prefs[Keys.PIP_IS_ENABLED] = false
            prefs[Keys.AUTO_PLAY_NEXT_EPISODE] = false
            prefs[Keys.AUTO_PLAY_COUNTDOWN] = 5
            prefs[nonPlayerSettingsKey] = "fr"
        }
        customizationDataStore.edit { prefs ->
            prefs[Keys.WAVE_PROGRESS] = false
            prefs[nonPlayerCustomizationKey] = "LIGHT"
        }

        migration.cleanUp()

        val remainingSettings = settingsDataStore.data.first()
        remainingSettings[Keys.PLAYER_REWIND] shouldBe null
        remainingSettings[Keys.PLAYER_FORWARD] shouldBe null
        remainingSettings[Keys.SUBTITLES_LANGUAGE] shouldBe null
        remainingSettings[Keys.SUBTITLES_ENABLED] shouldBe null
        remainingSettings[Keys.AUDIO_LANGUAGE] shouldBe null
        remainingSettings[Keys.EXTERNAL_PLAYER] shouldBe null
        remainingSettings[Keys.PIP_IS_ENABLED] shouldBe null
        remainingSettings[Keys.AUTO_PLAY_NEXT_EPISODE] shouldBe null
        remainingSettings[Keys.AUTO_PLAY_COUNTDOWN] shouldBe null
        remainingSettings[nonPlayerSettingsKey] shouldBe "fr"

        val remainingCustomization = customizationDataStore.data.first()
        remainingCustomization[Keys.WAVE_PROGRESS] shouldBe null
        remainingCustomization[nonPlayerCustomizationKey] shouldBe "LIGHT"
    }

    test("IOException from legacy stores is handled gracefully") {
        val failingDataStore = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = flow { throw IOException("disk read failure") }
            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
                emptyPreferences()
        }
        val resilientMigration = PlayerDataStoreMigration(
            settingsDataStore = failingDataStore,
            customizationDataStore = failingDataStore,
        )

        resilientMigration.shouldMigrate(emptyPreferences()) shouldBe false
        resilientMigration.migrate(emptyPreferences()) shouldBe emptyPreferences()
    }

})
