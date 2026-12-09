package com.mskd.flux.features.movie.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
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
import com.mskd.flux.features.artwork.ui.composables.ArtworkDialogs
import com.mskd.flux.features.artwork.ui.composables.ArtworkOverview
import com.mskd.flux.features.movie.presentation.MovieContent
import com.mskd.flux.features.movie.presentation.MovieIntent
import com.mskd.flux.features.movie.presentation.MoviePageDialog
import com.mskd.flux.features.people.ui.components.people.PeopleList
import com.mskd.flux.mockups.MediaMockups
import com.mskd.flux.mockups.PeopleMockup
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.components.FluxScaffold
import com.mskd.flux.ui.components.buttons.ScaffoldButton
import com.mskd.flux.ui.dimensions.rememberScreenDimensions
import com.mskd.flux.ui.theme.FluxTheme
import kotlinx.collections.immutable.toImmutableList

@Composable
fun MovieScreenContent(
    content: MovieContent,
    sendIntent: (MovieIntent) -> Unit,
) {

    var showMenu by remember { mutableStateOf(false) }

    ArtworkScaffold(
        fullArtwork = content.fullMovie,
        selectedMedia = content.fullMovie.movie,
        pageType = ArtworkPageType.MOVIE,
        onBack = { sendIntent(MovieIntent.OnBackTap) },
        onImageClick = { sendIntent(MovieIntent.OnArtworkImageClick) },
        topBarActions = {
            ScaffoldButton(
                onClick = { showMenu = true },
                imageVector = Icons.Default.MoreVert,
                contentDescription = "menu button"
            )

            MovieDropDownMenu(
                isVisible = showMenu,
                fullMovie = content.fullMovie,
                identification = content.identification,
                onDismissRequest = { showMenu = false },
                sendIntent = sendIntent
            )
        },
        buttons = {
            ArtworkButtons(
                media = content.fullMovie.movie,
                onPlay = { sendIntent(MovieIntent.PlayMedia(media = it)) },
                onChangeWatchStatus = { sendIntent(MovieIntent.ChangeWatchStatus(media = it)) },
            )
        },
    ) { _, _ ->

        item {
            // A movie description is never a spoiler
            ArtworkOverview(
                overview = content.overview,
                isSpoiler = false,
                isBlurred = false,
                onToggleSpoiler = {},
            )
        }

        if (content.people.isNotEmpty()) {
            item { PeopleList(people = content.people, onClick = { sendIntent(MovieIntent.OnPersonClick(person = it)) }) }
        }

    }

    ArtworkDialogs(
        artworkId = content.fullMovie.artwork.id,
        isIdentificationVisible = content.dialog is MoviePageDialog.Identification,
        isResetProgressVisible = content.dialog is MoviePageDialog.ResetProgressConfirmation,
        onDismiss = { sendIntent(MovieIntent.CloseDialog) },
        onIdentified = { artworkId, type -> sendIntent(MovieIntent.OnIdentified(artworkId = artworkId, type = type)) },
        onResetProgress = { sendIntent(MovieIntent.ResetProgress) },
    )

}

@FluxPreview
@Composable
fun MovieScreenContent_Preview() {

    val fullMovie = MediaMockups.fullMovie

    FluxTheme {
        MovieScreenContent(
            content = MovieContent(
                fullMovie = fullMovie,
                overview = ArtworkOverviewContent.MovieOverview(
                    movie = fullMovie.movie,
                    genres = fullMovie.genres
                ),
                people = PeopleMockup.cast.toImmutableList(),
            ),
            sendIntent = {}
        )
    }
}
