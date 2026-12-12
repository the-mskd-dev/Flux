package com.mskd.flux.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.text.Text
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.ic_location
import org.jetbrains.compose.resources.painterResource


sealed class InfoTagStyle(val textStyle: @Composable () -> TextStyle, val paddingValues: PaddingValues) {
    object Small : InfoTagStyle(textStyle = { Text.Style.labelSmall() }, paddingValues = PaddingValues(vertical = Design.Space.extraSmall, horizontal = Design.Space.small))
    object Medium : InfoTagStyle(textStyle = { Text.Style.labelMedium() }, paddingValues = PaddingValues(vertical = Design.Space.small, horizontal = Design.Space.medium))
}

@Composable
fun InfoTag(
    modifier: Modifier = Modifier,
    text: String,
    painter: Painter? = null,
    style: InfoTagStyle = InfoTagStyle.Medium,
    backgroundColor: Color = MaterialTheme.colorScheme.tertiary,
    contentColor: Color = MaterialTheme.colorScheme.onTertiary,
) {

    val textStyle = style.textStyle()

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(backgroundColor)
            .padding(style.paddingValues),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Design.Space.extraSmall),
    ) {

        painter?.let {

            val density = LocalDensity.current
            val size = with(density) { textStyle.fontSize.toDp() }

            Icon(
                modifier = Modifier.size(size),
                painter = painter,
                tint = contentColor,
                contentDescription = text
            )
        }

        Text.Adaptive(
            text = text,
            color = contentColor,
            style = textStyle
        )
    }

}

@Preview
@Composable
fun InfoTag_Preview() {
    MaterialTheme {
        Box(modifier = Modifier.width(400.dp)) {
            FlowRow(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(Design.Space.extraSmall),
                horizontalArrangement = Arrangement.spacedBy(Design.Space.extraSmall),
            ) {
                listOf(
                    "Action & Adventure",
                    "Animation",
                    "Drama",
                    "Sci-Fi & Fantasy"
                ).forEach { InfoTag(text = it) }
                InfoTag(
                    text = "Place",
                    painter = painterResource(Res.drawable.ic_location)
                )
            }
        }
    }
}