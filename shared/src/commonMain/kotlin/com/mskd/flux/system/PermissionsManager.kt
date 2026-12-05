package com.mskd.flux.system

enum class Permission {
    STORAGE,
    NOTIFICATIONS,
}

interface PermissionsManager {
    fun isGranted(permission: Permission): Boolean
    suspend fun request(permission: Permission): Boolean
}
