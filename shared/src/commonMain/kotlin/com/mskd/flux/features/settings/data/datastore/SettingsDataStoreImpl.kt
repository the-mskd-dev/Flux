package com.mskd.flux.features.settings.data.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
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
        val PLAYER_REWIND = intPreferencesKey("player_rewind")
        val PLAYER_FORWARD = intPreferencesKey("player_forward")
        val SUBTITLES_LANGUAGE = stringPreferencesKey("subtitles_language")
        val SUBTITLES_ENABLED = booleanPreferencesKey("subtitles_enabled")
        val AUDIO_LANGUAGE = stringPreferencesKey("audio_language")
        val EXTERNAL_PLAYER = booleanPreferencesKey("external_player")
        val PIP_IS_ENABLED = booleanPreferencesKey("pip_is_enabled")
        val AUTO_KEYBOARD = booleanPreferencesKey("auto_keyboard_in_search")
        val DATA_LANGUAGE = stringPreferencesKey("data_language")
        val SYSTEM_FOLDERS_ENABLED = booleanPreferencesKey("system_folders_enabled")
        val BLUR_SPOILERS = booleanPreferencesKey("blur_spoilers")
        val AUTO_PLAY_NEXT_EPISODE = booleanPreferencesKey("auto_play_next_episode")
        val AUTO_PLAY_COUNTDOWN = intPreferencesKey("auto_play_countdown")
    }

    override val flow: Flow<SettingsDataStore.State> = settingsDataStore.data
        .catch { exception -> if (exception is IOException) emit(emptyPreferences()) else throw exception }
        .map { preferences ->

            val playerRewindValue = preferences[Keys.PLAYER_REWIND] ?: 10
            val playerForwardValue = preferences[Keys.PLAYER_FORWARD] ?: 10
            val subtitlesLanguage = preferences[Keys.SUBTITLES_LANGUAGE] ?: systemLanguage()
            val subtitlesEnabled = preferences[Keys.SUBTITLES_ENABLED] ?: true
            val audioLanguage = preferences[Keys.AUDIO_LANGUAGE] ?: systemLanguage()
            val externalPlayer = preferences[Keys.EXTERNAL_PLAYER] ?: false
            val pipIsEnabled = preferences[Keys.PIP_IS_ENABLED] ?: true
            val autoKeyboard = preferences[Keys.AUTO_KEYBOARD] ?: true
            val dataLanguage = preferences[Keys.DATA_LANGUAGE]?.let { Language.fromCode(it) }
            val systemFoldersEnabled = preferences[Keys.SYSTEM_FOLDERS_ENABLED] ?: true
            val blurSpoilers = preferences[Keys.BLUR_SPOILERS] ?: false
            val autoPlayNextEpisode = preferences[Keys.AUTO_PLAY_NEXT_EPISODE] ?: true
            val autoPlayCountdown = preferences[Keys.AUTO_PLAY_COUNTDOWN] ?: 10

            SettingsDataStore.State(
                playerRewindValue = playerRewindValue,
                playerForwardValue = playerForwardValue,
                subtitlesLanguage = subtitlesLanguage,
                subtitlesEnabled = subtitlesEnabled,
                audioLanguage = audioLanguage,
                externalPlayer = externalPlayer,
                pipIsEnabled = pipIsEnabled,
                autoKeyboard = autoKeyboard,
                dataLanguage = dataLanguage,
                systemFoldersEnabled = systemFoldersEnabled,
                blurSpoilers = blurSpoilers,
                autoPlayNextEpisode = autoPlayNextEpisode,
                autoPlayCountdown = autoPlayCountdown,
            )
        }

    override suspend fun setPlayerRewindValue(value: Int) {
        settingsDataStore.edit { preferences ->
            preferences[Keys.PLAYER_REWIND] = value
        }
    }


    override suspend fun setPlayerForwardValue(value: Int) {
        settingsDataStore.edit { preferences ->
            preferences[Keys.PLAYER_FORWARD] = value
        }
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

    override suspend fun setAutoPlayNextEpisode(enabled: Boolean) {
        settingsDataStore.edit { preferences ->
            preferences[Keys.AUTO_PLAY_NEXT_EPISODE] = enabled
        }
    }

    override suspend fun setAutoPlayCountdown(seconds: Int) {
        settingsDataStore.edit { preferences ->
            preferences[Keys.AUTO_PLAY_COUNTDOWN] = seconds
        }
    }

    override suspend fun setSubtitlesLanguage(language: String) {
        settingsDataStore.edit { preferences ->
            preferences[Keys.SUBTITLES_LANGUAGE] = language
        }
    }

    override suspend fun setSubtitlesEnabled(enabled: Boolean) {
        settingsDataStore.edit { preferences ->
            preferences[Keys.SUBTITLES_ENABLED] = enabled
        }
    }

    override suspend fun setAudioLanguage(language: String) {
        settingsDataStore.edit { preferences ->
            preferences[Keys.AUDIO_LANGUAGE] = language
        }
    }

    override suspend fun setExternalPlayer(useExternalPlayer: Boolean) {
        settingsDataStore.edit { preferences ->
            preferences[Keys.EXTERNAL_PLAYER] = useExternalPlayer
        }
    }

    override suspend fun externalPlayerIsEnabled(): Boolean {
        return flow.firstOrNull()?.externalPlayer ?: false
    }

    override suspend fun setEnablePip(enable: Boolean) {
        settingsDataStore.edit { preferences ->
            preferences[Keys.PIP_IS_ENABLED] = enable
        }
    }

    override suspend fun setAutoKeyboard(autoKeyboard: Boolean) {
        settingsDataStore.edit { preferences ->
            preferences[Keys.AUTO_KEYBOARD] = autoKeyboard
        }
    }

}