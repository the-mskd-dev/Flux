package com.mskd.flux.navigation.ui.navigationBar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp
import com.mskd.flux.navigation.domain.BottomBarTab
import com.mskd.flux.navigation.domain.Route
import com.mskd.flux.navigation.domain.isSameTabAs
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.selectionShadow
import com.mskd.flux.ui.text.Text
import org.jetbrains.compose.resources.painterResource

@Composable
fun FluxNavigationBarPill(
    currentTab: Route?,
    onTabSelected: (Route) -> Unit,
) {

    Box(
        modifier = Modifier
            .padding(horizontal = Design.Space.medium)
            .fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {

        Surface(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)))
                .padding(bottom = Design.Space.medium),
            shadowElevation = Design.Elevation.navigationBar,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = NavigationBarDefaults.Elevation
        ) {

            Row(
                modifier = Modifier
                    .padding(all = Design.Space.small),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Design.Space.small)
            ) {
                BottomBarTab.entries.forEach { tab ->
                    FluxNavigationBarPillItem(
                        selected = currentTab.isSameTabAs(tab.route),
                        onClick = { onTabSelected(tab.route) },
                        icon = painterResource(tab.iconRes),
                        label = tab.label.resolve(),
                    )
                }
            }

        }

    }
}

@Composable
fun FluxNavigationBarPillItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: Painter,
    label: String,

) {

    val backgroundColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.tertiaryContainer else Color.Transparent
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurface
    )

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .clickable { onClick() }
            .background(backgroundColor)
            .padding(all = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Design.Space.extraSmall)
    ) {

        Icon(
            painter = icon,
            tint = contentColor,
            contentDescription = label
        )

        AnimatedVisibility(
            visible = selected
        ) {
            Text.Button.NavigationBarItem(
                text = label,
                color = contentColor
            )
        }

    }



}

@FluxPreview
@Composable
fun FluxNavigationBar_Pill_Preview() {
    FluxThemePreview{
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainer),
            contentAlignment = Alignment.BottomCenter
        ) {
            FluxNavigationBarPill(
                currentTab = Route.Catalog,
                onTabSelected = {}
            )
        }

    }
}