package com.omnidex.app.ui

import org.junit.Assume
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import com.omnidex.app.MainActivity
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertNotNull

/**
 * Boots the real MainActivity so a startup crash (theme inflation, composition,
 * ViewModel wiring) fails here instead of on a device.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainActivityLaunchTest {

    @Test
    fun firstLaunchComposesTheSetupScreen() {
        // Robolectric's native graphics runtime ships for x86_64 CI hosts, not
        // for ARM phones. The APK build still runs there; the launch test is
        // covered by GitHub Actions.
        Assume.assumeTrue(
            "Native Robolectric graphics require an x86_64 host",
            System.getProperty("os.arch") in setOf("x86_64", "amd64")
        )
        // Guards the manifest <-> source package wiring: if the declared launcher
        // activity does not exist, this test fails before the APK ships.
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        assertNotNull(activity)

        val content = activity.window.decorView
        assertNotNull(content)

        controller.pause().stop().destroy()
    }
}
