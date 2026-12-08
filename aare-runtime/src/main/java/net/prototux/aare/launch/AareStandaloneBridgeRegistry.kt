package net.prototux.aare.launch

import android.content.Context

/**
 * Optional host-provided privileged bridge (registered by `:app` `CarConnectionModeManager`)
 * allowing AARE's [AppLauncher] to spawn or create an [ILaunchHost] via:
 * - Root + LSPosed `system_server` Direct Mode (in-process `LaunchHostService(context)`), or
 * - Built-in Local Wireless ADB (`app_process` UID 2000 `LaunchMain` without requiring the Shizuku app).
 */
interface StandalonePrivilegeBridge {
    /** Fast check whether an external privileged backend (Direct Mode or paired Local Wireless ADB) is configured. */
    fun isAvailable(context: Context): Boolean

    /** Connects or spawns an [ILaunchHost] for [key], returning its handle or null if unavailable. Runs off main thread. */
    fun connect(context: Context, key: String): ConnectedHost?

    class ConnectedHost(
        val host: ILaunchHost,
        private val onClose: () -> Unit = {},
    ) {
        fun close() {
            runCatching { onClose() }
        }
    }
}

object AareStandaloneBridgeRegistry {
    @Volatile
    var provider: StandalonePrivilegeBridge? = null
}
