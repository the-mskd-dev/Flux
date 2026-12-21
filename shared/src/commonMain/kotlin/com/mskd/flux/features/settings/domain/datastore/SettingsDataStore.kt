package com.mskd.flux.features.settings.domain.datastore

import com.mskd.flux.core.model.language.Language
import com.mskd.flux.system.systemLanguage
import kotlinx.coroutines.flow.Flow

interface SettingsDataStore {

    val flow: Flow<State>

    suspend fun setPlayerRewindValue(value: Int)

    suspend fun setPlayerForwardValue(value: Int)

    suspend fun setDataLanguage(language: Language?)

    suspend fun setSubtitlesLanguage(language: String)

    suspend fun setSubtitlesEnabled(enabled: Boolean)

    suspend fun setAudioLanguage(language: String)

    suspend fun setExternalPlayer(useExternalPlayer: Boolean)
    suspend fun externalPlayerIsEnabled() : Boolean

    suspend fun setEnablePip(enable: Boolean)

    suspend fun setAutoKeyboard(autoKeyboard: Boolean)

    suspend fun getDataLanguage() : String

    suspend fun setSystemFolders(enabled: Boolean)

    suspend fun setBlurSpoilers(enabled: Boolean)

    suspend fun setAutoPlayNextEpisode(enabled: Boolean)

    suspend fun setAutoPlayCountdown(seconds: Int)


    data class State(
        val playerRewindValue: Int = 10,
        val playerForwardValue: Int = 10,
        val subtitlesLanguage: String = systemLanguage(),
        val subtitlesEnabled: Boolean = true,
        val audioLanguage: String = systemLanguage(),
        val externalPlayer: Boolean = false,
        val pipIsEnabled: Boolean = true,
        val autoKeyboard: Boolean = true,
        val dataLanguage: Language? = null,
        val systemFoldersEnabled: Boolean = true,
        val blurSpoilers: Boolean = false,
        val autoPlayNextEpisode: Boolean = true,
        val autoPlayCountdown: Int = 10,
    )

}