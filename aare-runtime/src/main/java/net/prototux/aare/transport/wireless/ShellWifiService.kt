package net.prototux.aare.transport.wireless

import android.content.Context
import android.net.Network
import android.os.ParcelFileDescriptor
import android.system.Os
import android.system.OsConstants
import android.util.Log
import net.prototux.aare.BuildConfig
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

/**
 * Runs in a process Shizuku, Root, or Local Wireless ADB starts with shell (UID 2000) or root (UID 0) rights:
 * 1. Approves AARE's `WifiNetworkSpecifier` requests so joining an associated car's network skips
 *    Android's "connect to device" dialog (`cmd wifi network-requests-set-user-approved`).
 * 2. Opens and binds a TCP socket to the car's Wi-Fi `Network` when an active VPN on the phone blocks
 *    app-UID `bindSocketToNetwork` with `EPERM`, returning the connected `ParcelFileDescriptor` to the app.
 */
class ShellWifiService : IShellWifi.Stub {
    constructor() : this(null)

    /** Shizuku passes a Context when the service has this constructor. */
    @Suppress("UNUSED_PARAMETER")
    constructor(context: Context?)

    override fun setNetworkRequestsApproved(approved: Boolean): String? = try {
        val process = ProcessBuilder("cmd", "wifi", "network-requests-set-user-approved", BuildConfig.APPLICATION_ID, if (approved) "yes" else "no")
            .redirectErrorStream(true)
            .start()
        if (!process.waitFor(5, TimeUnit.SECONDS)) {
            process.destroy()
            "the Wi-Fi service did not answer"
        } else {
            val output = process.inputStream.bufferedReader().readText().trim()
            // Success prints nothing; an older Android answers an unknown command with an error and a non-zero exit.
            if (process.exitValue() == 0 && output.isEmpty()) null else "exit ${process.exitValue()}: ${output.take(200)}"
        }
    } catch (e: Exception) {
        e.toString()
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

    companion object {
        private const val TAG = "ShellWifiService"
        private const val SO_BINDTODEVICE = 25
    }
}
