package com.mskd.flux.features.season.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.mskd.flux.core.model.artwork.ArtworkPageType
import com.mskd.flux.features.artwork.ui.ArtworkScaffold
import com.mskd.flux.features.artwork.ui.artworkKeyShortcuts
import com.mskd.flux.features.artwork.ui.composables.ArtworkButtons
import com.mskd.flux.features.customization.domain.datastore.CustomizationDataStore
import com.mskd.flux.features.season.presentation.SeasonContent
import com.mskd.flux.features.season.presentation.SeasonIntent
import com.mskd.flux.features.season.presentation.SeasonPageDialog
import com.mskd.flux.mockups.ShowMockups
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.UiCommon
import com.mskd.flux.ui.components.ResetProgressDialog
import com.mskd.flux.ui.components.buttons.ButtonEntry
import com.mskd.flux.ui.components.buttons.ScaffoldButton
import com.mskd.flux.ui.media.EpisodesDetails
import com.mskd.flux.ui.media.MediaDetails
import com.mskd.flux.ui.media.OverviewItem
import com.mskd.flux.ui.media.episode.EpisodesList
import com.mskd.flux.ui.modal.dialog.FluxDialog
import com.mskd.flux.ui.modal.menu.FluxPopUpMenu
import com.mskd.flux.ui.modal.menu.FluxPopUpMenuItem
import com.mskd.flux.ui.text.Text
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.ic_eraser
import flux.shared.generated.resources.mark_previous_episodes_as_watched
import flux.shared.generated.resources.more_info
import flux.shared.generated.resources.reset_progress
import flux.shared.generated.resources.validate
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun SeasonScreenContent(
    content: SeasonContent,
    sendIntent: (SeasonIntent) -> Unit,
) {

    var showMenu by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .artworkKeyShortcuts(
                isBlocked = showMenu || content.dialog != null,
                canPlay = content.selectedEpisode.isAvailable,
                onPlay = { sendIntent(SeasonIntent.PlayMedia(media = content.selectedEpisode)) },
                onPreviousEpisode = { sendIntent(SeasonIntent.SelectPreviousEpisode) },
                onNextEpisode = { sendIntent(SeasonIntent.SelectNextEpisode) },
            )
    ) {
        ArtworkScaffold(
            fullArtwork = content.fullShow,
            pageType = ArtworkPageType.SEASON,
            posterPath = content.posterPath,
            topBarTitle = content.title,
            onBack = { sendIntent(SeasonIntent.OnBackTap) },
            onImageClick = { sendIntent(SeasonIntent.OnArtworkImageClick) },
            topBarActions = {
                ScaffoldButton(
                    onClick = { showMenu = true },
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "menu button"
                )

                SeasonDropDownMenu(
                    isVisible = showMenu,
                    onDismissRequest = { showMenu = false },
                    sendIntent = sendIntent
                )
            },
            buttons = { modifier ->
                ArtworkButtons(
                    modifier = modifier,
                    media = content.selectedEpisode,
                    onPlay = { sendIntent(SeasonIntent.PlayMedia(media = it)) },
                    onChangeWatchStatus = { sendIntent(SeasonIntent.ChangeWatchStatus(media = it)) },
                )
            }
        ) { isTwoPane, startPadding, endPadding ->

            item {

                val episode = content.selectedEpisode

                OverviewItem(
                    title = episode.title,
                    description = episode.description,
                    fixedCollapsedHeight = true,
                    collapsedMaxLines = if (isTwoPane) 4 else 2,
                    contentKey = episode.id,
                    topDetails = { EpisodesDetails(episode = episode) },
                    subtitle = { MediaDetails(media = episode) },
                    isSpoiler = content.isOverviewSpoiler,
                    isBlurred = content.isOverviewBlurred,
                    isTitleSpoiler = true,
                    onToggleSpoiler = { sendIntent(SeasonIntent.ToggleOverviewSpoiler) },
                )

            }

            item {

                EpisodesList(
                    episodes = content.episodes,
                    selectedMediaId = content.selectedEpisode.mediaId,
                    blurredEpisodeIds = content.blurredEpisodeIds,
                    actions = seasonEpisodeActions(sendIntent),
                    startPadding = startPadding,
                    endPadding = endPadding,
                    bleedStart = !isTwoPane,
                )

            }

        }
    }

    FluxDialog(
        isVisible = content.dialog is SeasonPageDialog.EpisodeStatusConfirmation,
        content = {
            Text.Content.Body(text = stringResource(Res.string.mark_previous_episodes_as_watched))
        },
        onDismiss = { sendIntent(SeasonIntent.CloseDialog) },
        validate = ButtonEntry(
            text = stringResource(Res.string.validate),
            action = { sendIntent(SeasonIntent.MarkPreviousEpisodesAsWatched) }
        ),
    )

    if (content.dialog is SeasonPageDialog.ResetProgressConfirmation) {
        ResetProgressDialog(
            onValidate = { sendIntent(SeasonIntent.ResetProgress) },
            onDismiss = { sendIntent(SeasonIntent.CloseDialog) }
        )
    }

}

@Composable
fun SeasonDropDownMenu(
    isVisible: Boolean,
    onDismissRequest: () -> Unit,
    sendIntent: (SeasonIntent) -> Unit
) {

    FluxPopUpMenu(
        isVisible = isVisible,
        onDismissRequest = onDismissRequest,
        items = listOf(
            FluxPopUpMenuItem(
                text = stringResource(Res.string.more_info),
                onClick = {
                    sendIntent(SeasonIntent.OpenSeasonInfo)
                    onDismissRequest()
                },
                leadingIcon = { Icon(imageVector = Icons.Outlined.Info, contentDescription = stringResource(Res.string.more_info)) },
            ),
            FluxPopUpMenuItem(
                text = stringResource(Res.string.reset_progress),
                onClick = {
                    sendIntent(SeasonIntent.ShowResetProgressDialog)
                    onDismissRequest()
                },
                leadingIcon = { Icon(painter = painterResource(Res.drawable.ic_eraser), contentDescription = stringResource(Res.string.reset_progress)) },
            ),
        )
    )

}

@FluxPreview
@Composable
fun SeasonScreenContent_Preview() {

    val fullShow = ShowMockups.fullNarutoShippudenWithStatus
    val season1Episodes = fullShow.episodes.filter { it.season == 1 }.toImmutableList()

    FluxThemePreview {
        SeasonScreenContent(
            content = SeasonContent(
                fullShow = fullShow,
                season = 1,
                episodes = season1Episodes,
                selectedEpisode = season1Episodes[2],
                posterPath = fullShow.artwork.shownPosterPath,
                isOverviewSpoiler = false,
                isOverviewBlurred = false,
                blurredEpisodeIds = persistentSetOf(),
                dialog = null
            ),
            sendIntent = {}
        )
    }
}

@FluxPreview
@Composable
fun SeasonScreenContent_Blurred_Preview() {

    val fullShow = ShowMockups.fullNarutoShippudenWithStatus
    val season1Episodes = fullShow.episodes.filter { it.season == 1 }.toImmutableList()

    FluxThemePreview(
        customization = CustomizationDataStore.State(
            uiTheme = UiCommon.THEME.DARK,
            oldBlurredHeader = true,
        )
    ) {
        SeasonScreenContent(
            content = SeasonContent(
                fullShow = fullShow,
                season = 1,
                episodes = season1Episodes,
                selectedEpisode = season1Episodes[2],
                posterPath = fullShow.artwork.shownPosterPath,
                isOverviewSpoiler = false,
                isOverviewBlurred = false,
                blurredEpisodeIds = persistentSetOf(),
                dialog = null
            ),
            sendIntent = {}
        )
    }
}
