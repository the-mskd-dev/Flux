package com.mskd.flux.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.components.buttons.ButtonEntry
import com.mskd.flux.ui.modal.dialog.FluxDialog
import com.mskd.flux.ui.text.Text
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.reset
import flux.shared.generated.resources.reset_progress
import flux.shared.generated.resources.reset_progress_confirmation
import flux.shared.generated.resources.watched
import org.jetbrains.compose.resources.stringResource

@Composable
fun ProgressStatusBar(
    modifier: Modifier = Modifier,
    isVisible: Boolean,
    strokeCap: StrokeCap = ProgressIndicatorDefaults.LinearStrokeCap,
    progress: () -> Float
) {
    AnimatedVisibility(
        modifier = modifier,
        visible = isVisible
    ) {

        LinearProgressIndicator(
            modifier = Modifier
                .height(8.dp)
                .fillMaxWidth(),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = .3f),
            progress = progress,
            gapSize = 0.dp,
            strokeCap = strokeCap,
            drawStopIndicator = {}
        )

    }
}


@Composable
fun ProgressStatusChip(
    modifier: Modifier = Modifier,
    isWatched: Boolean
) {

    AnimatedVisibility(
        modifier = modifier,
        visible = isWatched
    ) {
        Box(
            modifier = Modifier
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.tertiary)
                .height(32.dp)
                .widthIn(min = 40.dp)
                .padding(horizontal = Design.Space.small),
            contentAlignment = Alignment.Center
        ) {
            Text.Button.Chip(
                color = MaterialTheme.colorScheme.onTertiary,
                text = stringResource(Res.string.watched)
            )
        }
    }

}

@Composable
fun ResetProgressDialog(
    onValidate: () -> Unit,
    onDismiss: () -> Unit
) {

    FluxDialog(
        title = stringResource(Res.string.reset_progress),
        onDismiss = onDismiss,
        validate = ButtonEntry(
            text = stringResource(Res.string.reset),
            action = onValidate
        ),
        content = {
            Text.Content.Body(
                text = stringResource(Res.string.reset_progress_confirmation)
            )
        }
    )

}