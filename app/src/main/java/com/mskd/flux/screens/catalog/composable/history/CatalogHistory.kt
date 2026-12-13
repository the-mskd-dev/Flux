package com.mskd.flux.screens.catalog.composable.history

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.mskd.flux.features.catalog.presentation.CatalogIntent
import com.mskd.flux.features.history.domain.model.HistoryEntry
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.bleedHorizontal
import com.mskd.flux.ui.text.Text
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.continue_watching
import org.jetbrains.compose.resources.stringResource

@Composable
fun CatalogHistory(
    modifier: Modifier = Modifier,
    entries: List<HistoryEntry>,
    startPadding: Dp = Design.Space.medium,
    endPadding: Dp = Design.Space.medium,
    sendIntent: (CatalogIntent) -> Unit
) {

    AnimatedVisibility(
        modifier = modifier
            .bleedHorizontal(start = startPadding, end = endPadding)
            .fillMaxWidth(),
        visible = entries.isNotEmpty()
    ) {

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Design.Space.medium)
        ) {

            Text.Content.Title(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = startPadding, end = endPadding),
                text = stringResource(Res.string.continue_watching),
                color = MaterialTheme.colorScheme.onBackground
            )

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Design.Space.small),
                contentPadding = PaddingValues(start = startPadding, end = endPadding)
            ) {

                items(items = entries, key = { it.media.artworkId }) { entry ->

                    CatalogHistoryItem(
                        modifier = Modifier.animateItem(),
                        entry = entry,
                        sendIntent = sendIntent
                    )

                }

            }

        }

    }

}