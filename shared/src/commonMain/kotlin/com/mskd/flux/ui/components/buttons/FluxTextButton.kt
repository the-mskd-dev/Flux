package com.mskd.flux.ui.components.buttons

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.mskd.flux.ui.text.Text

@Composable
fun FluxTextButton(
    text: String,
    modifier: Modifier = Modifier,
    height: Dp? = null,
    color: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit
) {

    TextButton(
        modifier = modifier
            .clip(CircleShape)
            .then(height?.let { Modifier.height(it) } ?: Modifier),
        onClick = onClick,
        content = {
            Text.Button.Default(
                text = text,
                color = color,
            )
        }
    )

}