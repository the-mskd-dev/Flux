package com.mskd.flux.features.setup.ui.composables

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColor
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.LocalUiShapes
import com.mskd.flux.ui.components.InfoTag
import com.mskd.flux.ui.components.InfoTagStyle
import com.mskd.flux.ui.components.containers.FluxBox
import com.mskd.flux.ui.motion.Motion
import com.mskd.flux.ui.selectionShadow
import com.mskd.flux.ui.text.Text
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.selected
import org.jetbrains.compose.resources.stringResource

@Composable
fun SetupItem(
    title: String,
    description: AnnotatedString,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    icon: @Composable (Color) -> Unit
) {

    val transition = updateTransition(
        targetState = selected,
        label = "setup_transition"
    )

    val backgroundColor by transition.animateColor(
        transitionSpec = { Motion.defaultEffects() },
    ) { if (it) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer }

    val contentColor by transition.animateColor(
        transitionSpec = { Motion.defaultEffects() },
    ) { if (it) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer }

    val iconBackground by transition.animateColor(
        transitionSpec = { Motion.defaultEffects() },
    ) { if (it) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer }

    val iconTint by transition.animateColor(
        transitionSpec = { Motion.defaultEffects() },
    ) { if (it) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer }

    FluxBox(
        modifier = Modifier.selectionShadow(
            isSelected = selected,
            spread = 0.dp
        ),
        background = backgroundColor,
        onClick = onClick,
        pressedScale = .95f
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Design.Space.medium)
        ) {

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(Design.shapes.squircle)
                    .background(iconBackground),
                contentAlignment = Alignment.Center
            ) {

                icon(iconTint)

            }

            Column {

                Text.Adaptive(
                    text = title,
                    style = Text.Style.contentBody().copy(fontWeight = FontWeight.SemiBold),
                    color = contentColor
                )

                Text.Annotated(
                    text = description,
                    style = Text.Style.contentBody(),
                    color = contentColor
                )

            }
        }
    }

}