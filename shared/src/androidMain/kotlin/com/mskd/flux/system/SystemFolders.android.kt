package com.mskd.flux.system

import android.os.Environment
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.ic_download
import flux.shared.generated.resources.ic_movie
import org.jetbrains.compose.resources.DrawableResource

actual val systemFolderNames: Map<String, DrawableResource> = mapOf(
    Environment.DIRECTORY_MOVIES to Res.drawable.ic_movie,
    Environment.DIRECTORY_DOWNLOADS to Res.drawable.ic_download,
)
