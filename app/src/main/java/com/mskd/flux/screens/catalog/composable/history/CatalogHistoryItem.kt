package com.mskd.flux.screens.catalog.composable.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mskd.flux.core.model.artwork.Episode
import com.mskd.flux.features.catalog.presentation.CatalogIntent
import com.mskd.flux.features.history.data.mapper.toHistoryEntry
import com.mskd.flux.features.history.domain.model.HistoryEntry
import com.mskd.flux.mockups.MediaMockups
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.LocalUiShapes
import com.mskd.flux.ui.components.ProgressStatusBar
import com.mskd.flux.ui.fillMaxWidthWithLimit
import com.mskd.flux.ui.image.FluxImage
import com.mskd.flux.ui.text.Text
import com.mskd.flux.utils.extensions.timeDescription
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.remaining_time
import org.jetbrains.compose.resources.stringResource

@Composable
fun CatalogHistoryItem(
    modifier: Modifier = Modifier,
    entry: HistoryEntry,
    sendIntent: (CatalogIntent) -> Unit
) {

    var showMenu by remember { mutableStateOf(false) }
    val media = entry.media
    val shape = LocalUiShapes.current.corners

    Surface(
        modifier = modifier.fillMaxWidthWithLimit(fraction = .8f, max = 450.dp),
        shape = shape,
        onClick = { sendIntent(CatalogIntent.PlayMedia(media = media)) },
        shadowElevation = Design.Elevation.itemShadow,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {

        Box(
            modifier = Modifier
                .clip(shape)
                .fillMaxWidth()
                .aspectRatio(Design.Ratio.landscape),
            contentAlignment = Alignment.BottomCenter
        ) {

            FluxImage(
                modifier = Modifier.fillMaxSize(),
                media = media,
                contentDescription = media.title,
                videoFrame = true
            )

            IconButton(
                modifier = Modifier.align(Alignment.TopEnd),
                onClick = { showMenu = true },
                content = {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "menu button"
                    )

                    CatalogHistoryMenu(
                        isVisible = showMenu,
                        entry = entry,
                        onDismissRequest = { showMenu = false },
                        sendIntent = sendIntent
                    )

                }
            )

            val backgroundColor = Color.Black
            val scrimBrush = remember(backgroundColor) {
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to backgroundColor.copy(alpha = 0f),
                        0.10f to backgroundColor.copy(alpha = 0.03f),
                        0.20f to backgroundColor.copy(alpha = 0.12f),
                        0.32f to backgroundColor.copy(alpha = 0.32f),
                        0.45f to backgroundColor.copy(alpha = 0.58f),
                        0.60f to backgroundColor.copy(alpha = 0.80f),
                        0.76f to backgroundColor.copy(alpha = 0.93f),
                        0.90f to backgroundColor.copy(alpha = 0.98f),
                        1.00f to backgroundColor,
                    )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .background(brush = scrimBrush)
                    .padding(
                        start = Design.Space.small,
                        top = 40.dp,
                        end = Design.Space.small,
                        bottom = Design.Space.small,
                    ),
            ) {

                Text.Card.Title(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color.White,
                    text = entry.title,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.sp,
                    maxLines = 1
                )

                val remainingTime = (media.duration - media.currentTime).coerceAtLeast(0L).timeDescription(withoutSeconds = true)
                val description = buildString {

                    if (media is Episode) {
                        append("S${media.season}:E${media.number}")
                        append(" • ")
                    }

                    append(stringResource(Res.string.remaining_time, remainingTime))
                }

                Text.Card.Label(
                    text = description,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(Design.Space.extraSmall))

                ProgressStatusBar(
                    modifier = Modifier.fillMaxWidth(),
                    isVisible = true,
                    progress = { media.progressPercent },
                )

            }

        }

    }

}

@FluxPreview
@Composable
fun CatalogHistoryItem_Preview() {
    FluxThemePreview {
        CatalogHistory(
            entries = MediaMockups
                .allMedias
                .distinctBy { it.artworkId }
                .map { it.toHistoryEntry() }
        ) { }
    }
}