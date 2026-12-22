package com.mskd.flux.features.player

import com.mskd.flux.di.Qualifiers
import com.mskd.flux.features.player.data.PendingLaunchStoreImpl
import com.mskd.flux.features.player.data.datastore.PlayerDataStoreImpl
import com.mskd.flux.features.player.data.datastore.SubtitlesDataStoreImpl
import com.mskd.flux.features.player.domain.datastore.PlayerDataStore
import com.mskd.flux.features.player.domain.datastore.SubtitlesDataStore
import com.mskd.flux.features.player.domain.playback.PendingLaunchStore
import com.mskd.flux.features.player.domain.playback.PlaybackLaunch
import com.mskd.flux.features.player.domain.usecase.SaveTrackLanguageUseCase
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val modulePlayer = module {

    single<PendingLaunchStore> { PendingLaunchStoreImpl(dataStore = get(Qualifiers.PLAYBACK_DATASTORE)) }
    single<PlayerDataStore> { PlayerDataStoreImpl(playerDataStore = get(Qualifiers.PLAYER_DATASTORE)) }
    single<SubtitlesDataStore> { SubtitlesDataStoreImpl(subtitlesDataStore = get(Qualifiers.SUBTITLES_DATASTORE)) }
    singleOf(::PlaybackLaunch)
    singleOf(::SaveTrackLanguageUseCase)

}