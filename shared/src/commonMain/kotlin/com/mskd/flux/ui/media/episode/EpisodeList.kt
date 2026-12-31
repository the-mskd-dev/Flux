package com.mskd.flux.ui.media.episode

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mskd.flux.core.model.artwork.Episode
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.bleedHorizontal
import com.mskd.flux.ui.horizontalFadingEdge
import com.mskd.flux.ui.text.Text
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.episodes
import org.jetbrains.compose.resources.stringResource

/**
 * Episode list of an Artwork page, sorted by number, with the spoiler masking of each Episode.
 * Adds nothing when [episodes] is empty.
 */
@Composable
fun EpisodesList(
    episodes: List<Episode>,
    selectedMediaId: Long,
    blurredEpisodeIds: Set<Long>,
    actions: EpisodeActions,
    startPadding: Dp = 0.dp,
    endPadding: Dp = 0.dp,
) {

    if (episodes.isEmpty()) return

    val selectedIndex = episodes.indexOfFirst { it.id == selectedMediaId }.coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex)

    LaunchedEffect(selectedIndex) {
        listState.animateScrollToItem(selectedIndex)
    }

    val start = startPadding + Design.Space.medium
    val end = endPadding + Design.Space.medium

    Column(
        modifier = Modifier,
        verticalArrangement = Arrangement.spacedBy(Design.Space.medium),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text.Content.Title(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(Res.string.episodes),
            color = MaterialTheme.colorScheme.onBackground
        )

        LazyRow(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .bleedHorizontal(start = start, end = end)
                .horizontalFadingEdge(listState = listState),
            horizontalArrangement = Arrangement.spacedBy(Design.Space.medium),
            verticalAlignment = Alignment.Top,
            contentPadding = PaddingValues(start = start, end = end)
        ) {

            items(items = episodes, key = { it.id to it.currentTime }) { episode ->

                EpisodeItem(
                    modifier = Modifier
                        .width(200.dp)
                        .animateItem(),
                    episode = episode,
                    isSelected = episode.id == selectedMediaId,
                    onClick = { actions.onSelect(episode) },
                    isBlurred = episode.id in blurredEpisodeIds,
                    dropDownMenu = { isVisible, onDismissRequest ->
                        EpisodeDropDownMenu(
                            isVisible = isVisible,
                            episode = episode,
                            onDismissRequest = onDismissRequest,
                            actions = actions,
                        )
                    }
                )


            }

        }

    }

}