package com.mskd.flux.features.show.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.mskd.flux.core.model.artwork.ArtworkPageType
import com.mskd.flux.core.model.artwork.FullArtwork
import com.mskd.flux.core.model.artwork.Person
import com.mskd.flux.features.artwork.presentation.ArtworkOverviewContent
import com.mskd.flux.features.artwork.ui.composables.ArtworkHeader
import com.mskd.flux.features.artwork.ui.composables.ArtworkOverview
import com.mskd.flux.features.people.ui.components.people.PeopleList
import com.mskd.flux.features.show.presentation.ShowIntent
import com.mskd.flux.features.show.ui.composables.SeasonItem
import com.mskd.flux.features.show.ui.composables.SeasonsList
import com.mskd.flux.mockups.MediaMockups
import com.mskd.flux.mockups.PeopleMockup
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.PortraitPreview
import com.mskd.flux.ui.plus
import com.mskd.flux.ui.text.Text
import com.mskd.flux.ui.theme.FluxTheme
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.seasons
import org.jetbrains.compose.resources.stringResource

@Composable
fun ShowContentRegular(
    fullShow: FullArtwork.FullShow,
    people: List<Person>,
    scaffoldInnerPadding: PaddingValues,
    sendIntent: (ShowIntent) -> Unit
) {

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .consumeWindowInsets(scaffoldInnerPadding),
        verticalArrangement = Arrangement.spacedBy(Design.Space.medium),
        contentPadding = scaffoldInnerPadding.plus(
            includeTop = false,
            horizontal = Design.Space.medium,
        )
    ) {

        item {

            ArtworkHeader(
                fullArtwork = fullShow,
                showTitle = true,
                pageType = ArtworkPageType.SHOW,
                onImageClick = { sendIntent(ShowIntent.OnArtworkImageClick) },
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
                sendIntent = sendIntent
            )

        }

        if (people.isNotEmpty()) {

            item {

                PeopleList(people = people, onClick = { sendIntent(ShowIntent.OnPersonClick(person = it)) })

            }

        }

    }

}

@PortraitPreview
@Composable
fun ShowContentRegular_Preview() {
    FluxTheme {
        ShowContentRegular(
            fullShow = MediaMockups.fullShow,
            scaffoldInnerPadding = PaddingValues.Zero,
            people = PeopleMockup.all,
            sendIntent = {}
        )
    }
}