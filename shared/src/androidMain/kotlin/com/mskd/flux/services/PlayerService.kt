package com.mskd.flux.services

import android.app.ForegroundServiceStartNotAllowedException
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.os.bundleOf
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.ParserException
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlaybackException
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.source.UnrecognizedInputFormatException
import androidx.media3.session.DefaultMediaNotificationProvider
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
import com.mskd.flux.features.player.data.recovery.PlaybackSourceCapabilities
import com.mskd.flux.features.player.data.recovery.RecoveryAction
import com.mskd.flux.features.player.data.recovery.VideoPipeline
import com.mskd.flux.features.player.data.recovery.hasUnplayableVideo
import com.mskd.flux.features.player.data.recovery.startingVideoPipeline
import com.mskd.flux.features.player.data.source.chosenDecoderMode
import com.mskd.flux.features.player.data.source.playbackSourceCapabilities
import com.mskd.flux.features.player.data.source.withFfmpegExtraction
import com.mskd.flux.features.player.domain.manager.SeekPrecision
import com.mskd.flux.features.player.domain.model.DecoderMode
import com.mskd.flux.report.Trace
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.DecoderManager
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.DecoderMode as NextLibDecoderMode
import io.github.anilbeesetti.nextlib.media3ext.renderer.subtitleDelayMilliseconds
import org.koin.core.scope.Scope
import org.koin.mp.KoinPlatformTools

@OptIn(UnstableApi::class)
class PlayerService : MediaSessionService() {

    companion object {
        private const val TAG = "PlayerService"
        private const val ACTION_SET_SEEK_PRECISION = "com.mskd.flux.SET_SEEK_PRECISION"
        private const val EXTRA_FAST = "fast"
        private const val ACTION_SET_SUBTITLE_DELAY = "com.mskd.flux.SET_SUBTITLE_DELAY"
        private const val EXTRA_DELAY_MS = "delayMs"
        private const val ACTION_SET_DECODER_MODE = "com.mskd.flux.SET_DECODER_MODE"
        // In the session extras the mode in use, in the switch command the mode asked for
        private const val EXTRA_DECODER_MODE_IN_USE = "decoderMode"
        private const val EXTRA_REQUESTED_DECODER_MODE = "requestedDecoderMode"
        private const val FOREGROUND_SERVICE_TIMEOUT_MS = 30_000L
        private const val SHUTDOWN_GUARD_NOTIFICATION_ID = 20939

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

        fun setDecoderModeCommand(mode: DecoderMode): SessionCommand =
            SessionCommand(ACTION_SET_DECODER_MODE, bundleOf(EXTRA_REQUESTED_DECODER_MODE to mode.name))

        /** The Decoder mode in use, read from the session extras. */
        fun decoderModeFrom(extras: Bundle): DecoderMode =
            DecoderMode.fromName(extras.getString(EXTRA_DECODER_MODE_IN_USE))
    }

    private class ActiveSession(
        val scope: Scope,
        val player: Player,
        val decoderManager: DecoderManager,
        /** False when [decoderManager] could not be attached: every selection would then throw. */
        val canSelectDecoder: Boolean,
        val recoveryCoordinator: PlaybackRecoveryCoordinator,
        val mediaSession: MediaSession,
    )

    private var activeSession: ActiveSession? = null
    private var sessionGeneration = 0
    private var hasHandledStartCommand = false
    private var isInternalSourceReload = false

    private val serviceListener = object : Listener {
        override fun onForegroundServiceStartNotAllowedException() {
            Trace.error(TAG, "Foreground service start not allowed by system")
            if (PlayerServicePolicy.shouldStopOnForegroundStartNotAllowed(
                    isPlaybackOngoing = isPlaybackOngoing,
                    hasInternalAppController = hasInternalAppController(),
                )
            ) {
                stopAndReleaseSession()
            }
        }
    }

    private val recoveryListener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT) return
            if (isInternalSourceReload) {
                isInternalSourceReload = false
                return
            }
            val session = activeSession ?: return
            // Null when the playlist is cleared: there is nothing to play yet
            val item = mediaItem ?: return
            session.recoveryCoordinator.onMediaChanged(
                chosenMode = item.chosenDecoderMode(),
                capabilities = capabilitiesOf(item),
            )
            publishDecoderMode(session)
            selectVideoDecoder(session, session.recoveryCoordinator.currentVideoMode)
            try {
                session.decoderManager.selectAudioDecoder(NextLibDecoderMode.SYSTEM)
            } catch (e: Exception) {
                Trace.error(TAG, "Failed to reset the audio decoder on Media transition", e)
            }
        }

        // A video the mode cannot play raises no error: only the Tracks tell
        override fun onTracksChanged(tracks: Tracks) {
            val session = activeSession ?: return
            val exoPlayer = session.player as? ExoPlayer ?: return
            val currentItem = exoPlayer.currentMediaItem ?: return
            // The player's Tracks rather than the argument: a restart made earlier in the same batch of
            // events has cleared them, while the argument still describes the attempt being left
            val action = session.recoveryCoordinator.onTracksChanged(
                hasUnplayableVideo = exoPlayer.currentTracks.hasUnplayableVideo(),
                positionMs = exoPlayer.currentPosition,
                capabilities = capabilitiesOf(currentItem),
            ) ?: return

            try {
                fallBackVideo(session, exoPlayer, currentItem, action, cause = "unplayable video")
            } catch (e: Exception) {
                Trace.error(TAG, "Service recovery failed", e)
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val session = activeSession ?: return
            val exoPlayer = session.player as? ExoPlayer ?: return
            val currentItem = exoPlayer.currentMediaItem ?: return
            val kind = classifyFailure(exoPlayer = exoPlayer, currentItem = currentItem, error = error)
            val action = session.recoveryCoordinator.onFailure(
                kind = kind,
                positionMs = exoPlayer.currentPosition,
                capabilities = capabilitiesOf(currentItem),
            ) ?: return

            applyRecoveryAction(
                session = session,
                exoPlayer = exoPlayer,
                currentItem = currentItem,
                action = action,
                error = error,
            )
        }
    }

    private val mediaSessionCallback = object : MediaSession.Callback {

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
                        .add(SessionCommand(ACTION_SET_DECODER_MODE, Bundle.EMPTY))
                        .build()
                )
                .build()
        }

        // The reader must be on the item before it reaches the player, which builds its source at once
        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
        ): ListenableFuture<MutableList<MediaItem>> = super.onAddMediaItems(
            mediaSession,
            controller,
            mediaItems.map { it.withStartingReader() }.toMutableList(),
        )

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
            if (customCommand.customAction == ACTION_SET_DECODER_MODE) {
                val requested = customCommand.customExtras.getString(EXTRA_REQUESTED_DECODER_MODE)
                switchDecoderMode(DecoderMode.fromName(requested))
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }
            return super.onCustomCommand(session, controller, customCommand, args)
        }

        override fun onDisconnected(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ) {
            val disconnectedIsInternal = session.isInternalAppController(controller)
            val remainingInternal = session.connectedControllers.count {
                it != controller && session.isInternalAppController(it)
            }
            if (PlayerServicePolicy.shouldStopAfterDisconnect(
                    disconnectedIsInternalApp = disconnectedIsInternal,
                    remainingInternalAppControllers = remainingInternal,
                )
            ) {
                stopAndReleaseSession()
            }
        }
    }

    /** Every pipeline must be chosen from these, or the reader and the mode in use could disagree. */
    private fun capabilitiesOf(item: MediaItem): PlaybackSourceCapabilities = item.playbackSourceCapabilities(
        context = this,
        isSoftwareDecoderAvailable = activeSession?.canSelectDecoder ?: true,
    )

    private fun MediaItem.withStartingReader(): MediaItem =
        withReader(startingVideoPipeline(chosenDecoderMode(), capabilitiesOf(this)).reader)

    private fun MediaItem.withReader(reader: ExtractionReader): MediaItem =
        withFfmpegExtraction(reader == ExtractionReader.FFMPEG)

    private val DecoderMode.videoDecoder: NextLibDecoderMode
        get() = if (this == DecoderMode.SW) NextLibDecoderMode.FFMPEG else NextLibDecoderMode.SYSTEM

    /** Never throws, so that a restart under way always reaches its `prepare()`. */
    private fun selectVideoDecoder(session: ActiveSession, mode: DecoderMode) {
        // HW and HW+ then differ by their reader only, and SW is never chosen
        if (!session.canSelectDecoder) return
        try {
            session.decoderManager.selectVideoDecoder(mode.videoDecoder)
        } catch (e: Exception) {
            Trace.error(TAG, "Failed to select the video decoder of $mode", e)
        }
    }

    override fun onCreate() {
        super.onCreate()
        setShowNotificationForIdlePlayer(SHOW_NOTIFICATION_FOR_IDLE_PLAYER_NEVER)
        setForegroundServiceTimeoutMs(FOREGROUND_SERVICE_TIMEOUT_MS)
        setListener(serviceListener)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val isFirstStartWithoutSession = !hasHandledStartCommand && activeSession == null
        val result = super.onStartCommand(intent, flags, startId)
        hasHandledStartCommand = true

        val decision = PlayerServicePolicy.decideStartCommandGuard(
            isNullIntent = intent == null,
            action = intent?.action,
            hasMedia3SelfIntentUid = intent?.hasExtra(PlayerServicePolicy.EXTRA_MEDIA3_SELF_INTENT_UID) == true,
            isFirstStartWithoutSession = isFirstStartWithoutSession,
            isPlaybackOngoing = isPlaybackOngoing,
            hasActiveMedia = hasActiveMedia(),
            hasInternalAppController = hasInternalAppController(),
        )

        return when (decision) {
            StartCommandGuardDecision.NONE -> result
            StartCommandGuardDecision.SATISFY_FGS_AND_KEEP_BOUND -> {
                satisfyForegroundContract()
                result
            }
            StartCommandGuardDecision.SATISFY_FGS_AND_STOP -> {
                try {
                    satisfyForegroundContract()
                } finally {
                    stopAndReleaseSession()
                }
                START_NOT_STICKY
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        val controllerTypeHint =
            controllerInfo.connectionHints.getString(CONNECTION_HINT_KEY_CONTROLLER_INFO_TYPE)

        return when (
            PlayerServicePolicy.decideSessionAccess(
                controllerPackageName = controllerInfo.packageName,
                ownPackageName = packageName,
                controllerTypeHint = controllerTypeHint,
                hasActiveMedia = hasActiveMedia(),
            )
        ) {
            SessionAccessDecision.CREATE_OR_RETURN -> getOrCreateSession().mediaSession
            SessionAccessDecision.RETURN_EXISTING_ONLY -> activeSession?.mediaSession
            SessionAccessDecision.REJECT -> null
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        stopAndReleaseSession()
    }

    override fun onDestroy() {
        releaseActiveSession()
        super.onDestroy()
    }

    private fun getOrCreateSession(): ActiveSession {
        activeSession?.let { return it }

        val scope = KoinPlatformTools.defaultContext().get().createScope(
            scopeId = "${this}@${++sessionGeneration}",
            qualifier = QualifiersAndroid.PLAYER_SERVICE_SCOPE,
        )
        val player: Player = scope.get()
        val decoderManager: DecoderManager = scope.get()
        val recoveryCoordinator: PlaybackRecoveryCoordinator = scope.get()
        // Building the player attached the manager, unless that failed: selecting the mode already
        // in place changes nothing and throws only in that case
        val canSelectDecoder = runCatching { decoderManager.selectVideoDecoder(NextLibDecoderMode.SYSTEM) }.isSuccess

        // Attach before MediaSession so synchronous recovery retries clear the error
        // before MediaSession propagates an unrecovered error to MediaController.
        player.addListener(recoveryListener)

        val intent = packageManager.getLaunchIntentForPackage(packageName)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(pendingIntent)
            .setCallback(mediaSessionCallback)
            .build()

        return ActiveSession(
            scope = scope,
            player = player,
            decoderManager = decoderManager,
            canSelectDecoder = canSelectDecoder,
            recoveryCoordinator = recoveryCoordinator,
            mediaSession = mediaSession,
        ).also { activeSession = it }
    }

    private fun hasActiveMedia(): Boolean =
        activeSession?.player?.currentTimeline?.isEmpty == false

    private fun MediaSession.isInternalAppController(controller: MediaSession.ControllerInfo): Boolean =
        controller.packageName == packageName && !isMediaNotificationController(controller)

    private fun hasInternalAppController(): Boolean {
        val session = activeSession?.mediaSession ?: return false
        return session.connectedControllers.any { session.isInternalAppController(it) }
    }

    private fun satisfyForegroundContract() {
        try {
            val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            val channelId = DefaultMediaNotificationProvider.DEFAULT_CHANNEL_ID
            if (notificationManager.getNotificationChannel(channelId) == null) {
                notificationManager.createNotificationChannel(
                    NotificationChannel(
                        channelId,
                        applicationInfo.loadLabel(packageManager),
                        NotificationManager.IMPORTANCE_LOW,
                    )
                )
            }

            val notification = NotificationCompat.Builder(this, channelId)
                .apply {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_DEFERRED)
                    }
                }
                .setOnlyAlertOnce(true)
                .setSmallIcon(androidx.media3.session.R.drawable.media3_notification_small_icon)
                .setVisibility(NotificationCompat.VISIBILITY_SECRET)
                .setOngoing(false)
                .build()

            ServiceCompat.startForeground(
                this,
                SHUTDOWN_GUARD_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
            )
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        } catch (e: IllegalStateException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is ForegroundServiceStartNotAllowedException) {
                Trace.error(TAG, "Foreground service start not allowed during guard", e)
            } else {
                throw e
            }
        }
    }

    private fun stopAndReleaseSession() {
        pauseAllPlayersAndStopSelf()
        releaseActiveSession()
    }

    private fun releaseActiveSession() {
        val current = activeSession ?: return
        activeSession = null
        current.player.removeListener(recoveryListener)
        if (isSessionAdded(current.mediaSession)) {
            removeSession(current.mediaSession)
        }
        // nextlib requires detaching the manager before releasing its player.
        detachDecoderManager(current.decoderManager)
        current.player.release()
        current.mediaSession.release()
        current.scope.close()
    }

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

    private fun applyRecoveryAction(
        session: ActiveSession,
        exoPlayer: ExoPlayer,
        currentItem: MediaItem,
        action: RecoveryAction,
        error: PlaybackException,
    ) {
        try {
            when (action) {
                is RecoveryAction.RetryVideo ->
                    fallBackVideo(session, exoPlayer, currentItem, action, cause = error.errorCodeName)

                is RecoveryAction.RetryAudio -> {
                    val resumePosition = resumePosition(exoPlayer, action)
                    val shouldPlay = exoPlayer.playWhenReady
                    val targetDecoder = if (action.mode == AudioPlaybackMode.SW) NextLibDecoderMode.FFMPEG else NextLibDecoderMode.SYSTEM
                    session.decoderManager.selectAudioDecoder(targetDecoder)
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

    private fun resumePosition(exoPlayer: ExoPlayer, action: RecoveryAction): Long =
        if (action.restartFromStart) 0L else exoPlayer.currentPosition.coerceAtLeast(0L)

    /** An automatic switch to the next video pipeline: the saved mode and the failure history stay. */
    private fun fallBackVideo(
        session: ActiveSession,
        exoPlayer: ExoPlayer,
        currentItem: MediaItem,
        action: RecoveryAction.RetryVideo,
        cause: String,
    ) {
        val positionMs = resumePosition(exoPlayer, action)
        restartVideo(session, exoPlayer, currentItem, VideoPipeline(action.mode, action.reader), positionMs)
        Trace.info(TAG, "Recovered from $cause via video=${action.mode} reader=${action.reader} at $positionMs ms")
    }

    /** The viewer's switch of the loaded Media, at the exact position, with play or pause kept. */
    private fun switchDecoderMode(mode: DecoderMode) {
        val session = activeSession ?: return
        val exoPlayer = session.player as? ExoPlayer ?: return
        // With nothing loaded, preparing the empty playlist would report the end of playback
        val currentItem = exoPlayer.currentMediaItem ?: return
        if (mode == session.recoveryCoordinator.currentVideoMode) return
        // Playback goes on as it is rather than restarting in a mode that was not asked for
        if (mode == DecoderMode.SW && !session.canSelectDecoder) return

        try {
            val positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            val pipeline = session.recoveryCoordinator.onViewerSwitch(
                chosenMode = mode,
                capabilities = capabilitiesOf(currentItem),
            )
            restartVideo(session, exoPlayer, currentItem, pipeline, positionMs)
            Trace.info(TAG, "Switched to video=${pipeline.mode} reader=${pipeline.reader} at $positionMs ms")
        } catch (e: Exception) {
            Trace.error(TAG, "Failed to switch Decoder mode", e)
        }
    }

    /**
     * Stops the player, then prepares [currentItem] again with [pipeline] from [positionMs], keeping play
     * or pause. The item is reloaded even when the reader is unchanged: a stopped player keeps its Track
     * selection, and could report the one of the attempt being left as the new one.
     */
    private fun restartVideo(
        session: ActiveSession,
        exoPlayer: ExoPlayer,
        currentItem: MediaItem,
        pipeline: VideoPipeline,
        positionMs: Long,
    ) {
        // Before the decoder changes, or the running player would select Tracks again for the attempt being
        // left. A position set on a stopped player is also exact, whatever its seek parameters.
        exoPlayer.stop()
        selectVideoDecoder(session, pipeline.mode)

        isInternalSourceReload = true
        exoPlayer.setMediaItem(currentItem.withReader(pipeline.reader), positionMs)
        exoPlayer.prepare()
        publishDecoderMode(session)
    }

    private fun publishDecoderMode(session: ActiveSession) {
        val modeInUse = session.recoveryCoordinator.currentVideoMode
        session.mediaSession.setSessionExtras(bundleOf(EXTRA_DECODER_MODE_IN_USE to modeInUse.name))
    }

    private fun detachDecoderManager(decoderManager: DecoderManager) {
        try {
            decoderManager.detach()
        } catch (e: Exception) {
            Trace.error(TAG, "Failed to detach DecoderManager", e)
        }
    }
}
