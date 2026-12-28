package com.mskd.flux.features.player.presentation

import com.mskd.flux.features.player.domain.model.DecoderMode
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.decoder_mode_hw_desc
import flux.shared.generated.resources.decoder_mode_hw_plus_desc
import flux.shared.generated.resources.decoder_mode_sw_desc
import org.jetbrains.compose.resources.StringResource

/** Short name of the Decoder mode, the same in every language. */
val DecoderMode.label: String
    get() = when (this) {
        DecoderMode.HW -> "HW"
        DecoderMode.HW_PLUS -> "HW+"
        DecoderMode.SW -> "SW"
    }

val DecoderMode.descriptionResource: StringResource
    get() = when (this) {
        DecoderMode.HW -> Res.string.decoder_mode_hw_desc
        DecoderMode.HW_PLUS -> Res.string.decoder_mode_hw_plus_desc
        DecoderMode.SW -> Res.string.decoder_mode_sw_desc
    }
