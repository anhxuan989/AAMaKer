package net.prototux.aare.ui.car

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Display
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Popup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import net.prototux.aare.host.CarRuntime
import net.prototux.aare.launch.AppLauncher
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Known Vietnamese & international speed-camera / floating speedometer apps that natively spawn a
 * `TYPE_APPLICATION_OVERLAY` speed-limit bubble when minimized to Home.
 * Users can also enable or disable floating bubble support for ANY installed phone app in CAR OS settings.
 */
object KnownFloatingBubbleApps {
    val DEFAULT_PACKAGES: Set<String> = setOf(
        "vn.aimap.android.app", // AI Maps
        "vn.vietmap.live", // VietMap Live
        "com.vietmap.s2", // VietMap S2
        "com.vietmap.motrak",
        "com.gspeed.icar", // ICAR GSpeed
        "vn.icar.gspeed",
        "com.icar.gspeed",
        "com.ots.gsafepro", // GSafe Pro
        "com.esp32.mapshud", // Maps HUD
        "com.vov.radarbot",
        "com.lelic.radarbot_free", // Radarbot
        "com.lelic.radarbot_pro",
        "com.coccoc.trinhduyet",
        "com.wyn.auto", // Wyn speed alert
        "com.navitel", // Navitel
        "com.sygic.aura",
        "org.coolblick.velociraptor", // Velociraptor speed limit
        "com.pluscubed.velociraptor",
        "de.blitzer.plus",
        "de.blitzer",
        "com.tomtom.speedcams.android.map", // TomTom AmiGO
    )

    fun isFloatingCandidate(
        packageName: String,
        enabledPackages: Set<String>,
        disabledPackages: Set<String>,
        context: Context? = null,
    ): Boolean {
        if (packageName.isBlank()) return false
        if (packageName in disabledPackages) return false
        if (packageName in enabledPackages) return true
        if (packageName in DEFAULT_PACKAGES ||
            packageName.contains("aimap", ignoreCase = true) ||
            packageName.contains("vietmap", ignoreCase = true) ||
            packageName.contains("gspeed", ignoreCase = true) ||
            packageName.contains("gsafe", ignoreCase = true) ||
            packageName.contains("radarbot", ignoreCase = true) ||
            packageName.contains("velociraptor", ignoreCase = true)
        ) {
            return true
        }
        if (context != null) {
            return declaresOverlayOrPipSupport(context, packageName)
        }
        return false
    }

    /**
     * Auto-detects whether an installed phone app declares `SYSTEM_ALERT_WINDOW` (floating bubble)
     * or `supportsPictureInPicture` (`android:supportsPictureInPicture="true"`, e.g. AI Maps, HUDs,
     * video/map mini-windows) in its AndroidManifest!
     */
    fun declaresOverlayOrPipSupport(context: Context, packageName: String): Boolean {
        return runCatching {
            val pm = context.packageManager
            @Suppress("DEPRECATION")
            val flags = PackageManager.GET_PERMISSIONS or PackageManager.GET_ACTIVITIES
            val pi = if (Build.VERSION.SDK_INT >= 33) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, flags)
            }
            val hasOverlayPerm = pi.requestedPermissions?.any {
                it == android.Manifest.permission.SYSTEM_ALERT_WINDOW
            } == true
            if (hasOverlayPerm) return@runCatching true

            val hasPipActivity = pi.activities?.any { ai ->
                // ActivityInfo.FLAG_SUPPORTS_PICTURE_IN_PICTURE = 0x00400000 (1 shl 22)
                (ai.flags and 0x00400000) != 0
            } == true
            hasPipActivity
        }.getOrDefault(false)
    }
}

/**
 * Computes compact, minimalist car-screen pixel dimensions `(widthPx, heightPx)` for a floating
 * bubble or Picture-in-Picture HUD window so it NEVER covers a large chunk of the map/app underneath
 * (Project Rule #2: max ~21% of car viewport width and ~23% of car viewport height, preserving exact
 * aspect ratio).
 */
internal fun computeCompactCarFloatingSize(
    sourceWidthPx: Int,
    sourceHeightPx: Int,
    containerWidthPx: Int,
    containerHeightPx: Int,
    minTouchPx: Int,
): Pair<Int, Int> {
    val srcW = sourceWidthPx.coerceAtLeast(1)
    val srcH = sourceHeightPx.coerceAtLeast(1)
    val maxW = (containerWidthPx * 0.21f).coerceAtLeast(minTouchPx.toFloat() * 1.5f)
    val maxH = (containerHeightPx * 0.23f).coerceAtLeast(minTouchPx.toFloat() * 1.25f)
    // Scale oversized PiP windows (e.g. 756x378 on 1200x720 -> ~250x125) smoothly down while keeping tiny bubbles crisp
    val downScale = minOf(1f, maxW / srcW.toFloat(), maxH / srcH.toFloat())
    val outW = (srcW * downScale).roundToInt().coerceAtLeast(minTouchPx)
    val outH = (srcH * downScale).roundToInt().coerceAtLeast((minTouchPx * 0.85f).roundToInt())
    return outW to outH
}

/**
 * Minimalist floating bubble compositor layer rendered above [ContentArea] in Car OS
 * (Project Rule #2: zero extra buttons/chrome — renders ONLY the app's own compact speed bubble
 * with 100% touch pass-through everywhere outside the bubble's exact bounds!).
 *
 * Lifecycle (strictly matching user workflow):
 * 1. Inactive at boot / connection.
 * 2. Activates ONLY when the driver opens a floating-enabled app (e.g. VietMap Live) on Car OS
 *    and then presses the **Home** button on the Car OS Dock/Rail.
 * 3. Automatically hides while [packageName] itself is reopened full-screen or in Split-Screen,
 *    and re-appears when minimized via Home again.
 */
@Composable
internal fun FloatingBubbleOverlay(
    runtime: CarRuntime,
    packageName: String,
    visible: Boolean = true,
    onReopenAppFullScreen: () -> Unit,
    onDismiss: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val latestOnReopen by rememberUpdatedState(onReopenAppFullScreen)
    val latestOnDismiss by rememberUpdatedState(onDismiss)

    var containerSize by remember { mutableStateOf(IntSize(1280, 720)) }
    val launcher = remember(packageName) {
        AppLauncher(context.applicationContext, key = "float_$packageName")
    }
    val alive = remember(packageName) { AtomicBoolean(true) }

    var virtualDisplayId by remember(packageName) { mutableIntStateOf(-1) }
    // Overlay window state discovered via WindowManager:
    var bubbleFound by remember(packageName) { mutableStateOf(false) }
    var bubbleDisplayId by remember(packageName) { mutableIntStateOf(-1) }
    var bubbleFrame by remember(packageName) { mutableStateOf(Rect()) }
    var bubbleDispW by remember(packageName) { mutableIntStateOf(1280) }
    var bubbleDispH by remember(packageName) { mutableIntStateOf(720) }
    var display0Bitmap by remember(packageName) { mutableStateOf<Bitmap?>(null) }

    // Car-side independent position for Display-0 mirrored bubbles (defaults to top-start corner edge)
    var carBubbleX by remember(packageName) {
        mutableFloatStateOf(runtime.settings.floatingBubbleOffsetX)
    }
    var carBubbleY by remember(packageName) {
        mutableFloatStateOf(runtime.settings.floatingBubbleOffsetY)
    }
    var lastInteractionMs by remember(packageName) { mutableStateOf(SystemClock.uptimeMillis()) }
    var isIdleTranslucent by remember(packageName) { mutableStateOf(false) }
    var showControls by remember(packageName) { mutableStateOf(false) }

    val glBridge = remember(packageName) {
        val mainHandler = Handler(Looper.getMainLooper())
        var lastPulse = 0L
        StandaloneGlSurfaceBridge(
            transparentBackground = true,
            onFrameRendered = {
                val now = SystemClock.uptimeMillis()
                if (now - lastPulse >= 32L) {
                    lastPulse = now
                    mainHandler.post {
                        if (alive.get()) runtime.onExternalFrameRendered?.invoke()
                    }
                }
            },
        )
    }

    DisposableEffect(packageName, launcher, glBridge) {
        alive.set(true)
        onDispose {
            alive.set(false)
            glBridge.release()
            val keepPhoneDark = !runtime.disconnecting
            Thread { launcher.release(keepPhoneDark = keepPhoneDark) }.apply { isDaemon = true }.start()
        }
    }

    // Idle translucency timer (Project Rule #2: gently blend to ~88% opacity when untouched for 6s)
    LaunchedEffect(lastInteractionMs) {
        isIdleTranslucent = false
        delay(6_000L)
        isIdleTranslucent = true
    }

    // Auto-hide PiP-style controls after 3.5s of inactivity (Project Rule #2)
    LaunchedEffect(showControls, lastInteractionMs) {
        if (showControls) {
            delay(3_500L)
            showControls = false
        }
    }

    // Pre-connect the privileged helper (`AppLauncher`) in the background as soon as this composable
    // mounts (even while [visible] is false because the app is open full-screen!) so pressing Home
    // skips 100% of `su`/`app_process`/Shizuku cold-start latency!
    LaunchedEffect(packageName, launcher) {
        withContext(Dispatchers.IO) {
            if (alive.get()) launcher.connect()
        }
    }

    // Start floating background display + poll overlay window bounds/frames ONLY while [visible] is true,
    // while keeping [launcher] & [glBridge] warm across full-screen reopens so re-minimizing is instantaneous!
    LaunchedEffect(packageName, visible, containerSize) {
        if (!visible) {
            bubbleFound = false
            glBridge.updateSourceUvCrop(0f, 0f, 0f, 0f)
            return@LaunchedEffect
        }
        if (containerSize.width <= 64 || containerSize.height <= 64) return@LaunchedEffect
        val w = containerSize.width
        val h = containerSize.height
        val dpi = runtime.densityDpi.coerceIn(120, 640)

        withContext(Dispatchers.IO) {
            if (!alive.get()) return@withContext
            if (launcher.connect() && alive.get()) {
                // Mask output until FloatingWindowInspector / ATM resolves the exact PiP / overlay UV bounds
                glBridge.updateSourceUvCrop(0f, 0f, 0f, 0f)
                val inputSurface = glBridge.inputSurface(w, h, keepIndependentInputSize = true)
                if (inputSurface != null) {
                    val vdId = launcher.enterFloatingBubbleMode(
                        surface = inputSurface,
                        width = w,
                        height = h,
                        dpi = dpi,
                        pkg = packageName,
                        backdropPackage = context.packageName,
                    )
                    if (alive.get()) {
                        withContext(Dispatchers.Main) { virtualDisplayId = vdId }
                    }
                }
            }
        }

        // Fast initial discovery burst (every 90ms until first frame locks on), then ultra-low-CPU steady cadence:
        // - VirtualDisplay zero-copy GL path: frames stream at 60 FPS via SurfaceTexture! Bounds only need a light
        //   1800ms check via zero-process `findPinnedPipWindowFast` (< 0.5ms).
        // - Display 0 cropped Bitmap fallback: 400ms steady cadence.
        var consecutiveHits = 0
        var emptyMisses = 0
        while (isActive && alive.get()) {
            val onPhoneDisplay = bubbleFound && bubbleDisplayId == Display.DEFAULT_DISPLAY
            val bundle: Bundle? = withContext(Dispatchers.IO) {
                if (!launcher.connected) return@withContext null
                // Skip `dumpsys window` completely once locked onto VirtualDisplay PiP unless needed!
                launcher.pollFloatingOverlayState(packageName, includeFrame = !bubbleFound || onPhoneDisplay)
            }
            if (bundle != null && bundle.getBoolean("found", false)) {
                consecutiveHits++
                emptyMisses = 0
                val dispId = bundle.getInt("display_id", Display.DEFAULT_DISPLAY)
                val rect = Rect(
                    bundle.getInt("left", 0),
                    bundle.getInt("top", 0),
                    bundle.getInt("right", 0),
                    bundle.getInt("bottom", 0),
                )
                val dw = bundle.getInt("disp_w", w).coerceAtLeast(1)
                val dh = bundle.getInt("disp_h", h).coerceAtLeast(1)
                val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    bundle.getParcelable("bitmap", Bitmap::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    bundle.getParcelable("bitmap") as? Bitmap
                }

                bubbleFound = true
                bubbleDisplayId = dispId
                bubbleFrame = rect
                bubbleDispW = dw
                bubbleDispH = dh
                if (dispId > Display.DEFAULT_DISPLAY && (virtualDisplayId <= 0 || dispId == virtualDisplayId) && dw > 0 && dh > 0) {
                    val u0 = (rect.left.toFloat() / dw.toFloat()).coerceIn(0f, 1f)
                    val v0 = (rect.top.toFloat() / dh.toFloat()).coerceIn(0f, 1f)
                    val u1 = (rect.right.toFloat() / dw.toFloat()).coerceIn(0f, 1f)
                    val v1 = (rect.bottom.toFloat() / dh.toFloat()).coerceIn(0f, 1f)
                    val aspect = rect.width().toFloat() / rect.height().coerceAtLeast(1).toFloat()
                    val cornerFrac = if (aspect in 0.82f..1.22f && rect.width() < dw * 0.25f) 0.48f else 0.14f
                    glBridge.updateSourceUvCrop(u0, v0, u1, v1, cornerRadiusFraction = cornerFrac)
                } else {
                    glBridge.updateSourceUvCrop(0f, 0f, 0f, 0f)
                }
                if (dispId == Display.DEFAULT_DISPLAY && bmp != null) {
                    display0Bitmap = bmp
                    runtime.onExternalFrameRendered?.invoke()
                }
            } else {
                consecutiveHits = 0
                emptyMisses++
                bubbleFound = false
                glBridge.updateSourceUvCrop(0f, 0f, 0f, 0f)
                // Retry Home/PiP transition once if the previous full-screen display released slightly late
                if (emptyMisses == 4) {
                    withContext(Dispatchers.IO) {
                        val inputSurface = glBridge.inputSurface(w, h, keepIndependentInputSize = true)
                        if (inputSurface != null && alive.get()) {
                            val vdId = launcher.enterFloatingBubbleMode(
                                surface = inputSurface,
                                width = w,
                                height = h,
                                dpi = dpi,
                                pkg = packageName,
                                backdropPackage = context.packageName,
                            )
                            if (alive.get() && vdId > 0) {
                                withContext(Dispatchers.Main) { virtualDisplayId = vdId }
                            }
                        }
                    }
                }
            }

            val interval = when {
                !bubbleFound && emptyMisses < 8 -> 110L
                !bubbleFound -> 900L
                onPhoneDisplay -> 400L
                consecutiveHits < 3 -> 220L
                else -> 1_800L
            }
            delay(interval)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { sz ->
                if (sz.width > 0 && sz.height > 0 && sz != containerSize) {
                    containerSize = sz
                }
            },
    ) {
        val onVirtualDisplay = visible && bubbleFound && bubbleDisplayId > Display.DEFAULT_DISPLAY &&
            (virtualDisplayId <= 0 || bubbleDisplayId == virtualDisplayId)
        val minTouchPx = with(density) { 54.dp.roundToPx() }
        val edgeMarginPx = with(density) { 10.dp.roundToPx() }

        // Compute compact, minimalist dimensions on the car screen (max ~21% width, ~23% height)
        val (vdCompactW, vdCompactH) = if (onVirtualDisplay && bubbleFrame.width() > 0 && bubbleFrame.height() > 0) {
            computeCompactCarFloatingSize(
                sourceWidthPx = bubbleFrame.width(),
                sourceHeightPx = bubbleFrame.height(),
                containerWidthPx = containerSize.width,
                containerHeightPx = containerSize.height,
                minTouchPx = minTouchPx,
            )
        } else {
            minTouchPx to minTouchPx
        }

        val vdPosX = if (carBubbleX < 0f) {
            edgeMarginPx.toFloat()
        } else {
            carBubbleX.coerceIn(0f, (containerSize.width - vdCompactW).coerceAtLeast(0).toFloat())
        }
        val vdPosY = if (carBubbleY < 0f) {
            edgeMarginPx.toFloat()
        } else {
            carBubbleY.coerceIn(0f, (containerSize.height - vdCompactH).coerceAtLeast(0).toFloat())
        }
        val vdWidthDp = with(density) { vdCompactW.toDp() }
        val vdHeightDp = with(density) { vdCompactH.toDp() }

        // Path A: Compact, rounded, freely-draggable zero-copy GL SurfaceView for VirtualDisplay PiP / Overlay bubbles!
        // Uses `setZOrderOnTop(true)` + explicit `View.VISIBLE` / `View.GONE` + `setFixedSize` so it renders reliably
        // ABOVE every Car OS UI (Dashboard, App Grid, Google Maps, Split-Screen, CarApp templates, etc.)!
        if (onVirtualDisplay) {
            AndroidView(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = vdPosX
                        translationY = vdPosY
                    }
                    .size(vdWidthDp, vdHeightDp)
                    .alpha(if (isIdleTranslucent && !showControls) 0.88f else 1f),
                factory = { ctx ->
                    SurfaceView(ctx).apply {
                        setZOrderOnTop(true)
                        holder.setFormat(PixelFormat.TRANSLUCENT)
                        holder.setFixedSize(vdCompactW, vdCompactH)
                        tag = vdCompactW to vdCompactH
                        holder.addCallback(object : SurfaceHolder.Callback {
                            override fun surfaceCreated(holder: SurfaceHolder) {
                                val frame = holder.surfaceFrame
                                val sw = frame.width().takeIf { it > 0 } ?: vdCompactW
                                val sh = frame.height().takeIf { it > 0 } ?: vdCompactH
                                glBridge.attachOutput(holder.surface, sw, sh)
                            }

                            override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
                                if (width <= 0 || height <= 0) return
                                glBridge.attachOutput(holder.surface, width, height)
                            }

                            override fun surfaceDestroyed(holder: SurfaceHolder) {
                                glBridge.detachOutput()
                            }
                        })
                    }
                },
                update = { sv ->
                    if (sv.visibility != View.VISIBLE) sv.visibility = View.VISIBLE
                    val targetSize = vdCompactW to vdCompactH
                    if (sv.tag != targetSize) {
                        sv.tag = targetSize
                        sv.holder.setFixedSize(vdCompactW, vdCompactH)
                    }
                },
            )
        }

        if (onVirtualDisplay && bubbleDispW > 0 && bubbleDispH > 0) {
            // Selective Hit-Box ONLY over the compact widget:
            // - Drag smoothly repositions the compact floating bubble anywhere on the car screen
            // - Short tap toggles minimalist PiP-style controls (Expand to main app / Close)
            // - Long-press (> 480ms) reopens the main app immediately
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = vdPosX
                        translationY = vdPosY
                    }
                    .size(vdWidthDp, vdHeightDp)
                    .pointerInput(packageName, vdCompactW, vdCompactH) {
                        val slop = viewConfiguration.touchSlop
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            lastInteractionMs = SystemClock.uptimeMillis()
                            val downT = SystemClock.uptimeMillis()
                            var curX = if (carBubbleX < 0f) edgeMarginPx.toFloat() else carBubbleX
                            var curY = if (carBubbleY < 0f) edgeMarginPx.toFloat() else carBubbleY
                            var prevContainerX = curX + down.position.x
                            var prevContainerY = curY + down.position.y
                            var totalDragX = 0f
                            var totalDragY = 0f
                            var dragged = false
                            down.consume()

                            while (true) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: ev.changes.firstOrNull() ?: break
                                val containerX = curX + ch.position.x
                                val containerY = curY + ch.position.y
                                val dx = containerX - prevContainerX
                                val dy = containerY - prevContainerY
                                prevContainerX = containerX
                                prevContainerY = containerY
                                totalDragX += dx
                                totalDragY += dy
                                if (!dragged && hypot(totalDragX, totalDragY) > slop) {
                                    dragged = true
                                }
                                if (dragged) {
                                    curX = (curX + dx).coerceIn(0f, (containerSize.width - vdCompactW).coerceAtLeast(0).toFloat())
                                    curY = (curY + dy).coerceIn(0f, (containerSize.height - vdCompactH).coerceAtLeast(0).toFloat())
                                    carBubbleX = curX
                                    carBubbleY = curY
                                }
                                ch.consume()
                                if (!ch.pressed) {
                                    val upT = SystemClock.uptimeMillis()
                                    if (dragged) {
                                        runtime.settings.floatingBubbleOffsetX = curX
                                        runtime.settings.floatingBubbleOffsetY = curY
                                    } else if ((upT - downT) >= 480L) {
                                        showControls = false
                                        latestOnReopen()
                                    } else if (showControls) {
                                        showControls = false
                                        if (down.position.x < vdCompactW / 2f) {
                                            latestOnReopen()
                                        } else {
                                            latestOnDismiss()
                                        }
                                    } else {
                                        showControls = true
                                    }
                                    break
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (showControls) {
                    Popup(
                        alignment = Alignment.TopStart,
                        onDismissRequest = { showControls = false },
                    ) {
                        Box(modifier = Modifier.size(vdWidthDp, vdHeightDp)) {
                            FloatingPipControls(
                                onExpand = {
                                    showControls = false
                                    latestOnReopen()
                                },
                                onClose = {
                                    showControls = false
                                    latestOnDismiss()
                                },
                            )
                        }
                    }
                }
            }
        } else if (visible && bubbleFound && bubbleDisplayId == Display.DEFAULT_DISPLAY) {
            // Path B (Universal Non-Root / No-LSPosed fallback):
            // App's floating service posted its bubble onto Display 0 -> render the cropped speed bubble
            // cleanly on the car edge, independently draggable on the car screen!
            val bmp = display0Bitmap
            if (bmp != null && !bmp.isRecycled) {
                val (bubbleW, bubbleH) = computeCompactCarFloatingSize(
                    sourceWidthPx = bmp.width,
                    sourceHeightPx = bmp.height,
                    containerWidthPx = containerSize.width,
                    containerHeightPx = containerSize.height,
                    minTouchPx = minTouchPx,
                )
                val resolvedX = if (carBubbleX < 0f) {
                    edgeMarginPx.toFloat()
                } else {
                    carBubbleX.coerceIn(0f, (containerSize.width - bubbleW).coerceAtLeast(0).toFloat())
                }
                val resolvedY = if (carBubbleY < 0f) {
                    edgeMarginPx.toFloat()
                } else {
                    carBubbleY.coerceIn(0f, (containerSize.height - bubbleH).coerceAtLeast(0).toFloat())
                }

                val wDp = with(density) { bubbleW.toDp() }
                val hDp = with(density) { bubbleH.toDp() }

                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            translationX = resolvedX
                            translationY = resolvedY
                        }
                        .size(wDp, hDp)
                        .clip(RoundedCornerShape(percent = 28))
                        .alpha(if (isIdleTranslucent && !showControls) 0.86f else 1f)
                        .pointerInput(packageName, bubbleW, bubbleH) {
                            val slop = viewConfiguration.touchSlop
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                lastInteractionMs = SystemClock.uptimeMillis()
                                val downT = SystemClock.uptimeMillis()
                                var curX = if (carBubbleX < 0f) edgeMarginPx.toFloat() else carBubbleX
                                var curY = if (carBubbleY < 0f) edgeMarginPx.toFloat() else carBubbleY
                                var prevContainerX = curX + down.position.x
                                var prevContainerY = curY + down.position.y
                                var totalDragX = 0f
                                var totalDragY = 0f
                                var dragged = false
                                down.consume()

                                while (true) {
                                    val ev = awaitPointerEvent()
                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: ev.changes.firstOrNull() ?: break
                                    val containerX = curX + ch.position.x
                                    val containerY = curY + ch.position.y
                                    val dx = containerX - prevContainerX
                                    val dy = containerY - prevContainerY
                                    prevContainerX = containerX
                                    prevContainerY = containerY
                                    totalDragX += dx
                                    totalDragY += dy
                                    if (!dragged && hypot(totalDragX, totalDragY) > slop) {
                                        dragged = true
                                    }
                                    if (dragged) {
                                        curX = (curX + dx).coerceIn(0f, (containerSize.width - bubbleW).coerceAtLeast(0).toFloat())
                                        curY = (curY + dy).coerceIn(0f, (containerSize.height - bubbleH).coerceAtLeast(0).toFloat())
                                        carBubbleX = curX
                                        carBubbleY = curY
                                    }
                                    ch.consume()
                                    if (!ch.pressed) {
                                        val upT = SystemClock.uptimeMillis()
                                        if (dragged) {
                                            runtime.settings.floatingBubbleOffsetX = curX
                                            runtime.settings.floatingBubbleOffsetY = curY
                                        } else if ((upT - downT) >= 500L) {
                                            showControls = false
                                            latestOnReopen()
                                        } else {
                                            showControls = !showControls
                                        }
                                        break
                                    }
                                }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = packageName,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (showControls) {
                        FloatingPipControls(
                            onExpand = {
                                showControls = false
                                latestOnReopen()
                            },
                            onClose = {
                                showControls = false
                                latestOnDismiss()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingPipControls(
    onExpand: () -> Unit,
    onClose: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(percent = 24)),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onExpand,
                modifier = Modifier
                    .size(32.dp)
                    .background(Color.White.copy(alpha = 0.2f), CircleShape),
            ) {
                Icon(
                    imageVector = Icons.Rounded.OpenInFull,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(32.dp)
                    .background(Color.White.copy(alpha = 0.2f), CircleShape),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
