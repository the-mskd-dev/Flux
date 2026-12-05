package com.mskd.flux.system

import org.koin.dsl.bind
import org.koin.dsl.module

val moduleSystemAndroid = module {

    single<EmailLauncher> { AndroidEmailLauncher(get()) }
    single<FilesLauncher> { AndroidFilesLauncher(get()) }
    single<ImageSaver> { AndroidImageSaver(get()) }
    single<UrlLauncher> { AndroidUrlLauncher(get()) }
    single { AndroidPermissionsManager(context = get()) } bind PermissionsManager::class
    single { AndroidFolderPicker(context = get()) } bind FolderPicker::class

}