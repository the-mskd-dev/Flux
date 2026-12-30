package com.mskd.flux.features.show.presentation

import app.cash.turbine.test
import com.mskd.flux.configs.fluxExtensions
import com.mskd.flux.core.database.domain.repository.DatabaseRepository
import com.mskd.flux.core.model.artwork.Artwork
import com.mskd.flux.core.model.artwork.ContentType
import com.mskd.flux.core.model.artwork.Person
import com.mskd.flux.core.model.artwork.PersonType
import com.mskd.flux.core.model.core.State
import com.mskd.flux.features.artwork.domain.usecase.observeArtwork.ObserveArtworkUseCase
import com.mskd.flux.features.artwork.fake.FakeObserveArtworkUseCase
import com.mskd.flux.features.catalog.domain.coordinator.CatalogSyncCoordinator
import com.mskd.flux.features.catalog.domain.model.SyncState
import com.mskd.flux.features.catalog.domain.model.SyncType
import com.mskd.flux.features.identification.presentation.IdentificationAvailability
import com.mskd.flux.features.people.domain.usecase.GetPeopleUseCase
import com.mskd.flux.features.progress.domain.ProgressTracker
import com.mskd.flux.features.token.domain.datastore.TokenDataStore
import com.mskd.flux.mockups.MediaMockups
import com.mskd.flux.mockups.PeopleMockup
import com.mskd.flux.system.UrlLauncher
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf

class ShowViewModelTest : FunSpec({

    fluxExtensions()

    lateinit var viewModel: ShowViewModel
    lateinit var observeArtworkUseCase: ObserveArtworkUseCase
    lateinit var getPeopleUseCase: GetPeopleUseCase
    lateinit var progressTracker: ProgressTracker
    lateinit var urlLauncher: UrlLauncher
    lateinit var tokenDataStore: TokenDataStore
    lateinit var databaseRepository: DatabaseRepository
    lateinit var token: MutableStateFlow<String>
    lateinit var syncState: MutableStateFlow<SyncState>

    val updateVm: () -> Unit = {

        tokenDataStore = mockk(relaxed = true) {
            coEvery { tokenIsAvailable() } returns true
            every { flow } returns token
        }
        progressTracker = mockk(relaxed = true)
        urlLauncher = mockk(relaxed = true)
        databaseRepository = mockk(relaxed = true)

        viewModel = ShowViewModel(
            artworkId = MediaMockups.showArtwork.id,
            observeArtworkUseCase = observeArtworkUseCase,
            getPeopleUseCase = getPeopleUseCase,
            tokenDataStore = tokenDataStore,
            catalogSyncCoordinator = mockk<CatalogSyncCoordinator> { every { state } returns syncState },
            progressTracker = progressTracker,
            databaseRepository = databaseRepository,
            urlLauncher = urlLauncher
        )

    }

    beforeTest {

        token = MutableStateFlow("token")
        syncState = MutableStateFlow(SyncState.Idle())
        observeArtworkUseCase = FakeObserveArtworkUseCase()
        getPeopleUseCase = mockk()
        every { getPeopleUseCase(any()) } returns MutableStateFlow(persistentListOf<Person>())

        updateVm()

    }

    test("initial state") {

        viewModel.uiState.test {

            val initialState = awaitItem()

            initialState.state.shouldBeInstanceOf<State.Content<ShowContent>>()
            val content = (initialState.state as State.Content<ShowContent>).content
            content.dialog shouldBe null

        }

    }

    test("exposes person in content") {

        // Given
        val person = listOf(
            Person(
                id = 819,
                creditId = "credit-819",
                artworkId = MediaMockups.showArtwork.id,
                name = "Edward Norton",
                profilePath = "/profile.jpg",
                role = "The Narrator",
                type = PersonType.CAST,
                personOrder = 0
            )
        )
        every { getPeopleUseCase(any()) } returns MutableStateFlow(person.toImmutableList())
        updateVm()

        // When / Then
        viewModel.uiState.test {
            val content = (awaitItem().state as State.Content<ShowContent>).content
            content.people shouldBe person.toImmutableList()
        }

    }

    test("on back tap") {
        viewModel.event.test {
            viewModel.handleIntent(ShowIntent.OnBackTap)
            awaitItem() shouldBe ShowEvent.BackToPreviousScreen
        }
    }

    test("on season tap") {
        viewModel.event.test {
            viewModel.handleIntent(ShowIntent.OnSeasonClick(season = 2, rgb = 12345))
            val event = awaitItem()
            event.shouldBeInstanceOf<ShowEvent.NavigateToSeason>()
            event.artworkId shouldBe MediaMockups.showArtwork.id
            event.season shouldBe 2
            event.rgb shouldBe 12345
        }
    }

    test("show season preview dialog") {
        viewModel.uiState.test {
            awaitItem()

            val season = MediaMockups.season1
            viewModel.handleIntent(ShowIntent.ShowSeasonPreview(season = season))

            val content = (awaitItem().state as State.Content).content
            content.dialog shouldBe ShowDialog.SeasonPreview(season = season)
        }
    }

    test("show reset progress dialog") {
        viewModel.uiState.test {
            awaitItem()

            viewModel.handleIntent(ShowIntent.ShowResetProgressDialog)

            val content = (awaitItem().state as State.Content).content
            content.dialog shouldBe ShowDialog.ResetProgress
        }
    }

    test("close dialog") {
        viewModel.uiState.test {
            awaitItem()

            viewModel.handleIntent(ShowIntent.ShowResetProgressDialog)
            awaitItem() // Consume ShowDialog.ResetProgress state

            viewModel.handleIntent(ShowIntent.CloseDialog)
            val content = (awaitItem().state as State.Content).content
            content.dialog shouldBe null
        }
    }

    test("open show info") {

        // Given
        viewModel.uiState.test {
            expectMostRecentItem()

            // When
            viewModel.handleIntent(ShowIntent.OpenShowInfo)

            // Then
            verify { urlLauncher.open(MediaMockups.showArtwork.infoUrl) }
        }

    }

    test("reset progress") {
        viewModel.uiState.test {
            awaitItem()

            viewModel.handleIntent(ShowIntent.ShowResetProgressDialog)
            awaitItem()

            viewModel.handleIntent(ShowIntent.ResetProgress)
            val content = (awaitItem().state as State.Content).content
            content.dialog shouldBe null

            coVerify { progressTracker.resetProgress(artwork = MediaMockups.showArtwork, season = null) }
        }
    }

    context("OnArtworkImageClick") {

        test("navigates to the gallery when a token is available") {
            viewModel.event.test {
                viewModel.handleIntent(ShowIntent.OnArtworkImageClick)
                awaitItem() shouldBe ShowEvent.NavigateToGallery(artworkId = MediaMockups.showArtwork.id, contentType = ContentType.SHOW)
            }
        }

        test("does nothing without token") {
            coEvery { tokenDataStore.tokenIsAvailable() } returns false
            viewModel.event.test {
                viewModel.handleIntent(ShowIntent.OnArtworkImageClick)
                expectNoEvents()
            }
        }

    }

    context("OnPersonClick") {

        test("should call NavigateToPerson event") {

            // Given
            val person = PeopleMockup.cast.first()

            viewModel.event.test {

                // When
                viewModel.handleIntent(ShowIntent.OnPersonClick(person = person))

                // Then
                awaitItem() shouldBe ShowEvent.NavigateToPerson(person = person)

            }
        }

    }

    test("error state") {

        viewModel = ShowViewModel(
            artworkId = -999L,
            observeArtworkUseCase = observeArtworkUseCase,
            getPeopleUseCase = getPeopleUseCase,
            tokenDataStore = tokenDataStore,
            catalogSyncCoordinator = mockk<CatalogSyncCoordinator> { every { state } returns syncState },
            progressTracker = progressTracker,
            databaseRepository = databaseRepository,
            urlLauncher = urlLauncher
        )

        viewModel.uiState.test {
            val state = awaitItem()
            state.state shouldBe State.Error()
        }
    }

    test("error state when content is movie instead of show") {

        viewModel = ShowViewModel(
            artworkId = MediaMockups.movieArtwork.id,
            observeArtworkUseCase = observeArtworkUseCase,
            getPeopleUseCase = getPeopleUseCase,
            tokenDataStore = tokenDataStore,
            catalogSyncCoordinator = mockk<CatalogSyncCoordinator> { every { state } returns syncState },
            progressTracker = progressTracker,
            databaseRepository = databaseRepository,
            urlLauncher = urlLauncher
        )

        viewModel.uiState.test {
            val state = awaitItem()
            state.state shouldBe State.Error()
        }
    }

    context("Manual identification") {

        fun showWith(artwork: Artwork = MediaMockups.showArtwork, fileName: String? = null, folder: String? = null) {
            val episodes = MediaMockups.episodes.mapIndexed { index, episode ->
                if (index != 0) return@mapIndexed episode
                var file = episode.file
                if (fileName != null) file = file.copy(name = fileName)
                if (folder != null) file = file.copy(realPath = "$folder/${file.name}")
                episode.copy(file = file)
            }
            observeArtworkUseCase = mockk {
                every { this@mockk(any()) } returns flowOf(
                    State.Content(MediaMockups.fullShow.copy(artwork = artwork, episodes = episodes.toImmutableList()))
                )
            }
            updateVm()
        }

        suspend fun identification(): IdentificationAvailability =
            (viewModel.uiState.first { it.state is State.Content }.state as State.Content).content.identification

        test("offered on a Show with a TMDB token") {
            identification() shouldBe IdentificationAvailability.ENABLED
        }

        test("hidden without TMDB token") {
            token.value = ""
            updateVm()
            identification() shouldBe IdentificationAvailability.HIDDEN
        }

        test("offered when the name of one of the files carries a TMDB ID") {
            showWith(fileName = "Dark S01E01 {tmdb-70523}.mkv")
            identification() shouldBe IdentificationAvailability.ENABLED
        }

        test("offered when the folder of one of the files carries a TMDB ID") {
            showWith(folder = "Dark {tmdb-70523}")
            identification() shouldBe IdentificationAvailability.ENABLED
        }

        test("hidden on the Unknown Artwork") {
            showWith(artwork = Artwork.UNKNOWN)
            identification() shouldBe IdentificationAvailability.HIDDEN
        }

        test("disabled during a Sync, enabled again once it ends") {
            syncState.value = SyncState.Syncing(type = SyncType.LIGHT)
            updateVm()
            viewModel.uiState.test {
                (awaitItem().state as State.Content).content.identification shouldBe IdentificationAvailability.DISABLED
                syncState.value = SyncState.Idle()
                (awaitItem().state as State.Content).content.identification shouldBe IdentificationAvailability.ENABLED
            }
        }

        test("the dialog opens only when the option is enabled") {
            syncState.value = SyncState.Syncing(type = SyncType.LIGHT)
            updateVm()
            viewModel.uiState.test {
                awaitItem()
                viewModel.handleIntent(ShowIntent.ShowIdentificationDialog)
                expectNoEvents()

                syncState.value = SyncState.Idle()
                awaitItem()
                viewModel.handleIntent(ShowIntent.ShowIdentificationDialog)
                (awaitItem().state as State.Content).content.dialog shouldBe ShowDialog.Identification
            }
        }

        test("once identified, the dialog closes and the new Artwork is sent with its type") {
            viewModel.uiState.test {
                awaitItem()
                viewModel.handleIntent(ShowIntent.ShowIdentificationDialog)
                awaitItem()
                viewModel.event.test {
                    viewModel.handleIntent(ShowIntent.OnIdentified(artworkId = 42L, type = ContentType.SHOW))
                    awaitItem() shouldBe ShowEvent.Identified(artworkId = 42L, type = ContentType.SHOW)
                }
                (awaitItem().state as State.Content).content.dialog shouldBe null
            }
        }

    }

    context("ToggleShowLogo") {

        test("hides the Logo when showLogo is true") {
            viewModel.uiState.test {
                awaitItem()

                viewModel.handleIntent(ShowIntent.ToggleShowLogo)

                coVerify(exactly = 1) {
                    databaseRepository.setArtworkShowLogo(artworkId = MediaMockups.showArtwork.id, showLogo = false)
                }
            }
        }

        test("shows the Logo when showLogo is false") {
            observeArtworkUseCase = mockk {
                every { this@mockk(any()) } returns flowOf(
                    State.Content(MediaMockups.fullShow.copy(artwork = MediaMockups.showArtwork.copy(showLogo = false)))
                )
            }
            updateVm()

            viewModel.uiState.test {
                awaitItem()

                viewModel.handleIntent(ShowIntent.ToggleShowLogo)

                coVerify(exactly = 1) {
                    databaseRepository.setArtworkShowLogo(artworkId = MediaMockups.showArtwork.id, showLogo = true)
                }
            }
        }

    }

})
