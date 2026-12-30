package com.mskd.flux.features.player.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.mskd.flux.features.player.domain.model.DecoderMode
import com.mskd.flux.features.player.presentation.descriptionResource
import com.mskd.flux.features.player.presentation.label
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.components.InfoTag
import com.mskd.flux.ui.components.InfoTagStyle
import com.mskd.flux.ui.motion.Motion
import com.mskd.flux.ui.text.Text
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.decoder_order_drag_handle
import flux.shared.generated.resources.decoder_order_in_use
import flux.shared.generated.resources.ic_drag_handle
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val DraggedCornerRadius = 28.dp

@Composable
fun DecoderItem(
    mode: DecoderMode,
    isInUse: Boolean,
    isDragged: Boolean,
    modifier: Modifier,
    handleModifier: Modifier,
) {

    val containerColor by animateColorAsState(
        targetValue = if (isDragged) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = Motion.defaultEffects(),
        label = "DecoderItemContainerColor"
    )

    val cornerRadius by animateDpAsState(
        targetValue = if (isDragged) DraggedCornerRadius else Design.shapes.listItem,
        animationSpec = Motion.fastSpatial(),
        label = "DecoderItemCornerRadius"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(cornerRadius))
            .background(containerColor)
            .padding(start = Design.Space.medium, top = Design.Space.extraSmall, bottom = Design.Space.extraSmall),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Design.Space.medium),
    ) {

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = Design.Space.small)
        ) {

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Design.Space.small),
            ) {

                Text.Adaptive(
                    text = mode.label,
                    style = Text.Style.listBody(),
                )

                if (isInUse) {
                    InfoTag(
                        text = stringResource(Res.string.decoder_order_in_use),
                        style = InfoTagStyle.Small,
                    )
                }

            }

            Text.Adaptive(
                text = stringResource(mode.descriptionResource),
                style = Text.Style.cardLabel(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

        }

        Box(
            modifier = handleModifier.size(48.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_drag_handle),
                contentDescription = stringResource(Res.string.decoder_order_drag_handle),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

    }

}
