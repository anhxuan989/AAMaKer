package net.prototux.aare.ui.car

import android.graphics.SurfaceTexture
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Security
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.prototux.aare.R
import net.prototux.aare.host.Assistants
import net.prototux.aare.host.CarRuntime
import net.prototux.aare.launch.AppLauncher
import net.prototux.aare.launch.LaunchEvent
import net.prototux.aare.launch.LaunchHelper
import net.prototux.aare.launch.LaunchModel
import net.prototux.aare.launch.LaunchSession
import net.prototux.aare.launch.Picture
import net.prototux.aare.media.Pill
import net.prototux.aare.media.Placeholder
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

private val NEXT_LAUNCHER_INSTANCE_ID = AtomicInteger(0)

/**
 * Hosts an ordinary phone app's native UI on the car screen (YouTube, Google Maps, Waze, VietMap,
 * Zalo, browsers, games…).
 *
 * Uses [SurfaceView] + [StandaloneGlSurfaceBridge] (`GL_TEXTURE_EXTERNAL_OES`) so the privileged
 * `VirtualDisplay` frames composite directly through SurfaceFlinger into AARE's hardware
 * `MediaCodec` encoder without `TextureView` presentation stalls or black screens.
 */
@Composable
internal fun StandaloneAppScreen(
    runtime: CarRuntime,
    driving: Boolean,
    packageName: String,
    modifier: Modifier,
    /** While [driving], the app keeps playing under the card ("audio only"), rather than being paused. */
    audioOnly: Boolean = false,
    /** Handles the car's Back instead of the launched app (true if handled), e.g. to close a media app's video. */
    onBack: (() -> Boolean)? = null,
    /**
     * After a drive, hand the app (still running on its display) the new surface instead of
     * relaunching it: for a media app's video, where a relaunch would end playback.
     */
    resumeAfterDrive: Boolean = false,
    /** Launches the navigation package directly into its 3D Car Driving HUD (`google.navigation:` free-drive). */
    drivingNavMode: Boolean = false,
    /** Attaches to an already-running navigation session without clearing its active route (for Dashboard NavCard). */
    preserveNavigationRoute: Boolean = false,
    /** Optional density multiplier (e.g. < 1f for compact Dashboard cards so maps fit more viewport). */
    dpiScale: Float = 1f,
    /** The car app this is the screen of, which Back is looked up by: a media app's video is its media app's. */
    appId: String = if (drivingNavMode) CarRuntime.carDrivingId(packageName) else CarRuntime.standaloneId(packageName),
    /** Whose helper this screen binds: one per app and role, so a screen that closes never ends another's. */
    helperKey: String = AppLauncher.appKey(packageName),
) {
    val effectiveDpi = (runtime.densityDpi * dpiScale).toInt().coerceIn(120, 640)
    val context = LocalContext.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var attempt by remember(packageName, appId) { mutableIntStateOf(0) }
    val instanceId = remember(packageName, appId, attempt) { NEXT_LAUNCHER_INSTANCE_ID.incrementAndGet() }
    var started by remember(packageName, appId, attempt) { mutableStateOf(false) }
    var firstFrameReady by remember(packageName, appId, attempt) { mutableStateOf(false) }
    var failed by remember(packageName, appId, attempt) { mutableStateOf(false) }
    var helperDied by remember(packageName, appId, attempt) { mutableStateOf(false) }
    val launcher = remember(packageName, appId, attempt, instanceId, helperKey) {
        AppLauncher(context, key = "${helperKey}_${appId}_$instanceId", onDeath = {
            mainHandler.post {
                started = false
                helperDied = true
            }
        })
    }

    val backOverride by rememberUpdatedState(onBack)
    DisposableEffect(launcher, appId) {
        var disposed = false
        val back: () -> Boolean = {
            backOverride?.invoke() ?: run {
                if (!launcher.connected || !launcher.hasVisibleTask()) {
                    false
                } else {
                    val t = android.os.SystemClock.uptimeMillis()
                    launcher.key(t, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK)
                    launcher.key(t, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK)
                    // If KEYCODE_BACK just closed the phone app's root activity, exit cleanly to Launcher
                    // instead of leaving an empty black VirtualDisplay.
                    Thread {
                        runCatching {
                            Thread.sleep(240L)
                            if (!disposed && launcher.connected && !launcher.hasVisibleTask()) {
                                mainHandler.post {
                                    if (!disposed) runtime.onStandaloneAppExited(appId)
                                }
                            }
                        }
                    }.apply { isDaemon = true }.start()
                    true
                }
            }
        }
        runtime.registerScreenBack(appId, back)
        onDispose {
            disposed = true
            runtime.unregisterScreenBack(appId, back)
            runtime.standaloneViews.remove(packageName)
            val keepPhoneDark = !runtime.disconnecting
            Thread { launcher.release(keepPhoneDark = keepPhoneDark) }.apply { isDaemon = true }.start()
        }
    }

    val latestRuntime by rememberUpdatedState(runtime)
    val pendingView = runtime.standaloneViews[packageName]
    LaunchedEffect(started, pendingView) {
        if (started && pendingView != null) {
            runtime.standaloneViews.remove(packageName)
            val ok = withContext(Dispatchers.IO) { launcher.view(pendingView, packageName) }
            if (!ok) latestRuntime.noticeDestinationNotOpened()
        }
    }

    val keyboardInCar = !runtime.ui.drivingRestricted
    LaunchedEffect(started, keyboardInCar) {
        if (started) withContext(Dispatchers.IO) { launcher.keyboardInCar(keyboardInCar) }
    }

    Box(modifier.background(Color.Black)) {
        if (!driving) {
            // On a car with a knob and no touch, a cursor stands in for the finger.
            CursorPane(Modifier.fillMaxSize()) {
                LaunchedAppSurface(
                    launcher = launcher,
                    packageName = packageName,
                    dpi = effectiveDpi,
                    modifier = Modifier.fillMaxSize(),
                    start = { surface, w, h ->
                        launcher.keyboardInCar(!runtime.ui.drivingRestricted)
                        when {
                            preserveNavigationRoute -> launcher.attachNavigationIfRunning(
                                surface, w, h, effectiveDpi, packageName, runtime.settings.standaloneKeepScreenAwake,
                            )
                            drivingNavMode -> launcher.startDrivingNav(
                                surface, w, h, effectiveDpi, packageName, runtime.settings.standaloneKeepScreenAwake,
                            )
                            else -> launcher.start(
                                surface, w, h, effectiveDpi, packageName, runtime.settings.standaloneKeepScreenAwake,
                            )
                        }
                    },
                    onStarted = { ok ->
                        started = ok
                        failed = !ok
                        if (ok) helperDied = false
                    },
                    onFirstFrame = {
                        if (!firstFrameReady) firstFrameReady = true
                        runtime.onExternalFrameRendered?.invoke()
                    },
                    onFramePulse = {
                        runtime.onExternalFrameRendered?.invoke()
                    },
                    resumeInstead = { started && (resumeAfterDrive || audioOnly) },
                )
            }
            // Project Rule #2 (Minimalist Car Screen UI): Zero permanent banners obstructing the launched app!
            if (helperDied) {
                Column(
                    modifier = Modifier.fillMaxSize().background(Color.Black).padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    NotRunning(R.string.carapp_error_stopped, packageName)
                    Spacer(Modifier.height(16.dp))
                    Pill(
                        text = stringResource(R.string.common_try_again),
                        selected = true,
                        onClick = { attempt++ },
                    )
                }
            } else if (failed) {
                Column(
                    modifier = Modifier.fillMaxSize().background(Color.Black).padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Placeholder(
                        text = stringResource(R.string.standalone_need_privilege_car),
                        loading = false,
                        modifier = Modifier.weight(1f, fill = false),
                        icon = Icons.Rounded.Security,
                    )
                    Spacer(Modifier.height(16.dp))
                    Pill(
                        text = stringResource(R.string.common_try_again),
                        selected = true,
                        onClick = { attempt++ },
                    )
                }
            } else if (!started || !firstFrameReady) {
                Placeholder(
                    text = stringResource(R.string.standalone_starting),
                    loading = true,
                    modifier = Modifier.background(Color.Black.copy(alpha = 0.72f)),
                )
            }
        } else {
            if (audioOnly) Placeholder(stringResource(R.string.standalone_audio_only_driving), loading = false, icon = Icons.Rounded.Headphones)
            else Placeholder(stringResource(R.string.standalone_paused_driving), loading = false, icon = Icons.Rounded.PauseCircle)
        }
    }
}

/** Says, over the black screen, why [packageName] isn't on it: [message] with the app's name. */
@Composable
private fun NotRunning(message: Int, packageName: String) {
    val context = LocalContext.current
    val label = remember(packageName) { Assistants.label(context, packageName) ?: packageName }
    Placeholder(stringResource(message, label), loading = false)
}

/**
 * Renders a launched phone app's `VirtualDisplay` into a `SurfaceView` via [StandaloneGlSurfaceBridge]
 * and forwards head-unit multi-touch gestures (with accurate multi-step click timing) to that display.
 */
@Composable
internal fun LaunchedAppSurface(
    launcher: AppLauncher,
    packageName: String,
    /** The car screen's density, for the display. */
    dpi: Int,
    modifier: Modifier,
    /** Creates the display into the surface (width, height) and launches the app: its id, or < 0. */
    start: (Surface, Int, Int) -> Int,
    onStarted: (Boolean) -> Unit,
    onFirstFrame: () -> Unit = {},
    onFramePulse: () -> Unit = {},
    /** True to hand a new surface to the app already running on its display instead of starting it again. */
    resumeInstead: () -> Boolean = { false },
) {
    val shown = remember(launcher) { AtomicBoolean(true) }
    val latestStart by rememberUpdatedState(start)
    val latestOnStarted by rememberUpdatedState(onStarted)
    val latestOnFirstFrame by rememberUpdatedState(onFirstFrame)
    val latestOnFramePulse by rememberUpdatedState(onFramePulse)
    val latestDpi by rememberUpdatedState(dpi)
    val latestResumeInstead by rememberUpdatedState(resumeInstead)

    val glBridge = remember(launcher) {
        val mainHandler = Handler(Looper.getMainLooper())
        val notifiedFirst = AtomicBoolean(false)
        var lastPulseMs = 0L
        StandaloneGlSurfaceBridge(
            onFrameRendered = {
                if (notifiedFirst.compareAndSet(false, true)) {
                    mainHandler.post { if (shown.get()) latestOnFirstFrame() }
                } else {
                    val now = android.os.SystemClock.uptimeMillis()
                    if (now - lastPulseMs >= 32L) {
                        lastPulseMs = now
                        mainHandler.post { if (shown.get()) latestOnFramePulse() }
                    }
                }
            },
        )
    }

    val touchForwarder = remember(launcher) {
        MultiTouchForwarder { cmd ->
            launcher.touchMulti(cmd.downTime, cmd.eventTime, cmd.action, cmd.pointerIds, cmd.xs, cmd.ys)
        }
    }

    DisposableEffect(launcher, glBridge, touchForwarder) {
        shown.set(true)
        onDispose {
            shown.set(false)
            touchForwarder.cancelIfActive(android.os.SystemClock.uptimeMillis())
            glBridge.release()
        }
    }

    key(launcher) {
        val displayStarted = remember(launcher) { AtomicBoolean(false) }
        AndroidView(
            modifier = modifier.clipToBounds(),
            factory = { ctx ->
                SurfaceView(ctx).apply {
                    holder.addCallback(object : SurfaceHolder.Callback {
                        override fun surfaceCreated(holder: SurfaceHolder) = Unit

                        override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
                            if (width <= 0 || height <= 0) return
                            glBridge.attachOutput(holder.surface, width, height)
                            val targetInput = glBridge.inputSurface(width, height) ?: return
                            if (latestResumeInstead() || displayStarted.get()) {
                                Thread {
                                    if (shown.get()) {
                                        launcher.resize(targetInput, width, height, latestDpi)
                                    }
                                }.apply { isDaemon = true }.start()
                                return
                            }
                            displayStarted.set(true)
                            Thread {
                                val id = if (shown.get() && launcher.connect() && shown.get()) {
                                    latestStart(targetInput, width, height)
                                } else {
                                    -1
                                }
                                if (!shown.get()) {
                                    launcher.release(keepPhoneDark = true)
                                    return@Thread
                                }
                                if (id < 0) {
                                    displayStarted.set(false)
                                }
                                Handler(Looper.getMainLooper()).post {
                                    if (shown.get()) {
                                        latestOnStarted(id >= 0)
                                        if (id >= 0 && glBridge.hasRenderedFrame) {
                                            latestOnFirstFrame()
                                        }
                                    }
                                }
                            }.apply { isDaemon = true; name = "aare-app-start" }.start()
                        }

                        override fun surfaceDestroyed(holder: SurfaceHolder) {
                            glBridge.detachOutput()
                        }
                    })
                }
            },
        )
    }

    // Forward full multi-touch gestures (pinch-to-zoom, 2-finger rotate/tilt, multi-button game touches)
    // from the head unit to the launched app's display.
    Box(modifier.pointerInput(launcher, packageName, touchForwarder) {
        awaitEachGesture {
            val firstDown = awaitFirstDown(requireUnconsumed = false)
            val t0 = android.os.SystemClock.uptimeMillis()
            touchForwarder.onEvent(
                nowUptimeMs = t0,
                changes = listOf(
                    TouchPointerSample(
                        id = firstDown.id.value,
                        pressed = true,
                        previousPressed = false,
                        x = firstDown.position.x,
                        y = firstDown.position.y,
                    ),
                ),
            )
            firstDown.consume()
            while (true) {
                val event = awaitPointerEvent()
                val now = android.os.SystemClock.uptimeMillis()
                val samples = event.changes.map { ch ->
                    TouchPointerSample(
                        id = ch.id.value,
                        pressed = ch.pressed,
                        previousPressed = ch.previousPressed,
                        x = ch.position.x,
                        y = ch.position.y,
                    )
                }
                touchForwarder.onEvent(nowUptimeMs = now, changes = samples)
                event.changes.forEach { it.consume() }
                if (event.changes.none { it.pressed }) {
                    break
                }
            }
        }
    })
}

/**
 * [LaunchSession]-driven overload of [LaunchedAppSurface], used by [net.prototux.aare.host.StandaloneAssistantBar].
 */
@Composable
internal fun LaunchedAppSurface(
    model: LaunchModel,
    session: LaunchSession,
    packageName: String,
    dpi: Int,
    modifier: Modifier,
    start: (LaunchHelper, Surface, Int, Int) -> Int,
    onStarted: (Boolean) -> Unit = {},
    resumeAfterDrive: Boolean = false,
    audioOnly: Boolean = false,
) {
    val number = remember(model) { AtomicInteger() }
    DisposableEffect(model) {
        number.set(model.show())
        onDispose { model.send(LaunchEvent.SurfaceGone) }
    }
    val latestStart by rememberUpdatedState(start)
    val latestOnStarted by rememberUpdatedState(onStarted)
    val latestDpi by rememberUpdatedState(dpi)
    val latestResumeAfterDrive by rememberUpdatedState(resumeAfterDrive)
    val latestAudioOnly by rememberUpdatedState(audioOnly)
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextureView(ctx).apply {
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                        session.surfaceAvailable(
                            LaunchEvent.SurfaceAvailable(number.get(), latestResumeAfterDrive, latestAudioOnly),
                            Picture(Surface(st), w, h),
                            latestDpi,
                            start = { helper, picture -> latestStart(helper, picture.surface, picture.width, picture.height) },
                            onStarted = { latestOnStarted(it) },
                        )
                    }

                    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {
                        session.surfaceResized(Picture(Surface(st), w, h), latestDpi)
                    }

                    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                        model.send(LaunchEvent.SurfaceDestroyed)
                        return true
                    }

                    override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                }
            }
        },
    )
    Box(modifier.pointerInput(session, packageName) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val t0 = down.uptimeMillis
            session.touch(t0, t0, MotionEvent.ACTION_DOWN, down.position.x, down.position.y, 0)
            down.consume()
            while (true) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                if (change.pressed) {
                    session.touch(t0, change.uptimeMillis, MotionEvent.ACTION_MOVE, change.position.x, change.position.y, 0)
                    change.consume()
                } else {
                    session.touch(t0, change.uptimeMillis, MotionEvent.ACTION_UP, change.position.x, change.position.y, 0)
                    change.consume()
                    break
                }
            }
        }
    })
}

internal data class TouchPointerSample(
    val id: Long,
    val pressed: Boolean,
    val previousPressed: Boolean,
    val x: Float,
    val y: Float,
)

internal class InjectedMultiTouch(
    val downTime: Long,
    val eventTime: Long,
    val action: Int,
    val pointerIds: IntArray,
    val xs: FloatArray,
    val ys: FloatArray,
)

/**
 * Translates Jetpack Compose multi-pointer streams into valid Android [MotionEvent] multi-touch
 * sequences (`ACTION_DOWN`, `ACTION_POINTER_DOWN`, `ACTION_MOVE`, `ACTION_POINTER_UP`, `ACTION_UP`,
 * `ACTION_CANCEL`) with bounded `0..9` pointer slot IDs required by Android's `InputDispatcher`.
 */
internal class MultiTouchForwarder(
    private val sink: (InjectedMultiTouch) -> Unit,
) {
    private class ActiveSlot(val slotId: Int, var x: Float, var y: Float)

    private val active = LinkedHashMap<Long, ActiveSlot>()
    private var downTime = 0L
    private var lastEventTime = 0L
    private var hadMultiTouch = false

    val hasActivePointers: Boolean get() = active.isNotEmpty()

    fun onEvent(nowUptimeMs: Long, changes: List<TouchPointerSample>) {
        if (changes.isEmpty()) return
        var t = nowUptimeMs.coerceAtLeast(lastEventTime)

        // 1. Update coordinates of already-tracked pointers before emitting pointer-down/move/up
        var movedExisting = false
        for (c in changes) {
            val existing = active[c.id] ?: continue
            if (existing.x != c.x || existing.y != c.y) {
                existing.x = c.x
                existing.y = c.y
                if (c.previousPressed && c.pressed) movedExisting = true
            }
        }

        // 2. Newly pressed pointers (1st finger -> ACTION_DOWN, 2nd..10th finger -> ACTION_POINTER_DOWN)
        val newlyDown = changes.filter { (!it.previousPressed || it.id !in active) && it.pressed }
        for (c in newlyDown) {
            if (c.id in active) continue
            val slot = allocateSlot() ?: continue
            active[c.id] = ActiveSlot(slot, c.x, c.y)
            if (active.size == 1) {
                downTime = t
                lastEventTime = t
                hadMultiTouch = false
                emit(downTime, t, MotionEvent.ACTION_DOWN)
            } else {
                hadMultiTouch = true
                val index = indexOfKey(c.id)
                if (index >= 0) {
                    val action = MotionEvent.ACTION_POINTER_DOWN or (index shl MotionEvent.ACTION_POINTER_INDEX_SHIFT)
                    emit(downTime, t, action)
                }
            }
        }

        // 3. Movement of active pointers
        val pureMoveFrame = newlyDown.isEmpty() && changes.none { it.previousPressed && !it.pressed }
        if (active.isNotEmpty() && (movedExisting || pureMoveFrame)) {
            t = t.coerceAtLeast(downTime + if (hadMultiTouch) 4L else 12L)
            lastEventTime = t
            emit(downTime, t, MotionEvent.ACTION_MOVE)
        }

        // 4. Lifted pointers (keep lifting pointer in array during ACTION_POINTER_UP, then remove)
        val lifted = changes.filter { !it.pressed && it.id in active }
        for (c in lifted) {
            val slot = active[c.id] ?: continue
            slot.x = c.x
            slot.y = c.y
            val index = indexOfKey(c.id)
            if (active.size > 1 && index >= 0) {
                val action = MotionEvent.ACTION_POINTER_UP or (index shl MotionEvent.ACTION_POINTER_INDEX_SHIFT)
                t = t.coerceAtLeast(lastEventTime)
                lastEventTime = t
                emit(downTime, t, action)
                active.remove(c.id)
            } else {
                val tUp = if (!hadMultiTouch) {
                    t.coerceAtLeast(downTime + 36L)
                } else {
                    t.coerceAtLeast(lastEventTime.coerceAtLeast(downTime + 8L))
                }
                lastEventTime = tUp
                emit(downTime, tUp, MotionEvent.ACTION_UP)
                active.remove(c.id)
                downTime = 0L
                hadMultiTouch = false
            }
        }
    }

    fun cancelIfActive(nowUptimeMs: Long) {
        if (active.isEmpty()) return
        val dt = if (downTime > 0L) downTime else nowUptimeMs
        val et = nowUptimeMs.coerceAtLeast(dt)
        emit(dt, et, MotionEvent.ACTION_CANCEL)
        active.clear()
        downTime = 0L
        hadMultiTouch = false
    }

    private fun allocateSlot(): Int? {
        for (candidate in 0 until MAX_POINTERS) {
            if (active.values.none { it.slotId == candidate }) return candidate
        }
        return null
    }

    private fun indexOfKey(key: Long): Int {
        var idx = 0
        for (k in active.keys) {
            if (k == key) return idx
            idx++
        }
        return -1
    }

    private fun emit(dt: Long, et: Long, action: Int) {
        val count = active.size
        if (count == 0) return
        val ids = IntArray(count)
        val xs = FloatArray(count)
        val ys = FloatArray(count)
        var i = 0
        for (slot in active.values) {
            ids[i] = slot.slotId
            xs[i] = slot.x
            ys[i] = slot.y
            i++
        }
        sink(InjectedMultiTouch(dt, et, action, ids, xs, ys))
    }

    private companion object {
        const val MAX_POINTERS = 10
    }
}
