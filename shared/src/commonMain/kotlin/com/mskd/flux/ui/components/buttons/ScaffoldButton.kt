package com.mskd.flux.ui.components.buttons

import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector

@Composable
fun ScaffoldButton(
    onClick: () -> Unit,
    imageVector: ImageVector,
    contentDescription: String
) {

    SmallButton(
        onClick = onClick,
        imageVector = imageVector,
        containerColor = IconButtonDefaults.iconButtonColors().containerColor.copy(alpha = .1f),
        contentColor = IconButtonDefaults.iconButtonColors().contentColor,
        contentDescription = contentDescription
    )

}