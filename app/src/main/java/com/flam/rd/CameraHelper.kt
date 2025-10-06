package com.flam.rd

import android.content.Context
import android.graphics.ImageFormat
import android.graphics.SurfaceTexture
import android.hardware.camera2.*
import android.media.ImageReader
import android.os.Handler
import android.os.HandlerThread

class CameraHelper(private val ctx: Context) {
    private var cameraDevice: CameraDevice? = null
    private var session: CameraCaptureSession? = null
    private val manager = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private var handler: Handler

    init {
        val thread = HandlerThread("cam-thread")
        thread.start()
        handler = Handler(thread.looper)
    }

    fun startPreview(surfaceTexture: SurfaceTexture, w: Int, h: Int, frameCallback: (ByteArray, Int, Int) -> Unit) {
        val cameraId = manager.cameraIdList[0]
        manager.openCamera(cameraId, object: CameraDevice.StateCallback() {
            override fun onOpened(camera: CameraDevice) {
                cameraDevice = camera
                val previewSurface = android.view.Surface(surfaceTexture)

                val reader = ImageReader.newInstance(w, h, ImageFormat.YUV_420_888, 2)
                reader.setOnImageAvailableListener({ rdr ->
                    val img = rdr.acquireLatestImage() ?: return@setOnImageAvailableListener
                    val nv21 = ImageUtils.imageToNV21(img)
                    frameCallback(nv21, img.width, img.height)
                    img.close()
                }, handler)

                val targets = listOf(previewSurface, reader.surface)
                camera.createCaptureSession(targets, object: CameraCaptureSession.StateCallback() {
                    override fun onConfigured(sess: CameraCaptureSession) {
                        session = sess
                        val req = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW)
                        req.addTarget(previewSurface)
                        req.addTarget(reader.surface)
                        req.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                        session?.setRepeatingRequest(req.build(), null, handler)
                    }
                    override fun onConfigureFailed(sess: CameraCaptureSession) {}
                }, handler)
            }
            override fun onDisconnected(camera: CameraDevice) {}
            override fun onError(camera: CameraDevice, err: Int) {}
        }, handler)
    }

    fun stop() {
        session?.close()
        cameraDevice?.close()
    }
}
