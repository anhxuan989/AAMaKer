package com.aamaker.app.aare

import android.Manifest
import android.annotation.SuppressLint
import android.app.UiModeManager
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Rect
import android.hardware.usb.UsbManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.Process
import android.provider.Settings as AndroidSettings
import android.view.MotionEvent
import android.view.Surface
import androidx.core.content.ContextCompat
import com.aamaker.app.input.PhoneRotationStateGuard
import com.aamaker.app.stage.CarStageBridge
import com.aamaker.core.installer.adb.LocalAdbConnectionManager
import com.mag.anyauto.LsposedBridge
import com.mag.anyauto.car.AnySession
import net.prototux.aare.transport.UsbAccessoryTransport
import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.prototux.aare.DiagLog
import net.prototux.aare.Settings
import android.content.SharedPreferences
import net.prototux.aare.car.AareDirectStageRegistry
import net.prototux.aare.car.DirectStageRenderer
import net.prototux.aare.cert.CertificateDownload
import net.prototux.aare.cert.CertificateStore
import net.prototux.aare.cert.GearheadKeyExtractor
import net.prototux.aare.devlog.DevLog
import net.prototux.aare.launch.AareStandaloneBridgeRegistry
import net.prototux.aare.launch.ILaunchHost
import net.prototux.aare.launch.LaunchHostService
import net.prototux.aare.launch.LaunchMain
import net.prototux.aare.launch.StandalonePrivilegeBridge
import net.prototux.aare.notify.CarNotificationListener
import net.prototux.aare.root.RootHandover
import net.prototux.aare.service.BootReceiver
import net.prototux.aare.service.ProjectionService
import net.prototux.aare.service.WirelessReceiver
import net.prototux.aare.setup.SetupPermissions
import net.prototux.aare.setup.ShizukuSetup
import net.prototux.aare.setup.ShizukuSetupClient
import net.prototux.aare.transport.UsbAccessoryActivity
import net.prototux.aare.transport.wireless.AareWirelessPrivilegeRegistry
import net.prototux.aare.transport.wireless.CarCompanion
import net.prototux.aare.transport.wireless.CarPresenceService
import net.prototux.aare.transport.wireless.HandshakeChoice
import net.prototux.aare.transport.wireless.IShellWifi
import net.prototux.aare.transport.wireless.ShellWifi
import net.prototux.aare.transport.wireless.ShellWifiMain
import net.prototux.aare.transport.wireless.ShellWifiService
import net.prototux.aare.transport.wireless.WirelessConnector
import net.prototux.aare.transport.wireless.WirelessPrivilegeBridge
import net.prototux.aare.aap.wireless.WirelessBootstrap
import net.prototux.aare.ui.CarPreviewActivity
import net.prototux.aare.ui.MainActivity as AareSettingsActivity
import java.io.File
import java.io.FileOutputStream
import java.text.DateFormat
import java.util.Date
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/**
 * Three-way car connection architecture:
 * - [GOOGLE_ANDROID_AUTO]: Option 1 (Google Android Auto `gearhead` is the USB/Wireless Host;
 *   AAMaKer provides CarStage, AnyAuto, and Patched Apps on top of it).
 * - [AARE_CAR_OS]: Option 2 (Full AARE Car OS replaces Android Auto over wired USB AOA / optional wireless:
 *   Launcher, CarAppService Templates, Media3, Notifications + Minimalist Auto-hide Rail).
 * - [AARE_DIRECT_STAGE]: Option 1 over AAP (AARE's USB/mTLS engine feeds 100% full-screen directly
 *   into `CarStageSplitCompositor` + `CarStageDisplayServer` with native multi-touch).
 */
enum class CarConnectionMode(val id: String) {
    GOOGLE_ANDROID_AUTO("google_aa"),
    AARE_CAR_OS("aare_car_os"),
    AARE_DIRECT_STAGE("aare_direct_stage");

    val isAareReplacement: Boolean
        get() = this != GOOGLE_ANDROID_AUTO

    companion object {
        fun fromId(id: String?): CarConnectionMode =
            entries.firstOrNull { it.id == id } ?: GOOGLE_ANDROID_AUTO
    }
}

data class CertSummaryItem(
    val name: String,
    val issuer: String,
    val validUntilText: String,
    val isGoogleIssued: Boolean,
    val isExpired: Boolean,
    val removable: Boolean
)

data class WirelessBondedCarItem(
    val address: String,
    val name: String,
    val hasAaWirelessUuid: Boolean,
    val isDongleHint: Boolean,
    val isBluetoothConnected: Boolean,
    val isCompanionAssociated: Boolean,
    val companionId: Int? = null
)

data class CarConnectionUiState(
    val selectedMode: CarConnectionMode = CarConnectionMode.GOOGLE_ANDROID_AUTO,
    val autoFreezeGearhead: Boolean = true,
    val wirelessEnabledInAare: Boolean = false,
    val wirelessCompatibility: String = HandshakeChoice.AUTO,
    val autoApproveCarWifi: Boolean = false,
    val canPrivilegedAutoApproveWifi: Boolean = false,
    val isVpnActive: Boolean = false,
    val canPrivilegedBypassVpnSocket: Boolean = false,
    val companionSupported: Boolean = false,
    val missingWirelessPermissions: List<String> = emptyList(),
    val wirelessCars: List<WirelessBondedCarItem> = emptyList(),
    val showAllPhoneAppsInAare: Boolean = true,
    val allowAppsWhileDrivingInAare: Boolean = true,
    val splitScreenEnabledInAare: Boolean = true,
    val floatingBubbleEnabledInAare: Boolean = true,
    val stopAudioOnDisconnectInAare: Boolean = true,
    val gearheadInstalled: Boolean = false,
    val gearheadEnabled: Boolean = false,
    val usbInterceptEnabled: Boolean = false,
    val isStandardAaCarModeActive: Boolean = false,
    val attachedUsbCarName: String = "",
    val hasGoogleCert: Boolean = false,
    val certAutoUpdate: Boolean = false,
    val activeCertName: String = "",
    val certs: List<CertSummaryItem> = emptyList(),
    val isBusy: Boolean = false,
    val lastStatusMessage: String? = null
)

object CarConnectionModeManager {

    private const val PREFS_NAME = "aamaker_car_connection_mode"
    private const val KEY_MODE = "selected_connection_mode"
    private const val KEY_AUTO_FREEZE_GEARHEAD = "auto_freeze_gearhead"
    private const val GEARHEAD_PKG = "com.google.android.projection.gearhead"

    private val _state = MutableStateFlow(CarConnectionUiState())
    val state: StateFlow<CarConnectionUiState> = _state.asStateFlow()
    private val watcherScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile
    private var initialized = false
    private var aareSettingsRef: Settings? = null
    private var aarePrefsListener: SharedPreferences.OnSharedPreferenceChangeListener? = null

    private val directStageBridgeRenderer = object : DirectStageRenderer {
        override fun onSurfaceAvailable(
            context: Context,
            surface: Surface,
            width: Int,
            height: Int,
            dpi: Int,
            visibleRect: Rect
        ) {
            CarStageBridge.attachCarSurface(context, surface, width, height, dpi)
            CarStageBridge.updateVisibleArea(visibleRect)
        }

        override fun onVisibleAreaChanged(visibleRect: Rect) {
            CarStageBridge.updateVisibleArea(visibleRect)
        }

        override fun onSurfaceDestroyed() {
            CarStageBridge.detachCarSurface()
        }

        override fun onTouchEvent(event: MotionEvent) {
            CarStageBridge.handleDirectMotionEvent(event)
        }

        override fun onBack(): Boolean {
            CarStageBridge.sendBackKey()
            return true
        }

        override fun requestRedraw() {
            CarStageBridge.requestCompositorRedraw()
        }

        override fun activePackages(): Set<String> = buildSet {
            val st = CarStageBridge.state.value
            st.activePackage?.takeIf { it.isNotBlank() }?.let { add(it) }
            st.config.primaryPackage.takeIf { it.isNotBlank() }?.let { add(it) }
            st.config.secondaryPackage.takeIf { it.isNotBlank() }?.let { add(it) }
        }
    }

    /**
     * Connects AARE's [AppLauncher] to AAMaKer's privileged engines:
     * 1. LSPosed `system_server` Direct Mode (in-process `LaunchHostService(context)`), or
     * 2. Built-in Local Wireless ADB (`app_process` UID 2000 `LaunchMain` without needing Shizuku).
     */
    private val standalonePrivilegeBridge = object : StandalonePrivilegeBridge {
        override fun isAvailable(context: Context): Boolean {
            val app = context.applicationContext
            if (LsposedBridge.isDirectModeAvailable(app)) return true
            val adb = LocalAdbConnectionManager.getInstance(app)
            return adb.isConnected || adb.hasPairedKeys()
        }

        override fun connect(context: Context, key: String): StandalonePrivilegeBridge.ConnectedHost? {
            val app = context.applicationContext
            // 1. Direct Mode via LSPosed system_server hook
            if (LsposedBridge.isDirectModeAvailable(app)) {
                val directService = LaunchHostService(app, inProcess = true)
                return StandalonePrivilegeBridge.ConnectedHost(
                    host = directService,
                    onClose = { runCatching { directService.stop() } }
                )
            }

            // 2. Built-in Local Wireless ADB (UID 2000 shell daemon)
            val adb = LocalAdbConnectionManager.getInstance(app)
            if (!adb.isConnected && !adb.hasPairedKeys()) return null
            if (!adb.isConnected && !adb.tryEnsureConnected()) return null
            val apk = app.applicationInfo.sourceDir ?: return null

            val cleaned = key.map { if (it.isLetterOrDigit()) it else '_' }.joinToString("")
            val safeTag = if (cleaned.length <= 24) {
                cleaned
            } else {
                "${cleaned.takeLast(18)}_${Integer.toUnsignedString(key.hashCode(), 16).padStart(8, '0')}"
            }
            val niceName = "aare_launch_$safeTag"
            val bracketed = "[a]are_launch_$safeTag"
            val token = RootHandover.newToken()
            val binderRef = AtomicReference<android.os.IBinder?>()
            val latch = CountDownLatch(1)

            val receiver = object : BroadcastReceiver() {
                override fun onReceive(c: Context?, intent: Intent?) {
                    if (!RootHandover.matches(token, intent?.getStringExtra(RootHandover.EXTRA_TOKEN))) {
                        return
                    }
                    binderRef.set(intent?.getBundleExtra(RootHandover.EXTRA_BUNDLE)?.getBinder(RootHandover.EXTRA_BINDER))
                    latch.countDown()
                }
            }
            val filter = IntentFilter(LaunchMain.ACTION_HOST)
            if (Build.VERSION.SDK_INT >= 33) {
                app.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                app.registerReceiver(receiver, filter)
            }

            try {
                val mainCls = LaunchMain::class.java.name
                val pkg = app.packageName
                val cmd = "pkill -f '$bracketed' >/dev/null 2>&1; " +
                    "if command -v setsid >/dev/null 2>&1; then " +
                    "CLASSPATH='$apk' setsid /system/bin/app_process /system/bin --nice-name=$niceName $mainCls '$pkg' '$token' </dev/null >/dev/null 2>&1 & " +
                    "else " +
                    "CLASSPATH='$apk' /system/bin/app_process /system/bin --nice-name=$niceName $mainCls '$pkg' '$token' </dev/null >/dev/null 2>&1 & " +
                    "fi"
                if (!adb.execBackgroundShell(cmd)) {
                    return null
                }
                if (!latch.await(8, TimeUnit.SECONDS)) {
                    return null
                }
                val binder = binderRef.get()?.takeIf { it.pingBinder() } ?: return null
                val host = ILaunchHost.Stub.asInterface(binder) ?: return null
                return StandalonePrivilegeBridge.ConnectedHost(
                    host = host,
                    onClose = {
                        runCatching { host.destroy() }
                        runCatching { adb.execBackgroundShell("pkill -f '$bracketed' >/dev/null 2>&1") }
                    }
                )
            } finally {
                runCatching { app.unregisterReceiver(receiver) }
            }
        }
    }

    fun init(context: Context) {
        val app = context.applicationContext
        if (!initialized) {
            initialized = true
            runCatching {
                val aareSettings = Settings(app)
                val p = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                // Prioritize wired USB first by default, and enable All Phone Apps + Unrestricted Driving once
                if (!p.contains("wireless_initialized")) {
                    aareSettings.wireless = false
                    p.edit().putBoolean("wireless_initialized", true).apply()
                }
                if (!p.contains("all_phone_apps_initialized")) {
                    aareSettings.standaloneApps = true
                    aareSettings.showAllPhoneApps = true
                    aareSettings.ignoreDriving = true
                    aareSettings.mediaVideo = true
                    aareSettings.splitScreen = true
                    p.edit().putBoolean("all_phone_apps_initialized", true).apply()
                }
                if (!p.contains("pinned_dock_initialized")) {
                    aareSettings.autoHideRail = false
                    aareSettings.compactRail = true
                    p.edit().putBoolean("pinned_dock_initialized", true).apply()
                }
                if (!p.contains("split_screen_v2_initialized")) {
                    aareSettings.splitScreen = true
                    p.edit().putBoolean("split_screen_v2_initialized", true).apply()
                }
                if (!p.contains("standalone_keep_awake_initialized")) {
                    aareSettings.standaloneKeepScreenAwake = true
                    p.edit().putBoolean("standalone_keep_awake_initialized", true).apply()
                }
                aareSettings.settleDefaults()
                if (runCatching { Shell.isAppGrantedRoot() == true }.getOrDefault(false)) {
                    if (!aareSettings.rootAllowed) {
                        aareSettings.rootAllowed = true
                    }
                    net.prototux.aare.privileged.Privileged.rootGranted(app)
                } else if (!aareSettings.rootAllowed && (LsposedBridge.isRooted() || net.prototux.aare.root.Root.found())) {
                    watcherScope.launch {
                        val isRoot = runCatching { Shell.getShell().isRoot }.getOrDefault(false)
                        if (isRoot) {
                            aareSettings.rootAllowed = true
                            net.prototux.aare.privileged.Privileged.rootGranted(app)
                        } else {
                            net.prototux.aare.root.Root.ask(app) {}
                        }
                    }
                }
                DiagLog.init(app)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && aareSettings.developerMode) {
                    DevLog.start(app)
                }
                val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                    if (key == "wireless") {
                        syncRuntimeFlags(app)
                    }
                    refreshState(app)
                }
                aareSettings.registerListener(listener)
                aareSettingsRef = aareSettings
                aarePrefsListener = listener
            }
            AareDirectStageRegistry.provider = directStageBridgeRenderer
            AareStandaloneBridgeRegistry.provider = standalonePrivilegeBridge
            AareWirelessPrivilegeRegistry.provider = wirelessPrivilegeBridge
            watcherScope.launch {
                var wasConnected = false
                ProjectionService.state
                    .map { it.connected }
                    .distinctUntilChanged()
                    .collectLatest { connected ->
                        if (connected) {
                            wasConnected = true
                            PhoneRotationStateGuard.captureBeforeCarSession(app, "aare_projection")
                        } else if (wasConnected) {
                            wasConnected = false
                            PhoneRotationStateGuard.restoreAfterCarSession(app, "aare_projection")
                        }
                    }
            }
        }
        syncRuntimeFlags(app)
        refreshState(app)
        val isAnyCarActive = _state.value.isStandardAaCarModeActive || ProjectionService.state.value.connected
        PhoneRotationStateGuard.recoverIfLeftOver(app, isCarActiveNow = isAnyCarActive)
    }

    /**
     * Connects AARE's wireless stack to Root (`libsu`) or Local Wireless ADB for:
     * 1. Wi-Fi request auto-approval (`cmd wifi network-requests-set-user-approved <pkg> yes|no`)
     * 2. Privileged UID 2000 / UID 0 car Wi-Fi TCP socket creation (`ShellWifiMain` / `ShellWifiService`)
     *    when an active phone VPN blocks app-UID `bindSocketToNetwork` with `EPERM`.
     */
    private val wirelessPrivilegeBridge = object : WirelessPrivilegeBridge {
        override fun isWifiApprovalAvailable(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
            val app = context.applicationContext
            val rootAvailable = runCatching { Shell.isAppGrantedRoot() == true }.getOrDefault(false)
            if (rootAvailable) return true
            val adb = LocalAdbConnectionManager.getInstance(app)
            return adb.isConnected || adb.hasPairedKeys()
        }

        override fun isVpnSocketBypassAvailable(context: Context): Boolean {
            val app = context.applicationContext
            if (LsposedBridge.isDirectModeAvailable(app)) return true
            val rootAvailable = runCatching { Shell.isAppGrantedRoot() == true }.getOrDefault(false)
            if (rootAvailable) return true
            val adb = LocalAdbConnectionManager.getInstance(app)
            return adb.isConnected || adb.hasPairedKeys()
        }

        override fun setNetworkRequestsApproved(context: Context, approved: Boolean): String? {
            val app = context.applicationContext
            val pkg = app.packageName
            val flag = if (approved) "yes" else "no"
            val cmd = "cmd wifi network-requests-set-user-approved $pkg $flag"

            // 1. Try Root
            val rootAttempt = runCatching {
                if (Shell.isAppGrantedRoot() == true || Shell.getShell().isRoot) {
                    val res = Shell.cmd(cmd).exec()
                    val out = (res.out + res.err).joinToString(" ").trim()
                    if (res.isSuccess && out.isEmpty()) return null
                    "root exit ${res.code}: ${out.take(160)}"
                } else {
                    null
                }
            }.getOrNull()

            // 2. Try Local Wireless ADB
            val adb = LocalAdbConnectionManager.getInstance(app)
            if (adb.isConnected || adb.hasPairedKeys()) {
                val res = adb.execShell(cmd, timeoutMs = 6_000L)
                if (res.isSuccess) {
                    val out = res.getOrDefault("").trim()
                    if (out.isEmpty()) return null
                    return "adb: ${out.take(160)}"
                }
                return res.exceptionOrNull()?.message ?: rootAttempt ?: "Local ADB failed"
            }

            return rootAttempt ?: "No Root or Local ADB available"
        }

        override fun openCarTcpSocket(
            context: Context,
            network: Network?,
            interfaceName: String?,
            localAddress: String?,
            host: String,
            port: Int,
            timeoutMs: Int
        ): ParcelFileDescriptor? {
            val app = context.applicationContext

            // 1. Root (`su` + `app_process` UID 0 `ShellWifiMain` via `RootHandover`)
            val rootAvailable = runCatching {
                Shell.isAppGrantedRoot() == true || Shell.getShell().isRoot
            }.getOrDefault(false)
            if (rootAvailable) {
                val helper = RootHandover.start(
                    app,
                    ShellWifiMain::class.java.name,
                    ShellWifiMain.ACTION_WIFI_HELPER,
                    listOf(app.packageName)
                )
                if (helper != null) {
                    try {
                        val svc = IShellWifi.Stub.asInterface(helper.binder)
                        val pfd = runCatching {
                            svc?.openCarTcpSocket(network, interfaceName, localAddress, host, port, timeoutMs)
                        }.getOrNull()
                        if (pfd != null) return pfd
                    } finally {
                        helper.stop()
                    }
                }
            }

            // 2. Built-in Local Wireless ADB (`app_process` UID 2000 `ShellWifiMain`)
            val adb = LocalAdbConnectionManager.getInstance(app)
            if (!adb.isConnected && !adb.hasPairedKeys()) return null
            if (!adb.isConnected && !adb.tryEnsureConnected()) return null
            val apk = app.applicationInfo.sourceDir ?: return null

            val niceName = "aare_wifi_vpn_bypass"
            val bracketed = "[a]are_wifi_vpn_bypass"
            val token = RootHandover.newToken()
            val binderRef = AtomicReference<android.os.IBinder?>()
            val latch = CountDownLatch(1)

            val receiver = object : BroadcastReceiver() {
                override fun onReceive(c: Context?, intent: Intent?) {
                    if (!RootHandover.matches(token, intent?.getStringExtra(RootHandover.EXTRA_TOKEN))) {
                        return
                    }
                    binderRef.set(intent?.getBundleExtra(RootHandover.EXTRA_BUNDLE)?.getBinder(RootHandover.EXTRA_BINDER))
                    latch.countDown()
                }
            }
            val filter = IntentFilter(ShellWifiMain.ACTION_WIFI_HELPER)
            if (Build.VERSION.SDK_INT >= 33) {
                app.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                app.registerReceiver(receiver, filter)
            }

            try {
                val mainCls = ShellWifiMain::class.java.name
                val pkg = app.packageName
                val cmd = "pkill -f '$bracketed' >/dev/null 2>&1; " +
                    "if command -v setsid >/dev/null 2>&1; then " +
                    "CLASSPATH='$apk' setsid /system/bin/app_process /system/bin --nice-name=$niceName $mainCls '$pkg' '$token' </dev/null >/dev/null 2>&1 & " +
                    "else " +
                    "CLASSPATH='$apk' /system/bin/app_process /system/bin --nice-name=$niceName $mainCls '$pkg' '$token' </dev/null >/dev/null 2>&1 & " +
                    "fi"
                if (!adb.execBackgroundShell(cmd)) return null
                if (!latch.await(8, TimeUnit.SECONDS)) return null
                val binder = binderRef.get()?.takeIf { it.pingBinder() } ?: return null
                val svc = IShellWifi.Stub.asInterface(binder) ?: return null
                return try {
                    runCatching {
                        svc.openCarTcpSocket(network, interfaceName, localAddress, host, port, timeoutMs)
                    }.getOrNull()
                } finally {
                    runCatching { svc.destroy() }
                    runCatching { adb.execBackgroundShell("pkill -f '$bracketed' >/dev/null 2>&1") }
                }
            } finally {
                runCatching { app.unregisterReceiver(receiver) }
            }
        }
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSavedMode(context: Context): CarConnectionMode =
        CarConnectionMode.fromId(prefs(context).getString(KEY_MODE, CarConnectionMode.GOOGLE_ANDROID_AUTO.id))

    fun isAutoFreezeGearhead(context: Context): Boolean =
        prefs(context).getBoolean(KEY_AUTO_FREEZE_GEARHEAD, true)

    private fun syncRuntimeFlags(context: Context) {
        val mode = loadSavedMode(context)
        AareDirectStageRegistry.enabled = (mode == CarConnectionMode.AARE_DIRECT_STAGE)
        applyManifestComponentsForMode(context, mode)
    }

    private fun applyManifestComponentsForMode(context: Context, mode: CarConnectionMode) {
        val app = context.applicationContext
        val pm = app.packageManager
        val enableAareUsb = mode.isAareReplacement
        val enableWireless = enableAareUsb && Settings(app).wireless

        setComponentEnabledQuietly(pm, ComponentName(app, UsbAccessoryActivity::class.java), enableAareUsb)
        setComponentEnabledQuietly(pm, ComponentName(app, WirelessReceiver::class.java), enableWireless)
        setComponentEnabledQuietly(pm, ComponentName(app, BootReceiver::class.java), enableWireless)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            setComponentEnabledQuietly(pm, ComponentName(app, CarPresenceService::class.java), enableWireless)
        }
    }

    private fun setComponentEnabledQuietly(pm: PackageManager, component: ComponentName, enabled: Boolean) {
        runCatching {
            val targetState = if (enabled) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            if (pm.getComponentEnabledSetting(component) != targetState) {
                pm.setComponentEnabledSetting(component, targetState, PackageManager.DONT_KILL_APP)
            }
        }
    }

    fun refreshState(context: Context) {
        val app = context.applicationContext
        val pm = app.packageManager
        val mode = loadSavedMode(app)
        val autoFreeze = isAutoFreezeGearhead(app)
        val aareSettings = Settings(app)

        val gearheadState = ShizukuSetup.androidAutoState(
            runCatching { pm.getApplicationEnabledSetting(GEARHEAD_PKG) }.getOrNull()
        )
        val usbComp = ComponentName(app, UsbAccessoryActivity::class.java)
        val usbEnabled = runCatching {
            pm.getComponentEnabledSetting(usbComp) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        }.getOrDefault(false)

        val uiModeMgr = app.getSystemService(UiModeManager::class.java)
        val inCarUiMode = (uiModeMgr?.currentModeType == Configuration.UI_MODE_TYPE_CAR)
        val anyAutoConnected = runCatching { AnySession.isConnected() }.getOrDefault(false)
        val carStageConnected = CarStageBridge.state.value.isCarSurfaceAttached
        val usbMgr = app.getSystemService(UsbManager::class.java)
        val attachedAccessory = runCatching { usbMgr?.accessoryList }
            .getOrNull()
            ?.firstOrNull { UsbAccessoryTransport.isAndroidAuto(it) }
        val usbCarLabel = attachedAccessory?.let { acc ->
            listOfNotNull(acc.manufacturer?.takeIf { it.isNotBlank() }, acc.model?.takeIf { it.isNotBlank() })
                .joinToString(" ")
                .ifBlank { "Android Auto USB" }
        }.orEmpty()

        val store = CertificateStore(app)
        val entries = store.entries()
        val now = Date()
        val dateFmt = DateFormat.getDateInstance(DateFormat.MEDIUM)
        val activeEntry = runCatching { store.pick(aareSettings.certificateIndex, now) }.getOrNull()

        val certSummaries = entries.map { e ->
            CertSummaryItem(
                name = e.name,
                issuer = e.identity.certificate.issuerX500Principal.name,
                validUntilText = dateFmt.format(e.notAfter),
                isGoogleIssued = e.isGoogleIssued,
                isExpired = !e.notAfter.after(now),
                removable = e.removable
            )
        }

        val missingWirelessPerms = computeMissingWirelessPermissions(app)
        val bondedCars = queryBondedWirelessCars(app)
        val canAutoApproveWifi = ShellWifi.available(app)
        val vpnActive = isSystemVpnActive(app)
        val canBypassVpn = ShellWifi.canBypassVpnSocketBlock(app)

        _state.update { st ->
            st.copy(
                selectedMode = mode,
                autoFreezeGearhead = autoFreeze,
                wirelessEnabledInAare = aareSettings.wireless,
                wirelessCompatibility = aareSettings.wirelessCompatibility,
                autoApproveCarWifi = aareSettings.companionWifiShizuku,
                canPrivilegedAutoApproveWifi = canAutoApproveWifi,
                isVpnActive = vpnActive,
                canPrivilegedBypassVpnSocket = canBypassVpn,
                companionSupported = CarCompanion.supported(app),
                missingWirelessPermissions = missingWirelessPerms,
                wirelessCars = bondedCars,
                showAllPhoneAppsInAare = aareSettings.standaloneApps && aareSettings.showAllPhoneApps,
                allowAppsWhileDrivingInAare = aareSettings.ignoreDriving,
                splitScreenEnabledInAare = aareSettings.splitScreen,
                floatingBubbleEnabledInAare = aareSettings.floatingBubbleMode,
                stopAudioOnDisconnectInAare = aareSettings.stopAudioOnDisconnect,
                gearheadInstalled = gearheadState != ShizukuSetup.AndroidAutoState.NOT_INSTALLED,
                gearheadEnabled = gearheadState == ShizukuSetup.AndroidAutoState.ENABLED,
                usbInterceptEnabled = usbEnabled,
                isStandardAaCarModeActive = inCarUiMode || anyAutoConnected || carStageConnected,
                attachedUsbCarName = usbCarLabel,
                hasGoogleCert = store.hasGoogleCertificate(),
                certAutoUpdate = aareSettings.certAutoUpdate,
                activeCertName = activeEntry?.name.orEmpty(),
                certs = certSummaries
            )
        }
    }

    fun requiredWirelessRuntimePermissions(): List<String> = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            add(Manifest.permission.BLUETOOTH_CONNECT)
            add(Manifest.permission.BLUETOOTH_SCAN)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.NEARBY_WIFI_DEVICES)
            add(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        if (Build.VERSION.SDK_INT >= 37) {
            add("android.permission.ACCESS_LOCAL_NETWORK")
        }
    }

    private fun computeMissingWirelessPermissions(context: Context): List<String> {
        val coreRequired = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_CONNECT)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.NEARBY_WIFI_DEVICES)
            } else {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
            }
            if (Build.VERSION.SDK_INT >= 37) {
                add("android.permission.ACCESS_LOCAL_NETWORK")
            }
        }
        return coreRequired.filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
    }

    @SuppressLint("MissingPermission")
    fun queryBondedWirelessCars(context: Context, refreshSdp: Boolean = false): List<WirelessBondedCarItem> {
        val app = context.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(app, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
        ) {
            return emptyList()
        }
        val adapter = app.getSystemService(BluetoothManager::class.java)?.adapter ?: return emptyList()
        if (!adapter.isEnabled) return emptyList()

        val companionCars = CarCompanion.cars(app).associateBy { it.address.uppercase() }
        val known = net.prototux.aare.KnownHeadUnits(app)

        return runCatching {
            adapter.bondedDevices.orEmpty().mapNotNull { dev ->
                val addr = dev.address?.uppercase() ?: return@mapNotNull null
                if (refreshSdp) {
                    net.prototux.aare.transport.wireless.WirelessAutoStarter.recordSdpQuery(app, addr, pending = true)
                    runCatching { dev.fetchUuidsWithSdp() }
                } else {
                    net.prototux.aare.transport.wireless.WirelessAutoStarter.querySdpIfNeeded(
                        app,
                        dev,
                        net.prototux.aare.AndroidAapLog,
                        "ui"
                    )
                }
                val rawName = runCatching { dev.name }.getOrNull().orEmpty()
                val rememberedName = runCatching { known.carName(addr) }.getOrNull().orEmpty()
                val label = rawName.ifBlank { rememberedName }.ifBlank { addr }
                val hasAaUuid = WirelessConnector.isHeadUnit(dev)
                val dongleHint = WirelessBootstrap.isDongle(rawName)
                val btConnected = WirelessConnector.isConnected(dev)
                val comp = companionCars[addr]

                WirelessBondedCarItem(
                    address = addr,
                    name = label,
                    hasAaWirelessUuid = hasAaUuid,
                    isDongleHint = dongleHint,
                    isBluetoothConnected = btConnected,
                    isCompanionAssociated = comp != null,
                    companionId = comp?.id
                )
            }.sortedWith(
                compareByDescending<WirelessBondedCarItem> { it.isBluetoothConnected && (it.hasAaWirelessUuid || it.isDongleHint) }
                    .thenByDescending { it.hasAaWirelessUuid || it.isDongleHint || it.isCompanionAssociated }
                    .thenByDescending { it.isBluetoothConnected }
                    .thenBy { it.name.lowercase() }
            )
        }.getOrDefault(emptyList())
    }

    suspend fun switchConnectionMode(
        context: Context,
        targetMode: CarConnectionMode,
        onLog: (String) -> Unit = {}
    ): Result<String?> = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        _state.update { it.copy(isBusy = true, lastStatusMessage = null) }
        try {
            prefs(app).edit().putString(KEY_MODE, targetMode.id).apply()
            AareDirectStageRegistry.enabled = (targetMode == CarConnectionMode.AARE_DIRECT_STAGE)
            applyManifestComponentsForMode(app, targetMode)

            if (!targetMode.isAareReplacement) {
                // Switching back to Google Android Auto: stop any running AARE session & re-enable gearhead
                runCatching {
                    app.startService(Intent(app, ProjectionService::class.java).setAction(ProjectionService.ACTION_STOP))
                }
                if (isAutoFreezeGearhead(app)) {
                    setGearheadPackageEnabled(app, enabled = true, onLog = onLog)
                }
            } else {
                // Switching to AARE Mode: auto-extract certificate from Gearhead BEFORE freezing it if needed
                val store = CertificateStore(app)
                if (!store.hasGoogleCertificate()) {
                    runCatching {
                        val extracted = GearheadKeyExtractor.extractFromInstalledGearhead(app)
                        val entry = store.importExtracted(extracted)
                        Settings(app).certificateIndex = store.indexOf(entry.name)
                        onLog("[CAR OS] Extracted mTLS certificate '${entry.name}' from installed Android Auto.")
                    }
                }
                if (isAutoFreezeGearhead(app)) {
                    setGearheadPackageEnabled(app, enabled = false, onLog = onLog)
                }
                if (Settings(app).wireless) {
                    runCatching { ProjectionService.probeWireless(app) }
                }
            }
            refreshState(app)
            Result.success(null)
        } catch (t: Throwable) {
            refreshState(app)
            Result.failure(t)
        } finally {
            _state.update { it.copy(isBusy = false) }
        }
    }

    fun setAutoFreezeGearhead(context: Context, enabled: Boolean) {
        val app = context.applicationContext
        prefs(app).edit().putBoolean(KEY_AUTO_FREEZE_GEARHEAD, enabled).apply()
        refreshState(app)
    }

    fun setWirelessEnabledInAare(context: Context, enabled: Boolean) {
        val app = context.applicationContext
        Settings(app).wireless = enabled
        syncRuntimeFlags(app)
        if (enabled && loadSavedMode(app).isAareReplacement) {
            runCatching { ProjectionService.probeWireless(app) }
        }
        refreshState(app)
    }

    fun setWirelessCompatibility(context: Context, mode: String) {
        val app = context.applicationContext
        Settings(app).wirelessCompatibility = mode
        refreshState(app)
    }

    fun setAutoApproveCarWifi(context: Context, enabled: Boolean) {
        val app = context.applicationContext
        Settings(app).companionWifiShizuku = enabled
        refreshState(app)
    }

    fun refreshBluetoothSdpAndCars(context: Context) {
        val app = context.applicationContext
        val cars = queryBondedWirelessCars(app, refreshSdp = true)
        _state.update { it.copy(wirelessCars = cars, missingWirelessPermissions = computeMissingWirelessPermissions(app)) }
    }

    fun connectWirelessCarNow(context: Context, address: String, onLog: (String) -> Unit = {}) {
        val app = context.applicationContext
        val s = Settings(app)
        if (!s.wireless) {
            s.wireless = true
            syncRuntimeFlags(app)
        }
        onLog("[CAR OS Wireless] Connecting to Bluetooth head unit $address…")
        ProjectionService.startWireless(app, address.uppercase())
        refreshState(app)
    }

    fun openSystemBluetoothSettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(AndroidSettings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun openSystemVpnSettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(AndroidSettings.ACTION_VPN_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(AndroidSettings.ACTION_WIRELESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun isSystemVpnActive(context: Context): Boolean = runCatching {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return@runCatching false
        val activeCaps = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }
        if (activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true) return@runCatching true
        cm.allNetworks.any { net ->
            cm.getNetworkCapabilities(net)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        }
    }.getOrDefault(false)

    /**
     * Grants AARE runtime permissions & NotificationListener access automatically via
     * Shizuku, Root, or Local Wireless ADB. Returns number of items granted/verified, or null if no privileged backend.
     */
    suspend fun grantAllAarePermissionsPrivileged(
        context: Context,
        onLog: (String) -> Unit = {}
    ): Int? = withContext(Dispatchers.IO) {
        val app = context.applicationContext

        // 1. Try Shizuku first if running & authorized
        if (ShizukuSetupClient.available()) {
            val items = ShizukuSetupClient(app).grantAll()
            if (items != null) {
                val okCount = items.count { it.ok }
                onLog("[Shizuku] Granted/verified $okCount CAR OS permissions.")
                refreshState(app)
                return@withContext okCount
            }
        }

        val userId = Process.myUid() / 100_000
        val pkg = app.packageName
        val perms = SetupPermissions.forSdk(Build.VERSION.SDK_INT)
        val listenerComp = ComponentName(pkg, CarNotificationListener::class.java.name).flattenToString()

        // 2. Try Root
        val rootReady = runCatching { Shell.isAppGrantedRoot() == true || Shell.getShell().isRoot }.getOrDefault(false)
        if (rootReady) {
            var count = 0
            for (p in perms) {
                if (ContextCompat.checkSelfPermission(app, p) == PackageManager.PERMISSION_GRANTED) {
                    count++
                    continue
                }
                runCatching { Shell.cmd("pm grant --user $userId $pkg $p").exec() }
                if (ContextCompat.checkSelfPermission(app, p) == PackageManager.PERMISSION_GRANTED) count++
            }
            runCatching { Shell.cmd("cmd notification allow_listener $listenerComp $userId").exec() }
            onLog("[Root] Granted/verified $count CAR OS permissions + Notification access.")
            refreshState(app)
            return@withContext count
        }

        // 3. Try Local Wireless ADB
        val adb = LocalAdbConnectionManager.getInstance(app)
        if (adb.isConnected || adb.hasPairedKeys()) {
            var count = 0
            for (p in perms) {
                if (ContextCompat.checkSelfPermission(app, p) == PackageManager.PERMISSION_GRANTED) {
                    count++
                    continue
                }
                adb.execShell("pm grant --user $userId $pkg $p", timeoutMs = 5_000L)
                if (ContextCompat.checkSelfPermission(app, p) == PackageManager.PERMISSION_GRANTED) count++
            }
            adb.execShell("cmd notification allow_listener $listenerComp $userId", timeoutMs = 5_000L)
            onLog("[Local ADB] Granted/verified $count CAR OS permissions + Notification access.")
            refreshState(app)
            return@withContext count
        }

        null
    }

    fun setShowAllPhoneAppsInAare(context: Context, enabled: Boolean) {
        val app = context.applicationContext
        val s = Settings(app)
        if (enabled) {
            s.standaloneApps = true
            s.showAllPhoneApps = true
        } else {
            s.showAllPhoneApps = false
        }
        refreshState(app)
    }

    fun setAllowAppsWhileDrivingInAare(context: Context, enabled: Boolean) {
        val app = context.applicationContext
        Settings(app).ignoreDriving = enabled
        refreshState(app)
    }

    fun setSplitScreenInAare(context: Context, enabled: Boolean) {
        val app = context.applicationContext
        Settings(app).splitScreen = enabled
        refreshState(app)
    }

    fun setFloatingBubbleInAare(context: Context, enabled: Boolean) {
        val app = context.applicationContext
        Settings(app).floatingBubbleMode = enabled
        refreshState(app)
    }

    fun setStopAudioOnDisconnectInAare(context: Context, enabled: Boolean) {
        val app = context.applicationContext
        Settings(app).stopAudioOnDisconnect = enabled
        refreshState(app)
    }

    /**
     * Enables or disables (`pm disable-user`) Google Android Auto (`com.google.android.projection.gearhead`)
     * using Root -> Shizuku -> Local Wireless ADB, preserving all user data.
     */
    suspend fun setGearheadPackageEnabled(
        context: Context,
        enabled: Boolean,
        onLog: (String) -> Unit = {}
    ): Boolean = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val pm = app.packageManager
        val currentState = ShizukuSetup.androidAutoState(
            runCatching { pm.getApplicationEnabledSetting(GEARHEAD_PKG) }.getOrNull()
        )
        if (currentState == ShizukuSetup.AndroidAutoState.NOT_INSTALLED) return@withContext true
        val desired = if (enabled) ShizukuSetup.AndroidAutoState.ENABLED else ShizukuSetup.AndroidAutoState.DISABLED
        if (currentState == desired) return@withContext true

        val userId = Process.myUid() / 100_000
        val shellCmd = if (enabled) {
            "pm enable --user $userId $GEARHEAD_PKG"
        } else {
            "pm disable-user --user $userId $GEARHEAD_PKG"
        }

        // 1. Try Root
        val rootWorked = runCatching {
            if (Shell.isAppGrantedRoot() == true || Shell.getShell().isRoot) {
                val res = Shell.cmd(shellCmd).exec()
                res.isSuccess
            } else {
                false
            }
        }.getOrDefault(false)
        if (rootWorked && checkGearheadMatches(pm, desired)) {
            onLog("[Root] $shellCmd -> OK")
            refreshState(app)
            return@withContext true
        }

        // 2. Try Shizuku
        if (ShizukuSetupClient.available()) {
            val err = ShizukuSetupClient(app).setAndroidAutoEnabled(enabled)
            if (err == null && checkGearheadMatches(pm, desired)) {
                onLog("[Shizuku] $shellCmd -> OK")
                refreshState(app)
                return@withContext true
            }
        }

        // 3. Try Local Wireless ADB
        val adbMgr = LocalAdbConnectionManager.getInstance(app)
        if (adbMgr.isConnected) {
            val adbRes = adbMgr.execShell(shellCmd)
            if (adbRes.isSuccess && checkGearheadMatches(pm, desired)) {
                onLog("[Local ADB] $shellCmd -> OK")
                refreshState(app)
                return@withContext true
            }
        }

        onLog("[Gearhead] Privileged toggle unavailable; manual App Info disable/enable required.")
        refreshState(app)
        false
    }

    private fun checkGearheadMatches(pm: PackageManager, desired: ShizukuSetup.AndroidAutoState): Boolean {
        val actual = ShizukuSetup.androidAutoState(
            runCatching { pm.getApplicationEnabledSetting(GEARHEAD_PKG) }.getOrNull()
        )
        return actual == desired
    }

    suspend fun extractCertFromInstalledGearhead(context: Context): Result<CertSummaryItem> =
        withContext(Dispatchers.IO) {
            val app = context.applicationContext
            _state.update { it.copy(isBusy = true, lastStatusMessage = null) }
            try {
                val extracted = GearheadKeyExtractor.extractFromInstalledGearhead(app)
                val store = CertificateStore(app)
                val entry = store.importExtracted(extracted)
                Settings(app).certificateIndex = store.indexOf(entry.name)
                refreshState(app)
                val item = _state.value.certs.first { it.name == entry.name }
                Result.success(item)
            } catch (t: Throwable) {
                refreshState(app)
                Result.failure(t)
            } finally {
                _state.update { it.copy(isBusy = false) }
            }
        }

    fun setCertAutoUpdate(context: Context, enabled: Boolean) {
        val app = context.applicationContext
        Settings(app).certAutoUpdate = enabled
        net.prototux.aare.cert.CertificateUpdates.refresh(app)
        refreshState(app)
    }

    fun isPkcs12Uri(context: Context, uri: Uri): Boolean {
        val name = resolveUriDisplayName(context, uri)
        val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty()
        return name.endsWith(".p12", ignoreCase = true) ||
            name.endsWith(".pfx", ignoreCase = true) ||
            mime.equals("application/x-pkcs12", ignoreCase = true)
    }

    private fun resolveUriDisplayName(context: Context, uri: Uri): String =
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
            ?: uri.lastPathSegment?.substringAfterLast('/')
            ?: "Imported Certificate"

    suspend fun importPkcs12Certificate(
        context: Context,
        uri: Uri,
        password: String
    ): Result<CertSummaryItem> = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        _state.update { it.copy(isBusy = true, lastStatusMessage = null) }
        try {
            val store = CertificateStore(app)
            val name = resolveUriDisplayName(app, uri)
            val entry = store.importPkcs12(name, uri, password.toCharArray())
            Settings(app).certificateIndex = store.indexOf(entry.name)
            refreshState(app)
            val item = _state.value.certs.first { it.name == entry.name }
            Result.success(item)
        } catch (t: Throwable) {
            refreshState(app)
            Result.failure(t)
        } finally {
            _state.update { it.copy(isBusy = false) }
        }
    }

    suspend fun importSeparatePemCertificateAndKey(
        context: Context,
        certUri: Uri,
        keyUri: Uri
    ): Result<CertSummaryItem> = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        _state.update { it.copy(isBusy = true, lastStatusMessage = null) }
        try {
            val certPem = app.contentResolver.openInputStream(certUri)
                ?.use { it.readBytes().decodeToString() }
                ?: throw IllegalStateException("Cannot open certificate PEM file")
            val keyPem = app.contentResolver.openInputStream(keyUri)
                ?.use { it.readBytes().decodeToString() }
                ?: throw IllegalStateException("Cannot open private key PEM file")
            val store = CertificateStore(app)
            val entry = store.importPem(resolveUriDisplayName(app, certUri), certPem, keyPem)
            Settings(app).certificateIndex = store.indexOf(entry.name)
            refreshState(app)
            val item = _state.value.certs.first { it.name == entry.name }
            Result.success(item)
        } catch (t: Throwable) {
            refreshState(app)
            Result.failure(t)
        } finally {
            _state.update { it.copy(isBusy = false) }
        }
    }

    class SeparateKeyRequiredException : IllegalStateException("Certificate PEM lacks private key; select private key PEM next")

    suspend fun extractCertFromExternalUri(context: Context, uri: Uri): Result<CertSummaryItem> =
        withContext(Dispatchers.IO) {
            val app = context.applicationContext
            _state.update { it.copy(isBusy = true, lastStatusMessage = null) }
            val tempFile = File(app.cacheDir, "gearhead_cert_src_${System.currentTimeMillis()}.bin")
            try {
                app.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tempFile).use { output -> input.copyTo(output) }
                } ?: throw IllegalStateException("Cannot open selected file")

                // First check if it's a plain PEM file
                val headBytes = ByteArray(minOf(tempFile.length().toInt(), 64 * 1024))
                tempFile.inputStream().use { it.read(headBytes) }
                val headText = String(headBytes, Charsets.UTF_8)
                val store = CertificateStore(app)
                val entry = when {
                    headText.contains("-----BEGIN CERTIFICATE-----") &&
                        headText.contains("PRIVATE KEY-----") -> {
                        val fullPem = tempFile.readText(Charsets.UTF_8)
                        store.importPem(resolveUriDisplayName(app, uri), fullPem, fullPem)
                    }
                    headText.contains("-----BEGIN CERTIFICATE-----") -> {
                        throw SeparateKeyRequiredException()
                    }
                    else -> {
                        val extracted = GearheadKeyExtractor.extractFromExternalFile(tempFile)
                        store.importExtracted(extracted)
                    }
                }
                Settings(app).certificateIndex = store.indexOf(entry.name)
                refreshState(app)
                val item = _state.value.certs.first { it.name == entry.name }
                Result.success(item)
            } catch (t: Throwable) {
                refreshState(app)
                Result.failure(t)
            } finally {
                runCatching { tempFile.delete() }
                _state.update { it.copy(isBusy = false) }
            }
        }

    suspend fun downloadLatestOnlineCertificate(context: Context): Result<CertSummaryItem> =
        withContext(Dispatchers.IO) {
            val app = context.applicationContext
            _state.update { it.copy(isBusy = true, lastStatusMessage = null) }
            try {
                val downloaded = CertificateDownload.fetch()
                val store = CertificateStore(app)
                val entry = store.importDownloaded(downloaded)
                Settings(app).certificateIndex = store.indexOf(entry.name)
                refreshState(app)
                val item = _state.value.certs.first { it.name == entry.name }
                Result.success(item)
            } catch (t: Throwable) {
                refreshState(app)
                Result.failure(t)
            } finally {
                _state.update { it.copy(isBusy = false) }
            }
        }

    fun removeCertificate(context: Context, certName: String) {
        val app = context.applicationContext
        val store = CertificateStore(app)
        store.entries().firstOrNull { it.name == certName && it.removable }?.let { store.remove(it) }
        refreshState(app)
    }

    fun openAareSettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(context, AareSettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun openAarePreview(context: Context) {
        runCatching {
            context.startActivity(
                Intent(context, CarPreviewActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun openGearheadSystemAppInfo(context: Context) {
        runCatching {
            val intent = Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", GEARHEAD_PKG, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
