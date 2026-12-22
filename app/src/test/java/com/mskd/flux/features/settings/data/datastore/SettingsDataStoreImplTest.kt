package com.mskd.flux.features.settings.data.datastore

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import app.cash.turbine.test
import com.mskd.flux.core.model.language.Language
import com.mskd.flux.features.settings.domain.datastore.SettingsDataStore
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import okio.Path.Companion.toPath
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsDataStoreImplTest : FunSpec({

    var tempFile: File? = null
    lateinit var settingsDataStore: SettingsDataStore

    beforeTest {
        tempFile = File.createTempFile("test_datastore_", ".preferences_pb")

        val testDispatcher = UnconfinedTestDispatcher()
        val testScope = TestScope(testDispatcher)

        val testDataStore = PreferenceDataStoreFactory.createWithPath(
            produceFile = { tempFile!!.absolutePath.toPath() },
            scope = testScope
        )

        settingsDataStore = SettingsDataStoreImpl(
            settingsDataStore = testDataStore
        )
    }

    afterTest {
        tempFile?.delete()
        tempFile = null
    }

    test("initial state should match default values") {
        val expectedState = SettingsDataStore.State()
        settingsDataStore.flow.test {
            val initialState = awaitItem()
            initialState shouldBe expectedState
            cancelAndConsumeRemainingEvents()
        }
    }

    test("setAutoKeyboard should update value in flow") {
        val newValue = !SettingsDataStore.State().autoKeyboard
        settingsDataStore.flow.test {
            awaitItem()

            settingsDataStore.setAutoKeyboard(newValue)

            val updated = awaitItem()
            updated.autoKeyboard shouldBe newValue

            cancelAndConsumeRemainingEvents()
        }
    }

    test("blurSpoilers is disabled by default") {
        settingsDataStore.flow.test {
            awaitItem().blurSpoilers shouldBe false
            cancelAndConsumeRemainingEvents()
        }
    }

    test("setBlurSpoilers should update value in flow") {
        settingsDataStore.flow.test {
            awaitItem()

            settingsDataStore.setBlurSpoilers(true)

            awaitItem().blurSpoilers shouldBe true

            cancelAndConsumeRemainingEvents()
        }
    }

    test("setDataLanguage should update value in flow") {
        val newValue = Language.KOREAN
        settingsDataStore.flow.test {
            awaitItem()

            settingsDataStore.setDataLanguage(newValue)
            awaitItem().dataLanguage shouldBe newValue

            settingsDataStore.setDataLanguage(null)
            awaitItem().dataLanguage shouldBe null

            cancelAndConsumeRemainingEvents()
        }
    }

    test("setSystemFolders should update value in flow") {
        val newValue = !SettingsDataStore.State().systemFoldersEnabled
        settingsDataStore.flow.test {
            awaitItem()

            settingsDataStore.setSystemFolders(newValue)

            awaitItem().systemFoldersEnabled shouldBe newValue

            cancelAndConsumeRemainingEvents()
        }
    }

})
