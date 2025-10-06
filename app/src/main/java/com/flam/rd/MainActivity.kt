package com.flam.rd

import android.app.Activity
import android.graphics.SurfaceTexture
import android.os.Bundle
import android.view.TextureView
import android.widget.FrameLayout

class MainActivity : Activity(), TextureView.SurfaceTextureListener {
    private lateinit var textureView: TextureView
    private lateinit var glSurface: GLPreviewView
    private lateinit var cameraHelper: CameraHelper
    private var savedOnce = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        textureView = TextureView(this)
        textureView.surfaceTextureListener = this

        glSurface = GLPreviewView(this)

        val container = FrameLayout(this)
        container.addView(textureView)
        container.addView(glSurface)

        setContentView(container)

        cameraHelper = CameraHelper(this)
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        cameraHelper.startPreview(surface, width, height) { nv21, w, h ->
            // send frame to native processor
            val processed = NativeBridge.processFrame(nv21, w, h)
            // pass processed bytes to GL view
            glSurface.updateFrame(processed, w, h)

            if (!savedOnce) {
                savedOnce = true
                try {
                    val b64 = ImageUtils.rgbaToPngBase64(processed, w, h)
                    android.util.Log.i("MainActivity", "Base64 (first 80): ${'$'}{b64.take(80)}...")
                    val pngBytes = android.util.Base64.decode(b64, android.util.Base64.NO_WRAP)
                    val file = ImageUtils.saveBytesToFile(this, pngBytes, "processed_first.png")
                    android.util.Log.i("MainActivity", "Saved PNG: ${'$'}file")
                } catch (t: Throwable) {
                    android.util.Log.e("MainActivity", "Save failed", t)
                }
            }
        }
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {}
    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        cameraHelper.stop()
        return true
    }
    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}
}
