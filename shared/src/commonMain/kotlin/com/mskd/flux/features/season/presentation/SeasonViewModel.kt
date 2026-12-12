package com.mskd.flux.features.season.presentation

import androidx.lifecycle.viewModelScope
import com.mskd.flux.core.model.artwork.ContentType
import com.mskd.flux.core.model.artwork.Episode
import com.mskd.flux.core.model.artwork.FullArtwork
import com.mskd.flux.core.model.artwork.Media
import com.mskd.flux.core.model.artwork.Status
import com.mskd.flux.core.model.core.State
import com.mskd.flux.features.artwork.domain.usecase.observeArtwork.ObserveArtworkUseCase
import com.mskd.flux.features.artwork.presentation.ArtworkViewModel
import com.mskd.flux.features.catalog.domain.coordinator.CatalogSyncCoordinator
import com.mskd.flux.features.player.domain.playback.PlaybackLaunch
import com.mskd.flux.features.player.domain.playback.PlaybackOutcome
import com.mskd.flux.features.progress.domain.ProgressTracker
import com.mskd.flux.features.settings.domain.datastore.SettingsDataStore
import com.mskd.flux.features.token.domain.datastore.TokenDataStore
import com.mskd.flux.system.FilesLauncher
import com.mskd.flux.system.UrlLauncher
import com.mskd.flux.utils.extensions.firstEpisodeToWatch
import com.mskd.flux.utils.extensions.getPreviousEpisodesFor
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** Season page: the Episode of one [season] of a Show, with their Spoiler masking and their actions. */
class SeasonViewModel(
    artworkId: Long,
    private val season: Int,
    private val filesLauncher: FilesLauncher,
    private val urlLauncher: UrlLauncher,
    settingsDataStore: SettingsDataStore,
    tokenDataStore: TokenDataStore,
    catalogSyncCoordinator: CatalogSyncCoordinator,
    observeArtworkUseCase: ObserveArtworkUseCase,
    progressTracker: ProgressTracker,
    private val playbackLaunch: PlaybackLaunch,
) : ArtworkViewModel<SeasonUiState, SeasonIntent, SeasonEvent>(
    artworkId = artworkId,
    observeArtworkUseCase = observeArtworkUseCase,
    tokenDataStore = tokenDataStore,
    catalogSyncCoordinator = catalogSyncCoordinator,
    progressTracker = progressTracker,
) {

    private data class UserState(
        val selectedEpisodeId: Long? = null,
        val revealedEpisodeId: Long? = null,
        val dialog: SeasonPageDialog? = null,
    )

    //region Flow

    private val _userState = MutableStateFlow(UserState())

    override val uiState: StateFlow<SeasonUiState> = combine(
        observedArtwork.onEach(::ensureSelectedEpisode),
        settingsDataStore.flow,
        _userState,
    ) { artworkState, settings, userState ->

        when (artworkState) {
            is State.Loading -> SeasonUiState(state = State.Loading)
            is State.Error -> SeasonUiState(state = State.Error())
            is State.Content -> {
                val fullShow = artworkState.content as? FullArtwork.FullShow
                    ?: return@combine SeasonUiState(state = State.Error())
                SeasonUiState(state = buildContent(fullShow, settings.blurSpoilers, userState))
            }
        }

    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SeasonUiState()
    )

    //endregion

    //region Computed properties

    private val seasonContent: SeasonContent? get() = (uiState.value.state as? State.Content)?.content

    //endregion

    //region Public Methods

    override suspend fun onIntent(intent: SeasonIntent) {
        when (intent) {
            // Navigation
            SeasonIntent.OnBackTap -> emit(SeasonEvent.BackToPreviousScreen)
            is SeasonIntent.PlayMedia -> playMedia(media = intent.media, forceInternal = intent.forceInternal)
            SeasonIntent.OpenSeasonInfo -> openSeasonInfo()
            is SeasonIntent.OpenEpisodeInfo -> urlLauncher.open(url = intent.episode.infoUrl)
            is SeasonIntent.OpenFileExplorer -> filesLauncher.open(file = intent.media.file)
            SeasonIntent.OnArtworkImageClick -> onArtworkImageClick()

            // Dialogs
            SeasonIntent.CloseDialog -> setDialog(null)
            SeasonIntent.ShowResetProgressDialog -> setDialog(SeasonPageDialog.ResetProgressConfirmation)

            // Status
            is SeasonIntent.ChangeWatchStatus -> changeWatchStatus(media = intent.media)
            SeasonIntent.MarkPreviousEpisodesAsWatched -> markPreviousEpisodesAsWatched()
            SeasonIntent.ResetProgress -> resetProgress()

            // Other
            is SeasonIntent.SelectEpisode -> selectEpisode(episodeId = intent.episode.id)
            SeasonIntent.SelectPreviousEpisode -> selectAdjacentEpisode(offset = -1)
            SeasonIntent.SelectNextEpisode -> selectAdjacentEpisode(offset = 1)
            SeasonIntent.ToggleOverviewSpoiler -> toggleOverviewSpoiler()
        }
    }

    //endregion

    //region Private Methods

    private fun FullArtwork.FullShow.seasonEpisodes(): List<Episode> =
        episodes.filter { it.season == season }.sortedBy { it.number }

    /** Locks the initial episode selection on arrival (or recovers if the selected episode disappears). */
    private fun ensureSelectedEpisode(artworkState: State<FullArtwork>) {
        val fullShow = (artworkState as? State.Content)?.content as? FullArtwork.FullShow ?: return
        val episodes = fullShow.seasonEpisodes()
        if (episodes.any { it.id == _userState.value.selectedEpisodeId }) return
        val initialEpisode = episodes.firstEpisodeToWatch() ?: return
        _userState.update { state ->
            if (episodes.any { it.id == state.selectedEpisodeId }) state
            else state.copy(selectedEpisodeId = initialEpisode.id)
        }
    }

    private fun buildContent(
        fullShow: FullArtwork.FullShow,
        blurSpoilers: Boolean,
        userState: UserState,
    ): State<SeasonContent> {

        val episodes = fullShow.seasonEpisodes()
        val selectedEpisode = episodes.firstOrNull { it.id == userState.selectedEpisodeId }
            ?: episodes.firstEpisodeToWatch()
            ?: return State.Error()

        val spoilerIds = resolveSpoilerEpisodeIds(episodes, blurSpoilers)
        val revealedId = userState.revealedEpisodeId?.takeIf { it == selectedEpisode.id }
        val blurredIds = (if (revealedId != null) spoilerIds - revealedId else spoilerIds).toImmutableSet()
        // An Episode shown in ArtworkOverview shares its revealed state with the Episode itself.
        val overviewEpisodeId = selectedEpisode.id
        val isOverviewSpoiler = overviewEpisodeId in spoilerIds
        val isOverviewBlurred = overviewEpisodeId in blurredIds

        return State.Content(
            SeasonContent(
                fullShow = fullShow,
                season = season,
                episodes = episodes.toImmutableList(),
                selectedEpisode = selectedEpisode,
                isOverviewSpoiler = isOverviewSpoiler,
                isOverviewBlurred = isOverviewBlurred,
                blurredEpisodeIds = blurredIds,
                isArtworkImageBlurred = selectedEpisode.id in blurredIds,
                dialog = userState.dialog,
            )
        )
    }

    private fun resolveSpoilerEpisodeIds(episodes: List<Episode>, blurSpoilers: Boolean): Set<Long> {
        if (!blurSpoilers) return emptySet()
        return episodes
            .filter { it.status == Status.TO_WATCH && !it.isUnknown }
            .map { it.id }
            .toSet()
    }

    /** While the selected Episode is a Spoiler, its Artwork image reveals / hides it instead of opening the Gallery. */
    private suspend fun onArtworkImageClick() {
        val content = seasonContent ?: return
        if (content.isOverviewSpoiler) toggleEpisodeSpoiler(episode = content.selectedEpisode)
        else navigateToGallery()
    }

    /** The Gallery shows the images of the Show itself, not those of the Season. */
    private suspend fun navigateToGallery() {
        if (!tokenDataStore.tokenIsAvailable()) return
        emit(SeasonEvent.NavigateToGallery(artworkId = artworkId, contentType = ContentType.SHOW))
    }

    private suspend fun playMedia(media: Media, forceInternal: Boolean) {

        val outcome = playbackLaunch.play(media = media, forceInternal = forceInternal)
        if (outcome == PlaybackOutcome.Unavailable) return

        selectEpisode(episodeId = media.mediaId)

        if (outcome is PlaybackOutcome.OpenInternalPlayer) emit(SeasonEvent.OpenInternalPlayer(media = outcome.media))

    }

    private suspend fun openSeasonInfo() {
        val url = seasonContent?.fullShow?.season(season)?.infoUrl ?: return
        urlLauncher.open(url = url)
    }

    private suspend fun changeWatchStatus(media: Media) {

        val watched = media.status != Status.WATCHED

        progressTracker.setWatched(media = media, watched = watched)

        val allEpisodes = seasonContent?.fullShow?.episodes.orEmpty()
        if (
            watched
            && media is Episode
            && allEpisodes.getPreviousEpisodesFor(media).any { it.status != Status.WATCHED }
        ) {
            setDialog(SeasonPageDialog.EpisodeStatusConfirmation(episode = media))
        }

    }

    private suspend fun markPreviousEpisodesAsWatched() {
        val episode = (_userState.value.dialog as? SeasonPageDialog.EpisodeStatusConfirmation)?.episode ?: return
        progressTracker.markPreviousAsWatched(episode = episode)
        setDialog(null)
    }

    private suspend fun resetProgress() {
        val content = seasonContent ?: return
        resetProgress(artwork = content.fullShow.artwork, season = season)
        _userState.update {
            it.copy(
                selectedEpisodeId = content.episodes.first().id,
                revealedEpisodeId = null,
                dialog = null,
            )
        }
    }

    private fun selectAdjacentEpisode(offset: Int) {
        val content = seasonContent ?: return
        val currentIndex = content.episodes.indexOfFirst { it.id == content.selectedEpisode.id }
        if (currentIndex < 0) return
        val targetEpisode = content.episodes.getOrNull(currentIndex + offset) ?: return
        selectEpisode(episodeId = targetEpisode.id)
    }

    private fun selectEpisode(episodeId: Long) {
        _userState.update {
            it.copy(
                selectedEpisodeId = episodeId,
                revealedEpisodeId = it.revealedEpisodeId.takeIf { revealedId -> revealedId == episodeId },
            )
        }
    }

    private fun setDialog(dialog: SeasonPageDialog?) {
        _userState.update { it.copy(dialog = dialog) }
    }

    private fun toggleEpisodeSpoiler(episode: Episode) {
        _userState.update {
            it.copy(revealedEpisodeId = if (it.revealedEpisodeId == episode.id) null else episode.id)
        }
    }

    /** An Episode shown in ArtworkOverview is revealed as the Episode itself, Artwork image included. */
    private fun toggleOverviewSpoiler() {
        seasonContent?.selectedEpisode?.let {
            toggleEpisodeSpoiler(episode = it)
        }
    }

    //endregion

}
