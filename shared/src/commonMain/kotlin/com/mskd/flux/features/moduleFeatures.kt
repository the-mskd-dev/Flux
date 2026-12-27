package com.mskd.flux.features

import com.mskd.flux.features.artwork.moduleArtwork
import com.mskd.flux.features.catalog.moduleCatalog
import com.mskd.flux.features.customization.moduleCustomization
import com.mskd.flux.features.files.moduleFiles
import com.mskd.flux.features.gallery.moduleGallery
import com.mskd.flux.features.history.moduleHistory
import com.mskd.flux.features.identification.moduleIdentification
import com.mskd.flux.features.images.moduleImages
import com.mskd.flux.features.message.moduleMessage
import com.mskd.flux.features.movie.moduleMovie
import com.mskd.flux.features.people.modulePeople
import com.mskd.flux.features.player.modulePlayer
import com.mskd.flux.features.playerCustomization.modulePlayerCustomization
import com.mskd.flux.features.privateFolder.modulePrivateFolder
import com.mskd.flux.features.progress.moduleProgress
import com.mskd.flux.features.search.moduleSearch
import com.mskd.flux.features.season.moduleSeason
import com.mskd.flux.features.settings.moduleSettings
import com.mskd.flux.features.show.moduleShow
import com.mskd.flux.features.sources.moduleSources
import com.mskd.flux.features.token.moduleToken
import com.mskd.flux.features.unknown.moduleUnknown
import org.koin.dsl.module

val moduleFeatures = module {

    includes(
        moduleArtwork,
        moduleCatalog,
        moduleCustomization,
        moduleGallery,
        moduleHistory,
        moduleIdentification,
        moduleImages,
        moduleMessage,
        modulePeople,
        modulePlayer,
        modulePlayerCustomization,
        modulePrivateFolder,
        moduleProgress,
        moduleSearch,
        moduleMovie,
        moduleSeason,
        moduleSettings,
        moduleShow,
        moduleFiles,
        moduleSources,
        moduleToken,
        moduleUnknown
    )

}