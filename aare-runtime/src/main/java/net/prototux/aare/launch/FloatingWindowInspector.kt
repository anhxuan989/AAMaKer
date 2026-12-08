package net.prototux.aare.launch

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.Display
import android.view.SurfaceControl
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

/**
 * Helper used by [LaunchHostService] to locate active `TYPE_APPLICATION_OVERLAY` (2038) floating
 * bubble windows belonging to a target navigation/speedometer package (e.g. VietMap Live, GSpeed,
 * Radarbot, Navitel) and optionally crop its visible widget bounds.
 */
internal object FloatingWindowInspector {
    private const val TAG = "AareFloatingInspect"

    data class OverlayWindowInfo(
        val displayId: Int,
        val left: Int,
        val top: Int,
        val right: Int,
        val bottom: Int,
        val displayWidth: Int,
        val displayHeight: Int,
        val layerName: String = "",
    ) {
        val width: Int get() = right - left
        val height: Int get() = bottom - top
        fun toRect(): Rect = Rect(left, top, right, bottom)
    }

    private val displayHeaderRegex = Regex("""mDisplayId=(\d+)""")
    private val displayInitSizeRegex = Regex("""init=(\d+)x(\d+)""")
    private val displayCurSizeRegex = Regex("""cur=(\d+)x(\d+)""")
    private val windowHeaderRegex = Regex("""Window #\d+\s+Window\{[0-9a-fA-F]+\s+u\d+\s+([^\s}]+)\}""")
    private val tyOverlayRegex = Regex("""ty=(?:APPLICATION_OVERLAY|2038|SYSTEM_ALERT|2003|PHONE|2002)\b""")
    private val pinnedModeRegex = Regex("""(?:mWindowingMode=pinned|mode=pinned)\b""")
    private val isOnScreenRegex = Regex("""(?:mHasSurface=true|isOnScreen=true|isVisible=true)""")
    private val frameRegex = Regex("""Frames:\s*containing=\[[^\]]+\]\s*parent=\[[^\]]+\]\s*display=\[[^\]]+\](?:.*?frame=\[(\d+),(\d+)\]\[(\d+),(\d+)\])?""")
    private val mFrameRegex = Regex("""mFrame=\[(\d+),(\d+)\]\[(\d+),(\d+)\]""")
    private val shownFrameRegex = Regex("""ShownFrame=\[(\d+(?:\.\d+)?),(\d+(?:\.\d+)?)\]\[(\d+(?:\.\d+)?),(\d+(?:\.\d+)?)\]""")

    /**
     * Parses `dumpsys window windows` (available in UID 2000 shell / root) to find any visible
     * `TYPE_APPLICATION_OVERLAY` window owned by [packageName], preferring [preferredDisplayId]
     * when present and falling back to `Display.DEFAULT_DISPLAY` (0).
     */
    fun findOverlayWindow(
        packageName: String,
        preferredDisplayId: Int,
        resolveLogicalSize: (Int) -> Pair<Int, Int>,
    ): OverlayWindowInfo? {
        val pkg = packageName.trim()
        if (pkg.isEmpty() || !pkg.all { it.isLetterOrDigit() || it == '.' || it == '_' }) return null

        val output = runCatching {
            val proc = ProcessBuilder("dumpsys", "window", "windows")
                .redirectErrorStream(true)
                .start()
            val text = BufferedReader(InputStreamReader(proc.inputStream)).use { it.readText() }
            proc.waitFor(1500, TimeUnit.MILLISECONDS)
            text
        }.getOrNull() ?: return null

        return parseOverlayWindowFromDumpsys(output, pkg, preferredDisplayId, resolveLogicalSize)
    }

    internal fun parseOverlayWindowFromDumpsys(
        dumpsysText: String,
        packageName: String,
        preferredDisplayId: Int,
        resolveLogicalSize: (Int) -> Pair<Int, Int>,
    ): OverlayWindowInfo? {
        val candidates = ArrayList<OverlayWindowInfo>(2)
        val blocks = dumpsysText.split("Window #")
        val globalDispSizes = HashMap<Int, Pair<Int, Int>>()

        // Pre-scan display logical sizes if listed
        var currentScanDisplayId = -1
        for (line in dumpsysText.lineSequence()) {
            if (line.contains("Display:") && line.contains("mDisplayId=")) {
                currentScanDisplayId = displayHeaderRegex.find(line)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: -1
            }
            if (currentScanDisplayId >= 0) {
                val cur = displayCurSizeRegex.find(line) ?: displayInitSizeRegex.find(line)
                if (cur != null) {
                    val w = cur.groupValues[1].toIntOrNull() ?: 0
                    val h = cur.groupValues[2].toIntOrNull() ?: 0
                    if (w > 0 && h > 0) {
                        globalDispSizes[currentScanDisplayId] = w to h
                        currentScanDisplayId = -1
                    }
                }
            }
        }

        for (i in 1 until blocks.size) {
            val block = "Window #" + blocks[i]
            val headerEnd = block.indexOf('\n').let { if (it < 0) block.length else it }
            val header = block.substring(0, headerEnd)
            if (!header.contains(packageName) && !block.contains("package=$packageName") && !block.contains("mOwnerPackage=$packageName")) {
                continue
            }
            val isOverlayType = tyOverlayRegex.containsMatchIn(block)
            val isPinnedPip = pinnedModeRegex.containsMatchIn(block)
            if (!isOverlayType && !isPinnedPip) continue
            if (!isOnScreenRegex.containsMatchIn(block) || block.contains("mViewVisibility=0x8") || block.contains("mViewVisibility=0x4")) {
                continue
            }

            val dispId = displayHeaderRegex.find(block)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: Display.DEFAULT_DISPLAY
            val bounds = extractFrameBounds(block) ?: continue
            val bw = bounds[2] - bounds[0]
            val bh = bounds[3] - bounds[1]
            if (bw <= 4 || bh <= 4) continue

            val (lw, lh) = resolveLogicalSize(dispId).takeIf { it.first > 0 && it.second > 0 }
                ?: globalDispSizes[dispId]
                ?: (1080 to 2400)
            // Ignore full-screen dim/scrim overlays (> 88% of both width and height) so only floating bubbles/HUDs match
            if (bw > lw * 0.88f && bh > lh * 0.88f) continue

            val title = windowHeaderRegex.find(header)?.groupValues?.getOrNull(1).orEmpty()
            candidates += OverlayWindowInfo(
                displayId = dispId,
                left = bounds[0],
                top = bounds[1],
                right = bounds[2],
                bottom = bounds[3],
                displayWidth = lw,
                displayHeight = lh,
                layerName = title,
            )
        }

        if (candidates.isEmpty()) return null
        return candidates.firstOrNull { it.displayId == preferredDisplayId && preferredDisplayId > 0 }
            ?: candidates.firstOrNull { it.displayId == Display.DEFAULT_DISPLAY }
            ?: candidates.first()
    }

    private fun extractFrameBounds(block: String): IntArray? {
        mFrameRegex.find(block)?.let { m ->
            val l = m.groupValues[1].toIntOrNull()
            val t = m.groupValues[2].toIntOrNull()
            val r = m.groupValues[3].toIntOrNull()
            val b = m.groupValues[4].toIntOrNull()
            if (l != null && t != null && r != null && b != null && r > l && b > t) {
                return intArrayOf(l, t, r, b)
            }
        }
        for (line in block.lineSequence()) {
            val trimmed = line.trim()
            if (trimmed.startsWith("Frames:") || trimmed.startsWith("frame=")) {
                val idx = trimmed.indexOf("frame=[")
                if (idx >= 0) {
                    val sub = trimmed.substring(idx + 6)
                    val coords = Regex("""\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]""").find(sub)
                    if (coords != null) {
                        val l = coords.groupValues[1].toIntOrNull() ?: 0
                        val t = coords.groupValues[2].toIntOrNull() ?: 0
                        val r = coords.groupValues[3].toIntOrNull() ?: 0
                        val b = coords.groupValues[4].toIntOrNull() ?: 0
                        if (r > l && b > t) return intArrayOf(l, t, r, b)
                    }
                }
            }
        }
        shownFrameRegex.find(block)?.let { m ->
            val l = m.groupValues[1].toFloatOrNull()?.toInt()
            val t = m.groupValues[2].toFloatOrNull()?.toInt()
            val r = m.groupValues[3].toFloatOrNull()?.toInt()
            val b = m.groupValues[4].toFloatOrNull()?.toInt()
            if (l != null && t != null && r != null && b != null && r > l && b > t) {
                return intArrayOf(l, t, r, b)
            }
        }
        return null
    }

    /**
     * Reads the exact pixel region [crop] on Display 0 when a floating app's `TYPE_APPLICATION_OVERLAY`
     * window stays anchored on Display 0 (without LSPosed), converting hardware buffer to a clean
     * software `ARGB_8888` [Bitmap] ready for Compose rendering.
     */
    @SuppressLint("PrivateApi", "DiscouragedPrivateApi")
    fun captureBubbleRegionOnDefaultDisplay(crop: Rect): Bitmap? {
        if (crop.width() <= 4 || crop.height() <= 4) return null
        val w = crop.width().coerceAtMost(900)
        val h = crop.height().coerceAtMost(900)
        val safeCrop = Rect(crop.left, crop.top, crop.left + w, crop.top + h)

        // 1. Android 14+ (API 34+) WindowManager / SurfaceControl DisplayCaptureArgs reflection
        if (Build.VERSION.SDK_INT >= 31) {
            runCatching {
                val scClass = SurfaceControl::class.java
                val token = resolveInternalDisplayToken(scClass)
                if (token != null) {
                    val dcaBuilderCls = Class.forName("android.window.ScreenCapture\$DisplayCaptureArgs\$Builder")
                    val builder = dcaBuilderCls.getDeclaredConstructor(android.os.IBinder::class.java).apply { isAccessible = true }.newInstance(token)
                    runCatching {
                        dcaBuilderCls.getMethod("setSourceCrop", Rect::class.java).invoke(builder, safeCrop)
                    }
                    runCatching {
                        dcaBuilderCls.getMethod("setSize", Int::class.javaPrimitiveType, Int::class.javaPrimitiveType).invoke(builder, w, h)
                    }
                    val buildMethod = dcaBuilderCls.getMethod("build")
                    val args = buildMethod.invoke(builder)
                    val screenCaptureCls = Class.forName("android.window.ScreenCapture")
                    val capMethod = screenCaptureCls.methods.firstOrNull {
                        it.name == "captureDisplay" && it.parameterTypes.size == 1
                    }
                    val bufferHolder = capMethod?.invoke(null, args)
                    val bmp = bufferHolder?.javaClass?.getMethod("asBitmap")?.invoke(bufferHolder) as? Bitmap
                    if (bmp != null) {
                        val soft = bmp.copy(Bitmap.Config.ARGB_8888, false)
                        bmp.recycle()
                        return soft
                    }
                }
            }.onFailure { Log.d(TAG, "ScreenCapture.captureDisplay fallback: ${it.message}") }
        }

        // 2. Android 9–13 SurfaceControl.screenshot(Rect, w, h, rotation)
        runCatching {
            val scClass = SurfaceControl::class.java
            for (m in scClass.declaredMethods) {
                if (m.name != "screenshot") continue
                m.isAccessible = true
                val p = m.parameterTypes
                if (p.size == 4 && p[0] == Rect::class.java && p[1] == Int::class.javaPrimitiveType && p[2] == Int::class.javaPrimitiveType && p[3] == Int::class.javaPrimitiveType) {
                    val raw = m.invoke(null, safeCrop, w, h, 0) as? Bitmap
                    if (raw != null) {
                        val soft = raw.copy(Bitmap.Config.ARGB_8888, false)
                        raw.recycle()
                        return soft
                    }
                }
            }
        }
        return null
    }

    @SuppressLint("PrivateApi")
    private fun resolveInternalDisplayToken(scClass: Class<*>): android.os.IBinder? {
        runCatching {
            val m = scClass.getDeclaredMethod("getInternalDisplayToken").apply { isAccessible = true }
            (m.invoke(null) as? android.os.IBinder)?.let { return it }
        }
        runCatching {
            val dcClass = Class.forName("com.android.server.display.DisplayControl")
            val getIds = dcClass.getDeclaredMethod("getPhysicalDisplayIds").apply { isAccessible = true }
            val ids = getIds.invoke(null) as? LongArray
            val first = ids?.firstOrNull() ?: 0L
            val getToken = dcClass.getDeclaredMethod("getPhysicalDisplayToken", Long::class.javaPrimitiveType).apply { isAccessible = true }
            (getToken.invoke(null, first) as? android.os.IBinder)?.let { return it }
        }
        runCatching {
            val getIds = scClass.getDeclaredMethod("getPhysicalDisplayIds").apply { isAccessible = true }
            val ids = getIds.invoke(null) as? LongArray
            val first = ids?.firstOrNull() ?: 0L
            val getToken = scClass.getDeclaredMethod("getPhysicalDisplayToken", Long::class.javaPrimitiveType).apply { isAccessible = true }
            return getToken.invoke(null, first) as? android.os.IBinder
        }
        return null
    }
}
