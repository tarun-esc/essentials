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

enum class Page { WELCOME, SETUP, HOME, PICK, APPS, SETTINGS, TEST, TIMING, TUTORIAL, ADVANCED }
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
            MaterialTheme(colorScheme=if(isSystemInDarkTheme()) dark else light,typography=AppType) {
                Surface(Modifier.fillMaxSize(),color=bg,contentColor=ink) { App(revision) }
            }
        }
    }
    private fun access() = launch(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    private fun info() = launch(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:$packageName")))

    @Composable private fun App(epoch:Int) {
        var page by rememberSaveable { mutableStateOf(if(prefs.getBoolean("started",false)) Page.HOME else Page.WELCOME) }
        var current by rememberSaveable { mutableStateOf(Press.SINGLE) }
        var dialog by rememberSaveable { mutableStateOf("") }
        val phone=detected
        val spaceDisabled=Bridge.changed.isNotEmpty()
        var guideFrom by rememberSaveable { mutableStateOf(Page.HOME) }
        var advancedFrom by rememberSaveable { mutableStateOf(Page.HOME) }
        fun guide() { guideFrom=page; page=Page.TUTORIAL }
        fun advanced() { advancedFrom=page; page=Page.ADVANCED }
        var expanded by rememberSaveable { mutableStateOf(false) }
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
                Page.TUTORIAL -> guideFrom
                Page.ADVANCED -> advancedFrom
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
            if(s==Shortcut.FLASH && !cameraGranted) camera()
        }
        BackHandler(page!=Page.HOME && page!=Page.WELCOME) { back() }
        if(dialog.isNotEmpty()) {
            val question=dialog
            AlertDialog(onDismissRequest={dialog=""},containerColor=panel,title={Text(question,color=ink)},
                text={Text(when(question){
                    "Reset shortcuts" -> "All three gestures will be set to None. Your permissions and timing settings will stay the same."
                    "Return key to Nothing OS" -> "Stop remapping and disconnect Accessibility. Your shortcuts stay saved."
                    "Camera permission" -> "The flashlight needs camera access. Allow it in App info → Permissions."
                    "Disable Essential Space?" -> "Disable Nothing’s Essential Space and Essential Recorder for the owner profile. Capture and recording will stop. This persists after reboot and uninstall. Enable Essential Space here before uninstalling Essentials."
                    "Enable previously disabled apps?" -> "Essential Space or Essential Recorder was turned off outside this installation. Enable both installed Nothing apps for the owner profile?"
                    "Restore Essential Space?" -> "Re-enable only the Nothing apps that Essentials disabled. To return the key to Nothing OS, pause remapping too."
                    "Screen-off detection" -> "When remapping is on, Wireless ADB will check the phone’s button input for the Essential Key while the screen is off. No key history is saved. This may affect battery life."
                    else -> "This shortcut holds the bottom centre of the navigation bar. Enable Circle to Search in Android settings and keep the bar visible in portrait. On unsupported devices, Android may run a different Home action."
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
                        "Return key to Nothing OS" -> {
                            put("enabled",false)
                            put("screenOff",false)
                            Status.service?.disableSelf()
                            page=Page.HOME
                        }
                        "Camera permission" -> info()
                        "Disable Essential Space?" -> Bridge.setDisabled(true)
                        "Restore Essential Space?" -> Bridge.setDisabled(false)
                        "Enable previously disabled apps?" -> Bridge.setDisabled(false,recover=true)
                        "Screen-off detection" -> put("screenOff",true)
                        "Circle to Search" -> assign(Shortcut.CIRCLE)
                    }
                }) { Text(when(question) {
                    "Reset shortcuts" -> "Reset"
                    "Return key to Nothing OS" -> "Disconnect"
                    "Disable Essential Space?" -> "Disable"
                    "Restore Essential Space?" -> "Restore"
                    "Enable previously disabled apps?" -> "Enable"
                    "Screen-off detection" -> "Enable"
                    "Circle to Search" -> "Assign"
                    else -> "Open settings"
                },color=ink) }},dismissButton={TextButton(onClick={dialog=""}){Text("Cancel",color=muted)}})
        }
        Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(horizontal=20.dp)) {
            if(page!=Page.HOME) {
                Row(Modifier.fillMaxWidth().height(64.dp),verticalAlignment=Alignment.CenterVertically) {
                    if(page==Page.WELCOME) {
                        Image(painterResource(R.drawable.artwork),"Essentials logo",Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)))
                    } else IconButton(onClick={back()}) { Symbol(R.drawable.ic_arrow_left,"Back") }
                    if(page==Page.WELCOME || page==Page.SETUP || page==Page.ADVANCED) {
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick={guide()}) {
                            Symbol(R.drawable.ic_book_open,size=18)
                            Spacer(Modifier.width(8.dp))
                            Text("View tutorial",color=ink)
                        }
                    }
                }
            }
            if(page==Page.APPS) {
                Apps { component,label -> assign(Shortcut.APP,component,label) }
                return@Column
            }
            key(page) {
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
                            Caption("Essentials uses Android Accessibility to recognize your key presses and run shortcuts.")
                            Section("Required for the physical key")
                            Group {
                                Tile("Accessibility",if(connected) "Connected" else "Select Essentials and turn it on",R.drawable.ic_accessibility) { access() }
                                if(!connected && Build.VERSION.SDK_INT>=33)
                                    Tile("Restricted setting?", "If you trust Essentials, open App info → ⋮ → Allow restricted settings",R.drawable.ic_shield_check) { info() }
                            }
                            Section("Only when needed")
                            Group {
                                Tile("Camera",if(cameraGranted) "Flashlight · Allowed" else "Flashlight only", R.drawable.ic_camera) { if(!cameraGranted) camera() else info() }
                            }
                            Spacer(Modifier.height(18.dp))
                            Caption("You can set up shortcuts first and grant access later.")
                            TextButton(onClick={expanded=!expanded},contentPadding=PaddingValues(horizontal=0.dp)) {
                                Text(if(expanded) "View less" else "View more",color=ink)
                                Spacer(Modifier.width(5.dp))
                                Box(Modifier.rotate(if(expanded) 180f else 0f)) { Symbol(R.drawable.ic_chevron_down,size=17) }
                            }
                            if(expanded) Caption("Android shares hardware key events with Essentials. It ignores other keys, never reads your screen and stores your shortcuts on this phone.")
                        }
                        Page.HOME -> {
                            Row(Modifier.fillMaxWidth().padding(top=20.dp),verticalAlignment=Alignment.CenterVertically) {
                                Heading("Essential Key",Modifier.weight(1f))
                                IconButton(onClick={page=Page.SETTINGS},modifier=Modifier.offset(y=(-4).dp)) {
                                    Symbol(R.drawable.ic_gear,"Settings",size=26)
                                }
                            }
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
                                        action==Shortcut.FLASH && !cameraGranted -> action.title+" · Needs camera access"
                                        action==Shortcut.SPACE && spaceDisabled -> "Essential Space · Disabled"
                                        else -> action.title
                                    },leading={GestureGlyph(press)}) { current=press; page=Page.PICK }
                                }
                            }
                            Section("Tools")
                            Group {
                                Tile("Test your key",if(Status.count==0) "Try shortcuts and check detection" else "${Status.gesture} · ${Status.count} events",R.drawable.ic_activity) { page=Page.TEST }
                                Tile("Advanced controls",if(spaceDisabled) "Essential Space off · Tap to restore" else Bridge.status,R.drawable.ic_wifi) { advanced() }
                                Tile("View tutorial","Setup and troubleshooting",R.drawable.ic_book_open) { guide() }
                            }
                            if(Press.entries.all { read(it)==Shortcut.NONE }) {
                                Spacer(Modifier.height(14.dp))
                                Caption(if(spaceDisabled) "Choose a gesture to assign your first shortcut." else "Choose a gesture to assign your first shortcut. Until then, presses pass through to Nothing OS.")
                            }
                        }
                        Page.PICK -> {
                            Heading(current.title)
                            Demo(current)
                            Spacer(Modifier.height(18.dp))
                            Group {
                                Shortcut.entries.filter { it.allowed(current) }.forEach { s ->
                                    val selected=read(current)==s
                                    val available=s!=Shortcut.SPACE || (!spaceDisabled && spaceIntent!=null)
                                    Tile(s.title,when {
                                        s==Shortcut.SPACE && spaceDisabled -> "Disabled in Settings"
                                        s==Shortcut.QR -> "Google Play services"
                                        s==Shortcut.CIRCLE -> "Hold the navigation bar · Experimental"
                                        s==Shortcut.ASSISTANT -> "Uses the voice assistant on this phone"
                                        !available -> "Unavailable on this phone"
                                        s==Shortcut.APP && selected -> appLabel(current)
                                        s==Shortcut.SOUND -> "Cycle modes without enabling DND"
                                        else -> null
                                    },s.icon,available,tail={
                                        RadioButton(selected,null,Modifier.size(24.dp),colors=RadioButtonDefaults.colors(selectedColor=ink,unselectedColor=muted.copy(.6f)))
                                    }) {
                                        when(s) {
                                            Shortcut.APP -> page=Page.APPS
                                            Shortcut.CIRCLE -> dialog="Circle to Search"
                                            else -> assign(s)
                                        }
                                    }
                                }
                            }
                        }
                        Page.SETTINGS -> {
                            Heading("Settings")
                            val haptic=prefs.getBoolean("haptic",true)
                            Group {
                                Toggle("Haptic feedback","Vibrate when a shortcut runs",haptic){ put("haptic",it) }
                                if(haptic) Intensity()
                                Tile("Gesture timing", "${prefs.getInt("double",300)} ms double · ${prefs.getInt("hold",500)} ms hold",R.drawable.ic_timer) { page=Page.TIMING }
                            }
                            Section("Setup")
                            Group {
                                Tile("Advanced controls",Bridge.status,R.drawable.ic_wifi) { advanced() }
                                Tile("View tutorial","Permissions and shortcuts",R.drawable.ic_book_open) { guide() }
                            }
                            Section("Permissions")
                            Group {
                                Tile("Accessibility",if(connected) "Connected" else "Off",R.drawable.ic_accessibility) { access() }
                                if(!connected && Build.VERSION.SDK_INT>=33)
                                    Tile("App info","Access to restricted settings",R.drawable.ic_shield_check) { info() }
                                Tile("Camera",if(cameraGranted) "Allowed" else "Flashlight only",R.drawable.ic_camera) { if(cameraGranted) info() else camera() }
                            }
                            Section("Defaults")
                            Group {
                                Tile("Return key to Nothing OS", "Disconnect Accessibility", R.drawable.ic_rotate_ccw) {
                                    if(spaceDisabled) message("Restore Essential Space first") else dialog="Return key to Nothing OS"
                                }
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
                        Page.TUTORIAL -> Tutorial({access()},{info()})
                        Page.ADVANCED -> Advanced(this@MainActivity,connected,enabled,
                            prefs.getBoolean("screenOff",false),{ key,on -> put(key,on) },{dialog=it},{access()})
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

    @Composable private fun Intensity() {
        var value by remember { mutableFloatStateOf(prefs.getInt("intensity",60).toFloat()) }
        Column(Modifier.fillMaxWidth().background(panel).padding(horizontal=18.dp,vertical=12.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text("Vibration intensity",Modifier.weight(1f),color=ink,fontSize=16.sp)
                Text("${value.toInt()}%",color=muted,fontSize=14.sp)
            }
            Slider(value,{value=it},valueRange=1f..100f,modifier=Modifier.semantics { contentDescription="Vibration intensity" },
                onValueChangeFinished={
                    prefs.edit().putInt("intensity",value.toInt()).apply()
                    runCatching { vibrateKey(level=value.toInt()) }
                })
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
