package com.mskd.flux.features.player.domain.datastore

import com.mskd.flux.features.player.domain.model.DecoderMode
import com.mskd.flux.features.player.domain.model.ScreenFormat
import com.mskd.flux.system.systemLanguage
import kotlinx.coroutines.flow.Flow

interface PlayerDataStore {

    val flow: Flow<State>

    suspend fun setRewindValue(value: Int)

    suspend fun setForwardValue(value: Int)

    suspend fun setSubtitlesLanguage(language: String)

    suspend fun setSubtitlesEnabled(enabled: Boolean)

    suspend fun setAudioLanguage(language: String)

    suspend fun setExternalPlayer(useExternalPlayer: Boolean)

    suspend fun externalPlayerIsEnabled(): Boolean

    suspend fun setEnablePip(enable: Boolean)

    suspend fun setAutoPlayNextEpisode(enabled: Boolean)

    suspend fun setAutoPlayCountdown(seconds: Int)

    suspend fun setWaveProgress(waveProgress: Boolean)

    suspend fun setScreenFormat(screenFormat: ScreenFormat)

    suspend fun setDecoderOrder(order: List<DecoderMode>)

    suspend fun setBrightness(percent: Int)

    data class State(
        val rewindValue: Int = 10,
        val forwardValue: Int = 10,
        val subtitlesLanguage: String = systemLanguage(),
        val subtitlesEnabled: Boolean = true,
        val audioLanguage: String = systemLanguage(),
        val externalPlayer: Boolean = false,
        val pipIsEnabled: Boolean = true,
        val autoPlayNextEpisode: Boolean = true,
        val autoPlayCountdown: Int = 10,
        val waveProgress: Boolean = true,
        val screenFormat: ScreenFormat = ScreenFormat.FIT,
        val decoderOrder: List<DecoderMode> = DecoderMode.entries,
        val brightness: Int? = null,
    )

}
