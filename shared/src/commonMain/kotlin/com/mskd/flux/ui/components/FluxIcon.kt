package com.mskd.flux.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.tooling.preview.Preview
import com.mskd.flux.ui.Design
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.ic_folder
import org.jetbrains.compose.resources.painterResource

@Composable
fun FluxIcon(
    painter: Painter,
    background: Color = MaterialTheme.colorScheme.tertiary,
    tint: Color = MaterialTheme.colorScheme.onTertiary,
    contentDescription: String? = null
) {

    Box(
        modifier = Modifier
            .clip(CircleShape)
            .size(Design.Dimension.iconSize)
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painter,
            tint = tint,
            contentDescription = contentDescription
        )
    }

}

@Preview
@Composable
fun FluxIcon_Preview() {
    MaterialTheme {
        Box(modifier = Modifier.padding(Design.Space.medium)) {
            FluxIcon(
                painter = painterResource(Res.drawable.ic_folder),
                background = MaterialTheme.colorScheme.tertiary,
                tint = MaterialTheme.colorScheme.onTertiary,
                contentDescription = null
            )
        }
    }
}