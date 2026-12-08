package net.prototux.aare.transport.wireless

import android.companion.AssociationInfo
import android.companion.CompanionDeviceService
import android.os.Build
import androidx.annotation.RequiresApi
import net.prototux.aare.DiagLog
import net.prototux.aare.Settings
import net.prototux.aare.service.ProjectionService

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
class CarPresenceService : CompanionDeviceService() {
    @Suppress("DEPRECATION")
    override fun onDeviceAppeared(associationInfo: AssociationInfo) {
        appeared(associationInfo.deviceMacAddress?.toString())
    }

    private fun appeared(address: String?) {
        if (address == null || !Settings(this).wireless) return
        DiagLog.add("wireless: associated car ${address.uppercase()} is in Bluetooth range, connecting")
        ProjectionService.startWireless(this, address.uppercase())
    }
}
