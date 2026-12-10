package com.mskd.flux.ui.media.episode

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.unit.dp
import com.mskd.flux.core.model.artwork.Episode
import com.mskd.flux.core.model.artwork.Status
import com.mskd.flux.mockups.MediaMockups
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.PortraitPreview
import com.mskd.flux.ui.blurContent
import com.mskd.flux.ui.components.FixedChip
import com.mskd.flux.ui.grayScale
import com.mskd.flux.ui.media.MediaThumbnail
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.content_unavailable
import flux.shared.generated.resources.spoiler_hidden
import flux.shared.generated.resources.spoiler_reveal
import org.jetbrains.compose.resources.stringResource

@Composable
fun EpisodeItem(
    modifier: Modifier = Modifier,
    episode: Episode,
    isSelected: Boolean,
    isExpanded: Boolean = false,
    isBlurred: Boolean = false,
    isSpoiler: Boolean = false,
    onClick: (Episode) -> Unit,
    onReadMoreTap: (Boolean) -> Unit = {},
    onToggleSpoiler: () -> Unit = {},
    dropDownMenu: @Composable ((isVisible: Boolean, onDismissRequest: () -> Unit) -> Unit)? = null
) {

    var showMenu by remember { mutableStateOf(false) }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {

        Column {

            Box(
                modifier = Modifier
                    .border(
                        width = 4.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        shape = Design.shapes.corners
                    )
                    .clip(Design.shapes.corners)
                    .padding(all = 6.dp),
                contentAlignment = Alignment.Center
            ) {

                MediaThumbnail(
                    modifier = Modifier
                        .clip(Design.shapes.corners)
                        .width(200.dp)
                        .let { if (episode.isAvailable) it else it.grayScale() }
                        .blurContent(blurred = isBlurred)
                        .combinedClickable(
                            onClick = { onClick(episode) },
                            onLongClick = { showMenu = dropDownMenu != null }
                        ),
                    media = episode,
                )

                if (!episode.isAvailable) {
                    FixedChip(
                        text = stringResource(Res.string.content_unavailable),
                        backgroundColor = MaterialTheme.colorScheme.errorContainer,
                        textColor = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }

            }

            EpisodeTitle(
                episode = episode,
                isSelected = isSelected,
                isBlurred = isBlurred
            )

        }

    }

    dropDownMenu?.invoke(
        showMenu,
        { showMenu = false }
    )

}
/**
 * Tapping the description of a spoiler reveals or hides it instead of playing the episode. A hidden
 * description is announced as hidden, with a "reveal" action, rather than read out.
 */
@Composable
fun Modifier.spoilerToggle(
    isSpoiler: Boolean,
    isBlurred: Boolean,
    onToggle: () -> Unit,
): Modifier {
    if (!isSpoiler) return this
    val hiddenLabel = stringResource(Res.string.spoiler_hidden)
    val revealLabel = stringResource(Res.string.spoiler_reveal)
    return this
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onToggle
        )
        .then(
            if (isBlurred) Modifier.clearAndSetSemantics {
                contentDescription = hiddenLabel
                onClick(label = revealLabel) { onToggle(); true }
            } else Modifier
        )
}

@PortraitPreview
@Composable
fun EpisodeItem_Preview() {
    FluxThemePreview {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(Design.Space.medium)
        ) {
            EpisodeItem(
                episode = MediaMockups.episode1,
                isSelected = false,
                isExpanded = false,
                onReadMoreTap = {},
                onClick = {}
            )

            EpisodeItem(
                episode = MediaMockups.episode1,
                isSelected = true,
                isExpanded = false,
                onReadMoreTap = {},
                onClick = {}
            )

            EpisodeItem(
                episode = MediaMockups.episode1.copy(isAvailable = false),
                isSelected = false,
                isExpanded = false,
                onReadMoreTap = {},
                onClick = {}
            )
        }
    }
}