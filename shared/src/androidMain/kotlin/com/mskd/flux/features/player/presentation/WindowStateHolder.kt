package com.mskd.flux.features.player.presentation

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.mskd.flux.utils.extensions.currentBrightnessPercent
import com.mskd.flux.utils.extensions.findActivity
import com.mskd.flux.utils.extensions.forceScreenOn
import com.mskd.flux.utils.extensions.hideSystemBars
import com.mskd.flux.utils.extensions.resetBrightness
import com.mskd.flux.utils.extensions.setAppOrientation
import com.mskd.flux.utils.extensions.setBrightnessPercent
import com.mskd.flux.utils.extensions.showSystemBars

class WindowStateHolder(context: Context) {

    private val activity = context.findActivity()

    fun forceScreenOn() {
        //activity?.setAppInLandscape()
        activity?.forceScreenOn(true)
    }

    fun resetOrientation(originalOrientation: Int) {
        activity?.setAppOrientation(originalOrientation)
        activity?.forceScreenOn(false)
    }

    fun updateSystemBars(show: Boolean) {
        if (show) activity?.showSystemBars() else activity?.hideSystemBars()
    }

    fun currentBrightnessPercent(): Int {
        return activity?.currentBrightnessPercent() ?: 50
    }

    fun setBrightnessPercent(percent: Int): Int? {
        return activity?.setBrightnessPercent(percent = percent)
    }

    fun resetBrightness() {
        activity?.resetBrightness()
    }

}

@Composable
fun rememberWindowStateHolder(
    context: Context = LocalContext.current,
): WindowStateHolder {
    return remember(context) {
        WindowStateHolder(context = context)
    }
}