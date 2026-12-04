package com.mskd.flux.screens.player.composables.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import com.mskd.flux.core.model.player.PlayerTrack
import com.mskd.flux.features.player.domain.model.VideoChapter
import com.mskd.flux.features.player.presentation.PlayerIntent
import com.mskd.flux.features.player.presentation.SettingsSheet
import com.mskd.flux.features.player.ui.PlayerSheetTopBar
import com.mskd.flux.mockups.PlayerMockups
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.components.containers.ExpressiveRow
import com.mskd.flux.ui.global.BackGesture
import com.mskd.flux.ui.modal.dialog.FluxDialog
import com.mskd.flux.ui.modal.edgeToEdgeDialogProperties
import com.mskd.flux.ui.text.Text
import com.mskd.flux.ui.theme.FluxTheme
import com.mskd.flux.utils.extensions.formatMinSec
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.audio_tracks
import flux.shared.generated.resources.chapter_number
import flux.shared.generated.resources.chapters
import flux.shared.generated.resources.subtitles
import org.jetbrains.compose.resources.stringResource

@Composable
fun PlayerChaptersSheet(
    chapters: List<VideoChapter>,
    currentChapter: VideoChapter?,
    sendIntent: (PlayerIntent) -> Unit
) {

    FluxDialog(
        title = stringResource(Res.string.chapters),
        onDismiss = { sendIntent(PlayerIntent.ShowSettings(sheet = null)) },
        cancel = null,
        validate = null,
        scrollable = false,
        onBack = { sendIntent(PlayerIntent.ShowSettings(sheet = SettingsSheet.Settings)) }
    ) {

        BackGesture {
            sendIntent(PlayerIntent.ShowSettings(sheet = SettingsSheet.Settings))
        }

        LazyColumn(modifier = Modifier.fillMaxWidth()) {

            items(chapters) { chapter ->

                ChapterItem(
                    chapter = chapter,
                    chapters = chapters,
                    selected = chapter == currentChapter,
                    sendIntent = sendIntent
                )

            }
        }

    }

}

/** Title of [chapter], or "Chapter N" (N being its 1-based position) when it has none. */
@Composable
fun chapterTitle(chapter: VideoChapter, chapters: List<VideoChapter>): String =
    chapter.title ?: stringResource(Res.string.chapter_number, chapters.indexOf(chapter) + 1)

@Composable
fun ChapterItem(
    chapter: VideoChapter,
    chapters: List<VideoChapter>,
    selected: Boolean,
    sendIntent: (PlayerIntent) -> Unit
) {

    val backgroundColor = if (selected) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = .3f) else Color.Transparent

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .fillMaxWidth()
            .background(backgroundColor)
            .clickable { sendIntent(PlayerIntent.SelectChapter(chapter = chapter)) }
            .padding(horizontal = Design.Space.medium, vertical = Design.Space.medium),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Design.Space.small)
    ) {

        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "current chapter"
            )
        }

        Text.List.Title(
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            text = chapterTitle(chapter = chapter, chapters = chapters),
        )

        Text.List.Body(text = chapter.start.formatMinSec(),)

    }

}

@FluxPreview
@Composable
fun PlayerChaptersSheet_Preview() {
    FluxTheme {
        PlayerChaptersSheet(
            chapters = PlayerMockups.chapters,
            currentChapter = PlayerMockups.chapters[1],
            sendIntent = {}
        )
    }
}
