package net.prototux.aare.transport.wireless

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.Looper
import android.util.Log
import net.prototux.aare.root.RootHandover
import org.lsposed.hiddenapibypass.HiddenApiBypass

/**
 *Privileged entry point for [ShellWifiService], started via `su` (UID 0) or Local Wireless ADB (UID 2000)
 * `app_process` when Shizuku is not active and an active VPN blocks app-UID `bindSocketToNetwork`.
 *
 * Hands an [IShellWifi] binder back to AAMaKer using a one-time [RootHandover] token, so the app can
 * obtain a pre-connected `ParcelFileDescriptor` bound directly to the car's Wi-Fi `Network`.
 */
object ShellWifiMain {
    @JvmStatic
    fun main(args: Array<String>) {
        val appPackage = args.getOrNull(0) ?: return
        val cliToken = args.getOrNull(1)?.takeIf { it.isNotBlank() }
        val token = cliToken ?: RootHandover.readToken() ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { HiddenApiBypass.addHiddenApiExemptions("") }
        }
        Looper.prepareMainLooper()
        val service = ShellWifiService(null)
        val ctx = systemContext()
        if (ctx != null) {
            RootHandover.handBack(ctx, ACTION_WIFI_HELPER, appPackage, token, service)
        }
        if (cliToken == null) {
            RootHandover.exitWithApp()
        }
        Looper.loop()
    }

    @SuppressLint("PrivateApi")
    private fun systemContext(): Context? = runCatching {
        val at = Class.forName("android.app.ActivityThread")
        val thread = at.getMethod("currentActivityThread").invoke(null) ?: at.getMethod("systemMain").invoke(null)
        at.getMethod("getSystemContext").invoke(thread) as Context
    }.onFailure { Log.w(TAG, "no system context", it) }.getOrNull()

    const val ACTION_WIFI_HELPER = "net.prototux.aare.SHELL_WIFI_HELPER"
    private const val TAG = "ShellWifiMain"
}
