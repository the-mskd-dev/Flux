package com.mskd.flux.features.show.presentation

import androidx.lifecycle.viewModelScope
import com.mskd.flux.core.database.domain.repository.DatabaseRepository
import com.mskd.flux.core.model.artwork.ContentType
import com.mskd.flux.core.model.artwork.FullArtwork
import com.mskd.flux.core.model.artwork.Season
import com.mskd.flux.core.model.core.State
import com.mskd.flux.features.artwork.domain.usecase.observeArtwork.ObserveArtworkUseCase
import com.mskd.flux.features.artwork.presentation.ArtworkViewModel
import com.mskd.flux.features.catalog.domain.coordinator.CatalogSyncCoordinator
import com.mskd.flux.features.identification.presentation.IdentificationAvailability
import com.mskd.flux.features.people.domain.usecase.GetPeopleUseCase
import com.mskd.flux.features.progress.domain.ProgressTracker
import com.mskd.flux.features.token.domain.datastore.TokenDataStore
import com.mskd.flux.system.UrlLauncher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

class ShowViewModel(
    artworkId: Long,
    private val urlLauncher: UrlLauncher,
    observeArtworkUseCase: ObserveArtworkUseCase,
    getPeopleUseCase: GetPeopleUseCase,
    tokenDataStore: TokenDataStore,
    catalogSyncCoordinator: CatalogSyncCoordinator,
    progressTracker: ProgressTracker,
    private val databaseRepository: DatabaseRepository,
) : ArtworkViewModel<ShowUiState, ShowIntent, ShowEvent>(
    artworkId = artworkId,
    observeArtworkUseCase = observeArtworkUseCase,
    tokenDataStore = tokenDataStore,
    catalogSyncCoordinator = catalogSyncCoordinator,
    progressTracker = progressTracker,
) {

    //region Flow

    private val _userState = MutableStateFlow<ShowDialog?>(null)

    override val uiState: StateFlow<ShowUiState> = combine(
        observedArtwork,
        getPeopleUseCase(artworkId = artworkId),
        tokenAndSync,
        _userState,
    ) { artworkState, people, [tokenAvailable, syncing], dialog ->
        when (artworkState) {
            is State.Loading -> ShowUiState(state = State.Loading)
            is State.Error -> ShowUiState(state = State.Error())
            is State.Content -> {
                val fullShow = artworkState.content as? FullArtwork.FullShow
                    ?: return@combine ShowUiState(state = State.Error())
                ShowUiState(
                    state = State.Content(
                        ShowContent(
                            fullShow = fullShow,
                            people = people,
                            identification = IdentificationAvailability.of(
                                artwork = fullShow.artwork,
                                tokenAvailable = tokenAvailable,
                                syncing = syncing,
                            ),
                            dialog = dialog
                        )
                    )
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ShowUiState()
    )

    //endregion

    //region Computed properties

    private val showContent get() = (uiState.value.state as? State.Content)?.content

    //endregion

    //region Public Methods

    override suspend fun onIntent(intent: ShowIntent) {
        when (intent) {
            // Navigation
            ShowIntent.OnBackTap -> emit(ShowEvent.BackToPreviousScreen)
            is ShowIntent.OnSeasonClick -> navigateToSeason(season = intent.season, rgb = intent.rgb)
            is ShowIntent.OnPersonClick -> emit(ShowEvent.NavigateToPerson(person = intent.person))
            ShowIntent.OnArtworkImageClick -> navigateToGallery()

            // Dialogs
            ShowIntent.CloseDialog -> closeDialog()
            is ShowIntent.ShowSeasonPreview -> showSeasonPreview(season = intent.season)
            is ShowIntent.ShowResetProgressDialog -> showResetDialog()
            ShowIntent.ShowIdentificationDialog -> showIdentificationDialog()

            // Manual identification
            is ShowIntent.OnIdentified -> onIdentified(artworkId = intent.artworkId, type = intent.type)

            // Other
            ShowIntent.OpenShowInfo -> openShowInfo()
            ShowIntent.ResetProgress -> resetProgress()
            ShowIntent.ToggleShowLogo -> toggleShowLogo()
        }
    }

    //endregion

    //region Private Methods

    private suspend fun navigateToGallery() {
        if (!tokenDataStore.tokenIsAvailable()) return
        emit(ShowEvent.NavigateToGallery(artworkId = artworkId, contentType = ContentType.SHOW))
    }

    private suspend fun navigateToSeason(season: Int, rgb: Int?) {
        emit(ShowEvent.NavigateToSeason(artworkId = artworkId, season = season, rgb = rgb))
    }

    private fun closeDialog() {
        _userState.update { null }
    }

    private fun showSeasonPreview(season: Season) {
        _userState.update { ShowDialog.SeasonPreview(season = season) }
    }

    private fun showResetDialog() {
        _userState.update { ShowDialog.ResetProgress }
    }

    private fun showIdentificationDialog() {
        if (showContent?.identification != IdentificationAvailability.ENABLED) return
        _userState.update { ShowDialog.Identification }
    }

    private suspend fun onIdentified(artworkId: Long, type: ContentType) {
        _userState.update { null }
        emit(ShowEvent.Identified(artworkId = artworkId, type = type))
    }

    private suspend fun openShowInfo() {
        val fullShow = showContent?.fullShow ?: return

        urlLauncher.open(url = fullShow.artwork.infoUrl)
    }

    private suspend fun resetProgress() {
        val fullShow = showContent?.fullShow ?: return

        resetProgress(artwork = fullShow.artwork, season = null)
        _userState.update { null }
    }

    private suspend fun toggleShowLogo() {
        val artwork = showContent?.fullShow?.artwork ?: return
        databaseRepository.setArtworkShowLogo(artworkId = artwork.id, showLogo = !artwork.showLogo)
    }

    //endregion
}