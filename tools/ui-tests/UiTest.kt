package com.tarunesc.essentials

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
import org.robolectric.shadows.ShadowBuild
import android.graphics.Bitmap
import android.graphics.Canvas
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35], qualifiers="w412dp-h912dp-night-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UiTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private var theme="dark"
    private fun snapshot(name:String) {
        ui.waitForIdle()
        ui.runOnIdle {
            val view=ui.activity.window.decorView
            val bitmap=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            File("build/screenshots/$theme/$name.png").apply { parentFile?.mkdirs() }.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
        }
    }
    @Test fun darkMode()=flow()
    @Test @Config(qualifiers="w412dp-h912dp-notnight-xxhdpi") fun lightMode() {
        theme="light"
        flow()
    }
    private fun flow() {
        ShadowBuild.setManufacturer("Nothing")
        ShadowBuild.setModel("A059")
        ui.activityRule.scenario.recreate()
        ui.onNodeWithText("Nothing Phone (3a)").assertExists()
        ui.onNodeWithContentDescription("Essentials logo").assertIsDisplayed()
        snapshot("welcome")
        ui.onNodeWithText("Get started").performClick()
        ui.onNodeWithText("Do Not Disturb").assertDoesNotExist()
        ui.onNodeWithText("Android shares",substring=true).assertDoesNotExist()
        snapshot("setup")
        ui.onNodeWithText("View more").performClick()
        ui.onNodeWithText("Android shares",substring=true).performScrollTo().assertIsDisplayed()
        snapshot("details")
        ui.onNodeWithText("View less").performClick()
        ui.onNodeWithText("Android shares",substring=true).assertDoesNotExist()
        ui.onNodeWithText("Continue without access").performClick()
        ui.onNodeWithContentDescription("Essentials logo").assertDoesNotExist()
        ui.onNodeWithContentDescription("Settings").assertIsDisplayed()
        snapshot("home")
        ui.onNodeWithText("View tutorial").performScrollTo().performClick()
        ui.onNodeWithText("Open Accessibility").assertIsDisplayed()
        snapshot("tutorial")
        ui.onNodeWithText("Wireless ADB").performClick()
        ui.onNodeWithText("Pairing grants",substring=true).assertExists()
        snapshot("guide")
        ui.onNodeWithContentDescription("Back").performClick()
        ui.onNodeWithText("Advanced controls").performScrollTo().performClick()
        ui.onNodeWithText("Disable Essential Space").assertIsDisplayed()
        ui.onNodeWithText("Screen-off detection").assertExists()
        snapshot("advanced")
        ui.onNodeWithText("Pair manually in split screen").performScrollTo().performClick()
        ui.onNodeWithText("Pair this phone").performScrollTo().performClick()
        ui.onNodeWithText("Pairing port").assertExists()
        ui.onNodeWithContentDescription("Back").performClick()
        ui.onNodeWithText("Single press").performClick()
        ui.onNodeWithText("Ring, vibrate, mute").assertExists()
        snapshot("choose")
        listOf("Screenshot","Circle to Search","Google Assistant").forEach { ui.onNodeWithText(it).assertExists() }
        ui.onNodeWithText("Google Assistant").performScrollTo()
        snapshot("actions")
        ui.onNodeWithText("Camera").performScrollTo().performClick()
        ui.onNodeWithText("Camera").assertExists()
        ui.onNodeWithText("Double press").performClick()
        ui.onNodeWithText("Ring, vibrate, mute").assertDoesNotExist()
        ui.onNodeWithText("Power menu").performScrollTo().performClick()
        ui.activityRule.scenario.recreate()
        ui.onNodeWithText("Power menu").assertExists()
        ui.onNodeWithText("Camera").assertExists()
        ui.onNodeWithContentDescription("Settings").performClick()
        ui.onNodeWithText("Vibration intensity").assertIsDisplayed()
        ui.onNodeWithText("Advanced controls").assertExists()
        snapshot("settings")
        ui.onNodeWithContentDescription("Vibration intensity").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetProgress) { it(80f) }
        ui.onNodeWithText("80%").assertExists()
        ui.onNodeWithText("Haptic feedback").performClick()
        ui.onNodeWithText("Vibration intensity").assertDoesNotExist()
        ui.runOnIdle { Assert.assertFalse(ui.activity.prefs.getBoolean("haptic", true)) }
        ui.onNodeWithContentDescription("Back").performClick()
        ui.onNodeWithText("Press and hold").performClick()
        ui.onNodeWithText("Ring, vibrate, mute").assertDoesNotExist()
        ui.onNodeWithText("Screenshot").performScrollTo().performClick()
        ui.onNodeWithText("Screenshot").assertExists()
        ui.onNodeWithText("Double press").performClick()
        ui.onNodeWithText("Circle to Search").performScrollTo().performClick()
        ui.onNodeWithText("Assign").performClick()
        ui.onNodeWithText("Circle to Search").assertExists()
        ui.onNodeWithText("Single press").performClick()
        ui.onNodeWithText("QR code scanner").performScrollTo().performClick()
        ui.onNodeWithText("QR code scanner").assertExists()
        ui.onNodeWithText("Camera permission").assertDoesNotExist()
    }
}
