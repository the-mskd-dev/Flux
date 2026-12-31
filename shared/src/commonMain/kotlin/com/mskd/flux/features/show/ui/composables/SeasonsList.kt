package com.mskd.flux.features.show.ui.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mskd.flux.core.model.artwork.FullArtwork
import com.mskd.flux.features.show.presentation.ShowIntent
import com.mskd.flux.mockups.MediaMockups
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.bleedHorizontal
import com.mskd.flux.ui.horizontalFadingEdge
import com.mskd.flux.ui.dimensions.itemWidthFor
import com.mskd.flux.ui.dimensions.seasonsColumnsForWidth
import com.mskd.flux.ui.text.Text
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.seasons
import org.jetbrains.compose.resources.stringResource

@Composable
fun SeasonsList(
    fullShow: FullArtwork.FullShow,
    startPadding: Dp = 0.dp,
    endPadding: Dp = 0.dp,
    sendIntent: (ShowIntent) -> Unit
) {

    val listState = rememberLazyListState()
    var containerWidthDp by remember { mutableStateOf<Dp?>(null) }
    val density = LocalDensity.current
    val defaultColumns = Design.itemsPerRow.seasons
    val itemWidth = containerWidthDp?.let { widthDp ->
        val columns = seasonsColumnsForWidth(
            containerWidthDp = widthDp,
            defaultColumns = defaultColumns,
        )
        itemWidthFor(
            screenWidthDp = widthDp,
            columns = columns,
        )
    } ?: Design.Dimension.itemWidth
    val start = startPadding + Design.Space.medium
    val end = endPadding + Design.Space.medium

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .onSizeChanged { size ->
                with(density) {
                    containerWidthDp = size.width.toDp()
                }
            },
        verticalArrangement = Arrangement.spacedBy(Design.Space.medium)
    ) {

        Text.Content.Title(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(Res.string.seasons),
            color = MaterialTheme.colorScheme.onBackground
        )

        LazyRow(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .bleedHorizontal(start = start, end = end)
                .horizontalFadingEdge(listState = listState),
            horizontalArrangement = Arrangement.spacedBy(Design.Space.medium),
            contentPadding = PaddingValues(start = start, end = end)
        ) {

            items(items = fullShow.seasons, key = { it.season } ) { season ->

                SeasonItem(
                    modifier = Modifier.width(itemWidth),
                    season = season,
                    episodes = fullShow.episodes.filter { it.season == season.season },
                    onClick = {
                        sendIntent(
                            ShowIntent.OnSeasonClick(
                                season = season.season,
                                rgb = it
                            )
                        )
                    },
                    onLongPress = { sendIntent(ShowIntent.ShowSeasonPreview(season = season)) }
                )

            }

        }

    }

}

@Preview
@Composable
fun SeasonsList_Preview() {
    FluxThemePreview {
        Box(modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Design.Space.medium)
        ) {
            SeasonsList(
                fullShow = MediaMockups.fullShow,
                sendIntent = {}
            )
        }
    }
}
