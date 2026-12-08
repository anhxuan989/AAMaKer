package com.aamaker.app.input

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import java.util.concurrent.Executors

/**
 * Captures the phone's screen auto-rotate (`ACCELEROMETER_ROTATION`) and locked orientation
 * (`USER_ROTATION`) before an Android Auto / Car session starts, and reliably restores them
 * when the car disconnects — even if Gearhead or OEM system services re-write `ACCELEROMETER_ROTATION`
 * moments after teardown or if the session was terminated without calling `onDestroy`.
 */
object PhoneRotationStateGuard {

    private const val PREFS_NAME = "aamaker_rotation_guard"
    private const val KEY_AUTO_ROTATE = "saved_accelerometer_rotation"
    private const val KEY_USER_ROTATION = "saved_user_rotation"

    private const val ACTION_USB_STATE = "android.hardware.usb.action.USB_STATE"
    private const val ACTION_CAR_CONNECTION_UPDATED = "androidx.car.app.connection.action.CAR_CONNECTION_UPDATED"
    private const val ACTION_EXIT_CAR_MODE = "android.app.action.EXIT_CAR_MODE"
    private const val ACTION_GEARHEAD_PROJECTION_ENDED = "com.google.android.gms.car.PROJECTION_ENDED"

    private val mainHandler = Handler(Looper.getMainLooper())
    private val bgExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "AAMaker-RotationRestore").apply { isDaemon = true }
    }

    private val lock = Any()
    private val activeSessionOwners = LinkedHashSet<String>()
    private var disconnectReceiver: BroadcastReceiver? = null
    private var delayedRestoreRunnable: Runnable? = null
    private var lateReapplyRunnable: Runnable? = null

    @Volatile
    private var lastSessionStartedUptimeMs: Long = 0L

    /**
     * Recovers any leftover rotation state if the app process died or was force-stopped
     * mid-drive while no car session is currently active.
     */
    @JvmStatic
    fun recoverIfLeftOver(context: Context, isCarActiveNow: Boolean) {
        val appCtx = context.applicationContext
        AAMakerCentralBridgeExecutor.setContext(appCtx)
        if (isCarActiveNow) return
        val hasActiveOwners = synchronized(lock) { activeSessionOwners.isNotEmpty() }
        if (hasActiveOwners) return
        val sp = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (sp.contains(KEY_AUTO_ROTATE)) {
            consumeAndRestoreNow(appCtx, includeDelayedVerification = false)
        }
    }

    @JvmStatic
    @JvmOverloads
    fun captureBeforeCarSession(context: Context, sessionOwner: String = "default") {
        val appCtx = context.applicationContext
        AAMakerCentralBridgeExecutor.setContext(appCtx)
        synchronized(lock) {
            cancelPendingRestoreLocked()
            activeSessionOwners.add(sessionOwner)
            lastSessionStartedUptimeMs = SystemClock.uptimeMillis()
            registerDisconnectWatchersLocked(appCtx)
        }

        try {
            val sp = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (sp.contains(KEY_AUTO_ROTATE)) return
            val resolver = appCtx.contentResolver
            val autoRotate = Settings.System.getInt(
                resolver,
                Settings.System.ACCELEROMETER_ROTATION,
                0
            ).coerceIn(0, 1)
            val userRotation = Settings.System.getInt(
                resolver,
                Settings.System.USER_ROTATION,
                0
            ).coerceIn(0, 3)
            // Use commit() so the user's pre-drive state is persisted immediately even if killed
            sp.edit()
                .putInt(KEY_AUTO_ROTATE, autoRotate)
                .putInt(KEY_USER_ROTATION, userRotation)
                .commit()
        } catch (_: Throwable) {
        }
    }

    @JvmStatic
    @JvmOverloads
    fun restoreAfterCarSession(context: Context, sessionOwner: String? = null) {
        val appCtx = context.applicationContext
        AAMakerCentralBridgeExecutor.setContext(appCtx)
        val shouldRestoreNow = synchronized(lock) {
            if (sessionOwner != null) {
                activeSessionOwners.remove(sessionOwner)
            } else {
                activeSessionOwners.clear()
            }
            activeSessionOwners.isEmpty()
        }
        if (!shouldRestoreNow) return
        consumeAndRestoreNow(appCtx, includeDelayedVerification = true)
    }

    private fun onExternalDisconnectSignal(appCtx: Context, delayMs: Long) {
        synchronized(lock) {
            // Ignore stale sticky broadcasts arriving right as a new car session starts
            if (SystemClock.uptimeMillis() - lastSessionStartedUptimeMs < 1500L && delayMs > 0L) {
                return
            }
            delayedRestoreRunnable?.let { mainHandler.removeCallbacks(it) }
            val task = Runnable {
                synchronized(lock) {
                    activeSessionOwners.clear()
                    delayedRestoreRunnable = null
                }
                consumeAndRestoreNow(appCtx, includeDelayedVerification = true)
            }
            delayedRestoreRunnable = task
            if (delayMs <= 0L) {
                mainHandler.post(task)
            } else {
                mainHandler.postDelayed(task, delayMs)
            }
        }
    }

    private fun cancelPendingRestoreLocked() {
        delayedRestoreRunnable?.let { mainHandler.removeCallbacks(it) }
        delayedRestoreRunnable = null
        lateReapplyRunnable?.let { mainHandler.removeCallbacks(it) }
        lateReapplyRunnable = null
    }

    private fun consumeAndRestoreNow(appCtx: Context, includeDelayedVerification: Boolean) {
        val (autoRotate, userRotation) = synchronized(lock) {
            unregisterDisconnectWatchersLocked(appCtx)
            try {
                val sp = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                if (!sp.contains(KEY_AUTO_ROTATE)) return
                val savedAuto = sp.getInt(KEY_AUTO_ROTATE, -1)
                val savedUser = sp.getInt(KEY_USER_ROTATION, -1)
                sp.edit()
                    .remove(KEY_AUTO_ROTATE)
                    .remove(KEY_USER_ROTATION)
                    .commit()
                savedAuto to savedUser
            } catch (_: Throwable) {
                return
            }
        }

        if (autoRotate !in 0..1) return

        applyRotationOnce(appCtx, autoRotate, userRotation)

        if (includeDelayedVerification) {
            // Gearhead / GMS Car / OEM CarMode often flips ACCELEROMETER_ROTATION asynchronously
            // 300ms - 1200ms after Session.onDestroy or USB detach. Re-verify & re-apply if needed
            // (cancelled immediately if a new car session starts).
            synchronized(lock) {
                lateReapplyRunnable?.let { mainHandler.removeCallbacks(it) }
                val verifyTask = Runnable {
                    val sessionRestarted = synchronized(lock) {
                        lateReapplyRunnable = null
                        activeSessionOwners.isNotEmpty()
                    }
                    if (!sessionRestarted && isCurrentRotationMismatched(appCtx, autoRotate, userRotation)) {
                        applyRotationOnce(appCtx, autoRotate, userRotation)
                    }
                }
                lateReapplyRunnable = verifyTask
                mainHandler.postDelayed(verifyTask, 900L)
            }
        }
    }

    private fun isCurrentRotationMismatched(appCtx: Context, targetAutoRotate: Int, targetUserRotation: Int): Boolean {
        return try {
            val resolver = appCtx.contentResolver
            val curAuto = Settings.System.getInt(resolver, Settings.System.ACCELEROMETER_ROTATION, -1)
            if (curAuto != targetAutoRotate) return true
            if (targetAutoRotate == 0 && targetUserRotation in 0..3) {
                val curUser = Settings.System.getInt(resolver, Settings.System.USER_ROTATION, -1)
                if (curUser != targetUserRotation) return true
            }
            false
        } catch (_: Throwable) {
            true
        }
    }

    private fun applyRotationOnce(appCtx: Context, autoRotate: Int, userRotation: Int) {
        // 1. Direct restore if WRITE_SETTINGS permission is granted
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.System.canWrite(appCtx)) {
                val resolver = appCtx.contentResolver
                Settings.System.putInt(resolver, Settings.System.ACCELEROMETER_ROTATION, autoRotate)
                if (autoRotate == 0 && userRotation in 0..3) {
                    Settings.System.putInt(resolver, Settings.System.USER_ROTATION, userRotation)
                }
            }
        } catch (_: Throwable) {
        }

        // 2. Privileged restore via Shizuku / Root / Local Wireless ADB (works even without WRITE_SETTINGS)
        bgExecutor.execute {
            try {
                AAMakerCentralBridgeExecutor.executeRestorePhoneRotation(autoRotate, userRotation, appCtx)
            } catch (_: Throwable) {
            }
        }
    }

    private fun registerDisconnectWatchersLocked(appCtx: Context) {
        if (disconnectReceiver != null) return
        try {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    val action = intent?.action ?: return
                    // Sticky broadcasts (like USB_STATE) fire synchronously or immediately upon registration;
                    // ignore non-explicit sticky echoes during the first 1200ms of session startup.
                    if (isInitialStickyBroadcast) return
                    when (action) {
                        ACTION_CAR_CONNECTION_UPDATED -> {
                            val connType = intent.getIntExtra("CarConnectionState", -1)
                                .takeIf { it >= 0 }
                                ?: intent.getIntExtra("connection_type", -1)
                            if (connType == 0) {
                                onExternalDisconnectSignal(appCtx, delayMs = 250L)
                            }
                        }
                        ACTION_EXIT_CAR_MODE,
                        ACTION_GEARHEAD_PROJECTION_ENDED -> {
                            onExternalDisconnectSignal(appCtx, delayMs = 250L)
                        }
                        Intent.ACTION_POWER_DISCONNECTED -> {
                            // Only treat power disconnect as session end if no wireless car mode remains active after 1.2s
                            onExternalDisconnectSignal(appCtx, delayMs = 1200L)
                        }
                        ACTION_USB_STATE -> {
                            val connected = intent.getBooleanExtra("connected", true)
                            if (!connected) {
                                onExternalDisconnectSignal(appCtx, delayMs = 1000L)
                            }
                        }
                    }
                }
            }
            val filter = IntentFilter().apply {
                addAction(ACTION_CAR_CONNECTION_UPDATED)
                addAction(ACTION_EXIT_CAR_MODE)
                addAction(ACTION_GEARHEAD_PROJECTION_ENDED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
                addAction(ACTION_USB_STATE)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appCtx.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                appCtx.registerReceiver(receiver, filter)
            }
            disconnectReceiver = receiver
        } catch (_: Throwable) {
        }
    }

    private fun unregisterDisconnectWatchersLocked(appCtx: Context) {
        val r = disconnectReceiver ?: return
        disconnectReceiver = null
        try {
            appCtx.unregisterReceiver(r)
        } catch (_: Throwable) {
        }
    }
}
