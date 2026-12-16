package com.mskd.flux.features.player.domain.datastore

import com.mskd.flux.features.player.domain.model.SubtitleStyle
import kotlinx.coroutines.flow.Flow

interface SubtitlesDataStore {

    val flow: Flow<SubtitleStyle>

    suspend fun setSizePercent(sizePercent: Int)

    suspend fun setBackgroundOpacityPercent(opacityPercent: Int)

    suspend fun reset()

}
