package net.prototux.aare.ui.car

import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import android.view.Surface
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Zero-copy OpenGL ES 2.0 `GL_TEXTURE_EXTERNAL_OES` relay between a privileged [VirtualDisplay]
 * (producer) and a `SurfaceView` inside AARE's car `Presentation` (consumer).
 *
 * Why this fixes the black screen on head units:
 * 1. Inside a virtual-display `Presentation` that feeds a hardware `MediaCodec` encoder surface,
 *    `TextureView`'s `SurfaceTexture` relies on ViewRootImpl's RenderThread layer invalidation,
 *    which stalls or fails to wake the parent `VirtualDisplay` buffer queue on many Android 12–16 ROMs.
 * 2. Handing `SurfaceHolder.surface` directly across Binder to a UID 2000/0 `VirtualDisplay` can fail
 *    with `BufferQueueProducer: connect: already connected` during surface size changes.
 * 3. By owning an dedicated GL thread + `SurfaceTexture` (`EXTERNAL_OES`) as the `VirtualDisplay` target
 *    and blitting every frame onto `SurfaceHolder.surface` via `eglSwapBuffers` (+ `onFrameRendered`
 *    pulse), SurfaceFlinger composites the `SurfaceView` hardware layer straight into AARE's
 *    `MediaCodec` input surface reliably at 60 FPS on every OEM ROM.
 */
internal class StandaloneGlSurfaceBridge(
    private val transparentBackground: Boolean = false,
    private val onFrameRendered: () -> Unit = {},
) : SurfaceTexture.OnFrameAvailableListener {

    private val thread = HandlerThread("aare-standalone-gl").apply { start() }
    private val gl = Handler(thread.looper)

    private var dpy: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var ctx: EGLContext = EGL14.EGL_NO_CONTEXT
    private var config: EGLConfig? = null
    private var pbuffer: EGLSurface = EGL14.EGL_NO_SURFACE
    private var window: EGLSurface = EGL14.EGL_NO_SURFACE

    private var program = 0
    private var aPos = 0
    private var aTex = 0
    private var uTexM = 0
    private var uCropMode = 0
    private var uCornerRad = 0
    private var uAspect = 0
    private var oesTex = 0
    private lateinit var quad: FloatBuffer
    private lateinit var subQuad: FloatBuffer

    private var texIn: SurfaceTexture? = null
    private var producerSurface: Surface? = null
    private var outputSurface: Surface? = null
    private var inW = 1280
    private var inH = 720
    private var lockInputBufferSize = false
    private var outW = 1
    private var outH = 1
    @Volatile
    private var scissorBounds: IntArray? = null
    /** `[u0, v0, u1, v1, cornerRadiusFrac]` normalized `[0..1]` in top-left source UV space when rendering a cropped compact widget. */
    @Volatile
    private var sourceUvCrop: FloatArray? = null

    private val texMatrix = FloatArray(16)
    @Volatile
    var hasRenderedFrame: Boolean = false
        private set
    @Volatile
    private var released = false

    private val burstRunnable = Runnable {
        if (!released && hasRenderedFrame) {
            drawFrame()
            onFrameRendered()
        }
    }

    init {
        runSync { setUpGl() }
    }

    /** Returns the input [Surface] that the privileged `VirtualDisplay` renders into. */
    @Synchronized
    fun inputSurface(width: Int, height: Int, keepIndependentInputSize: Boolean = false): Surface? {
        if (released) return null
        val w = width.coerceAtLeast(1)
        val h = height.coerceAtLeast(1)
        runSync {
            inW = w
            inH = h
            lockInputBufferSize = keepIndependentInputSize
            texIn?.setDefaultBufferSize(w, h)
        }
        val current = producerSurface
        if (current != null && current.isValid) return current
        val st = texIn ?: return null
        return Surface(st).also { producerSurface = it }
    }

    /** Attaches or resizes the `SurfaceView`'s output [Surface]. */
    fun attachOutput(surface: Surface, width: Int, height: Int) {
        if (released) return
        val w = width.coerceAtLeast(1)
        val h = height.coerceAtLeast(1)
        runSync {
            val sameSurface = outputSurface === surface && window != EGL14.EGL_NO_SURFACE
            outW = w
            outH = h
            if (!lockInputBufferSize) {
                inW = w
                inH = h
                texIn?.setDefaultBufferSize(w, h)
            } else {
                texIn?.setDefaultBufferSize(inW, inH)
            }
            if (!sameSurface) {
                dropWindowSurface()
                if (surface.isValid) {
                    outputSurface = surface
                    createWindowSurface()
                }
            }
            drawFrame()
            scheduleRedrawBurst()
        }
    }

    fun detachOutput() {
        if (released) return
        runSync {
            outputSurface = null
            dropWindowSurface()
        }
    }

    /**
     * Restricts rendering in [transparentBackground] mode strictly to the floating widget/PiP rectangle
     * `(left, top, right, bottom)` in output surface pixel coordinates (top-left origin), keeping 100%
     * of pixels outside that rectangle fully transparent (`RGBA = 0`) even on OEM ROMs that attach a
     * secondary launcher/wallpaper behind VirtualDisplays. Pass `null` to render the whole surface.
     */
    fun updateVisibleScissorRect(left: Int, top: Int, right: Int, bottom: Int) {
        if (released) return
        val next = if (right > left && bottom > top) intArrayOf(left, top, right, bottom) else null
        val prev = scissorBounds
        val changed = when {
            prev == null && next == null -> false
            prev == null || next == null -> true
            else -> !prev.contentEquals(next)
        }
        scissorBounds = next
        if (changed) {
            gl.post {
                if (!released) {
                    drawFrame()
                    onFrameRendered()
                }
            }
        }
    }

    fun clearVisibleScissorRect() {
        if (released) return
        if (scissorBounds != null || sourceUvCrop != null) {
            scissorBounds = null
            sourceUvCrop = null
            gl.post {
                if (!released) {
                    drawFrame()
                    onFrameRendered()
                }
            }
        }
    }

    /**
     * Configures compact sub-region UV cropping `(u0, v0, u1, v1)` in `[0..1]` top-left coordinates
     * of the VirtualDisplay input texture so the output `SurfaceView` itself can be sized compactly
     * (e.g. `220dp x 110dp` on the car screen) and freely dragged anywhere on the car screen with
     * smooth anti-aliased rounded corners!
     */
    fun updateSourceUvCrop(u0: Float, v0: Float, u1: Float, v1: Float, cornerRadiusFraction: Float = 0.14f) {
        if (released) return
        val next = if (u1 > u0 && v1 > v0) {
            floatArrayOf(
                u0.coerceIn(0f, 1f),
                v0.coerceIn(0f, 1f),
                u1.coerceIn(0f, 1f),
                v1.coerceIn(0f, 1f),
                cornerRadiusFraction.coerceIn(0f, 0.5f),
            )
        } else {
            floatArrayOf(0f, 0f, 0f, 0f, 0f)
        }
        val prev = sourceUvCrop
        val changed = prev == null || !prev.contentEquals(next)
        sourceUvCrop = next
        if (changed) {
            gl.post {
                if (!released) {
                    drawFrame()
                    onFrameRendered()
                }
            }
        }
    }

    fun release() {
        if (released) return
        released = true
        gl.post {
            gl.removeCallbacks(burstRunnable)
            outputSurface = null
            dropWindowSurface()
            runCatching { producerSurface?.release() }
            producerSurface = null
            runCatching { texIn?.release() }
            texIn = null
            if (dpy != EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(dpy, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                if (pbuffer != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(dpy, pbuffer)
                if (ctx != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(dpy, ctx)
                EGL14.eglTerminate(dpy)
            }
            dpy = EGL14.EGL_NO_DISPLAY
            ctx = EGL14.EGL_NO_CONTEXT
            pbuffer = EGL14.EGL_NO_SURFACE
            thread.quitSafely()
        }
    }

    override fun onFrameAvailable(st: SurfaceTexture) {
        if (released) return
        makeCurrent(if (window != EGL14.EGL_NO_SURFACE) window else pbuffer)
        runCatching {
            st.updateTexImage()
            st.getTransformMatrix(texMatrix)
            hasRenderedFrame = true
        }.onFailure {
            Log.w(TAG, "updateTexImage failed: ${it.message}")
            return
        }
        drawFrame()
        onFrameRendered()
    }

    private fun scheduleRedrawBurst() {
        gl.removeCallbacks(burstRunnable)
        for (delayMs in REDRAW_BURST_MS) {
            gl.postDelayed(burstRunnable, delayMs)
        }
    }

    private fun setUpGl() {
        dpy = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        val ver = IntArray(2)
        EGL14.eglInitialize(dpy, ver, 0, ver, 1)
        config = chooseConfig(recordable = true) ?: chooseConfig(recordable = false)
        val cfg = config ?: return
        ctx = EGL14.eglCreateContext(
            dpy,
            cfg,
            EGL14.EGL_NO_CONTEXT,
            intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE),
            0,
        )
        pbuffer = EGL14.eglCreatePbufferSurface(
            dpy,
            cfg,
            intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE),
            0,
        )
        makeCurrent(pbuffer)

        val vs = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_OES)
        program = GLES20.glCreateProgram().also { p ->
            GLES20.glAttachShader(p, vs)
            GLES20.glAttachShader(p, fs)
            GLES20.glLinkProgram(p)
        }
        aPos = GLES20.glGetAttribLocation(program, "aPos")
        aTex = GLES20.glGetAttribLocation(program, "aTex")
        uTexM = GLES20.glGetUniformLocation(program, "uTexM")
        uCropMode = GLES20.glGetUniformLocation(program, "uCropMode")
        uCornerRad = GLES20.glGetUniformLocation(program, "uCornerRad")
        uAspect = GLES20.glGetUniformLocation(program, "uAspect")

        quad = ByteBuffer.allocateDirect(QUAD.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(QUAD)
                position(0)
            }
        subQuad = ByteBuffer.allocateDirect(QUAD.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(QUAD)
                position(0)
            }

        val texIds = IntArray(1)
        GLES20.glGenTextures(1, texIds, 0)
        oesTex = texIds[0]
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTex)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)

        val st = SurfaceTexture(oesTex)
        st.setDefaultBufferSize(1280, 720)
        st.setOnFrameAvailableListener(this, gl)
        texIn = st
        producerSurface = Surface(st)
    }

    private fun chooseConfig(recordable: Boolean): EGLConfig? {
        val attrs = intArrayOf(
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT or EGL14.EGL_PBUFFER_BIT,
            if (recordable) EGL_RECORDABLE_ANDROID else EGL14.EGL_NONE, 1,
            EGL14.EGL_NONE,
        )
        val out = arrayOfNulls<EGLConfig>(1)
        val num = IntArray(1)
        return if (EGL14.eglChooseConfig(dpy, attrs, 0, out, 0, 1, num, 0) && num[0] > 0) out[0] else null
    }

    private fun createWindowSurface(): Boolean {
        val out = outputSurface?.takeIf { it.isValid } ?: return false
        val cfg = config ?: return false
        window = try {
            EGL14.eglCreateWindowSurface(dpy, cfg, out, intArrayOf(EGL14.EGL_NONE), 0)
        } catch (t: Throwable) {
            Log.w(TAG, "eglCreateWindowSurface failed: ${t.message}")
            EGL14.EGL_NO_SURFACE
        }
        return window != EGL14.EGL_NO_SURFACE
    }

    private fun dropWindowSurface() {
        gl.removeCallbacks(burstRunnable)
        if (window == EGL14.EGL_NO_SURFACE) return
        if (dpy != EGL14.EGL_NO_DISPLAY && pbuffer != EGL14.EGL_NO_SURFACE) {
            makeCurrent(pbuffer)
        }
        runCatching { EGL14.eglDestroySurface(dpy, window) }
        window = EGL14.EGL_NO_SURFACE
    }

    private fun makeCurrent(surface: EGLSurface): Boolean {
        if (dpy == EGL14.EGL_NO_DISPLAY || ctx == EGL14.EGL_NO_CONTEXT || surface == EGL14.EGL_NO_SURFACE) return false
        return EGL14.eglMakeCurrent(dpy, surface, surface, ctx)
    }

    private fun drawFrame() {
        if (window == EGL14.EGL_NO_SURFACE && !createWindowSurface()) return
        if (!makeCurrent(window)) {
            dropWindowSurface()
            if (!createWindowSurface() || !makeCurrent(window)) return
        }
        GLES20.glDisable(GLES20.GL_SCISSOR_TEST)
        GLES20.glViewport(0, 0, outW, outH)
        GLES20.glClearColor(0f, 0f, 0f, if (transparentBackground) 0f else 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        val sc = scissorBounds
        val uvCrop = sourceUvCrop
        val skipScissor = transparentBackground && sc != null && (sc[2] <= sc[0] || sc[3] <= sc[1])
        val skipUvCrop = transparentBackground && uvCrop != null && (uvCrop[2] <= uvCrop[0] || uvCrop[3] <= uvCrop[1])
        if (hasRenderedFrame && !skipScissor && !skipUvCrop) {
            if (transparentBackground && sc != null) {
                val sl = sc[0].coerceIn(0, outW)
                val sr = sc[2].coerceIn(sl, outW)
                val st = sc[1].coerceIn(0, outH)
                val sb = sc[3].coerceIn(st, outH)
                val sw = (sr - sl).coerceAtLeast(0)
                val sh = (sb - st).coerceAtLeast(0)
                if (sw <= 0 || sh <= 0) {
                    if (!EGL14.eglSwapBuffers(dpy, window)) dropWindowSurface()
                    return
                }
                // OpenGL scissor origin is bottom-left
                GLES20.glEnable(GLES20.GL_SCISSOR_TEST)
                GLES20.glScissor(sl, (outH - sb).coerceAtLeast(0), sw, sh)
            }
            if (transparentBackground) {
                GLES20.glEnable(GLES20.GL_BLEND)
                GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            } else {
                GLES20.glDisable(GLES20.GL_BLEND)
            }
            GLES20.glUseProgram(program)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTex)

            val activeBuffer: FloatBuffer
            if (uvCrop != null) {
                // Convert top-left source UVs [u0, v0, u1, v1] into SurfaceTexture pre-matrix V coordinates (0 = bottom, 1 = top)
                val u0 = uvCrop[0]
                val u1 = uvCrop[2]
                val vTop = 1f - uvCrop[1]
                val vBot = 1f - uvCrop[3]
                subQuad.position(0)
                subQuad.put(-1f); subQuad.put(-1f); subQuad.put(u0); subQuad.put(vBot)
                subQuad.put(1f); subQuad.put(-1f); subQuad.put(u1); subQuad.put(vBot)
                subQuad.put(-1f); subQuad.put(1f); subQuad.put(u0); subQuad.put(vTop)
                subQuad.put(1f); subQuad.put(1f); subQuad.put(u1); subQuad.put(vTop)
                activeBuffer = subQuad
                GLES20.glUniform1f(uCropMode, 1f)
                GLES20.glUniform1f(uCornerRad, uvCrop[4])
                GLES20.glUniform1f(uAspect, outW.toFloat() / outH.coerceAtLeast(1).toFloat())
            } else {
                activeBuffer = quad
                GLES20.glUniform1f(uCropMode, 0f)
                GLES20.glUniform1f(uCornerRad, 0f)
                GLES20.glUniform1f(uAspect, 1f)
            }

            activeBuffer.position(0)
            GLES20.glVertexAttribPointer(aPos, 2, GLES20.GL_FLOAT, false, 16, activeBuffer)
            GLES20.glEnableVertexAttribArray(aPos)
            activeBuffer.position(2)
            GLES20.glVertexAttribPointer(aTex, 2, GLES20.GL_FLOAT, false, 16, activeBuffer)
            GLES20.glEnableVertexAttribArray(aTex)
            GLES20.glUniformMatrix4fv(uTexM, 1, false, texMatrix, 0)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            GLES20.glDisable(GLES20.GL_SCISSOR_TEST)
        }
        if (!EGL14.eglSwapBuffers(dpy, window)) {
            dropWindowSurface()
        }
    }

    private fun compileShader(type: Int, src: String): Int {
        val s = GLES20.glCreateShader(type)
        GLES20.glShaderSource(s, src)
        GLES20.glCompileShader(s)
        return s
    }

    private fun runSync(block: () -> Unit) {
        if (Thread.currentThread() === thread) {
            block()
            return
        }
        val latch = CountDownLatch(1)
        gl.post {
            try {
                block()
            } finally {
                latch.countDown()
            }
        }
        runCatching { latch.await(1500, TimeUnit.MILLISECONDS) }
    }

    private companion object {
        const val TAG = "AareStandaloneGL"
        const val EGL_RECORDABLE_ANDROID = 0x3142
        val REDRAW_BURST_MS = longArrayOf(60L, 180L, 450L, 900L)

        const val VERTEX_SHADER =
            "attribute vec4 aPos;\n" +
                "attribute vec4 aTex;\n" +
                "uniform mat4 uTexM;\n" +
                "varying vec2 vTex;\n" +
                "varying vec2 vNdc;\n" +
                "void main() {\n" +
                "  gl_Position = aPos;\n" +
                "  vTex = (uTexM * aTex).xy;\n" +
                "  vNdc = aPos.xy;\n" +
                "}\n"

        const val FRAGMENT_OES =
            "#extension GL_OES_EGL_image_external : require\n" +
                "precision mediump float;\n" +
                "varying vec2 vTex;\n" +
                "varying vec2 vNdc;\n" +
                "uniform samplerExternalOES sTex;\n" +
                "uniform float uCropMode;\n" +
                "uniform float uCornerRad;\n" +
                "uniform float uAspect;\n" +
                "void main() {\n" +
                "  vec4 c = texture2D(sTex, vTex);\n" +
                "  if (uCropMode > 0.5 && uCornerRad > 0.001) {\n" +
                "    vec2 halfSz = vec2(uAspect, 1.0);\n" +
                "    vec2 p = abs(vNdc) * halfSz;\n" +
                "    float r = uCornerRad * 2.0 * min(uAspect, 1.0);\n" +
                "    vec2 q = p - (halfSz - vec2(r));\n" +
                "    float dist = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;\n" +
                "    float mask = 1.0 - smoothstep(-0.015, 0.015, dist);\n" +
                "    c *= mask;\n" +
                "  }\n" +
                "  gl_FragColor = c;\n" +
                "}\n"

        val QUAD = floatArrayOf(
            -1f, -1f, 0f, 0f,
            1f, -1f, 1f, 0f,
            -1f, 1f, 0f, 1f,
            1f, 1f, 1f, 1f,
        )
    }
}
