package com.tarunesc.essentials

import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

@Composable internal fun Advanced(app:MainActivity,connected:Boolean,enabled:Boolean,helper:Boolean,
    put:(String,Boolean)->Unit,confirm:(String)->Unit,access:()->Unit) {
    DisposableEffect(Unit) {
        Bridge.show()
        onDispose { Bridge.hide() }
    }
    val disabled=Bridge.changed.isNotEmpty()
    val ready=Bridge.ready
    val recovery=ready && !disabled && !Bridge.changing && Bridge.canManage() && Bridge.disabledPackages().isNotEmpty()
    Heading("Advanced controls")
    Caption(if(ready) "Connected to this phone over Wireless ADB." else
        "Optional. Your regular shortcuts work without Wireless ADB.")
    if(Bridge.notice.isNotBlank()) {
        Spacer(Modifier.height(12.dp))
        Caption(Bridge.notice)
    }
    Section("Essential Key")
    Group {
        Toggle("Key remapping",when {
            !connected -> "Tap to enable Accessibility"
            !enabled -> "Paused · Your shortcuts are saved"
            else -> "Use your custom shortcuts"
        },connected && enabled) { on ->
            put("enabled",on)
            if(on && !connected) access()
        }
        Toggle("Screen-off detection",when {
            !ready -> if(helper) "Paused · Reconnect below" else "Connect Wireless ADB below"
            !connected || !enabled -> "Turn on key remapping first"
            Bridge.failed -> "Input unavailable · Toggle off to retry"
            Bridge.listening -> "Listening for the Essential Key"
            helper -> "Starting…"
            else -> "Experimental · Keep Wi-Fi connected"
        },helper) { on ->
            when {
                !on -> put("screenOff",false)
                !ready -> app.message("Set up Wireless ADB below")
                !connected || !enabled -> app.message("Enable key remapping first")
                else -> confirm("Screen-off detection")
            }
        }
        Tile(if(disabled) "Enable Essential Space" else "Disable Essential Space",when {
            Bridge.changing -> "Applying changes…"
            disabled -> "Restore before uninstalling Essentials"
            !ready -> "Needs Wireless ADB"
            else -> "Also turns off Essential Recorder"
        },R.drawable.ic_layers_2,!Bridge.changing) {
            when {
                !ready -> app.message("Connect Wireless ADB below")
                !Bridge.canManage() -> app.message("Supported Nothing apps and owner profile required")
                else -> confirm(if(disabled) "Restore Essential Space?" else "Disable Essential Space?")
            }
        }
        if(recovery) Tile("Enable disabled Nothing apps","Review changes from outside Essentials",R.drawable.ic_rotate_ccw) {
            confirm("Enable previously disabled apps?")
        }
    }
    Section("Wireless ADB")
    if(ready) {
        Group {
            Tile("Disconnect","Stop screen-off detection",R.drawable.ic_unplug,!Bridge.changing) { Bridge.disconnect() }
        }
        Spacer(Modifier.height(14.dp))
        Caption("Disconnecting leaves Essential Space as it is. Reconnect after a restart. To revoke access, forget Essentials in Wireless debugging.")
    } else {
        PairControls(app)
    }
}

@Composable private fun PairControls(app:MainActivity) {
    var manual by remember { mutableStateOf(false) }
    var again by remember { mutableStateOf(false) }
    var code by remember { mutableStateOf("") }
    var pair by remember(Bridge.pairPort) { mutableStateOf(Bridge.pairPort?.toString().orEmpty()) }
    var port by remember(Bridge.connectPort) { mutableStateOf(Bridge.connectPort?.toString().orEmpty()) }
    fun options() {
        val direct=Intent("android.settings.WIRELESS_DEBUGGING_SETTINGS")
        if(direct.resolveActivity(app.packageManager)!=null &&
            runCatching { app.startActivity(direct) }.isSuccess) return
        if(runCatching { app.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) }.isFailure) {
            app.message("Enable Developer options first")
            app.launch(Intent(Settings.ACTION_DEVICE_INFO_SETTINGS))
        }
    }
    fun start(allow:Boolean) {
        if(allow) Bridge.waitForCode() else {
            manual=true
            app.message("Use manual pairing with Settings in split screen")
        }
        options()
    }
    val request=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { start(it) }
    LaunchedEffect(Bridge.busy) {
        if(Bridge.busy) {
            code=""
            again=false
        }
    }
    if(Bridge.busy) {
        LinearProgressIndicator(Modifier.fillMaxWidth())
        return
    }
    if(Bridge.paired && !again) {
        Caption("Turn on Wireless debugging. Use the port after the colon on its main screen if automatic discovery misses it.")
        Digits("Connection port",port) { port=it }
        Primary("Connect") {
            val number=validPort(port)
            if(number==null) app.message("Enter the port from IP address & port") else Bridge.connect(number)
        }
        TextButton(onClick={options()}) { Text("Developer options") }
        TextButton(onClick={again=true}) { Text("Pair again") }
        return
    }
    Caption("Pairing gives Essentials Android shell access on this phone. Use trusted Wi-Fi. You can revoke access in Wireless debugging.")
    Spacer(Modifier.height(12.dp))
    Caption("1   Enable Developer options by tapping Build number seven times in About phone.")
    Spacer(Modifier.height(8.dp))
    TextButton(onClick={app.launch(Intent(Settings.ACTION_DEVICE_INFO_SETTINGS))},contentPadding=PaddingValues(0.dp)) {
        Text("Open About phone")
    }
    Caption("2   Turn on Wireless debugging and choose Pair device with pairing code.")
    Spacer(Modifier.height(8.dp))
    Caption("3   Keep the code open. Pull down the Essentials notification, tap Enter code and send the six digits.")
    Spacer(Modifier.height(18.dp))
    Primary(if(Bridge.waiting) "Reopen Developer options" else "Start pairing") {
        if(Build.VERSION.SDK_INT>=33 && !app.getSystemService(NotificationManager::class.java).areNotificationsEnabled())
            request.launch(Manifest.permission.POST_NOTIFICATIONS)
        else start(app.getSystemService(NotificationManager::class.java).areNotificationsEnabled())
    }
    TextButton(onClick={manual=!manual}) {
        Text(if(manual) "Hide manual pairing" else "Pair manually in split screen")
    }
    if(manual) {
        Caption("Keep Essentials and Wireless debugging open side by side. Use the port in the pairing pop-up and its six-digit code.")
        Digits("Pairing port",pair) { pair=it }
        Digits("Pairing code",code,true) { code=it }
        Primary("Pair this phone") {
            val number=validPort(pair)
            if(number==null || !validCode(code)) app.message("Check the pairing port and six digits")
            else {
                Bridge.pair(number,code)
                code=""
                again=false
            }
        }
    }
    if(Bridge.paired) TextButton(onClick={again=false}) { Text("Back to connection") }
}

@Composable private fun Digits(label:String,value:String,secret:Boolean=false,edit:(String)->Unit) {
    OutlinedTextField(value,{ input ->
        edit(input.filter { it in '0'..'9' }.take(if(secret) 6 else 5))
    },label={Text(label)},keyboardOptions=KeyboardOptions(keyboardType=if(secret) KeyboardType.NumberPassword else KeyboardType.Number),
        singleLine=true,visualTransformation=if(secret) PasswordVisualTransformation() else VisualTransformation.None,
        modifier=Modifier.fillMaxWidth().padding(vertical=12.dp),shape=RoundedCornerShape(16.dp))
}

@Composable internal fun Tutorial(access:()->Unit,info:()->Unit) {
    var advanced by remember { mutableStateOf(false) }
    Heading("Setup guide")
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        listOf("Basics","Wireless ADB").forEachIndexed { i,name ->
            SegmentedButton(shape=SegmentedButtonDefaults.itemShape(i,2),selected=advanced==(i==1),
                onClick={advanced=i==1}) { Text(name) }
        }
    }
    if(!advanced) {
        Section("01   Connect your key")
        Caption("Open Accessibility, choose Essentials under downloaded apps and turn it on. The service filters hardware keys and runs your chosen actions. It can perform the Circle to Search gesture but cannot read screen content.")
        Spacer(Modifier.height(12.dp))
        Group {
            Tile("Open Accessibility",if(Status.service!=null) "Connected" else "Choose Essentials",R.drawable.ic_accessibility) { access() }
            Tile("App info","If Android restricts access",R.drawable.ic_shield_check) { info() }
        }
        Spacer(Modifier.height(12.dp))
        Caption("If Android blocks the switch, only proceed if you trust this build. In App info tap ⋮ → Allow restricted settings, verify your identity and return to Accessibility.")
        Section("02   Choose a shortcut")
        Caption("On the home screen, select a press and pick an action. Choose None for double press to run every single tap immediately. Allow Camera when prompted for the flashlight. QR scanning uses Google Play services.")
        Section("03   Try it")
        Caption("Open Test your key and press the physical button. Check the event count. The on-screen key also tests shortcuts without Accessibility. Adjust timing and vibration in Settings.")
        Section("Sound and assistant")
        Caption("Single press can cycle Ring → Vibrate → Mute. Existing Do Not Disturb stays untouched. Standard mute silences ringtone and notification audio. Some phones may still vibrate. Wireless ADB can enable full silent mode on supported firmware.")
        Spacer(Modifier.height(10.dp))
        Caption("Google Assistant uses your phone’s voice assistant. Google may open Gemini. Circle to Search needs a visible navigation bar in portrait.")
        Section("Pause or remove")
        Caption("Pause remapping at the top of Home. Before uninstalling, restore Essential Space in Advanced controls, disconnect Wireless ADB and turn off Accessibility.")
    } else {
        Section("01   Prepare this phone")
        Caption("Optional for regular shortcuts. Pairing grants powerful Android shell access. Join trusted Wi-Fi. In About phone → Software info, tap Build number seven times and enter your PIN if asked.")
        Section("02   Pair without a computer")
        Caption("Open Advanced controls → Start pairing. Allow the pairing notification. Under Developer options open Wireless debugging, enable it and tap Pair device with pairing code. Keep the code on screen.")
        Spacer(Modifier.height(10.dp))
        Caption("Pull down the notification shade. Confirm the port matches, tap Enter code and send the six digits. Return to Essentials. Never share the code.")
        Section("03   If pairing stalls")
        Caption("Use split screen with Settings. Choose Pair manually and enter the pairing pop-up’s port and code. After pairing, Connect uses a different port from IP address & port on the main Wireless debugging screen.")
        Section("04   Choose what changes")
        Caption("Disable Essential Space turns off Nothing’s capture and recorder for the owner. Enable it here before uninstalling. Switch key remapping separately. With both off, the key has no assigned action.")
        Spacer(Modifier.height(10.dp))
        Caption("For screen-off shortcuts keep Accessibility, remapping, Wi-Fi and Wireless debugging on. Try flashlight immediately and again after five minutes. Sleep, battery restrictions or a restart can stop detection. Return here and reconnect. Unlock for personal apps.")
        Section("05   Undo and disconnect")
        Caption("Enable Essential Space, pause remapping, then tap Disconnect. In Wireless debugging, select Essentials under paired devices and tap Forget. Turn Wireless debugging off when finished.")
    }
}
