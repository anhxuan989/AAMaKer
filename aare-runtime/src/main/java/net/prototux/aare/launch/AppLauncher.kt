package net.prototux.aare.launch

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.os.IBinder
import android.util.Log
import android.view.Surface
import net.prototux.aare.BuildConfig
import net.prototux.aare.Settings
import net.prototux.aare.audio.CaptureMethods
import net.prototux.aare.root.Root
import net.prototux.aare.root.RootHandover
import rikka.shizuku.Shizuku
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * App-side connector to the privileged [LaunchHostService]:
 * 1. Shizuku UserService (Android 8.0+ / API 26+, whenever `Shizuku` is running and granted)
 * 2. External AAMaKer Privileged Bridge (LSPosed Direct Mode or Built-in Local Wireless ADB)
 * 3. Root (`LaunchMain` `app_process` helper via `su`)
 *
 * [connect] blocks and must run off the main thread.
 */
class AppLauncher(private val context: Context, private val key: String = "launch") {
    @Volatile private var host: ILaunchHost? = null

    // --- Shizuku path ---
    // One helper per [key]: Shizuku tells user services apart by their tag only, so two launchers
    // with distinct keys can run side-by-side in split screen without sharing or killing one display.
    private val args by lazy {
        Shizuku.UserServiceArgs(ComponentName(context.packageName, LaunchHostService::class.java.name))
            .daemon(false).tag(key).processNameSuffix(helperName(key)).debuggable(BuildConfig.DEBUG).version(BuildConfig.VERSION_CODE)
    }
    private var bound = CountDownLatch(1)
    private var didBind = false
    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            host = binder?.takeIf { it.pingBinder() }?.let(ILaunchHost.Stub::asInterface)
            bound.countDown()
        }
        override fun onServiceDisconnected(name: ComponentName?) { host = null }
    }

    // --- External bridge path (Direct Mode / Local Wireless ADB) ---
    private var bridgeHandle: StandalonePrivilegeBridge.ConnectedHost? = null

    // --- Root path ---
    private var rootHelper: RootHandover.Helper? = null

    /**
     * Connects via Shizuku, AAMaKer's privileged bridge (Direct Mode / Local Wireless ADB), or Root.
     * Blocks up to a few seconds; false if none of them succeeded.
     */
    fun connect(): Boolean {
        host?.takeIf { runCatching { it.asBinder().pingBinder() }.getOrDefault(false) }?.let { return true }

        // 1. Shizuku (works on all supported API levels, not only Android 12+)
        if (CaptureMethods.shizukuReady() && connectShizuku()) return true

        // If Shizuku is running on the phone right now, request permission proactively for the user
        if (CaptureMethods.shizukuNeedsPermission()) {
            runCatching { Shizuku.requestPermission(SHIZUKU_REQ_CODE) }
        }

        // 2. AAMaKer Direct Mode (LSPosed system_server) or Built-in Local Wireless ADB
        if (connectExternalBridge()) return true

        // 3. Root (Magisk / KernelSU / APatch)
        if (connectRoot()) return true

        return false
    }

    private fun connectShizuku(): Boolean {
        bound = CountDownLatch(1)
        runCatching { Shizuku.bindUserService(args, connection); didBind = true }
            .onFailure { Log.w(TAG, "Shizuku bind failed", it); return false }
        return bound.await(8, TimeUnit.SECONDS) && host != null
    }

    private fun connectExternalBridge(): Boolean {
        val provider = AareStandaloneBridgeRegistry.provider ?: return false
        val connected = runCatching { provider.connect(context.applicationContext, key) }
            .onFailure { Log.w(TAG, "External privileged bridge failed", it) }
            .getOrNull() ?: return false
        bridgeHandle = connected
        host = connected.host
        return true
    }

    private fun connectRoot(): Boolean {
        val helper = RootHandover.start(context, LaunchMain::class.java.name, LaunchMain.ACTION_HOST, listOf(context.packageName)) ?: return false
        rootHelper = helper
        host = ILaunchHost.Stub.asInterface(helper.binder)
        runCatching { Settings(context.applicationContext).rootAllowed = true }
        return true
    }

    val connected: Boolean get() = host != null

    /** Turn the phone's location on or off through the helper; false if it can't. */
    fun setLocationEnabled(on: Boolean): Boolean =
        runCatching { host?.setLocationEnabled(on) ?: false }.onFailure { Log.w(TAG, "setLocationEnabled", it) }.getOrDefault(false)

    /** Create the display into [surface] and launch [pkg] on it. Returns the display id, or -1. */
    fun start(surface: Surface, width: Int, height: Int, dpi: Int, pkg: String, keepDisplayAwake: Boolean): Int =
        runCatching { host?.start(surface, width, height, dpi, pkg, keepDisplayAwake) ?: -1 }
            .onFailure { Log.w(TAG, "start", it) }.getOrDefault(-1)

    /** Create the display into [surface] and launch [pkg] in dedicated Car Driving Navigation HUD mode. */
    fun startDrivingNav(surface: Surface, width: Int, height: Int, dpi: Int, pkg: String, keepDisplayAwake: Boolean): Int =
        runCatching { host?.startDrivingNav(surface, width, height, dpi, pkg, keepDisplayAwake) ?: -1 }
            .onFailure { Log.w(TAG, "startDrivingNav", it) }.getOrDefault(-1)

    /** Attach [surface] to [pkg]'s active navigation session without resetting or clearing its route. */
    fun attachNavigationIfRunning(surface: Surface, width: Int, height: Int, dpi: Int, pkg: String, keepDisplayAwake: Boolean): Int =
        runCatching { host?.attachNavigationIfRunning(surface, width, height, dpi, pkg, keepDisplayAwake) ?: -1 }
            .onFailure { Log.w(TAG, "attachNavigationIfRunning", it) }.getOrDefault(-1)

    /** True when [pkg] is actively running turn-by-turn navigation / driving guidance on the phone. */
    fun isNavigationActive(pkg: String): Boolean =
        runCatching { host?.isNavigationActive(pkg) ?: false }
            .onFailure { Log.w(TAG, "isNavigationActive", it) }.getOrDefault(false)

    /** Like [start], but opens [pkg]'s voice UI (see [ILaunchHost.startAssistant]). */
    fun startAssistant(surface: Surface, width: Int, height: Int, dpi: Int, pkg: String): Int =
        runCatching { host?.startAssistant(surface, width, height, dpi, pkg) ?: -1 }
            .onFailure { Log.w(TAG, "startAssistant", it) }.getOrDefault(-1)

    /** Keyboard on the car screen (parked) or on the phone (driving): see [ILaunchHost.keyboardInCar]. */
    fun keyboardInCar(inCar: Boolean) { runCatching { host?.keyboardInCar(inCar) } }

    fun resize(surface: Surface, width: Int, height: Int, dpi: Int) { runCatching { host?.resize(surface, width, height, dpi) } }
    fun touch(downTime: Long, eventTime: Long, action: Int, x: Float, y: Float, pointerId: Int) {
        runCatching { host?.touch(downTime, eventTime, action, x, y, pointerId) }
    }
    fun touchMulti(downTime: Long, eventTime: Long, action: Int, pointerIds: IntArray, xs: FloatArray, ys: FloatArray) {
        runCatching { host?.touchMulti(downTime, eventTime, action, pointerIds, xs, ys) }
    }
    fun key(eventTime: Long, action: Int, keyCode: Int) { runCatching { host?.key(eventTime, action, keyCode) } }
    fun hasVisibleTask(): Boolean = runCatching { host?.hasVisibleTask() ?: false }.getOrDefault(true)

    /** Stops active media sessions and force-stops lingering audio packages in [packages]. */
    fun stopAudioPackages(packages: List<String>) {
        if (packages.isEmpty()) return
        runCatching { host?.stopAudioPackages(packages.toTypedArray()) }
            .onFailure { Log.w(TAG, "stopAudioPackages", it) }
    }

    /**
     * Minimizes [pkg] into floating bubble mode on a persistent transparent VirtualDisplay
     * when the driver presses Home on the Car OS dock.
     */
    fun enterFloatingBubbleMode(
        surface: Surface,
        width: Int,
        height: Int,
        dpi: Int,
        pkg: String,
        backdropPackage: String = context.packageName,
    ): Int =
        runCatching { host?.enterFloatingBubbleMode(surface, width, height, dpi, pkg, backdropPackage) ?: -1 }
            .onFailure { Log.w(TAG, "enterFloatingBubbleMode", it) }
            .getOrDefault(-1)

    /** Queries the live `TYPE_APPLICATION_OVERLAY` window bounds (and optional pixel crop) of [pkg]. */
    fun pollFloatingOverlayState(pkg: String, includeFrame: Boolean): android.os.Bundle? =
        runCatching { host?.pollFloatingOverlayState(pkg, includeFrame) }
            .onFailure { Log.w(TAG, "pollFloatingOverlayState", it) }
            .getOrNull()

    /** Injects a touch event directly onto [targetDisplayId] (e.g. Display 0 for phone-bound overlay bubbles). */
    fun touchOnDisplay(targetDisplayId: Int, downTime: Long, eventTime: Long, action: Int, rawX: Float, rawY: Float) {
        runCatching { host?.touchOnDisplay(targetDisplayId, downTime, eventTime, action, rawX, rawY) }
    }

    /** Open [uri] in [pkg] on the launched app's display (see [ILaunchHost.view]). False if it couldn't. */
    fun view(uri: String, pkg: String): Boolean =
        runCatching { host?.view(uri, pkg) == true }.onFailure { Log.w(TAG, "view", it) }.getOrDefault(false)

    fun release() {
        runCatching { host?.stop() }
        if (didBind) runCatching { Shizuku.unbindUserService(args, connection, true) }
        didBind = false
        bridgeHandle?.close()
        bridgeHandle = null
        rootHelper?.stop()
        rootHelper = null
        host = null
    }

    companion object {
        private const val TAG = "AareAppLauncher"
        private const val SHIZUKU_REQ_CODE = 4299
        /**
         * A process name suffix for the helper of [key]: letters, digits and underscores only,
         * bounded to <= 32 chars with a deterministic hash suffix so two long package names
         * (e.g. `com.google.android.apps.maps` + `com.google.android.youtube`) never collide.
         */
        internal fun helperName(key: String): String {
            val sanitized = key.map { if (it.isLetterOrDigit()) it else '_' }.joinToString("")
            if (sanitized.length <= 24) return sanitized
            val hash = Integer.toUnsignedString(key.hashCode(), 16).padStart(8, '0')
            return "${sanitized.takeLast(20)}_$hash"
        }
        /** Whether a privileged backend (Shizuku, Direct Mode, Local ADB, or Root) is available to run the launcher. */
        fun available(context: Context): Boolean =
            CaptureMethods.shizukuReady() ||
                Root.allowed(context) ||
                Root.found() ||
                (AareStandaloneBridgeRegistry.provider?.isAvailable(context) == true)
    }
}
