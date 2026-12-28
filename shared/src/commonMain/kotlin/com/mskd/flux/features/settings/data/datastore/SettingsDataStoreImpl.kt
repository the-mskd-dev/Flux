package com.mskd.flux.features.settings.data.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mskd.flux.core.model.language.Language
import com.mskd.flux.features.settings.domain.datastore.SettingsDataStore
import com.mskd.flux.system.systemLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map

class SettingsDataStoreImpl(val settingsDataStore: DataStore<Preferences>) : SettingsDataStore {

    object Keys {
        val AUTO_KEYBOARD = booleanPreferencesKey("auto_keyboard_in_search")
        val DATA_LANGUAGE = stringPreferencesKey("data_language")
        val SYSTEM_FOLDERS_ENABLED = booleanPreferencesKey("system_folders_enabled")
        val BLUR_SPOILERS = booleanPreferencesKey("blur_spoilers")
    }

    override val flow: Flow<SettingsDataStore.State> = settingsDataStore.data
        .catch { exception -> if (exception is IOException) emit(emptyPreferences()) else throw exception }
        .map { preferences ->
            val autoKeyboard = preferences[Keys.AUTO_KEYBOARD] ?: true
            val dataLanguage = preferences[Keys.DATA_LANGUAGE]?.let { Language.fromCode(it) }
            val systemFoldersEnabled = preferences[Keys.SYSTEM_FOLDERS_ENABLED] ?: true
            val blurSpoilers = preferences[Keys.BLUR_SPOILERS] ?: false

            SettingsDataStore.State(
                autoKeyboard = autoKeyboard,
                dataLanguage = dataLanguage,
                systemFoldersEnabled = systemFoldersEnabled,
                blurSpoilers = blurSpoilers,
            )
        }

    override suspend fun setDataLanguage(language: Language?) {
        settingsDataStore.edit { preferences ->
            if (language != null)
                preferences[Keys.DATA_LANGUAGE] = language.code
            else
                preferences.remove(Keys.DATA_LANGUAGE)
        }
    }

    override suspend fun getDataLanguage(): String {
        return flow.firstOrNull()?.dataLanguage?.toString() ?: systemLanguage()
    }

    override suspend fun setSystemFolders(enabled: Boolean) {
        settingsDataStore.edit { preferences ->
            preferences[Keys.SYSTEM_FOLDERS_ENABLED] = enabled
        }
    }

    override suspend fun setBlurSpoilers(enabled: Boolean) {
        settingsDataStore.edit { preferences ->
            preferences[Keys.BLUR_SPOILERS] = enabled
        }
    }

    override suspend fun setAutoKeyboard(autoKeyboard: Boolean) {
        settingsDataStore.edit { preferences ->
            preferences[Keys.AUTO_KEYBOARD] = autoKeyboard
        }
    }

}
