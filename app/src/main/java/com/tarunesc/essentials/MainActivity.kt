package com.tarunesc.essentials

import android.Manifest
import android.content.*
import android.net.Uri
import android.os.*
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.*

enum class Page { WELCOME, SETUP, HOME, PICK, APPS, SETTINGS, TEST, TIMING }
class MainActivity : ComponentActivity() {
    private var revision by mutableIntStateOf(0)
    override fun onResume() {
        super.onResume()
        revision++
        prepareTorch()
    }
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme=if(isSystemInDarkTheme()) dark else light) {
                Surface(Modifier.fillMaxSize(),color=bg,contentColor=ink) { App(revision) }
            }
        }
    }
    private fun access() = launch(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    private fun sound() = launch(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
    private fun info() = launch(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:$packageName")))

    @Composable private fun App(epoch:Int) {
        var page by rememberSaveable { mutableStateOf(if(prefs.getBoolean("started",false)) Page.HOME else Page.WELCOME) }
        var current by rememberSaveable { mutableStateOf(Press.SINGLE) }
        var dialog by rememberSaveable { mutableStateOf("") }
        val phone=detected
        val connected=Status.service!=null
        val enabled=prefs.getBoolean("enabled",false)
        val cameraPermission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            revision++
            if(granted) prepareTorch() else dialog="Camera permission"
        }
        fun camera() = cameraPermission.launch(Manifest.permission.CAMERA)
        fun back() {
            page=when(page) {
                Page.SETUP -> Page.WELCOME
                Page.APPS -> Page.PICK
                Page.TIMING -> Page.SETTINGS
                else -> Page.HOME
            }
        }
        fun put(key:String,v:Boolean) {
            prefs.edit().putBoolean(key,v).apply()
            revision++
        }
        fun assign(s:Shortcut,component:ComponentName?=null,label:String?=null) {
            if(!s.allowed(current)) return
            prefs.edit().putString(current.name,s.name).putString("app$current",component?.flattenToString())
                .putString("label$current",label).apply()
            revision++
            page=Page.HOME
            if(s in listOf(Shortcut.FLASH,Shortcut.QR) && !cameraGranted) camera()
            if(s==Shortcut.SOUND && !soundGranted) dialog="Sound access"
        }
        BackHandler(page!=Page.HOME && page!=Page.WELCOME) { back() }
        if(dialog.isNotEmpty()) {
            val question=dialog
            AlertDialog(onDismissRequest={dialog=""},containerColor=panel,title={Text(question,color=ink)},
                text={Text(when(question){
                    "Reset shortcuts" -> "All three gestures will be set to None. Your permissions and timing settings will stay the same."
                    "Restore Essential Space" -> "This stops remapping and turns off the Essentials accessibility service. Your shortcuts are saved. Nothing’s original handlers stay installed."
                    "Camera permission" -> "Flashlight and QR scanning need camera permission. You can allow it in App info → Permissions."
                    else -> "Android may change Do Not Disturb when you switch to silent mode. Allow Do Not Disturb access for Essentials to enable the sound cycle."
                },color=muted)},
                confirmButton={TextButton(onClick={
                    dialog=""
                    when(question) {
                        "Reset shortcuts" -> {
                            val edit=prefs.edit()
                            Press.entries.forEach { edit.remove(it.name).remove("app$it").remove("label$it") }
                            edit.apply()
                            revision++
                        }
                        "Restore Essential Space" -> {
                            put("enabled",false); put("bridge",false)
                            Status.service?.disableSelf()
                            page=Page.HOME
                        }
                        "Camera permission" -> info()
                        else -> sound()
                    }
                }) { Text(when(question) {
                    "Reset shortcuts" -> "Reset"
                    "Restore Essential Space" -> "Restore"
                    else -> "Open settings"
                },color=ink) }},dismissButton={TextButton(onClick={dialog=""}){Text("Cancel",color=muted)}})
        }
        Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(horizontal=20.dp)) {
            val root=page==Page.HOME || page==Page.WELCOME
            Row(Modifier.fillMaxWidth().height(60.dp),verticalAlignment=Alignment.CenterVertically) {
                if(root) DotMark() else IconButton(onClick={back()}) { Symbol(R.drawable.ic_arrow_left,"Back") }
                Spacer(Modifier.weight(1f))
                if(page==Page.HOME) IconButton(onClick={page=Page.SETTINGS}) { Symbol(R.drawable.ic_settings_2,"Settings") }
            }
            if(page==Page.APPS) {
                Apps { component,label -> assign(Shortcut.APP,component,label) }
                return@Column
            }
            key(page,epoch) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom=20.dp)) {
                    when(page) {
                        Page.WELCOME -> {
                            Heading("Essentials")
                            Caption("Custom shortcuts for your Essential Key")
                            PhoneArt(phone)
                            Text(phone?.title ?: Build.MODEL,Modifier.fillMaxWidth(),fontSize=24.sp,
                                textAlign=TextAlign.Center,fontFamily=Display,color=ink)
                            Text(if(phone==null) "Unrecognized model · hardware support unknown" else "Device detected",
                                Modifier.fillMaxWidth().padding(top=5.dp),fontSize=14.sp,color=muted,textAlign=TextAlign.Center)
                        }
                        Page.SETUP -> {
                            Heading("Set up your key")
                            Caption("Essentials uses Android Accessibility to recognize single, double and long presses and open the power menu.")
                            Section("Required for the physical key")
                            Group {
                                Tile("Accessibility",if(connected) "Connected" else "Select Essentials and turn it on",R.drawable.ic_accessibility) { access() }
                            }
                            Spacer(Modifier.height(18.dp))
                            Caption("Android gives this service access to hardware key events. Essentials filters for scan code 250, ignores other keys and never reads screen content. Your data stays on this phone.")
                            Section("Only when needed")
                            Group {
                                Tile("Camera","Flashlight and QR scanning", R.drawable.ic_camera,tail={}) { if(!cameraGranted) camera() else info() }
                                Tile("Do Not Disturb","Mute, vibrate and ring", R.drawable.ic_audio_lines,tail={}) { sound() }
                            }
                            Spacer(Modifier.height(14.dp))
                            Caption("You can set up shortcuts first and grant access later.")
                        }
                        Page.HOME -> {
                            Heading("Essential Key")
                            Group {
                                Tile(if(!connected) "Connect your key" else if(enabled) "Remapping on" else "Remapping paused",
                                    if(!connected) "Enable Accessibility" else phone?.title ?: Build.MODEL,
                                    leading={Box(Modifier.size(12.dp).clip(CircleShape).background(if(connected && enabled) Red else muted))},
                                    tail={ if(connected) Switch(enabled,null,colors=SwitchDefaults.colors(checkedTrackColor=Red,checkedThumbColor=Color.White))
                                        else Symbol(R.drawable.ic_chevron_right,color=muted) }) {
                                    if(!connected) { put("enabled",true); access() } else put("enabled",!enabled)
                                }
                            }
                            Section("Gestures")
                            Group {
                                Press.entries.forEach { press ->
                                    val action=read(press)
                                    Tile(press.title,when {
                                        action==Shortcut.APP -> appLabel(press)
                                        action in listOf(Shortcut.FLASH,Shortcut.QR) && !cameraGranted -> action.title+" · Needs camera access"
                                        action==Shortcut.SOUND && !soundGranted -> action.title+" · Needs access"
                                        else -> action.title
                                    },leading={GestureGlyph(press)}) { current=press; page=Page.PICK }
                                }
                            }
                            Section("Diagnostics")
                            Group {
                                Tile("Test your key",if(Status.count==0) "Try shortcuts and check detection" else "${Status.gesture} · ${Status.count} events",R.drawable.ic_activity) { page=Page.TEST }
                            }
                            if(Press.entries.all { read(it)==Shortcut.NONE }) {
                                Spacer(Modifier.height(14.dp))
                                Caption("Choose a gesture to assign your first shortcut. Until then, presses pass through to Nothing OS.")
                            }
                        }
                        Page.PICK -> {
                            Heading(current.title)
                            Demo(current)
                            Spacer(Modifier.height(18.dp))
                            Group {
                                Shortcut.entries.filter { it.allowed(current) }.forEach { s ->
                                    val selected=read(current)==s
                                    val available=s!=Shortcut.SPACE || spaceIntent!=null
                                    Tile(s.title,when {
                                        !available -> "Unavailable on this phone"
                                        s==Shortcut.APP && selected -> appLabel(current)
                                        s==Shortcut.SOUND -> "Cycle through sound modes"
                                        else -> null
                                    },s.icon,available,tail={
                                        RadioButton(selected,null,Modifier.size(24.dp),colors=RadioButtonDefaults.colors(selectedColor=ink,unselectedColor=muted.copy(.6f)))
                                    }) { if(s==Shortcut.APP) page=Page.APPS else assign(s) }
                                }
                            }
                        }
                        Page.SETTINGS -> {
                            Heading("Settings")
                            Group {
                                Toggle("Haptic feedback","Vibrate when a shortcut runs",prefs.getBoolean("haptic",true)){ put("haptic",it) }
                                Tile("Gesture timing", "${prefs.getInt("double",300)} ms double · ${prefs.getInt("hold",500)} ms hold",R.drawable.ic_timer) { page=Page.TIMING }
                                Toggle("Screen-off helper","Requires the ADB helper to be running",prefs.getBoolean("bridge",false)){ put("bridge",it) }
                                if(prefs.getBoolean("bridge",false)) Toggle("Use helper when awake","Only if Android misses key events",prefs.getBoolean("fallback",false)) {put("fallback",it)}
                            }
                            Spacer(Modifier.height(12.dp))
                            Caption("Screen-off detection depends on Nothing OS. If Android blocks presses, use the optional helper in the source download. Only flashlight and sound can run while locked.")
                            Section("Permissions")
                            Group {
                                Tile("Accessibility",if(connected) "Connected" else "Off",R.drawable.ic_accessibility) { access() }
                                Tile("Camera",if(cameraGranted) "Allowed" else "Not allowed",R.drawable.ic_camera) { if(cameraGranted) info() else camera() }
                                Tile("Do Not Disturb",if(soundGranted) "Allowed" else "Not allowed",R.drawable.ic_audio_lines) { sound() }
                            }
                            Section("Defaults")
                            Group {
                                Tile("Restore Essential Space", "Stop intercepting the key", R.drawable.ic_rotate_ccw) { dialog="Restore Essential Space" }
                                Tile("Reset shortcuts",icon=R.drawable.ic_circle_dashed) { dialog="Reset shortcuts" }
                            }
                            Section("About")
                            Group {
                                Tile(phone?.title ?: Build.MODEL,"${Build.MODEL} · Android ${Build.VERSION.RELEASE}",R.drawable.ic_smartphone) { info() }
                                Tile("Essentials ${BuildConfig.VERSION_NAME}","View project on GitHub",R.drawable.ic_github) {
                                    launch(Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/tarun-esc/Essentials")))
                                }
                            }
                        }
                        Page.TEST -> Diagnostics(epoch)
                        Page.TIMING -> {
                            Heading("Gesture timing")
                            Timing("Double press window","double",300,150,550)
                            Timing("Hold duration","hold",500,350,1100)
                        }
                        Page.APPS -> Unit
                    }
                }
            }
            if(page==Page.WELCOME || page==Page.SETUP) {
                Primary(if(page==Page.WELCOME) "Get started" else if(connected) "Continue" else "Continue without access") {
                    if(page==Page.WELCOME) page=Page.SETUP
                    else { put("started",true); put("enabled",true); page=Page.HOME }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }

    @Composable private fun Timing(label:String,key:String,default:Int,min:Int,max:Int) {
        var value by remember { mutableFloatStateOf(prefs.getInt(key,default).toFloat()) }
        Column(Modifier.fillMaxWidth().padding(bottom=14.dp).background(panel,RoundedCornerShape(24.dp)).padding(19.dp)) {
            Text(label,color=ink,fontSize=17.sp)
            Text("${value.toInt()} ms",color=muted)
            Slider(value,{value=it},valueRange=min.toFloat()..max.toFloat(),steps=(max-min)/50-1,
                onValueChangeFinished={prefs.edit().putInt(key,value.toInt()).apply()})
        }
    }
    @Composable private fun Diagnostics(epoch:Int) {
        var simulated by remember { mutableStateOf("Tap, double-tap or hold") }
        val handler=remember { Handler(Looper.getMainLooper()) }
        val tester=remember(epoch) { engine {
            simulated=it.title+" · "+read(it).title
            execute(it)
        } }
        DisposableEffect(tester) { onDispose { handler.removeCallbacksAndMessages(null); tester.reset() } }
        Heading("Test your key")
        Caption("Press the physical Essential Key. If Android delivers it, the event count will change here.")
        Section("Physical key")
        Group {
            Tile(if(Status.service==null) "Connect Accessibility" else "Service connected",
                if(Status.count==0) Status.last else "${Status.source} · scan 250", R.drawable.ic_accessibility) { access() }
            Tile("${Status.count} events",if(Status.count==0) "No presses detected" else "${Status.last} · ${Status.gesture}", R.drawable.ic_activity,tail={}) {
                Status.count=0; Status.last="Waiting for the Essential Key"; Status.gesture="No gesture yet"
            }
        }
        Section("On-screen key")
        Box(Modifier.fillMaxWidth().height(154.dp).clip(RoundedCornerShape(26.dp)).background(panel)
            .semantics {contentDescription="Test your configured gestures"}
            .pointerInput(tester) {
                awaitEachGesture {
                    val start=awaitFirstDown()
                    handler.removeCallbacksAndMessages(null)
                    tester.input(true,start.uptimeMillis)
                    tester.deadline?.let { handler.postAtTime({tester.advance(SystemClock.uptimeMillis())},it) }
                    val end=waitForUpOrCancellation()
                    handler.removeCallbacksAndMessages(null)
                    if(end==null) tester.reset() else {
                        tester.input(false,end.uptimeMillis)
                        tester.deadline?.let { handler.postAtTime({tester.advance(SystemClock.uptimeMillis())},it) }
                    }
                }
            },contentAlignment=Alignment.Center) {
            Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(13.dp)) {
                Box(Modifier.width(65.dp).height(20.dp).background(Red,CircleShape))
                Text(simulated,color=ink)
            }
        }
        Spacer(Modifier.height(14.dp))
        Caption("The on-screen key runs the assigned actions even when remapping is paused. It does not count as a physical key event.")
    }

    @Composable private fun ColumnScope.Apps(select:(ComponentName,String)->Unit) {
        var query by rememberSaveable { mutableStateOf("") }
        val apps by produceState<List<Pair<ComponentName,String>>?>(null) {
            value=withContext(Dispatchers.IO) {
                packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)
                    .filter { it.activityInfo.packageName!=packageName && it.activityInfo.exported }
                    .map { ComponentName(it.activityInfo.packageName,it.activityInfo.name) to it.loadLabel(packageManager).toString() }
                    .distinctBy { it.first }.sortedBy { it.second.lowercase() }
            }
        }
        Heading("Open an app")
        OutlinedTextField(query,{query=it},placeholder={Text("Search apps")},singleLine=true,
            leadingIcon={Symbol(R.drawable.ic_search)},shape=CircleShape,modifier=Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        val results=apps?.filter { it.second.contains(query.trim(),true) }
        if(results==null) CircularProgressIndicator() else if(results.isEmpty()) Caption("No apps found")
        else LazyColumn(Modifier.weight(1f).clip(RoundedCornerShape(24.dp)),verticalArrangement=Arrangement.spacedBy(2.dp)) {
            items(results,key={it.first.flattenToString()}) { (component,label) ->
                Tile(label,leading={
                    val icon by produceState<ImageBitmap?>(null,component) {
                        value=withContext(Dispatchers.IO) { runCatching {
                            packageManager.getActivityIcon(component).toBitmap(90,90).asImageBitmap()
                        }.getOrNull() }
                    }
                    icon?.let { Image(it,null,Modifier.size(32.dp)) } ?: Spacer(Modifier.size(32.dp))
                }) {select(component,label)}
            }
        }
    }
}
