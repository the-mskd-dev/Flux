package com.mskd.flux.features.season.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.mskd.flux.core.model.artwork.ArtworkPageType
import com.mskd.flux.features.artwork.presentation.ArtworkOverviewContent
import com.mskd.flux.features.artwork.ui.ArtworkScaffold
import com.mskd.flux.features.artwork.ui.composables.ArtworkButtons
import com.mskd.flux.features.artwork.ui.composables.ArtworkOverview
import com.mskd.flux.features.artwork.ui.composables.episodeList
import com.mskd.flux.features.season.presentation.SeasonContent
import com.mskd.flux.features.season.presentation.SeasonIntent
import com.mskd.flux.features.season.presentation.SeasonPageDialog
import com.mskd.flux.mockups.MediaMockups
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.components.FluxScaffold
import com.mskd.flux.ui.components.ResetProgressDialog
import com.mskd.flux.ui.components.buttons.ButtonEntry
import com.mskd.flux.ui.components.buttons.ScaffoldButton
import com.mskd.flux.ui.dimensions.rememberScreenDimensions
import com.mskd.flux.ui.modal.dialog.FluxDialog
import com.mskd.flux.ui.modal.menu.FluxPopUpMenu
import com.mskd.flux.ui.modal.menu.FluxPopUpMenuItem
import com.mskd.flux.ui.text.Text
import com.mskd.flux.ui.theme.FluxTheme
import com.mskd.flux.utils.extensions.firstEpisode
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.ic_eraser
import flux.shared.generated.resources.mark_previous_episodes_as_watched
import flux.shared.generated.resources.more_info
import flux.shared.generated.resources.reset_progress
import flux.shared.generated.resources.validate
import kotlinx.collections.immutable.persistentSetOf
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun SeasonScreenContent(
    content: SeasonContent,
    sendIntent: (SeasonIntent) -> Unit,
) {

    var showMenu by remember { mutableStateOf(false) }

    ArtworkScaffold(
        fullArtwork = content.fullShow,
        selectedMedia = content.selectedEpisode,
        pageType = ArtworkPageType.SEASON,
        onBack = { sendIntent(SeasonIntent.OnBackTap) },
        hideSpoil = content.isArtworkImageBlurred,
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
        buttons = {
            ArtworkButtons(
                media = content.selectedEpisode,
                onPlay = { sendIntent(SeasonIntent.PlayMedia(media = it)) },
                onChangeWatchStatus = { sendIntent(SeasonIntent.ChangeWatchStatus(media = it)) },
            )
        },
        dialogs = {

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
    ) { _, _ ->

        item {

            ArtworkOverview(
                overview = content.overview,
                isSpoiler = content.isOverviewSpoiler,
                isBlurred = content.isOverviewBlurred,
                onToggleSpoiler = { sendIntent(SeasonIntent.ToggleOverviewSpoiler) },
            )

        }

        item {
            Spacer(modifier = Modifier.height(Design.Space.large))
        }

        episodeList(
            episodes = content.episodes,
            selectedMediaId = content.selectedEpisode.mediaId,
            expandedEpisodeId = content.expandedEpisodeId,
            spoilerEpisodeIds = content.spoilerEpisodeIds,
            blurredEpisodeIds = content.blurredEpisodeIds,
            actions = seasonEpisodeActions(sendIntent),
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

    val fullShow = MediaMockups.fullShow

    FluxTheme {
        SeasonScreenContent(
            content = SeasonContent(
                fullShow = fullShow,
                season = 1,
                episodes = fullShow.episodes,
                selectedEpisode = fullShow.episodes.firstEpisode,
                overview = ArtworkOverviewContent.Summary(fullShow.artwork.description),
                isOverviewSpoiler = false,
                isOverviewBlurred = false,
                expandedEpisodeId = null,
                spoilerEpisodeIds = persistentSetOf(),
                blurredEpisodeIds = persistentSetOf(),
                isArtworkImageBlurred = false,
                dialog = null
            ),
            sendIntent = {}
        )
    }
}
