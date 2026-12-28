package com.mskd.flux.features.player.domain.model

enum class DecoderMode {
    HW,
    HW_PLUS,
    SW;

    companion object {
        fun fromName(name: String?): DecoderMode = entries.firstOrNull { it.name == name } ?: HW
    }
}
