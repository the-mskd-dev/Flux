package com.mskd.flux.features.sources.ui.items

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mskd.flux.features.sources.domain.model.UserFolder
import com.mskd.flux.features.sources.domain.model.cleanPath
import com.mskd.flux.features.sources.domain.model.name
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.LocalUiShapes
import com.mskd.flux.ui.groupedShape
import com.mskd.flux.ui.text.Text
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.ic_error
import flux.shared.generated.resources.ic_folder
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource

@Composable
fun CustomSourceItem(
    modifier: Modifier = Modifier,
    folder: UserFolder,
    index: Int,
    lastIndex: Int,
    onDelete: () -> Unit
) {

    val haptic = LocalHapticFeedback.current

    val scope = rememberCoroutineScope()

    val dismissState = rememberSwipeToDismissBoxState(
        initialValue = SwipeToDismissBoxValue.Settled,
    )

    val isSwiping by remember {
        derivedStateOf {
            runCatching { dismissState.requireOffset() != 0f }.getOrDefault(false)
        }
    }

    LaunchedEffect(isSwiping) {
        if (isSwiping)
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    LaunchedEffect(folder.path) {
        dismissState.snapTo(SwipeToDismissBoxValue.Settled)
    }

    val backgroundColor = if (!folder.isAvailable) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondaryContainer
    val contentColor = if (!folder.isAvailable) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onSecondaryContainer

    SwipeToDismissBox(
        modifier = modifier,
        state = dismissState,
        enableDismissFromStartToEnd = false,
        onDismiss = {
            scope.launch { dismissState.snapTo(SwipeToDismissBoxValue.Settled) }
            onDelete()
        },
        content = {

            Row(
                modifier = Modifier
                    .padding(horizontal = Design.Space.medium)
                    .clip(LocalUiShapes.current.corners)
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
                        painter = painterResource(Res.drawable.ic_folder),
                        tint = MaterialTheme.colorScheme.onTertiary,
                        contentDescription = null
                    )
                }

                Column(
                    modifier = Modifier.weight(1f)
                ) {

                    Text.List.Title(
                        text = folder.name(),
                        overflow = TextOverflow.Ellipsis,
                        color = contentColor,
                        maxLines = 1,
                    )

                    Text.List.Body(
                        text = folder.cleanPath(),
                        overflow = TextOverflow.StartEllipsis,
                        fontStyle = FontStyle.Italic,
                        color = contentColor.copy(alpha = .8f),
                        maxLines = 1,
                    )

                }

                if (!folder.isAvailable) {
                    Icon(
                        tint = contentColor,
                        painter = painterResource(Res.drawable.ic_error),
                        contentDescription = folder.name()
                    )
                }

            }

        },
        backgroundContent = {
            when (dismissState.dismissDirection) {
                SwipeToDismissBoxValue.EndToStart -> {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Remove item",
                        modifier = Modifier
                            .padding(horizontal = Design.Space.medium)
                            .groupedShape(index = index, lastIndex = lastIndex)
                            .clip(LocalUiShapes.current.corners)
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.errorContainer)
                            .wrapContentSize(Alignment.CenterEnd)
                            .padding(12.dp),
                        tint = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
                else -> {}
            }
        }
    )

}

@Preview
@Composable
fun CustomSourceItem_Preview() {
    FluxThemePreview {
        LazyColumn(
            modifier = Modifier
                .padding(vertical = Design.Space.medium)
                .clip(Design.shapes.corners),
            verticalArrangement = Arrangement.spacedBy(Design.Space.extraSmall)
        ) {

            item {
                CustomSourceItem(
                    folder = UserFolder(path = "path/to/folder",),
                    index = 0,
                    lastIndex = 2,
                    onDelete = {}
                )
            }

            item {
                CustomSourceItem(
                    folder = UserFolder(path = "path/to/folder2",),
                    index = 1,
                    lastIndex = 2,
                    onDelete = {}
                )
            }

            item {
                CustomSourceItem(
                    folder = UserFolder(path = "path/to/unavailableFolder", isAvailable = false),
                    index = 2,
                    lastIndex = 2,
                    onDelete = {},
                )
            }

        }
    }
}