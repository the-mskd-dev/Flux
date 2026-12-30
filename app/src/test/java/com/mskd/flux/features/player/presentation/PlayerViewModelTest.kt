package com.mskd.flux.features.player.presentation

import android.graphics.Bitmap
import androidx.lifecycle.viewModelScope
import androidx.media3.common.Player
import app.cash.turbine.test
import com.mskd.flux.configs.fluxExtensions
import com.mskd.flux.core.model.artwork.Artwork
import com.mskd.flux.core.model.artwork.FullArtwork
import com.mskd.flux.core.model.core.State
import com.mskd.flux.core.model.language.Language
import com.mskd.flux.core.model.player.PlayerTrack
import com.mskd.flux.features.artwork.domain.usecase.observeArtwork.ObserveArtworkUseCase
import com.mskd.flux.features.artwork.fake.FakeObserveArtworkUseCase
import com.mskd.flux.features.files.domain.model.ExternalSubtitle
import com.mskd.flux.features.files.domain.usecase.GetSubtitlesUseCase
import com.mskd.flux.features.player.data.PipIsEnabledUseCase
import com.mskd.flux.features.player.domain.datastore.PlayerDataStore
import com.mskd.flux.features.player.domain.datastore.SubtitlesDataStore
import com.mskd.flux.features.player.domain.manager.PlayerManager
import com.mskd.flux.features.player.domain.manager.SeekPrecision
import com.mskd.flux.features.player.domain.model.CueAnchor
import com.mskd.flux.features.player.domain.model.DecoderMode
import com.mskd.flux.features.player.domain.model.MediaInfo
import com.mskd.flux.features.player.domain.model.PlayerParams
import com.mskd.flux.features.player.domain.model.ScreenFormat
import com.mskd.flux.features.player.domain.model.SubtitleBitmap
import com.mskd.flux.features.player.domain.model.SubtitleCue
import com.mskd.flux.features.player.domain.model.SubtitleImage
import com.mskd.flux.features.player.domain.model.SubtitleStyle
import com.mskd.flux.features.player.domain.model.VideoChapter
import com.mskd.flux.features.player.domain.model.VideoChapterType
import com.mskd.flux.features.player.domain.usecase.GetChaptersUseCase
import com.mskd.flux.features.player.domain.usecase.SaveTrackLanguageUseCase
import com.mskd.flux.features.player.fake.PlayerTestCases
import com.mskd.flux.features.progress.domain.ProgressTracker
import com.mskd.flux.mockups.MediaMockups
import com.mskd.flux.mockups.PlayerMockups
import com.mskd.flux.utils.Constants
import com.mskd.flux.utils.extensions.lastEpisode
import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.mockk
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerViewModelTest : FunSpec({

    val testDispatcher = fluxExtensions()

    lateinit var viewModel: PlayerViewModel<Player>
    lateinit var observeArtworkUseCase: ObserveArtworkUseCase
    lateinit var playerDataStore: PlayerDataStore
    lateinit var subtitlesDataStore: SubtitlesDataStore
    lateinit var progressTracker: ProgressTracker
    lateinit var playerManager: PlayerManager<Player>
    lateinit var player: Player
    lateinit var pipIsEnabledUseCase: PipIsEnabledUseCase
    lateinit var getSubtitlesUseCase: GetSubtitlesUseCase
    lateinit var saveTrackLanguageUseCase: SaveTrackLanguageUseCase
    lateinit var getChaptersUseCase: GetChaptersUseCase

    var isVmInitialized = false

    fun updateVm(mediaId: Long = MediaMockups.episode1.mediaId) {
        if (isVmInitialized) {
            viewModel.viewModelScope.cancel()
        }

        val media = MediaMockups.allMedias.find { it.mediaId == mediaId }
        media?.let { observeArtworkUseCase(it.artworkId) }
        val playerParams = PlayerParams(
            mediaId = mediaId,
            artworkId = media?.artworkId ?: Artwork.UNKNOWN_ID
        )

        viewModel = PlayerViewModel(
            params = playerParams,
            observeArtworkUseCase = observeArtworkUseCase,
            playerDataStore = playerDataStore,
            subtitlesDataStore = subtitlesDataStore,
            playerManager = playerManager,
            pipIsEnabledUseCase = pipIsEnabledUseCase,
            progressTracker = progressTracker,
            getSubtitlesUseCase = getSubtitlesUseCase,
            saveTrackLanguageUseCase = saveTrackLanguageUseCase,
            getChaptersUseCase = getChaptersUseCase,
        )
        isVmInitialized = true

    }

    afterTest {
        if (isVmInitialized) {
            viewModel.viewModelScope.cancel()
            isVmInitialized = false
        }
    }

    beforeTest {

        playerDataStore = mockk(relaxed = true) {
            every { flow } returns MutableStateFlow(PlayerDataStore.State())
        }

        subtitlesDataStore = mockk(relaxed = true) {
            every { flow } returns flowOf(SubtitleStyle())
        }

        player = mockk(relaxed = true) {
            every { duration } returns 10000L
        }

        playerManager = mockk(relaxed = true) {
            every { flow } returns MutableStateFlow(PlayerManager.State.Ready(player = player))
        }

        pipIsEnabledUseCase = mockk(relaxed = true)
        getSubtitlesUseCase = mockk(relaxed = true)
        progressTracker = mockk(relaxed = true)
        coEvery { progressTracker.nextEpisode(any(), any()) } returns null
        coEvery { progressTracker.nextEpisode(media = MediaMockups.episode1, onlyAvailable = true) } returns MediaMockups.episode2
        getChaptersUseCase = mockk(relaxed = true)
        coEvery { getChaptersUseCase(any()) } returns emptyList()
        saveTrackLanguageUseCase = mockk(relaxed = true) {
            coEvery { getAudioLanguage() } returns Language.ENGLISH.code
            coEvery { getSubtitlesLanguage() } returns Language.ENGLISH.code
        }
        observeArtworkUseCase = FakeObserveArtworkUseCase()

        updateVm()

    }

    test("tracks update selects no subtitles when subtitles are disabled") {

        // Given
        coEvery { saveTrackLanguageUseCase.subtitlesEnabled() } returns false
        val tracksFlow = MutableStateFlow(PlayerManager.State.Ready(player = player))
        every { playerManager.flow } returns tracksFlow
        updateVm()

        // When
        viewModel.session.test {
            awaitItem()
            tracksFlow.value = PlayerManager.State.Ready(player = player, tracks = listOf(PlayerMockups.Subtitles.english))
            awaitItem()
            cancelAndConsumeRemainingEvents()
        }

        // Then
        coVerify { playerManager.selectTrack(track = PlayerTrack.NO_SUBTITLES) }
        coVerify(exactly = 0) { playerManager.selectTrack(track = match { it.type == PlayerTrack.Type.SUBTITLES && it != PlayerTrack.NO_SUBTITLES }) }

    }

    context("held Tracks") {

        fun tracksFlow(): MutableStateFlow<PlayerManager.State<Player>> {
            val flow = MutableStateFlow<PlayerManager.State<Player>>(PlayerManager.State.Ready(player = player))
            every { playerManager.flow } returns flow
            return flow
        }

        test("no automatic selection while the Tracks are held") {
            coEvery { saveTrackLanguageUseCase.subtitlesEnabled() } returns false
            val flow = tracksFlow()
            updateVm()
            testDispatcher.scheduler.runCurrent()
            clearMocks(playerManager, answers = false)

            flow.value = PlayerManager.State.Ready(
                player = player,
                tracks = listOf(PlayerMockups.Subtitles.english),
                keepsTrackSelection = true,
            )
            testDispatcher.scheduler.runCurrent()

            coVerify(exactly = 0) { playerManager.selectTrack(any()) }
        }

        test("a switch made while the saved languages are read is not overridden by them") {
            val audioLanguage = CompletableDeferred<String>()
            coEvery { saveTrackLanguageUseCase.getAudioLanguage() } coAnswers { audioLanguage.await() }
            val flow = tracksFlow()
            updateVm()
            testDispatcher.scheduler.runCurrent()
            clearMocks(playerManager, answers = false)

            flow.value = PlayerManager.State.Ready(player = player, keepsTrackSelection = true)
            testDispatcher.scheduler.runCurrent()
            audioLanguage.complete(Language.ENGLISH.code)
            testDispatcher.scheduler.runCurrent()

            coVerify(exactly = 0) { playerManager.selectTrack(any()) }
        }

    }

    test("interface visibility") {
        viewModel.interfaceState.test {

            // Hidden by default
            awaitItem().showInterface shouldBe false

            // Test show
            viewModel.handleIntent(PlayerIntent.ChangeInterfaceVisibility)
            awaitItem().showInterface shouldBe true

            // Test hide
            viewModel.handleIntent(PlayerIntent.ChangeInterfaceVisibility)
            awaitItem().showInterface shouldBe false

        }
    }

    context("show settings") {
        withData(
            nameFn = { it.description },
            PlayerTestCases.ShowSettings(
                description = "Show settings sheet",
                sheet = SettingsSheet.Settings,
            ),
            PlayerTestCases.ShowSettings(
                description = "Show audio sheet",
                sheet = SettingsSheet.Tracks(PlayerTrack.Type.AUDIO),
            ),
            PlayerTestCases.ShowSettings(
                description = "Show subtitles sheet",
                sheet = SettingsSheet.Settings,
            ),
            PlayerTestCases.ShowSettings(
                description = "Show media info sheet",
                sheet = SettingsSheet.MediaInfo,
            ),
            PlayerTestCases.ShowSettings(
                description = "Show subtitle style sheet",
                sheet = SettingsSheet.SubtitleStyle,
            )
        ) { testCase ->

            viewModel.interfaceState.test {

                // Skip initial
                awaitItem()

                // When
                viewModel.handleIntent(PlayerIntent.ShowSettings(sheet = testCase.sheet))

                // Then
                awaitItem().settingsSheet shouldBe testCase.sheet

            }

        }
    }

    context("save time") {
        withData(
            nameFn = { it.description },
            PlayerTestCases.SaveTime(
                description = "Movie - save time at the middle",
                artwork = MediaMockups.movieArtwork,
                media = MediaMockups.movie,
                time = MediaMockups.movie.duration.times(0.5).toLong(),
            ),
            PlayerTestCases.SaveTime(
                description = "Movie - save time at the end",
                artwork = MediaMockups.movieArtwork,
                media = MediaMockups.movie,
                time = MediaMockups.movie.duration.times(Constants.PLAYER.PROGRESS_THRESHOLD).toLong(),
            ),
            PlayerTestCases.SaveTime(
                description = "Show - save time at the middle",
                artwork = MediaMockups.showArtwork,
                media = MediaMockups.episode1,
                time = MediaMockups.episode1.duration.times(0.5).toLong(),
            ),
            PlayerTestCases.SaveTime(
                description = "Show - save time at the end",
                artwork = MediaMockups.showArtwork,
                media = MediaMockups.episode1,
                time = MediaMockups.episode1.duration.times(Constants.PLAYER.PROGRESS_THRESHOLD).toLong(),
            ),
            PlayerTestCases.SaveTime(
                description = "Show - save time for last episode at the middle",
                artwork = MediaMockups.showArtwork,
                media = MediaMockups.episodes.lastEpisode,
                time = MediaMockups.episodes.lastEpisode.duration.times(0.5).toLong(),
            ),
            PlayerTestCases.SaveTime(
                description = "Show - save time for last episode at the end",
                artwork = MediaMockups.showArtwork,
                media = MediaMockups.episodes.lastEpisode,
                time = MediaMockups.episodes.lastEpisode.duration.times(Constants.PLAYER.PROGRESS_THRESHOLD).toLong(),
            )
        ) { testCase ->

            // Given
            observeArtworkUseCase(testCase.media.artworkId)
            updateVm(mediaId = testCase.media.mediaId)

            playerManager = mockk(relaxed = true) {
                every { flow } returns MutableStateFlow(PlayerManager.State.Ready(
                    player = player,
                    duration = testCase.media.duration
                ))
                every { progress } returns MutableStateFlow(testCase.time)
            }

            updateVm(mediaId = testCase.media.mediaId)

            viewModel.session.test {

                // Skip initial
                awaitItem()

                // When
                viewModel.handleIntent(PlayerIntent.OnClosePiP)

                // Then
                coVerify { progressTracker.recordProgress(media = testCase.media, position = testCase.time, forceWatched = false) }

            }


        }
    }

    context("back tap") {
        withData(
            nameFn = { it.description },
            PlayerTestCases.PlayerBackTap(
                description = "Back tap when interface is showed",
                interfaceShowed = true,
            ),
            PlayerTestCases.PlayerBackTap(
                description = "Back tap when interface is not showed",
                interfaceShowed = false,
            )
        ) { testCase ->

            viewModel.interfaceState.test {
                awaitItem()

                if (testCase.interfaceShowed) {
                    viewModel.handleIntent(PlayerIntent.ChangeInterfaceVisibility)
                    awaitItem().showInterface shouldBe true
                }

                viewModel.event.test {
                    viewModel.handleIntent(PlayerIntent.OnBackTap)

                    if (testCase.interfaceShowed) {
                        awaitItem() shouldBe PlayerEvent.BackToPreviousScreen
                    } else {
                        expectNoEvents()
                    }
                }

                cancelAndIgnoreRemainingEvents()
            }

        }
    }

    test("toggle play button") {
        viewModel.event.test {
            viewModel.handleIntent(PlayerIntent.TogglePlayButton)
            coVerify { playerManager.togglePlay() }
        }
    }

    test("fast rewind") {
        viewModel.overlays.test {
            awaitItem()

            viewModel.handleIntent(PlayerIntent.OnFastRewind)

            awaitItem().seekOverlay shouldBe SeekOverlay(amount = viewModel.sessionContent.playerRewind, type = SeekOverlay.Type.REWIND)
            coVerify { playerManager.seekRewind(any()) }
        }
    }

    test("fast forward") {
        viewModel.overlays.test {
            awaitItem()

            viewModel.handleIntent(PlayerIntent.OnFastForward)

            awaitItem().seekOverlay shouldBe SeekOverlay(amount = viewModel.sessionContent.playerForward, type = SeekOverlay.Type.FORWARD)
            coVerify { playerManager.seekForward(any()) }

        }
    }

    test("overlay change emits neither on session nor on interface") {
        viewModel.session.test {
            awaitItem()
            viewModel.interfaceState.test {
                awaitItem()
                viewModel.overlays.test {
                    awaitItem()

                    // When
                    viewModel.handleIntent(PlayerIntent.OnFastForward)

                    // Then
                    awaitItem().seekOverlay shouldBe SeekOverlay(amount = viewModel.sessionContent.playerForward, type = SeekOverlay.Type.FORWARD)
                    cancelAndIgnoreRemainingEvents()
                }
                expectNoEvents()
            }
            expectNoEvents()
        }
    }

    test("play state change emits neither on session nor on interface") {
        val flow = MutableStateFlow<PlayerManager.State<Player>>(PlayerManager.State.Ready(player = player))
        every { playerManager.flow } returns flow
        updateVm()

        viewModel.session.test {
            awaitItem()
            viewModel.isPlaying.test {
                awaitItem() shouldBe false
                flow.value = PlayerManager.State.Ready(player = player, isPlaying = true)
                awaitItem() shouldBe true
            }
            expectNoEvents()
        }
    }

    test("seek to") {
        viewModel.event.test {
            viewModel.handleIntent(PlayerIntent.SeekTo(4L))

            coVerify { playerManager.seekTo(progress = 4L, precision = SeekPrecision.EXACT) }
        }
    }

    test("seek to forwards the requested precision") {
        viewModel.event.test {
            viewModel.handleIntent(PlayerIntent.SeekTo(7L, SeekPrecision.FAST))

            coVerify { playerManager.seekTo(progress = 7L, precision = SeekPrecision.FAST) }
        }
    }

    test("media previous restarts the media exactly without touching play/pause") {
        viewModel.event.test {
            viewModel.handleIntent(PlayerIntent.OnMediaPrevious)

            coVerify { playerManager.seekTo(progress = 0L, precision = SeekPrecision.EXACT) }
            coVerify(exactly = 0) { playerManager.togglePlay() }
            coVerify(exactly = 0) { playerManager.play() }
            coVerify(exactly = 0) { playerManager.pause() }
        }
    }

    context("media next") {

        test("without next episode does nothing") {

            // Given
            updateVm(mediaId = MediaMockups.movie.mediaId)

            viewModel.session.test {
                awaitItem()

                // When
                viewModel.handleIntent(PlayerIntent.OnMediaNext)

                // Then
                expectNoEvents()
                viewModel.overlays.value.chapterButton shouldBe null
                coVerify(exactly = 0) { progressTracker.recordProgress(any(), any(), any()) }

                cancelAndIgnoreRemainingEvents()
            }

        }

        test("mid-episode saves the progress as is and changes the media") {

            viewModel.session.test {
                awaitItem()

                // When
                viewModel.handleIntent(PlayerIntent.OnMediaNext)

                // Then
                (awaitItem() as State.Content).content.media.mediaId shouldBe MediaMockups.episode2.mediaId
                viewModel.overlays.value.chapterButton shouldBe null
                coVerify { progressTracker.recordProgress(media = MediaMockups.episode1, position = any(), forceWatched = false) }

                cancelAndIgnoreRemainingEvents()
            }

        }

        test("while the chapter button shows next episode saves the media as watched") {

            // Given
            val progressFlow = MutableStateFlow(0L)
            playerManager = mockk(relaxed = true) {
                every { flow } returns MutableStateFlow(
                    PlayerManager.State.Ready(
                        player = player,
                        duration = MediaMockups.episode1.duration
                    )
                )
                every { progress } returns progressFlow
            }
            updateVm()

            viewModel.overlays.test {
                awaitItem()
                progressFlow.value = MediaMockups.episode1.duration - 10_000L
                awaitItem().chapterButton shouldBe ChapterButton.NextEpisode(
                    nextEpisode = MediaMockups.episode2,
                    countdown = NextEpisodeCountdown(remainingSeconds = 10, totalSeconds = 10, isPaused = true),
                )

                // When
                viewModel.handleIntent(PlayerIntent.OnMediaNext)

                // Then
                awaitItem().chapterButton shouldBe null
                coVerify { progressTracker.recordProgress(media = MediaMockups.episode1, position = any(), forceWatched = true) }

                cancelAndIgnoreRemainingEvents()
            }

        }

    }

    test("artwork re-emission without media change does not emit a new state") {

        // Given
        val fullArtwork = FakeObserveArtworkUseCase()(MediaMockups.showArtwork.id).first() as State.Content
        val artworkFlow = MutableStateFlow<State<FullArtwork>>(fullArtwork)
        observeArtworkUseCase = object : ObserveArtworkUseCase {
            override fun invoke(artworkId: Long): Flow<State<FullArtwork>> = artworkFlow
        }
        updateVm()

        viewModel.session.test {
            awaitItem() shouldBe viewModel.session.value
            viewModel.session.value.shouldBeInstanceOf<State.Content<*>>()

            // When
            val show = fullArtwork.content as FullArtwork.FullShow
            artworkFlow.value = State.Content(show.copy(genres = persistentListOf()))

            // Then
            expectNoEvents()
        }

    }

    context("select track") {

        withData(
            nameFn = { it.description },
            PlayerTestCases.SelectTrack(
                description = "Select subtitle",
                track = PlayerMockups.Subtitles.english
            ),
            PlayerTestCases.SelectTrack(
                description = "Select audio",
                track = PlayerMockups.Audio.english
            ),
        ) { testCase ->

            viewModel.session.test {

                awaitItem()

                viewModel.handleIntent(PlayerIntent.SelectTrack(testCase.track))

                coVerify { playerManager.selectTrack(track = testCase.track) }
                coVerify { saveTrackLanguageUseCase(track = testCase.track) }

            }

        }

    }

    context("chapter button tap") {

        test("skip seeks to the end of the chapter") {

            // Given
            val openingChapter = VideoChapter(index = 0, start = 0L, end = 90_000L, type = VideoChapterType.OPENING)

            viewModel.session.test {
                awaitItem()

                // When
                viewModel.handleIntent(
                    PlayerIntent.OnChapterButtonTap(ChapterButton.Skip(chapter = openingChapter))
                )

                // Then
                coVerify { playerManager.seekTo(progress = openingChapter.end, precision = SeekPrecision.EXACT) }

                cancelAndIgnoreRemainingEvents()
            }

        }

        test("next episode saves the media as watched and changes the media") {

            viewModel.session.test {
                awaitItem()

                // When
                viewModel.handleIntent(
                    PlayerIntent.OnChapterButtonTap(
                        ChapterButton.NextEpisode(nextEpisode = MediaMockups.episode2)
                    )
                )

                // Then
                (awaitItem() as State.Content).content.media.mediaId shouldBe MediaMockups.episode2.mediaId
                viewModel.overlays.value.chapterButton shouldBe null
                coVerify { progressTracker.recordProgress(media = MediaMockups.episode1, position = any(), forceWatched = true) }

                cancelAndIgnoreRemainingEvents()
            }

        }

        test("null button does nothing") {

            viewModel.session.test {
                awaitItem()

                // When
                viewModel.handleIntent(PlayerIntent.OnChapterButtonTap(null))

                // Then
                expectNoEvents()
                coVerify(exactly = 0) { playerManager.seekTo(any(), any()) }
                coVerify(exactly = 0) { progressTracker.recordProgress(any(), any(), any()) }

                cancelAndIgnoreRemainingEvents()
            }

        }

    }

    context("chapter button from progress") {

        withData(
            nameFn = { it.description },
            PlayerTestCases.ChapterButtonTest(
                description = "progress in opening chapter shows the Skip button",
                chapters = listOf(
                    VideoChapter(index = 0, start = 0L, end = 90_000L, type = VideoChapterType.OPENING),
                ),
                progress = 30_000L,
                expectedChapterButton = ChapterButton.Skip(
                    chapter = VideoChapter(index = 0, start = 0L, end = 90_000L, type = VideoChapterType.OPENING)
                )
            ),
            PlayerTestCases.ChapterButtonTest(
                description = "progress in a non-final ending chapter shows the Skip button",
                chapters = listOf(
                    VideoChapter(index = 0, start = 0L, end = 90_000L, type = VideoChapterType.OPENING),
                    VideoChapter(index = 1, start = 90_000L, end = 1_200_000L, type = VideoChapterType.CHAPTER),
                    VideoChapter(index = 2, start = 1_200_000L, end = 1_300_000L, type = VideoChapterType.ENDING),
                    VideoChapter(index = 3, start = 1_300_000L, end = 1_380_000L, type = VideoChapterType.CHAPTER),
                ),
                progress = 1_250_000L,
                expectedChapterButton = ChapterButton.Skip(
                    chapter = VideoChapter(index = 2, start = 1_200_000L, end = 1_300_000L, type = VideoChapterType.ENDING)
                )
            ),
            PlayerTestCases.ChapterButtonTest(
                description = "progress in the final ending chapter shows the NextEpisode button",
                chapters = listOf(
                    VideoChapter(index = 0, start = 0L, end = 90_000L, type = VideoChapterType.OPENING),
                    VideoChapter(index = 1, start = 90_000L, end = 1_200_000L, type = VideoChapterType.CHAPTER),
                    VideoChapter(index = 2, start = 1_200_000L, end = 1_380_000L, type = VideoChapterType.ENDING),
                ),
                progress = 1_300_000L,
                expectedChapterButton = ChapterButton.NextEpisode(
                    nextEpisode = MediaMockups.episode2,
                    countdown = NextEpisodeCountdown(remainingSeconds = 10, totalSeconds = 10, isPaused = true),
                )
            ),
            PlayerTestCases.ChapterButtonTest(
                description = "progress near the end of the media shows the NextEpisode button",
                chapters = emptyList(),
                progress = 1_370_000L,
                expectedChapterButton = ChapterButton.NextEpisode(
                    nextEpisode = MediaMockups.episode2,
                    countdown = NextEpisodeCountdown(remainingSeconds = 10, totalSeconds = 10, isPaused = true),
                )
            ),
            PlayerTestCases.ChapterButtonTest(
                description = "progress in a normal chapter hides the button",
                chapters = listOf(
                    VideoChapter(index = 0, start = 0L, end = 90_000L, type = VideoChapterType.OPENING),
                    VideoChapter(index = 1, start = 90_000L, end = 1_380_000L, type = VideoChapterType.CHAPTER),
                ),
                progress = 100_000L,
                expectedChapterButton = null
            ),
        ) { testCase ->

            // Given
            getChaptersUseCase = mockk(relaxed = true)
            coEvery { getChaptersUseCase(any()) } returns testCase.chapters

            val progressFlow = MutableStateFlow(0L)
            playerManager = mockk(relaxed = true) {
                every { flow } returns MutableStateFlow(
                    PlayerManager.State.Ready(
                        player = player,
                        duration = MediaMockups.episode1.duration
                    )
                )
                every { progress } returns progressFlow
            }

            updateVm()

            viewModel.overlays.test {

                // Skip initial state & ensure the media (and so the chapters) are loaded
                awaitItem()
                coVerify { playerManager.playMedia(any(), any()) }

                // When
                progressFlow.value = testCase.progress

                // Then
                if (testCase.expectedChapterButton == null) {
                    // No new state is emitted when the button stays/becomes null
                    viewModel.overlays.value.chapterButton shouldBe null
                } else {
                    awaitItem().chapterButton shouldBe testCase.expectedChapterButton
                }

                cancelAndIgnoreRemainingEvents()
            }

        }

    }

    context("chapters list") {

        val prologue = VideoChapter(index = 0, start = 0L, end = 90_000L, type = VideoChapterType.CHAPTER, title = "Prologue")
        val partA = VideoChapter(index = 1, start = 90_000L, end = 600_000L, type = VideoChapterType.CHAPTER, title = "Part A")
        val untitled = VideoChapter(index = 2, start = 600_000L, end = 1_200_000L, type = VideoChapterType.CHAPTER)

        val progressFlow = MutableStateFlow(0L)

        fun updateVmWithChapters(chapters: List<VideoChapter>) {
            getChaptersUseCase = mockk(relaxed = true)
            coEvery { getChaptersUseCase(any()) } returns chapters

            progressFlow.value = 0L
            playerManager = mockk(relaxed = true) {
                every { flow } returns MutableStateFlow(
                    PlayerManager.State.Ready(
                        player = player,
                        duration = MediaMockups.episode1.duration
                    )
                )
                every { progress } returns progressFlow
            }

            updateVm()
        }

        context("settings row flag") {
            withData(
                nameFn = { (chapters, _) -> "${chapters.size} chapter(s)" },
                emptyList<VideoChapter>() to false,
                listOf(prologue) to false,
                listOf(prologue, partA) to true,
                listOf(prologue, partA, untitled) to true,
            ) { (chapters, expected) ->

                // Given
                updateVmWithChapters(chapters)

                // When
                val session = viewModel.session.first { it is State.Content && it.content.chapters == chapters }

                // Then
                (session as State.Content).content.showChapters shouldBe expected

            }
        }

        test("session exposes the chapters of the loaded media") {

            // Given
            updateVmWithChapters(listOf(prologue, partA))

            // When
            val session = viewModel.session.first { it is State.Content && it.content.chapters.isNotEmpty() }

            // Then
            (session as State.Content).content.chapters shouldBe listOf(prologue, partA)

        }

        test("current chapter follows progress with half-open ranges") {

            // Given
            updateVmWithChapters(listOf(prologue, partA, untitled))

            viewModel.overlays.test {
                awaitItem().currentChapter shouldBe null
                coVerify { playerManager.playMedia(any(), any()) }

                // When / Then
                progressFlow.value = 30_000L
                awaitItem().currentChapter shouldBe prologue

                progressFlow.value = partA.start
                awaitItem().currentChapter shouldBe partA

                progressFlow.value = untitled.end
                awaitItem().currentChapter shouldBe null

                cancelAndIgnoreRemainingEvents()
            }

        }

        test("current chapter is not re-emitted while it stays the same") {

            // Given
            updateVmWithChapters(listOf(prologue, partA))

            viewModel.overlays.test {
                awaitItem()
                coVerify { playerManager.playMedia(any(), any()) }

                progressFlow.value = 10_000L
                awaitItem().currentChapter shouldBe prologue

                // When
                progressFlow.value = 20_000L
                progressFlow.value = 30_000L

                // Then
                expectNoEvents()

                cancelAndIgnoreRemainingEvents()
            }

        }

        context("select chapter") {

            test("seeks exactly to the start of the chapter and closes the settings sheet") {

                // Given
                updateVmWithChapters(listOf(prologue, partA))

                viewModel.interfaceState.test {
                    awaitItem()
                    viewModel.handleIntent(PlayerIntent.ShowSettings(sheet = SettingsSheet.Chapters))
                    awaitItem().settingsSheet shouldBe SettingsSheet.Chapters

                    // When
                    viewModel.handleIntent(PlayerIntent.SelectChapter(chapter = partA))

                    // Then
                    awaitItem().settingsSheet shouldBe null
                    coVerify { playerManager.seekTo(progress = partA.start, precision = SeekPrecision.EXACT) }

                    cancelAndIgnoreRemainingEvents()
                }

            }

            test("does not touch play/pause") {

                // Given
                updateVmWithChapters(listOf(prologue, partA))

                viewModel.interfaceState.test {
                    awaitItem()

                    // When
                    viewModel.handleIntent(PlayerIntent.SelectChapter(chapter = partA))
                    viewModel.handleIntent(PlayerIntent.ShowSettings(sheet = SettingsSheet.Settings))
                    awaitItem().settingsSheet shouldBe SettingsSheet.Settings

                    // Then
                    coVerify(exactly = 0) { playerManager.togglePlay() }
                    coVerify(exactly = 0) { playerManager.play() }
                    coVerify(exactly = 0) { playerManager.pause() }

                    cancelAndIgnoreRemainingEvents()
                }

            }

        }

    }

    test("chapter button no longer offers to skip the opening once progress is on its end boundary") {

        // Given
        val opening = VideoChapter(index = 0, start = 0L, end = 90_000L, type = VideoChapterType.OPENING)
        val part = VideoChapter(index = 1, start = 90_000L, end = 1_380_000L, type = VideoChapterType.CHAPTER)
        getChaptersUseCase = mockk(relaxed = true)
        coEvery { getChaptersUseCase(any()) } returns listOf(opening, part)

        val progressFlow = MutableStateFlow(0L)
        playerManager = mockk(relaxed = true) {
            every { flow } returns MutableStateFlow(
                PlayerManager.State.Ready(
                    player = player,
                    duration = MediaMockups.episode1.duration
                )
            )
            every { progress } returns progressFlow
        }

        updateVm()

        viewModel.overlays.test {
            awaitItem()
            coVerify { playerManager.playMedia(any(), any()) }

            progressFlow.value = 30_000L
            awaitItem().chapterButton shouldBe ChapterButton.Skip(chapter = opening)

            // When
            progressFlow.value = opening.end

            // Then
            awaitItem().chapterButton shouldBe null

            cancelAndIgnoreRemainingEvents()
        }

    }

    test("next episode is searched once per media despite several progress ticks") {

        // Given
        val progressFlow = MutableStateFlow(0L)
        playerManager = mockk(relaxed = true) {
            every { flow } returns MutableStateFlow(
                PlayerManager.State.Ready(
                    player = player,
                    duration = MediaMockups.episode1.duration
                )
            )
            every { progress } returns progressFlow
        }

        updateVm()

        viewModel.overlays.test {
            awaitItem()
            coVerify { playerManager.playMedia(any(), any()) }

            // When
            progressFlow.value = 1_370_000L
            awaitItem().chapterButton shouldBe ChapterButton.NextEpisode(
                nextEpisode = MediaMockups.episode2,
                countdown = NextEpisodeCountdown(remainingSeconds = 10, totalSeconds = 10, isPaused = true),
            )
            progressFlow.value = 1_371_000L
            progressFlow.value = 1_372_000L
            progressFlow.value = 1_373_000L
            viewModel.progress.test {
                awaitItem()
                cancelAndIgnoreRemainingEvents()
            }

            // Then
            coVerify(exactly = 1) { progressTracker.nextEpisode(media = MediaMockups.episode1, onlyAvailable = true) }

            cancelAndIgnoreRemainingEvents()
        }

    }

    context("volume") {

        test("StartVolumeDrag and OnVolumeChange step smoothly in 1% increments and emit applied values") {
            every { playerManager.getVolumePercent() } returns 50
            every { playerManager.setVolumePercent(any()) } answers { firstArg() }

            viewModel.volume.test {
                viewModel.handleIntent(PlayerIntent.StartVolumeDrag)

                viewModel.handleIntent(PlayerIntent.OnVolumeChange(delta = 0.004f))
                awaitItem() shouldBe 50

                viewModel.handleIntent(PlayerIntent.OnVolumeChange(delta = 0.004f))
                awaitItem() shouldBe 51

                viewModel.handleIntent(PlayerIntent.OnVolumeChange(delta = 0.004f))
                awaitItem() shouldBe 51

                viewModel.handleIntent(PlayerIntent.OnVolumeChange(delta = 0.004f))
                awaitItem() shouldBe 52

                viewModel.handleIntent(PlayerIntent.OnVolumeChange(delta = 0.004f))
                awaitItem() shouldBe 52
            }

            coVerify(exactly = 1) { playerManager.getVolumePercent() }
            coVerifyOrder {
                playerManager.setVolumePercent(50)
                playerManager.setVolumePercent(51)
                playerManager.setVolumePercent(51)
                playerManager.setVolumePercent(52)
                playerManager.setVolumePercent(52)
            }
        }

        test("volume drag clamps to 0..100 and reverses immediately at boundaries") {
            every { playerManager.getVolumePercent() } returns 98
            every { playerManager.setVolumePercent(any()) } answers { firstArg() }

            viewModel.volume.test {
                viewModel.handleIntent(PlayerIntent.StartVolumeDrag)

                viewModel.handleIntent(PlayerIntent.OnVolumeChange(delta = 0.2f))
                awaitItem() shouldBe 100

                viewModel.handleIntent(PlayerIntent.OnVolumeChange(delta = -0.01f))
                awaitItem() shouldBe 99

                viewModel.handleIntent(PlayerIntent.OnVolumeChange(delta = -1.5f))
                awaitItem() shouldBe 0

                viewModel.handleIntent(PlayerIntent.OnVolumeChange(delta = 0.01f))
                awaitItem() shouldBe 1
            }

            coVerifyOrder {
                playerManager.setVolumePercent(100)
                playerManager.setVolumePercent(99)
                playerManager.setVolumePercent(0)
                playerManager.setVolumePercent(1)
            }
        }

        test("OnVolumeChange without prior StartVolumeDrag initializes from playerManager.getVolumePercent") {
            every { playerManager.getVolumePercent() } returns 40
            every { playerManager.setVolumePercent(any()) } answers { firstArg() }

            viewModel.volume.test {
                viewModel.handleIntent(PlayerIntent.OnVolumeChange(delta = 0.1f))
                awaitItem() shouldBe 50

                viewModel.handleIntent(PlayerIntent.OnVolumeChange(delta = 0.05f))
                awaitItem() shouldBe 55
            }

            coVerify(exactly = 1) { playerManager.getVolumePercent() }
            coVerifyOrder {
                playerManager.setVolumePercent(50)
                playerManager.setVolumePercent(55)
            }
        }

        test("StartVolumeDrag re-initializes the stepper from current player volume") {
            every { playerManager.getVolumePercent() } returnsMany listOf(50, 20)
            every { playerManager.setVolumePercent(any()) } answers { firstArg() }

            viewModel.volume.test {
                viewModel.handleIntent(PlayerIntent.StartVolumeDrag)
                viewModel.handleIntent(PlayerIntent.OnVolumeChange(delta = 0.1f))
                awaitItem() shouldBe 60

                viewModel.handleIntent(PlayerIntent.StartVolumeDrag)
                viewModel.handleIntent(PlayerIntent.OnVolumeChange(delta = 0.05f))
                awaitItem() shouldBe 25
            }

            coVerify(exactly = 2) { playerManager.getVolumePercent() }
            coVerifyOrder {
                playerManager.setVolumePercent(60)
                playerManager.setVolumePercent(25)
            }
        }

    }

    test("go to background when playing") {
        playerManager = mockk(relaxed = true) {
            every { flow } returns MutableStateFlow(
                PlayerManager.State.Ready(
                    player = player,
                    isPlaying = true,
                    duration = 10000L
                )
            )
            every { progress } returns MutableStateFlow(2000L)
        }
        updateVm()

        viewModel.session.test {
            awaitItem()

            viewModel.handleIntent(PlayerIntent.GoToBackground)

            coVerify { playerManager.pause() }
            coVerify { progressTracker.recordProgress(media = any(), position = 2000L, forceWatched = false) }
        }
    }

    test("go to background and return to foreground") {
        playerManager = mockk(relaxed = true) {
            every { flow } returns MutableStateFlow(
                PlayerManager.State.Ready(
                    player = player,
                    isPlaying = true,
                    duration = 10000L
                )
            )
            every { progress } returns MutableStateFlow(3000L)
        }
        updateVm()

        viewModel.session.test {
            awaitItem()

            viewModel.handleIntent(PlayerIntent.GoToBackground)
            coVerify { playerManager.pause() }
            coVerify { progressTracker.recordProgress(media = any(), position = 3000L, forceWatched = false) }

            viewModel.handleIntent(PlayerIntent.GoToForeground)
            coVerify { playerManager.play() }
        }
    }

    test("onCleared lifecycle disconnects player manager") {
        val method = viewModel.javaClass.getDeclaredMethod("onCleared")
        method.isAccessible = true
        method.invoke(viewModel)

        coVerify { playerManager.disconnect(any()) }
    }

    test("error state when artworkState is State.Error") {
        observeArtworkUseCase(-999L)
        updateVm(mediaId = -999L)

        viewModel.session.test {
            awaitItem() shouldBe State.Error()
        }
    }

    test("error state when playerState is PlayerManager.State.Error") {
        playerManager = mockk(relaxed = true) {
            every { flow } returns MutableStateFlow(PlayerManager.State.Error())
        }
        updateVm()

        viewModel.session.test {
            awaitItem() shouldBe State.Error()
        }
    }

    test("GoToBackground when paused saves time but does not ic_pause") {
        playerManager = mockk(relaxed = true) {
            every { flow } returns MutableStateFlow(
                PlayerManager.State.Ready(
                    player = player,
                    isPlaying = false,
                    duration = 10000L
                )
            )
            every { progress } returns MutableStateFlow(2000L)
        }
        updateVm()

        viewModel.session.test {
            awaitItem()

            viewModel.handleIntent(PlayerIntent.GoToBackground)

            coVerify(exactly = 0) { playerManager.pause() }
            coVerify { progressTracker.recordProgress(media = any(), position = 2000L, forceWatched = false) }
        }
    }

    test("select track exception safety") {
        playerDataStore = mockk(relaxed = true) {
            every { flow } returns MutableStateFlow(PlayerDataStore.State())
            coEvery { setAudioLanguage(any()) } throws RuntimeException("Mock database write failure")
        }
        saveTrackLanguageUseCase = SaveTrackLanguageUseCase(playerDataStore = playerDataStore)
        updateVm()

        viewModel.session.test {
            awaitItem()
            val track = PlayerTrack(id = "1", label = "English", language = Language.ENGLISH.code, type = PlayerTrack.Type.AUDIO)

            // Should catch and not crash
            viewModel.handleIntent(PlayerIntent.SelectTrack(track))
        }
    }


    context("playback speed") {

        test("choosing a speed hands it to the player manager") {

            // When
            viewModel.handleIntent(PlayerIntent.SetPlaybackSpeed(speed = 1.5f))

            // Then
            coVerify(timeout = 1000) { playerManager.setPlaybackSpeed(speed = 1.5f) }

        }

        test("session exposes the active speed") {

            // Given
            val flow = MutableStateFlow<PlayerManager.State<Player>>(PlayerManager.State.Ready(player = player, playbackSpeed = 0.5f))
            every { playerManager.flow } returns flow
            updateVm()

            // Then
            viewModel.session.test {
                var item = awaitItem()
                while (item !is State.Content) item = awaitItem()
                item.content.playbackSpeed shouldBe 0.5f
                cancelAndConsumeRemainingEvents()
            }

        }

        test("loading a Media resets the speed to 1x") {

            // Given
            val flow = MutableStateFlow<PlayerManager.State<Player>>(PlayerManager.State.Ready(player = player, playbackSpeed = 2f))
            every { playerManager.flow } returns flow
            updateVm()

            // When
            viewModel.session.test {
                awaitItem()
                cancelAndConsumeRemainingEvents()
            }

            // Then
            coVerify(timeout = 1000) {
                playerManager.setPlaybackSpeed(speed = 1f)
                playerManager.playMedia(any(), any())
            }

        }

    }

    context("subtitle delay") {

        fun readyFlow(delayMs: Long): MutableStateFlow<PlayerManager.State<Player>> {
            val flow = MutableStateFlow<PlayerManager.State<Player>>(PlayerManager.State.Ready(player = player, subtitleDelayMs = delayMs))
            every { playerManager.flow } returns flow
            // The manager reflects the delay it is given, as the real one does
            every { playerManager.setSubtitleDelay(any()) } answers {
                flow.value = PlayerManager.State.Ready(player = player, subtitleDelayMs = firstArg())
            }
            return flow
        }

        // The Media load resets the delay to 0: wait for it, then show the delay under test
        fun loadedVm(delayMs: Long): MutableStateFlow<PlayerManager.State<Player>> {
            val flow = readyFlow(delayMs = delayMs)
            updateVm()
            coVerify(timeout = 2000) { playerManager.playMedia(any(), any()) }
            flow.value = PlayerManager.State.Ready(player = player, subtitleDelayMs = delayMs)
            return flow
        }

        test("a step moves the delay from its current value") {

            // Given
            loadedVm(delayMs = 200L)

            // When
            viewModel.handleIntent(PlayerIntent.ChangeSubtitleDelay(deltaMs = 100L))

            // Then
            coVerify(timeout = 1000) { playerManager.setSubtitleDelay(delayMs = 300L) }

        }

        test("a negative step advances the subtitles") {

            // Given
            readyFlow(delayMs = 0L)
            updateVm()

            // When
            viewModel.handleIntent(PlayerIntent.ChangeSubtitleDelay(deltaMs = -100L))

            // Then
            coVerify(timeout = 1000) { playerManager.setSubtitleDelay(delayMs = -100L) }

        }

        test("reset returns the delay to 0") {

            // Given
            readyFlow(delayMs = -700L)
            updateVm()

            // When
            viewModel.handleIntent(PlayerIntent.ResetSubtitleDelay)

            // Then
            coVerify(timeout = 1000) { playerManager.setSubtitleDelay(delayMs = 0L) }

        }

        test("session exposes the active delay") {

            // Given
            loadedVm(delayMs = 1500L)

            // Then
            viewModel.session.test {
                var item = awaitItem()
                while (item !is State.Content) item = awaitItem()
                item.content.subtitleDelayMs shouldBe 1500L
                cancelAndConsumeRemainingEvents()
            }

        }

        test("loading a Media resets the delay to 0") {

            // Given
            readyFlow(delayMs = 900L)
            updateVm()

            // When
            viewModel.session.test {
                awaitItem()
                cancelAndConsumeRemainingEvents()
            }

            // Then
            coVerify(timeout = 1000) {
                playerManager.setSubtitleDelay(delayMs = 0L)
                playerManager.playMedia(any(), any())
            }

        }

    }

    context("media info") {

        val mediaInfo = MediaInfo(videoCodec = "H.264", width = 1920, height = 1080, audioCodec = "AAC")

        test("session exposes the Media info once the player is ready") {

            // Given
            val flow = MutableStateFlow<PlayerManager.State<Player>>(PlayerManager.State.Ready(player = player, mediaInfo = mediaInfo))
            every { playerManager.flow } returns flow
            updateVm()

            // Then
            viewModel.session.test {
                var item = awaitItem()
                while (item !is State.Content) item = awaitItem()
                item.content.mediaInfo shouldBe mediaInfo
                cancelAndConsumeRemainingEvents()
            }

        }

        test("Media info is cleared when the player reports a new Media") {

            // Given
            val flow = MutableStateFlow<PlayerManager.State<Player>>(PlayerManager.State.Ready(player = player, mediaInfo = mediaInfo))
            every { playerManager.flow } returns flow
            updateVm()

            viewModel.session.test {
                var item = awaitItem()
                while (item !is State.Content) item = awaitItem()
                item.content.mediaInfo shouldBe mediaInfo

                // When the manager loads the next Media, it publishes the state without Media info
                flow.value = PlayerManager.State.Ready(player = player)

                // Then
                var next = awaitItem()
                while (next !is State.Content || next.content.mediaInfo != null) next = awaitItem()
                next.content.mediaInfo shouldBe null
                cancelAndConsumeRemainingEvents()
            }

        }

    }

    context("boost speed") {

        fun readyFlow(speed: Float): MutableStateFlow<PlayerManager.State<Player>> {
            val flow = MutableStateFlow<PlayerManager.State<Player>>(PlayerManager.State.Ready(player = player, playbackSpeed = speed))
            every { playerManager.flow } returns flow
            // The manager reflects the speed it is given, as the real one does
            every { playerManager.setPlaybackSpeed(any()) } answers {
                flow.value = PlayerManager.State.Ready(player = player, playbackSpeed = firstArg())
            }
            return flow
        }

        // The Media load resets the speed to 1x: wait for it before driving the boost
        fun loadedVm(speed: Float): MutableStateFlow<PlayerManager.State<Player>> {
            val flow = readyFlow(speed = speed)
            updateVm()
            coVerify(timeout = 2000) { playerManager.playMedia(any(), any()) }
            flow.value = PlayerManager.State.Ready(player = player, playbackSpeed = speed)
            return flow
        }

        test("starting plays at 2x and shows the pill") {

            loadedVm(speed = 1f)

            viewModel.handleIntent(PlayerIntent.StartBoostSpeed)

            coVerify(timeout = 1000) { playerManager.setPlaybackSpeed(speed = Constants.PLAYER.BOOST_SPEED) }
            viewModel.overlays.firstWithin { it.isBoosting }.isBoosting shouldBe true

        }

        test("release restores the previous speed, whatever it was") {

            val flow = loadedVm(speed = 0.75f)

            viewModel.handleIntent(PlayerIntent.StartBoostSpeed)
            viewModel.overlays.firstWithin { it.isBoosting }
            viewModel.handleIntent(PlayerIntent.EndBoostSpeed)

            viewModel.overlays.firstWithin { !it.isBoosting }
            (flow.value as PlayerManager.State.Ready).playbackSpeed shouldBe 0.75f

        }

        test("a second start does not overwrite the speed to restore") {

            val flow = loadedVm(speed = 1.5f)

            viewModel.handleIntent(PlayerIntent.StartBoostSpeed)
            viewModel.handleIntent(PlayerIntent.StartBoostSpeed)
            viewModel.handleIntent(PlayerIntent.EndBoostSpeed)

            viewModel.overlays.firstWithin { !it.isBoosting && (flow.value as PlayerManager.State.Ready).playbackSpeed == 1.5f }

        }

        test("refused in Picture-in-Picture") {

            loadedVm(speed = 1f)

            viewModel.handleIntent(PlayerIntent.OnPipChange(isInPip = true))
            viewModel.interfaceState.firstWithin { it.isInPip }
            viewModel.handleIntent(PlayerIntent.StartBoostSpeed)
            // Sync point: the intent channel is ordered
            viewModel.handleIntent(PlayerIntent.OnPipChange(isInPip = true))

            viewModel.overlays.value.isBoosting shouldBe false
            coVerify(exactly = 0) { playerManager.setPlaybackSpeed(speed = Constants.PLAYER.BOOST_SPEED) }

        }

        test("entering Picture-in-Picture cancels an active boost") {

            val flow = loadedVm(speed = 1.25f)

            viewModel.handleIntent(PlayerIntent.StartBoostSpeed)
            viewModel.overlays.firstWithin { it.isBoosting }
            viewModel.handleIntent(PlayerIntent.OnPipChange(isInPip = true))

            viewModel.overlays.firstWithin { !it.isBoosting }
            (flow.value as PlayerManager.State.Ready).playbackSpeed shouldBe 1.25f

        }

        test("going to the background cancels an active boost") {

            val flow = loadedVm(speed = 1f)

            viewModel.handleIntent(PlayerIntent.StartBoostSpeed)
            viewModel.overlays.firstWithin { it.isBoosting }
            viewModel.handleIntent(PlayerIntent.GoToBackground)

            viewModel.overlays.firstWithin { !it.isBoosting }
            (flow.value as PlayerManager.State.Ready).playbackSpeed shouldBe 1f

        }

        test("release without a start does nothing") {

            loadedVm(speed = 1.5f)

            viewModel.handleIntent(PlayerIntent.EndBoostSpeed)
            viewModel.handleIntent(PlayerIntent.OnPipChange(isInPip = false))
            viewModel.interfaceState.firstWithin { true }

            coVerify(exactly = 0) { playerManager.setPlaybackSpeed(speed = 1.5f) }

        }

    }

    context("loading spinner") {

        fun bufferingVm(): MutableStateFlow<PlayerManager.State<Player>> {
            val flow = MutableStateFlow<PlayerManager.State<Player>>(PlayerManager.State.Ready(player = player))
            every { playerManager.flow } returns flow
            updateVm()
            return flow
        }

        fun ready(isBuffering: Boolean) = PlayerManager.State.Ready(player = player, isBuffering = isBuffering)

        fun elapse(millis: Long) {
            testDispatcher.scheduler.advanceTimeBy(millis)
            testDispatcher.scheduler.runCurrent()
        }

        test("appears after 500 ms of buffering") {

            val flow = bufferingVm()

            flow.value = ready(isBuffering = true)
            elapse(499L)
            viewModel.overlays.value.isLoading shouldBe false

            elapse(1L)
            viewModel.overlays.value.isLoading shouldBe true

        }

        test("hidden as soon as buffering ends") {

            val flow = bufferingVm()
            flow.value = ready(isBuffering = true)
            elapse(500L)

            flow.value = ready(isBuffering = false)
            testDispatcher.scheduler.runCurrent()

            viewModel.overlays.value.isLoading shouldBe false

        }

        test("a short buffering never shows it") {

            val flow = bufferingVm()

            flow.value = ready(isBuffering = true)
            elapse(300L)
            flow.value = ready(isBuffering = false)
            elapse(1_000L)

            viewModel.overlays.value.isLoading shouldBe false

        }

        test("another player change does not restart the delay") {

            val flow = bufferingVm()

            flow.value = ready(isBuffering = true)
            elapse(300L)
            flow.value = PlayerManager.State.Ready(player = player, isBuffering = true, duration = 10_000L)
            elapse(200L)

            viewModel.overlays.value.isLoading shouldBe true

        }

        test("hidden when the player fails while loading") {

            val flow = bufferingVm()
            flow.value = ready(isBuffering = true)
            elapse(500L)

            flow.value = PlayerManager.State.Error()
            testDispatcher.scheduler.runCurrent()

            viewModel.overlays.value.isLoading shouldBe false

        }

    }

    context("subtitles") {

        test("consecutive bitmap frames with distinct image references propagate through StateFlow") {
            val subtitlesFlow = MutableStateFlow<List<SubtitleCue>>(emptyList())
            playerManager = mockk(relaxed = true) {
                every { flow } returns MutableStateFlow(PlayerManager.State.Ready(player = player))
                every { subtitles } returns subtitlesFlow
            }
            updateVm()

            fun bitmapFrame() = listOf(
                SubtitleCue(
                    line = 0.8f,
                    lineAnchor = CueAnchor.START,
                    position = 0.1f,
                    positionAnchor = CueAnchor.START,
                    bitmap = SubtitleBitmap(
                        image = SubtitleImage(mockk<Bitmap>(relaxed = true)),
                        widthFraction = 0.5f,
                        heightFraction = 0.1f,
                    )
                )
            )
            val frame1 = bitmapFrame()
            val frame2 = bitmapFrame()

            viewModel.subtitles.test {
                awaitItem() shouldBe emptyList()

                subtitlesFlow.value = frame1
                awaitItem() shouldBe frame1

                subtitlesFlow.value = frame2
                awaitItem() shouldBe frame2

                subtitlesFlow.value = emptyList()
                awaitItem() shouldBe emptyList()
            }
        }

        test("forwards the full list of discovered external subtitles to PlayerManager.playMedia") {
            val discovered = listOf(
                ExternalSubtitle(
                    uri = "content://tree/doc/1",
                    fileName = "naruto_shippuuden_S01E01.fr.ass",
                    extension = "ass",
                    language = "fr",
                ),
                ExternalSubtitle(
                    uri = "content://tree/doc/2",
                    fileName = "naruto_shippuuden_S01E01.en.srt",
                    extension = "srt",
                    language = "en",
                ),
            )
            coEvery { getSubtitlesUseCase(file = MediaMockups.episode1.file) } returns discovered
            updateVm(mediaId = MediaMockups.episode1.mediaId)

            viewModel.session.test {
                var item = awaitItem()
                while (item !is State.Content) item = awaitItem()
                cancelAndConsumeRemainingEvents()
            }

            coVerify(timeout = 1000) {
                playerManager.playMedia(
                    media = MediaMockups.episode1,
                    externalSubtitles = discovered,
                )
            }
        }

    }

    context("subtitle style") {

        test("session exposes reactive subtitleStyle updates from SubtitlesDataStore") {
            val styleFlow = MutableStateFlow(SubtitleStyle())
            subtitlesDataStore = mockk(relaxed = true) {
                every { flow } returns styleFlow
            }
            updateVm()

            viewModel.session.test {
                var item = awaitItem()
                while (item !is State.Content) item = awaitItem()
                item.content.subtitleStyle shouldBe SubtitleStyle()

                val customStyle = SubtitleStyle(sizePercent = 150, backgroundOpacityPercent = 20)
                styleFlow.value = customStyle

                var updated = awaitItem()
                while (updated !is State.Content || updated.content.subtitleStyle != customStyle) {
                    updated = awaitItem()
                }
                updated.content.subtitleStyle shouldBe customStyle

                cancelAndConsumeRemainingEvents()
            }
        }

        test("SetSubtitleSize delegates to subtitlesDataStore") {
            viewModel.handleIntent(PlayerIntent.SetSubtitleSize(sizePercent = 140))

            coVerify(timeout = 1000) { subtitlesDataStore.setSizePercent(sizePercent = 140) }
        }

        test("SetSubtitleBackgroundOpacity delegates to subtitlesDataStore") {
            viewModel.handleIntent(PlayerIntent.SetSubtitleBackgroundOpacity(opacityPercent = 20))

            coVerify(timeout = 1000) { subtitlesDataStore.setBackgroundOpacityPercent(opacityPercent = 20) }
        }

        test("ResetSubtitleStyle delegates to subtitlesDataStore") {
            viewModel.handleIntent(PlayerIntent.ResetSubtitleStyle)

            coVerify(timeout = 1000) { subtitlesDataStore.reset() }
        }

    }

    context("async chapter loading") {

        test("playMedia starts immediately while chapter probing is suspended, then populates chapters") {
            val chapterDeferred = CompletableDeferred<List<VideoChapter>>()
            coEvery { getChaptersUseCase(media = MediaMockups.episode1) } coAnswers { chapterDeferred.await() }
            updateVm(mediaId = MediaMockups.episode1.mediaId)

            val loadedChapters = listOf(
                VideoChapter(index = 0, start = 0L, end = 90_000L, type = VideoChapterType.OPENING, title = "OP"),
                VideoChapter(index = 1, start = 90_000L, end = 1_200_000L, type = VideoChapterType.CHAPTER, title = "Part A"),
            )

            viewModel.session.test {
                var item = awaitItem()
                while (item !is State.Content) item = awaitItem()

                item.content.chapters shouldBe emptyList()
                coVerify(timeout = 1000) {
                    playerManager.playMedia(
                        media = MediaMockups.episode1,
                        externalSubtitles = emptyList(),
                    )
                }

                chapterDeferred.complete(loadedChapters)

                var updated = awaitItem()
                while (updated !is State.Content || updated.content.chapters != loadedChapters) {
                    updated = awaitItem()
                }
                updated.content.chapters shouldBe loadedChapters

                cancelAndConsumeRemainingEvents()
            }
        }

        test("switching to Next Episode cancels in-flight chapter probe and prevents overwriting") {
            val ep1Deferred = CompletableDeferred<List<VideoChapter>>()
            val ep2Chapters = listOf(
                VideoChapter(index = 0, start = 0L, end = 60_000L, type = VideoChapterType.OPENING, title = "OP2"),
            )
            coEvery { getChaptersUseCase(media = MediaMockups.episode1) } coAnswers { ep1Deferred.await() }
            coEvery { getChaptersUseCase(media = MediaMockups.episode2) } returns ep2Chapters
            updateVm(mediaId = MediaMockups.episode1.mediaId)

            viewModel.session.test {
                var item = awaitItem()
                while (item !is State.Content) item = awaitItem()

                viewModel.handleIntent(PlayerIntent.OnMediaNext)

                var ep2Session = awaitItem()
                while (ep2Session !is State.Content || ep2Session.content.media.mediaId != MediaMockups.episode2.mediaId || ep2Session.content.chapters != ep2Chapters) {
                    ep2Session = awaitItem()
                }

                // Late completion of episode 1's probe must not overwrite episode 2's chapters
                val staleChapters = listOf(
                    VideoChapter(index = 0, start = 0L, end = 10_000L, type = VideoChapterType.CHAPTER, title = "Stale"),
                )
                ep1Deferred.complete(staleChapters)

                ep2Session.content.chapters shouldBe ep2Chapters
                expectNoEvents()
                cancelAndConsumeRemainingEvents()
            }
        }

        test("switching from an episode with chapters to Next Episode clears stale chapters while probing") {
            val ep1Chapters = listOf(
                VideoChapter(index = 0, start = 0L, end = 90_000L, type = VideoChapterType.OPENING, title = "OP1"),
            )
            val ep2Deferred = CompletableDeferred<List<VideoChapter>>()
            coEvery { getChaptersUseCase(media = MediaMockups.episode1) } returns ep1Chapters
            coEvery { getChaptersUseCase(media = MediaMockups.episode2) } coAnswers { ep2Deferred.await() }
            updateVm(mediaId = MediaMockups.episode1.mediaId)

            viewModel.session.test {
                var item = awaitItem()
                while (item !is State.Content || item.content.chapters != ep1Chapters) {
                    item = awaitItem()
                }

                viewModel.handleIntent(PlayerIntent.OnMediaNext)

                var ep2Session = awaitItem()
                while (ep2Session !is State.Content || ep2Session.content.media.mediaId != MediaMockups.episode2.mediaId) {
                    ep2Session = awaitItem()
                }
                ep2Session.content.chapters shouldBe emptyList()

                cancelAndConsumeRemainingEvents()
            }
        }

    }

    context("auto-play next episode") {

        fun setupAutoPlay(
            mediaId: Long = MediaMockups.episode1.mediaId,
            duration: Long = MediaMockups.episode1.duration,
            isPlaying: Boolean = true,
            isEnded: Boolean = false,
            playbackSpeed: Float = 1f,
            autoPlayEnabled: Boolean = true,
            countdownSeconds: Int = 5,
            chapters: List<VideoChapter> = emptyList(),
        ): Triple<MutableStateFlow<PlayerManager.State<Player>>, MutableStateFlow<Long>, MutableStateFlow<PlayerDataStore.State>> {
            val playerPrefsFlow = MutableStateFlow(
                PlayerDataStore.State(
                    autoPlayNextEpisode = autoPlayEnabled,
                    autoPlayCountdown = countdownSeconds,
                )
            )
            every { playerDataStore.flow } returns playerPrefsFlow
            coEvery { getChaptersUseCase(any()) } returns chapters

            val playerStateFlow = MutableStateFlow<PlayerManager.State<Player>>(
                PlayerManager.State.Ready(
                    player = player,
                    isPlaying = isPlaying,
                    isEnded = isEnded,
                    duration = duration,
                    playbackSpeed = playbackSpeed,
                )
            )
            val progressFlow = MutableStateFlow(0L)
            playerManager = mockk(relaxed = true) {
                every { flow } returns playerStateFlow
                every { progress } returns progressFlow
            }
            updateVm(mediaId = mediaId)
            return Triple(playerStateFlow, progressFlow, playerPrefsFlow)
        }

        test("countdown starts on last 15s, ticks in real seconds independent of speed, and advances at 0") {
            val (_, progressFlow, _) = setupAutoPlay(playbackSpeed = 2f, countdownSeconds = 5)

            viewModel.session.test {
                var item = awaitItem()
                while (item !is State.Content) item = awaitItem()

                progressFlow.value = MediaMockups.episode1.duration - 10_000L
                testDispatcher.scheduler.runCurrent()

                viewModel.overlays.value.chapterButton shouldBe ChapterButton.NextEpisode(
                    nextEpisode = MediaMockups.episode2,
                    countdown = NextEpisodeCountdown(remainingSeconds = 5, totalSeconds = 5, isPaused = false),
                )

                testDispatcher.scheduler.advanceTimeBy(1_000L)
                testDispatcher.scheduler.runCurrent()
                viewModel.overlays.value.chapterButton shouldBe ChapterButton.NextEpisode(
                    nextEpisode = MediaMockups.episode2,
                    countdown = NextEpisodeCountdown(remainingSeconds = 4, totalSeconds = 5, isPaused = false),
                )

                testDispatcher.scheduler.advanceTimeBy(4_000L)
                testDispatcher.scheduler.runCurrent()

                var next = awaitItem()
                while (next !is State.Content || next.content.media.mediaId != MediaMockups.episode2.mediaId) {
                    next = awaitItem()
                }
                coVerify(exactly = 1) {
                    progressTracker.recordProgress(media = MediaMockups.episode1, position = any(), forceWatched = true)
                }
                cancelAndConsumeRemainingEvents()
            }
        }

        test("countdown starts on last Ending chapter") {
            val chapters = listOf(
                VideoChapter(index = 0, start = 0L, end = 90_000L, type = VideoChapterType.OPENING),
                VideoChapter(index = 1, start = 90_000L, end = 1_200_000L, type = VideoChapterType.CHAPTER),
                VideoChapter(index = 2, start = 1_200_000L, end = 1_380_000L, type = VideoChapterType.ENDING),
            )
            val (_, progressFlow, _) = setupAutoPlay(chapters = chapters, countdownSeconds = 5)

            viewModel.session.test {
                var item = awaitItem()
                while (item !is State.Content || item.content.chapters != chapters) item = awaitItem()

                progressFlow.value = 1_250_000L
                testDispatcher.scheduler.runCurrent()

                viewModel.overlays.value.chapterButton shouldBe ChapterButton.NextEpisode(
                    nextEpisode = MediaMockups.episode2,
                    countdown = NextEpisodeCountdown(remainingSeconds = 5, totalSeconds = 5, isPaused = false),
                )
                cancelAndConsumeRemainingEvents()
            }
        }

        test("duration 0 with progress 0 does not falsely trigger NextEpisode") {
            val (_, progressFlow, _) = setupAutoPlay(duration = 0L, countdownSeconds = 5)

            viewModel.session.test {
                var item = awaitItem()
                while (item !is State.Content) item = awaitItem()

                progressFlow.value = 0L
                testDispatcher.scheduler.runCurrent()

                viewModel.overlays.value.chapterButton shouldBe null
                cancelAndConsumeRemainingEvents()
            }
        }

        test("manual tap during countdown advances immediately and cancels timer") {
            val (_, progressFlow, _) = setupAutoPlay(countdownSeconds = 5)

            viewModel.session.test {
                var item = awaitItem()
                while (item !is State.Content) item = awaitItem()

                progressFlow.value = MediaMockups.episode1.duration - 10_000L
                testDispatcher.scheduler.runCurrent()
                val button = viewModel.overlays.value.chapterButton.shouldBeInstanceOf<ChapterButton.NextEpisode>()

                viewModel.handleIntent(PlayerIntent.OnChapterButtonTap(button))
                testDispatcher.scheduler.runCurrent()

                var next = awaitItem()
                while (next !is State.Content || next.content.media.mediaId != MediaMockups.episode2.mediaId) {
                    next = awaitItem()
                }
                testDispatcher.scheduler.advanceTimeBy(10_000L)
                testDispatcher.scheduler.runCurrent()

                coVerify(exactly = 1) {
                    progressTracker.recordProgress(media = MediaMockups.episode1, position = any(), forceWatched = true)
                }
                cancelAndConsumeRemainingEvents()
            }
        }

        test("CancelNextEpisodeCountdown hides button, blocks seek re-entry and STATE_ENDED, and resets on next episode") {
            coEvery { progressTracker.nextEpisode(media = MediaMockups.episode2, onlyAvailable = true) } returns MediaMockups.episode3
            val (playerStateFlow, progressFlow, _) = setupAutoPlay(countdownSeconds = 5)

            viewModel.session.test {
                var item = awaitItem()
                while (item !is State.Content) item = awaitItem()

                progressFlow.value = MediaMockups.episode1.duration - 10_000L
                testDispatcher.scheduler.runCurrent()
                viewModel.overlays.value.chapterButton.shouldBeInstanceOf<ChapterButton.NextEpisode>()

                viewModel.handleIntent(PlayerIntent.CancelNextEpisodeCountdown)
                testDispatcher.scheduler.runCurrent()
                viewModel.overlays.value.chapterButton shouldBe null

                // Seek out and re-enter same episode: stays canceled
                progressFlow.value = 100_000L
                testDispatcher.scheduler.runCurrent()
                progressFlow.value = MediaMockups.episode1.duration - 10_000L
                testDispatcher.scheduler.runCurrent()
                viewModel.overlays.value.chapterButton shouldBe null

                // STATE_ENDED on same episode: does not auto-play
                playerStateFlow.value = PlayerManager.State.Ready(
                    player = player,
                    isPlaying = true,
                    isEnded = true,
                    duration = MediaMockups.episode1.duration,
                )
                testDispatcher.scheduler.advanceTimeBy(10_000L)
                testDispatcher.scheduler.runCurrent()
                coVerify(exactly = 0) { progressTracker.recordProgress(any(), any(), any()) }

                // Switching to episode 2 resets cancellation
                viewModel.handleIntent(PlayerIntent.OnMediaNext)
                testDispatcher.scheduler.runCurrent()
                var ep2 = awaitItem()
                while (ep2 !is State.Content || ep2.content.media.mediaId != MediaMockups.episode2.mediaId) {
                    ep2 = awaitItem()
                }
                playerStateFlow.value = PlayerManager.State.Ready(
                    player = player,
                    isPlaying = true,
                    isEnded = false,
                    duration = MediaMockups.episode2.duration,
                )
                progressFlow.value = 0L
                testDispatcher.scheduler.runCurrent()
                progressFlow.value = MediaMockups.episode2.duration - 10_000L
                testDispatcher.scheduler.runCurrent()
                viewModel.overlays.value.chapterButton shouldBe ChapterButton.NextEpisode(
                    nextEpisode = MediaMockups.episode3,
                    countdown = NextEpisodeCountdown(remainingSeconds = 5, totalSeconds = 5, isPaused = false),
                )
                cancelAndConsumeRemainingEvents()
            }
        }

        test("countdown pauses on !isPlaying and on SettingsSheet, and resumes from remainingSeconds") {
            val (playerStateFlow, progressFlow, _) = setupAutoPlay(countdownSeconds = 5)

            viewModel.session.test {
                var item = awaitItem()
                while (item !is State.Content) item = awaitItem()

                progressFlow.value = MediaMockups.episode1.duration - 10_000L
                testDispatcher.scheduler.runCurrent()

                testDispatcher.scheduler.advanceTimeBy(2_000L)
                testDispatcher.scheduler.runCurrent()
                (viewModel.overlays.value.chapterButton as ChapterButton.NextEpisode).countdown shouldBe
                    NextEpisodeCountdown(remainingSeconds = 3, totalSeconds = 5, isPaused = false)

                // Pause playback
                playerStateFlow.value = (playerStateFlow.value as PlayerManager.State.Ready).copy(isPlaying = false)
                testDispatcher.scheduler.runCurrent()
                (viewModel.overlays.value.chapterButton as ChapterButton.NextEpisode).countdown shouldBe
                    NextEpisodeCountdown(remainingSeconds = 3, totalSeconds = 5, isPaused = true)

                testDispatcher.scheduler.advanceTimeBy(5_000L)
                testDispatcher.scheduler.runCurrent()
                (viewModel.overlays.value.chapterButton as ChapterButton.NextEpisode).countdown shouldBe
                    NextEpisodeCountdown(remainingSeconds = 3, totalSeconds = 5, isPaused = true)

                // Resume playback, then open SettingsSheet
                playerStateFlow.value = (playerStateFlow.value as PlayerManager.State.Ready).copy(isPlaying = true)
                testDispatcher.scheduler.runCurrent()
                viewModel.handleIntent(PlayerIntent.ShowSettings(SettingsSheet.Settings))
                testDispatcher.scheduler.runCurrent()
                (viewModel.overlays.value.chapterButton as ChapterButton.NextEpisode).countdown shouldBe
                    NextEpisodeCountdown(remainingSeconds = 3, totalSeconds = 5, isPaused = true)

                testDispatcher.scheduler.advanceTimeBy(5_000L)
                testDispatcher.scheduler.runCurrent()
                (viewModel.overlays.value.chapterButton as ChapterButton.NextEpisode).countdown shouldBe
                    NextEpisodeCountdown(remainingSeconds = 3, totalSeconds = 5, isPaused = true)

                // Close SettingsSheet -> finishes remaining 3 seconds
                viewModel.handleIntent(PlayerIntent.ShowSettings(null))
                testDispatcher.scheduler.runCurrent()
                testDispatcher.scheduler.advanceTimeBy(3_000L)
                testDispatcher.scheduler.runCurrent()
                coVerify(exactly = 1) {
                    progressTracker.recordProgress(media = MediaMockups.episode1, position = any(), forceWatched = true)
                }
                cancelAndConsumeRemainingEvents()
            }
        }

        test("backward seek out of NextEpisode zone resets countdown on re-entry") {
            val (_, progressFlow, _) = setupAutoPlay(countdownSeconds = 5)

            viewModel.session.test {
                var item = awaitItem()
                while (item !is State.Content) item = awaitItem()

                progressFlow.value = MediaMockups.episode1.duration - 10_000L
                testDispatcher.scheduler.runCurrent()
                testDispatcher.scheduler.advanceTimeBy(2_000L)
                testDispatcher.scheduler.runCurrent()
                (viewModel.overlays.value.chapterButton as ChapterButton.NextEpisode).countdown?.remainingSeconds shouldBe 3

                // Seek backward out of zone
                progressFlow.value = 100_000L
                testDispatcher.scheduler.runCurrent()
                viewModel.overlays.value.chapterButton shouldBe null

                // Re-enter zone -> fresh 5 seconds
                progressFlow.value = MediaMockups.episode1.duration - 10_000L
                testDispatcher.scheduler.runCurrent()
                (viewModel.overlays.value.chapterButton as ChapterButton.NextEpisode).countdown shouldBe
                    NextEpisodeCountdown(remainingSeconds = 5, totalSeconds = 5, isPaused = false)
                cancelAndConsumeRemainingEvents()
            }
        }

        test("entering PiP suspends countdown and exiting PiP resumes it; STATE_ENDED advances in PiP") {
            val (playerStateFlow, progressFlow, _) = setupAutoPlay(countdownSeconds = 5)

            viewModel.session.test {
                var item = awaitItem()
                while (item !is State.Content) item = awaitItem()

                progressFlow.value = MediaMockups.episode1.duration - 10_000L
                testDispatcher.scheduler.runCurrent()
                testDispatcher.scheduler.advanceTimeBy(2_000L)
                testDispatcher.scheduler.runCurrent()

                // Enter PiP
                viewModel.handleIntent(PlayerIntent.OnPipChange(isInPip = true))
                testDispatcher.scheduler.runCurrent()
                viewModel.overlays.value.chapterButton shouldBe ChapterButton.NextEpisode(
                    nextEpisode = MediaMockups.episode2,
                    countdown = null,
                )

                // Exit PiP -> resumes
                viewModel.handleIntent(PlayerIntent.OnPipChange(isInPip = false))
                testDispatcher.scheduler.runCurrent()
                (viewModel.overlays.value.chapterButton as ChapterButton.NextEpisode).countdown shouldBe
                    NextEpisodeCountdown(remainingSeconds = 3, totalSeconds = 5, isPaused = false)

                // Enter PiP again and reach STATE_ENDED -> auto-plays
                viewModel.handleIntent(PlayerIntent.OnPipChange(isInPip = true))
                testDispatcher.scheduler.runCurrent()
                playerStateFlow.value = (playerStateFlow.value as PlayerManager.State.Ready).copy(isEnded = true)
                testDispatcher.scheduler.runCurrent()

                coVerify(exactly = 1) {
                    progressTracker.recordProgress(media = MediaMockups.episode1, position = any(), forceWatched = true)
                }
                cancelAndConsumeRemainingEvents()
            }
        }

        test("countdown 0 keeps manual button in last 15s and advances at STATE_ENDED") {
            val (playerStateFlow, progressFlow, _) = setupAutoPlay(countdownSeconds = 0)

            viewModel.session.test {
                var item = awaitItem()
                while (item !is State.Content) item = awaitItem()

                progressFlow.value = MediaMockups.episode1.duration - 10_000L
                testDispatcher.scheduler.runCurrent()
                viewModel.overlays.value.chapterButton shouldBe ChapterButton.NextEpisode(
                    nextEpisode = MediaMockups.episode2,
                    countdown = null,
                )

                testDispatcher.scheduler.advanceTimeBy(10_000L)
                testDispatcher.scheduler.runCurrent()
                coVerify(exactly = 0) { progressTracker.recordProgress(any(), any(), any()) }

                playerStateFlow.value = (playerStateFlow.value as PlayerManager.State.Ready).copy(isEnded = true)
                testDispatcher.scheduler.runCurrent()
                coVerify(exactly = 1) {
                    progressTracker.recordProgress(media = MediaMockups.episode1, position = any(), forceWatched = true)
                }
                cancelAndConsumeRemainingEvents()
            }
        }

        test("STATE_ENDED advances before countdown reaches 0") {
            val (playerStateFlow, progressFlow, _) = setupAutoPlay(countdownSeconds = 10)

            viewModel.session.test {
                var item = awaitItem()
                while (item !is State.Content) item = awaitItem()

                progressFlow.value = MediaMockups.episode1.duration - 2_000L
                testDispatcher.scheduler.runCurrent()
                (viewModel.overlays.value.chapterButton as ChapterButton.NextEpisode).countdown?.remainingSeconds shouldBe 10

                playerStateFlow.value = (playerStateFlow.value as PlayerManager.State.Ready).copy(isEnded = true)
                testDispatcher.scheduler.runCurrent()
                coVerify(exactly = 1) {
                    progressTracker.recordProgress(media = MediaMockups.episode1, position = any(), forceWatched = true)
                }
                cancelAndConsumeRemainingEvents()
            }
        }

        test("STATE_ENDED does not advance when paused or when auto-play is disabled") {
            val (playerStateFlow, progressFlow, _) = setupAutoPlay(isPlaying = false, isEnded = true, countdownSeconds = 5)

            viewModel.session.test {
                var item = awaitItem()
                while (item !is State.Content) item = awaitItem()

                testDispatcher.scheduler.advanceTimeBy(10_000L)
                testDispatcher.scheduler.runCurrent()
                coVerify(exactly = 0) { progressTracker.recordProgress(any(), any(), any()) }
                cancelAndConsumeRemainingEvents()
            }

            // Auto-play disabled
            val (disabledFlow, disabledProgress, _) = setupAutoPlay(autoPlayEnabled = false, countdownSeconds = 5)
            viewModel.session.test {
                var item = awaitItem()
                while (item !is State.Content) item = awaitItem()

                disabledProgress.value = MediaMockups.episode1.duration - 10_000L
                testDispatcher.scheduler.runCurrent()
                viewModel.overlays.value.chapterButton shouldBe ChapterButton.NextEpisode(
                    nextEpisode = MediaMockups.episode2,
                    countdown = null,
                )

                disabledFlow.value = (disabledFlow.value as PlayerManager.State.Ready).copy(isEnded = true)
                testDispatcher.scheduler.runCurrent()
                coVerify(exactly = 0) { progressTracker.recordProgress(any(), any(), any()) }
                cancelAndConsumeRemainingEvents()
            }
        }

        test("no countdown and no auto-play on Movie, last Episode, or Unknown Artwork") {
            for (terminalMedia in listOf(MediaMockups.movie, MediaMockups.episodes.lastEpisode, MediaMockups.unknownEpisode)) {
                val (playerStateFlow, progressFlow, _) = setupAutoPlay(
                    mediaId = terminalMedia.mediaId,
                    duration = terminalMedia.duration,
                    countdownSeconds = 5,
                )

                viewModel.session.test {
                    var item = awaitItem()
                    while (item !is State.Content) item = awaitItem()

                    progressFlow.value = terminalMedia.duration - 5_000L
                    testDispatcher.scheduler.runCurrent()
                    viewModel.overlays.value.chapterButton shouldBe null

                    playerStateFlow.value = (playerStateFlow.value as PlayerManager.State.Ready).copy(isEnded = true)
                    testDispatcher.scheduler.advanceTimeBy(10_000L)
                    testDispatcher.scheduler.runCurrent()
                    coVerify(exactly = 0) { progressTracker.recordProgress(any(), any(), any()) }
                    cancelAndConsumeRemainingEvents()
                }
            }
        }

    }

    context("decoder order") {

        val order = listOf(DecoderMode.SW, DecoderMode.HW_PLUS, DecoderMode.HW)

        test("the saved order starts the Media and the Next Episode") {
            every { playerDataStore.flow } returns MutableStateFlow(PlayerDataStore.State(decoderOrder = order))
            updateVm()

            viewModel.session.test {
                awaitItem()
                coVerify(timeout = 2000) { playerManager.playMedia(MediaMockups.episode1, any(), order) }

                viewModel.handleIntent(PlayerIntent.OnMediaNext)

                coVerify(timeout = 2000) { playerManager.playMedia(MediaMockups.episode2, any(), order) }
                cancelAndIgnoreRemainingEvents()
            }
        }

        test("setting the order saves it, then hands it to the player") {
            viewModel.handleIntent(PlayerIntent.SetDecoderOrder(order))
            testDispatcher.scheduler.runCurrent()

            coVerifyOrder {
                playerDataStore.setDecoderOrder(order)
                playerManager.setDecoderOrder(order)
            }
        }

        test("the session shows the saved order and the mode in use, and a fallback saves nothing") {
            val playerFlow = MutableStateFlow(PlayerManager.State.Ready(player = player))
            every { playerManager.flow } returns playerFlow
            every { playerDataStore.flow } returns MutableStateFlow(PlayerDataStore.State(decoderOrder = order))
            updateVm()

            viewModel.session.test {
                testDispatcher.scheduler.runCurrent()
                (expectMostRecentItem() as State.Content).content.decoderMode shouldBe DecoderMode.HW

                // The service falls back while SW stays first
                playerFlow.value = playerFlow.value.copy(decoderMode = DecoderMode.HW_PLUS)
                testDispatcher.scheduler.runCurrent()

                val content = (expectMostRecentItem() as State.Content).content
                content.decoderMode shouldBe DecoderMode.HW_PLUS
                content.decoderOrder shouldBe order
                coVerify(exactly = 0) { playerDataStore.setDecoderOrder(any()) }
                cancelAndIgnoreRemainingEvents()
            }
        }

    }

    context("screen format") {

        test("session exposes persisted screenFormat from PlayerDataStore") {
            val prefsFlow = MutableStateFlow(PlayerDataStore.State(screenFormat = ScreenFormat.CROP))
            every { playerDataStore.flow } returns prefsFlow

            updateVm()
            testDispatcher.scheduler.runCurrent()

            viewModel.session.test {
                val item = awaitItem()
                val content = if (item is State.Content) item else awaitItem() as State.Content
                content.content.screenFormat shouldBe ScreenFormat.CROP

                prefsFlow.value = prefsFlow.value.copy(screenFormat = ScreenFormat.STRETCH)
                testDispatcher.scheduler.runCurrent()
                (awaitItem() as State.Content).content.screenFormat shouldBe ScreenFormat.STRETCH
                cancelAndConsumeRemainingEvents()
            }
        }

        test("CycleScreenFormat cycles FIT -> CROP -> STRETCH -> FIT in PlayerDataStore") {
            val prefsFlow = MutableStateFlow(PlayerDataStore.State(screenFormat = ScreenFormat.FIT))
            every { playerDataStore.flow } returns prefsFlow
            coEvery { playerDataStore.setScreenFormat(any()) } answers {
                prefsFlow.value = prefsFlow.value.copy(screenFormat = firstArg())
            }

            updateVm()
            testDispatcher.scheduler.runCurrent()

            viewModel.handleIntent(PlayerIntent.CycleScreenFormat)
            testDispatcher.scheduler.runCurrent()
            coVerify { playerDataStore.setScreenFormat(ScreenFormat.CROP) }

            viewModel.handleIntent(PlayerIntent.CycleScreenFormat)
            testDispatcher.scheduler.runCurrent()
            coVerify { playerDataStore.setScreenFormat(ScreenFormat.STRETCH) }

            viewModel.handleIntent(PlayerIntent.CycleScreenFormat)
            testDispatcher.scheduler.runCurrent()
            coVerify { playerDataStore.setScreenFormat(ScreenFormat.FIT) }
        }

    }

    context("brightness") {

        test("session exposes savedBrightness from PlayerDataStore") {
            val prefsFlow = MutableStateFlow(PlayerDataStore.State(brightness = null))
            every { playerDataStore.flow } returns prefsFlow

            updateVm()
            testDispatcher.scheduler.runCurrent()

            viewModel.session.test {
                val item = awaitItem()
                val content = if (item is State.Content) item else awaitItem() as State.Content
                content.content.savedBrightness shouldBe null

                prefsFlow.value = prefsFlow.value.copy(brightness = 73)
                testDispatcher.scheduler.runCurrent()
                (awaitItem() as State.Content).content.savedBrightness shouldBe 73
                cancelAndConsumeRemainingEvents()
            }
        }

        test("session exposes initial persisted savedBrightness from PlayerDataStore") {
            val prefsFlow = MutableStateFlow(PlayerDataStore.State(brightness = 42))
            every { playerDataStore.flow } returns prefsFlow

            updateVm()
            testDispatcher.scheduler.runCurrent()

            viewModel.session.test {
                val item = awaitItem()
                val content = if (item is State.Content) item else awaitItem() as State.Content
                content.content.savedBrightness shouldBe 42
                cancelAndConsumeRemainingEvents()
            }
        }

        test("SaveBrightness delegates to playerDataStore.setBrightness") {
            viewModel.handleIntent(PlayerIntent.SaveBrightness(percent = 64))
            testDispatcher.scheduler.runCurrent()

            coVerify(exactly = 1) { playerDataStore.setBrightness(64) }
        }

    }

})

private suspend fun <T> Flow<T>.firstWithin(predicate: (T) -> Boolean): T = kotlinx.coroutines.withTimeout(3000) { first(predicate) }

private val PlayerViewModel<Player>.sessionContent: PlayerSession<Player>
    get() = (session.value as State.Content).content