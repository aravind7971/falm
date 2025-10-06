package com.flam.rd

import android.media.Image
import java.nio.ByteBuffer

object ImageUtils {
    // Convert YUV_420_888 to NV21 byte array
    fun imageToNV21(image: Image): ByteArray {
        val width = image.width
        val height = image.height
        val ySize = width * height
        val uvSize = width * height / 2
        val nv21 = ByteArray(ySize + uvSize)

        val yBuffer: ByteBuffer = image.planes[0].buffer
        val uBuffer: ByteBuffer = image.planes[1].buffer
        val vBuffer: ByteBuffer = image.planes[2].buffer

        val rowStride = image.planes[0].rowStride
        val pixelStride = image.planes[1].pixelStride

        // copy Y
        if (rowStride == width) {
            yBuffer.get(nv21, 0, ySize)
        } else {
            val yRow = ByteArray(rowStride)
            var offset = 0
            for (i in 0 until height) {
                yBuffer.get(yRow, 0, rowStride)
                System.arraycopy(yRow, 0, nv21, offset, width)
                offset += width
            }
        }

        // interleave V and U to NV21 (VUVU...)
        var uvOffset = ySize
        val rowCount = height / 2
        val uRowStride = image.planes[1].rowStride
        val vRowStride = image.planes[2].rowStride

        val uRow = ByteArray(uRowStride)
        val vRow = ByteArray(vRowStride)

        for (r in 0 until rowCount) {
            uBuffer.get(uRow, 0, uRowStride)
            vBuffer.get(vRow, 0, vRowStride)
            var col = 0
            while (col < width) {
                nv21[uvOffset++] = vRow[col]
                nv21[uvOffset++] = uRow[col]
                col += 2
            }
        }
        return nv21
    }

    fun rgbaToPngBase64(rgba: ByteArray, width: Int, height: Int): String {
        val bmp = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
        val buf = java.nio.ByteBuffer.wrap(rgba)
        bmp.copyPixelsFromBuffer(buf)
        val baos = java.io.ByteArrayOutputStream()
        bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, baos)
        val bytes = baos.toByteArray()
        return android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
    }

    fun saveBytesToFile(ctx: android.content.Context, bytes: ByteArray, name: String): java.io.File {
        val dir = java.io.File(ctx.getExternalFilesDir(null), "frames")
        if (!dir.exists()) dir.mkdirs()
        val file = java.io.File(dir, name)
        java.io.FileOutputStream(file).use { it.write(bytes) }
        return file
    }
}
