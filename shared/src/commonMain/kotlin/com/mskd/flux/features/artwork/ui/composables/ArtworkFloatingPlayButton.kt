package com.mskd.flux.features.artwork.ui.composables

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mskd.flux.core.model.artwork.Media
import com.mskd.flux.core.model.artwork.Status
import com.mskd.flux.features.artwork.ui.ARTWORK_PLAY_BUTTON_SHARED_KEY
import com.mskd.flux.features.artwork.ui.ArtworkFloatingPlayButtonTags
import com.mskd.flux.mockups.MediaMockups
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.motion.Motion
import com.mskd.flux.ui.motion.expressiveContentSize
import com.mskd.flux.ui.motion.expressivePress
import com.mskd.flux.ui.text.Text
import com.mskd.flux.ui.theme.FluxTheme

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun ArtworkFloatingPlayButton(
    visible: Boolean,
    media: Media,
    onPlay: (Media) -> Unit,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
) {
    val playState = media.toArtworkPlayButtonState()
    val buttonHeight = ButtonDefaults.MediumContainerHeight

    val containerColor = when {
        !playState.enabled -> MaterialTheme.colorScheme.surfaceContainerHighest
        playState.isWatchedStyle -> MaterialTheme.colorScheme.surfaceVariant
        else -> MaterialTheme.colorScheme.primary
    }

    val contentColor = when {
        !playState.enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        playState.isWatchedStyle -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onPrimary
    }

    val animatedContainerColor by animateColorAsState(
        targetValue = containerColor,
        animationSpec = Motion.defaultEffects(),
        label = "FloatingPlayButtonContainerColor",
    )

    val animatedContentColor by animateColorAsState(
        targetValue = contentColor,
        animationSpec = Motion.defaultEffects(),
        label = "FloatingPlayButtonContentColor",
    )

    val fastEffectsSpec = Motion.fastEffects<Float>()
    val fastSpatialSpec = Motion.fastSpatial<Float>()
    val boundsSpec = Motion.defaultSpatial<Rect>()

    val animatedCornerRadius by animateDpAsState(
        targetValue = if (playState.isWatchedStyle) 16.dp else buttonHeight / 2,
        animationSpec = Motion.fastSpatial(),
        label = "FloatingPlayButtonCorner",
    )

    AnimatedVisibility(
        modifier = modifier,
        visible = visible,
        enter = if (sharedTransitionScope != null) fadeIn(animationSpec = fastEffectsSpec) else Motion.floatingButtonEnter(),
        exit = if (sharedTransitionScope != null) fadeOut(animationSpec = fastEffectsSpec) else Motion.floatingButtonExit(),
        label = "ArtworkFloatingPlayButtonVisibility",
    ) {
        val sharedModifier = sharedTransitionScope?.let { scope ->
            with(scope) {
                Modifier.sharedBounds(
                    sharedContentState = rememberSharedContentState(key = ARTWORK_PLAY_BUTTON_SHARED_KEY),
                    animatedVisibilityScope = this@AnimatedVisibility,
                    enter = fadeIn(animationSpec = fastEffectsSpec),
                    exit = fadeOut(animationSpec = fastEffectsSpec),
                    boundsTransform = { _, _ -> boundsSpec },
                    resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                )
            }
        } ?: Modifier

        Surface(
            onClick = { onPlay(media) },
            enabled = playState.enabled,
            modifier = Modifier
                .then(sharedModifier)
                .testTag(ArtworkFloatingPlayButtonTags.FLOATING_PLAY_BUTTON)
                .expressivePress(enabled = playState.enabled)
                .height(buttonHeight),
            shape = RoundedCornerShape(animatedCornerRadius.coerceAtLeast(0.dp)),
            color = animatedContainerColor,
            contentColor = animatedContentColor,
            shadowElevation = if (playState.enabled) 6.dp else 4.dp,
        ) {
            Box(
                modifier = Modifier
                    .widthIn(min = 148.dp)
                    .padding(horizontal = 28.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier.expressiveContentSize(clip = false),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AnimatedVisibility(
                        visible = playState.icon != null,
                        enter = Motion.buttonContentEnter() + expandHorizontally(animationSpec = Motion.fastSpatial()),
                        exit = fadeOut(animationSpec = Motion.fastEffects()) + shrinkHorizontally(animationSpec = Motion.fastSpatial()),
                        label = "FloatingPlayButtonIconVisibility",
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AnimatedContent(
                                targetState = playState.icon,
                                transitionSpec = {
                                    (fadeIn(fastEffectsSpec) + scaleIn(initialScale = 0.8f, animationSpec = fastSpatialSpec))
                                        .togetherWith(fadeOut(fastEffectsSpec) + scaleOut(targetScale = 0.8f, animationSpec = fastEffectsSpec))
                                },
                                label = "FloatingPlayButtonIcon",
                            ) { icon ->
                                icon?.let {
                                    Icon(
                                        modifier = Modifier.size(ButtonDefaults.iconSizeFor(buttonHeight)),
                                        painter = it.painter(),
                                        contentDescription = null,
                                    )
                                }
                            }
                            Spacer(Modifier.width(ButtonDefaults.iconSpacingFor(buttonHeight)))
                        }
                    }

                    AnimatedContent(
                        targetState = playState.action.label(),
                        transitionSpec = {
                            fadeIn(fastEffectsSpec).togetherWith(fadeOut(fastEffectsSpec))
                        },
                        label = "FloatingPlayButtonLabel",
                    ) { label ->
                        Text.Button.Default(text = label)
                    }
                }
            }
        }
    }
}

@Preview
@Composable
fun ArtworkFloatingPlayButton_Preview() {
    FluxThemePreview {
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(Design.Space.medium),
            verticalArrangement = Arrangement.spacedBy(Design.Space.medium),
            horizontalAlignment = Alignment.End,
        ) {
            ArtworkFloatingPlayButton(
                visible = true,
                media = MediaMockups.episode1.copy(status = Status.TO_WATCH),
                onPlay = {},
            )
            ArtworkFloatingPlayButton(
                visible = true,
                media = MediaMockups.episode1.copy(status = Status.IS_WATCHING),
                onPlay = {},
            )
            ArtworkFloatingPlayButton(
                visible = true,
                media = MediaMockups.episode1.copy(status = Status.WATCHED),
                onPlay = {},
            )
            ArtworkFloatingPlayButton(
                visible = true,
                media = MediaMockups.episode1.copy(isAvailable = false),
                onPlay = {},
            )
        }
    }
}

@Preview
@Composable
fun ArtworkFloatingPlayButton_ReducedMotion_Preview() {
    FluxTheme(motionScheme = Motion.Standard) {
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(Design.Space.medium),
            verticalArrangement = Arrangement.spacedBy(Design.Space.medium),
            horizontalAlignment = Alignment.End,
        ) {
            ArtworkFloatingPlayButton(
                visible = true,
                media = MediaMockups.episode1.copy(status = Status.TO_WATCH),
                onPlay = {},
            )
            ArtworkFloatingPlayButton(
                visible = true,
                media = MediaMockups.episode1.copy(status = Status.WATCHED),
                onPlay = {},
            )
        }
    }
}
