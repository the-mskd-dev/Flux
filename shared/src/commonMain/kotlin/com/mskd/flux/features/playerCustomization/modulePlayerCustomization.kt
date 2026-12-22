package com.mskd.flux.features.playerCustomization

import com.mskd.flux.features.playerCustomization.presentation.PlayerCustomizationViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val modulePlayerCustomization = module {

    viewModelOf(::PlayerCustomizationViewModel)

}
