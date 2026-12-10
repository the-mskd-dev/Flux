package com.mskd.flux.ui.media.episode

import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.mskd.flux.core.model.artwork.Episode
import com.mskd.flux.mockups.MediaMockups
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.PortraitPreview
import com.mskd.flux.ui.blurContent
import com.mskd.flux.ui.components.FixedChip
import com.mskd.flux.ui.grayScale
import com.mskd.flux.ui.media.MediaThumbnail
import com.mskd.flux.ui.motion.Motion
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
    isBlurred: Boolean = false,
    onClick: (Episode) -> Unit,
    dropDownMenu: @Composable ((isVisible: Boolean, onDismissRequest: () -> Unit) -> Unit)? = null
) {

    var showMenu by remember { mutableStateOf(false) }

    val thumbnailShape = Design.shapes.corners
    val shadowColor = MaterialTheme.colorScheme.primary
    val selectionTransition = updateTransition(
        targetState = isSelected,
        label = "episode_selection"
    )
    val elevationOffset by selectionTransition.animateDp(
        transitionSpec = { Motion.defaultSpatial() },
        label = "episode_elevation_offset"
    ) { selected -> if (selected) (-4).dp else 0.dp }
    val shadowAlpha by selectionTransition.animateFloat(
        transitionSpec = { Motion.defaultEffects() },
        label = "episode_shadow_alpha"
    ) { selected -> if (selected) 0.45f else 0f }
    val shadowRadius by selectionTransition.animateDp(
        transitionSpec = { Motion.defaultEffects() },
        label = "episode_shadow_radius"
    ) { selected -> if (selected) 14.dp else 0.dp }
    val shadowOffsetY by selectionTransition.animateDp(
        transitionSpec = { Motion.defaultSpatial() },
        label = "episode_shadow_offset_y"
    ) { selected -> if (selected) 6.dp else 0.dp }

    Column(
        modifier = modifier
    ) {

        Box(
            modifier = Modifier.graphicsLayer {
                translationY = elevationOffset.toPx()
            },
            contentAlignment = Alignment.Center
        ) {

            MediaThumbnail(
                modifier = Modifier
                    .width(200.dp)
                    .then(
                        if (shadowAlpha > 0f) {
                            Modifier.dropShadow(
                                shape = thumbnailShape,
                                shadow = Shadow(
                                    radius = shadowRadius.coerceAtLeast(0.dp),
                                    color = shadowColor,
                                    offset = DpOffset(x = 0.dp, y = shadowOffsetY),
                                    alpha = shadowAlpha.coerceIn(0f, 1f),
                                )
                            )
                        } else {
                            Modifier
                        }
                    )
                    .clip(thumbnailShape)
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

    dropDownMenu?.invoke(showMenu) { showMenu = false }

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
                .background(MaterialTheme.colorScheme.background)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(Design.Space.medium)
        ) {
            EpisodeItem(
                episode = MediaMockups.episode1,
                isSelected = false,
                onClick = {}
            )

            EpisodeItem(
                episode = MediaMockups.episode1,
                isSelected = true,
                onClick = {}
            )

            EpisodeItem(
                episode = MediaMockups.episode1.copy(isAvailable = false),
                isSelected = false,
                onClick = {}
            )
        }
    }
}