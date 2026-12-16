package com.mskd.flux.features.show.ui.composables

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.mskd.flux.core.model.artwork.Episode
import com.mskd.flux.core.model.artwork.Season
import com.mskd.flux.core.model.artwork.Status
import com.mskd.flux.mockups.MediaMockups
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.components.ProgressStatusBar
import com.mskd.flux.ui.components.ProgressStatusChip
import com.mskd.flux.ui.grayScale
import com.mskd.flux.ui.image.FluxImage
import com.mskd.flux.ui.image.seedRgb
import com.mskd.flux.ui.image.toComposeImageBitmap
import com.mskd.flux.ui.text.Text
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.episodes_count
import flux.shared.generated.resources.season
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun SeasonItem(
    modifier: Modifier = Modifier,
    season: Season,
    episodes: List<Episode>,
    onClick: (Int?) -> Unit,
    onLongPress: () -> Unit
) {

    var seedRgb by remember { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Surface(
            modifier = Modifier
                .clip(Design.shapes.corners)
                .fillMaxWidth()
                .aspectRatio(Design.Dimension.itemRatio)
                .combinedClickable(
                    onClick = { onClick(seedRgb) },
                    onLongClick = { onLongPress() }
                ),
            shape = Design.shapes.corners,
            shadowElevation = Design.Elevation.itemShadow
        ) {

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {

                FluxImage(
                    modifier = Modifier
                        .matchParentSize()
                        .let { if (episodes.all { e -> e.status == Status.WATCHED }) it.grayScale() else it },
                    path = season.imagePath.orEmpty(),
                    contentDescription = season.title,
                    onSuccess = { state ->
                        val image = state.result.image
                        scope.launch { seedRgb = image.toComposeImageBitmap().seedRgb() }
                    }
                )

                ProgressStatusChip(
                    isWatched = episodes.all { it.status == Status.WATCHED }
                )


                ProgressStatusBar(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                    isVisible = episodes.any { it.status == Status.WATCHED } && !episodes.all { it.status == Status.WATCHED } && episodes.size > 1,
                    progress = { episodes.count { it.status == Status.WATCHED } / episodes.size.toFloat() }
                )

            }

        }

        Column(
            modifier = Modifier.padding(horizontal = Design.Space.small, vertical = Design.Space.small),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Text.Adaptive(
                modifier = Modifier.fillMaxWidth(),
                text = season.title.ifEmpty { stringResource(Res.string.season, season.season) },
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(
                    maxFontSize = MaterialTheme.typography.titleSmall.fontSize,
                    minFontSize = MaterialTheme.typography.labelSmall.fontSize
                ),
            )

            Text.Card.Label(
                modifier = Modifier.fillMaxWidth(),
                text = pluralStringResource(Res.plurals.episodes_count, episodes.size, episodes.size),
                color = MaterialTheme.colorScheme.secondary,
                textAlign = TextAlign.Center
            )

        }

    }

}

@Preview
@Composable
fun SeasonItem_Preview() {
    FluxThemePreview {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Design.Space.medium)
        ) {

            (1..3).forEach { _ ->
                SeasonItem(
                    modifier = Modifier.weight(1f),
                    season = MediaMockups.season1,
                    episodes = MediaMockups.episodesWithStatus.filter { it.season == MediaMockups.season1.season },
                    onClick = {},
                    onLongPress = {}
                )
            }

        }
    }
}