package com.mskd.flux.features.show.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.mskd.flux.core.model.artwork.ArtworkPageType
import com.mskd.flux.core.model.artwork.FullArtwork
import com.mskd.flux.core.model.artwork.Person
import com.mskd.flux.features.artwork.ui.ArtworkScaffold
import com.mskd.flux.features.artwork.ui.composables.ArtworkDialogs
import com.mskd.flux.features.artwork.ui.composables.GenresList
import com.mskd.flux.features.customization.domain.datastore.CustomizationDataStore
import com.mskd.flux.features.identification.presentation.IdentificationAvailability
import com.mskd.flux.features.people.ui.components.people.PeopleList
import com.mskd.flux.features.show.presentation.ShowDialog
import com.mskd.flux.features.show.presentation.ShowIntent
import com.mskd.flux.features.show.ui.composables.SeasonDialog
import com.mskd.flux.features.show.ui.composables.SeasonsList
import com.mskd.flux.features.show.ui.composables.ShowDropDownMenu
import com.mskd.flux.mockups.PeopleMockup
import com.mskd.flux.mockups.ShowMockups
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.UiCommon
import com.mskd.flux.ui.components.buttons.ScaffoldButton
import com.mskd.flux.ui.media.OverviewItem
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.summary
import org.jetbrains.compose.resources.stringResource

@Composable
fun ShowScreenContent(
    fullShow: FullArtwork.FullShow,
    people: List<Person>,
    identification: IdentificationAvailability = IdentificationAvailability.HIDDEN,
    dialog: ShowDialog?,
    sendIntent: (ShowIntent) -> Unit
) {

    var showMenu by remember { mutableStateOf(false) }

    ArtworkScaffold(
        fullArtwork = fullShow,
        pageType = ArtworkPageType.SHOW,
        onBack = { sendIntent(ShowIntent.OnBackTap) },
        onImageClick = { sendIntent(ShowIntent.OnArtworkImageClick) },
        topBarActions = {

            ScaffoldButton(
                onClick = { showMenu = true },
                imageVector = Icons.Default.MoreVert,
                contentDescription = "menu button"
            )

            ShowDropDownMenu(
                isVisible = showMenu,
                showLogo = fullShow.artwork.showLogo,
                identification = identification,
                onDismissRequest = { showMenu = false },
                sendIntent = sendIntent
            )

        }
    ) { isTwoPane, startPadding, endPadding ->

        item {

            GenresList(
                genres = fullShow.genres,
                isTwoPane = isTwoPane,
                startPadding = startPadding,
                endPadding = endPadding,
            )

        }

        item {

            OverviewItem(
                title = stringResource(Res.string.summary),
                description = fullShow.artwork.description,
                collapsedMaxLines = if (isTwoPane) 4 else 2,
            )

        }

        item {

            SeasonsList(
                fullShow = fullShow,
                startPadding = startPadding,
                endPadding = endPadding,
                bleedStart = !isTwoPane,
                sendIntent = sendIntent
            )

        }

        item {

            PeopleList(
                people = people,
                startPadding = startPadding,
                endPadding = endPadding,
                bleedStart = !isTwoPane,
                onClick = { sendIntent(ShowIntent.OnPersonClick(person = it)) }
            )

        }

    }

    (dialog as? ShowDialog.SeasonPreview)?.let {
        SeasonDialog(
            season = it.season,
            sendIntent = sendIntent,
        )
    }

    ArtworkDialogs(
        artworkId = fullShow.artwork.id,
        isIdentificationVisible = dialog is ShowDialog.Identification,
        isResetProgressVisible = dialog is ShowDialog.ResetProgress,
        onDismiss = { sendIntent(ShowIntent.CloseDialog) },
        onIdentified = { artworkId, type -> sendIntent(ShowIntent.OnIdentified(artworkId = artworkId, type = type)) },
        onResetProgress = { sendIntent(ShowIntent.ResetProgress) },
    )

}

@FluxPreview
@Composable
fun ShowScreenContent_Preview() {
    FluxThemePreview {
        ShowScreenContent(
            fullShow = ShowMockups.fullFrieren,
            people = PeopleMockup.forArtwork(ShowMockups.narutoShippudenArtwork.id),
            dialog = null,
            sendIntent = {}
        )
    }
}

@FluxPreview
@Composable
fun ShowScreenContent_Blurred_Preview() {
    FluxThemePreview(
        customization = CustomizationDataStore.State(
            uiTheme = UiCommon.THEME.DARK,
            oldBlurredHeader = true,
        )
    ) {
        ShowScreenContent(
            fullShow = ShowMockups.fullFrieren,
            people = PeopleMockup.forArtwork(ShowMockups.narutoShippudenArtwork.id),
            dialog = null,
            sendIntent = {}
        )
    }
}