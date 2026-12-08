package com.mskd.flux.features.show.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import com.mskd.flux.core.model.artwork.ArtworkPageType
import com.mskd.flux.core.model.artwork.FullArtwork
import com.mskd.flux.core.model.artwork.Person
import com.mskd.flux.features.artwork.presentation.ArtworkOverviewContent
import com.mskd.flux.features.artwork.ui.composables.ArtworkHeader
import com.mskd.flux.features.artwork.ui.composables.ArtworkOverview
import com.mskd.flux.features.people.ui.components.people.PeopleList
import com.mskd.flux.features.show.presentation.ShowIntent
import com.mskd.flux.features.show.ui.composables.SeasonsList
import com.mskd.flux.mockups.MediaMockups
import com.mskd.flux.mockups.PeopleMockup
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.PortraitPreview
import com.mskd.flux.ui.bleedHorizontal
import com.mskd.flux.ui.plus
import com.mskd.flux.ui.theme.FluxTheme

@Composable
fun ShowContentRegular(
    fullShow: FullArtwork.FullShow,
    people: List<Person>,
    paddingValues: PaddingValues,
    sendIntent: (ShowIntent) -> Unit
) {

    val layoutDirection = LocalLayoutDirection.current
    val startPadding = paddingValues.calculateStartPadding(layoutDirection)
    val endPadding = paddingValues.calculateEndPadding(layoutDirection)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(Design.Space.medium),
        contentPadding = paddingValues.plus(
            includeTop = false,
            horizontal = Design.Space.medium,
        )
    ) {

        item {

            //TODO Put this in background
            ArtworkHeader(
                modifier = Modifier.bleedHorizontal(
                    start = startPadding,
                    end = endPadding,
                ),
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

}

@PortraitPreview
@Composable
fun ShowContentRegular_Preview() {
    FluxTheme {
        ShowContentRegular(
            fullShow = MediaMockups.fullShow,
            paddingValues = PaddingValues.Zero,
            people = PeopleMockup.all,
            sendIntent = {}
        )
    }
}