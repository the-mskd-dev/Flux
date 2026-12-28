package com.mskd.flux.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.mskd.flux.di.Qualifiers
import org.koin.dsl.module

val moduleDatastoreAndroid = module {

    single<DataStore<Preferences>>(Qualifiers.CATALOG_DATASTORE) {
        get<Context>().catalogDataStore
    }

    single<DataStore<Preferences>>(Qualifiers.CUSTOMIZATION_DATASTORE) {
        get<Context>().customizationDatastore
    }

    single<DataStore<Preferences>>(Qualifiers.PLAYBACK_DATASTORE) {
        get<Context>().playbackDataStore
    }

    single<DataStore<Preferences>>(Qualifiers.PLAYER_DATASTORE) {
        get<Context>().playerDataStore
    }

    single<DataStore<Preferences>>(Qualifiers.PRIVATE_FOLDER_DATASTORE) {
        get<Context>().privateFolderDatastore
    }

    single<DataStore<Preferences>>(Qualifiers.SETTINGS_DATASTORE) {
        get<Context>().settingsDatastore
    }

    single<DataStore<Preferences>>(Qualifiers.SNACKBAR_DATASTORE) {
        get<Context>().snackbarDataStore
    }

    single<DataStore<Preferences>>(Qualifiers.SUBTITLES_DATASTORE) {
        get<Context>().subtitlesDataStore
    }

    single<DataStore<Preferences>>(Qualifiers.TOKEN_DATASTORE) {
        get<Context>().tokenDatastore
    }

    single<DataStore<Preferences>>(Qualifiers.USER_DATASTORE) {
        get<Context>().userDataStore
    }

}