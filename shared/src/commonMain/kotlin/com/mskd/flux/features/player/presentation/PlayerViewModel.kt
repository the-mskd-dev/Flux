package com.mskd.flux.features.player.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mskd.flux.core.model.artwork.Episode
import com.mskd.flux.core.model.artwork.FullArtwork
import com.mskd.flux.core.model.artwork.Media
import com.mskd.flux.core.model.core.State
import com.mskd.flux.core.model.player.PlayerTrack
import com.mskd.flux.core.model.player.PlayerTrack.Type
import com.mskd.flux.features.artwork.domain.usecase.observeArtwork.ObserveArtworkUseCase
import com.mskd.flux.features.files.domain.usecase.GetSubtitlesUseCase
import com.mskd.flux.features.player.data.PipIsEnabledUseCase
import com.mskd.flux.features.player.domain.datastore.PlayerDataStore
import com.mskd.flux.features.player.domain.datastore.SubtitlesDataStore
import com.mskd.flux.features.player.domain.manager.PlayerManager
import com.mskd.flux.features.player.domain.manager.SeekPrecision
import com.mskd.flux.features.player.domain.mapper.toPlayerTrack
import com.mskd.flux.features.player.domain.model.DecoderMode
import com.mskd.flux.features.player.domain.model.PlayerParams
import com.mskd.flux.features.player.domain.model.SubtitleCue
import com.mskd.flux.features.player.domain.model.VideoChapter
import com.mskd.flux.features.player.domain.model.VideoChapterType
import com.mskd.flux.features.player.domain.model.currentAt
import com.mskd.flux.features.player.domain.usecase.GetChaptersUseCase
import com.mskd.flux.features.player.domain.usecase.SaveTrackLanguageUseCase
import com.mskd.flux.features.progress.domain.ProgressTracker
import com.mskd.flux.ui.text.TextProvider
import com.mskd.flux.utils.Constants
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.Uuid


class PlayerViewModel<out T>(
    params: PlayerParams,
    private val playerDataStore: PlayerDataStore,
    private val subtitlesDataStore: SubtitlesDataStore,
    private val playerManager: PlayerManager<T>,
    private val observeArtworkUseCase: ObserveArtworkUseCase,
    private val pipIsEnabledUseCase: PipIsEnabledUseCase,
    private val progressTracker: ProgressTracker,
    private val getSubtitlesUseCase: GetSubtitlesUseCase,
    private val saveTrackLanguageUseCase: SaveTrackLanguageUseCase,
    private val getChaptersUseCase: GetChaptersUseCase,
) : ViewModel() {

    //region Variables

    private val sessionId: String = Uuid.random().toString()

    private var seekResetJob: Job? = null
    private var chaptersJob: Job? = null
    private var countdownJob: Job? = null

    private var wasPlayingBeforeBackground = false

    // Playback speed to restore when the Boost speed ends; null when no boost is active
    private var speedBeforeBoost: Float? = null

    private var volumeStepper: AmbientLevelStepper? = null

    private val currentSession get() = (session.value as? State.Content<PlayerSession<T>>)?.content

    private var nextEpisodeCache: Pair<Long, Episode?>? = null
    private var canceledForMediaId: Long? = null
    private var activeNextEpisode: Episode? = null
    private var countdownRemainingSeconds: Int? = null
    private var countdownTotalSeconds: Int = 0

    private data class AutoPlayConfig(val enabled: Boolean = true, val countdownSeconds: Int = 10)

    private val autoPlaySettings: StateFlow<AutoPlayConfig> = playerDataStore.flow
        .map { AutoPlayConfig(enabled = it.autoPlayNextEpisode, countdownSeconds = it.autoPlayCountdown) }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = AutoPlayConfig(),
        )

    //endregion

    //region Flow

    private val intentChannel = Channel<PlayerIntent>(Channel.UNLIMITED)

    private val _event = Channel<PlayerEvent>(Channel.BUFFERED)
    val event = _event.receiveAsFlow()

    private val mediaId = MutableStateFlow(params.mediaId)

    // Volume actually applied to the player, for display
    private val _volume = MutableSharedFlow<Int>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val volume: SharedFlow<Int> = _volume.asSharedFlow()

    private val _interface = MutableStateFlow(PlayerInterfaceState())
    val interfaceState: StateFlow<PlayerInterfaceState> = _interface.asStateFlow()

    private val _overlays = MutableStateFlow(PlayerOverlays())
    val overlays: StateFlow<PlayerOverlays> = _overlays.asStateFlow()

    private val _subtitles = MutableStateFlow<List<SubtitleCue>>(emptyList())
    val subtitles: StateFlow<List<SubtitleCue>> = _subtitles.asStateFlow()

    // Chapters of the loaded Media, read once when it loads
    private val chapters = MutableStateFlow<List<VideoChapter>>(emptyList())

    private val _progress = MutableStateFlow(0L)
    val progress: StateFlow<Long> = _progress.asStateFlow()

    // The full Artwork is only used to resolve the Media: only a Media change is propagated
    private val mediaState: Flow<State<Media>> = combine(
        observeArtworkUseCase(artworkId = params.artworkId),
        mediaId,
    ) { artworkState, mediaId ->
        when (artworkState) {
            is State.Content -> resolveMedia(fullArtwork = artworkState.content, mediaId = mediaId)
                ?.let { State.Content(it) }
                ?: State.Error()
            is State.Error -> State.Error()
            else -> State.Loading
        }
    }.distinctUntilChanged { old, new ->
        old is State.Content && new is State.Content && old.content.mediaId == new.content.mediaId
    }

    val isPlaying: StateFlow<Boolean> = playerManager.flow
        .map { (it as? PlayerManager.State.Ready)?.isPlaying == true }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = false
        )

    val session: StateFlow<State<PlayerSession<T>>> = combine(
        mediaState,
        playerDataStore.flow,
        playerManager.flow,
        chapters,
        subtitlesDataStore.flow,
    ) { mediaState, playerPrefs, playerState, chapters, subtitleStyle ->

        when {
            mediaState is State.Error -> State.Error()
            playerState is PlayerManager.State.Error -> {
                val (code, message) = playerState
                State.Error(code = code, message = message?.let { TextProvider.Static(it) })
            }
            mediaState !is State.Content || playerState !is PlayerManager.State.Ready -> State.Loading
            else -> State.Content(
                PlayerSession(
                    media = mediaState.content,
                    player = playerState.player,
                    playerRewind = playerPrefs.rewindValue,
                    playerForward = playerPrefs.forwardValue,
                    duration = playerState.duration,
                    tracks = listOf(PlayerTrack.NO_SUBTITLES) + playerState.tracks,
                    selectedAudio = playerState.selectedAudio,
                    selectedSubtitles = playerState.selectedSubtitles,
                    chapters = chapters,
                    playbackSpeed = playerState.playbackSpeed,
                    mediaInfo = playerState.mediaInfo,
                    subtitleDelayMs = playerState.subtitleDelayMs,
                    subtitleStyle = subtitleStyle,
                    screenFormat = playerPrefs.screenFormat,
                    decoderMode = playerState.decoderMode,
                    decoderOrder = playerPrefs.decoderOrder,
                    savedBrightness = playerPrefs.brightness,
                )
            )
        }

    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = State.Loading
    )

    //endregion

    //region Lifecycle

    init {

        playerManager.connect(sessionId = sessionId)

        viewModelScope.launch {

            // Play when media and player are available
            launch {
                session
                    .filterIsInstance<State.Content<PlayerSession<T>>>()
                    .map { it.content.media }
                    .distinctUntilChangedBy { it.mediaId }
                    .collect { playMedia(it) }
            }

            // Auto-select preferred language when tracks change, unless the manager holds the viewer's
            launch {
                playerManager.flow
                    .filterIsInstance<PlayerManager.State.Ready<T>>()
                    .map { it.tracks to it.keepsTrackSelection }
                    .distinctUntilChanged()
                    // A switch cancels a selection still reading the saved languages
                    .collectLatest { (_, keepsTrackSelection) ->
                        if (!keepsTrackSelection) updateTracks()
                    }
            }

            // Show the spinner once buffering lasts
            launch {
                playerManager.flow
                    .map { (it as? PlayerManager.State.Ready)?.isBuffering == true }
                    .distinctUntilChanged()
                    .collectLatest { isBuffering ->
                        if (isBuffering) delay(Constants.PLAYER.SPINNER_DELAY_MS.milliseconds)
                        _overlays.update { it.copy(isLoading = isBuffering) }
                    }
            }

            // Update progress
            launch {
                playerManager.progress
                    .distinctUntilChanged()
                    .collect { listenProgress(it) }
            }

            // Update subtitles
            launch {
                playerManager.subtitles
                    .distinctUntilChanged()
                    .collect { subtitles ->
                        _subtitles.update { subtitles }
                    }
            }

            // Process intents
            launch {
                intentChannel.receiveAsFlow().collect { intent ->
                    processIntent(intent)
                }
            }

            // Keep active Next Episode countdown in sync with settings, play/pause, Settings sheet, and PiP
            launch {
                combine(
                    autoPlaySettings,
                    isPlaying,
                    _interface.map { it.isInPip to it.settingsSheet }.distinctUntilChanged(),
                ) { _, _, _ -> }
                    .collect {
                        if (activeNextEpisode != null) {
                            syncCountdownOverlay()
                        }
                    }
            }

            // Auto-play at STATE_ENDED when playing and not canceled
            launch {
                playerManager.flow
                    .filterIsInstance<PlayerManager.State.Ready<T>>()
                    .map { it.isEnded && it.isPlaying }
                    .distinctUntilChanged()
                    .collect { endedWhilePlaying ->
                        if (endedWhilePlaying) onPlaybackEnded()
                    }
            }
        }

    }

    override fun onCleared() {
        playerManager.disconnect(sessionId = sessionId)
    }

    //endregion

    //region Public methods

    fun handleIntent(intent: PlayerIntent) {
        intentChannel.trySend(intent)
    }

    //endregion

    //region Private methods

    private fun resolveMedia(fullArtwork: FullArtwork, mediaId: Long) : Media? {
        return when (fullArtwork) {
            is FullArtwork.FullMovie -> fullArtwork.movie
            is FullArtwork.FullShow -> fullArtwork.episodes.find { it.mediaId == mediaId }
        }
    }

    private suspend fun processIntent(intent: PlayerIntent) {
        when (intent) {
            PlayerIntent.ChangeInterfaceVisibility -> changeInterfaceVisibility()
            is PlayerIntent.ShowSettings -> showSettingsSheet(sheet = intent.sheet)
            PlayerIntent.OnBackTap -> onBackTap()
            PlayerIntent.TogglePlayButton -> togglePlayButton()
            PlayerIntent.OnFastRewind -> onFastRewind()
            PlayerIntent.OnFastForward -> onFastForward()
            PlayerIntent.OnMediaPrevious -> seekTo(progress = 0L, precision = SeekPrecision.EXACT)
            PlayerIntent.OnMediaNext -> onMediaNext()
            is PlayerIntent.SeekTo -> seekTo(progress = intent.progress, precision = intent.precision)
            is PlayerIntent.SelectTrack -> selectTrack(track = intent.track)
            is PlayerIntent.SelectChapter -> selectChapter(chapter = intent.chapter)
            is PlayerIntent.SetPlaybackSpeed -> playerManager.setPlaybackSpeed(speed = intent.speed)
            is PlayerIntent.SetDecoderOrder -> setDecoderOrder(order = intent.order)
            PlayerIntent.StartVolumeDrag -> startVolumeDrag()
            is PlayerIntent.OnVolumeChange -> onVolumeChange(delta = intent.delta)
            is PlayerIntent.SaveBrightness -> playerDataStore.setBrightness(percent = intent.percent)
            is PlayerIntent.OnChapterButtonTap -> onChapterButtonTap(button = intent.button)
            PlayerIntent.CancelNextEpisodeCountdown -> cancelNextEpisodeCountdown()
            PlayerIntent.StartBoostSpeed -> startBoostSpeed()
            PlayerIntent.EndBoostSpeed -> endBoostSpeed()
            is PlayerIntent.ChangeSubtitleDelay -> changeSubtitleDelay(deltaMs = intent.deltaMs)
            PlayerIntent.ResetSubtitleDelay -> playerManager.setSubtitleDelay(delayMs = 0L)
            is PlayerIntent.SetSubtitleSize -> subtitlesDataStore.setSizePercent(sizePercent = intent.sizePercent)
            is PlayerIntent.SetSubtitleBackgroundOpacity -> subtitlesDataStore.setBackgroundOpacityPercent(opacityPercent = intent.opacityPercent)
            PlayerIntent.ResetSubtitleStyle -> subtitlesDataStore.reset()
            PlayerIntent.GoToBackground -> onBackground()
            PlayerIntent.GoToForeground -> onForeground()
            is PlayerIntent.OnPipChange -> onPipChange(isInPip = intent.isInPip)
            PlayerIntent.OnClosePiP -> onClosePip()
            PlayerIntent.CycleScreenFormat -> cycleScreenFormat()
        }
    }

    private suspend fun playMedia(media: Media) {
        if (canceledForMediaId != null && canceledForMediaId != media.mediaId) {
            canceledForMediaId = null
        }
        resetCountdown()
        chaptersJob?.cancel()
        chapters.value = emptyList()
        chaptersJob = viewModelScope.launch {
            chapters.value = getChaptersUseCase(media = media)
        }
        val externalSubtitles = getSubtitlesUseCase(file = media.file)
        // Every Media starts at 1x, and never inside a leftover boost
        speedBeforeBoost = null
        _overlays.update { it.copy(isBoosting = false) }
        playerManager.setPlaybackSpeed(speed = 1f)
        // Every Media starts with its subtitles in sync as the file has them, and the delay is never kept
        playerManager.setSubtitleDelay(delayMs = 0L)
        playerManager.playMedia(
            media = media,
            externalSubtitles = externalSubtitles,
            decoderOrder = playerDataStore.flow.first().decoderOrder,
        )
    }

    private suspend fun setDecoderOrder(order: List<DecoderMode>) {
        playerDataStore.setDecoderOrder(order)
        playerManager.setDecoderOrder(order)
    }

    private suspend fun changeSubtitleDelay(deltaMs: Long) {
        val current = (playerManager.flow.first() as? PlayerManager.State.Ready)?.subtitleDelayMs ?: 0L
        playerManager.setSubtitleDelay(delayMs = current + deltaMs)
    }

    private suspend fun startBoostSpeed() {
        // No Boost speed in Picture-in-Picture, nor on top of a running boost
        if (_interface.value.isInPip || speedBeforeBoost != null) return
        val ready = playerManager.flow.first() as? PlayerManager.State.Ready ?: return

        speedBeforeBoost = ready.playbackSpeed
        playerManager.setPlaybackSpeed(speed = Constants.PLAYER.BOOST_SPEED)
        _overlays.update { it.copy(isBoosting = true) }
    }

    private fun endBoostSpeed() {
        val previousSpeed = speedBeforeBoost ?: return
        speedBeforeBoost = null
        playerManager.setPlaybackSpeed(speed = previousSpeed)
        _overlays.update { it.copy(isBoosting = false) }
    }

    private fun togglePlayButton() {
        playerManager.togglePlay()
    }

    private fun onFastRewind() {
        val value = currentSession?.playerRewind ?: return
        playerManager.seekRewind(value.seconds.inWholeMilliseconds)
        updateSeekOverlay(type = SeekOverlay.Type.REWIND, value = value)

    }

    private fun onFastForward() {
        val value = currentSession?.playerForward ?: return
        playerManager.seekForward(value.seconds.inWholeMilliseconds)
        updateSeekOverlay(type = SeekOverlay.Type.FORWARD, value = value)
    }

    private fun startVolumeDrag() {
        volumeStepper = AmbientLevelStepper(
            initialPercent = playerManager.getVolumePercent(),
            minPercent = 0,
            maxPercent = 100,
        )
    }

    private fun onVolumeChange(delta: Float) {
        val stepper = volumeStepper ?: AmbientLevelStepper(
            initialPercent = playerManager.getVolumePercent(),
            minPercent = 0,
            maxPercent = 100,
        ).also { volumeStepper = it }
        val target = stepper.step(delta)
        val applied = playerManager.setVolumePercent(target)
        _volume.tryEmit(applied)
    }

    private fun seekTo(progress: Long, precision: SeekPrecision) {
        playerManager.seekTo(progress = progress, precision = precision)
    }

    private fun changeInterfaceVisibility() {
        _interface.update { it.copy(showInterface = !it.showInterface) }
    }

    private fun showSettingsSheet(sheet: SettingsSheet?) {
        _interface.update { it.copy(settingsSheet = sheet) }
    }

    private suspend fun updateTracks() {
        val preferredAudio = saveTrackLanguageUseCase.getAudioLanguage().toPlayerTrack(type = Type.AUDIO)
        val preferredSubtitles = if (saveTrackLanguageUseCase.subtitlesEnabled())
            saveTrackLanguageUseCase.getSubtitlesLanguage().toPlayerTrack(type = Type.SUBTITLES)
        else
            PlayerTrack.NO_SUBTITLES

        playerManager.selectTrack(track = preferredAudio)
        playerManager.selectTrack(track = preferredSubtitles)
    }

    private suspend fun selectTrack(track: PlayerTrack) {
        playerManager.selectTrack(track = track)
        saveTrackLanguageUseCase(track = track)
    }

    private fun selectChapter(chapter: VideoChapter) {
        seekTo(progress = chapter.start, precision = SeekPrecision.EXACT)
        showSettingsSheet(sheet = null)
    }

    private suspend fun listenProgress(progress: Long) {
        _progress.update { progress }

        val chapters = chapters.value
        val currentChapter = chapters.currentAt(position = progress)
        val duration = currentSession?.duration ?: 0L

        val chapterButton = when {
            // If it's intro or opening
            currentChapter?.type == VideoChapterType.OPENING -> {
                resetCountdown()
                ChapterButton.Skip(chapter = currentChapter)
            }

            // If it's ending, and there's a next chapter
            currentChapter?.type == VideoChapterType.ENDING -> {

                val lastChapterIndex = chapters.maxOf { it.index }

                // If there's a chapter after
                if (currentChapter.index != lastChapterIndex) {
                    resetCountdown()
                    ChapterButton.Skip(chapter = currentChapter)
                } else {
                    nextEpisodeButton()
                }

            }

            // Near the end of a known-duration media
            duration > 0L && progress >= duration.minus(15.seconds.inWholeMilliseconds) -> nextEpisodeButton()

            else -> {
                resetCountdown()
                null
            }
        }

        // One update, so that observers see the Chapter and the button change together
        _overlays.update { it.copy(currentChapter = currentChapter, chapterButton = chapterButton) }

    }

    /** The button to the Next Episode, or null when there is none or the user canceled it for this Episode. */
    private suspend fun nextEpisodeButton(): ChapterButton? {

        val media = currentSession?.media ?: return _overlays.value.chapterButton
        if (canceledForMediaId == media.mediaId) {
            resetCountdown()
            return null
        }
        val nextEpisode = nextEpisodeOf(media) ?: run {
            resetCountdown()
            return null
        }

        activeNextEpisode = nextEpisode
        return ChapterButton.NextEpisode(
            nextEpisode = nextEpisode,
            countdown = buildCountdownState(),
        )

    }

    private fun isCountdownPaused(): Boolean =
        !isPlaying.value || _interface.value.settingsSheet != null

    private fun cancelCountdownJob() {
        countdownJob?.cancel()
        countdownJob = null
    }

    private fun buildCountdownState(): NextEpisodeCountdown? {
        if (activeNextEpisode == null) {
            cancelCountdownJob()
            return null
        }

        val config = autoPlaySettings.value
        if (!config.enabled || config.countdownSeconds <= 0) {
            cancelCountdownJob()
            countdownRemainingSeconds = null
            countdownTotalSeconds = 0
            return null
        }

        if (_interface.value.isInPip) {
            cancelCountdownJob()
            return null
        }

        if (countdownRemainingSeconds == null || countdownTotalSeconds != config.countdownSeconds) {
            countdownTotalSeconds = config.countdownSeconds
            countdownRemainingSeconds = config.countdownSeconds
        }

        val paused = isCountdownPaused()
        if (paused) {
            cancelCountdownJob()
        } else if (countdownJob?.isActive != true) {
            startCountdownJob()
        }

        val remaining = countdownRemainingSeconds ?: return null
        return NextEpisodeCountdown(
            remainingSeconds = remaining,
            totalSeconds = countdownTotalSeconds,
            isPaused = paused,
        )
    }

    private fun startCountdownJob() {
        cancelCountdownJob()
        countdownJob = viewModelScope.launch {
            while (true) {
                delay(1.seconds)
                val nextRemaining = (countdownRemainingSeconds ?: break) - 1
                if (nextRemaining <= 0) {
                    val target = activeNextEpisode ?: break
                    countdownJob = null
                    moveToNextEpisode(nextEpisode = target, forceWatched = true)
                    break
                }
                countdownRemainingSeconds = nextRemaining
                val target = activeNextEpisode ?: break
                publishCountdownOverlay(
                    target = target,
                    countdown = NextEpisodeCountdown(
                        remainingSeconds = nextRemaining,
                        totalSeconds = countdownTotalSeconds,
                        isPaused = isCountdownPaused(),
                    ),
                )
            }
        }
    }

    private fun publishCountdownOverlay(target: Episode, countdown: NextEpisodeCountdown?) {
        _overlays.update {
            it.copy(
                chapterButton = ChapterButton.NextEpisode(
                    nextEpisode = target,
                    countdown = countdown,
                )
            )
        }
    }

    private fun syncCountdownOverlay() {
        val target = activeNextEpisode ?: return
        publishCountdownOverlay(target = target, countdown = buildCountdownState())
    }

    private fun resetCountdown() {
        cancelCountdownJob()
        activeNextEpisode = null
        countdownRemainingSeconds = null
        countdownTotalSeconds = 0
    }

    private fun cancelNextEpisodeCountdown() {
        canceledForMediaId = currentSession?.media?.mediaId ?: mediaId.value
        resetCountdown()
        _overlays.update { it.copy(chapterButton = null) }
    }

    private suspend fun onPlaybackEnded() {
        if (!autoPlaySettings.value.enabled) return
        val media = currentSession?.media ?: return
        if (canceledForMediaId == media.mediaId) return
        val nextEpisode = nextEpisodeOf(media) ?: return
        moveToNextEpisode(nextEpisode = nextEpisode, forceWatched = true)
    }

    // Next episode lookup, cached for the current media (null result included)
    private suspend fun nextEpisodeOf(media: Media): Episode? {

        val cache = nextEpisodeCache
        if (cache?.first == media.mediaId) return cache.second

        return progressTracker.nextEpisode(media = media, onlyAvailable = true)
            .also { nextEpisodeCache = media.mediaId to it }

    }

    private suspend fun onMediaNext() {

        val media = currentSession?.media ?: return
        val nextEpisode = nextEpisodeOf(media) ?: return

        moveToNextEpisode(
            nextEpisode = nextEpisode,
            forceWatched = _overlays.value.chapterButton is ChapterButton.NextEpisode
        )

    }

    private suspend fun onChapterButtonTap(button: ChapterButton?) {

        when (button) {
            is ChapterButton.Skip -> {

                val endPosition = button.chapter.end
                seekTo(progress = endPosition, precision = SeekPrecision.EXACT)

            }

            is ChapterButton.NextEpisode -> moveToNextEpisode(
                nextEpisode = button.nextEpisode,
                forceWatched = true
            )

            null -> {}
        }

    }

    /** Saves the current Media, then switches to [nextEpisode]. */
    private suspend fun moveToNextEpisode(nextEpisode: Episode, forceWatched: Boolean) {

        resetCountdown()
        canceledForMediaId = null
        saveTime(forceWatched = forceWatched)
        chaptersJob?.cancel()
        chapters.value = emptyList()
        _overlays.update { it.copy(chapterButton = null) }
        mediaId.value = nextEpisode.mediaId

    }

    private suspend fun onBackTap() {

        when {
            currentSession == null -> {
                _event.send(PlayerEvent.BackToPreviousScreen)
            }
            _interface.value.showInterface -> {
                playerManager.pause()
                saveTime()
                _event.send(PlayerEvent.BackToPreviousScreen)
            }
            else -> {
                changeInterfaceVisibility()
            }
        }

    }

    private suspend fun saveTime(forceWatched: Boolean = false) {
        val media = currentSession?.media ?: return
        val progress = _progress.value

        progressTracker.recordProgress(media = media, position = progress, forceWatched = forceWatched)
    }

    private fun updateSeekOverlay(type: SeekOverlay.Type, value: Int) {
        seekResetJob?.cancel()

        _overlays.update { state ->
            val current = state.seekOverlay
            val amount = if (current?.type == type) current.amount + value else value
            state.copy(seekOverlay = SeekOverlay(type = type, amount = amount))
        }

        seekResetJob = viewModelScope.launch {
            delay(1.seconds)
            _overlays.update { it.copy(seekOverlay = null) }
        }
    }

    private suspend fun onBackground() {

        endBoostSpeed()

        if (pipIsEnabledUseCase()) return

        if (currentSession == null) return
        wasPlayingBeforeBackground = isPlaying.value

        if (wasPlayingBeforeBackground)
            playerManager.pause()

        saveTime()
    }

    private fun onForeground() {
        if (wasPlayingBeforeBackground) {
            playerManager.play()
        }
    }

    private fun onPipChange(isInPip: Boolean) {
        if (isInPip) endBoostSpeed()
        _interface.update { it.copy(isInPip = isInPip) }
    }

    private suspend fun onClosePip() {
        playerManager.pause()
        saveTime()
    }

    private suspend fun cycleScreenFormat() {
        val current = playerDataStore.flow.first().screenFormat
        playerDataStore.setScreenFormat(current.next())
    }

    //endregion

}