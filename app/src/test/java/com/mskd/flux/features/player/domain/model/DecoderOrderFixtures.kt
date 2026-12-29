package com.mskd.flux.features.player.domain.model

/** The same order with [mode] moved to the top, the others keeping their ranks between them. */
fun List<DecoderMode>.withFirst(mode: DecoderMode): List<DecoderMode> = (listOf(mode) + this).distinct()
