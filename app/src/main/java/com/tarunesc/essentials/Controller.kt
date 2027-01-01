package com.tarunesc.essentials

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.hardware.camera2.*
import android.os.*
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import androidx.compose.runtime.*

val Context.prefs get() = getSharedPreferences("essentials", Context.MODE_PRIVATE)
val Context.cameraGranted get() = checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
val Context.spaceIntent get() = packageManager.getLaunchIntentForPackage("com.nothing.ntessentialspace")
val Context.detected get() = Phone.detect(Build.MANUFACTURER + Build.BRAND, Build.MODEL, Build.DEVICE)
fun Context.message(text: String) = Toast.makeText(this,text,Toast.LENGTH_SHORT).show()
fun Context.read(p: Press):Shortcut {
    val saved=prefs.getString(p.name,null)
    if(saved=="GEMINI") return Shortcut.ASSISTANT
    return Shortcut.entries.find { it.name==saved && it.allowed(p) } ?: Shortcut.NONE
}
fun Context.appLabel(p: Press) = prefs.getString("label$p",null) ?: "Choose an app"
fun Context.launch(intent: Intent?) {
    if (intent == null) { message("This app is unavailable"); return }
    try { startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    catch (_: Exception) { message("Could not open this app") }
}
fun Context.engine(emit: (Press)->Unit) = GestureEngine(prefs.getInt("double",300).toLong(),prefs.getInt("hold",500).toLong(),read(Press.DOUBLE)!=Shortcut.NONE,emit)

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
    private var assisted=false
    private var physical=false
    private val wake by lazy { getSystemService(PowerManager::class.java)
        .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"Essentials:gesture").apply { setReferenceCounted(false) } }
    private val update = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if(key=="enabled" || key=="screenOff") Bridge.updateWatch()
        if(key=="enabled" || key=="double" || key=="hold" || key=="screenOff" || Press.entries.any { it.name==key }) reset()
    }
    private fun reset() {
        handler.removeCallbacks(tick)
        assisted=false
        physical=false
        consuming=false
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
        Bridge.updateWatch()
    }
    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        prefs.unregisterOnSharedPreferenceChangeListener(update)
        if (Status.service === this) Status.service = null
        Bridge.updateWatch()
        if(wake.isHeld) wake.release()
        super.onDestroy()
    }
    override fun onInterrupt() { reset() }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (detected == null || event.scanCode != 250 || event.device?.isExternal == true ||
            event.action !in listOf(KeyEvent.ACTION_DOWN,KeyEvent.ACTION_UP)) return false
        val down = event.action == KeyEvent.ACTION_DOWN
        if (event.repeatCount > 0 || assisted) return consuming || assisted
        if(!physical && Bridge.listening && !getSystemService(PowerManager::class.java).isInteractive)
            return Bridge.changed.isNotEmpty() || Press.entries.any { read(it)!=Shortcut.NONE }
        if (down) {
            physical=true
            consuming=prefs.getBoolean("enabled",false) && (Bridge.changed.isNotEmpty() || Press.entries.any { read(it)!=Shortcut.NONE })
        } else if(!physical) return false
        val result=consuming
        if (event.isCanceled) reset() else receive(down,event.eventTime,"Android · key ${event.keyCode}")
        if (!down) { consuming=false; physical=false }
        return result
    }

    fun cancelHelper() {
        if(assisted || Status.source=="Wireless ADB" && !physical) reset()
    }

    fun fromHelper(down:Boolean,time:Long) {
        if(physical || !prefs.getBoolean("enabled",false)) return
        if(down) {
            if(assisted || getSystemService(PowerManager::class.java).isInteractive) return
            assisted=true
        } else if(!assisted) return
        receive(down,time,"Wireless ADB")
        if(!down) assisted=false
    }

    private fun receive(down: Boolean,time: Long,origin: String) {
        if(!getSystemService(PowerManager::class.java).isInteractive) wake.acquire(if(down) 1500L else 800L)
        Status.source = origin
        Status.count++
        Status.last = if (down) "DOWN" else "UP"
        handler.removeCallbacks(tick)
        engine?.input(down,time)
        engine?.deadline?.let { handler.postAtTime(tick,it) }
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

fun Context.execute(press: Press,afterUnlock:Boolean=false) {
    val action=read(press)
    if(action==Shortcut.NONE) return
    val locked=getSystemService(KeyguardManager::class.java).isKeyguardLocked || !getSystemService(PowerManager::class.java).isInteractive
    if(!afterUnlock) runCatching { vibrateKey(press==Press.HOLD) }
    try {
        if(locked && action !in listOf(Shortcut.FLASH,Shortcut.SOUND)) {
            if(afterUnlock || action in listOf(Shortcut.SCREENSHOT,Shortcut.CIRCLE,Shortcut.POWER)) {
                message("Unlock your phone to use this shortcut")
                return
            }
            if(action==Shortcut.CAMERA) cameraIntent(true)?.let { launch(it); return }
            launch(Intent(this,UnlockActivity::class.java).putExtra("press",press.name).putExtra("shortcut",action.name))
            return
        }
        when(action) {
            Shortcut.NONE -> Unit
            Shortcut.CAMERA -> cameraIntent()?.let { launch(it) } ?: message("No built-in camera found")
            Shortcut.SPACE -> launch(spaceIntent)
            Shortcut.APP -> {
                val component=ComponentName.unflattenFromString(prefs.getString("app$press","").orEmpty())
                launch(component?.let { Intent.makeMainActivity(it) })
            }
            Shortcut.POWER,Shortcut.SCREENSHOT -> {
                val id=if(action==Shortcut.POWER) AccessibilityService.GLOBAL_ACTION_POWER_DIALOG else AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT
                if(Status.service?.performGlobalAction(id)!=true) message("${action.title} unavailable. Check Accessibility.")
            }
            Shortcut.CIRCLE -> Status.service?.circle() ?: message("Connect Accessibility for Circle to Search")
            Shortcut.ASSISTANT -> openAssistant()
            Shortcut.FLASH -> if(cameraGranted) Torch.toggle(this) else message("Grant camera access in Settings")
            Shortcut.QR -> launch(Intent(this,ScannerActivity::class.java))
            Shortcut.SOUND -> SoundQueue.cycle(applicationContext)
        }
    } catch (_: Exception) { message("Unable to run ${action.title}. Check permissions and device availability.") }
}
