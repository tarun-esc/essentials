package com.tarunesc.essentials

import kotlinx.coroutines.runBlocking
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.*
import android.media.AudioManager
import android.provider.MediaStore
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35])
class ActionTest {
    private val app:Context get()=RuntimeEnvironment.getApplication()
    private val audio:AudioManager get()=app.getSystemService(AudioManager::class.java)
    private val policy:NotificationManager get()=app.getSystemService(NotificationManager::class.java)
    @Test fun ringVibrateMute()=runBlocking {
        Shadows.shadowOf(policy).setNotificationPolicyAccessGranted(true)
        policy.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
        Shadows.shadowOf(policy).setNotificationPolicyAccessGranted(false)
        audio.ringerMode=AudioManager.RINGER_MODE_NORMAL
        repeat(3) {
            app.cycleSound()
            assertEquals(AudioManager.RINGER_MODE_VIBRATE,audio.ringerMode)
            assertEquals(NotificationManager.INTERRUPTION_FILTER_ALL,policy.currentInterruptionFilter)
            app.cycleSound()
            assertTrue(audio.isStreamMute(AudioManager.STREAM_RING))
            assertTrue(audio.isStreamMute(AudioManager.STREAM_NOTIFICATION))
            assertFalse(audio.isStreamMute(AudioManager.STREAM_MUSIC))
            assertFalse(audio.isStreamMute(AudioManager.STREAM_ALARM))
            assertEquals(NotificationManager.INTERRUPTION_FILTER_ALL,policy.currentInterruptionFilter)
            app.cycleSound()
            assertEquals(AudioManager.RINGER_MODE_NORMAL,audio.ringerMode)
            assertFalse(audio.isStreamMute(AudioManager.STREAM_RING))
            assertFalse(audio.isStreamMute(AudioManager.STREAM_NOTIFICATION))
            assertEquals(NotificationManager.INTERRUPTION_FILTER_ALL,policy.currentInterruptionFilter)
        }
    }
    @Test fun migrateAssistant() {
        for(press in Press.entries) {
            app.prefs.edit().putString(press.name,"GEMINI").apply()
            assertEquals(Shortcut.ASSISTANT,app.read(press))
        }
    }
    @Test fun keepSeparateNotificationMute()=runBlocking {
        Shadows.shadowOf(policy).setNotificationPolicyAccessGranted(true)
        policy.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
        Shadows.shadowOf(policy).setNotificationPolicyAccessGranted(false)
        audio.ringerMode=AudioManager.RINGER_MODE_NORMAL
        audio.adjustStreamVolume(AudioManager.STREAM_NOTIFICATION,AudioManager.ADJUST_MUTE,0)
        repeat(3) { app.cycleSound() }
        assertTrue(audio.isStreamMute(AudioManager.STREAM_NOTIFICATION))
        assertFalse(audio.isStreamMute(AudioManager.STREAM_RING))
    }
    @Test fun leaveDndAlone()=runBlocking {
        audio.ringerMode=AudioManager.RINGER_MODE_NORMAL
        Shadows.shadowOf(policy).setNotificationPolicyAccessGranted(true)
        policy.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
        Shadows.shadowOf(policy).setNotificationPolicyAccessGranted(false)
        app.cycleSound()
        assertEquals(NotificationManager.INTERRUPTION_FILTER_PRIORITY,policy.currentInterruptionFilter)
        assertEquals(AudioManager.RINGER_MODE_NORMAL,audio.ringerMode)
        assertFalse(audio.isStreamMute(AudioManager.STREAM_RING))
    }
    @Test fun cameraNeverUsesSnapchat() {
        val action=Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
        fun candidate(id:String,system:Boolean) = ResolveInfo().apply {
            isDefault=true
            activityInfo=ActivityInfo().apply {
                packageName=id
                name="$id.CameraActivity"
                exported=true
                enabled=true
                applicationInfo=ApplicationInfo().apply {
                    packageName=id
                    if(system) flags=ApplicationInfo.FLAG_SYSTEM
                }
            }
        }
        val pm=Shadows.shadowOf(app.packageManager)
        pm.addResolveInfoForIntent(action,candidate("com.snapchat.android",false))
        assertNull(app.cameraIntent())
        pm.addResolveInfoForIntent(action,candidate("com.nothing.camera",true))
        assertEquals("com.nothing.camera",app.cameraIntent()?.component?.packageName)
        assertNull(app.cameraIntent(true))
    }
    @Test fun mappingControlsDoubleWindow() {
        val presses=mutableListOf<Press>()
        fun pair() {
            val engine=app.engine { presses.add(it) }
            engine.input(true,100)
            engine.input(false,155)
            engine.input(true,210)
            engine.input(false,290)
            engine.advance(800)
        }
        app.prefs.edit().putString("SINGLE","SOUND").putString("DOUBLE","NONE").apply()
        pair()
        assertEquals(listOf(Press.SINGLE,Press.SINGLE),presses)
        presses.clear()
        app.prefs.edit().putString("DOUBLE","SCREENSHOT").apply()
        pair()
        assertEquals(listOf(Press.DOUBLE),presses)
    }
}
