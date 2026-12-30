package com.mskd.flux.utils.extensions

import android.annotation.SuppressLint
import android.app.Activity
import android.content.pm.ActivityInfo
import android.provider.Settings
import android.view.WindowManager
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlin.math.roundToInt

fun Activity.hideSystemBars() {

    val windowInsets = WindowInsetsControllerCompat(this.window, this.window.decorView)
    windowInsets.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    windowInsets.hide(WindowInsetsCompat.Type.systemBars())

}

fun Activity.showSystemBars() {

    val windowInsets = WindowInsetsControllerCompat(this.window, this.window.decorView)
    windowInsets.show(WindowInsetsCompat.Type.systemBars())

}

fun Activity.setAppInLandscape() {
    this.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
}

@SuppressLint("SourceLockedOrientationActivity")
fun Activity.setAppInPortrait() {
    this.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    this.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
}

@SuppressLint("SourceLockedOrientationActivity")
fun Activity.setAppOrientation(orientation: Int) {
    this.requestedOrientation = orientation
    this.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
}

fun Activity.forceScreenOn(force: Boolean) {
    if (force)
        this.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    else
        this.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
}

private const val DEFAULT_BRIGHTNESS_PERCENT = 50
private const val DEFAULT_MAX_SYSTEM_BRIGHTNESS = 255

@SuppressLint("DiscouragedApi")
fun Activity.currentBrightnessPercent(): Int {
    val windowBrightness = this.window.attributes.screenBrightness
    if (windowBrightness >= 0f) {
        return (windowBrightness * 100f).roundToInt().coerceIn(1, 100)
    }

    return try {
        val rawBrightness = Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        val maxBrightness = runCatching {
            val resId = resources.getIdentifier(
                "config_screenBrightnessSettingMaximum",
                "integer",
                "android",
            )
            if (resId != 0) resources.getInteger(resId) else DEFAULT_MAX_SYSTEM_BRIGHTNESS
        }.getOrDefault(DEFAULT_MAX_SYSTEM_BRIGHTNESS)
            .takeIf { it > 0 }
            ?: DEFAULT_MAX_SYSTEM_BRIGHTNESS

        ((rawBrightness.toFloat() / maxBrightness.toFloat()) * 100f)
            .roundToInt()
            .coerceIn(1, 100)
    } catch (_: Exception) {
        DEFAULT_BRIGHTNESS_PERCENT
    }
}

fun Activity.setBrightnessPercent(percent: Int): Int {
    val clamped = percent.coerceIn(1, 100)
    val params = this.window.attributes
    params.screenBrightness = clamped / 100f
    this.window.attributes = params
    return clamped
}

fun Activity.resetBrightness() {
    val params = this.window.attributes
    params.screenBrightness = -1f
    this.window.attributes = params
}