package net.prototux.aare.transport.wireless

import android.content.Context
import android.net.Network
import android.os.Parcel
import android.os.ParcelFileDescriptor
import android.system.Os
import android.system.OsConstants
import android.util.Log
import net.prototux.aare.BuildConfig
import net.prototux.aare.privileged.HelperCaller
import net.prototux.aare.privileged.runFixed
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.system.exitProcess

/**
 * Runs in a process Shizuku, Root, or Local Wireless ADB starts with shell (UID 2000) or root (UID 0) rights:
 * 1. Approves AARE's `WifiNetworkSpecifier` requests so joining an associated car's network skips
 *    Android's "connect to device" dialog (`cmd wifi network-requests-set-user-approved`).
 * 2. Opens and binds a TCP socket to the car's Wi-Fi `Network` when an active VPN on the phone blocks
 *    app-UID `bindSocketToNetwork` with `EPERM`, returning the connected `ParcelFileDescriptor` to the app.
 */
class ShellWifiService : IShellWifi.Stub {
    /** The only uid served ([HelperCaller]). */
    private val appUid: Int

    constructor() : this(null)

    /** Shizuku passes a Context (made for AARE's package) when the service has this constructor. */
    constructor(context: Context?) {
        appUid = HelperCaller.ofShizuku(context)
    }

    override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
        HelperCaller.enforce(code, appUid, TAG)
        return super.onTransact(code, data, reply, flags)
    }

    override fun setNetworkRequestsApproved(approved: Boolean): String? {
        val r = runFixed(listOf("cmd", "wifi", "network-requests-set-user-approved", BuildConfig.APPLICATION_ID, if (approved) "yes" else "no"), TIMEOUT_MS)
        return when {
            r.startFailure != null -> r.startFailure.toString()
            r.timedOut -> "the Wi-Fi service did not answer"
            // Success prints nothing; an older Android answers an unknown command with an error and a non-zero exit.
            r.exit == 0 && r.output.isEmpty() -> null
            else -> "exit ${r.exit}: ${r.output.take(200)}"
        }
    }

    override fun openCarTcpSocket(
        network: Network?,
        interfaceName: String?,
        localAddress: String?,
        host: String?,
        port: Int,
        timeoutMs: Int
    ): ParcelFileDescriptor? {
        val targetHost = host?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (port !in 1..65535) return null
        val connectTimeout = timeoutMs.coerceIn(2_000, 30_000)

        var socket: Socket? = null
        return try {
            val s = Socket()
            socket = s
            s.tcpNoDelay = true
            runCatching { s.sendBufferSize = 512 * 1024 }
            runCatching { s.receiveBufferSize = 256 * 1024 }

            var boundOk = false
            // 1. Bind to the Android Network handle (UID 2000 & UID 0 are exempt from VPN UID-range EPERM)
            if (network != null) {
                boundOk = runCatching {
                    network.bindSocket(s)
                    true
                }.onFailure {
                    Log.w(TAG, "network.bindSocket failed in helper: ${it.message}")
                }.getOrDefault(false)
            }

            // 2. If running as UID 0 (root) and interfaceName is known, SO_BINDTODEVICE pins the exact NIC
            if (!boundOk && !interfaceName.isNullOrBlank()) {
                val pfdTmp = runCatching { ParcelFileDescriptor.fromSocket(s) }.getOrNull()
                if (pfdTmp != null) {
                    try {
                        @Suppress("DiscouragedPrivateApi")
                        boundOk = runCatching {
                            val setsockoptIf = Os::class.java.methods.firstOrNull {
                                it.name == "setsockoptIfreq" && it.parameterTypes.size == 4
                            }
                            if (setsockoptIf != null) {
                                setsockoptIf.invoke(null, pfdTmp.fileDescriptor, OsConstants.SOL_SOCKET, SO_BINDTODEVICE, interfaceName)
                                true
                            } else {
                                false
                            }
                        }.getOrDefault(false)
                    } finally {
                        runCatching { pfdTmp.close() }
                    }
                }
            }

            // 3. Fallback: bind to the car Wi-Fi's local IPv4 source address so routing selects the car's Wi-Fi subnet
            if (!boundOk && !localAddress.isNullOrBlank()) {
                runCatching {
                    s.bind(InetSocketAddress(InetAddress.getByName(localAddress), 0))
                    boundOk = true
                }.onFailure {
                    Log.w(TAG, "localAddress bind failed in helper: ${it.message}")
                }
            }

            val remoteAddr = if (network != null && boundOk) {
                runCatching { network.getByName(targetHost) }.getOrElse { InetAddress.getByName(targetHost) }
            } else {
                InetAddress.getByName(targetHost)
            }
            s.connect(InetSocketAddress(remoteAddr, port), connectTimeout)

            // Duplicate the underlying socket FD so closing [s] doesn't close the returned ParcelFileDescriptor
            val rawPfd = ParcelFileDescriptor.fromSocket(s)
            val dupPfd = rawPfd.dup()
            runCatching { rawPfd.close() }
            runCatching { s.close() }
            socket = null
            dupPfd
        } catch (e: Throwable) {
            Log.w(TAG, "openCarTcpSocket($targetHost:$port) failed", e)
            runCatching { socket?.close() }
            null
        }
    }

    override fun destroy() {
        exitProcess(0)
    }

    private companion object {
        const val TAG = "AareShellWifi"
        const val TIMEOUT_MS = 5_000L
        const val SO_BINDTODEVICE = 25
    }
}
