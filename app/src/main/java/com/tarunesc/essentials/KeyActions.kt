package com.tarunesc.essentials

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.app.*
import android.content.*
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Path
import android.media.AudioManager
import android.os.*
import android.provider.MediaStore
import android.view.ViewConfiguration
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.TextView

import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal fun Context.openAssistant() {
    val google="com.google.android.googlequicksearchbox"
    val choices=listOf(Intent("android.intent.action.VOICE_ASSIST").setPackage(google),
        Intent(Intent.ACTION_ASSIST).setPackage(google),
        Intent("android.intent.action.VOICE_ASSIST"),Intent(Intent.ACTION_ASSIST))
    for(intent in choices) {
        try {
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        } catch (_:ActivityNotFoundException) {
        } catch (_:SecurityException) { }
    }
    message("Choose a digital assistant in Android settings")
    launch(Intent(android.provider.Settings.ACTION_VOICE_INPUT_SETTINGS))
}

internal fun Context.vibrateKey(hold:Boolean=false,level:Int=prefs.getInt("intensity",60)) {
    if(!prefs.getBoolean("haptic",true)) return
    val vibrator=getSystemService(VibratorManager::class.java).defaultVibrator
    if(!vibrator.hasVibrator()) return
    val strength=level.coerceIn(1,100)
    val amplitude=if(vibrator.hasAmplitudeControl()) (strength*255+50)/100 else VibrationEffect.DEFAULT_AMPLITUDE
    val length=if(amplitude==VibrationEffect.DEFAULT_AMPLITUDE) 8L+strength/3 else 23L
    vibrator.vibrate(VibrationEffect.createOneShot(if(hold) length+15 else length,amplitude))
}

internal fun Context.cameraIntent(secure:Boolean=false):Intent? {
    val action=if(secure) MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA_SECURE else MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA
    val intent=Intent(action)
    val candidates=packageManager.queryIntentActivities(intent,PackageManager.MATCH_DEFAULT_ONLY)
        .map { it.activityInfo }.filter { it.exported && it.enabled &&
            it.applicationInfo.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)!=0 }
    val preferred=packageManager.resolveActivity(intent,PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo
    val camera=candidates.firstOrNull { it.packageName=="com.nothing.camera" }
        ?: candidates.firstOrNull { it.packageName==preferred?.packageName && it.name==preferred.name }
        ?: candidates.firstOrNull()
    if(camera!=null) return intent.setClassName(camera.packageName,camera.name)
    if(!secure && systemPackage("com.nothing.camera")?.enabled==true)
        return packageManager.getLaunchIntentForPackage("com.nothing.camera")
    return null
}

internal fun AccessibilityService.circle() {
    val metrics=getSystemService(WindowManager::class.java).currentWindowMetrics
    val nav=metrics.windowInsets.getInsets(WindowInsets.Type.navigationBars())
    val screen=metrics.bounds
    if(nav.bottom<=0 || screen.width()>screen.height()) {
        message("Show the bottom navigation bar in portrait first")
        return
    }
    val path=Path().apply { moveTo(screen.exactCenterX(),screen.bottom-nav.bottom/2f) }
    val duration=maxOf(750L,ViewConfiguration.getLongPressTimeout()+200L)
    val gesture=GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path,0,duration)).build()
    if(!dispatchGesture(gesture,object:AccessibilityService.GestureResultCallback() {
        override fun onCancelled(gestureDescription:GestureDescription?) { message("Navigation gesture interrupted") }
    },null)) message("Couldn’t press the navigation bar")
}

internal object SoundQueue {
    private val scope=CoroutineScope(Dispatchers.Main.immediate+SupervisorJob())
    private val mutex=Mutex()
    fun cycle(context:Context) {
        scope.launch { mutex.withLock { context.cycleSound() } }
    }
}

internal suspend fun Context.cycleSound() {
    val audio=getSystemService(AudioManager::class.java)
    val policy=getSystemService(NotificationManager::class.java)
    fun dndOff()=policy.currentInterruptionFilter==NotificationManager.INTERRUPTION_FILTER_ALL
    if(!dndOff()) return message("Sound unchanged while Do Not Disturb is active")
    val ring=AudioManager.STREAM_RING
    val notification=AudioManager.STREAM_NOTIFICATION
    val saved=getSharedPreferences("sound",Context.MODE_PRIVATE)
    fun state()=when {
        audio.ringerMode==AudioManager.RINGER_MODE_VIBRATE -> RingState.VIBRATE
        audio.ringerMode==AudioManager.RINGER_MODE_SILENT || audio.isStreamMute(ring) -> RingState.MUTE
        else -> RingState.RING
    }
    fun restoreStreams() {
        if(audio.isStreamMute(ring)) audio.adjustStreamVolume(ring,AudioManager.ADJUST_UNMUTE,0)
        if(saved.getBoolean("mutedNotifications",false) && audio.isStreamMute(notification))
            audio.adjustStreamVolume(notification,AudioManager.ADJUST_UNMUTE,0)
        saved.edit().clear().apply()
    }
    var attemptingMute=false
    try {
        val target=nextSound(state())
        when(target) {
            RingState.VIBRATE -> {
                if(saved.getBoolean("mutedRing",false)) restoreStreams()
                audio.ringerMode=AudioManager.RINGER_MODE_VIBRATE
            }
            RingState.MUTE -> {
                if(Bridge.internalSound(target)) delay(100)
                if(!dndOff()) return message("Check your phone’s sound settings")
                if(audio.ringerMode!=AudioManager.RINGER_MODE_SILENT) {
                    attemptingMute=true
                    audio.ringerMode=AudioManager.RINGER_MODE_NORMAL
                    delay(100)
                    check(dndOff() && audio.ringerMode==AudioManager.RINGER_MODE_NORMAL)
                    val notifyMuted=audio.isStreamMute(notification)
                    saved.edit().putBoolean("mutedRing",true).putBoolean("mutedNotifications",!notifyMuted).apply()
                    audio.adjustStreamVolume(ring,AudioManager.ADJUST_MUTE,0)
                    if(!audio.isStreamMute(notification)) audio.adjustStreamVolume(notification,AudioManager.ADJUST_MUTE,0)
                    delay(80)
                    check(audio.isStreamMute(notification) && audio.isStreamMute(ring))
                }
            }
            RingState.RING -> {
                if(audio.ringerMode==AudioManager.RINGER_MODE_SILENT && !Bridge.internalSound(target))
                    audio.ringerMode=AudioManager.RINGER_MODE_NORMAL
                if(dndOff()) restoreStreams()
            }
        }
        delay(45)
        check(state()==target && dndOff())
        message(when(target) {
            RingState.RING -> "Ring"
            RingState.VIBRATE -> "Vibrate"
            RingState.MUTE -> if(audio.ringerMode==AudioManager.RINGER_MODE_SILENT) "Mute" else "Ringtone and notifications muted"
        })
    } catch (e:Exception) {
        if(e is CancellationException) throw e
        if(attemptingMute && dndOff()) runCatching {
            if(saved.getBoolean("mutedRing",false)) restoreStreams()
            audio.ringerMode=AudioManager.RINGER_MODE_VIBRATE
        }
        message(if(attemptingMute) "Mute unavailable. Try Wireless ADB in Advanced controls."
            else "Couldn’t change sound mode. Check your volume settings.")
    }
}

class UnlockActivity : Activity() {
    private val handler=Handler(Looper.getMainLooper())
    private var requested=false
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(TextView(this).apply {
            text="Unlock to run your shortcut"
            textSize=19f
            gravity=android.view.Gravity.CENTER
        })
        handler.postDelayed({ finish() },20000)
    }
    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
    override fun onResume() {
        super.onResume()
        if(requested) return
        requested=true
        val keyguard=getSystemService(KeyguardManager::class.java)
        if(!keyguard.isKeyguardLocked) return complete()
        keyguard.requestDismissKeyguard(this,object:KeyguardManager.KeyguardDismissCallback() {
            override fun onDismissSucceeded()=complete()
            override fun onDismissCancelled()=finish()
            override fun onDismissError()=finish()
        })
    }
    private fun complete() {
        if(isFinishing || isDestroyed) return
        val press=Press.entries.firstOrNull { it.name==intent.getStringExtra("press") }
        val expected=intent.getStringExtra("shortcut")
        finish()
        if(press!=null && read(press).name==expected && prefs.getBoolean("enabled",false) && Status.service!=null)
            execute(press,true)
    }
}
