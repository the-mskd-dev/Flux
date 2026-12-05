package com.mskd.flux.system

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.ActivityResultLauncher
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class AndroidPermissionsManager(
    private val context: Context,
    private val sdkInt: Int = Build.VERSION.SDK_INT,
    private val checkPermission: (String) -> Boolean = { permission ->
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    },
) : PermissionsManager {

    private val mutex = Mutex()

    @Volatile
    private var launcher: ActivityResultLauncher<String>? = null

    @Volatile
    private var pendingResult: CompletableDeferred<Boolean>? = null

    fun attach(launcher: ActivityResultLauncher<String>) {
        this.launcher = launcher
    }

    /** Only detaches [launcher] itself: a newer Activity may already have attached its own. */
    fun detach(launcher: ActivityResultLauncher<String>) {
        if (this.launcher === launcher) {
            this.launcher = null
            pendingResult?.complete(false)
            pendingResult = null
        }
    }

    fun onResult(isGranted: Boolean) {
        pendingResult?.complete(isGranted)
        pendingResult = null
    }

    override fun isGranted(permission: Permission): Boolean {
        val androidPermission = permission.toAndroidPermission() ?: return true
        return checkPermission(androidPermission)
    }

    override suspend fun request(permission: Permission): Boolean {
        val androidPermission = permission.toAndroidPermission() ?: return true
        if (checkPermission(androidPermission)) return true

        return mutex.withLock {
            if (checkPermission(androidPermission)) return@withLock true
            val currentLauncher = launcher ?: return@withLock false
            val deferred = CompletableDeferred<Boolean>()
            pendingResult = deferred
            try {
                currentLauncher.launch(androidPermission)
                deferred.await()
            } finally {
                if (pendingResult === deferred) pendingResult = null
            }
        }
    }

    private fun Permission.toAndroidPermission(): String? = when (this) {
        Permission.STORAGE -> {
            if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.READ_MEDIA_VIDEO
            } else {
                Manifest.permission.READ_EXTERNAL_STORAGE
            }
        }
        Permission.NOTIFICATIONS -> {
            if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.POST_NOTIFICATIONS
            } else {
                null
            }
        }
    }
}
