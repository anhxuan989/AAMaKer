package net.prototux.aare.launch

import android.content.Context
import android.os.Build
import android.os.IBinder
import android.util.Log
import android.view.Surface
import java.security.MessageDigest
import net.prototux.aare.privileged.HelperBinding
import net.prototux.aare.privileged.HelperTransport
import net.prototux.aare.privileged.Privileged
import net.prototux.aare.privileged.RootHelper
import net.prototux.aare.privileged.ShizukuHelper
import net.prototux.aare.root.Root
import rikka.shizuku.Shizuku
import net.prototux.aare.root.RootHandover

/**
 * App-side connector to the privileged [LaunchHostService]:
 * 1. Shizuku UserService (Android 8.0+ / API 26+, whenever `Shizuku` is running and granted)
 * 2. External AAMaKer Privileged Bridge (LSPosed Direct Mode or Built-in Local Wireless ADB)
 * 3. Root (`LaunchMain` `app_process` helper via `su`)
 *
 * One helper per [key]: Shizuku tells user services apart by their tag only, so two launchers with
 * the same key would share one helper, its display, and its end when one releases it. Hence a key
 * per launched app ([appKey]) and per media app's video ([videoKey]), as two of their screens are
 * live at once when the car goes from one to the other; [KEY_ASSISTANT] for the assistant bar,
 * which can open over a launched app, and [KEY_COMMAND] for the one-off fixed commands ([command]).
 * Root starts a process per launcher whatever the key.
 *
 * [onDeath] is called (on a binder thread) when the helper dies while connected, not after
 * [release]: the display is gone and every call fails. [connect] again starts a new one.
 *
 * [connect] blocks and must run off the main thread. A launched app's screen reaches its launcher
 * through a [LaunchSession], which makes every call on a worker.
 */
class AppLauncher(private val context: Context, private val key: String = "launch", private val onDeath: () -> Unit = {}) : LaunchHelper {
    private val lock = Any()
    /** The current binding; a new one for each connect after a release or a death. */
    @Volatile private var binding: HelperBinding<ILaunchHost>? = null
    /** [abandonConnect] was called: [connect] binds nothing more. Guarded by [lock]. */
    private var abandoned = false
    private val host: ILaunchHost? get() = binding?.current

    /**
     * Connects via Shizuku, AAMaKer's privileged bridge (Direct Mode / Local Wireless ADB), or Root.
     * Blocks up to a few seconds; false if none works. Already connected: true at once.
     */
    override fun connect(): Boolean {
        val b = synchronized(lock) {
            if (abandoned) return false
            binding?.takeIf { it.currentState.let { s -> s == HelperBinding.State.BINDING || s == HelperBinding.State.BOUND } }
                ?: run {
                    // Released, dead or never made: a new helper (the old one is let go first, as it shares the tag).
                    binding?.release()
                    newBinding().also { binding = it }
                }
        }
        val h = b.connect(8_000)
        b.bindError?.let { Log.w(TAG, "Helper bind failed", it) }
        return h != null
    }

    private fun newBinding(): HelperBinding<ILaunchHost> {
        val priv = Privileged.now(context)
        if (priv.shizukuNeedsPermission) {
            runCatching { Shizuku.requestPermission(SHIZUKU_REQ_CODE) }
        }
        val shizukuRootOldAndroid = isShizukuRootOnOldAndroid()
        val bridgeProvider = AareStandaloneBridgeRegistry.provider
        val transport: HelperTransport<ILaunchHost> = when {
            priv.shizukuReady && !shizukuRootOldAndroid -> {
                val name = helperName(key)
                ShizukuHelper(ShizukuHelper.args(context, LaunchHostService::class.java, name, tag = name), ILaunchHost.Stub::asInterface, remove = true)
            }
            bridgeProvider?.isAvailable(context) == true -> {
                ExternalBridgeTransport(context, key)
            }
            priv.rootUsable || Root.found() -> {
                // On Android 10–13, drop from root to shell UID 2000 before app_process opens /dev/binder
                // so DisplayManagerService allows creating a VirtualDisplay.
                RootHelper(
                    context,
                    LaunchMain::class.java.name,
                    LaunchMain.ACTION_HOST,
                    listOf(context.packageName),
                    ILaunchHost.Stub::asInterface,
                    preferShellUid = true,
                )
            }
            priv.shizukuReady -> {
                val name = helperName(key)
                ShizukuHelper(ShizukuHelper.args(context, LaunchHostService::class.java, name, tag = name), ILaunchHost.Stub::asInterface, remove = true)
            }
            else -> {
                RootHelper(
                    context,
                    LaunchMain::class.java.name,
                    LaunchMain.ACTION_HOST,
                    listOf(context.packageName),
                    ILaunchHost.Stub::asInterface,
                    preferShellUid = true,
                )
            }
        }
        return HelperBinding(transport) {
            Log.w(TAG, "the $key helper died")
            onDeath()
        }
    }

    private class ExternalBridgeTransport(
        private val context: Context,
        private val key: String,
    ) : HelperTransport<ILaunchHost> {
        @Volatile private var handle: StandalonePrivilegeBridge.ConnectedHost? = null

        override fun bind(sink: HelperTransport.Sink<ILaunchHost>) {
            val provider = AareStandaloneBridgeRegistry.provider
                ?: throw IllegalStateException("No external privilege bridge")
            val connected = provider.connect(context.applicationContext, key)
                ?: throw IllegalStateException("External privilege bridge returned null")
            handle = connected
            sink.connected(connected.host)
        }

        override fun watch(service: ILaunchHost, onDeath: () -> Unit): (() -> Unit)? {
            val binder = runCatching { service.asBinder() }.getOrNull() ?: return null
            if (!binder.isBinderAlive) return null
            val recipient = IBinder.DeathRecipient { onDeath() }
            return if (runCatching { binder.linkToDeath(recipient, 0) }.isSuccess) {
                { runCatching { binder.unlinkToDeath(recipient, 0) } }
            } else {
                {}
            }
        }

        override fun unbind() {
            val h = handle
            handle = null
            runCatching { h?.close() }
        }
    }

    override val connected: Boolean get() = host != null

    /** Turn the phone's location on or off through the helper; false if it can't. */
    fun setLocationEnabled(on: Boolean): Boolean =
        runCatching { host?.setLocationEnabled(on) ?: false }.onFailure { Log.w(TAG, "setLocationEnabled", it) }.getOrDefault(false)

    /** Start AARE's location bridge through the helper ([ILaunchHost.startLocationBridge]); false if it can't. */
    fun startLocationBridge(): Boolean =
        runCatching { host?.startLocationBridge() ?: false }.onFailure { Log.w(TAG, "startLocationBridge", it) }.getOrDefault(false)

    /** Open [pkg]'s voice session on the phone through the helper ([ILaunchHost.showVoiceSession]); false if it can't. */
    fun showVoiceSession(pkg: String): Boolean =
        runCatching { host?.showVoiceSession(pkg) ?: false }.onFailure { Log.w(TAG, "showVoiceSession", it) }.getOrDefault(false)

    /** Hide [pkg]'s voice session on the phone through the helper ([ILaunchHost.hideVoiceSession]); false if it can't. */
    fun hideVoiceSession(pkg: String): Boolean =
        runCatching { host?.hideVoiceSession(pkg) ?: false }.onFailure { Log.w(TAG, "hideVoiceSession", it) }.getOrDefault(false)

    /**
     * Create the display into [surface] and launch [pkg] on it. Returns the display id, or a
     * [LaunchCode]: no display too when the helper is gone or the call fails.
     */
    override fun start(surface: Surface, width: Int, height: Int, dpi: Int, pkg: String, keepDisplayAwake: Boolean): Int =
        runCatching { host?.start(surface, width, height, dpi, pkg, keepDisplayAwake) ?: LaunchCode.NO_DISPLAY }
            .onFailure { Log.w(TAG, "start", it) }.getOrDefault(LaunchCode.NO_DISPLAY)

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
    override fun startAssistant(surface: Surface, width: Int, height: Int, dpi: Int, pkg: String): Int =
        runCatching { host?.startAssistant(surface, width, height, dpi, pkg) ?: LaunchCode.NO_DISPLAY }
            .onFailure { Log.w(TAG, "startAssistant", it) }.getOrDefault(LaunchCode.NO_DISPLAY)

    /** Keyboard on the car screen (parked) or on the phone (driving): see [ILaunchHost.keyboardInCar]. */
    override fun keyboardInCar(inCar: Boolean) { runCatching { host?.keyboardInCar(inCar) } }

    override fun resize(surface: Surface, width: Int, height: Int, dpi: Int) { runCatching { host?.resize(surface, width, height, dpi) } }
    override fun touch(downTime: Long, eventTime: Long, action: Int, x: Float, y: Float, pointerId: Int) {
        runCatching { host?.touch(downTime, eventTime, action, x, y, pointerId) }
    }
    fun touchMulti(downTime: Long, eventTime: Long, action: Int, pointerIds: IntArray, xs: FloatArray, ys: FloatArray) {
        runCatching { host?.touchMulti(downTime, eventTime, action, pointerIds, xs, ys) }
    }
    override fun key(eventTime: Long, action: Int, keyCode: Int) { runCatching { host?.key(eventTime, action, keyCode) } }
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
    override fun view(uri: String, pkg: String): Boolean =
        runCatching { host?.view(uri, pkg) == true }.onFailure { Log.w(TAG, "view", it) }.getOrDefault(false)

    /**
     * Lets go of a helper that is not bound yet, so a [connect] waiting for it returns false now,
     * and those that follow at once. A bound helper is left for [stop] and [unbind]. Any thread.
     */
    override fun abandonConnect() {
        synchronized(lock) {
            abandoned = true
            binding?.takeIf { it.currentState != HelperBinding.State.BOUND }?.also { binding = null }
        }?.release()
    }

    /**
     * Stops the display and lets the helper go; a late answer is then ignored. Idempotent, any thread.
     *
     * For a caller that waits for it (the fixed commands, the location switch). It takes the
     * binding before it stops, so nothing else reaches the helper meanwhile; [stop] then [unbind]
     * are the same two calls for a [LaunchSession], which keeps the others away by its queue and
     * must still have the helper to give up on a stop that hangs.
     */
    fun release(keepPhoneDark: Boolean = false) {
        val b = synchronized(lock) { binding.also { binding = null } } ?: return
        b.current?.let { h ->
            if (keepPhoneDark) {
                runCatching { h.stopForSwitch(true) }.onFailure { runCatching { h.stop() } }
            } else {
                runCatching { h.stop() }
            }
        }
        b.release()
    }

    /** Restores physical phone screen power mode when the Car OS session ends. */
    fun restorePhonePanel(): Boolean = runCatching { host?.restorePhonePanel(); host != null }.getOrDefault(false)

    /** [release]'s first half alone, for a caller that bounds its wait ([LaunchSession]): a helper that hangs keeps this waiting. */
    override fun stop() { runCatching { host?.stop() } }

    /** [release]'s second half alone: lets the helper go, its display stopped or not. Idempotent, any thread. */
    override fun unbind() {
        synchronized(lock) { binding.also { binding = null } }?.release()
    }

    companion object {
        private const val TAG = "AareAppLauncher"
        private const val SHIZUKU_REQ_CODE = 4299
        /** The assistant bar's: it opens over a launched app, whose display a shared helper would close. */
        const val KEY_ASSISTANT = "assistant"
        /** The phone location switch's. */
        const val KEY_LOCATION = "location"
        /** The one-off fixed commands' ([command]): never a helper that hosts a display. */
        const val KEY_COMMAND = "command"

        /**
         * On Android 10–13 (API <= 33), Shizuku started with Root runs its user service as UID 0,
         * and DisplayManagerService rejects createVirtualDisplay when the calling package doesn't
         * match UID 0. Android 14+ allows it.
         */
        private fun isShizukuRootOnOldAndroid(): Boolean {
            if (Build.VERSION.SDK_INT > Build.VERSION_CODES.TIRAMISU) return false
            return runCatching { Shizuku.pingBinder() && Shizuku.getUid() == 0 }.getOrDefault(false)
        }

        /** Whether a privileged backend (Shizuku, Direct Mode, Local ADB, or Root) is available to run the launcher. */
        fun available(context: Context): Boolean {
            val priv = Privileged.now(context)
            return priv.shizukuReady ||
                priv.rootUsable ||
                Root.found() ||
                (AareStandaloneBridgeRegistry.provider?.isAvailable(context) == true)
        }

        /** The key of the launched app [pkg]'s helper. */
        fun appKey(pkg: String) = "launch:$pkg"
        /** The key of the helper that shows the media app [pkg]'s video: not its launched screen's, which can be open beside it. */
        fun videoKey(pkg: String) = "video:$pkg"

        /** One fixed command at a time: two would share the [KEY_COMMAND] helper, and the first release would end it. */
        private val commandLock = Any()

        /**
         * Runs [call] on a helper of its own ([KEY_COMMAND]): binds, calls, releases. False if no
         * helper could be bound. Blocks up to the bind's wait plus the command's; off the main thread.
         */
        fun command(context: Context, call: (AppLauncher) -> Boolean): Boolean = synchronized(commandLock) {
            val launcher = AppLauncher(context, KEY_COMMAND)
            try {
                launcher.connect() && call(launcher)
            } finally {
                launcher.release()
            }
        }

        /** Starts the location bridge (LocationBridgeService) through [command]. */
        fun startLocationBridge(context: Context): Boolean = command(context) { it.startLocationBridge() }

        /** Opens [pkg]'s voice session on the phone through [command]: works with AARE in the background. */
        fun showVoiceSession(context: Context, pkg: String): Boolean = command(context) { it.showVoiceSession(pkg) }

        /** Hides [pkg]'s voice session (when it is the active voice service's) through [command]. */
        fun hideVoiceSession(context: Context, pkg: String): Boolean = command(context) { it.hideVoiceSession(pkg) }

        /** Restores physical phone screen power mode when the Car OS session ends. */
        fun restorePhonePanel(context: Context): Boolean = command(context) { it.restorePhonePanel() }

        /** The longest part of a key kept readable in [helperName]; the hash tells longer ones apart. */
        internal const val NAME_LENGTH = 64
        /** The underscore and the hex digits [helperName] adds after a key that is not plain. */
        internal const val HASH_LENGTH = 9

        /**
         * The name of [key]'s helper, as its Shizuku tag and its process name's suffix: letters,
         * digits and underscores only.
         */
        internal fun helperName(key: String): String {
            require(key.isNotEmpty()) { "a helper needs a key" }
            val plain = key.map { if (it.isPlain()) it else '_' }.joinToString("")
            if (plain == key && key.length <= NAME_LENGTH) return key
            return plain.take(NAME_LENGTH) + "_" + shortHash(key)
        }

        // ASCII only: a process name takes no other letters.
        private fun Char.isPlain() = this in 'a'..'z' || this in 'A'..'Z' || this in '0'..'9' || this == '_'

        /** The same at each run, so an app keeps its helper's name. */
        private fun shortHash(text: String): String =
            MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8)).take(4).joinToString("") { "%02x".format(it) }
    }
}
