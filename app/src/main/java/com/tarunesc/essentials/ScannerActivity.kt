package com.tarunesc.essentials

import android.content.*
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

class ScannerActivity : ComponentActivity() {
    private var result by mutableStateOf<String?>(null)
    private var problem by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme=if(isSystemInDarkTheme()) dark else light,typography=AppType) {
                Surface(Modifier.fillMaxSize(), color=bg) {
                    Column(Modifier.safeDrawingPadding().padding(22.dp)) {
                        Heading("QR code scanner")
                        val text=result
                        when {
                            problem -> Caption("Google Play services couldn’t start the scanner. Check for updates and connect to the internet for the first scan.")
                            text==null -> Caption("Opening Google scanner…")
                            else -> {
                                SelectionContainer(Modifier.weight(1f,false).verticalScroll(rememberScrollState())) { Text(text,color=ink) }
                                Spacer(Modifier.height(18.dp))
                                val link=Uri.parse(text)
                                if(link.scheme in setOf("https","http") && !link.host.isNullOrBlank()) {
                                    Primary("Open link") { launch(Intent(Intent.ACTION_VIEW,link)) }
                                }
                                TextButton(onClick={
                                    getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("QR code",text))
                                    finish()
                                }) { Text("Copy") }
                            }
                        }
                        if(problem || text!=null) TextButton(onClick={ scan() }) { Text(if(problem) "Try again" else "Scan again") }
                        TextButton(onClick={ finish() }) { Text("Close") }
                    }
                }
            }
        }
        if(savedInstanceState==null) scan() else problem=true
    }

    private fun scan() {
        result=null
        problem=false
        try {
            val options=GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).enableAutoZoom().build()
            GmsBarcodeScanning.getClient(this,options).startScan().addOnCompleteListener { task ->
                if(isFinishing || isDestroyed) return@addOnCompleteListener
                when {
                    task.isCanceled -> finish()
                    !task.isSuccessful -> problem=true
                    else -> {
                        result=task.result.rawValue ?: task.result.displayValue
                        problem=result==null
                    }
                }
            }
        } catch (_:Exception) { problem=true }
    }
}
