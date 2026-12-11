package com.mskd.flux.features.people.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mskd.flux.features.people.domain.model.PersonDetails
import com.mskd.flux.features.people.presentation.PeopleIntent
import com.mskd.flux.features.people.ui.components.person.PersonArtworks
import com.mskd.flux.features.people.ui.components.person.PersonIdCard
import com.mskd.flux.mockups.PeopleMockup
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.components.FluxScaffold
import com.mskd.flux.ui.components.fluxSafeSystemInsets
import com.mskd.flux.ui.fillMaxWidthWithLimit
import com.mskd.flux.ui.media.OverviewItem
import com.mskd.flux.ui.scaffoldPadding
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.biography
import org.jetbrains.compose.resources.stringResource

@Composable
fun PersonScreenContent(
    details: PersonDetails,
    sendIntent: (PeopleIntent) -> Unit
) {

    FluxScaffold(
        title = null,
        onBackTap = { sendIntent(PeopleIntent.OnBackTap) }
    ) { innerPadding ->

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .consumeWindowInsets(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Design.Space.medium, vertical = Design.Space.small)
                .scaffoldPadding(
                    innerPadding = innerPadding,
                    horizontal = Design.Space.medium,
                    bottom = Design.Space.large,
                ),
            verticalArrangement = Arrangement.spacedBy(Design.Space.medium),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            PersonIdCard(details = details)

            details.biography?.let {
                OverviewItem(
                    title = stringResource(Res.string.biography),
                    description = details.biography,
                    fixedSize = true
                )
            }

            PersonArtworks(artworks = details.artworks, sendIntent = sendIntent)

        }

    }

}

@Preview
@Composable
fun PersonScreenContent_Preview() {
    FluxThemePreview {
        PersonScreenContent(
            details = PeopleMockup.toPersonDetails(),
            sendIntent = {}
        )
    }
}