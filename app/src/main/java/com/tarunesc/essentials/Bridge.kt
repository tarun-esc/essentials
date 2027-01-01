package com.tarunesc.essentials

import android.app.Application
import android.content.*
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.*
import androidx.compose.runtime.*
import kotlinx.coroutines.*

class EssentialsApp:Application() {
    override fun onCreate() {
        super.onCreate()
        Bridge.init(this)
    }
}

internal fun Context.systemPackage(name:String):ApplicationInfo? = runCatching {
    packageManager.getApplicationInfo(name,PackageManager.MATCH_DISABLED_COMPONENTS)
}.getOrNull()?.takeIf { it.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)!=0 }

internal object Bridge {
    private lateinit var app:Application
    private val main=Handler(Looper.getMainLooper())
    private val scope=CoroutineScope(Dispatchers.Main.immediate+SupervisorJob())
    private var client:AdbLocal?=null
    private var discovery:Discovery?=null
    private var watching:Job?=null
    private var monitor:Job?=null
    private var timeout:Job?=null
    private var visible=false
    private var awaitingConnect=false
    private var replyPort:Int?=null
    private var generation=0
    var ready by mutableStateOf(false)
        private set
    var paired by mutableStateOf(false)
        private set
    var busy by mutableStateOf(false)
        private set
    var changing by mutableStateOf(false)
        private set
    var listening by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set
    var changed by mutableStateOf(emptySet<String>())
        private set
    var pairPort by mutableStateOf<Int?>(null)
        private set
    var connectPort by mutableStateOf<Int?>(null)
        private set
    var notice by mutableStateOf("")
        private set
    var waiting by mutableStateOf(false)
        private set

    val status get()=when {
        ready -> "Wireless ADB connected"
        busy -> "Connecting…"
        paired -> "Paired · Tap to reconnect"
        else -> "Essential Space and screen-off controls"
    }
    fun canManage()=app.getSystemService(UserManager::class.java).isSystemUser &&
        app.detected!=null && spacePackages.any { app.systemPackage(it)!=null }

    fun init(application:Application) {
        app=application
        changed=app.prefs.getStringSet("spaceChanges",null).orEmpty().intersect(spacePackages.toSet())
        paired=app.prefs.getBoolean("adbPaired",false)
    }
    fun show() {
        visible=true
        if(!ready && paired) discover()
    }
    fun hide() {
        visible=false
        stopWaiting()
        if(!awaitingConnect) stopDiscovery()
    }
    private fun discover() {
        if(discovery!=null) return
        discovery=Discovery(app) { pairing,port ->
            if(pairing) {
                pairPort=port
                if(waiting) updateNotification()
            } else {
                connectPort=port
                if(awaitingConnect && port!=null && !busy) connect(port)
            }
        }.also { it.start() }
    }
    private fun stopDiscovery() {
        discovery?.close()
        discovery=null
        pairPort=null
        connectPort=null
    }
    private fun updateNotification() {
        replyPort=pairPort
        PairReply.show(app,replyPort)
    }
    fun waitForCode() {
        if(ready || busy || !visible) return
        stopWaiting()
        waiting=true
        discover()
        updateNotification()
        timeout=scope.launch {
            delay(120000)
            stopWaiting()
            notice="Pairing timed out. Open a new pairing code and try again."
        }
    }
    private fun stopWaiting() {
        timeout?.cancel()
        timeout=null
        if(waiting) PairReply.cancel(app)
        waiting=false
        replyPort=null
    }
    fun reply(port:Int,code:String) {
        if(!visible || !waiting || port!=replyPort || port!=pairPort) return
        if(!validCode(code)) { updateNotification(); return }
        pair(port,code)
    }
    fun pair(port:Int,code:String) {
        if(!visible || busy || ready || !validCode(code) || port !in 1024..65535) return
        stopWaiting()
        busy=true
        notice="Pairing with this phone…"
        scope.launch {
            try {
                withTimeout(15000) {
                    runInterruptible(Dispatchers.IO) {
                        val local=AdbLocal(PairingKeys.load(app))
                        try { local.pair(port,code) } finally { local.close() }
                    }
                }
                paired=true
                app.prefs.edit().putBoolean("adbPaired",true).apply()
                notice="Paired. Looking for the connection port…"
                app.message("Paired. Return to Essentials.")
                awaitingConnect=true
            } catch (_:Exception) {
                notice="Pairing failed. Open a fresh code and check the pairing port."
                app.message(notice)
            } catch (_:LinkageError) {
                notice="This Android build doesn’t support the pairing library."
            } finally { busy=false }
            if(awaitingConnect) {
                discover()
                val found=connectPort
                if(found!=null) connect(found)
                else {
                    delay(9000)
                    if(awaitingConnect) {
                        awaitingConnect=false
                        notice="Paired. Enter the port from IP address & port to connect."
                        if(!visible) stopDiscovery()
                    }
                }
            }
        }
    }
    fun connect(port:Int) {
        if(!paired || busy || ready || port !in 1024..65535) return
        stopWaiting()
        awaitingConnect=false
        busy=true
        notice="Connecting on this phone…"
        scope.launch {
            var local:AdbLocal?=null
            try {
                val session=withContext(Dispatchers.IO) { AdbLocal(PairingKeys.load(app)) }
                local=session
                withTimeout(15000) { session.connect(port) }
                client=session
                ready=true
                notice=""
                stopDiscovery()
                updateWatch()
                monitor=scope.launch {
                    while(client===session) {
                        delay(4000)
                        if(!withContext(Dispatchers.IO) { runCatching { session.connected }.getOrDefault(false) } &&
                            client===session) {
                            disconnect("Connection lost. Check Wireless debugging and reconnect.")
                            break
                        }
                    }
                }
            } catch (_:Exception) {
                notice="Couldn’t connect. Check Wireless debugging and the connection port, or pair again."
            } catch (_:LinkageError) {
                notice="Wireless ADB isn’t available on this build."
            } finally {
                busy=false
                if(!ready) {
                    local?.let { scope.launch(Dispatchers.IO) { it.close() } }
                    if(!visible) stopDiscovery()
                }
            }
        }
    }
    fun disconnect(reason:String="Disconnected. Package changes remain in effect.") {
        monitor?.cancel()
        monitor=null
        val previous=client
        client=null
        ready=false
        notice=reason
        updateWatch()
        scope.launch(Dispatchers.IO) { previous?.close() }
        if(visible) discover()
    }
    fun updateWatch() {
        generation++
        val id=generation
        watching?.cancel()
        watching=null
        listening=false
        failed=false
        Status.service?.cancelHelper()
        val session=client ?: return
        if(Status.service==null || app.detected==null || !app.prefs.getBoolean("enabled",false) ||
            !app.prefs.getBoolean("screenOff",false)) return
        watching=scope.launch {
            try {
                session.watch({ main.post { if(id==generation) listening=true } }) { down,time ->
                    main.post { if(id==generation && listening) Status.service?.fromHelper(down,time) }
                }
            } catch (_:Exception) {
            } finally {
                if(id==generation) {
                    listening=false
                    failed=true
                    Status.service?.cancelHelper()
                }
            }
        }
    }
    suspend fun internalSound(mode:RingState):Boolean {
        val session=client ?: return false
        return try {
            if(mode==RingState.MUTE && !session.silentAllowed()) return false
            val policy=app.getSystemService(android.app.NotificationManager::class.java)
            if(client!==session || policy.currentInterruptionFilter!=android.app.NotificationManager.INTERRUPTION_FILTER_ALL) return false
            session.applyInternalMode(mode)
            true
        } catch (_:Exception) { false }
    }
    fun disabledPackages():Set<String> = spacePackages.filter { app.systemPackage(it)?.enabled==false }.toSet()

    fun setDisabled(disable:Boolean,recover:Boolean=false) {
        if(changing) return
        val session=client ?: return app.message("Connect Wireless ADB first")
        if(!canManage()) return app.message("No supported Nothing apps in this profile")
        changing=true
        scope.launch {
            try {
                val enabled=spacePackages.filter { app.systemPackage(it)?.enabled==true }.toSet()
                val restoreList=if(recover && !disable && changed.isEmpty()) disabledPackages() else changed
                val targets=spaceTargets(disable,enabled,restoreList)
                var errors=false
                for(name in targets) {
                    val alreadyRestored=!disable && name in enabled
                    val success=alreadyRestored || runCatching { session.setSpace(name,!disable) }.getOrDefault(false)
                    val actual=app.systemPackage(name)?.enabled
                    if(success || actual==!disable) {
                        changed=if(disable) changed+name else changed-name
                        val snapshot=changed
                        if(!withContext(Dispatchers.IO) { app.prefs.edit().putStringSet("spaceChanges",snapshot).commit() }) errors=true
                    } else errors=true
                }
                notice=when {
                    errors -> "Some changes failed. Check both Nothing apps in Android Settings."
                    !disable -> "The selected Nothing apps are enabled."
                    targets.isEmpty() -> "No active Essential Space apps found."
                    else -> "Essential Space is off. Enable it here before uninstalling."
                }
                app.message(notice)
            } finally { changing=false }
        }
    }
}
