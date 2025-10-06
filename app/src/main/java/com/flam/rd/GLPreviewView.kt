package com.flam.rd

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.IntBuffer

class GLPreviewView(ctx: Context) : GLSurfaceView(ctx) {
    private val renderer: SimpleRenderer

    init {
        setEGLContextClientVersion(2)
        renderer = SimpleRenderer()
        setRenderer(renderer)
        renderMode = RENDERMODE_WHEN_DIRTY
    }

    fun updateFrame(rgba: ByteArray, w: Int, h: Int) {
        renderer.updateFrame(rgba, w, h)
        requestRender()
    }

    private class SimpleRenderer : Renderer {
        private var textureId = -1
        private var buffer: ByteBuffer? = null
        private var width = 0
        private var height = 0

        private val vertices: FloatBuffer = ByteBuffer.allocateDirect(4 * 2 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
            // Fullscreen quad (triangle strip): (-1,-1), (1,-1), (-1,1), (1,1)
            put(floatArrayOf(
                -1f, -1f,
                1f, -1f,
                -1f, 1f,
                1f, 1f
            ))
            position(0)
        }

        private val texCoords: FloatBuffer = ByteBuffer.allocateDirect(4 * 2 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
            // Texture coordinates match vertices (origin at top-left of image already in RGBA)
            put(floatArrayOf(
                0f, 1f,
                1f, 1f,
                0f, 0f,
                1f, 0f
            ))
            position(0)
        }

        private var program = 0
        private var aPosLocation = -1
        private var aTexLocation = -1
        private var uTexLocation = -1

        override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
            program = createProgram(VERT_SHADER, FRAG_SHADER)
            textureId = createTexture()
            GLES20.glClearColor(0f, 0f, 0f, 1f)

            aPosLocation = GLES20.glGetAttribLocation(program, "aPosition")
            aTexLocation = GLES20.glGetAttribLocation(program, "aTexCoord")
            uTexLocation = GLES20.glGetUniformLocation(program, "uTexture")
        }

        override fun onSurfaceChanged(gl: GL10?, w: Int, h: Int) {
            GLES20.glViewport(0, 0, w, h)
        }

        override fun onDrawFrame(gl: GL10?) {
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
            val src = buffer ?: return

            // Upload latest frame
            src.position(0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
            GLES20.glTexImage2D(
                GLES20.GL_TEXTURE_2D,
                0,
                GLES20.GL_RGBA,
                width,
                height,
                0,
                GLES20.GL_RGBA,
                GLES20.GL_UNSIGNED_BYTE,
                src
            )

            // Draw textured quad
            GLES20.glUseProgram(program)

            GLES20.glEnableVertexAttribArray(aPosLocation)
            GLES20.glVertexAttribPointer(aPosLocation, 2, GLES20.GL_FLOAT, false, 0, vertices)

            GLES20.glEnableVertexAttribArray(aTexLocation)
            GLES20.glVertexAttribPointer(aTexLocation, 2, GLES20.GL_FLOAT, false, 0, texCoords)

            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
            GLES20.glUniform1i(uTexLocation, 0)

            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

            GLES20.glDisableVertexAttribArray(aPosLocation)
            GLES20.glDisableVertexAttribArray(aTexLocation)
        }

        fun updateFrame(rgba: ByteArray, w: Int, h: Int) {
            width = w
            height = h
            val needed = rgba.size
            val existing = buffer
            if (existing == null || existing.capacity() < needed) {
                buffer = ByteBuffer.allocateDirect(needed).order(ByteOrder.nativeOrder())
            }
            val dst = buffer ?: return
            dst.position(0)
            dst.put(rgba, 0, needed)
            dst.position(0)
        }

        private fun createTexture(): Int {
            val tex = IntArray(1)
            GLES20.glGenTextures(1, tex, 0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex[0])
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
            return tex[0]
        }

        private fun createShader(type: Int, src: String): Int {
            val shader = GLES20.glCreateShader(type)
            GLES20.glShaderSource(shader, src)
            GLES20.glCompileShader(shader)
            val compiled = IntArray(1)
            GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
            if (compiled[0] == 0) {
                val log = GLES20.glGetShaderInfoLog(shader)
                throw RuntimeException("Shader compile failed: $log")
            }
            return shader
        }

        private fun createProgram(vs: String, fs: String): Int {
            val v = createShader(GLES20.GL_VERTEX_SHADER, vs)
            val f = createShader(GLES20.GL_FRAGMENT_SHADER, fs)
            val prog = GLES20.glCreateProgram()
            GLES20.glAttachShader(prog, v)
            GLES20.glAttachShader(prog, f)
            GLES20.glLinkProgram(prog)
            val linked = IntArray(1)
            GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, linked, 0)
            if (linked[0] == 0) {
                val log = GLES20.glGetProgramInfoLog(prog)
                throw RuntimeException("Program link failed: $log")
            }
            return prog
        }

        companion object {
            private const val VERT_SHADER = """
                attribute vec2 aPosition;
                attribute vec2 aTexCoord;
                varying vec2 vTexCoord;
                void main() {
                    vTexCoord = aTexCoord;
                    gl_Position = vec4(aPosition, 0.0, 1.0);
                }
            """

            private const val FRAG_SHADER = """
                precision mediump float;
                varying vec2 vTexCoord;
                uniform sampler2D uTexture;
                void main() {
                    gl_FragColor = texture2D(uTexture, vTexCoord);
                }
            """
        }
    }
}
