package com.mskd.flux.ui.media

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.tooling.preview.Preview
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

        MediaDetailsItems(media = media)

    }

}

@Composable
fun MediaDetailsItems(media: Media) {

    media.releaseDate?.formattedText?.let {

        MediaDetailItem(
            painter = painterResource(Res.drawable.ic_date),
            text = it,
        )

    }

    if (media.duration > 0L) {
        MediaDetailItem(
            painter = painterResource(Res.drawable.ic_time),
            text = media.duration.coerceAtLeast(1_000L).timeDescription(),
        )
    }

    if (media.artworkId != Artwork.UNKNOWN_ID) {

        MediaDetailItem(
            painter = painterResource(Res.drawable.ic_rating),
            text = "${media.voteAverage.toRating}/10",
        )

    }

}

@Composable
fun MediaDetailItem(
    painter: Painter?,
    text: String,
) {

    InfoTag(
        painter = painter,
        text = text,
        textStyle = Text.Style.labelSmall(),
        backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        paddingValues = PaddingValues(vertical = Design.Space.extraSmall, horizontal = Design.Space.small)
    )

}

@Preview
@Composable
fun MediaDetails_Preview() {
    FluxTheme {
        MediaDetails(
            media = MediaMockups.episode1
        )
    }
}