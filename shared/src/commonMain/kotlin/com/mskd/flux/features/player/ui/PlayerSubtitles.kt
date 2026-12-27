package com.mskd.flux.features.player.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.mskd.flux.features.player.domain.model.CueAnchor
import com.mskd.flux.features.player.domain.model.SubtitleCue
import com.mskd.flux.features.player.domain.model.SubtitleStyle
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.text.Text
import kotlin.math.roundToInt

/** Vertical position of an explicitly positioned cue when only horizontal placement is provided. */
private const val DEFAULT_LINE = 0.95f

/** Test tags of the rendered cues, one per layer. */
object PlayerSubtitlesTags {
    const val BITMAP_CUE = "subtitles_bitmap_cue"
    const val POSITIONED_TEXT_CUE = "subtitles_positioned_text_cue"
    const val BOTTOM_TEXT_CUE = "subtitles_bottom_text_cue"
}

private data class SubtitleLayers(
    val bitmaps: List<SubtitleCue>,
    val positionedText: List<SubtitleCue>,
    val bottomText: List<SubtitleCue>,
)

/**
 * Subtitles over the video frame: the caller sizes this box to the fitted (unscaled) picture rectangle.
 *
 * Renders three layers: rasterized bitmap cues at authored normalized bounds, explicitly positioned
 * text cues at authored coordinates, and a centred bottom column stacking all unpositioned plain
 * and inline-styled text cues so simultaneous lines never overlap.
 *
 * Only the bitmap layer follows [bitmapScaleX] and [bitmapScaleY] around the centre of the
 * picture, so authored signs stay locked to it in both Crop and Stretch modes; text stays unscaled
 * so it is never distorted or cropped off-screen.
 */
@Composable
fun PlayerSubtitles(
    cues: () -> List<SubtitleCue>,
    modifier: Modifier = Modifier,
    subtitleStyle: SubtitleStyle = SubtitleStyle(),
    minBaseFontSizeDp: Float = SubtitleStyle.DEFAULT_MIN_BASE_FONT_SIZE_DP,
    bitmapScaleX: () -> Float = { 1f },
    bitmapScaleY: () -> Float = { 1f },
) {
    Box(modifier = modifier.fillMaxSize()) {
        PlayerBitmapSubtitles(
            cues = cues,
            scaleX = bitmapScaleX,
            scaleY = bitmapScaleY,
        )

        PlayerTextSubtitles(
            cues = cues,
            subtitleStyle = subtitleStyle,
            minBaseFontSizeDp = minBaseFontSizeDp,
        )
    }
}

/**
 * Rasterized bitmap subtitle layer scaled by [scaleX] and [scaleY] around the centre of the box.
 */
@Composable
fun PlayerBitmapSubtitles(
    cues: () -> List<SubtitleCue>,
    modifier: Modifier = Modifier,
    scaleX: () -> Float = { 1f },
    scaleY: () -> Float = { 1f },
) {
    val current = cues()
    val bitmaps = remember(current) { current.filter { it.bitmap?.hasValidDimensions == true } }

    if (bitmaps.isNotEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                // Read in the layer block: a format animation redraws without recomposing
                .graphicsLayer {
                    this.scaleX = scaleX()
                    this.scaleY = scaleY()
                }
        ) {
            bitmaps.forEach { BitmapCue(cue = it) }
        }
    }
}

/**
 * Unscaled text subtitle layer (positioned and bottom-stacked cues) fitted to its container bounds.
 */
@Composable
fun PlayerTextSubtitles(
    cues: () -> List<SubtitleCue>,
    modifier: Modifier = Modifier,
    subtitleStyle: SubtitleStyle = SubtitleStyle(),
    minBaseFontSizeDp: Float = SubtitleStyle.DEFAULT_MIN_BASE_FONT_SIZE_DP,
) {
    val current = cues()
    val layers = remember(current) { current.partitionTextLayers() }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val fontSizeDp = SubtitleStyle.resolveFontSizeDp(
            frameHeightDp = maxHeight.value,
            sizePercent = subtitleStyle.sizePercent,
            minBaseFontSizeDp = minBaseFontSizeDp,
        )
        val fontSize = with(LocalDensity.current) { fontSizeDp.dp.toSp() }
        val edgePadding = (maxHeight * 0.06f).coerceIn(Design.Space.small, Design.Space.large)

        if (layers.positionedText.isNotEmpty()) {
            Box(modifier = Modifier.fillMaxSize()) {
                layers.positionedText.forEach {
                    PositionedTextCue(
                        cue = it,
                        subtitleStyle = subtitleStyle,
                        fontSize = fontSize,
                    )
                }
            }
        }

        if (layers.bottomText.isNotEmpty()) {
            Box(
                contentAlignment = Alignment.BottomCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = edgePadding)
                    .padding(bottom = edgePadding),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Design.Space.extraSmall),
                ) {
                    layers.bottomText.forEach { cue ->
                        CuePill(
                            cue = cue,
                            subtitleStyle = subtitleStyle,
                            fontSize = fontSize,
                            modifier = Modifier.testTag(PlayerSubtitlesTags.BOTTOM_TEXT_CUE),
                        )
                    }
                }
            }
        }
    }
}

private fun List<SubtitleCue>.partitionTextLayers(): SubtitleLayers {
    val positionedText = mutableListOf<SubtitleCue>()
    val bottomText = mutableListOf<SubtitleCue>()

    for (cue in this) {
        when {
            cue.bitmap != null -> Unit
            cue.text.isNullOrBlank() -> Unit
            cue.isPositioned -> positionedText += cue
            else -> bottomText += cue
        }
    }

    return SubtitleLayers(
        bitmaps = emptyList(),
        positionedText = positionedText,
        bottomText = bottomText,
    )
}

@Composable
private fun BitmapCue(cue: SubtitleCue) {
    val bitmap = cue.bitmap ?: return
    if (!bitmap.hasValidDimensions) return
    val image = remember(bitmap.image) { bitmap.image.toImageBitmap() }

    PositionedCueLayout(
        cue = cue,
        measureChild = { measurable, constraints ->
            measurable.measure(
                Constraints.fixed(
                    (bitmap.widthFraction * constraints.maxWidth).roundToInt(),
                    (bitmap.heightFraction * constraints.maxHeight).roundToInt(),
                )
            )
        },
    ) {
        Image(
            modifier = Modifier.testTag(PlayerSubtitlesTags.BITMAP_CUE),
            bitmap = image,
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
        )
    }
}

@Composable
private fun PositionedTextCue(
    cue: SubtitleCue,
    subtitleStyle: SubtitleStyle,
    fontSize: TextUnit,
) {
    PositionedCueLayout(
        cue = cue,
        measureChild = { measurable, constraints ->
            measurable.measure(
                Constraints(maxWidth = constraints.maxWidth, maxHeight = constraints.maxHeight)
            )
        },
    ) {
        CuePill(
            cue = cue,
            subtitleStyle = subtitleStyle,
            fontSize = fontSize,
            modifier = Modifier.testTag(PlayerSubtitlesTags.POSITIONED_TEXT_CUE),
        )
    }
}

/** Places one cue inside the frame: [SubtitleCue.position] and [SubtitleCue.line] are fractions, anchored by their edge. */
@Composable
private fun PositionedCueLayout(
    cue: SubtitleCue,
    measureChild: MeasureScope.(Measurable, Constraints) -> Placeable,
    content: @Composable () -> Unit,
) {
    Layout(content = content) { measurables, constraints ->
        val frameWidth = constraints.maxWidth
        val frameHeight = constraints.maxHeight
        val child = measurables.firstOrNull() ?: return@Layout layout(frameWidth, frameHeight) {}

        val placeable = measureChild(child, constraints)
        val x = (cue.position ?: 0.5f) * frameWidth - cue.positionAnchor.anchorShare() * placeable.width
        val y = (cue.line ?: DEFAULT_LINE) * frameHeight - cue.lineAnchor.anchorShare() * placeable.height

        layout(frameWidth, frameHeight) {
            placeable.place(x.roundToInt(), y.roundToInt())
        }
    }
}

@Composable
private fun CuePill(
    cue: SubtitleCue,
    subtitleStyle: SubtitleStyle,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
) {
    val annotatedText = remember(cue.text, cue.spans) { cue.toAnnotatedString() }
    val base = Text.Style.contentBody()
    val shadow = if (subtitleStyle.shadowAlpha > 0f) {
        Shadow(
            color = Color.Black.copy(alpha = subtitleStyle.shadowAlpha),
            offset = Offset(1f, 2f),
            blurRadius = 4f,
        )
    } else {
        null
    }

    Text.Annotated(
        modifier = modifier
            .clip(shape = MaterialTheme.shapes.extraSmall)
            .background(color = Color.Black.copy(alpha = subtitleStyle.backgroundAlpha))
            .padding(horizontal = Design.Space.small, vertical = Design.Space.extraSmall),
        text = annotatedText,
        color = Color.White,
        textAlign = TextAlign.Center,
        style = base.copy(
            fontSize = fontSize,
            lineHeight = fontSize * 1.2f,
            shadow = shadow,
        ),
    )
}

private fun SubtitleCue.toAnnotatedString(): AnnotatedString {
    val raw = text.orEmpty()
    if (spans.isEmpty() || raw.isEmpty()) return AnnotatedString(raw)

    return buildAnnotatedString {
        append(raw)
        spans.forEach { span ->
            val normalized = span.normalizedFor(raw.length) ?: return@forEach
            addStyle(
                style = SpanStyle(
                    color = normalized.color?.let(::Color) ?: Color.Unspecified,
                    fontWeight = if (normalized.bold) FontWeight.Bold else null,
                    fontStyle = if (normalized.italic) FontStyle.Italic else null,
                    textDecoration = if (normalized.underline) TextDecoration.Underline else null,
                ),
                start = normalized.start,
                end = normalized.end,
            )
        }
    }
}

/** Share of the child that sits before the given position: START 0, CENTER half, END the whole child. */
private fun CueAnchor.anchorShare(): Float = when (this) {
    CueAnchor.START -> 0f
    CueAnchor.CENTER -> 0.5f
    CueAnchor.END -> 1f
}
