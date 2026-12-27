package com.mskd.flux.features.player.domain.usecase

import com.mskd.flux.core.model.player.PlayerTrack
import com.mskd.flux.features.player.domain.datastore.PlayerDataStore
import kotlinx.coroutines.flow.first

class SaveTrackLanguageUseCase(
    private val playerDataStore: PlayerDataStore
) {

    private companion object {
        const val TAG = "SaveTrackLanguageUseCase"
    }

    suspend operator fun invoke(track: PlayerTrack) {

        if (track == PlayerTrack.NO_SUBTITLES) {
            playerDataStore.setSubtitlesEnabled(false) // Keep the saved language
            return
        }

        val language = track.language ?: return // Nothing to save

        when (track.type) {
            PlayerTrack.Type.SUBTITLES -> {
                playerDataStore.setSubtitlesEnabled(true)
                playerDataStore.setSubtitlesLanguage(language)
            }
            PlayerTrack.Type.AUDIO -> playerDataStore.setAudioLanguage(language)
        }

    }

    suspend fun getSubtitlesLanguage(): String = playerDataStore.flow.first().subtitlesLanguage

    suspend fun subtitlesEnabled(): Boolean = playerDataStore.flow.first().subtitlesEnabled

    suspend fun getAudioLanguage(): String = playerDataStore.flow.first().audioLanguage

}