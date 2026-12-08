package net.prototux.aare.transport.wireless

import android.content.Context
import android.net.Network
import android.os.ParcelFileDescriptor

/**
 * Optional host-provided privileged bridge (registered by `:app` `CarConnectionModeManager`)
 * allowing AARE's wireless stack to:
 * 1. Approve head unit `WifiNetworkSpecifier` requests via Root (`libsu`) or Local Wireless ADB
 *    (`cmd wifi network-requests-set-user-approved <pkg> yes/no`).
 * 2. Open a TCP socket bound to the car's Wi-Fi `Network` from UID 2000 / UID 0 when an active
 *    phone VPN blocks app-UID `bindSocketToNetwork` with `EPERM`.
 */
interface WirelessPrivilegeBridge {
    /** Fast check whether Root or Local Wireless ADB (or Shizuku) can run `cmd wifi` approvals. */
    fun isWifiApprovalAvailable(context: Context): Boolean

    /** Fast check whether any privileged backend (Root, Local Wireless ADB, or Direct Mode) can bypass VPN EPERM. */
    fun isVpnSocketBypassAvailable(context: Context): Boolean = isWifiApprovalAvailable(context)

    /**
     * Runs `cmd wifi network-requests-set-user-approved <pkg> yes|no` off the main thread.
     * Returns `null` on success, or a short error description on failure.
     */
    fun setNetworkRequestsApproved(context: Context, approved: Boolean): String?

    /**
     * Opens a TCP socket connected to [host]:[port] bound to [network] from UID 2000 / UID 0
     * to bypass VPN UID-range `EPERM` blocks. Returns `null` if unavailable or connection failed.
     */
    fun openCarTcpSocket(
        context: Context,
        network: Network?,
        interfaceName: String?,
        localAddress: String?,
        host: String,
        port: Int,
        timeoutMs: Int
    ): ParcelFileDescriptor? = null
}

object AareWirelessPrivilegeRegistry {
    @Volatile
    var provider: WirelessPrivilegeBridge? = null
}
