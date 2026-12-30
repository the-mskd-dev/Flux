package com.mskd.flux.screens.player.composables.playerInterface

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mskd.flux.features.player.presentation.AmbientOverlay
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.motion.Motion
import com.mskd.flux.ui.motion.RollingNumber
import com.mskd.flux.ui.theme.FluxTheme
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.ic_brightness
import flux.shared.generated.resources.ic_volume
import org.jetbrains.compose.resources.painterResource

@Composable
fun PlayerAmbientOverlay(
    modifier: Modifier = Modifier,
    ambientOverlay: () -> AmbientOverlay?) {

    val overlay = ambientOverlay()

    var lastValue by remember { mutableIntStateOf(0) }
    var lastType by remember { mutableStateOf(AmbientOverlay.Type.VOLUME) }
    val overlayValue = overlay?.value
    val overlayType = overlay?.type
    LaunchedEffect(overlayValue, overlayType) {
        if (overlayValue != null) {
            lastValue = overlayValue
        }
        if (overlayType != null) {
            lastType = overlayType
        }
    }

    AnimatedVisibility(
        modifier = modifier,
        visible = overlay != null,
        enter = scaleIn(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        ),
        exit = scaleOut(),
        label = "Visibility ambient overlay"
    ) {

        Column(
            modifier = Modifier
                .semantics(mergeDescendants = true) {}
                .clip(shape = Design.shapes.corners)
                .background(color = Color.Black.copy(alpha = .5f))
                .padding(vertical = Design.Space.medium, horizontal = Design.Space.large),
            verticalArrangement = Arrangement.spacedBy(Design.Space.medium),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Crossfade(
                targetState = overlayType ?: lastType,
                label = "Crossfade ambient overlay"
            ) {
                when (it) {
                    AmbientOverlay.Type.BRIGHTNESS ->
                        Icon(
                            modifier = Modifier.size(size = 36.dp),
                            painter = painterResource(Res.drawable.ic_brightness),
                            tint = Color.White,
                            contentDescription = "icon brightness"
                        )
                    else ->
                        Icon(
                            modifier = Modifier.size(size = 36.dp),
                            painter = painterResource(Res.drawable.ic_volume),
                            tint = Color.White,
                            contentDescription = "icon volume"
                        )
                }
            }

            LinearProgressIndicator(
                modifier = Modifier.width(100.dp),
                progress = { (overlayValue ?: lastValue) / 100f },
                color = Color.White,
                trackColor = Color.Black,
                gapSize = 0.dp,
                drawStopIndicator = {}
            )

            val displayValue = overlayValue ?: lastValue
            val displayType = overlayType ?: lastType

            Crossfade(
                targetState = displayType,
                animationSpec = Motion.fastEffects(),
                label = "Crossfade ambient value"
            ) { targetType ->
                // Freeze the outgoing branch's value so a direct Brightness <-> Volume switch crossfades cleanly
                var branchValue by remember { mutableIntStateOf(displayValue) }
                if (targetType == displayType) {
                    branchValue = displayValue
                }

                RollingNumber(
                    value = branchValue,
                    suffix = "%",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

        }

    }



}

@FluxPreview
@Composable
fun PlayerAmbientOverlay_Preview() {
    FluxTheme {
        Surface(color = Color.Gray) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(Design.Space.medium)) {
                    PlayerAmbientOverlay(
                        ambientOverlay = { AmbientOverlay(value = 5, type = AmbientOverlay.Type.BRIGHTNESS) }
                    )
                    PlayerAmbientOverlay(
                        ambientOverlay = { AmbientOverlay(value = 42, type = AmbientOverlay.Type.BRIGHTNESS) }
                    )
                    PlayerAmbientOverlay(
                        ambientOverlay = { AmbientOverlay(value = 100, type = AmbientOverlay.Type.VOLUME) }
                    )
                }
            }
        }
    }
}