package com.mskd.flux.features.player.data.datastore

import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first

/**
 * One-time migration moving player preferences from SettingsDataStore and
 * wave_progress from CustomizationDataStore into PlayerDataStore.
 */
class PlayerDataStoreMigration(
    private val settingsDataStore: DataStore<Preferences>,
    private val customizationDataStore: DataStore<Preferences>,
) : DataMigration<Preferences> {

    private companion object {
        val LEGACY_SETTINGS_KEYS: List<Preferences.Key<*>> = listOf(
            PlayerDataStoreImpl.Keys.PLAYER_REWIND,
            PlayerDataStoreImpl.Keys.PLAYER_FORWARD,
            PlayerDataStoreImpl.Keys.SUBTITLES_LANGUAGE,
            PlayerDataStoreImpl.Keys.SUBTITLES_ENABLED,
            PlayerDataStoreImpl.Keys.AUDIO_LANGUAGE,
            PlayerDataStoreImpl.Keys.EXTERNAL_PLAYER,
            PlayerDataStoreImpl.Keys.PIP_IS_ENABLED,
            PlayerDataStoreImpl.Keys.AUTO_PLAY_NEXT_EPISODE,
            PlayerDataStoreImpl.Keys.AUTO_PLAY_COUNTDOWN,
        )
        val LEGACY_CUSTOMIZATION_KEY = PlayerDataStoreImpl.Keys.WAVE_PROGRESS
    }

    override suspend fun shouldMigrate(currentData: Preferences): Boolean {
        val settingsPrefs = settingsDataStore.safeData()
        if (LEGACY_SETTINGS_KEYS.any { it in settingsPrefs }) return true

        val customizationPrefs = customizationDataStore.safeData()
        return LEGACY_CUSTOMIZATION_KEY in customizationPrefs
    }

    override suspend fun migrate(currentData: Preferences): Preferences {
        val settingsPrefs = settingsDataStore.safeData()
        val customizationPrefs = customizationDataStore.safeData()
        val mutable = currentData.toMutablePreferences()

        LEGACY_SETTINGS_KEYS.forEach { key ->
            mutable.copyIfAbsent(source = settingsPrefs, key = key)
        }
        mutable.copyIfAbsent(source = customizationPrefs, key = LEGACY_CUSTOMIZATION_KEY)

        return mutable.toPreferences()
    }

    override suspend fun cleanUp() {
        val settingsPrefs = settingsDataStore.safeData()
        if (LEGACY_SETTINGS_KEYS.any { it in settingsPrefs }) {
            settingsDataStore.edit { prefs ->
                LEGACY_SETTINGS_KEYS.forEach { prefs.remove(it) }
            }
        }

        val customizationPrefs = customizationDataStore.safeData()
        if (LEGACY_CUSTOMIZATION_KEY in customizationPrefs) {
            customizationDataStore.edit { prefs ->
                prefs.remove(LEGACY_CUSTOMIZATION_KEY)
            }
        }
    }

    private suspend fun DataStore<Preferences>.safeData(): Preferences =
        data
            .catch { exception -> if (exception is IOException) emit(emptyPreferences()) else throw exception }
            .first()

    private fun <T> MutablePreferences.copyIfAbsent(source: Preferences, key: Preferences.Key<T>) {
        if (key in this) return
        val value = source[key] ?: return
        this[key] = value
    }

}
