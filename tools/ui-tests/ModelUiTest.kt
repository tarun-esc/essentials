package com.tarunesc.essentials

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
import org.robolectric.shadows.ShadowBuild
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35], qualifiers="w412dp-h912dp-night-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ModelUiTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private fun verify(code:String, title:String, device:String, brand:String, art:Int) {
        ShadowBuild.setManufacturer("Nothing")
        ShadowBuild.setBrand(brand)
        ShadowBuild.setModel(code)
        ShadowBuild.setDevice(device)
        ui.activityRule.scenario.recreate()
        ui.onNodeWithText(title).assertIsDisplayed()
        ui.onNodeWithText("Device detected").assertIsDisplayed()
        ui.onNodeWithContentDescription(title).assertIsDisplayed()
        ui.onNodeWithText("Get started").assertIsDisplayed()
        ui.waitForIdle()
        ui.runOnIdle {
            Assert.assertEquals(title, ui.activity.detected?.title)
            Assert.assertEquals(art, ui.activity.detected?.photo)
            val view=ui.activity.window.decorView
            val bitmap=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            File("build/screenshots/models/$code.png").apply { parentFile?.mkdirs() }.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
        }
        println("PASS $code | $title | $device | artwork matched")
    }
    @Test fun profiles() {
        verify("A059","Nothing Phone (3a)","asteroids","Nothing",R.drawable.phone1)
        verify("A059P","Nothing Phone (3a) Pro","asteroids","Nothing",R.drawable.phone2)
        verify("A001T","Nothing Phone (3a) Lite","galaxian","Nothing",R.drawable.phone5)
        verify("A024","Nothing Phone (3)","metroid","Nothing",R.drawable.phone3)
        verify("A069","Nothing Phone (4a)","frogger","Nothing",R.drawable.phone6)
        verify("A069P","Nothing Phone (4a) Pro","froggerpro","Nothing",R.drawable.phone7)
        verify("A009P","Nothing Phone (4b)","supercontra","Nothing",R.drawable.phone8)
        verify("A001","CMF Phone 2 Pro","galaga","CMF",R.drawable.phone4)
    }
    @Test fun unsupported() {
        ShadowBuild.setManufacturer("Samsung")
        ShadowBuild.setBrand("Samsung")
        ShadowBuild.setModel("SM-S931B")
        ShadowBuild.setDevice("unrelated")
        ui.activityRule.scenario.recreate()
        ui.onNodeWithText("SM-S931B").assertIsDisplayed()
        ui.onNodeWithText("Unrecognized model · hardware support unknown").assertIsDisplayed()
        ui.onNodeWithText("Device detected").assertDoesNotExist()
        Assert.assertNull(ui.activity.detected)
        println("PASS unsupported | SM-S931B | unrecognized")
    }
}
