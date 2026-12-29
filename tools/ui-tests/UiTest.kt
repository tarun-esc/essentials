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
    private fun snapshot(name:String) {
        ui.waitForIdle()
        ui.runOnIdle {
            val view=ui.activity.window.decorView
            val bitmap=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            File("build/screenshots/$name.png").apply { parentFile?.mkdirs() }.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
        }
    }
    @Test fun flow() {
        ShadowBuild.setManufacturer("Nothing")
        ShadowBuild.setModel("A059")
        ui.activityRule.scenario.recreate()
        ui.onNodeWithText("Nothing Phone (3a)").assertExists()
        snapshot("welcome")
        ui.onNodeWithText("Get started").performClick()
        snapshot("setup")
        ui.onNodeWithText("Continue without access").performClick()
        snapshot("home")
        ui.onNodeWithText("Single press").performClick()
        ui.onNodeWithText("Mute, vibrate, ring").assertExists()
        snapshot("choose")
        ui.onNodeWithText("Camera").performClick()
        ui.onNodeWithText("Camera").assertExists()
        ui.onNodeWithText("Double press").performClick()
        ui.onNodeWithText("Mute, vibrate, ring").assertDoesNotExist()
        ui.onNodeWithText("Power menu").performScrollTo().performClick()
        ui.activityRule.scenario.recreate()
        ui.onNodeWithText("Power menu").assertExists()
        ui.onNodeWithText("Camera").assertExists()
        ui.onNodeWithContentDescription("Settings").performClick()
        ui.onNodeWithText("Haptic feedback").performClick()
        ui.runOnIdle { Assert.assertFalse(ui.activity.prefs.getBoolean("haptic", true)) }
        snapshot("settings")
    }
}
