package com.mskd.flux.services

import android.app.PendingIntent
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.core.os.bundleOf
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.ParserException
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlaybackException
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.source.UnrecognizedInputFormatException
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.mskd.flux.di.QualifiersAndroid
import com.mskd.flux.features.player.data.recovery.AudioPlaybackMode
import com.mskd.flux.features.player.data.recovery.ExtractionReader
import com.mskd.flux.features.player.data.recovery.PlaybackFailureKind
import com.mskd.flux.features.player.data.recovery.PlaybackRecoveryCoordinator
import com.mskd.flux.features.player.data.recovery.RecoveryAction
import com.mskd.flux.features.player.data.recovery.VideoPlaybackMode
import com.mskd.flux.features.player.data.source.playbackSourceCapabilities
import com.mskd.flux.features.player.data.source.usesFfmpegExtraction
import com.mskd.flux.features.player.data.source.withFfmpegExtraction
import com.mskd.flux.features.player.domain.manager.SeekPrecision
import com.mskd.flux.report.Trace
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.DecoderManager
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.DecoderMode
import io.github.anilbeesetti.nextlib.media3ext.renderer.subtitleDelayMilliseconds
import org.koin.android.scope.AndroidScopeComponent
import org.koin.core.scope.Scope
import org.koin.mp.KoinPlatformTools

class PlayerService : MediaSessionService(), AndroidScopeComponent {

    companion object {
        private const val TAG = "PlayerService"
        private const val ACTION_SET_SEEK_PRECISION = "com.mskd.flux.SET_SEEK_PRECISION"
        private const val EXTRA_FAST = "fast"
        private const val ACTION_SET_SUBTITLE_DELAY = "com.mskd.flux.SET_SUBTITLE_DELAY"
        private const val EXTRA_DELAY_MS = "delayMs"

        private val DECODER_ERROR_CODES = setOf(
            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
            PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED,
            PlaybackException.ERROR_CODE_DECODING_FAILED,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
            PlaybackException.ERROR_CODE_DECODING_RESOURCES_RECLAIMED,
        )

        fun setSeekPrecisionCommand(precision: SeekPrecision): SessionCommand =
            SessionCommand(ACTION_SET_SEEK_PRECISION, bundleOf(EXTRA_FAST to (precision == SeekPrecision.FAST)))

        fun setSubtitleDelayCommand(delayMs: Long): SessionCommand =
            SessionCommand(ACTION_SET_SUBTITLE_DELAY, bundleOf(EXTRA_DELAY_MS to delayMs))
    }

    override val scope: Scope by lazy {
        KoinPlatformTools.defaultContext().get().createScope(
            scopeId = this.toString(),
            qualifier = QualifiersAndroid.PLAYER_SERVICE_SCOPE
        )
    }

    val player: Player by scope.inject()

    private val decoderManager: DecoderManager by lazy { scope.get() }
    private val recoveryCoordinator: PlaybackRecoveryCoordinator by lazy { scope.get() }

    private var mediaSession: MediaSession? = null
    private var isInternalSourceReload = false

    @OptIn(UnstableApi::class)
    private val recoveryListener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT) return
            if (isInternalSourceReload) {
                isInternalSourceReload = false
                return
            }
            recoveryCoordinator.onMediaChanged()
            try {
                decoderManager.selectVideoDecoder(DecoderMode.SYSTEM)
                decoderManager.selectAudioDecoder(DecoderMode.SYSTEM)
            } catch (e: Exception) {
                Trace.error(TAG, "Failed to reset decoder modes on Media transition", e)
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val exoPlayer = player as? ExoPlayer ?: return
            val currentItem = exoPlayer.currentMediaItem ?: return
            val kind = classifyFailure(exoPlayer = exoPlayer, currentItem = currentItem, error = error)
            val action = recoveryCoordinator.onFailure(
                kind = kind,
                positionMs = exoPlayer.currentPosition,
                capabilities = currentItem.playbackSourceCapabilities(this@PlayerService),
            ) ?: return

            applyRecoveryAction(exoPlayer = exoPlayer, currentItem = currentItem, action = action, error = error)
        }
    }

    private val mediaSessionCallback = object : MediaSession.Callback {

        @OptIn(UnstableApi::class)
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {

            val playerCommands = Player.Commands.Builder()
                .addAllCommands()
                .remove(Player.COMMAND_SEEK_FORWARD)
                .remove(Player.COMMAND_SEEK_BACK)
                .remove(Player.COMMAND_SEEK_TO_NEXT)
                .remove(Player.COMMAND_SEEK_TO_PREVIOUS)
                .build()

            return MediaSession.ConnectionResult.AcceptedResultBuilder()
                .setAvailablePlayerCommands(playerCommands)
                .setAvailableSessionCommands(
                    MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS.buildUpon()
                        .add(SessionCommand(ACTION_SET_SEEK_PRECISION, Bundle.EMPTY))
                        .add(SessionCommand(ACTION_SET_SUBTITLE_DELAY, Bundle.EMPTY))
                        .build()
                )
                .build()
        }

        @OptIn(UnstableApi::class)
        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle
        ): ListenableFuture<SessionResult> {
            if (customCommand.customAction == ACTION_SET_SEEK_PRECISION) {
                val fast = customCommand.customExtras.getBoolean(EXTRA_FAST)
                (session.player as? ExoPlayer)?.setSeekParameters(
                    if (fast) SeekParameters.CLOSEST_SYNC else SeekParameters.EXACT
                )
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }
            if (customCommand.customAction == ACTION_SET_SUBTITLE_DELAY) {
                val delayMs = customCommand.customExtras.getLong(EXTRA_DELAY_MS)
                (session.player as? ExoPlayer)?.subtitleDelayMilliseconds = delayMs
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }
            return super.onCustomCommand(session, controller, customCommand, args)
        }
    }

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()

        // Attach before MediaSession so synchronous recovery retries clear the error
        // before MediaSession propagates an unrecovered error to MediaController.
        player.addListener(recoveryListener)

        val intent = packageManager.getLaunchIntentForPackage(packageName)
        val pendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(pendingIntent)
            .setCallback(mediaSessionCallback)
            .build()

    }

    override fun onGetSession(p0: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    @OptIn(UnstableApi::class)
    override fun onDestroy() {
        player.removeListener(recoveryListener)
        mediaSession?.run {
            // nextlib requires detaching the manager before releasing its player.
            detachDecoderManager()
            player.release()
            release()
            mediaSession = null
        }
        scope.close()
        super.onDestroy()
    }

    @OptIn(UnstableApi::class)
    private fun classifyFailure(
        exoPlayer: ExoPlayer,
        currentItem: MediaItem,
        error: PlaybackException,
    ): PlaybackFailureKind {
        val parserError = generateSequence<Throwable>(error) { it.cause }
            .filterIsInstance<ParserException>()
            .firstOrNull()
        if (parserError is UnrecognizedInputFormatException) {
            return if (parserError.uri == currentItem.localConfiguration?.uri) {
                PlaybackFailureKind.PRIMARY_PARSER
            } else {
                PlaybackFailureKind.OTHER
            }
        }
        if (error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED ||
            error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED
        ) {
            return PlaybackFailureKind.PRIMARY_PARSER
        }
        if (error.errorCode in DECODER_ERROR_CODES) {
            return if (error is ExoPlaybackException && error.type == ExoPlaybackException.TYPE_RENDERER) {
                when (exoPlayer.getRendererType(error.rendererIndex)) {
                    C.TRACK_TYPE_VIDEO -> PlaybackFailureKind.VIDEO_DECODER
                    C.TRACK_TYPE_AUDIO -> PlaybackFailureKind.AUDIO_DECODER
                    else -> PlaybackFailureKind.OTHER
                }
            } else {
                PlaybackFailureKind.VIDEO_DECODER
            }
        }
        return PlaybackFailureKind.OTHER
    }

    @OptIn(UnstableApi::class)
    private fun applyRecoveryAction(
        exoPlayer: ExoPlayer,
        currentItem: MediaItem,
        action: RecoveryAction,
        error: PlaybackException,
    ) {
        try {
            val resumePosition = if (action.restartFromStart) 0L else exoPlayer.currentPosition.coerceAtLeast(0L)
            val shouldPlay = exoPlayer.playWhenReady

            when (action) {
                is RecoveryAction.RetryVideo -> {
                    val targetDecoder = if (action.mode == VideoPlaybackMode.SW) DecoderMode.FFMPEG else DecoderMode.SYSTEM
                    decoderManager.selectVideoDecoder(targetDecoder)

                    val needsFfmpegReader = action.reader == ExtractionReader.FFMPEG
                    if (currentItem.usesFfmpegExtraction() != needsFfmpegReader) {
                        isInternalSourceReload = true
                        exoPlayer.setMediaItem(currentItem.withFfmpegExtraction(needsFfmpegReader), resumePosition)
                    } else {
                        exoPlayer.seekTo(resumePosition)
                    }
                    exoPlayer.playWhenReady = shouldPlay
                    exoPlayer.prepare()
                    Trace.info(
                        TAG,
                        "Recovered from ${error.errorCodeName} via video=${action.mode} reader=${action.reader} at $resumePosition ms",
                    )
                }

                is RecoveryAction.RetryAudio -> {
                    val targetDecoder = if (action.mode == AudioPlaybackMode.SW) DecoderMode.FFMPEG else DecoderMode.SYSTEM
                    decoderManager.selectAudioDecoder(targetDecoder)
                    exoPlayer.seekTo(resumePosition)
                    exoPlayer.playWhenReady = shouldPlay
                    exoPlayer.prepare()
                    Trace.info(
                        TAG,
                        "Recovered from ${error.errorCodeName} via audio=${action.mode} at $resumePosition ms",
                    )
                }
            }
        } catch (e: Exception) {
            Trace.error(TAG, "Service recovery failed", e)
        }
    }

    private fun detachDecoderManager() {
        try {
            scope.getOrNull<DecoderManager>()?.detach()
        } catch (e: Exception) {
            Trace.error(TAG, "Failed to detach DecoderManager", e)
        }
    }
}