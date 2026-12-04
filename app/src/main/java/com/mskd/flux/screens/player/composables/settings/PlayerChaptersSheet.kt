package com.mskd.flux.screens.player.composables.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import com.mskd.flux.features.player.domain.model.VideoChapter
import com.mskd.flux.features.player.presentation.PlayerIntent
import com.mskd.flux.features.player.presentation.SettingsSheet
import com.mskd.flux.mockups.PlayerMockups
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.global.BackGesture
import com.mskd.flux.ui.modal.dialog.FluxDialog
import com.mskd.flux.ui.text.Text
import com.mskd.flux.ui.theme.FluxTheme
import com.mskd.flux.utils.extensions.formatMinSec
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.chapter_number
import flux.shared.generated.resources.chapters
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
