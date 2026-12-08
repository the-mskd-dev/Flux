package com.mskd.flux.features.show.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mskd.flux.core.model.artwork.ContentType
import com.mskd.flux.core.model.artwork.FullArtwork
import com.mskd.flux.core.model.artwork.Person
import com.mskd.flux.core.model.core.State
import com.mskd.flux.features.artwork.ui.composables.ArtworkDialogs
import com.mskd.flux.features.identification.presentation.IdentificationAvailability
import com.mskd.flux.features.show.presentation.ShowDialog
import com.mskd.flux.features.show.presentation.ShowEvent
import com.mskd.flux.features.show.presentation.ShowIntent
import com.mskd.flux.features.show.presentation.ShowViewModel
import com.mskd.flux.features.show.ui.composables.SeasonDialog
import com.mskd.flux.features.show.ui.composables.ShowDropDownMenu
import com.mskd.flux.mockups.MediaMockups
import com.mskd.flux.mockups.PeopleMockup
import com.mskd.flux.navigation.domain.Route
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.components.ErrorScreen
import com.mskd.flux.ui.components.FluxScaffold
import com.mskd.flux.ui.components.LoadingScreen
import com.mskd.flux.ui.components.buttons.SmallButton
import com.mskd.flux.ui.dimensions.rememberScreenDimensions
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.oups_an_error_occured
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun ShowScreen(
    artworkId: Long,
    colorScheme: ColorScheme,
    navigate: (Route) -> Unit,
    onBack: () -> Unit,
    onIdentified: (artworkId: Long, type: ContentType) -> Unit,
    viewModel: ShowViewModel = koinViewModel(parameters = { parametersOf(artworkId) })
) {

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.event.collect { event ->
            when (event) {
                ShowEvent.BackToPreviousScreen -> onBack()
                is ShowEvent.Identified -> onIdentified(event.artworkId, event.type)
                is ShowEvent.NavigateToSeason -> navigate(Route.Season(artworkId = event.artworkId, season = event.season, rgb = event.rgb))
                is ShowEvent.NavigateToPerson -> navigate(Route.Person(person = event.person))
                is ShowEvent.NavigateToGallery -> navigate(Route.Gallery(artworkId = event.artworkId, contentType = event.contentType))
            }
        }
    }

    AnimatedContent(
        targetState = uiState.state,
        label = "ShowScreenState",
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        contentKey = { state ->
            when (state) {
                is State.Loading -> "loading"
                is State.Error -> "error"
                is State.Content -> "content_${state.content.fullShow.artwork.id}"
            }
        }
    ) { state ->

        when (state) {
            State.Loading -> LoadingScreen()
            is State.Error -> {
                ErrorScreen(
                    message = stringResource(Res.string.oups_an_error_occured),
                    onBackButtonClick = { viewModel.handleIntent(ShowIntent.OnBackTap) }
                )
            }
            is State.Content -> {
                val content = state.content
                MaterialTheme(colorScheme = colorScheme) {
                    ShowScreenContent(
                        fullShow = content.fullShow,
                        people = content.people,
                        identification = content.identification,
                        dialog = content.dialog,
                        sendIntent = viewModel::handleIntent
                    )
                }
            }

        }

    }

}