package com.mskd.flux.core.datastore

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import com.mskd.flux.features.player.data.datastore.PlayerDataStoreMigration

val Context.catalogDataStore by preferencesDataStore(
    name = "CatalogDataStore",
    corruptionHandler = ReplaceFileCorruptionHandler(
        produceNewData = { emptyPreferences() }
    )
)

val Context.customizationDatastore by preferencesDataStore(
    name = "CustomizationDataStore",
    corruptionHandler = ReplaceFileCorruptionHandler(
        produceNewData = { emptyPreferences() }
    )
)

val Context.playbackDataStore by preferencesDataStore(
    name = "PlaybackDataStore",
    corruptionHandler = ReplaceFileCorruptionHandler(
        produceNewData = { emptyPreferences() }
    )
)

val Context.playerDataStore by preferencesDataStore(
    name = "PlayerDataStore",
    corruptionHandler = ReplaceFileCorruptionHandler(
        produceNewData = { emptyPreferences() }
    ),
    produceMigrations = { context ->
        listOf(
            PlayerDataStoreMigration(
                settingsDataStore = context.settingsDatastore,
                customizationDataStore = context.customizationDatastore,
            )
        )
    }
)

val Context.privateFolderDatastore by preferencesDataStore(
    name = "PrivateFolderDataStore",
    corruptionHandler = ReplaceFileCorruptionHandler(
        produceNewData = { emptyPreferences() }
    )
)

val Context.settingsDatastore by preferencesDataStore(
    name = "SettingsDataStore",
    corruptionHandler = ReplaceFileCorruptionHandler(
        produceNewData = { emptyPreferences() }
    )
)

val Context.snackbarDataStore by preferencesDataStore(
    name ="SnackbarDataStore",
    corruptionHandler = ReplaceFileCorruptionHandler(
        produceNewData = { emptyPreferences() }
    )
)

val Context.subtitlesDataStore by preferencesDataStore(
    name = "SubtitlesDataStore",
    corruptionHandler = ReplaceFileCorruptionHandler(
        produceNewData = { emptyPreferences() }
    )
)

val Context.tokenDatastore by preferencesDataStore(
    name = "TokenDataStore",
    corruptionHandler = ReplaceFileCorruptionHandler(
        produceNewData = { emptyPreferences() }
    )
)

val Context.userDataStore by preferencesDataStore(
    name ="UserDataStore",
    corruptionHandler = ReplaceFileCorruptionHandler(
        produceNewData = { emptyPreferences() }
    )
)