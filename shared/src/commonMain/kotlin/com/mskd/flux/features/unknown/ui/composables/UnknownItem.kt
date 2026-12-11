package com.mskd.flux.features.unknown.ui.composables

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import com.mskd.flux.core.model.artwork.Media
import com.mskd.flux.features.identification.presentation.IdentificationAvailability
import com.mskd.flux.features.unknown.presentation.UnknownIntent
import com.mskd.flux.mockups.MediaMockups
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.LocalUiShapes
import com.mskd.flux.ui.media.MediaDetailItem
import com.mskd.flux.ui.media.MediaDetailsItems
import com.mskd.flux.ui.media.MediaThumbnail
import com.mskd.flux.ui.text.Text
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.episode
import flux.shared.generated.resources.season
import flux.shared.generated.resources.season_and_episode
import org.jetbrains.compose.resources.stringResource

@Composable
fun UnknownItem(
    modifier: Modifier = Modifier,
    media: Episode,
    identification: IdentificationAvailability,
    sendIntent: (UnknownIntent) -> Unit
) {

    var showMenu by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .clip(LocalUiShapes.current.corners)
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .combinedClickable(
                onClick = { sendIntent(UnknownIntent.PlayMedia(media = media)) },
                onLongClick = { showMenu = true }
            )
            .padding(Design.Space.medium),
    ) {

        Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(Design.Space.medium)
        ) {

            MediaThumbnail(
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .weight(.4f),
                media = media,
            )

            Column(
                modifier = Modifier.weight(.6f),
                horizontalAlignment = Alignment.Start
            ) {

                Text.Card.Title(
                    text =  media.title,
                    textAlign = TextAlign.Start,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                UnknownDetails(media = media)

            }

        }

        UnknownDropDownMenu(
            isVisible = showMenu,
            episode = media,
            identification = identification,
            onDismissRequest = { showMenu = false },
            sendIntent = sendIntent
        )

    }

}

@Composable
fun UnknownDetails(media: Episode) {

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Design.Space.extraSmall),
        horizontalArrangement = Arrangement.spacedBy(Design.Space.extraSmall),
    ) {

        if (media.season > 0) {
            MediaDetailItem(
                painter = null,
                text = stringResource(Res.string.season, media.season)
            )
        }

        if (media.number > 0) {
            MediaDetailItem(
                painter = null,
                text = stringResource(Res.string.episode, media.number)
            )
        }

        MediaDetailsItems(media = media)

    }

}

@Preview
@Composable
fun UnknownItem_Preview() {
    FluxThemePreview {
        Column(
            modifier = Modifier.padding(all = Design.Space.medium),
            verticalArrangement = Arrangement.spacedBy(Design.Space.small)
        ) {
            UnknownItem(
                media = MediaMockups.unknownEpisode,
                identification = IdentificationAvailability.ENABLED,
                sendIntent = {}
            )
            UnknownItem(
                media = MediaMockups.unknownMovie,
                identification = IdentificationAvailability.ENABLED,
                sendIntent = {}
            )
        }
    }

}