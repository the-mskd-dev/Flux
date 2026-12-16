package com.mskd.flux.system

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.result.ActivityResultLauncher
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async

class AndroidPermissionsManagerTest : FunSpec({

    lateinit var context: Context
    lateinit var launcher: ActivityResultLauncher<String>

    beforeTest {
        context = mockk(relaxed = true)
        launcher = mockk(relaxed = true)
    }

    test("STORAGE uses READ_MEDIA_VIDEO on API 33+") {
        var checkedPermission: String? = null
        val manager = AndroidPermissionsManager(
            context = context,
            sdkInt = Build.VERSION_CODES.TIRAMISU,
            checkPermission = { permission ->
                checkedPermission = permission
                false
            },
        )
        manager.attach(launcher)

        manager.isGranted(Permission.STORAGE) shouldBe false
        checkedPermission shouldBe Manifest.permission.READ_MEDIA_VIDEO

        val deferred = async(start = CoroutineStart.UNDISPATCHED) { manager.request(Permission.STORAGE) }

        verify(exactly = 1) { launcher.launch(Manifest.permission.READ_MEDIA_VIDEO) }
        manager.onResult(true)
        deferred.await() shouldBe true
    }

    test("STORAGE uses READ_EXTERNAL_STORAGE on API 29-32") {
        var checkedPermission: String? = null
        val manager = AndroidPermissionsManager(
            context = context,
            sdkInt = Build.VERSION_CODES.S_V2,
            checkPermission = { permission ->
                checkedPermission = permission
                false
            },
        )
        manager.attach(launcher)

        manager.isGranted(Permission.STORAGE) shouldBe false
        checkedPermission shouldBe Manifest.permission.READ_EXTERNAL_STORAGE

        val deferred = async(start = CoroutineStart.UNDISPATCHED) { manager.request(Permission.STORAGE) }

        verify(exactly = 1) { launcher.launch(Manifest.permission.READ_EXTERNAL_STORAGE) }
        manager.onResult(true)
        deferred.await() shouldBe true
    }

    test("NOTIFICATIONS uses POST_NOTIFICATIONS on API 33+") {
        var checkedPermission: String? = null
        val manager = AndroidPermissionsManager(
            context = context,
            sdkInt = Build.VERSION_CODES.TIRAMISU,
            checkPermission = { permission ->
                checkedPermission = permission
                false
            },
        )
        manager.attach(launcher)

        manager.isGranted(Permission.NOTIFICATIONS) shouldBe false
        checkedPermission shouldBe Manifest.permission.POST_NOTIFICATIONS

        val deferred = async(start = CoroutineStart.UNDISPATCHED) { manager.request(Permission.NOTIFICATIONS) }

        verify(exactly = 1) { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }
        manager.onResult(true)
        deferred.await() shouldBe true
    }

    test("NOTIFICATIONS always returns true without launching on API < 33") {
        val manager = AndroidPermissionsManager(
            context = context,
            sdkInt = Build.VERSION_CODES.S_V2,
            checkPermission = { false },
        )
        manager.attach(launcher)

        manager.isGranted(Permission.NOTIFICATIONS) shouldBe true
        manager.request(Permission.NOTIFICATIONS) shouldBe true
        verify(exactly = 0) { launcher.launch(any()) }
    }

    test("request returns true without launching when already granted") {
        val manager = AndroidPermissionsManager(
            context = context,
            sdkInt = Build.VERSION_CODES.TIRAMISU,
            checkPermission = { true },
        )
        manager.attach(launcher)

        manager.request(Permission.STORAGE) shouldBe true
        verify(exactly = 0) { launcher.launch(any()) }
    }

    test("request returns false when no launcher is attached") {
        val manager = AndroidPermissionsManager(
            context = context,
            sdkInt = Build.VERSION_CODES.TIRAMISU,
            checkPermission = { false },
        )

        manager.request(Permission.STORAGE) shouldBe false
    }

    test("request launches permission string and returns onResult false when denied") {
        val manager = AndroidPermissionsManager(
            context = context,
            sdkInt = Build.VERSION_CODES.TIRAMISU,
            checkPermission = { false },
        )
        manager.attach(launcher)

        val deferred = async(start = CoroutineStart.UNDISPATCHED) { manager.request(Permission.STORAGE) }

        verify(exactly = 1) { launcher.launch(Manifest.permission.READ_MEDIA_VIDEO) }
        manager.onResult(false)
        deferred.await() shouldBe false
    }

    test("detach completes pending request with false and ignores a different launcher instance") {
        val manager = AndroidPermissionsManager(
            context = context,
            sdkInt = Build.VERSION_CODES.TIRAMISU,
            checkPermission = { false },
        )
        val otherLauncher: ActivityResultLauncher<String> = mockk(relaxed = true)
        manager.attach(launcher)

        val deferred = async(start = CoroutineStart.UNDISPATCHED) { manager.request(Permission.STORAGE) }

        manager.detach(otherLauncher)
        deferred.isCompleted shouldBe false

        manager.detach(launcher)
        deferred.await() shouldBe false
    }
})
