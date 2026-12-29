package com.mskd.flux.features.player.domain.model

enum class DecoderMode {
    HW,
    HW_PLUS,
    SW;

    companion object {
        /** For a single mode only: an order must be read with [orderFrom], which drops unknown names. */
        fun fromName(name: String?): DecoderMode = entries.firstOrNull { it.name == name } ?: HW

        /**
         * Reads a Decoder order written by [toStoredOrder]. The result always holds every mode once: unknown
         * names are dropped, duplicates removed and missing modes appended in the default order.
         */
        fun orderFrom(stored: String?): List<DecoderMode> {
            val read = stored.orEmpty().split(SEPARATOR).mapNotNull { name -> entries.firstOrNull { it.name == name } }
            return (read + entries).distinct()
        }
    }
}

private const val SEPARATOR = ","

fun List<DecoderMode>.toStoredOrder(): String = joinToString(SEPARATOR) { it.name }

/** The same order with [mode] moved to the top, the others keeping their ranks between them. */
fun List<DecoderMode>.withFirst(mode: DecoderMode): List<DecoderMode> = (listOf(mode) + this).distinct()
