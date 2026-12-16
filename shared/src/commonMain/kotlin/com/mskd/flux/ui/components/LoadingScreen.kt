package com.mskd.flux.ui.components

import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.text.Text
import com.mskd.flux.ui.text.TextProvider
import kotlin.math.roundToInt

@Composable
fun LoadingScreen(
    text: TextProvider? = null,
    progress: (() -> Float)? = null
) {

    val targetProgress = progress?.invoke()

    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress ?: 0f,
        animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing),
        label = "LoadingProgressAnimation"
    )

    Box(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.background)
            .fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {

        Column(
            modifier = Modifier.windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout)),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Design.Space.medium)
        ) {

            LoadingIndicator(progress = progress)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Design.Space.small)
            ) {

                Text.Content.Body(
                    text = text?.resolve(),
                    color = MaterialTheme.colorScheme.onBackground
                )

                if (progress != null && animatedProgress > 0f) {
                    Text.Content.Body(
                        text = "${(animatedProgress * 100).roundToInt()}%",
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

            }

        }

    }

}


@Composable
private fun LoadingIndicator(progress: (() -> Float)?) {

    if (progress == null) {
        CircularWavyProgressIndicator()
        return
    }

    val isDeterminate by remember(progress) {
        derivedStateOf { progress() > 0f }
    }

    if (isDeterminate) {
        CircularWavyProgressIndicator(progress = progress)
    } else {
        CircularWavyProgressIndicator()
    }

}