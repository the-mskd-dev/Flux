package com.mskd.flux.ui.media.episode

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.mskd.flux.core.model.artwork.Episode
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.blurText
import com.mskd.flux.ui.text.Text

@Composable
fun EpisodeTitle(
    episode: Episode,
    isSelected: Boolean,
    isBlurred: Boolean
) {

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Design.Space.extraSmall),
    ) {

        if (episode.number >= 0 && !episode.isUnknown) {
            Text.Card.Title(
                modifier = Modifier.alpha(if (isSelected)1F else .6f),
                text =  "${episode.number}.",
                textAlign = TextAlign.Start,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Text.Card.Title(
            modifier = Modifier
                .weight(1f)
                .blurText(blurred = isBlurred)
                .alpha(if (isSelected) 1f else .6f),
            text =  episode.title,
            textAlign = TextAlign.Start,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onBackground
        )

    }

}