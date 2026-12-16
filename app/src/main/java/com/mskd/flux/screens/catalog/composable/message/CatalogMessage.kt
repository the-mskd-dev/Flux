    package com.mskd.flux.screens.catalog.composable.message

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withLink
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.fillMaxWidthWithLimit
import com.mskd.flux.ui.text.Text
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.catalog_message
import flux.shared.generated.resources.ic_close
import flux.shared.generated.resources.learn_more
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

    @Composable
fun CatalogMessage(
    onClick: () -> Unit,
    onHide: () -> Unit
) {

    Row(
        modifier = Modifier
            .testTag("CatalogMessage")
            .fillMaxWidthWithLimit()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.tertiary)
            .padding(vertical = Design.Space.small, horizontal = Design.Space.medium),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Design.Space.extraSmall)
    ) {

        val text = buildAnnotatedString {

            append(stringResource(Res.string.catalog_message))
            append(" ")

            val linkAnnotation = LinkAnnotation.Clickable(
                tag = "LEARN_MORE",
                styles = TextLinkStyles(
                    style = SpanStyle(
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold
                    )
                ),
                linkInteractionListener = { onClick() }
            )

            withLink(linkAnnotation) {
                append(stringResource(Res.string.learn_more))
            }

        }

        Text.Annotated(
            modifier = Modifier.weight(1f),
            text = text,
            style = Text.Style.contentBody(),
            color = MaterialTheme.colorScheme.onTertiary,
        )

        IconButton(
            modifier = Modifier.testTag("CatalogMessage.Close"),
            onClick = onHide
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_close),
                tint = MaterialTheme.colorScheme.onPrimary,
                contentDescription = "close"
            )
        }

    }

}

@Preview
@Composable
fun CatalogMessage_Preview() {
    FluxThemePreview {
        CatalogMessage({}, {})
    }
}