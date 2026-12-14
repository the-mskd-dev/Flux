package com.mskd.flux.di

import android.content.Context
import com.mskd.flux.system.AndroidFolderPicker
import com.mskd.flux.system.AndroidPermissionsManager
import com.mskd.flux.system.FolderPicker
import com.mskd.flux.system.PermissionsManager
import com.mskd.flux.system.moduleSystemAndroid
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.mockk.mockk
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin

class ModuleSystemAndroidTest : FunSpec({

    afterTest { stopKoin() }

    // MainActivity injects the concrete implementations to attach launchers; ViewModels inject the interfaces.
    test("concrete permissions manager and folder picker resolve to the instances seen through their interfaces") {
        val koin = startKoin {
            androidContext(mockk<Context>(relaxed = true))
            modules(moduleSystemAndroid)
        }.koin

        koin.get<AndroidPermissionsManager>() shouldBeSameInstanceAs koin.get<PermissionsManager>()
        koin.get<AndroidFolderPicker>() shouldBeSameInstanceAs koin.get<FolderPicker>()
    }
})
