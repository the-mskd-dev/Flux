package com.mskd.flux.features.people.ui.components.person

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import com.mskd.flux.core.model.artwork.Artwork
import com.mskd.flux.features.people.presentation.PeopleIntent
import com.mskd.flux.mockups.MediaMockups
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.bleedHorizontal
import com.mskd.flux.ui.horizontalFadingEdge
import com.mskd.flux.ui.components.containers.FluxBox
import com.mskd.flux.ui.dimensions.itemWidthFor
import com.mskd.flux.ui.media.MediaItem
import com.mskd.flux.ui.text.Text
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.also_in
import org.jetbrains.compose.resources.stringResource

@Composable
fun PersonArtworks(
    artworks: List<Artwork>,
    sendIntent: (PeopleIntent) -> Unit
) {

    val listState = rememberLazyListState()
    var itemWidth by remember { mutableStateOf(Design.Dimension.itemWidth) }
    val density = LocalDensity.current

    FluxBox(modifier = Modifier.fillMaxWidth()) {

        Column(
            verticalArrangement = Arrangement.spacedBy(Design.Space.small),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Text.Content.Title(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.also_in),
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )

            LazyRow(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { size ->
                        with(density) {
                            itemWidth = itemWidthFor(
                                screenWidthDp = size.width.toDp(),
                                columns = 3
                            )
                        }
                    }
                    .bleedHorizontal()
                    .horizontalFadingEdge(listState = listState),
                horizontalArrangement = Arrangement.spacedBy(Design.Space.small),
                verticalAlignment = Alignment.Top,
                contentPadding = PaddingValues(horizontal = Design.Space.medium)
            ) {

                items(items = artworks, key = { it.id }) { artwork ->

                    MediaItem(
                        modifier = Modifier
                            .width(itemWidth)
                            .widthIn(max = Design.Dimension.itemWidth),
                        path = artwork.imagePath,
                        description = artwork.title,
                        onClick = { rgb -> sendIntent(PeopleIntent.OnArtworkClick(artwork = artwork, rgb = rgb)) }
                    )

                }

            }

        }

    }

}

@Preview
@Composable
fun PersonArtworks_Preview() {
    FluxThemePreview {
        Box(modifier = Modifier.fillMaxWidth()) {
            PersonArtworks(
                artworks = MediaMockups.artworks,
                sendIntent = {}
            )
        }
    }
}