package com.mskd.flux.features.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.mskd.flux.features.player.domain.model.SubtitleCue
import com.mskd.flux.features.player.domain.model.SubtitleStyle
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.global.BackGesture
import com.mskd.flux.ui.modal.dialog.FluxDialog
import com.mskd.flux.ui.text.Text
import com.mskd.flux.ui.theme.FluxTheme
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.reset
import flux.shared.generated.resources.subtitle_appearance
import flux.shared.generated.resources.subtitle_appearance_text_only_note
import flux.shared.generated.resources.subtitle_background_opacity
import flux.shared.generated.resources.subtitle_preview_sample
import flux.shared.generated.resources.subtitle_size
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private val PreviewBackdropGradient = Brush.linearGradient(
    colors = listOf(
        Color(0xFF3A6073),
        Color(0xFF5D8AA8),
        Color(0xFF8FA998),
        Color(0xFFD4A373),
    )
)

/** Dialog sheet for customizing subtitle size and background opacity with a live 16:9 preview. */
@Composable
fun PlayerSubtitleStyleSheet(
    style: SubtitleStyle,
    onSizeChange: (Int) -> Unit,
    onBackgroundOpacityChange: (Int) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit,
    onDismiss: () -> Unit,
) {
    val previewText = stringResource(Res.string.subtitle_preview_sample)

    FluxDialog(
        title = stringResource(Res.string.subtitle_appearance),
        onDismiss = onDismiss,
        cancel = null,
        validate = null,
        onBack = onBack,
    ) {
        BackGesture { onBack() }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Design.Space.medium),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(Design.Ratio.landscape)
                    .clip(Design.shapes.corners)
                    .background(PreviewBackdropGradient)
                    .semantics(mergeDescendants = true) {
                        contentDescription = previewText
                    },
            ) {
                PlayerSubtitles(
                    cues = { listOf(SubtitleCue(text = previewText)) },
                    subtitleStyle = style,
                    minBaseFontSizeDp = 0f,
                )
            }

            SubtitleStyleSlider(
                label = stringResource(Res.string.subtitle_size),
                value = style.sizePercent,
                valueRange = SubtitleStyle.MIN_SIZE_PERCENT.toFloat()..SubtitleStyle.MAX_SIZE_PERCENT.toFloat(),
                steps = (SubtitleStyle.MAX_SIZE_PERCENT - SubtitleStyle.MIN_SIZE_PERCENT) / SubtitleStyle.SIZE_STEP_PERCENT - 1,
                onValueChange = { raw ->
                    val snapped = SubtitleStyle.clampSizePercent(raw.roundToInt())
                    if (snapped != style.sizePercent) {
                        onSizeChange(snapped)
                    }
                },
            )

            SubtitleStyleSlider(
                label = stringResource(Res.string.subtitle_background_opacity),
                value = style.backgroundOpacityPercent,
                valueRange = SubtitleStyle.MIN_BACKGROUND_OPACITY_PERCENT.toFloat()..SubtitleStyle.MAX_BACKGROUND_OPACITY_PERCENT.toFloat(),
                steps = (SubtitleStyle.MAX_BACKGROUND_OPACITY_PERCENT - SubtitleStyle.MIN_BACKGROUND_OPACITY_PERCENT) / SubtitleStyle.BACKGROUND_OPACITY_STEP_PERCENT - 1,
                onValueChange = { raw ->
                    val snapped = SubtitleStyle.clampBackgroundOpacityPercent(raw.roundToInt())
                    if (snapped != style.backgroundOpacityPercent) {
                        onBackgroundOpacityChange(snapped)
                    }
                },
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Design.Space.extraSmall),
                horizontalArrangement = Arrangement.spacedBy(Design.Space.small),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(16.dp),
                )
                Text.Card.Label(
                    text = stringResource(Res.string.subtitle_appearance_text_only_note),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            TextButton(
                onClick = onReset,
                enabled = !style.isDefault,
                modifier = Modifier.align(Alignment.End),
            ) {
                Text.Button.Default(
                    text = stringResource(Res.string.reset),
                    color = if (!style.isDefault) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        Design.Button.disabledContent()
                    },
                )
            }
        }
    }
}

@Composable
private fun SubtitleStyleSlider(
    label: String,
    value: Int,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit,
) {
    val formattedValue = "$value%"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Design.Space.extraSmall),
        verticalArrangement = Arrangement.spacedBy(Design.Space.extraSmall),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text.List.Title(text = label)
            Text.List.Body(text = formattedValue)
        }

        Slider(
            value = value.toFloat(),
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription = label
                    stateDescription = formattedValue
                },
        )
    }
}

@FluxPreview
@Composable
fun PlayerSubtitleStyleSheet_DefaultPreview() {
    FluxTheme {
        PlayerSubtitleStyleSheet(
            style = SubtitleStyle(),
            onSizeChange = {},
            onBackgroundOpacityChange = {},
            onReset = {},
            onBack = {},
            onDismiss = {},
        )
    }
}

@FluxPreview
@Composable
fun PlayerSubtitleStyleSheet_CustomPreview() {
    FluxTheme {
        PlayerSubtitleStyleSheet(
            style = SubtitleStyle(sizePercent = 150, backgroundOpacityPercent = 0),
            onSizeChange = {},
            onBackgroundOpacityChange = {},
            onReset = {},
            onBack = {},
            onDismiss = {},
        )
    }
}
