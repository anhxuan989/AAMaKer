package net.prototux.aare.transport.wireless

import android.os.ParcelFileDescriptor
import android.system.Os
import android.system.OsConstants
import net.prototux.aare.aap.Transport
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Zero-copy [Transport] wrapping a connected TCP socket [ParcelFileDescriptor] opened by a privileged
 * helper (`UID 2000` Shizuku / Local Wireless ADB or `UID 0` Root) on the car's Wi-Fi `Network`.
 *
 * Closing calls `Os.shutdown(SHUT_RDWR)` before closing the descriptor so any reader thread blocked
 * in `input.read()` wakes up immediately.
 */
class ParcelFdTransport(
    private val pfd: ParcelFileDescriptor,
    override val name: String
) : Transport {

    private val closed = AtomicBoolean(false)
    override val input: InputStream = ParcelFileDescriptor.AutoCloseInputStream(pfd)
    override val output: OutputStream = ParcelFileDescriptor.AutoCloseOutputStream(pfd)

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        runCatching { Os.shutdown(pfd.fileDescriptor, OsConstants.SHUT_RDWR) }
        runCatching { input.close() }
        runCatching { output.close() }
        runCatching { pfd.close() }
    }
}
