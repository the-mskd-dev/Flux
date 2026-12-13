package com.mskd.flux.ui.components.buttons

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.motion.expressivePress

@Composable
fun ScaffoldButton(
    onClick: () -> Unit,
    imageVector: ImageVector,
    contentDescription: String
) {

    val containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = .3f)
    val contentColor = MaterialTheme.colorScheme.onSurface

    Box(
        modifier = Modifier
            .expressivePress()
            .clip(CircleShape)
            .size(50.dp)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(containerColor)
        )

        Icon(
            imageVector = imageVector,
            tint = contentColor,
            contentDescription = contentDescription
        )

    }

}

@Preview
@Composable
fun ScaffoldButton_Preview() {
    FluxThemePreview {
        Box(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(all = Design.Space.large)
        ) {
            ScaffoldButton(
                onClick = {},
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "back button"
            )
        }
    }
}