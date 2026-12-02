package com.mskd.flux.features.people.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.mskd.flux.features.people.domain.model.PersonDetails
import com.mskd.flux.features.people.presentation.PeopleIntent
import com.mskd.flux.features.people.ui.components.person.PersonArtworks
import com.mskd.flux.features.people.ui.components.person.PersonIdCard
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.components.fluxSafeSystemInsets
import com.mskd.flux.ui.fillMaxWidthWithLimit
import com.mskd.flux.ui.media.OverviewItem
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.biography
import org.jetbrains.compose.resources.stringResource

@Composable
fun PersonScreenContent(
    details: PersonDetails,
    sendIntent: (PeopleIntent) -> Unit
) {

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidthWithLimit()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(fluxSafeSystemInsets)
                .padding(horizontal = Design.Space.medium, vertical = Design.Space.small),
            verticalArrangement = Arrangement.spacedBy(Design.Space.medium),
        ) {

            PersonIdCard(
                details = details,
                onBack = { sendIntent(PeopleIntent.OnBackTap) }
            )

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