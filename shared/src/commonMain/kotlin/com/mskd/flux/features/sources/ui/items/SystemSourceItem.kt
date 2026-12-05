package com.mskd.flux.features.sources.ui.items

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.text.Text

@Composable
fun SystemSourceItem(
    painter: Painter,
    name: String
) {

    val backgroundColor = MaterialTheme.colorScheme.secondaryContainer
    val contentColor = MaterialTheme.colorScheme.onSecondaryContainer

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .fillMaxWidth()
            .background(backgroundColor)
            .padding(Design.Space.medium),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Design.Space.medium)
    ) {

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .size(32.dp)
                .background(MaterialTheme.colorScheme.tertiary),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painter,
                tint = MaterialTheme.colorScheme.onTertiary,
                contentDescription = name
            )
        }

        Text.List.Title(
            text = name,
            overflow = TextOverflow.Ellipsis,
            color = contentColor,
            maxLines = 1,
        )

    }

}