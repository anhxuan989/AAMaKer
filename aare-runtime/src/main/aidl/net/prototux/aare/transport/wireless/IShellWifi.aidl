package net.prototux.aare.transport.wireless;

import android.net.Network;
import android.os.ParcelFileDescriptor;

/** The Wi-Fi helper Shizuku / Root / Local ADB runs with shell/root rights (ShellWifiService). */
interface IShellWifi {
    /**
     * Whether Android approves AARE's own Wi-Fi network requests without its "connect to device"
     * dialog. Returns null when done, else what went wrong.
     */
    String setNetworkRequestsApproved(boolean approved) = 1;

    /**
     * Opens a TCP socket connected to [host]:[port] bound to [network] (or [interfaceName] / [localAddress])
     * from UID 2000 / UID 0, bypassing Android VPN UID-range EPERM socket bind restrictions.
     * Returns the connected socket ParcelFileDescriptor, or null on failure.
     */
    ParcelFileDescriptor openCarTcpSocket(
        in Network network,
        String interfaceName,
        String localAddress,
        String host,
        int port,
        int timeoutMs
    ) = 2;

    /** Shizuku's user-service teardown call. */
    void destroy() = 16777114;
}
