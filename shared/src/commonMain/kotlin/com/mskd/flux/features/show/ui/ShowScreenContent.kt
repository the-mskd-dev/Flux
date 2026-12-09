package com.mskd.flux.features.show.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.mskd.flux.core.model.artwork.ArtworkPageType
import com.mskd.flux.core.model.artwork.FullArtwork
import com.mskd.flux.core.model.artwork.Person
import com.mskd.flux.features.artwork.presentation.ArtworkOverviewContent
import com.mskd.flux.features.artwork.ui.ArtworkScaffold
import com.mskd.flux.features.artwork.ui.composables.ArtworkDialogs
import com.mskd.flux.features.artwork.ui.composables.ArtworkOverview
import com.mskd.flux.features.artwork.ui.composables.GenresList
import com.mskd.flux.features.identification.presentation.IdentificationAvailability
import com.mskd.flux.features.people.ui.components.people.PeopleList
import com.mskd.flux.features.show.presentation.ShowDialog
import com.mskd.flux.features.show.presentation.ShowIntent
import com.mskd.flux.features.show.ui.composables.SeasonDialog
import com.mskd.flux.features.show.ui.composables.SeasonsList
import com.mskd.flux.features.show.ui.composables.ShowDropDownMenu
import com.mskd.flux.mockups.MediaMockups
import com.mskd.flux.mockups.PeopleMockup
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.PortraitPreview
import com.mskd.flux.ui.bleedHorizontal
import com.mskd.flux.ui.components.InfoTag
import com.mskd.flux.ui.components.buttons.ScaffoldButton
import com.mskd.flux.ui.text.Text
import com.mskd.flux.ui.theme.FluxTheme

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
                identification = identification,
                onDismissRequest = { showMenu = false },
                sendIntent = sendIntent
            )

        }
    ) { startPadding, endPadding ->

        item {

            GenresList(
                genres = fullShow.genres,
                startPadding = startPadding,
                endPadding = endPadding,
            )

        }

        item {

            ArtworkOverview(
                overview = ArtworkOverviewContent.ShowOverview(
                    description = fullShow.artwork.description.ifEmpty { null },
                    genres = fullShow.genres,
                )
            )

        }

        item {

            SeasonsList(
                fullShow = fullShow,
                startPadding = startPadding,
                endPadding = endPadding,
                sendIntent = sendIntent
            )

        }

        item {

            PeopleList(
                people = people,
                startPadding = startPadding,
                endPadding = endPadding,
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

@PortraitPreview
@Composable
fun ShowScreenContent_Preview() {
    FluxTheme {
        ShowScreenContent(
            fullShow = MediaMockups.fullShow,
            people = PeopleMockup.all,
            dialog = null,
            sendIntent = {}
        )
    }
}