package net.prototux.aare.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import net.prototux.aare.Settings

/** Re-arms wireless listening and probes already-connected Bluetooth cars after a reboot, if enabled. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            ProjectionService.startIdleIfEnabled(context)
            if (Settings(context).wireless) {
                ProjectionService.probeWireless(context)
            }
        }
    }
}
