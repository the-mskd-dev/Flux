package com.mskd.flux.features.settings.ui.composables

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import com.mskd.flux.ui.text.Text
import com.mskd.flux.utils.extensions.uppercaseFirstLetter

@Composable
fun SettingsSwitch(
    text: String,
    subText: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    painter: Painter? = null,
    iconColor: Color = MaterialTheme.colorScheme.onTertiaryContainer,
    iconBackgroundColor: Color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 1f),
    subTextColor: Color = MaterialTheme.colorScheme.onBackground.copy(alpha = .8f),
    onCheckedChange: (Boolean) -> Unit
) {

    ListItem(
        onClick = { onCheckedChange(!checked) },
        enabled = enabled,
        colors = ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        verticalAlignment = Alignment.CenterVertically,
        content = {
            Text.List.Title(text = text)
        },
        supportingContent = {
            Text.List.Body(
                text = subText.uppercaseFirstLetter(),
                color = if (enabled) subTextColor else subTextColor.copy(alpha = 0.38f),
            )
        },
        leadingContent = painter?.let {
            {
                Box(
                    modifier = Modifier.fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    SettingIcon(
                        painter = it,
                        backgroundColor = iconBackgroundColor,
                        iconColor = iconColor,
                        contentDescription = text
                    )
                }

            }
        },
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
            )
        }
    )

}