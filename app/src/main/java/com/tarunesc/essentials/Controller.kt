package com.tarunesc.essentials

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.hardware.camera2.*
import android.media.AudioManager
import android.os.*
import android.provider.MediaStore
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import androidx.compose.runtime.*

val Context.prefs get() = getSharedPreferences("essentials", Context.MODE_PRIVATE)
val Context.cameraGranted get() = checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
val Context.soundGranted get() = getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted
val Context.spaceIntent get() = packageManager.getLaunchIntentForPackage("com.nothing.ntessentialspace")
val Context.detected get() = Phone.detect(Build.MANUFACTURER + Build.BRAND, Build.MODEL, Build.DEVICE)
fun Context.message(text: String) = Toast.makeText(this,text,Toast.LENGTH_SHORT).show()
fun Context.read(p: Press) = Shortcut.entries.find { it.name == prefs.getString(p.name,null) && it.allowed(p) } ?: Shortcut.NONE
fun Context.appLabel(p: Press) = prefs.getString("label$p",null) ?: "Choose an app"
fun Context.launch(intent: Intent?) {
    if (intent == null) { message("This app is unavailable"); return }
    try { startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    catch (_: Exception) { message("Could not open this app") }
}
fun Context.engine(emit: (Press)->Unit) = GestureEngine(prefs.getInt("double",300).toLong(),prefs.getInt("hold",500).toLong(),emit)

object Status {
    var service by mutableStateOf<KeyService?>(null)
    var last by mutableStateOf("Waiting for the Essential Key")
    var gesture by mutableStateOf("No gesture yet")
    var count by mutableIntStateOf(0)
    var source by mutableStateOf("")
}

class KeyService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private var engine: GestureEngine? = null
    private var consuming = false
    private val tick = Runnable { engine?.advance(SystemClock.uptimeMillis()) }
    private val update = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> reset() }
    private fun reset() {
        handler.removeCallbacks(tick)
        engine = engine { press ->
            Status.gesture = press.title
            if (prefs.getBoolean("enabled",false)) execute(press)
        }
    }
    override fun onServiceConnected() {
        super.onServiceConnected()
        prepareTorch()
        reset()
        prefs.registerOnSharedPreferenceChangeListener(update)
        Status.service = this
    }
    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        prefs.unregisterOnSharedPreferenceChangeListener(update)
        if (Status.service === this) Status.service = null
        super.onDestroy()
    }
    override fun onInterrupt() { reset() }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (detected == null || event.scanCode != 250 || event.device?.isExternal == true ||
            event.action !in listOf(KeyEvent.ACTION_DOWN,KeyEvent.ACTION_UP)) return false
        if (prefs.getBoolean("bridge",false) && (prefs.getBoolean("fallback",false) || !getSystemService(PowerManager::class.java).isInteractive)) return false
        val down = event.action == KeyEvent.ACTION_DOWN
        if (event.repeatCount > 0) return consuming
        if (down) consuming = prefs.getBoolean("enabled",false) && Press.entries.any { read(it) != Shortcut.NONE }
        val result = consuming
        if (event.isCanceled) reset() else receive(down,event.eventTime,"Android · key ${event.keyCode}")
        if (!down) consuming = false
        return result
    }

    fun receive(down: Boolean,time: Long,origin: String) {
        Status.source = origin
        Status.count++
        Status.last = if (down) "DOWN" else "UP"
        handler.removeCallbacks(tick)
        engine?.input(down,time)
        engine?.deadline?.let { handler.postAtTime(tick,it) }
    }
}

class OffReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (context.detected == null || intent.action != "com.tarunesc.essentials.OFF_KEY" ||
            !context.prefs.getBoolean("bridge",false) || !context.prefs.getBoolean("enabled",false) ||
            (context.getSystemService(PowerManager::class.java).isInteractive && !context.prefs.getBoolean("fallback",false))) return
        val edge = intent.getStringExtra("edge")
        if (edge == "DOWN" || edge == "UP") Status.service?.receive(edge=="DOWN",SystemClock.uptimeMillis(),"ADB helper")
    }
}

private object Torch {
    var active = false
    var id: String? = null
    private var ready = false
    fun prepare(context: Context) {
        if (ready || !context.cameraGranted) return
        val cm = context.applicationContext.getSystemService(CameraManager::class.java)
        id = cm.cameraIdList.firstOrNull {
            val info = cm.getCameraCharacteristics(it)
            info[CameraCharacteristics.FLASH_INFO_AVAILABLE] == true &&
            info[CameraCharacteristics.LENS_FACING] == CameraCharacteristics.LENS_FACING_BACK
        } ?: return
        cm.registerTorchCallback(object: CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                if (cameraId == id) active = enabled
            }
            override fun onTorchModeUnavailable(cameraId: String) { if (cameraId == id) active = false }
        }, Handler(Looper.getMainLooper()))
        ready = true
    }
    fun toggle(context: Context) {
        prepare(context)
        val camera = id ?: return context.message("No rear flashlight available")
        val target = !active
        context.getSystemService(CameraManager::class.java).setTorchMode(camera,target)
        active = target
    }
}
fun Context.prepareTorch() { runCatching { Torch.prepare(this) } }

fun Context.execute(press: Press) {
    val action = read(press)
    if (action == Shortcut.NONE) return
    val locked = getSystemService(KeyguardManager::class.java).isKeyguardLocked || !getSystemService(PowerManager::class.java).isInteractive
    if (locked && action !in listOf(Shortcut.FLASH,Shortcut.SOUND)) {
        message("Unlock your phone to use this shortcut")
        return
    }
    if (prefs.getBoolean("haptic",true)) runCatching {
        getSystemService(VibratorManager::class.java).defaultVibrator.vibrate(
            VibrationEffect.createPredefined(if (press == Press.HOLD) VibrationEffect.EFFECT_HEAVY_CLICK else VibrationEffect.EFFECT_CLICK))
    }
    try {
        when(action) {
            Shortcut.NONE -> Unit
            Shortcut.CAMERA -> launch(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
            Shortcut.SPACE -> launch(spaceIntent)
            Shortcut.APP -> {
                val component = ComponentName.unflattenFromString(prefs.getString("app$press","").orEmpty())
                launch(component?.let { Intent.makeMainActivity(it) })
            }
            Shortcut.POWER -> if (Status.service?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG) != true)
                message("Power menu unavailable. Check Accessibility.")
            Shortcut.FLASH -> if (cameraGranted) Torch.toggle(this) else message("Grant camera access in Settings")
            Shortcut.QR -> if (cameraGranted) launch(Intent(this,ScannerActivity::class.java)) else message("Grant camera access in Settings")
            Shortcut.SOUND -> {
                if (!soundGranted) return message("Allow Do Not Disturb access in Settings")
                val audio = getSystemService(AudioManager::class.java)
                audio.ringerMode = when(audio.ringerMode) {
                    AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_SILENT
                    AudioManager.RINGER_MODE_SILENT -> AudioManager.RINGER_MODE_VIBRATE
                    else -> AudioManager.RINGER_MODE_NORMAL
                }
                message(when(audio.ringerMode) {
                    AudioManager.RINGER_MODE_NORMAL -> "Ring"
                    AudioManager.RINGER_MODE_SILENT -> "Mute"
                    else -> "Vibrate"
                })
            }
        }
    } catch (_: Exception) { message("Unable to run ${action.title}. Check permissions and device availability.") }
}
