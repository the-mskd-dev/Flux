package com.mskd.flux.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.mskd.flux.ui.motion.expressivePress
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.enter_search
import org.jetbrains.compose.resources.stringResource

@Composable
fun FluxSearchField(
    modifier: Modifier = Modifier,
    value: String,
    onValueChange: (String) -> Unit,
) {

    val interactionSource = remember { MutableInteractionSource() }

    TextField(
        modifier = modifier.expressivePress(pressedScale = .9f),
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent
        ),
        placeholder = { Text(stringResource(Res.string.enter_search)) },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(
                    modifier = Modifier.size(18.dp),
                    onClick = { onValueChange("") },
                    content = { Icon(imageVector = Icons.Rounded.Clear, contentDescription = "clear button") }
                )
            }
        },
        interactionSource = interactionSource
    )

}