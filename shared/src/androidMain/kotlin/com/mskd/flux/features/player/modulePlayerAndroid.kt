@file:OptIn(androidx.media3.common.util.UnstableApi::class)
package com.mskd.flux.features.player

import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.mp4.Mp4Extractor
import com.mskd.flux.di.QualifiersAndroid
import com.mskd.flux.features.player.data.PipIsEnabledUseCase
import com.mskd.flux.features.player.data.manager.AndroidPlayerManager
import com.mskd.flux.features.player.data.manager.DecoderManagerHolder
import com.mskd.flux.features.player.data.usecase.AndroidGetChaptersUseCase
import com.mskd.flux.features.player.data.usecase.AndroidPipIsEnabledUseCase
import com.mskd.flux.features.player.domain.manager.PlayerManager
import com.mskd.flux.features.player.domain.usecase.GetChaptersUseCase
import com.mskd.flux.features.player.presentation.PlayerViewModel
import com.mskd.flux.report.Trace
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.DecoderManager
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.FfmpegSubtitleExtractorsFactory
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.NextRenderersFactory
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.withFfmpegSubtitles
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

private const val TAG = "modulePlayerAndroid"

val modulePlayerAndroid = module {

    // Publishes the DecoderManager of the running PlayerService to AndroidPlayerManager,
    // which is created outside of the service scope but needs the manager to run
    // runtime decoder recovery. Cleared by the service on destroy.
    single { DecoderManagerHolder() }

    scope(QualifiersAndroid.PLAYER_SERVICE_SCOPE) {

        // One manager per player: NextRenderersFactory can only wrap a single renderer set,
        // so a manager must never outlive its ExoPlayer. Scoping it with the service gives
        // every service restart a fresh manager and controller instead of a shared,
        // already-used one (which is what crashed on service restart).
        scoped<DecoderManager> { DecoderManager() }

        scoped<Player> {
            val context = androidContext()
            val decoderManager = get<DecoderManager>()

            val dataSourceFactory = DefaultDataSource.Factory(context)

            val extractorsFactory = FfmpegSubtitleExtractorsFactory(
                delegate = DefaultExtractorsFactory()
                    .setMp4ExtractorFlags(Mp4Extractor.FLAG_WORKAROUND_IGNORE_EDIT_LISTS)
            )

            val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory, extractorsFactory)
                .withFfmpegSubtitles(dataSourceFactory)

            ExoPlayer.Builder(context)
                .setAudioAttributes(AudioAttributes.DEFAULT, true)
                .setHandleAudioBecomingNoisy(true)
                .setMediaSourceFactory(mediaSourceFactory)
                .setRenderersFactory(
                    // setDecoderManager enables FFmpeg extension renderers at normal
                    // priority (ON) and MediaCodec initialization fallback.
                    NextRenderersFactory(context).setDecoderManager(decoderManager)
                )
                .build()
                .apply {
                    //playWhenReady = true
                    setSeekParameters(SeekParameters.CLOSEST_SYNC)
                }
                .also { player ->
                    try {
                        // The manager is scoped with this player, so this runs exactly once
                        // per service instance; detach() stays as an idempotent safety net.
                        decoderManager.detach()
                        // Must be attached before any prepare. The scope is injected from
                        // PlayerService.onCreate on the main (application) thread.
                        decoderManager.attach(player)
                    } catch (e: Exception) {
                        // Keep playback working without runtime decoder recovery
                        // rather than failing the player build.
                        Trace.error(TAG, "Failed to attach DecoderManager", e)
                    }
                }
        }
    }

    single<PlayerManager<Player>> {
        AndroidPlayerManager(
            context = androidContext(),
            saveTrackLanguageUseCase = get(),
            decoderManagerHolder = get()
        )
    }

    viewModel { params ->
        PlayerViewModel<Player>(
            params = params.get(),
            observeArtworkUseCase = get(),
            settingsDataStore = get(),
            subtitlesDataStore = get(),
            playerManager = get(),
            pipIsEnabledUseCase = get(),
            progressTracker = get(),
            getSubtitlesUseCase = get(),
            saveTrackLanguageUseCase = get(),
            getChaptersUseCase = get(),
        )
    }

    single<PipIsEnabledUseCase> {
        AndroidPipIsEnabledUseCase(
            context = androidContext(),
            settingsDataStore = get()
        )
    }

    single<GetChaptersUseCase> {
        AndroidGetChaptersUseCase(
            context = androidContext(),
        )
    }

}