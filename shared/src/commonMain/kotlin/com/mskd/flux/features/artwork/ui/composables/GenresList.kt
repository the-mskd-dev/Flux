package com.mskd.flux.features.artwork.ui.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlexBox
import androidx.compose.foundation.layout.FlexDirection
import androidx.compose.foundation.layout.FlexWrap
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mskd.flux.core.model.artwork.Genre
import com.mskd.flux.mockups.DetailsMockup
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.bleedHorizontal
import com.mskd.flux.ui.horizontalFadingEdge
import com.mskd.flux.ui.components.InfoTag

@Composable
fun GenresList(
    genres: List<Genre>,
    isTwoPane: Boolean = false,
    startPadding: Dp = 0.dp,
    endPadding: Dp = 0.dp,
) {

    if (isTwoPane) {
        FlexBox(
            modifier = Modifier.fillMaxWidth(),
            config = {
                direction(FlexDirection.Row)
                wrap(FlexWrap.Wrap)
                gap(Design.Space.small)
            }
        ) {
            genres.forEach { genre ->
                InfoTag(
                    text = genre.name,
                    backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    } else {
        val listState = rememberLazyListState()
        val start = startPadding + Design.Space.medium
        val end = endPadding + Design.Space.medium

        LazyRow(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .bleedHorizontal(start = start, end = end)
                .horizontalFadingEdge(listState = listState),
            horizontalArrangement = Arrangement.spacedBy(
                space = Design.Space.small,
                alignment = Alignment.CenterHorizontally
            ),
            contentPadding = PaddingValues(start = start, end = end)
        ) {

            items(items = genres, key = { it.id }) { genre ->
                InfoTag(
                    text = genre.name,
                    backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }

        }
    }

}

@Preview
@Composable
fun GenresList_Preview() {
    FluxThemePreview {
        GenresList(genres = DetailsMockup.allGenres)
    }
}