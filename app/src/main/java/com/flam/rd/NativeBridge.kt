package com.flam.rd

object NativeBridge {
    init { System.loadLibrary("native-lib") }
    external fun processFrame(nv21: ByteArray, width: Int, height: Int): ByteArray
}
