package com.mskd.flux.features.player.data.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mskd.flux.features.player.domain.datastore.PlayerDataStore
import com.mskd.flux.features.player.domain.model.DecoderMode
import com.mskd.flux.features.player.domain.model.ScreenFormat
import com.mskd.flux.features.player.domain.model.toStoredOrder
import com.mskd.flux.system.systemLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map

class PlayerDataStoreImpl(
    private val playerDataStore: DataStore<Preferences>,
) : PlayerDataStore {

    object Keys {
        val PLAYER_REWIND = intPreferencesKey("player_rewind")
        val PLAYER_FORWARD = intPreferencesKey("player_forward")
        val SUBTITLES_LANGUAGE = stringPreferencesKey("subtitles_language")
        val SUBTITLES_ENABLED = booleanPreferencesKey("subtitles_enabled")
        val AUDIO_LANGUAGE = stringPreferencesKey("audio_language")
        val EXTERNAL_PLAYER = booleanPreferencesKey("external_player")
        val PIP_IS_ENABLED = booleanPreferencesKey("pip_is_enabled")
        val AUTO_PLAY_NEXT_EPISODE = booleanPreferencesKey("auto_play_next_episode")
        val AUTO_PLAY_COUNTDOWN = intPreferencesKey("auto_play_countdown")
        val WAVE_PROGRESS = booleanPreferencesKey("wave_progress")
        val SCREEN_FORMAT = stringPreferencesKey("screen_format")
        val DECODER_ORDER = stringPreferencesKey("decoder_order")
        val BRIGHTNESS = intPreferencesKey("brightness")
    }

    override val flow: Flow<PlayerDataStore.State> = playerDataStore.data
        .catch { exception -> if (exception is IOException) emit(emptyPreferences()) else throw exception }
        .map { preferences ->
            PlayerDataStore.State(
                rewindValue = preferences[Keys.PLAYER_REWIND] ?: 10,
                forwardValue = preferences[Keys.PLAYER_FORWARD] ?: 10,
                subtitlesLanguage = preferences[Keys.SUBTITLES_LANGUAGE] ?: systemLanguage(),
                subtitlesEnabled = preferences[Keys.SUBTITLES_ENABLED] ?: true,
                audioLanguage = preferences[Keys.AUDIO_LANGUAGE] ?: systemLanguage(),
                externalPlayer = preferences[Keys.EXTERNAL_PLAYER] ?: false,
                pipIsEnabled = preferences[Keys.PIP_IS_ENABLED] ?: true,
                autoPlayNextEpisode = preferences[Keys.AUTO_PLAY_NEXT_EPISODE] ?: true,
                autoPlayCountdown = preferences[Keys.AUTO_PLAY_COUNTDOWN] ?: 10,
                waveProgress = preferences[Keys.WAVE_PROGRESS] ?: true,
                screenFormat = ScreenFormat.fromName(preferences[Keys.SCREEN_FORMAT]),
                decoderOrder = DecoderMode.orderFrom(preferences[Keys.DECODER_ORDER]),
                brightness = preferences[Keys.BRIGHTNESS]?.coerceIn(1, 100),
            )
        }

    override suspend fun setRewindValue(value: Int) {
        playerDataStore.edit { it[Keys.PLAYER_REWIND] = value }
    }

    override suspend fun setForwardValue(value: Int) {
        playerDataStore.edit { it[Keys.PLAYER_FORWARD] = value }
    }

    override suspend fun setSubtitlesLanguage(language: String) {
        playerDataStore.edit { it[Keys.SUBTITLES_LANGUAGE] = language }
    }

    override suspend fun setSubtitlesEnabled(enabled: Boolean) {
        playerDataStore.edit { it[Keys.SUBTITLES_ENABLED] = enabled }
    }

    override suspend fun setAudioLanguage(language: String) {
        playerDataStore.edit { it[Keys.AUDIO_LANGUAGE] = language }
    }

    override suspend fun setExternalPlayer(useExternalPlayer: Boolean) {
        playerDataStore.edit { it[Keys.EXTERNAL_PLAYER] = useExternalPlayer }
    }

    override suspend fun externalPlayerIsEnabled(): Boolean {
        return flow.firstOrNull()?.externalPlayer ?: false
    }

    override suspend fun setEnablePip(enable: Boolean) {
        playerDataStore.edit { it[Keys.PIP_IS_ENABLED] = enable }
    }

    override suspend fun setAutoPlayNextEpisode(enabled: Boolean) {
        playerDataStore.edit { it[Keys.AUTO_PLAY_NEXT_EPISODE] = enabled }
    }

    override suspend fun setAutoPlayCountdown(seconds: Int) {
        playerDataStore.edit { it[Keys.AUTO_PLAY_COUNTDOWN] = seconds }
    }

    override suspend fun setWaveProgress(waveProgress: Boolean) {
        playerDataStore.edit { it[Keys.WAVE_PROGRESS] = waveProgress }
    }

    override suspend fun setScreenFormat(screenFormat: ScreenFormat) {
        playerDataStore.edit { it[Keys.SCREEN_FORMAT] = screenFormat.name }
    }

    override suspend fun setDecoderOrder(order: List<DecoderMode>) {
        playerDataStore.edit { it[Keys.DECODER_ORDER] = order.toStoredOrder() }
    }

    override suspend fun setBrightness(percent: Int) {
        playerDataStore.edit { it[Keys.BRIGHTNESS] = percent.coerceIn(1, 100) }
    }

}
