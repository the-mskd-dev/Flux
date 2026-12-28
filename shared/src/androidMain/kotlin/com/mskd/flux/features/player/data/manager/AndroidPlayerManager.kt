package com.mskd.flux.features.player.data.manager

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.mskd.flux.core.model.artwork.Episode
import com.mskd.flux.core.model.artwork.Media
import com.mskd.flux.core.model.player.PlayerTrack
import com.mskd.flux.features.files.domain.model.ExternalSubtitle
import com.mskd.flux.features.player.data.mapper.toSubtitleCue
import com.mskd.flux.features.player.data.source.withChosenDecoderMode
import com.mskd.flux.features.player.domain.manager.PlayerManager
import com.mskd.flux.features.player.domain.manager.SeekPrecision
import com.mskd.flux.features.player.domain.model.DecoderMode
import com.mskd.flux.features.player.domain.model.MediaInfo
import com.mskd.flux.features.player.domain.model.SubtitleCue
import com.mskd.flux.features.player.domain.selection.ExternalSubtitleTrackId
import com.mskd.flux.features.player.domain.selection.SubtitleSelection
import com.mskd.flux.features.player.domain.selection.SubtitleSelectionPolicy
import com.mskd.flux.features.player.domain.selection.SubtitleTrackDescription
import com.mskd.flux.features.player.domain.selection.SubtitleTrackFormat
import com.mskd.flux.features.player.domain.usecase.SaveTrackLanguageUseCase
import com.mskd.flux.report.Trace
import com.mskd.flux.services.PlayerService
import com.mskd.flux.utils.extensions.tmdbImage
import com.mskd.flux.utils.extensions.uppercaseFirstLetter
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.external_subtitle
import flux.shared.generated.resources.season_and_episode
import flux.shared.generated.resources.track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

@OptIn(UnstableApi::class)
class AndroidPlayerManager(
    private val context: Context,
    private val saveTrackLanguageUseCase: SaveTrackLanguageUseCase,
) : Player.Listener, MediaController.Listener, PlayerManager<Player> {

    private companion object {
        const val TAG = "AndroidPlayerManager"
    }

    //region State

    private val _state = MutableStateFlow<PlayerManager.State<Player>>(PlayerManager.State.Idle)
    override val flow: Flow<PlayerManager.State<Player>> = _state.asStateFlow()
    private val readyState get() = _state.value as? PlayerManager.State.Ready<Player>

    private val _subtitles = MutableStateFlow<List<SubtitleCue>>(emptyList())
    override val subtitles: Flow<List<SubtitleCue>> = _subtitles.asStateFlow()

    private val _progress = MutableStateFlow(0L)
    override val progress: Flow<Long> = _progress.asStateFlow()

    //endregion

    //region Variables

    private var controllerFuture: ListenableFuture<MediaController>? = null

    private var lastSeekPrecision = SeekPrecision.FAST

    private var currentMediaId: Long = -1L
    private var currentSessionId: String? = null

    /** Resolved once in [playMedia] (suspending) so [onTracksChanged] never blocks the main thread. */
    private var defaultTrackLabel: String? = null
    private var externalTrackLabel: String? = null

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var progressJob: Job? = null

    //endregion

    //region Public Methods

    override fun connect(sessionId: String) {

        currentSessionId = sessionId

        if (_state.value is PlayerManager.State.Connecting || _state.value is PlayerManager.State.Ready) {
            return
        }

        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null

        _state.value = PlayerManager.State.Connecting

        val sessionToken = SessionToken(context, ComponentName(context, PlayerService::class.java))
        val future = MediaController.Builder(context, sessionToken).setListener(this).buildAsync()
        controllerFuture = future

        future.addListener({
            // Ignore a connection completed after disconnect (or superseded)
            if (_state.value !is PlayerManager.State.Connecting || controllerFuture !== future) return@addListener
            try {
                val controller = future.get() ?: run {
                    _state.value = PlayerManager.State.Error()
                    return@addListener
                }

                controller.addListener(this@AndroidPlayerManager)
                lastSeekPrecision = SeekPrecision.FAST
                _state.value = PlayerManager.State.Ready(
                    player = controller,
                    decoderMode = PlayerService.decoderModeFrom(controller.sessionExtras),
                )
            } catch (e: Exception) {
                Trace.error(tag = TAG, message = "Failed to connect", throwable = e)
                _state.value = PlayerManager.State.Error()
            }
        }, MoreExecutors.directExecutor())

    }

    override fun disconnect(sessionId: String) {

        if (currentSessionId != sessionId) return

        stopProgressMonitoring()

        val currentState = _state.value
        if (currentState is PlayerManager.State.Ready) {
            currentState.player.removeListener(this)
            currentState.player.stop()
            currentState.player.clearMediaItems()
        }

        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        currentMediaId = -1L
        // The last cue of the previous Media would otherwise stay on screen until the next cue
        _subtitles.value = emptyList()
        _state.value = PlayerManager.State.Idle

    }

    override fun togglePlay() {
        readyState?.let {
            if (it.isPlaying) it.player.pause() else it.player.play()
        }
    }

    override fun play() {
        readyState?.player?.play()
    }

    override fun pause() {
        readyState?.player?.pause()
    }

    override fun seekTo(progress: Long, precision: SeekPrecision) {
        val controller = readyState?.player as? MediaController ?: return
        applySeekPrecision(controller, precision)
        controller.seekTo(progress)
    }

    // Seek parameters live on the service's ExoPlayer; commands are delivered in order,
    // so the next seek is decoded with the precision just requested.
    private fun applySeekPrecision(controller: MediaController, precision: SeekPrecision) {
        if (precision == lastSeekPrecision) return
        controller.sendCustomCommand(PlayerService.setSeekPrecisionCommand(precision), Bundle.EMPTY)
        lastSeekPrecision = precision
    }

    override fun seekRewind(value: Long) {
        readyState?.player?.let {
            val targetPosition = (it.currentPosition - value).coerceAtLeast(0L)
            (it as? MediaController)?.let { c -> applySeekPrecision(c, SeekPrecision.EXACT) }
            it.seekTo(targetPosition)
        }
    }

    override fun seekForward(value: Long) {
        readyState?.player?.let {
            val targetPosition = (it.currentPosition + value).coerceAtMost(it.duration)
            (it as? MediaController)?.let { c -> applySeekPrecision(c, SeekPrecision.EXACT) }
            it.seekTo(targetPosition)
        }
    }

    override fun changeVolume(delta: Float): Int {
        val player = readyState?.player ?: return 0
        val newVolume = (player.volume + delta).coerceIn(0f, 1f)
        player.volume = newVolume
        return (newVolume * 100).roundToInt()
    }

    override suspend fun playMedia(media: Media, externalSubtitles: List<ExternalSubtitle>, decoderMode: DecoderMode) {
        val player = readyState?.player ?: return

        if (defaultTrackLabel == null) defaultTrackLabel = getString(Res.string.track)
        if (externalTrackLabel == null) externalTrackLabel = getString(Res.string.external_subtitle)

        if (media.mediaId != currentMediaId) {

            val mediaMetadata = MediaMetadata.Builder()
                .setTitle(media.title)
                .setArtist("Flux")
                .apply {
                    (media as? Episode)?.let {
                        setArtworkUri(it.imagePath.tmdbImage.toUri())
                        setSubtitle(getString(Res.string.season_and_episode, it.season, it.number))
                    }
                }
                .build()

            val mediaItemBuilder = MediaItem.Builder()
                .setMediaMetadata(mediaMetadata)
                .setUri(media.file.path.toUri())

            val subtitleConfigurations = createSubtitlesFrom(
                externalSubtitles = externalSubtitles,
                externalLabel = externalTrackLabel.orEmpty(),
            )
            if (subtitleConfigurations.isNotEmpty()) {
                mediaItemBuilder.setSubtitleConfigurations(subtitleConfigurations)
            }

            val mediaItem = mediaItemBuilder.build().withChosenDecoderMode(decoderMode)

            player.stop()
            player.clearMediaItems()
            // Cues belong to the previous Media: none may show before the new file emits its own
            _subtitles.value = emptyList()

            currentMediaId = media.mediaId
            // Tracks and Media info belong to the previous Media until the new Tracks arrive
            _state.update { state ->
                (state as? PlayerManager.State.Ready)?.copy(
                    isEnded = false,
                    tracks = emptyList(),
                    selectedAudio = null,
                    selectedSubtitles = null,
                    mediaInfo = null,
                ) ?: state
            }
            (player as? MediaController)?.let { applySeekPrecision(it, SeekPrecision.FAST) }
            player.setMediaItem(mediaItem, media.currentTime)

            // Apply saved track languages before preparing so the
            // right audio and subtitles tracks are selected at startup
            player.trackSelectionParameters = player.trackSelectionParameters
                .buildUpon()
                .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
                .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                .setPreferredAudioLanguage(saveTrackLanguageUseCase.getAudioLanguage())
                .setPreferredTextLanguage(saveTrackLanguageUseCase.getSubtitlesLanguage())
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !saveTrackLanguageUseCase.subtitlesEnabled())
                .build()

            player.prepare()
        }

        player.play()

    }

    // The service owns the mode in use and ignores a switch to it, so the state only follows its report
    override fun setDecoderMode(mode: DecoderMode) {
        val controller = readyState?.player as? MediaController ?: return
        controller.sendCustomCommand(PlayerService.setDecoderModeCommand(mode), Bundle.EMPTY)
    }

    override fun selectTrack(track: PlayerTrack) {
        val player = readyState?.player ?: return
        val currentTracks = player.currentTracks
        var selectedTrack: PlayerTrack? = null

        val currentParameters = player.trackSelectionParameters
        val newParameters = currentParameters
            .buildUpon()
            .apply {
                selectedTrack = when (track.type) {
                    PlayerTrack.Type.AUDIO -> applyAudioTrack(track, currentTracks)
                    PlayerTrack.Type.SUBTITLES -> applySubtitlesTrack(track, currentTracks)
                }
            }
            .build()
        if (newParameters != currentParameters) {
            player.trackSelectionParameters = newParameters
        }

        selectedTrack?.let { t ->
            _state.update { state ->
                val ready = state as? PlayerManager.State.Ready ?: return@update state
                when (t.type) {
                    PlayerTrack.Type.AUDIO -> ready.copy(selectedAudio = t)
                    PlayerTrack.Type.SUBTITLES -> ready.copy(selectedSubtitles = t)
                }
            }
        }
    }

    override fun setPlaybackSpeed(speed: Float) {
        val player = readyState?.player ?: return
        player.setPlaybackSpeed(speed)
        _state.update { state ->
            (state as? PlayerManager.State.Ready)?.copy(playbackSpeed = speed) ?: state
        }
    }

    // The renderers live in the service's ExoPlayer, so the delay goes through a session command
    override fun setSubtitleDelay(delayMs: Long) {
        val controller = readyState?.player as? MediaController ?: return
        controller.sendCustomCommand(PlayerService.setSubtitleDelayCommand(delayMs), Bundle.EMPTY)
        _state.update { state ->
            (state as? PlayerManager.State.Ready)?.copy(subtitleDelayMs = delayMs) ?: state
        }
    }

    //endregion

    //region Player events

    // Sent by the service whenever the mode in use changes, fallbacks included
    override fun onExtrasChanged(controller: MediaController, extras: Bundle) {
        _state.update { state ->
            (state as? PlayerManager.State.Ready)?.copy(decoderMode = PlayerService.decoderModeFrom(extras)) ?: state
        }
    }

    override fun onEvents(player: Player, events: Player.Events) {
        if (_state.value !is PlayerManager.State.Ready) return

        val playingChanged = events.containsAny(
            Player.EVENT_PLAY_WHEN_READY_CHANGED,
            Player.EVENT_PLAYBACK_STATE_CHANGED,
            Player.EVENT_IS_PLAYING_CHANGED
        )
        val playbackStateChanged = events.contains(Player.EVENT_PLAYBACK_STATE_CHANGED)
        val duration = if (
            playbackStateChanged
            && player.playbackState == Player.STATE_READY
        ) player.duration.coerceAtLeast(0L) else null

        if (playingChanged || playbackStateChanged || duration != null) {
            _state.update { state ->
                val ready = state as? PlayerManager.State.Ready ?: return@update state
                ready.copy(
                    isPlaying = if (playingChanged) player.playWhenReady else ready.isPlaying,
                    isEnded = if (playbackStateChanged) player.playbackState == Player.STATE_ENDED else ready.isEnded,
                    duration = duration ?: ready.duration,
                    isBuffering = if (playbackStateChanged) player.playbackState == Player.STATE_BUFFERING else ready.isBuffering,
                )
            }
        }

        if (playingChanged) {
            if (player.isPlaying) startProgressMonitoring() else stopProgressMonitoring()
        }

    }

    // Progress is only polled while playing: publish seeks directly so a paused seek is reflected.
    override fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int
    ) {
        if (reason == Player.DISCONTINUITY_REASON_SEEK) {
            _progress.update { newPosition.positionMs }
        }
    }

    override fun onCues(cueGroup: CueGroup) {
        _subtitles.update { cueGroup.cues.map { it.toSubtitleCue() } }
    }

    override fun onPlayerError(error: PlaybackException) {
        super.onPlayerError(error)
        stopProgressMonitoring()
        _state.update {
            PlayerManager.State.Error(
                code = error.errorCode,
                name = error.errorCodeName
            )
        }
    }

    //endregion

    //region Private Methods

    private fun createSubtitlesFrom(
        externalSubtitles: List<ExternalSubtitle>,
        externalLabel: String,
    ): List<MediaItem.SubtitleConfiguration> {
        var defaultAssigned = false
        return externalSubtitles.mapIndexed { index, subtitle ->
            val isFirstUntagged = subtitle.language == null && !defaultAssigned
            if (isFirstUntagged) defaultAssigned = true

            val mimeType = when (subtitle.extension.lowercase()) {
                "ass", "ssa" -> MimeTypes.TEXT_SSA
                "vtt" -> MimeTypes.TEXT_VTT
                else -> MimeTypes.APPLICATION_SUBRIP
            }
            val label = subtitle.formatLabel(
                externalFallback = externalLabel,
                languageDisplayName = ::formatLanguageDisplayName,
            )

            MediaItem.SubtitleConfiguration.Builder(subtitle.uri.toUri())
                .setId(ExternalSubtitleTrackId.of(externalOrder = index))
                .setMimeType(mimeType)
                .setLanguage(subtitle.language)
                .setLabel(label)
                .setSelectionFlags(if (isFirstUntagged) C.SELECTION_FLAG_DEFAULT else 0)
                .build()
        }
    }

    override fun onTracksChanged(tracks: Tracks) {
        if (_state.value !is PlayerManager.State.Ready) return

        val mediaInfo = buildMediaInfo(tracks)
        val defaultLabel = defaultTrackLabel ?: ""

        var selectedAudio: PlayerTrack? = null
        var selectedSubtitles: PlayerTrack? = null

        val orderedTracks = tracks.groups.flatMapIndexed { groupIndex, group ->
            if (group.type != C.TRACK_TYPE_AUDIO && group.type != C.TRACK_TYPE_TEXT) {
                emptyList()
            } else {
                (0 until group.length).map { index ->
                    val format = group.getTrackFormat(index)
                    val id = "$groupIndex:$index:${format.id}"
                    val isSelected = group.isTrackSelected(index)

                    val playerTrack = PlayerTrack(
                        id = id,
                        label = format.label?.takeIf { it.isNotBlank() }
                            ?: buildLabel(format)
                            ?: "$defaultLabel #${index + 1}",
                        language = format.language,
                        type = if (group.type == C.TRACK_TYPE_AUDIO) PlayerTrack.Type.AUDIO else PlayerTrack.Type.SUBTITLES
                    )

                    if (isSelected) {
                        when (playerTrack.type) {
                            PlayerTrack.Type.AUDIO -> selectedAudio = playerTrack
                            PlayerTrack.Type.SUBTITLES -> selectedSubtitles = playerTrack
                        }
                    }

                    TrackWithExternalOrder(
                        track = playerTrack,
                        externalOrder = ExternalSubtitleTrackId.externalOrderOf(format.id),
                    )
                }
            }
        }

        val audioTracks = orderedTracks.filter { it.track.type == PlayerTrack.Type.AUDIO }.map { it.track }
        val subtitleTracks = orderedTracks
            .filter { it.track.type == PlayerTrack.Type.SUBTITLES }
            .sortedWith(compareBy { it.externalOrder ?: Int.MIN_VALUE })
            .map { it.track }

        _state.update { state ->
            val ready = state as? PlayerManager.State.Ready ?: return@update state
            ready.copy(
                tracks = audioTracks + subtitleTracks,
                selectedAudio = selectedAudio ?: ready.selectedAudio,
                selectedSubtitles = selectedSubtitles ?: ready.selectedSubtitles,
                mediaInfo = mediaInfo,
            )
        }

    }

    /** Media info of the selected Tracks. Values Media3 does not report stay null. */
    private fun buildMediaInfo(tracks: Tracks): MediaInfo {
        val video = selectedFormat(tracks, C.TRACK_TYPE_VIDEO)
        val audio = selectedFormat(tracks, C.TRACK_TYPE_AUDIO)

        return MediaInfo(
            container = (video?.containerMimeType ?: audio?.containerMimeType)?.let(::containerLabel),
            videoCodec = video?.sampleMimeType?.let(::videoCodecLabel),
            width = video?.width.positiveOrNull(),
            height = video?.height.positiveOrNull(),
            frameRate = video?.frameRate?.takeIf { it > 0f },
            bitrate = (video?.averageBitrate.positiveOrNull() ?: video?.bitrate.positiveOrNull()),
            audioCodec = audio?.sampleMimeType?.let(::audioCodecLabel),
            channels = audio?.channelCount.positiveOrNull(),
            sampleRate = audio?.sampleRate.positiveOrNull(),
        )
    }

    private fun selectedFormat(tracks: Tracks, type: Int): Format? {
        return tracks.groups
            .filter { it.type == type }
            .flatMap { group ->
                (0 until group.length)
                    .filter { group.isTrackSelected(it) }
                    .map { group.getTrackFormat(it) }
            }
            .firstOrNull()
    }

    private fun Int?.positiveOrNull(): Int? = this?.takeIf { it > 0 }

    private fun containerLabel(mimeType: String): String? = when (mimeType) {
        MimeTypes.VIDEO_MATROSKA -> "MKV"
        MimeTypes.VIDEO_MP4 -> "MP4"
        MimeTypes.VIDEO_WEBM -> "WebM"
        MimeTypes.VIDEO_AVI -> "AVI"
        MimeTypes.VIDEO_QUICK_TIME -> "MOV"
        MimeTypes.VIDEO_MP2T -> "MPEG-TS"
        else -> null
    }

    private fun videoCodecLabel(mimeType: String): String? = when (mimeType) {
        MimeTypes.VIDEO_H264 -> "H.264"
        MimeTypes.VIDEO_H265 -> "HEVC"
        MimeTypes.VIDEO_AV1 -> "AV1"
        MimeTypes.VIDEO_VP9 -> "VP9"
        MimeTypes.VIDEO_VP8 -> "VP8"
        MimeTypes.VIDEO_MP4V -> "MPEG-4"
        MimeTypes.VIDEO_MPEG2 -> "MPEG-2"
        else -> null
    }

    private fun audioCodecLabel(mimeType: String): String? = when (mimeType) {
        MimeTypes.AUDIO_AAC -> "AAC"
        MimeTypes.AUDIO_AC3 -> "AC-3"
        MimeTypes.AUDIO_E_AC3 -> "E-AC-3"
        MimeTypes.AUDIO_TRUEHD -> "TrueHD"
        MimeTypes.AUDIO_DTS -> "DTS"
        MimeTypes.AUDIO_DTS_HD -> "DTS-HD"
        MimeTypes.AUDIO_OPUS -> "Opus"
        MimeTypes.AUDIO_FLAC -> "FLAC"
        MimeTypes.AUDIO_MPEG -> "MP3"
        MimeTypes.AUDIO_VORBIS -> "Vorbis"
        else -> null
    }

    private fun TrackSelectionParameters.Builder.applyAudioTrack(track: PlayerTrack, currentTracks: Tracks) : PlayerTrack? {
        val current = readyState ?: return null
        clearOverridesOfType(C.TRACK_TYPE_AUDIO)

        track.id?.let { trackId ->
            val result = applyTrackOverride(trackId = trackId, groups = currentTracks.groups)
            if (result) return track
        }

        val playerTrack = current.tracks.filter { it.type == PlayerTrack.Type.AUDIO }.firstOrNull { it.language == track.language }
        playerTrack?.language?.let {
            setPreferredAudioLanguage(it)
            return playerTrack
        }

        return null

    }

    private fun TrackSelectionParameters.Builder.applySubtitlesTrack(track: PlayerTrack, currentTracks: Tracks): PlayerTrack? {
        val current = readyState ?: return null
        clearOverridesOfType(C.TRACK_TYPE_TEXT)

        if (track == PlayerTrack.NO_SUBTITLES) {
            setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            return track
        }

        setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)

        // Manual Track selection from the Settings sheet always overrides automatic priority
        track.id?.let { trackId ->
            val result = applyTrackOverride(trackId = trackId, groups = currentTracks.groups)
            if (result) return track
        }

        val subtitleTracks = current.tracks.filter { it.type == PlayerTrack.Type.SUBTITLES }
        val selection = SubtitleSelectionPolicy.select(
            preferredLanguage = track.language,
            tracks = subtitleTracks.map { describeSubtitleTrack(it, currentTracks.groups) },
        )
        if (selection is SubtitleSelection.Override) {
            val chosen = selection.track
            chosen.language?.let(::setPreferredTextLanguage)
            val applied = chosen.id?.let { applyTrackOverride(trackId = it, groups = currentTracks.groups) } == true
            if (applied || chosen.language != null) return chosen
        }

        track.language?.let(::setPreferredTextLanguage)
        return null
    }

    private data class TrackWithExternalOrder(
        val track: PlayerTrack,
        val externalOrder: Int?,
    )

    private fun describeSubtitleTrack(
        playerTrack: PlayerTrack,
        groups: List<Tracks.Group>,
    ): SubtitleTrackDescription<PlayerTrack> {
        val parsedId = parseTrackId(playerTrack.id)
        val format = parsedId?.let { findFormatForTrack(it, groups) }
        val isAssOrSsa = format?.sampleMimeType == MimeTypes.TEXT_SSA || format?.codecs == MimeTypes.TEXT_SSA
        val selectionFlags = format?.selectionFlags ?: 0

        return SubtitleTrackDescription(
            track = playerTrack,
            language = playerTrack.language,
            externalOrder = ExternalSubtitleTrackId.externalOrderOf(format?.id ?: parsedId?.formatId),
            format = if (isAssOrSsa) SubtitleTrackFormat.ASS_SSA else SubtitleTrackFormat.OTHER,
            isForced = (selectionFlags and C.SELECTION_FLAG_FORCED) != 0,
        )
    }

    private data class ParsedTrackId(
        val groupIndex: Int,
        val trackIndex: Int,
        val formatId: String?,
    )

    private fun parseTrackId(trackId: String?): ParsedTrackId? {
        val parts = trackId?.split(":", limit = 3) ?: return null
        val groupIndex = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val trackIndex = parts.getOrNull(1)?.toIntOrNull() ?: return null
        return ParsedTrackId(
            groupIndex = groupIndex,
            trackIndex = trackIndex,
            formatId = parts.getOrNull(2),
        )
    }

    private fun findFormatForTrack(parsedId: ParsedTrackId, groups: List<Tracks.Group>): Format? {
        val group = groups.getOrNull(parsedId.groupIndex) ?: return null
        return if (parsedId.trackIndex in 0 until group.length) group.getTrackFormat(parsedId.trackIndex) else null
    }

    private fun TrackSelectionParameters.Builder.applyTrackOverride(
        trackId: String,
        groups: List<Tracks.Group>
    ): Boolean {
        return try {
            val parsedId = parseTrackId(trackId) ?: return false
            if (parsedId.groupIndex in groups.indices) {
                val group = groups[parsedId.groupIndex].mediaTrackGroup
                addOverride(TrackSelectionOverride(group, parsedId.trackIndex))
                true
            } else {
                false
            }
        } catch (e: Exception) {
            Trace.error(TAG, "Fail to apply track", e)
            false
        }
    }

    private fun formatLanguageDisplayName(language: String): String {
        val locale = Locale.forLanguageTag(language)
        return locale.getDisplayName(locale).uppercaseFirstLetter().orEmpty()
    }

    private fun buildLabel(format: Format): String? {
        return format.language?.let(::formatLanguageDisplayName)?.takeIf { it.isNotBlank() }
    }

    private fun startProgressMonitoring() {
        stopProgressMonitoring()
        progressJob = scope.launch {
            while (isActive) {

                readyState?.let { ready ->

                    val player = ready.player

                    if (player.isPlaying && player.duration > 0) {

                        _progress.update { player.currentPosition }

                    }

                }

                delay(1000.milliseconds)

            }
        }
    }

    private fun stopProgressMonitoring() {
        progressJob?.cancel()
        progressJob = null
    }

    //endregion

}