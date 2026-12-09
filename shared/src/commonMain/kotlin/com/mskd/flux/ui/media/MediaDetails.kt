package com.mskd.flux.ui.media

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mskd.flux.core.model.artwork.Artwork
import com.mskd.flux.core.model.artwork.Episode
import com.mskd.flux.core.model.artwork.Media
import com.mskd.flux.mockups.MediaMockups
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.components.InfoTag
import com.mskd.flux.ui.text.Text
import com.mskd.flux.ui.theme.FluxTheme
import com.mskd.flux.utils.extensions.formattedText
import com.mskd.flux.utils.extensions.releaseDate
import com.mskd.flux.utils.extensions.timeDescription
import com.mskd.flux.utils.extensions.toRating
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.episode
import flux.shared.generated.resources.ic_date
import flux.shared.generated.resources.ic_rating
import flux.shared.generated.resources.ic_star
import flux.shared.generated.resources.ic_time
import flux.shared.generated.resources.season
import flux.shared.generated.resources.season_and_episode
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun MediaDetails(media: Media) {

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Design.Space.extraSmall),
        horizontalArrangement = Arrangement.spacedBy(Design.Space.extraSmall),
    ) {

        media.releaseDate?.formattedText?.let {

            InfoTag(
                painter = painterResource(Res.drawable.ic_date),
                text = it,
                textStyle = Text.Style.labelSmall(),
                backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )

        }

        if (media.duration > 0L) {
            InfoTag(
                painter = painterResource(Res.drawable.ic_time),
                text = media.duration.coerceAtLeast(1_000L).timeDescription(),
                textStyle = Text.Style.labelSmall(),
                backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }

        if (media.artworkId != Artwork.UNKNOWN_ID) {

            InfoTag(
                painter = painterResource(Res.drawable.ic_star),
                text = "${media.voteAverage.toRating}/10",
                textStyle = Text.Style.labelSmall(),
                backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )

        }

    }

}
@Composable
fun MediaDetailsHorizontal(media: Media) {

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Design.Space.small)
    ) {

        MediaDetailsItems(media = media)

    }

}

@Composable
fun MediaDetailsVertical(media: Media) {

    Column {

        if (media is Episode && media.isUnknown) {

            val seasonAndEpisode = when {
                (media.season >= 0 && media.number >= 0) -> stringResource(Res.string.season_and_episode, media.season, media.number)
                media.season >= 0 -> stringResource(Res.string.season, media.season)
                media.number >= 0 -> stringResource(Res.string.episode, media.number)
                else -> null
            }

            Text.Card.Label(
                text = seasonAndEpisode?.lowercase(),
                color = MaterialTheme.colorScheme.secondary,
            )

        }

        MediaDetailsItems(media = media)

    }

}

@Composable
fun MediaDetailsItems(media: Media) {

    media.releaseDate?.formattedText?.let {

        MediaDetailItem(
            painter = painterResource(Res.drawable.ic_date),
            text = it,
            contentDescription = "release date icon"
        )

    }

    if (media.duration > 0L) {
        MediaDetailItem(
            painter = painterResource(Res.drawable.ic_time),
            text = media.duration.coerceAtLeast(1_000L).timeDescription(),
            contentDescription = "duration icon"
        )
    }

    if (media.artworkId != Artwork.UNKNOWN_ID) {

        MediaDetailItem(
            painter = painterResource(Res.drawable.ic_rating),
            text = "${media.voteAverage.toRating}/10",
            contentDescription = "rating icon"
        )

    }

}

@Composable
fun MediaDetailItem(
    painter: Painter,
    text: String,
    contentDescription: String
) {

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Design.Space.extraSmall)
    ) {


        Icon(
            modifier = Modifier.size(12.dp),
            painter = painter,
            tint = MaterialTheme.colorScheme.secondary,
            contentDescription = contentDescription
        )

        Text.Card.Label(
            text = text,
            color = MaterialTheme.colorScheme.secondary
        )

    }

}

@Preview
@Composable
fun MediaDetailsHorizontal_Preview() {
    FluxTheme {
        MediaDetailsHorizontal(
            media = MediaMockups.episode1
        )
    }
}

@Preview
@Composable
fun MediaDetailsVertical_Preview() {
    FluxTheme {
        MediaDetailsVertical(
            media = MediaMockups.episode1
        )
    }
}

@Preview
@Composable
fun MediaDetailsHorizontal_Unknown_Preview() {
    FluxTheme {
        MediaDetailsHorizontal(
            media = MediaMockups.unknownEpisode
        )
    }
}

@Preview
@Composable
fun MediaDetailsVertical_Unknown_Preview() {
    FluxTheme {
        MediaDetailsVertical(
            media = MediaMockups.unknownEpisode
        )
    }
}