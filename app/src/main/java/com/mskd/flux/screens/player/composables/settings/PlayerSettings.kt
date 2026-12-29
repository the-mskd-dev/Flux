package com.mskd.flux.screens.player.composables.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import com.mskd.flux.features.player.presentation.PlayerIntent
import com.mskd.flux.features.player.presentation.PlayerInterfaceState
import com.mskd.flux.features.player.presentation.PlayerOverlays
import com.mskd.flux.features.player.presentation.PlayerSession
import com.mskd.flux.features.player.presentation.SettingsSheet
import com.mskd.flux.features.player.ui.PlayerMediaInfoSheet
import com.mskd.flux.features.player.ui.PlayerSubtitleStyleSheet
import com.mskd.flux.screens.player.composables.collectSelectedAsState
import kotlinx.coroutines.flow.StateFlow

@Composable
fun PlayerSettings(
    session: PlayerSession<Any>,
    interfaceState: StateFlow<PlayerInterfaceState>,
    overlays: StateFlow<PlayerOverlays>,
    sendIntent: (PlayerIntent) -> Unit
) {

    val settingsSheet by interfaceState.collectSelectedAsState { it.settingsSheet }
    val currentChapter by overlays.collectSelectedAsState { it.currentChapter }

    key(settingsSheet) {

        when (val sheet = settingsSheet) {
            SettingsSheet.Settings -> {
                PlayerSettingsSheet(
                    selectedAudio = session.selectedAudio,
                    selectedSubtitles = session.selectedSubtitles,
                    chapters = session.chapters.takeIf { session.showChapters },
                    currentChapter = currentChapter,
                    playbackSpeed = session.playbackSpeed,
                    subtitleDelayMs = session.subtitleDelayMs,
                    subtitleStyle = session.subtitleStyle,
                    decoderMode = session.decoderMode,
                    sendIntent = sendIntent
                )
            }
            is SettingsSheet.Tracks -> {
                PlayerTracksSheet(
                    tracks = session.tracks,
                    selectedAudio = session.selectedAudio,
                    selectedSubtitles = session.selectedSubtitles,
                    type = sheet.type,
                    sendIntent = sendIntent
                )
            }
            SettingsSheet.Chapters -> {
                PlayerChaptersSheet(
                    chapters = session.chapters,
                    currentChapter = currentChapter,
                    sendIntent = sendIntent
                )
            }
            SettingsSheet.PlaybackSpeed -> {
                PlayerPlaybackSpeedSheet(
                    selectedSpeed = session.playbackSpeed,
                    sendIntent = sendIntent
                )
            }
            SettingsSheet.DecoderMode -> {
                PlayerDecoderModeSheet(
                    selectedMode = session.decoderMode,
                    decoderOrder = session.decoderOrder,
                    sendIntent = sendIntent
                )
            }
            SettingsSheet.SubtitleDelay -> {
                PlayerSubtitleDelaySheet(
                    delayMs = session.subtitleDelayMs,
                    sendIntent = sendIntent
                )
            }
            SettingsSheet.SubtitleStyle -> {
                PlayerSubtitleStyleSheet(
                    style = session.subtitleStyle,
                    onSizeChange = { sendIntent(PlayerIntent.SetSubtitleSize(it)) },
                    onBackgroundOpacityChange = { sendIntent(PlayerIntent.SetSubtitleBackgroundOpacity(it)) },
                    onReset = { sendIntent(PlayerIntent.ResetSubtitleStyle) },
                    onBack = { sendIntent(PlayerIntent.ShowSettings(sheet = SettingsSheet.Settings)) },
                    onDismiss = { sendIntent(PlayerIntent.ShowSettings(sheet = null)) },
                )
            }
            SettingsSheet.MediaInfo -> {
                PlayerMediaInfoSheet(
                    mediaInfo = session.mediaInfo,
                    onBack = { sendIntent(PlayerIntent.ShowSettings(sheet = SettingsSheet.Settings)) }
                )
            }
            null -> {}
        }

    }

}