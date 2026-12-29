@file:Suppress("DEPRECATION")
package com.tarunesc.essentials

import android.app.*
import android.content.*
import android.graphics.*
import android.hardware.Camera
import android.os.Bundle
import android.view.*
import android.widget.*
import com.google.zxing.*
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class ScannerActivity : Activity(), TextureView.SurfaceTextureListener {
    private lateinit var preview: TextureView
    private var camera: Camera? = null
    private val executor = Executors.newSingleThreadExecutor()
    private val working = AtomicBoolean()
    private var showing = false
    private var resumed = false

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        if (!cameraGranted) { finish(); return }
        val root = FrameLayout(this)
        root.setBackgroundColor(Color.BLACK)
        preview = TextureView(this)
        preview.surfaceTextureListener = this
        root.addView(preview)
        val density = resources.displayMetrics.density
        root.addView(TextView(this).apply {
            text = "Scan a QR code"
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            textSize = 22f
            setBackgroundColor(0x88000000.toInt())
        },FrameLayout.LayoutParams(-1,(104*density).toInt(),Gravity.TOP))
        root.addView(Button(this).apply {
            text="Cancel"
            isAllCaps=false
            setOnClickListener { finish() }
        },FrameLayout.LayoutParams((148*density).toInt(),(54*density).toInt(),Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply {
            bottomMargin=(54*density).toInt()
        })
        setContentView(root)
    }
    override fun onResume() { super.onResume(); resumed=true; start() }
    override fun onPause() { resumed=false; stop(); super.onPause() }
    override fun onDestroy() { executor.shutdownNow(); super.onDestroy() }
    override fun onSurfaceTextureAvailable(surface: SurfaceTexture,w: Int,h: Int) = start()
    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture,w: Int,h: Int) = Unit
    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean { stop(); return true }

    private fun stop() {
        camera?.apply { setPreviewCallback(null); stopPreview(); release() }
        camera=null
    }
    private fun start() {
        if (!resumed || !preview.isAvailable || showing || camera != null) return
        try {
            val cam = Camera.open()
            camera=cam
            val params=cam.parameters
            val size=params.supportedPreviewSizes.minByOrNull { kotlin.math.abs(it.width-1280)+kotlin.math.abs(it.height-720) }!!
            params.setPreviewSize(size.width,size.height)
            params.previewFormat=ImageFormat.NV21
            if (Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE in params.supportedFocusModes.orEmpty())
                params.focusMode=Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE
            cam.parameters=params
            cam.setDisplayOrientation(90)
            val ratio=(size.height.toFloat()/size.width)/(preview.width.toFloat()/preview.height)
            preview.setTransform(Matrix().apply { setScale(maxOf(1f,ratio),maxOf(1f,1f/ratio),preview.width/2f,preview.height/2f) })
            cam.setPreviewTexture(preview.surfaceTexture)
            cam.setPreviewCallback { bytes, _ ->
                if (bytes != null && working.compareAndSet(false,true)) {
                    executor.execute {
                        val value=runCatching {
                            val src=PlanarYUVLuminanceSource(bytes,size.width,size.height,0,0,size.width,size.height,false)
                            QRCodeReader().decode(BinaryBitmap(HybridBinarizer(src))).text
                        }.getOrNull()
                        runOnUiThread {
                            working.set(false)
                            if (value != null && camera===cam && !isFinishing && resumed && !showing) {
                                showing=true
                                stop()
                                AlertDialog.Builder(this).setTitle("QR code").setMessage(value)
                                    .setPositiveButton("Copy") { _,_ ->
                                        getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("QR code",value))
                                        finish()
                                    }.setNegativeButton("Scan again",null)
                                    .setOnDismissListener { showing=false; if (!isFinishing) start() }.show()
                            }
                        }
                    }
                }
            }
            cam.startPreview()
        } catch (_:Exception) { message("Camera unavailable. Close other camera apps and try again."); finish() }
    }
}
