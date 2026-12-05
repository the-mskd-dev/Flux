package com.mskd.flux.system

import android.os.Environment

actual val systemFolderNames: List<String> = listOf(
    Environment.DIRECTORY_MOVIES,
    Environment.DIRECTORY_DOWNLOADS,
)
