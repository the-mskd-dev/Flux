package com.mskd.flux.system

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.ActivityResultLauncher
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class AndroidFolderPicker(
    private val context: Context,
    private val takePersistablePermission: (Uri) -> Unit = { uri ->
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
    },
) : FolderPicker {

    private val mutex = Mutex()

    @Volatile
    private var launcher: ActivityResultLauncher<Uri?>? = null

    @Volatile
    private var pendingResult: CompletableDeferred<String?>? = null

    fun attach(launcher: ActivityResultLauncher<Uri?>) {
        this.launcher = launcher
    }

    /** Only detaches [launcher] itself: a newer Activity may already have attached its own. */
    fun detach(launcher: ActivityResultLauncher<Uri?>) {
        if (this.launcher === launcher) {
            this.launcher = null
            pendingResult?.complete(null)
            pendingResult = null
        }
    }

    fun onResult(uri: Uri?) {
        if (uri != null) {
            takePersistablePermission(uri)
        }
        pendingResult?.complete(uri?.toString())
        pendingResult = null
    }

    override suspend fun pickFolder(): String? = mutex.withLock {
        val currentLauncher = launcher ?: return@withLock null
        val deferred = CompletableDeferred<String?>()
        pendingResult = deferred
        try {
            currentLauncher.launch(null)
            deferred.await()
        } finally {
            if (pendingResult === deferred) pendingResult = null
        }
    }
}
