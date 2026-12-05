package com.mskd.flux.system

interface FolderPicker {
    suspend fun pickFolder(): String?
}
