package com.mskd.flux.features.setup.ui.composables

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.components.containers.FluxBox
import com.mskd.flux.ui.text.Text

@Composable
fun SetupItem(
    title: String,
    description: AnnotatedString,
    icon: @Composable (Color) -> Unit
) {

    val backgroundColor = MaterialTheme.colorScheme.surfaceContainer
    val contentColor = MaterialTheme.colorScheme.onSurface
    val iconBackground = MaterialTheme.colorScheme.primaryContainer
    val iconTint = MaterialTheme.colorScheme.onPrimaryContainer

    FluxBox(
        background = backgroundColor,
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Design.Space.medium)
        ) {

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(Design.shapes.squircle)
                    .background(iconBackground),
                contentAlignment = Alignment.Center
            ) {

                icon(iconTint)

            }

            Column {

                Text.Adaptive(
                    text = title,
                    style = Text.Style.contentBody().copy(fontWeight = FontWeight.SemiBold),
                    color = contentColor
                )

                Text.Annotated(
                    text = description,
                    style = Text.Style.contentBody(),
                    color = contentColor
                )

            }
        }
    }

}
