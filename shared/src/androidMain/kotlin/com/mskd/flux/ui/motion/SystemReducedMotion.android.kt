package com.mskd.flux.ui.motion

import android.content.ContentResolver
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode

@Composable
actual fun isSystemReducedMotionEnabled(): Boolean {
    if (LocalInspectionMode.current) return false

    val contentResolver = LocalContext.current.contentResolver
    var reducedMotion by remember(contentResolver) {
        mutableStateOf(readReducedMotion(contentResolver))
    }

    DisposableEffect(contentResolver) {
        reducedMotion = readReducedMotion(contentResolver)
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reducedMotion = readReducedMotion(contentResolver)
            }
        }
        val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        if (uri != null) {
            runCatching {
                contentResolver.registerContentObserver(uri, false, observer)
            }
        }
        onDispose {
            runCatching {
                contentResolver.unregisterContentObserver(observer)
            }
        }
    }

    return reducedMotion
}

private fun readReducedMotion(contentResolver: ContentResolver): Boolean {
    val scale = runCatching {
        Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }.getOrDefault(1f)
    return scale == 0f
}
