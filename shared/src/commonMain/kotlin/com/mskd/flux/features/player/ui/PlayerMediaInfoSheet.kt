package com.mskd.flux.features.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Divider
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mskd.flux.features.player.domain.model.MediaInfo
import com.mskd.flux.features.player.presentation.PlayerIntent
import com.mskd.flux.features.player.presentation.SettingsSheet
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.modal.dialog.FluxDialog
import com.mskd.flux.ui.modal.edgeToEdgeDialogProperties
import com.mskd.flux.ui.text.Text
import com.mskd.flux.ui.theme.FluxTheme
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.audio_codec
import flux.shared.generated.resources.bitrate
import flux.shared.generated.resources.channels
import flux.shared.generated.resources.container
import flux.shared.generated.resources.frame_rate
import flux.shared.generated.resources.media_info
import flux.shared.generated.resources.playback_speed
import flux.shared.generated.resources.resolution
import flux.shared.generated.resources.sampling_rate
import flux.shared.generated.resources.video_codec
import org.jetbrains.compose.resources.stringResource
import kotlin.math.pow
import kotlin.math.roundToLong

/** Read-only technical description of the Media. Back returns to the Settings sheet. */
@Composable
fun PlayerMediaInfoSheet(
    mediaInfo: MediaInfo?,
    onBack: () -> Unit,
) {

    FluxDialog(
        title = stringResource(Res.string.media_info),
        onDismiss = onBack,
        cancel = null,
        validate = null,
        onBack = onBack
    ) {

        MediaInfoRow(
            label = stringResource(Res.string.container),
            value = mediaInfo?.container
        )

        HorizontalDivider()

        MediaInfoRow(
            label = stringResource(Res.string.video_codec),
            value = mediaInfo?.videoCodec
        )

        HorizontalDivider()

        MediaInfoRow(
            label = stringResource(Res.string.resolution),
            value = if (mediaInfo?.width != null && mediaInfo.height != null) "${mediaInfo.width}x${mediaInfo.height}" else null
        )

        HorizontalDivider()
        MediaInfoRow(
            label = stringResource(Res.string.frame_rate),
            value = mediaInfo?.frameRate?.let { "${it.toDouble().trimmed(decimals = 3)} fps" }
        )

        HorizontalDivider()
        MediaInfoRow(
            label = stringResource(Res.string.bitrate),
            value = mediaInfo?.bitrate?.let {
                // Below 1 Mb/s, kb/s keeps the value from rounding down to 0
                if (it >= 1_000_000) "${(it / 1_000_000.0).trimmed(decimals = 1)} Mb/s"
                else "${(it / 1_000.0).trimmed(decimals = 1)} kb/s"
            }
        )

        HorizontalDivider()

        MediaInfoRow(
            label = stringResource(Res.string.audio_codec),
            value = mediaInfo?.audioCodec
        )

        HorizontalDivider()

        MediaInfoRow(
            label = stringResource(Res.string.channels),
            value = mediaInfo?.channels?.toString()
        )

        HorizontalDivider()

        MediaInfoRow(
            label = stringResource(Res.string.sampling_rate),
            value = mediaInfo?.sampleRate?.let { "${(it / 1_000.0).trimmed(decimals = 1)} kHz" }
        )

    }

}

/** Shown in place of a value that could not be read, so a missing value never looks like a bug. */
private const val PLACEHOLDER = "—"

@Composable
private fun MediaInfoRow(
    label: String,
    value: String?,
) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(all = Design.Space.medium),
        horizontalArrangement = Arrangement.spacedBy(Design.Space.small),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Text.List.Body(text = label)

        Text.List.Title(
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            text = value ?: PLACEHOLDER,
        )

    }

}

/** "23.976", "24", "4.5": trailing zeros removed. */
private fun Double.trimmed(decimals: Int): String {
    val factor = 10.0.pow(decimals)
    return ((this * factor).roundToLong() / factor).toString().removeSuffix(".0")
}

@FluxPreview
@Composable
fun PlayerMediaInfoSheet_Preview() {
    FluxTheme {
        PlayerMediaInfoSheet(
            mediaInfo = MediaInfo(
                container = "MKV",
                videoCodec = "H.264",
                width = 1920,
                height = 1080,
                frameRate = 23.976f,
                bitrate = 4_500_000,
                audioCodec = "E-AC-3",
                channels = 6,
                sampleRate = 48_000,
            ),
            onBack = {},
        )
    }
}

@FluxPreview
@Composable
fun PlayerMediaInfoSheet_UnknownValuesPreview() {
    FluxTheme {
        PlayerMediaInfoSheet(mediaInfo = MediaInfo(videoCodec = "H.264"), onBack = {})
    }
}
