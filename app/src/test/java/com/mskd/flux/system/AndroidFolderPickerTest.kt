package com.mskd.flux.system

import android.content.Context
import android.net.Uri
import androidx.activity.result.ActivityResultLauncher
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async

class AndroidFolderPickerTest : FunSpec({

    lateinit var context: Context
    lateinit var launcher: ActivityResultLauncher<Uri?>
    val takenUris = mutableListOf<Uri>()
    lateinit var picker: AndroidFolderPicker

    beforeTest {
        context = mockk(relaxed = true)
        launcher = mockk(relaxed = true)
        takenUris.clear()
        picker = AndroidFolderPicker(
            context = context,
            takePersistablePermission = { uri -> takenUris.add(uri) },
        )
    }

    test("pickFolder returns null when no launcher is attached") {
        picker.pickFolder() shouldBe null
    }

    test("pickFolder launches null, takes persistable permission, and returns uri string on non-null result") {
        val uri = mockk<Uri>()
        every { uri.toString() } returns "content://tree/movies"
        picker.attach(launcher)

        val deferred = async(start = CoroutineStart.UNDISPATCHED) { picker.pickFolder() }

        verify(exactly = 1) { launcher.launch(null) }
        picker.onResult(uri)
        deferred.await() shouldBe "content://tree/movies"
        takenUris shouldBe listOf(uri)
    }

    test("pickFolder returns null and does not take persistable permission when onResult receives null") {
        picker.attach(launcher)

        val deferred = async(start = CoroutineStart.UNDISPATCHED) { picker.pickFolder() }

        verify(exactly = 1) { launcher.launch(null) }
        picker.onResult(null)
        deferred.await() shouldBe null
        takenUris shouldBe emptyList()
    }

    test("detach completes pending pickFolder with null and ignores a different launcher instance") {
        val otherLauncher: ActivityResultLauncher<Uri?> = mockk(relaxed = true)
        picker.attach(launcher)

        val deferred = async(start = CoroutineStart.UNDISPATCHED) { picker.pickFolder() }

        picker.detach(otherLauncher)
        deferred.isCompleted shouldBe false

        picker.detach(launcher)
        deferred.await() shouldBe null
    }
})
