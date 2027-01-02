package com.mskd.flux.features.artwork.ui.composables

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.animateInt
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mskd.flux.core.model.artwork.Media
import com.mskd.flux.core.model.artwork.Status
import com.mskd.flux.features.artwork.ui.ARTWORK_PLAY_BUTTON_SHARED_KEY
import com.mskd.flux.features.artwork.ui.LocalArtworkPlayButtonTransition
import com.mskd.flux.mockups.MediaMockups
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.components.ProgressStatusBar
import com.mskd.flux.ui.components.containers.ExpressiveRow
import com.mskd.flux.ui.motion.Motion
import com.mskd.flux.ui.motion.expressivePress
import com.mskd.flux.ui.text.Text
import com.mskd.flux.utils.extensions.timeDescription
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.ic_check
import flux.shared.generated.resources.ic_visibility
import flux.shared.generated.resources.mark_as_not_watched
import flux.shared.generated.resources.mark_as_watched
import flux.shared.generated.resources.remaining_time
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun ArtworkButtons(
    modifier: Modifier = Modifier,
    media: Media,
    onPlay: (Media) -> Unit,
    onChangeWatchStatus: (Media) -> Unit,
    playButtonModifier: Modifier = Modifier,
) {

    val buttonHeight = ButtonDefaults.MediumContainerHeight
    val playState = media.toArtworkPlayButtonState()
    val text = playState.action.label()
    val transitionState = LocalArtworkPlayButtonTransition.current

    Column(
        modifier = modifier.width(300.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Design.Space.small)
    ) {

        MediaStatusProgression(
            modifier = Modifier.fillMaxWidth(),
            media = media
        )

        ExpressiveRow(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Design.Space.small)
        ) {

            val [play, status] = createRefs()

            Box(
                modifier = Modifier
                    .height(buttonHeight)
                    .weight(1f)
                    .then(playButtonModifier)
                    .expressiveSideBounce(ref = play),
                contentAlignment = Alignment.Center,
            ) {
                val fastEffects = Motion.fastEffects<Float>()
                val boundsSpec = Motion.defaultSpatial<Rect>()

                androidx.compose.animation.AnimatedVisibility(
                    modifier = Modifier.fillMaxSize(),
                    visible = !transitionState.isFloating,
                    enter = fadeIn(animationSpec = fastEffects),
                    exit = fadeOut(animationSpec = fastEffects),
                    label = "HeaderPlayButtonVisibility",
                ) {
                    val sharedModifier = transitionState.sharedTransitionScope?.let { scope ->
                        with(scope) {
                            Modifier.sharedBounds(
                                sharedContentState = rememberSharedContentState(key = ARTWORK_PLAY_BUTTON_SHARED_KEY),
                                animatedVisibilityScope = this@AnimatedVisibility,
                                enter = fadeIn(animationSpec = fastEffects),
                                exit = fadeOut(animationSpec = fastEffects),
                                boundsTransform = { _, _ -> boundsSpec },
                                resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                            )
                        }
                    } ?: Modifier

                    ToggleButton(
                        modifier = Modifier
                            .then(sharedModifier)
                            .fillMaxSize(),
                        checked = playState.isWatchedStyle,
                        enabled = playState.enabled,
                        onCheckedChange = { onPlay(media) },
                        colors = ToggleButtonDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            checkedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            checkedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shapes = ToggleButtonShapes(
                            shape = CircleShape,
                            pressedShape = MaterialTheme.shapes.large,
                            checkedShape = MaterialTheme.shapes.large,
                        ),
                        content = {

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(ButtonDefaults.iconSpacingFor(buttonHeight))
                            ) {
                                playState.icon?.let { icon ->
                                    Icon(
                                        modifier = Modifier.size(ButtonDefaults.iconSizeFor(buttonHeight)),
                                        painter = icon.painter(),
                                        contentDescription = null
                                    )
                                }
                                Text.Button.Default(
                                    text = text,
                                )
                            }

                        }
                    )
                }
            }

            ArtworkStatusButton(
                modifier = Modifier.expressiveSideBounce(
                    ref = status,
                    left = play
                ),
                watched = media.status == Status.WATCHED,
                onClick = { onChangeWatchStatus(media) }
            )

        }

    }

}

@Composable
fun MediaStatusProgression(
    modifier: Modifier,
    media: Media
) {

    AnimatedVisibility(
        modifier = modifier,
        visible = media.status == Status.IS_WATCHING,
        label = "MediaStatusProgression animation"
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Design.Space.medium),
            verticalAlignment = Alignment.CenterVertically
        ){

            ProgressStatusBar(
                modifier = Modifier.weight(1f),
                isVisible = true,
                progress = { media.progressPercent }
            )

            val remainingTime = (media.duration - media.currentTime).coerceAtLeast(0L).timeDescription(withoutSeconds = true)
            Text.Card.Label(
                text = stringResource(Res.string.remaining_time, remainingTime),
                color = MaterialTheme.colorScheme.onBackground
            )

        }

    }

}

@Composable
fun ArtworkStatusButton(
    modifier: Modifier = Modifier,
    watched: Boolean,
    onClick: () -> Unit
) {

    val transition = updateTransition(
        targetState = watched,
        label = "artwork_status_button"
    )

    val background by transition.animateColor(
        transitionSpec = { Motion.fastEffects() },
    ) { if (it) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondaryContainer }

    val iconTint by transition.animateColor(
        transitionSpec = { Motion.fastEffects() },
    ) { if (it) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSecondaryContainer }

    val corners by transition.animateInt(
        transitionSpec = { Motion.fastSpatial() },
    ) { if (it) 50 else 30 }


    Box(
        modifier = modifier
            .expressivePress()
            .size(50.dp)
            .clip(RoundedCornerShape(corners))
            .clickable { onClick() }
            .background(background),
        contentAlignment = Alignment.Center
    ) {

        Icon(
            painter = painterResource(if (watched) Res.drawable.ic_check else Res.drawable.ic_visibility),
            tint = iconTint,
            contentDescription = stringResource(if (watched) Res.string.mark_as_not_watched else Res.string.mark_as_watched)
        )

    }

}

@Preview
@Composable
fun ArtworkButtons_Preview() {
    MaterialTheme {
        ArtworkButtons(
            media = MediaMockups.episode1,
            onPlay = {},
            onChangeWatchStatus = {},
        )
    }
}

@Preview
@Composable
fun ArtworkButtonsWatching_Preview() {
    MaterialTheme {
        ArtworkButtons(
            media = MediaMockups.episode1.copy(
                currentTime = (MediaMockups.episode1.duration / 2f).toLong(),
                status = Status.IS_WATCHING
            ),
            onPlay = {},
            onChangeWatchStatus = {},
        )
    }
}

@Preview
@Composable
fun ArtworkButtonsWatched_Preview() {
    MaterialTheme {
        ArtworkButtons(
            media = MediaMockups.episode1.copy(status = Status.WATCHED),
            onPlay = {},
            onChangeWatchStatus = {},
        )
    }
}

@Preview
@Composable
fun ArtworkButtonsUnavailable_Preview() {
    MaterialTheme {
        ArtworkButtons(
            media = MediaMockups.episode1.copy(isAvailable = false),
            onPlay = {},
            onChangeWatchStatus = {},
        )
    }
}