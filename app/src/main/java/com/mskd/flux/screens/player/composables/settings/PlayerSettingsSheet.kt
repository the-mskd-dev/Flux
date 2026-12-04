package com.mskd.flux.screens.player.composables.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.mskd.flux.core.model.player.PlayerTrack
import com.mskd.flux.features.player.domain.model.VideoChapter
import com.mskd.flux.features.player.presentation.PlayerIntent
import com.mskd.flux.features.player.presentation.SettingsSheet
import com.mskd.flux.mockups.PlayerMockups
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.modal.dialog.FluxDialog
import com.mskd.flux.ui.modal.edgeToEdgeDialogProperties
import com.mskd.flux.ui.text.Text
import com.mskd.flux.ui.theme.FluxTheme
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.by_default
import flux.shared.generated.resources.chapters
import flux.shared.generated.resources.media_info
import flux.shared.generated.resources.playback_speed
import flux.shared.generated.resources.subtitle_delay
import flux.shared.generated.resources.subtitles_disabled
import org.jetbrains.compose.resources.stringResource

@Composable
fun PlayerSettingsSheet(
    selectedAudio: PlayerTrack?,
    selectedSubtitles: PlayerTrack?,
    chapters: List<VideoChapter>?,
    currentChapter: VideoChapter?,
    playbackSpeed: Float,
    subtitleDelayMs: Long,
    sendIntent: (PlayerIntent) -> Unit
) {

    FluxDialog(
        onDismiss = { sendIntent(PlayerIntent.ShowSettings(sheet = null)) },
        cancel = null,
        validate = null,
    ) {

        Column(
            modifier = Modifier.fillMaxWidth()
        ) {

            PlayerSettingsItem(
                label = "Audio",
                value = selectedAudio?.label.orEmpty().ifBlank { stringResource(Res.string.by_default) },
                onClick = {
                    val intent = SettingsSheet.Tracks(type = PlayerTrack.Type.AUDIO)
                    sendIntent(PlayerIntent.ShowSettings(sheet = intent))
                }
            )

            HorizontalDivider(modifier = Modifier.padding(horizontal = Design.Space.medium))

            PlayerSettingsItem(
                label = "Subtitles",
                value = selectedSubtitles?.label.orEmpty().ifBlank {
                    stringResource(if (selectedSubtitles == PlayerTrack.NO_SUBTITLES) Res.string.subtitles_disabled else Res.string.by_default)
                },
                onClick = {
                    val intent = SettingsSheet.Tracks(type = PlayerTrack.Type.SUBTITLES)
                    sendIntent(PlayerIntent.ShowSettings(sheet = intent)) }
            )

            HorizontalDivider(modifier = Modifier.padding(horizontal = Design.Space.medium))

            PlayerSettingsItem(
                label = stringResource(Res.string.playback_speed),
                value = playbackSpeed.formatSpeed(),
                overrided = playbackSpeed != 1f,
                onClick = { sendIntent(PlayerIntent.ShowSettings(sheet = SettingsSheet.PlaybackSpeed)) }
            )

            HorizontalDivider(modifier = Modifier.padding(horizontal = Design.Space.medium))

            PlayerSettingsItem(
                label = stringResource(Res.string.subtitle_delay),
                value = subtitleDelayMs.formatDelay(),
                overrided = subtitleDelayMs != 0L,
                onClick = { sendIntent(PlayerIntent.ShowSettings(sheet = SettingsSheet.SubtitleDelay)) }
            )

            HorizontalDivider(modifier = Modifier.padding(horizontal = Design.Space.medium))

            PlayerSettingsItem(
                label = stringResource(Res.string.media_info),
                value = "",
                onClick = { sendIntent(PlayerIntent.ShowSettings(sheet = SettingsSheet.MediaInfo)) }
            )

            // Only offered when the Media has at least 2 Chapters
            if (chapters != null) {

                HorizontalDivider(modifier = Modifier.padding(horizontal = Design.Space.medium))

                PlayerSettingsItem(
                    label = stringResource(Res.string.chapters),
                    value = currentChapter?.let { chapterTitle(chapter = it, chapters = chapters) }.orEmpty(),
                    onClick = { sendIntent(PlayerIntent.ShowSettings(sheet = SettingsSheet.Chapters)) }
                )

            }

        }

    }

}

@Composable
fun PlayerSettingsItem(
    label: String,
    value: String,
    overrided: Boolean = false,
    onClick: () -> Unit
) {

    val backgroundColor = when {
        value.isEmpty() -> Color.Transparent
        overrided -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.secondaryContainer
    }

    val textColor = when {
        value.isEmpty() -> Color.Unspecified
        overrided -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onSecondaryContainer
    }

    Row(
        modifier = Modifier
            .clickable { onClick() }
            .fillMaxWidth()
            .padding(all = Design.Space.medium),
        horizontalArrangement = Arrangement.spacedBy(Design.Space.small),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Text.List.Title(
            modifier = Modifier.weight(1f),
            text = label,
        )

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(backgroundColor)
                .padding(horizontal = Design.Space.small, vertical = Design.Space.extraSmall)
            ,
            contentAlignment = Alignment.Center
        ) {

            Text.List.Body(
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                text = value,
                color = textColor,
                allowEmpty = true
            )

        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = "settings for $label",
        )

    }

}

@FluxPreview
@Composable
fun PlayerSettingsSheet_Preview() {
    FluxTheme {
        PlayerSettingsSheet(
            selectedAudio = PlayerMockups.Audio.japanese,
            selectedSubtitles = PlayerMockups.Subtitles.french,
            chapters = PlayerMockups.chapters,
            currentChapter = PlayerMockups.chapters[1],
            playbackSpeed = 2f,
            subtitleDelayMs = 200L,
            sendIntent = {}
        )
    }
}