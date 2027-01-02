package com.mskd.flux.features.artwork.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.mskd.flux.core.model.artwork.ArtworkPageType
import com.mskd.flux.core.model.artwork.FullArtwork
import com.mskd.flux.core.model.artwork.Media
import com.mskd.flux.core.model.artwork.Status
import com.mskd.flux.features.artwork.ui.composables.ArtworkButtons
import com.mskd.flux.mockups.MediaMockups
import com.mskd.flux.mockups.ShowMockups
import com.mskd.flux.ui.motion.FluxMotionScheme
import com.mskd.flux.ui.motion.Motion
import com.mskd.flux.ui.theme.FluxTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ArtworkFloatingPlayButtonUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun setArtworkScaffold(
        fullArtwork: FullArtwork,
        selectedMediaState: () -> Media?,
        pageType: ArtworkPageType,
        onFloatingPlay: ((Media) -> Unit)?,
        motionScheme: FluxMotionScheme = Motion.Expressive,
    ) {
        composeRule.setContent {
            FluxTheme(motionScheme = motionScheme) {
                Box(modifier = Modifier.size(width = 411.dp, height = 800.dp)) {
                    val media = selectedMediaState()
                    ArtworkScaffold(
                        fullArtwork = fullArtwork,
                        selectedMedia = media,
                        pageType = pageType,
                        onBack = {},
                        onFloatingPlay = onFloatingPlay,
                        topBarActions = {},
                        buttons = if (media != null && onFloatingPlay != null) {
                            { playButtonModifier ->
                                ArtworkButtons(
                                    media = media,
                                    onPlay = onFloatingPlay,
                                    onChangeWatchStatus = {},
                                    playButtonModifier = playButtonModifier,
                                )
                            }
                        } else {
                            null
                        },
                    ) { _, _ ->
                        items(10) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun seasonPageShowsFloatingPlayButtonOnScrollDispatchesPlayAndHidesOnReturn() {
        val selectedEpisode = MediaMockups.episode1.copy(status = Status.TO_WATCH, isAvailable = true)
        val playedMedias = mutableListOf<Media>()

        setArtworkScaffold(
            fullArtwork = ShowMockups.fullNarutoShippuden,
            selectedMediaState = { selectedEpisode },
            pageType = ArtworkPageType.SEASON,
            onFloatingPlay = { playedMedias.add(it) },
        )

        composeRule.onNodeWithTag(ArtworkFloatingPlayButtonTags.FLOATING_PLAY_BUTTON)
            .assertDoesNotExist()

        composeRule.onNodeWithTag(ArtworkFloatingPlayButtonTags.SCROLL_LIST)
            .performScrollToIndex(4)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(ArtworkFloatingPlayButtonTags.FLOATING_PLAY_BUTTON)
            .assertIsDisplayed()
            .assertIsEnabled()
            .performClick()

        assertThat(playedMedias).containsExactly(selectedEpisode)

        composeRule.onNodeWithTag(ArtworkFloatingPlayButtonTags.SCROLL_LIST)
            .performScrollToIndex(0)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(ArtworkFloatingPlayButtonTags.FLOATING_PLAY_BUTTON)
            .assertDoesNotExist()
    }

    @Test
    fun seasonPageUpdatesFloatingPlayButtonInPlaceWhenEpisodeChangesIncludingUnavailable() {
        var selectedEpisode by mutableStateOf(
            MediaMockups.episode1.copy(status = Status.TO_WATCH, isAvailable = true)
        )
        val playedMedias = mutableListOf<Media>()

        setArtworkScaffold(
            fullArtwork = ShowMockups.fullNarutoShippuden,
            selectedMediaState = { selectedEpisode },
            pageType = ArtworkPageType.SEASON,
            onFloatingPlay = { playedMedias.add(it) },
        )

        composeRule.onNodeWithTag(ArtworkFloatingPlayButtonTags.SCROLL_LIST)
            .performScrollToIndex(4)
        composeRule.waitForIdle()

        val watchedEpisode = MediaMockups.episode2.copy(status = Status.WATCHED, isAvailable = true)
        selectedEpisode = watchedEpisode
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(ArtworkFloatingPlayButtonTags.FLOATING_PLAY_BUTTON)
            .assertIsDisplayed()
            .assertIsEnabled()
            .performClick()

        assertThat(playedMedias).containsExactly(watchedEpisode)

        selectedEpisode = MediaMockups.episode3.copy(status = Status.TO_WATCH, isAvailable = false)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(ArtworkFloatingPlayButtonTags.FLOATING_PLAY_BUTTON)
            .assertIsDisplayed()
            .assertIsNotEnabled()
            .performClick()

        assertThat(playedMedias).hasSize(1)
    }

    @Test
    fun moviePageShowsFloatingPlayButtonOnScrollAndDispatchesPlay() {
        val movie = MediaMockups.movie.copy(status = Status.IS_WATCHING, isAvailable = true)
        val playedMedias = mutableListOf<Media>()

        setArtworkScaffold(
            fullArtwork = MediaMockups.fullMovie,
            selectedMediaState = { movie },
            pageType = ArtworkPageType.MOVIE,
            onFloatingPlay = { playedMedias.add(it) },
        )

        composeRule.onNodeWithTag(ArtworkFloatingPlayButtonTags.FLOATING_PLAY_BUTTON)
            .assertDoesNotExist()

        composeRule.onNodeWithTag(ArtworkFloatingPlayButtonTags.SCROLL_LIST)
            .performScrollToIndex(4)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(ArtworkFloatingPlayButtonTags.FLOATING_PLAY_BUTTON)
            .assertIsDisplayed()
            .assertIsEnabled()
            .performClick()

        assertThat(playedMedias).containsExactly(movie)
    }

    @Test
    fun showPageNeverDisplaysFloatingPlayButtonWhenScrolled() {
        setArtworkScaffold(
            fullArtwork = ShowMockups.fullFrieren,
            selectedMediaState = { null },
            pageType = ArtworkPageType.SHOW,
            onFloatingPlay = null,
        )

        composeRule.onNodeWithTag(ArtworkFloatingPlayButtonTags.SCROLL_LIST)
            .performScrollToIndex(6)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(ArtworkFloatingPlayButtonTags.FLOATING_PLAY_BUTTON)
            .assertDoesNotExist()
    }

    @Test
    fun reducedMotionStandardSchemeShowsAndHidesFloatingPlayButtonCleanly() {
        val selectedEpisode = MediaMockups.episode1.copy(status = Status.TO_WATCH, isAvailable = true)

        setArtworkScaffold(
            fullArtwork = ShowMockups.fullNarutoShippuden,
            selectedMediaState = { selectedEpisode },
            pageType = ArtworkPageType.SEASON,
            onFloatingPlay = {},
            motionScheme = Motion.Standard,
        )

        composeRule.onNodeWithTag(ArtworkFloatingPlayButtonTags.SCROLL_LIST)
            .performScrollToIndex(4)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(ArtworkFloatingPlayButtonTags.FLOATING_PLAY_BUTTON)
            .assertIsDisplayed()
            .assertIsEnabled()

        composeRule.onNodeWithTag(ArtworkFloatingPlayButtonTags.SCROLL_LIST)
            .performScrollToIndex(0)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(ArtworkFloatingPlayButtonTags.FLOATING_PLAY_BUTTON)
            .assertDoesNotExist()
    }
}
