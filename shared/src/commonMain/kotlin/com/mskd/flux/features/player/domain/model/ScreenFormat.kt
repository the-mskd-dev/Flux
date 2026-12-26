package com.mskd.flux.features.player.domain.model

enum class ScreenFormat {
    FIT,
    CROP,
    STRETCH;

    fun next(): ScreenFormat = when (this) {
        FIT -> CROP
        CROP -> STRETCH
        STRETCH -> FIT
    }

    companion object {
        fun fromName(name: String?): ScreenFormat = entries.firstOrNull { it.name == name } ?: FIT
    }
}
