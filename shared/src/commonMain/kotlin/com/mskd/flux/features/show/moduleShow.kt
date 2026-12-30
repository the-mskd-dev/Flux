package com.mskd.flux.features.show

import com.mskd.flux.features.show.presentation.ShowViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val moduleShow = module {

    viewModel { params ->
        ShowViewModel(
            artworkId = params.get(),
            urlLauncher = get(),
            observeArtworkUseCase = get(),
            getPeopleUseCase = get(),
            tokenDataStore = get(),
            catalogSyncCoordinator = get(),
            progressTracker = get(),
            databaseRepository = get(),
        )
    }

}