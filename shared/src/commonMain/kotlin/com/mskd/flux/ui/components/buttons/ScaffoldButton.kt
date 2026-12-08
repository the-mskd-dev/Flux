package com.mskd.flux.ui.components.buttons

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

@Composable
fun ScaffoldButton(
    onClick: () -> Unit,
    imageVector: ImageVector,
    contentDescription: String
) {

    val containerColor = IconButtonDefaults.iconButtonColors().containerColor.copy(alpha = .1f)
    val contentColor = IconButtonDefaults.iconButtonColors().contentColor

    Box(
        modifier = Modifier
            .clip(CircleShape)
            .size(44.dp)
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