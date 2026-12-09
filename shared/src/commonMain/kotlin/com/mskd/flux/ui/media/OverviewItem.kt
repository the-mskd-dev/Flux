package com.mskd.flux.ui.media

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.mskd.flux.core.model.artwork.Episode
import com.mskd.flux.mockups.MediaMockups
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.blurText
import com.mskd.flux.ui.components.buttons.ReadMoreButton
import com.mskd.flux.ui.components.containers.FluxBox
import com.mskd.flux.ui.media.episode.spoilerToggle
import com.mskd.flux.ui.motion.expressiveContentSize
import com.mskd.flux.ui.text.Text
import com.mskd.flux.ui.theme.FluxTheme
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.episode
import flux.shared.generated.resources.no_summary
import flux.shared.generated.resources.season
import flux.shared.generated.resources.summary
import org.jetbrains.compose.resources.stringResource

@Composable
fun OverviewItem(
    modifier: Modifier = Modifier,
    title: String,
    description: String,
    fixedSize: Boolean = false,
    isSpoiler: Boolean = false,
    isBlurred: Boolean = false,
    // Blur the title with the description, when the title itself is a spoiler (an Episode title).
    isTitleSpoiler: Boolean = false,
    onToggleSpoiler: () -> Unit = {},
    topDetails: @Composable () -> Unit = {},
    subtitle: @Composable () -> Unit = {}
) {

    var expanded by remember { mutableStateOf(fixedSize) }
    var isOverflowing by remember { mutableStateOf(false) }
    val isHidden = isBlurred && !expanded

    FluxBox(
        modifier = modifier.fillMaxWidth(),
    ) {

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Design.Space.small)
        ) {

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Design.Space.extraSmall)
            ) {

                topDetails()

                Text.Content.Title(
                    modifier = Modifier
                        .fillMaxWidth()
                        .blurText(blurred = isTitleSpoiler && isHidden),
                    text = title,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                subtitle()

            }

            Text.Content.Body(
                modifier = Modifier
                    .fillMaxWidth()
                    .spoilerToggle(
                        // Expanded text is readable without being revealed: a tap must not reveal it for good.
                        isSpoiler = isSpoiler && !(expanded && isBlurred),
                        isBlurred = isHidden,
                        onToggle = onToggleSpoiler
                    )
                    .blurText(blurred = isHidden)
                    .expressiveContentSize(
                        alignment = Alignment.TopStart,
                        clip = true,
                    ),
                text = description.ifEmpty { stringResource(Res.string.no_summary) },
                textAlign = TextAlign.Left,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = if (expanded) Int.MAX_VALUE else 4,
                overflow = if (expanded) TextOverflow.Clip else TextOverflow.Ellipsis,
                onTextLayout = { result ->
                    if (!expanded) {
                        isOverflowing = result.hasVisualOverflow
                    }
                }
            )

            if ((isOverflowing || expanded) && !fixedSize) {
                ReadMoreButton(
                    modifier = Modifier.align(Alignment.End),
                    onClick = { expanded = !expanded },
                    isExpanded = expanded
                )
            }

        }

    }

}

@Composable
fun EpisodesDetails(episode: Episode) {

    Row(horizontalArrangement = Arrangement.spacedBy(Design.Space.medium)) {
        Text.Content.Label(
            text = stringResource(Res.string.season, episode.season).uppercase(),
            color = MaterialTheme.colorScheme.primary,
        )
        Text.Content.Label(
            text = stringResource(Res.string.episode, episode.number).uppercase(),
            color = MaterialTheme.colorScheme.secondary
        )
    }

}

@Preview
@Composable
fun OverviewItem_Preview_Movie() {
    FluxTheme {
        OverviewItem(
            title = stringResource(Res.string.summary),
            description = MediaMockups.movie.description,
            subtitle = { MediaDetailsHorizontal(media = MediaMockups.movie) }
        )
    }
}

@Preview
@Composable
fun OverviewItem_Preview_Season() {
    FluxTheme {
        OverviewItem(
            title = stringResource(Res.string.summary),
            description = MediaMockups.season1.description,
        )
    }
}

@Preview
@Composable
fun OverviewItem_Preview_Episode() {
    FluxTheme {
        OverviewItem(
            title = MediaMockups.episode1.title,
            description = MediaMockups.episode1.description,
            topDetails = { EpisodesDetails(episode = MediaMockups.episode1) },
            subtitle = { MediaDetailsHorizontal(media = MediaMockups.episode1) }
        )
    }
}

