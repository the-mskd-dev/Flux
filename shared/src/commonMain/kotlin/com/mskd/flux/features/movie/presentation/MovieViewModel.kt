package com.mskd.flux.features.movie.presentation

import androidx.lifecycle.viewModelScope
import com.mskd.flux.core.database.domain.repository.DatabaseRepository
import com.mskd.flux.core.model.artwork.ContentType
import com.mskd.flux.core.model.artwork.FullArtwork
import com.mskd.flux.core.model.artwork.Media
import com.mskd.flux.core.model.artwork.Status
import com.mskd.flux.core.model.core.State
import com.mskd.flux.features.artwork.domain.usecase.observeArtwork.ObserveArtworkUseCase
import com.mskd.flux.features.artwork.presentation.ArtworkViewModel
import com.mskd.flux.features.catalog.domain.coordinator.CatalogSyncCoordinator
import com.mskd.flux.features.identification.presentation.IdentificationAvailability
import com.mskd.flux.features.people.domain.usecase.GetPeopleUseCase
import com.mskd.flux.features.player.domain.playback.PlaybackLaunch
import com.mskd.flux.features.player.domain.playback.PlaybackOutcome
import com.mskd.flux.features.progress.domain.ProgressTracker
import com.mskd.flux.features.token.domain.datastore.TokenDataStore
import com.mskd.flux.system.FilesLauncher
import com.mskd.flux.system.UrlLauncher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Movie page: a film, its people, and the actions on its file. */
class MovieViewModel(
    artworkId: Long,
    private val filesLauncher: FilesLauncher,
    private val urlLauncher: UrlLauncher,
    tokenDataStore: TokenDataStore,
    catalogSyncCoordinator: CatalogSyncCoordinator,
    observeArtworkUseCase: ObserveArtworkUseCase,
    getPeopleUseCase: GetPeopleUseCase,
    progressTracker: ProgressTracker,
    private val playbackLaunch: PlaybackLaunch,
    private val databaseRepository: DatabaseRepository,
) : ArtworkViewModel<MovieUiState, MovieIntent, MovieEvent>(
    artworkId = artworkId,
    observeArtworkUseCase = observeArtworkUseCase,
    tokenDataStore = tokenDataStore,
    catalogSyncCoordinator = catalogSyncCoordinator,
    progressTracker = progressTracker,
) {

    //region Flow

    private val dialog = MutableStateFlow<MoviePageDialog?>(null)

    override val uiState: StateFlow<MovieUiState> = combine(
        observedArtwork,
        tokenAndSync,
        getPeopleUseCase(artworkId = artworkId),
        dialog,
    ) { artworkState, [tokenAvailable, syncing], people, dialog ->

        when (artworkState) {
            is State.Loading -> MovieUiState(state = State.Loading)
            is State.Error -> MovieUiState(state = State.Error())
            is State.Content -> {
                // A series has its own page
                val fullMovie = artworkState.content as? FullArtwork.FullMovie
                    ?: return@combine MovieUiState(state = State.Error())
                MovieUiState(
                    state = State.Content(
                        MovieContent(
                            fullMovie = fullMovie,
                            people = people,
                            identification = IdentificationAvailability.of(
                                artwork = fullMovie.artwork,
                                tokenAvailable = tokenAvailable,
                                syncing = syncing,
                            ),
                            dialog = dialog,
                        )
                    )
                )
            }
        }

    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MovieUiState()
    )

    //endregion

    //region Computed properties

    private val movieContent: MovieContent? get() = (uiState.value.state as? State.Content)?.content

    //endregion

    //region Public Methods

    override suspend fun onIntent(intent: MovieIntent) {
        when (intent) {
            // Navigation
            MovieIntent.OnBackTap -> emit(MovieEvent.BackToPreviousScreen)
            is MovieIntent.PlayMedia -> playMedia(media = intent.media, forceInternal = intent.forceInternal)
            MovieIntent.OpenMovieInfo -> movieContent?.let { urlLauncher.open(url = it.fullMovie.artwork.infoUrl) }
            is MovieIntent.OpenFileExplorer -> filesLauncher.open(file = intent.media.file)
            is MovieIntent.OnPersonClick -> emit(MovieEvent.NavigateToPerson(person = intent.person))
            MovieIntent.OnArtworkImageClick -> navigateToGallery()

            // Dialogs
            MovieIntent.CloseDialog -> dialog.value = null
            MovieIntent.ShowResetProgressDialog -> dialog.value = MoviePageDialog.ResetProgressConfirmation
            MovieIntent.ShowIdentificationDialog -> showIdentificationDialog()

            // Manual identification
            is MovieIntent.OnIdentified -> onIdentified(artworkId = intent.artworkId, type = intent.type)

            // Status
            is MovieIntent.ChangeWatchStatus -> changeWatchStatus(media = intent.media)
            MovieIntent.ResetProgress -> resetProgress()

            // Display
            MovieIntent.ToggleShowLogo -> toggleShowLogo()
        }
    }

    //endregion

    //region Private Methods

    private suspend fun navigateToGallery() {
        if (!tokenDataStore.tokenIsAvailable()) return
        val artwork = movieContent?.fullMovie?.artwork ?: return
        emit(MovieEvent.NavigateToGallery(artworkId = artwork.id, contentType = artwork.type))
    }

    private suspend fun playMedia(media: Media, forceInternal: Boolean) {
        when (val outcome = playbackLaunch.play(media = media, forceInternal = forceInternal)) {
            is PlaybackOutcome.OpenInternalPlayer -> emit(MovieEvent.OpenInternalPlayer(media = outcome.media))
            PlaybackOutcome.HandedToExternalPlayer, PlaybackOutcome.Unavailable -> Unit
        }
    }

    private suspend fun changeWatchStatus(media: Media) {
        progressTracker.setWatched(media = media, watched = media.status != Status.WATCHED)
    }

    private fun showIdentificationDialog() {
        if (movieContent?.identification != IdentificationAvailability.ENABLED) return
        dialog.value = MoviePageDialog.Identification
    }

    private suspend fun onIdentified(artworkId: Long, type: ContentType) {
        dialog.value = null
        emit(MovieEvent.Identified(artworkId = artworkId, type = type))
    }

    private suspend fun resetProgress() {
        val artwork = movieContent?.fullMovie?.artwork ?: return
        resetProgress(artwork = artwork, season = null)
        dialog.value = null
    }

    private suspend fun toggleShowLogo() {
        val artwork = movieContent?.fullMovie?.artwork ?: return
        databaseRepository.setArtworkShowLogo(artworkId = artwork.id, showLogo = !artwork.showLogo)
    }

    //endregion

}
