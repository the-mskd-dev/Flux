package com.mskd.flux.features.season.presentation

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.mskd.flux.configs.fluxExtensions
import com.mskd.flux.core.model.artwork.ContentType
import com.mskd.flux.core.model.artwork.Episode
import com.mskd.flux.core.model.artwork.FullArtwork
import com.mskd.flux.core.model.artwork.Season
import com.mskd.flux.core.model.artwork.Status
import com.mskd.flux.core.model.core.State
import com.mskd.flux.features.artwork.domain.usecase.observeArtwork.ObserveArtworkUseCase
import com.mskd.flux.features.artwork.fake.FakeObserveArtworkUseCase
import com.mskd.flux.features.catalog.domain.coordinator.CatalogSyncCoordinator
import com.mskd.flux.features.catalog.domain.model.SyncState
import com.mskd.flux.features.player.domain.playback.PlaybackLaunch
import com.mskd.flux.features.player.domain.playback.PlaybackOutcome
import com.mskd.flux.features.progress.domain.ProgressTracker
import com.mskd.flux.features.settings.domain.datastore.SettingsDataStore
import com.mskd.flux.features.token.domain.datastore.TokenDataStore
import com.mskd.flux.mockups.MediaMockups
import com.mskd.flux.system.FilesLauncher
import com.mskd.flux.system.UrlLauncher
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf

class SeasonViewModelTest : FunSpec({

    fluxExtensions()

    lateinit var viewModel: SeasonViewModel
    lateinit var settingsDataStore: SettingsDataStore
    lateinit var tokenDataStore: TokenDataStore
    lateinit var filesLauncher: FilesLauncher
    lateinit var urlLauncher: UrlLauncher
    lateinit var observeArtworkUseCase: ObserveArtworkUseCase
    lateinit var progressTracker: ProgressTracker
    lateinit var playbackLaunch: PlaybackLaunch

    val updateVm: (id: Long, season: Int) -> Unit = { id, season ->

        filesLauncher = mockk(relaxed = true)
        urlLauncher = mockk(relaxed = true)
        progressTracker = mockk(relaxed = true)
        playbackLaunch = mockk(relaxed = true)

        viewModel = SeasonViewModel(
            artworkId = id,
            season = season,
            observeArtworkUseCase = observeArtworkUseCase,
            settingsDataStore = settingsDataStore,
            tokenDataStore = tokenDataStore,
            catalogSyncCoordinator = mockk<CatalogSyncCoordinator> { every { state } returns MutableStateFlow(SyncState.Idle()) },
            progressTracker = progressTracker,
            playbackLaunch = playbackLaunch,
            filesLauncher = filesLauncher,
            urlLauncher = urlLauncher,
        )

    }

    beforeTest {

        observeArtworkUseCase = FakeObserveArtworkUseCase()

        tokenDataStore = mockk(relaxed = true) {
            coEvery { tokenIsAvailable() } returns true
            every { flow } returns MutableStateFlow("token")
        }

        settingsDataStore = mockk(relaxed = true) {
            every { flow } returns MutableStateFlow(SettingsDataStore.State())
        }

        updateVm(MediaMockups.showArtwork.id, 1)

    }

    context("loading") {

        test("lists the episodes of its season only and selects the first one to watch") {
            viewModel.uiState.test {
                val state = awaitItem().state
                state.shouldBeInstanceOf<State.Content<SeasonContent>>()
                val content = state.content
                content.fullShow.artwork shouldBe MediaMockups.showArtwork
                content.season shouldBe 1
                content.episodes shouldBe listOf(MediaMockups.episode1, MediaMockups.episode2)
                content.selectedEpisode shouldBe MediaMockups.episode1
                content.title shouldBe MediaMockups.season1.title
                content.posterPath shouldBe MediaMockups.season1.imagePath
                content.dialog shouldBe null
            }
        }

        test("posterPath falls back to the Show poster when the season has no poster") {
            val showWithBlankSeasonPoster = MediaMockups.fullShow.copy(
                artwork = MediaMockups.showArtwork.copy(customPosterPath = "/custom_show_poster.jpg"),
                seasons = MediaMockups.seasons.map {
                    if (it.season == 1) it.copy(imagePath = "  ") else it
                }.toImmutableList(),
            )
            observeArtworkUseCase = mockk { every { this@mockk(any()) } returns flowOf(State.Content(showWithBlankSeasonPoster)) }
            updateVm(MediaMockups.showArtwork.id, 1)

            viewModel.uiState.test {
                val content = (awaitItem().state as State.Content).content
                content.posterPath shouldBe "/custom_show_poster.jpg"
            }
        }

        test("posterPath falls back to the Show TMDB poster when season metadata is missing") {
            val showWithoutSeasonMetadata = MediaMockups.fullShow.copy(
                seasons = emptyList<Season>().toImmutableList(),
            )
            observeArtworkUseCase = mockk { every { this@mockk(any()) } returns flowOf(State.Content(showWithoutSeasonMetadata)) }
            updateVm(MediaMockups.showArtwork.id, 1)

            viewModel.uiState.test {
                val content = (awaitItem().state as State.Content).content
                content.posterPath shouldBe MediaMockups.showArtwork.imagePath
            }
        }

        test("another season lists its own episodes") {
            updateVm(MediaMockups.showArtwork.id, 2)
            viewModel.uiState.test {
                val content = (awaitItem().state as State.Content).content
                content.season shouldBe 2
                content.episodes shouldBe listOf(MediaMockups.episode3)
                content.selectedEpisode shouldBe MediaMockups.episode3
            }
        }

        test("a movie cannot be shown as a season") {
            updateVm(MediaMockups.movieArtwork.id, 1)
            viewModel.uiState.test {
                awaitItem().state shouldBe State.Error()
            }
        }

        test("an unknown artwork is an error") {
            updateVm(-999L, 1)
            viewModel.uiState.test {
                awaitItem().state shouldBe State.Error()
            }
        }

    }

    /** The current content, when the last intent may not have changed it. */
    fun current(): SeasonContent = (viewModel.uiState.value.state as State.Content).content

    suspend fun ReceiveTurbine<SeasonUiState>.content(): SeasonContent =
        (expectMostRecentItem().state as State.Content).content

    test("on back tap") {
        viewModel.event.test {
            viewModel.handleIntent(SeasonIntent.OnBackTap)
            awaitItem() shouldBe SeasonEvent.BackToPreviousScreen
        }
    }

    context("playback") {

        test("the Internal player outcome selects the episode and opens the Internal player") {
            coEvery { playbackLaunch.play(media = MediaMockups.episode2, forceInternal = false) } returns
                PlaybackOutcome.OpenInternalPlayer(MediaMockups.episode2)
            viewModel.uiState.test {
                expectMostRecentItem()
                viewModel.event.test {
                    viewModel.handleIntent(SeasonIntent.PlayMedia(media = MediaMockups.episode2))
                    awaitItem() shouldBe SeasonEvent.OpenInternalPlayer(media = MediaMockups.episode2)
                }
                current().selectedEpisode shouldBe MediaMockups.episode2
                cancelAndIgnoreRemainingEvents()
            }
        }

        test("a Media handed to the External player keeps the episode selected and emits nothing") {
            coEvery { playbackLaunch.play(media = MediaMockups.episode2, forceInternal = false) } returns
                PlaybackOutcome.HandedToExternalPlayer
            viewModel.uiState.test {
                expectMostRecentItem()
                viewModel.event.test {
                    viewModel.handleIntent(SeasonIntent.PlayMedia(media = MediaMockups.episode2))
                    expectNoEvents()
                }
                current().selectedEpisode shouldBe MediaMockups.episode2
                cancelAndIgnoreRemainingEvents()
            }
        }

        test("an Unavailable Media emits nothing and is not selected") {
            coEvery { playbackLaunch.play(media = MediaMockups.episode2, forceInternal = false) } returns
                PlaybackOutcome.Unavailable
            viewModel.uiState.test {
                expectMostRecentItem()
                val before = current().selectedEpisode
                viewModel.event.test {
                    viewModel.handleIntent(SeasonIntent.PlayMedia(media = MediaMockups.episode2))
                    expectNoEvents()
                }
                current().selectedEpisode shouldBe before
                cancelAndIgnoreRemainingEvents()
            }
        }

    }

    context("episode selection") {

        test("selects the episode without launching playback or emitting events") {
            viewModel.uiState.test {
                expectMostRecentItem()
                viewModel.event.test {
                    viewModel.handleIntent(SeasonIntent.SelectEpisode(episode = MediaMockups.episode2))
                    expectNoEvents()
                }
                content().selectedEpisode shouldBe MediaMockups.episode2
                coVerify(exactly = 0) { playbackLaunch.play(any(), any()) }
            }
        }

        test("hides previously revealed episode spoilers when selecting another episode") {
            every { settingsDataStore.flow } returns MutableStateFlow(SettingsDataStore.State(blurSpoilers = true))
            updateVm(MediaMockups.showArtwork.id, 1)

            viewModel.uiState.test {
                val initial = content()
                initial.isOverviewBlurred shouldBe true
                initial.blurredEpisodeIds shouldBe setOf(MediaMockups.episode1.id, MediaMockups.episode2.id)

                viewModel.handleIntent(SeasonIntent.ToggleOverviewSpoiler)
                val revealed = content()
                revealed.isOverviewBlurred shouldBe false
                revealed.blurredEpisodeIds shouldBe setOf(MediaMockups.episode2.id)

                viewModel.handleIntent(SeasonIntent.SelectEpisode(episode = MediaMockups.episode2))
                val updated = content()
                updated.selectedEpisode shouldBe MediaMockups.episode2
                updated.isOverviewBlurred shouldBe true
                updated.blurredEpisodeIds shouldBe setOf(MediaMockups.episode1.id, MediaMockups.episode2.id)

                viewModel.handleIntent(SeasonIntent.SelectEpisode(episode = MediaMockups.episode1))
                val backToFirst = content()
                backToFirst.selectedEpisode shouldBe MediaMockups.episode1
                backToFirst.isOverviewBlurred shouldBe true
                backToFirst.blurredEpisodeIds shouldBe setOf(MediaMockups.episode1.id, MediaMockups.episode2.id)
            }
        }

        test("keeps the current episode revealed when selecting the same episode again") {
            every { settingsDataStore.flow } returns MutableStateFlow(SettingsDataStore.State(blurSpoilers = true))
            updateVm(MediaMockups.showArtwork.id, 1)

            viewModel.uiState.test {
                expectMostRecentItem()
                viewModel.handleIntent(SeasonIntent.ToggleOverviewSpoiler)
                content().isOverviewBlurred shouldBe false

                viewModel.handleIntent(SeasonIntent.SelectEpisode(episode = MediaMockups.episode1))
                val afterSameSelect = current()
                afterSameSelect.isOverviewBlurred shouldBe false
                afterSameSelect.blurredEpisodeIds shouldBe setOf(MediaMockups.episode2.id)
            }
        }

        test("hides previously revealed episode spoilers when playing another episode") {
            every { settingsDataStore.flow } returns MutableStateFlow(SettingsDataStore.State(blurSpoilers = true))
            updateVm(MediaMockups.showArtwork.id, 1)
            coEvery { playbackLaunch.play(media = MediaMockups.episode2, forceInternal = false) } returns
                PlaybackOutcome.HandedToExternalPlayer

            viewModel.uiState.test {
                expectMostRecentItem()
                viewModel.handleIntent(SeasonIntent.ToggleOverviewSpoiler)
                content().blurredEpisodeIds shouldBe setOf(MediaMockups.episode2.id)

                viewModel.handleIntent(SeasonIntent.PlayMedia(media = MediaMockups.episode2))
                val updated = content()
                updated.selectedEpisode shouldBe MediaMockups.episode2
                updated.blurredEpisodeIds shouldBe setOf(MediaMockups.episode1.id, MediaMockups.episode2.id)
            }
        }

        test("SelectNextEpisode selects the next episode and hides previously revealed spoilers") {
            every { settingsDataStore.flow } returns MutableStateFlow(SettingsDataStore.State(blurSpoilers = true))
            updateVm(MediaMockups.showArtwork.id, 1)

            viewModel.uiState.test {
                expectMostRecentItem()
                viewModel.handleIntent(SeasonIntent.ToggleOverviewSpoiler)
                content().isOverviewBlurred shouldBe false

                viewModel.handleIntent(SeasonIntent.SelectNextEpisode)
                val updated = content()
                updated.selectedEpisode shouldBe MediaMockups.episode2
                updated.isOverviewBlurred shouldBe true
                updated.blurredEpisodeIds shouldBe setOf(MediaMockups.episode1.id, MediaMockups.episode2.id)
            }
        }

        test("SelectNextEpisode does nothing when already on the last episode") {
            viewModel.uiState.test {
                expectMostRecentItem()
                viewModel.handleIntent(SeasonIntent.SelectEpisode(episode = MediaMockups.episode2))
                content().selectedEpisode shouldBe MediaMockups.episode2

                viewModel.handleIntent(SeasonIntent.SelectNextEpisode)
                current().selectedEpisode shouldBe MediaMockups.episode2
            }
        }

        test("SelectPreviousEpisode selects the previous episode") {
            viewModel.uiState.test {
                expectMostRecentItem()
                viewModel.handleIntent(SeasonIntent.SelectEpisode(episode = MediaMockups.episode2))
                content().selectedEpisode shouldBe MediaMockups.episode2

                viewModel.handleIntent(SeasonIntent.SelectPreviousEpisode)
                content().selectedEpisode shouldBe MediaMockups.episode1
            }
        }

        test("SelectPreviousEpisode does nothing when already on the first episode") {
            viewModel.uiState.test {
                expectMostRecentItem()
                current().selectedEpisode shouldBe MediaMockups.episode1

                viewModel.handleIntent(SeasonIntent.SelectPreviousEpisode)
                current().selectedEpisode shouldBe MediaMockups.episode1
            }
        }

    }

    context("watch status") {

        test("marks the first episode as watched without asking for the previous ones") {
            viewModel.uiState.test {
                expectMostRecentItem()
                viewModel.handleIntent(SeasonIntent.ChangeWatchStatus(media = MediaMockups.episode1))
                coVerify { progressTracker.setWatched(media = MediaMockups.episode1, watched = true) }
                current().dialog shouldBe null
            }
        }

        test("marking a later episode asks to mark the previous ones, which can be closed") {
            viewModel.uiState.test {
                expectMostRecentItem()
                viewModel.handleIntent(SeasonIntent.ChangeWatchStatus(media = MediaMockups.episode2))
                coVerify { progressTracker.setWatched(media = MediaMockups.episode2, watched = true) }
                content().dialog shouldBe SeasonPageDialog.EpisodeStatusConfirmation(episode = MediaMockups.episode2)

                viewModel.handleIntent(SeasonIntent.CloseDialog)
                content().dialog shouldBe null
            }
        }

        test("marking a watched episode as to watch does not ask for previous ones") {
            val watchedEpisode2 = MediaMockups.episode2.copy(status = Status.WATCHED)
            viewModel.uiState.test {
                expectMostRecentItem()
                viewModel.handleIntent(SeasonIntent.ChangeWatchStatus(media = watchedEpisode2))
                coVerify { progressTracker.setWatched(media = watchedEpisode2, watched = false) }
                current().dialog shouldBe null
            }
        }

        test("validating the dialog marks the previous episodes as watched") {
            viewModel.uiState.test {
                expectMostRecentItem()
                viewModel.handleIntent(SeasonIntent.ChangeWatchStatus(media = MediaMockups.episode2))
                content()
                viewModel.handleIntent(SeasonIntent.MarkPreviousEpisodesAsWatched)
                coVerify { progressTracker.markPreviousAsWatched(episode = MediaMockups.episode2) }
                content().dialog shouldBe null
            }
        }

        test("the previous episodes of earlier seasons count too") {
            updateVm(MediaMockups.showArtwork.id, 2)
            viewModel.uiState.test {
                expectMostRecentItem()
                viewModel.handleIntent(SeasonIntent.ChangeWatchStatus(media = MediaMockups.episode3))
                content().dialog shouldBe SeasonPageDialog.EpisodeStatusConfirmation(episode = MediaMockups.episode3)
            }
        }

        test("marking the initially selected episode as watched keeps it selected") {
            val artworkFlow = MutableStateFlow<State<FullArtwork>>(State.Content(MediaMockups.fullShow))
            observeArtworkUseCase = mockk { every { this@mockk(any()) } returns artworkFlow }
            updateVm(MediaMockups.showArtwork.id, 1)

            val watchedEpisode1 = MediaMockups.episode1.copy(status = Status.WATCHED)
            coEvery { progressTracker.setWatched(media = MediaMockups.episode1, watched = true) } coAnswers {
                artworkFlow.value = State.Content(
                    MediaMockups.fullShow.copy(
                        episodes = MediaMockups.episodes.map {
                            if (it.id == MediaMockups.episode1.id) watchedEpisode1 else it
                        }.toImmutableList()
                    )
                )
            }

            viewModel.uiState.test {
                content().selectedEpisode shouldBe MediaMockups.episode1

                viewModel.handleIntent(SeasonIntent.ChangeWatchStatus(media = MediaMockups.episode1))
                content().selectedEpisode shouldBe watchedEpisode1
            }
        }

        test("changing watch status of another episode keeps the initially selected episode") {
            val watchedEpisode1 = MediaMockups.episode1.copy(status = Status.WATCHED)
            val startedShow = MediaMockups.fullShow.copy(
                episodes = MediaMockups.episodes.map {
                    if (it.id == MediaMockups.episode1.id) watchedEpisode1 else it
                }.toImmutableList()
            )
            val artworkFlow = MutableStateFlow<State<FullArtwork>>(State.Content(startedShow))
            observeArtworkUseCase = mockk { every { this@mockk(any()) } returns artworkFlow }
            updateVm(MediaMockups.showArtwork.id, 1)

            coEvery { progressTracker.setWatched(media = watchedEpisode1, watched = false) } coAnswers {
                artworkFlow.value = State.Content(MediaMockups.fullShow)
            }

            viewModel.uiState.test {
                content().selectedEpisode shouldBe MediaMockups.episode2

                viewModel.handleIntent(SeasonIntent.ChangeWatchStatus(media = watchedEpisode1))
                content().selectedEpisode shouldBe MediaMockups.episode2
            }
        }

        test("re-selects the first episode to watch if the currently selected episode disappears") {
            val artworkFlow = MutableStateFlow<State<FullArtwork>>(State.Content(MediaMockups.fullShow))
            observeArtworkUseCase = mockk { every { this@mockk(any()) } returns artworkFlow }
            updateVm(MediaMockups.showArtwork.id, 1)

            viewModel.uiState.test {
                content().selectedEpisode shouldBe MediaMockups.episode1

                artworkFlow.value = State.Content(
                    MediaMockups.fullShow.copy(
                        episodes = listOf(MediaMockups.episode2, MediaMockups.episode3).toImmutableList()
                    )
                )
                content().selectedEpisode shouldBe MediaMockups.episode2
            }
        }

    }

    context("reset progress") {

        test("the dialog opens and closes") {
            viewModel.uiState.test {
                expectMostRecentItem()
                viewModel.handleIntent(SeasonIntent.ShowResetProgressDialog)
                content().dialog shouldBe SeasonPageDialog.ResetProgressConfirmation
                viewModel.handleIntent(SeasonIntent.CloseDialog)
                content().dialog shouldBe null
            }
        }

        test("resets the season only, selects its first episode and closes the dialog") {
            updateVm(MediaMockups.showArtwork.id, 1)
            viewModel.uiState.test {
                expectMostRecentItem()
                viewModel.handleIntent(SeasonIntent.PlayMedia(MediaMockups.episode2))
                viewModel.handleIntent(SeasonIntent.ShowResetProgressDialog)
                content().selectedEpisode shouldBe MediaMockups.episode2

                viewModel.handleIntent(SeasonIntent.ResetProgress)
                coVerify { progressTracker.resetProgress(artwork = MediaMockups.showArtwork, season = 1) }
                val content = content()
                content.selectedEpisode shouldBe MediaMockups.episode1
                content.dialog shouldBe null
            }
        }

    }

    context("links") {

        test("more info opens the TMDB page of the season") {
            viewModel.uiState.test {
                expectMostRecentItem()
                viewModel.handleIntent(SeasonIntent.OpenSeasonInfo)
                verify { urlLauncher.open(url = MediaMockups.season1.infoUrl) }
            }
        }

        test("episode info opens the TMDB page of the episode") {
            viewModel.handleIntent(SeasonIntent.OpenEpisodeInfo(MediaMockups.episode1))
            verify { urlLauncher.open(url = MediaMockups.episode1.infoUrl) }
        }

        test("open file explorer opens the file of the episode") {
            viewModel.handleIntent(SeasonIntent.OpenFileExplorer(MediaMockups.episode1))
            verify { filesLauncher.open(file = MediaMockups.episode1.file) }
        }

    }

    context("gallery") {

        test("the artwork image opens the gallery of the Show when a token is available") {
            viewModel.uiState.test {
                expectMostRecentItem()
                viewModel.event.test {
                    viewModel.handleIntent(SeasonIntent.OnArtworkImageClick)
                    awaitItem() shouldBe SeasonEvent.NavigateToGallery(artworkId = MediaMockups.showArtwork.id, contentType = ContentType.SHOW)
                }
            }
        }

        test("does nothing without token") {
            coEvery { tokenDataStore.tokenIsAvailable() } returns false
            viewModel.uiState.test {
                expectMostRecentItem()
                viewModel.event.test {
                    viewModel.handleIntent(SeasonIntent.OnArtworkImageClick)
                    expectNoEvents()
                }
            }
        }

    }

    context("spoiler masking") {

        val settingsFlow = MutableStateFlow(SettingsDataStore.State(blurSpoilers = true))
        val ep1 = MediaMockups.episode1
        val seasonIds = setOf(MediaMockups.episode1.id, MediaMockups.episode2.id)

        fun open(episodes: List<Episode> = MediaMockups.episodes, blurSpoilers: Boolean = true) {
            settingsFlow.value = SettingsDataStore.State(blurSpoilers = blurSpoilers)
            every { settingsDataStore.flow } returns settingsFlow
            observeArtworkUseCase = mockk {
                every { this@mockk(any()) } returns flowOf(State.Content(MediaMockups.fullShow.copy(episodes = episodes.toImmutableList())))
            }
            updateVm(MediaMockups.showArtwork.id, 1)
        }

        suspend fun blurredIds(): Set<Long> =
            (viewModel.uiState.first { it.state is State.Content }.state as State.Content).content.blurredEpisodeIds

        test("nothing is masked when the option is disabled") {
            open(blurSpoilers = false)
            blurredIds() shouldBe emptySet()
        }

        test("the episodes to watch of the season are masked, not those of other seasons") {
            open()
            blurredIds() shouldBe seasonIds
        }

        test("watching and watched episodes are readable") {
            open(episodes = listOf(MediaMockups.episode1, MediaMockups.episode2.copy(status = Status.IS_WATCHING)))
            blurredIds() shouldBe setOf(ep1.id)
        }

        test("unknown artwork episodes are never masked") {
            open(episodes = listOf(MediaMockups.unknownEpisode.copy(season = 1)))
            blurredIds() shouldBe emptySet()
        }

        test("toggling the option while the page is open updates the state") {
            open(blurSpoilers = false)
            viewModel.uiState.test {
                content().blurredEpisodeIds shouldBe emptySet()
                settingsFlow.value = SettingsDataStore.State(blurSpoilers = true)
                content().blurredEpisodeIds shouldBe seasonIds
            }
        }

        test("toggling overview reveals then hides the selected episode, keeping it marked as spoiler") {
            open()
            viewModel.uiState.test {
                content().blurredEpisodeIds shouldBe seasonIds
                viewModel.handleIntent(SeasonIntent.ToggleOverviewSpoiler)
                val revealed = content()
                revealed.blurredEpisodeIds shouldBe seasonIds - ep1.id
                revealed.isOverviewSpoiler shouldBe true
                viewModel.handleIntent(SeasonIntent.ToggleOverviewSpoiler)
                content().blurredEpisodeIds shouldBe seasonIds
            }
        }

        test("tapping the artwork image opens the gallery without revealing the masked episode") {
            open()
            viewModel.uiState.test {
                content().isOverviewBlurred shouldBe true
                viewModel.event.test {
                    viewModel.handleIntent(SeasonIntent.OnArtworkImageClick)
                    awaitItem() shouldBe SeasonEvent.NavigateToGallery(
                        artworkId = MediaMockups.showArtwork.id,
                        contentType = ContentType.SHOW,
                    )
                }
                current().isOverviewBlurred shouldBe true
                current().blurredEpisodeIds shouldBe seasonIds
            }
        }

    }

    context("overview") {

        val settingsFlow = MutableStateFlow(SettingsDataStore.State(blurSpoilers = true))

        fun open(
            episodes: List<Episode> = MediaMockups.episodes,
            seasons: List<Season> = MediaMockups.seasons,
            description: String = "Show description",
            blurSpoilers: Boolean = true,
        ) {
            settingsFlow.value = SettingsDataStore.State(blurSpoilers = blurSpoilers)
            every { settingsDataStore.flow } returns settingsFlow
            val show = MediaMockups.fullShow.copy(
                artwork = MediaMockups.showArtwork.copy(description = description),
                seasons = seasons.toImmutableList(),
                episodes = episodes.toImmutableList(),
            )
            observeArtworkUseCase = mockk { every { this@mockk(any()) } returns flowOf(State.Content<FullArtwork>(show)) }
            updateVm(MediaMockups.showArtwork.id, 1)
        }

        suspend fun loaded(): SeasonContent =
            (viewModel.uiState.first { it.state is State.Content }.state as State.Content).content

        val started = MediaMockups.episodes.map { if (it.id == MediaMockups.episode1.id) it.copy(status = Status.WATCHED) else it }

        test("toggling reveals then hides the season description") {
            open()
            viewModel.uiState.test {
                content().isOverviewBlurred shouldBe true
                viewModel.handleIntent(SeasonIntent.ToggleOverviewSpoiler)
                content().isOverviewBlurred shouldBe false
                viewModel.handleIntent(SeasonIntent.ToggleOverviewSpoiler)
                content().isOverviewBlurred shouldBe true
            }
        }

        test("a started season shows the next episode to watch, masked until revealed") {
            open(episodes = started)
            viewModel.uiState.test {
                content().isOverviewBlurred shouldBe true

                viewModel.handleIntent(SeasonIntent.ToggleOverviewSpoiler)
                content().isOverviewBlurred shouldBe false
            }
        }

        test("an episode in progress is shown and readable") {
            val episodes = MediaMockups.episodes.map { if (it.id == MediaMockups.episode1.id) it.copy(status = Status.IS_WATCHING) else it }
            open(episodes = episodes)
            val content = loaded()
            content.isOverviewBlurred shouldBe false
        }

        test("the season description is readable when the option is disabled") {
            open(blurSpoilers = false)
            loaded().isOverviewBlurred shouldBe false
        }

    }

})
