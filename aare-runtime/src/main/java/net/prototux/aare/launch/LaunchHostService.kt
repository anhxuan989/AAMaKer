package net.prototux.aare.launch

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.ActivityOptions
import android.content.AttributionSource
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Looper
import android.os.Parcel
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import android.util.Log
import android.view.Display
import android.view.InputEvent
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.Surface
import android.view.View
import android.view.WindowManager
import net.prototux.aare.BuildConfig
import net.prototux.aare.privileged.HelperCaller
import net.prototux.aare.privileged.HelperInput
import net.prototux.aare.privileged.HiddenApi
import net.prototux.aare.privileged.PrivilegedCommand
import org.lsposed.hiddenapibypass.HiddenApiBypass
import java.lang.reflect.Constructor
import java.lang.reflect.Method
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

/**
 * Privileged phone-app display & input host (`UID 2000` via Shizuku / Local Wireless ADB or `UID 0` via Root,
 * or in-process Direct Mode).
 *
 * Hardened with the battle-tested `CarStageDisplayServer` / `DisplayService` architecture:
 * 1. Full hidden-API exemption (`VMRuntime.setHiddenApiExemptions(["L"])` + `ApplicationSharedMemory` on Android 15+)
 * 2. `ShellContext` (`com.android.shell` package + `AttributionSource`) + `DisplayManager(ShellContext)`
 *    so `DisplayManagerService` / `ActivityTaskManager` never reject UID 2000 calls with `Package android does not belong to 2000`.
 * 3. Multi-tier `PUBLIC | PRESENTATION | OWN_CONTENT_ONLY | SUPPORTS_TOUCH | TRUSTED | ALWAYS_UNLOCKED | OWN_FOCUS`
 *    VirtualDisplay flags + `DisplayManagerGlobal` fallback so OEM ROMs (Xiaomi HyperOS, Samsung OneUI, ColorOS, Pixel)
 *    never fail or fall back to an untrusted display that refuses third-party activities.
 * 4. Fixed landscape display rotation (`keepDisplayLandscape`) so portrait-only phone apps stay upright without turning
 *    the car screen into a sideways strip.
 * 5. Live task relocation (`moveRootTaskToDisplay`) + `IActivityTaskManager.startActivity` + `am start --display` fallback
 *    so apps already open on the phone move straight onto the car display instead of opening on the phone screen (leaving the car black!).
 * 6. Screen-off / DisplayGroup wake lock + `requestDisplayPower(displayId, ON)` + compositor nudge pulse so frames flow
 *    immediately even when the phone is locked or its screen is dark.
 */
class LaunchHostService(
    private val injectedContext: Context?,
    private val inProcess: Boolean,
    /** The only uid served ([HelperCaller]). */
    private val appUid: Int,
) : ILaunchHost.Stub() {

    constructor() : this(null, false, HelperCaller.UNKNOWN)
    /** Shizuku passes a Context (made for AARE's package) when the service has this constructor. */
    constructor(context: Context?) : this(context, false, HelperCaller.ofShizuku(context))
    /** Direct Mode in-process constructor (`LaunchHostService(app, inProcess = true)`). */
    constructor(context: Context?, inProcess: Boolean) : this(
        context,
        inProcess,
        if (inProcess) Process.myUid() else HelperCaller.ofShizuku(context),
    )
    /** The su/adb helper ([LaunchMain]) passes no context, and [appUid]. */
    constructor(context: Context?, appUid: Int) : this(context, false, appUid)

    @Volatile private var display: VirtualDisplay? = null
    @Volatile private var displayId: Int = -1
    @Volatile private var baseWidth: Int = 0
    @Volatile private var baseHeight: Int = 0
    @Volatile private var droppedLogged = false
    @Volatile private var keyboardInCar = false
    @Volatile private var displayWakeLock: PowerManager.WakeLock? = null
    @Volatile private var phoneBrightWakeLock: PowerManager.WakeLock? = null
    @Volatile private var activePackage: String = ""
    @Volatile private var powerController: LaunchPanelPowerController? = null
    private var screenOffReceiver: BroadcastReceiver? = null
    private var receiverContext: Context? = null
    private var cachedShellContext: Context? = null
    private var cachedDisplayManager: DisplayManager? = null
    private var nudgeThread: HandlerThread? = null
    private var nudgeHandler: Handler? = null
    private val whitelistedPkgs = ConcurrentHashMap.newKeySet<String>()
    private val overlayPermCache = ConcurrentHashMap<String, Boolean>()
    private val pipSupportCache = ConcurrentHashMap<String, Boolean>()
    @Volatile private var lastDumpsysMs: Long = 0L
    @Volatile private var cachedOverlayInfo: FloatingWindowInspector.OverlayWindowInfo? = null
    @Volatile private var cachedOverlayPkg: String = ""

    init {
        exemptHiddenApis()
        initApplicationSharedMemoryIfNeeded()
    }

    override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
        if (!inProcess) HelperCaller.enforce(code, appUid, TAG)
        return super.onTransact(code, data, reply, flags)
    }

    override fun start(
        surface: Surface,
        width: Int,
        height: Int,
        dpi: Int,
        packageName: String,
        keepDisplayAwake: Boolean,
    ): Int {
        stop()
        val ctx = callerContext() ?: return LaunchCode.NO_DISPLAY
        if (!mayLaunch(ctx, packageName)) return LaunchCode.NO_DISPLAY
        val safeW = width.coerceIn(160, 3840)
        val safeH = height.coerceIn(160, 2160)
        val safeDpi = dpi.coerceIn(120, 640)
        val vd = createDisplay(ctx, surface, safeW, safeH, safeDpi) ?: return LaunchCode.NO_DISPLAY
        display = vd
        val id = vd.display?.displayId ?: -1
        if (id < 0) {
            runCatching { vd.release() }
            display = null
            return LaunchCode.NO_DISPLAY
        }
        displayId = id
        baseWidth = safeW
        baseHeight = safeH
        activePackage = packageName
        droppedLogged = false
        keepDisplayLandscape(id)
        keyboard(id, keyboardInCar)
        ensureDisplayAwake(ctx, id, keepPhoneAwakeToo = keepDisplayAwake || !hasOwnDisplayGroup(id))
        whitelistPackageForBackground(packageName)
        if (!launchOrMovePackageToDisplay(ctx, packageName, id)) {
            Log.w(TAG, "created display $id but could not launch $packageName on it")
            stopForSwitch(true)
            return LaunchCode.NOT_STARTED
        }
        powerController?.reassertBlankAfterLaunch()
        nudgeDisplayComposite(ctx, vd)
        return id
    }

    override fun startDrivingNav(
        surface: Surface,
        width: Int,
        height: Int,
        dpi: Int,
        packageName: String,
        keepDisplayAwake: Boolean,
    ): Int {
        stop()
        val ctx = callerContext() ?: return -1
        if (!mayLaunch(ctx, packageName)) return -1
        val safeW = width.coerceIn(160, 3840)
        val safeH = height.coerceIn(160, 2160)
        // Slightly larger automotive DPI scale so driving HUD buttons, turn cards & street labels match Android Auto readability
        val carDpi = (dpi * 1.15f).toInt().coerceIn(140, 640)
        val vd = createDisplay(ctx, surface, safeW, safeH, carDpi) ?: return -1
        display = vd
        val id = vd.display?.displayId ?: -1
        if (id < 0) {
            runCatching { vd.release() }
            display = null
            return -1
        }
        displayId = id
        baseWidth = safeW
        baseHeight = safeH
        activePackage = packageName
        droppedLogged = false
        keepDisplayLandscape(id)
        keyboard(id, keyboardInCar)
        ensureDisplayAwake(ctx, id, keepPhoneAwakeToo = keepDisplayAwake || !hasOwnDisplayGroup(id))
        whitelistPackageForBackground(packageName)
        if (!launchDrivingNavOnDisplay(ctx, packageName, id)) {
            Log.w(TAG, "created display $id but could not launch driving nav for $packageName")
        }
        powerController?.reassertBlankAfterLaunch()
        nudgeDisplayComposite(ctx, vd)
        return id
    }

    override fun attachNavigationIfRunning(
        surface: Surface,
        width: Int,
        height: Int,
        dpi: Int,
        packageName: String,
        keepDisplayAwake: Boolean,
    ): Int {
        stop()
        val ctx = callerContext() ?: return -1
        val safeW = width.coerceIn(160, 3840)
        val safeH = height.coerceIn(160, 2160)
        val safeDpi = dpi.coerceIn(120, 640)
        val vd = createDisplay(ctx, surface, safeW, safeH, safeDpi) ?: return -1
        display = vd
        val id = vd.display?.displayId ?: -1
        if (id < 0) {
            runCatching { vd.release() }
            display = null
            return -1
        }
        displayId = id
        baseWidth = safeW
        baseHeight = safeH
        activePackage = packageName
        keepDisplayLandscape(id)
        keyboard(id, keyboardInCar)
        ensureDisplayAwake(ctx, id, keepPhoneAwakeToo = keepDisplayAwake || !hasOwnDisplayGroup(id))
        whitelistPackageForBackground(packageName)
        if (!attachOrResumeNavigationOnDisplay(ctx, packageName, id)) {
            Log.w(TAG, "created display $id but could not attach active navigation for $packageName")
        }
        powerController?.reassertBlankAfterLaunch()
        nudgeDisplayComposite(ctx, vd)
        return id
    }

    override fun isNavigationActive(packageName: String): Boolean {
        val pkg = packageName.trim()
        if (pkg.isEmpty()) return false
        // 1. Check privileged IActivityManager running foreground services (e.g. Google Maps NavigationService)
        val fgNavService = runCatching {
            val am = ActivityManager::class.java.getMethod("getService").invoke(null) ?: return@runCatching false
            val getServices = am.javaClass.methods.firstOrNull {
                it.name == "getServices" &&
                    it.parameterTypes.size == 2 &&
                    it.parameterTypes[0] == Int::class.javaPrimitiveType &&
                    it.parameterTypes[1] == Int::class.javaPrimitiveType
            } ?: return@runCatching false
            val services = getServices.invoke(am, 200, 0) as? List<*> ?: return@runCatching false
            services.any { raw ->
                val rsi = raw as? ActivityManager.RunningServiceInfo ?: return@any false
                if (!rsi.foreground || rsi.service?.packageName != pkg) return@any false
                val cls = rsi.service?.className.orEmpty()
                cls.contains("Navigation", ignoreCase = true) ||
                    cls.contains("Guidance", ignoreCase = true) ||
                    cls.contains("NavService", ignoreCase = true) ||
                    cls.contains("TurnByTurn", ignoreCase = true)
            }
        }.getOrDefault(false)
        if (fgNavService) return true

        // 2. Fallback: check INotificationManager for an ongoing CATEGORY_NAVIGATION notification from [pkg]
        return runCatching {
            val binder = Class.forName("android.os.ServiceManager")
                .getMethod("getService", String::class.java)
                .invoke(null, Context.NOTIFICATION_SERVICE) as? IBinder ?: return@runCatching false
            val inm = Class.forName("android.app.INotificationManager\$Stub")
                .getMethod("asInterface", IBinder::class.java)
                .invoke(null, binder) ?: return@runCatching false
            val callerPkg = if (inProcess) (injectedContext?.packageName ?: SHELL_PKG) else SHELL_PKG
            val listObj = runCatching {
                inm.javaClass.getMethod("getActiveNotifications", String::class.java).invoke(inm, callerPkg)
            }.getOrNull()
            val arr = when (listObj) {
                is Array<*> -> listObj.toList()
                else -> runCatching { listObj?.javaClass?.getMethod("getList")?.invoke(listObj) as? List<*> }.getOrNull().orEmpty()
            }
            arr.any { item ->
                val sbn = item as? android.service.notification.StatusBarNotification ?: return@any false
                val n = sbn.notification ?: return@any false
                sbn.packageName == pkg &&
                    n.category == android.app.Notification.CATEGORY_NAVIGATION &&
                    (n.flags and android.app.Notification.FLAG_ONGOING_EVENT) != 0
            }
        }.getOrDefault(false)
    }

    override fun startAssistant(surface: Surface, width: Int, height: Int, dpi: Int, packageName: String): Int {
        stop()
        val ctx = callerContext() ?: return LaunchCode.NO_DISPLAY
        if (!mayLaunch(ctx, packageName)) return LaunchCode.NO_DISPLAY
        val safeW = width.coerceIn(160, 3840)
        val safeH = height.coerceIn(160, 2160)
        val safeDpi = dpi.coerceIn(120, 640)
        val vd = createDisplay(ctx, surface, safeW, safeH, safeDpi) ?: return LaunchCode.NO_DISPLAY
        display = vd
        val id = vd.display?.displayId ?: -1
        if (id < 0) {
            runCatching { vd.release() }
            display = null
            return LaunchCode.NO_DISPLAY
        }
        displayId = id
        baseWidth = safeW
        baseHeight = safeH
        activePackage = packageName
        droppedLogged = false
        keepDisplayLandscape(id)
        keyboard(id, keyboardInCar)
        ensureDisplayAwake(ctx, id, keepPhoneAwakeToo = !hasOwnDisplayGroup(id))
        if (!launchAssistant(ctx, packageName, id)) {
            Log.w(TAG, "created display $id but could not open $packageName's assistant on it")
            stop()
            return LaunchCode.NOT_STARTED
        }
        nudgeDisplayComposite(ctx, vd)
        return id
    }

    override fun resize(surface: Surface, width: Int, height: Int, dpi: Int) {
        val vd = display ?: return dropped("resize")
        val safeW = width.coerceIn(160, 3840)
        val safeH = height.coerceIn(160, 2160)
        val safeDpi = dpi.coerceIn(120, 640)
        baseWidth = safeW
        baseHeight = safeH
        runCatching { vd.resize(safeW, safeH, safeDpi) }
        runCatching { vd.surface = surface }
        if (displayId > 0) keepDisplayLandscape(displayId)
        callerContext()?.let { nudgeDisplayComposite(it, vd) }
    }

    override fun touch(downTime: Long, eventTime: Long, action: Int, x: Float, y: Float, pointerId: Int) {
        if (!HelperInput.touch(action, x, y)) { Log.w(TAG, "refused touch $action at $x,$y"); return }
        touchMulti(downTime, eventTime, action, intArrayOf(pointerId), floatArrayOf(x), floatArrayOf(y))
    }

    override fun touchMulti(
        downTime: Long,
        eventTime: Long,
        action: Int,
        pointerIds: IntArray,
        xs: FloatArray,
        ys: FloatArray,
    ) {
        val id = displayId.takeIf { display != null && it >= 0 } ?: return dropped("touch")
        val count = minOf(pointerIds.size, minOf(xs.size, ys.size)).coerceAtMost(10)
        if (count <= 0) return

        val (logicalW, logicalH) = resolveLogicalDisplaySize(id)
        val now = SystemClock.uptimeMillis()
        val dt = if (downTime > 0L) downTime else now
        val et = if (eventTime >= dt) eventTime else now
        val masked = action and MotionEvent.ACTION_MASK
        if (masked == MotionEvent.ACTION_DOWN) {
            powerController?.onCarInteraction()
        }
        val actionIndex = (action and MotionEvent.ACTION_POINTER_INDEX_MASK) ushr MotionEvent.ACTION_POINTER_INDEX_SHIFT

        var usedMask = 0
        val props = Array(count) { i ->
            var pid = pointerIds[i].coerceIn(0, 31)
            if ((usedMask and (1 shl pid)) != 0) {
                pid = (0..31).firstOrNull { (usedMask and (1 shl it)) == 0 } ?: i
            }
            usedMask = usedMask or (1 shl pid)
            MotionEvent.PointerProperties().apply {
                this.id = pid
                toolType = MotionEvent.TOOL_TYPE_FINGER
            }
        }
        val coords = Array(count) { i ->
            val (lx, ly) = mapCoordsWithLogical(xs[i], ys[i], baseWidth, baseHeight, logicalW, logicalH)
            val lifted = masked == MotionEvent.ACTION_UP ||
                masked == MotionEvent.ACTION_CANCEL ||
                (masked == MotionEvent.ACTION_POINTER_UP && i == actionIndex)
            MotionEvent.PointerCoords().apply {
                this.x = lx
                this.y = ly
                pressure = if (lifted) 0f else 1f
                size = 1f
            }
        }
        val ev = MotionEvent.obtain(dt, et, action, count, props, coords, 0, 0, 1f, 1f, 0, 0, SOURCE_TOUCHSCREEN, 0)
        if (setDisplayId(ev, id)) inject(ev) else dropped("touch, as it can't be sent to display $id")
        ev.recycle()
    }

    override fun key(eventTime: Long, action: Int, keyCode: Int) {
        val target = displayId.takeIf { display != null && it >= 0 } ?: return dropped("key")
        if (!HelperInput.key(action, keyCode, KeyEvent.getMaxKeyCode())) { Log.w(TAG, "refused key $keyCode ($action)"); return }
        if (action == KeyEvent.ACTION_DOWN) {
            powerController?.onCarInteraction()
        }
        val now = SystemClock.uptimeMillis()
        val et = if (eventTime > 0L) eventTime else now
        val ev = KeyEvent(et, et, action, keyCode, 0, 0, -1, 0, 0, SOURCE_KEYBOARD)
        if (setDisplayId(ev, target)) inject(ev) else dropped("key, as it can't be sent to display $target")
    }

    /** Input that came with no display to take it: dropped, and logged once until the next display. */
    private fun dropped(what: String) {
        if (droppedLogged) return
        droppedLogged = true
        Log.w(TAG, "no display: $what dropped (and any more until the next display)")
    }

    /** Whether [pkg] looks like a package name and is installed: what start and view may open. */
    private fun mayLaunch(ctx: Context, pkg: String): Boolean {
        val ok = HelperInput.packageName(pkg) && runCatching { ctx.packageManager.getPackageInfo(pkg, 0) }.isSuccess
        if (!ok) Log.w(TAG, "refused to open package $pkg: not an installed package")
        return ok
    }

    override fun view(uri: String, packageName: String): Boolean {
        val id = displayId
        if (id < 0 || !launcherMayView(uri)) return false
        val ctx = callerContext() ?: return false
        if (!mayLaunch(ctx, packageName)) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri)).setPackage(packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startOn(ctx, intent, ActivityOptions.makeBasic().setLaunchDisplayId(id).toBundle())
        }.onFailure { Log.w(TAG, "view on display $id failed: ${it.message}") }.getOrDefault(false)
    }

    private fun focusPhone(id: Int) = runCatching {
        val atm = resolveActivityTaskManager() ?: return@runCatching
        val tasks = runCatching { atm.javaClass.getMethod("getAllRootTaskInfos").invoke(atm) as? List<*> }.getOrNull().orEmpty()
        val taskDisplays = tasks.mapNotNull { t -> t?.let(::readTaskDisplayId) }
        // Prefer another live AARE VirtualDisplay (even an empty floating display created milliseconds ago)
        // so tearing down the old full-screen display NEVER steals focus back to Display 0 mid-PiP transition!
        val activeOtherVd = runCatching {
            val dm = callerContext()?.let { resolveDisplayManager(it) }
            dm?.displays?.firstOrNull { d ->
                d.displayId != id && d.displayId > Display.DEFAULT_DISPLAY && d.isValid && d.name.startsWith("AARE-")
            }?.displayId
        }.getOrNull()
        val next = activeOtherVd ?: nextFocus(taskDisplays, id)
        runCatching { atm.javaClass.getMethod("focusTopTask", Int::class.javaPrimitiveType).invoke(atm, next) }.getOrElse {
            val binder = Class.forName("android.os.ServiceManager").getMethod("getService", String::class.java).invoke(null, "window") as IBinder
            val wm = Class.forName("android.view.IWindowManager\$Stub").getMethod("asInterface", IBinder::class.java).invoke(null, binder)
            wm.javaClass.getMethod("moveDisplayToTopIfAllowed", Int::class.javaPrimitiveType).invoke(wm, next)
        }
    }.onFailure { Log.w(TAG, "focus hand-back failed: ${(it.cause ?: it).message}") }

    private fun focusOtherAareDisplayOnly(id: Int) = runCatching {
        val dm = callerContext()?.let { resolveDisplayManager(it) } ?: return@runCatching
        val otherId = dm.displays?.firstOrNull { d ->
            d.displayId != id && d.displayId > Display.DEFAULT_DISPLAY && d.isValid && d.name.startsWith("AARE-")
        }?.displayId ?: return@runCatching
        val atm = resolveActivityTaskManager()
        if (atm != null) {
            runCatching { atm.javaClass.getMethod("focusTopTask", Int::class.javaPrimitiveType).invoke(atm, otherId) }
        }
        runCatching {
            val binder = Class.forName("android.os.ServiceManager").getMethod("getService", String::class.java).invoke(null, "window") as IBinder
            val wm = Class.forName("android.view.IWindowManager\$Stub").getMethod("asInterface", IBinder::class.java).invoke(null, binder)
            wm.javaClass.getMethod("moveDisplayToTopIfAllowed", Int::class.javaPrimitiveType).invoke(wm, otherId)
        }
    }

    private fun findTopTaskIdOnDefaultDisplay(atm: Any, excludePkg: String): Int {
        // 1. Inspect root tasks / stacks first so HOME launcher tasks are included reliably
        val infos = runCatching {
            atm.javaClass.getMethod("getAllRootTaskInfos").invoke(atm) as? List<*>
        }.recoverCatching {
            atm.javaClass.getMethod("getAllStackInfos").invoke(atm) as? List<*>
        }.getOrNull().orEmpty()
        for (info in infos) {
            if (info == null) continue
            if (readTaskDisplayId(info) != Display.DEFAULT_DISPLAY) continue
            if (!readTaskVisible(info)) continue
            val topActivity = readFieldFromHierarchy(info, "topActivity") as? ComponentName
            val topPkg = topActivity?.packageName
            if (excludePkg.isNotBlank() && topPkg == excludePkg) continue
            val tid = (readFieldFromHierarchy(info, "taskId") as? Int)
                ?: (readFieldFromHierarchy(info, "childTaskIds") as? IntArray)?.lastOrNull()
                ?: (readFieldFromHierarchy(info, "taskIds") as? IntArray)?.lastOrNull()
                ?: -1
            if (tid > 0) return tid
        }
        // 2. Fallback: getTasks
        val tasks = runCatching {
            atm.javaClass.getMethod("getTasks", Int::class.javaPrimitiveType).invoke(atm, 20) as? List<*>
        }.getOrNull().orEmpty()
        for (task in tasks) {
            if (task == null) continue
            if (readTaskDisplayId(task) != Display.DEFAULT_DISPLAY) continue
            val topActivity = readFieldFromHierarchy(task, "topActivity") as? ComponentName
            if (excludePkg.isNotBlank() && topActivity?.packageName == excludePkg) continue
            val tid = (readFieldFromHierarchy(task, "taskId") as? Int) ?: -1
            if (tid > 0) return tid
        }
        return -1
    }

    private fun findTopPackageOnDefaultDisplay(atm: Any): String? {
        val infos = runCatching {
            atm.javaClass.getMethod("getAllRootTaskInfos").invoke(atm) as? List<*>
        }.recoverCatching {
            atm.javaClass.getMethod("getAllStackInfos").invoke(atm) as? List<*>
        }.getOrNull().orEmpty()
        for (info in infos) {
            if (info == null) continue
            if (readTaskDisplayId(info) != Display.DEFAULT_DISPLAY) continue
            if (!readTaskVisible(info)) continue
            val topActivity = readFieldFromHierarchy(info, "topActivity") as? ComponentName
            if (topActivity != null) return topActivity.packageName
        }
        return null
    }

    private fun hideMigratedTaskFromPhoneForeground(
        ctx: Context?,
        atm: Any,
        oldPkg: String,
        phoneTopBeforeTaskId: Int,
    ) {
        val noAnimOpts = if (ctx != null) {
            runCatching { ActivityOptions.makeCustomAnimation(ctx, 0, 0) }
                .getOrElse { ActivityOptions.makeBasic() }
        } else {
            ActivityOptions.makeBasic()
        }.apply {
            setLaunchDisplayId(Display.DEFAULT_DISPLAY)
        }.toBundle()

        // 1. Restore the task that was previously on top of Display 0 without user action or animation
        if (phoneTopBeforeTaskId > 0) {
            runCatching {
                val am = ActivityManager::class.java.getMethod("getService").invoke(null)
                val moveMethod = am?.javaClass?.methods?.firstOrNull {
                    it.name == "moveTaskToFront" && it.parameterTypes.size >= 4
                }
                if (moveMethod != null) {
                    val p = moveMethod.parameterTypes
                    when (p.size) {
                        5 -> moveMethod.invoke(am, null, if (inProcess) (ctx?.packageName ?: SHELL_PKG) else SHELL_PKG, phoneTopBeforeTaskId, 2, noAnimOpts)
                        4 -> moveMethod.invoke(am, null, if (inProcess) (ctx?.packageName ?: SHELL_PKG) else SHELL_PKG, phoneTopBeforeTaskId, 2)
                    }
                }
            }
        }

        // 2. If oldPkg is still the visible top package on Display 0, quietly bring Home to front
        val topAfter = findTopPackageOnDefaultDisplay(atm)
        if (topAfter == oldPkg || phoneTopBeforeTaskId <= 0) {
            if (ctx != null) {
                val homeIntent = Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_HOME)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                runCatching { startOn(ctx, homeIntent, noAnimOpts) }
            }
        }
    }

    override fun keyboardInCar(inCar: Boolean) {
        keyboardInCar = inCar
        powerController?.setKeepPhoneLitForIme(!inCar)
        displayId.takeIf { display != null && it >= 0 }?.let { keyboard(it, inCar) }
    }

    override fun stop() = stopInternal(keepPhoneDark = false)

    override fun stopForSwitch(keepPhoneDark: Boolean) = stopInternal(keepPhoneDark = keepPhoneDark)

    override fun restorePhonePanel() {
        setSharedPanelOff(false)
        powerController?.disarm(restorePanelOn = true)
        callerContext()?.let { ctx ->
            ensurePowerController(ctx)?.forceRestorePhysicalPanelNow()
        }
    }

    private fun stopInternal(keepPhoneDark: Boolean) {
        val oldId = displayId
        val oldPkg = activePackage
        val vd = display
        val ctx = callerContext()
        display = null
        displayId = -1
        activePackage = ""
        publishFloatingDisplayHint("none", -1)

        val atm = if (vd != null && oldId > 0) resolveActivityTaskManager() else null
        val phoneTopBefore = if (keepPhoneDark && atm != null) findTopTaskIdOnDefaultDisplay(atm, excludePkg = oldPkg) else -1
        val wasPkgOnThisDisplay = keepPhoneDark && atm != null && oldPkg.isNotBlank() && findRunningTask(atm, oldPkg)?.displayId == oldId

        if (keepPhoneDark) {
            powerController?.prepareForSwitchAndDisarm()
        } else {
            setSharedPanelOff(false)
            powerController?.disarm(restorePanelOn = true)
        }

        screenOffReceiver?.let { receiver ->
            receiverContext?.let { context -> runCatching { context.unregisterReceiver(receiver) } }
        }
        screenOffReceiver = null
        receiverContext = null
        displayWakeLock?.let { lock -> runCatching { if (lock.isHeld) lock.release() } }
        displayWakeLock = null
        phoneBrightWakeLock?.let { lock -> runCatching { if (lock.isHeld) lock.release() } }
        phoneBrightWakeLock = null

        if (vd != null) {
            if (keepPhoneDark) {
                focusOtherAareDisplayOnly(oldId)
            } else {
                focusPhone(oldId)
            }
            runCatching { vd.release() }
            if (wasPkgOnThisDisplay && atm != null) {
                val migrated = findRunningTask(atm, oldPkg)
                if (migrated != null && migrated.displayId == Display.DEFAULT_DISPLAY && !migrated.isPinnedPip) {
                    hideMigratedTaskFromPhoneForeground(ctx, atm, oldPkg, phoneTopBefore)
                }
            }
            if (keepPhoneDark) {
                powerController?.ensureDarkPulseIfSharedOff()
            }
        }
    }

    override fun destroy() {
        val shouldRestore = !isSharedPanelOffSet()
        stopInternal(keepPhoneDark = !shouldRestore)
        powerController?.shutdown(restorePanelOn = shouldRestore)
        powerController = null
        nudgeThread?.quitSafely()
        nudgeThread = null
        nudgeHandler = null
        if (!inProcess) {
            exitProcess(0)
        }
    }

    // ---------------------------------------------------------------- privileged display & task management

    private fun createDisplay(ctx: Context, surface: Surface, w: Int, h: Int, dpi: Int): VirtualDisplay? {
        val dm = resolveDisplayManager(ctx)
        val sdk = Build.VERSION.SDK_INT
        val candidates = intArrayOf(
            if (sdk >= 34) FLAG_BASE or FLAG_TRUSTED or FLAG_OWN_DISPLAY_GROUP or FLAG_ALWAYS_UNLOCKED or FLAG_TOUCH_FEEDBACK_DISABLED or FLAG_OWN_FOCUS else -1,
            if (sdk >= 33) FLAG_BASE or FLAG_TRUSTED or FLAG_OWN_DISPLAY_GROUP or FLAG_ALWAYS_UNLOCKED or FLAG_TOUCH_FEEDBACK_DISABLED else -1,
            if (sdk >= 34) FLAG_BASE or FLAG_TRUSTED or FLAG_ALWAYS_UNLOCKED or FLAG_TOUCH_FEEDBACK_DISABLED or FLAG_OWN_FOCUS else -1,
            if (sdk >= 33) FLAG_BASE or FLAG_TRUSTED or FLAG_ALWAYS_UNLOCKED or FLAG_TOUCH_FEEDBACK_DISABLED else -1,
            if (sdk >= 30) FLAG_BASE or FLAG_TRUSTED or FLAG_ALWAYS_UNLOCKED else -1,
            FLAG_BASE or FLAG_TRUSTED,
            FLAG_PUBLIC or FLAG_PRESENTATION or FLAG_OWN_CONTENT_ONLY or FLAG_TRUSTED,
            FLAG_BASE,
        )
        val vdName = "AARE-App-${SystemClock.uptimeMillis() % 100000}"
        for (flags in candidates) {
            if (flags < 0) continue
            val vd = runCatching {
                dm?.createVirtualDisplay(vdName, w, h, dpi, surface, flags)
                    ?: createVirtualDisplayViaGlobal(ctx, vdName, surface, w, h, dpi, flags)
            }.onFailure {
                Log.w(TAG, "createVirtualDisplay(flags=0x${Integer.toHexString(flags)}) refused: ${(it.cause ?: it).message}")
            }.getOrNull()
            if (vd != null) {
                Log.i(TAG, "Created VirtualDisplay id=${vd.display?.displayId} (${w}x$h@$dpi) flags=0x${Integer.toHexString(flags)}")
                return vd
            }
        }
        return null
    }

    private fun createVirtualDisplayViaGlobal(
        ctx: Context,
        name: String,
        surface: Surface,
        w: Int,
        h: Int,
        dpi: Int,
        flags: Int,
    ): VirtualDisplay? {
        if (Build.VERSION.SDK_INT < 30) return null
        val dmgClass = Class.forName("android.hardware.display.DisplayManagerGlobal")
        val dmg = dmgClass.getMethod("getInstance").invoke(null) ?: return null
        val cfgBuilderClass = Class.forName("android.hardware.display.VirtualDisplayConfig\$Builder")
        val builder = cfgBuilderClass.getDeclaredConstructor(
            String::class.java,
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
        ).newInstance(name, w, h, dpi)
        cfgBuilderClass.getMethod("setFlags", Int::class.javaPrimitiveType).invoke(builder, flags)
        cfgBuilderClass.getMethod("setSurface", Surface::class.java).invoke(builder, surface)
        val cfg = cfgBuilderClass.getMethod("build").invoke(builder)
        for (m in dmgClass.methods) {
            if (m.name != "createVirtualDisplay") continue
            val vd = when (m.parameterTypes.size) {
                5 -> m.invoke(dmg, ctx, null, cfg, null, null)
                6 -> m.invoke(dmg, ctx, null, cfg, null, null, null)
                else -> continue
            } as? VirtualDisplay
            if (vd != null) return vd
        }
        return null
    }

    private fun keepDisplayLandscape(id: Int) {
        if (id <= 0) return
        runCatching {
            val binder = Class.forName("android.os.ServiceManager")
                .getMethod("getService", String::class.java)
                .invoke(null, Context.WINDOW_SERVICE) as? IBinder ?: return
            val wm = Class.forName("android.view.IWindowManager\$Stub")
                .getMethod("asInterface", IBinder::class.java)
                .invoke(null, binder) ?: return
            for (m in wm.javaClass.methods) {
                val p = m.parameterTypes
                runCatching {
                    when (m.name) {
                        "setIgnoreOrientationRequest" ->
                            if (p.size == 2 && p[0] == Int::class.javaPrimitiveType && p[1] == Boolean::class.javaPrimitiveType) {
                                m.invoke(wm, id, true)
                            }
                        "setFixedToUserRotation" ->
                            if (p.size == 2 && p[0] == Int::class.javaPrimitiveType && p[1] == Int::class.javaPrimitiveType) {
                                m.invoke(wm, id, 2)
                            }
                        "freezeDisplayRotation" ->
                            if (p.size == 2 && p[0] == Int::class.javaPrimitiveType && p[1] == Int::class.javaPrimitiveType) {
                                m.invoke(wm, id, Surface.ROTATION_0)
                            } else if (p.size == 3 && p[0] == Int::class.javaPrimitiveType && p[1] == Int::class.javaPrimitiveType && p[2] == String::class.java) {
                                m.invoke(wm, id, Surface.ROTATION_0, "AARE")
                            }
                        "setWindowingMode" ->
                            if (p.size == 2 && p[0] == Int::class.javaPrimitiveType && p[1] == Int::class.javaPrimitiveType) {
                                m.invoke(wm, id, 1) // WINDOWING_MODE_FULLSCREEN
                            }
                    }
                }
            }
        }
    }

    private fun hasOwnDisplayGroup(id: Int): Boolean {
        if (Build.VERSION.SDK_INT < 31 || id <= 0) return false
        return runCatching {
            val g = Class.forName("android.hardware.display.DisplayManagerGlobal").getMethod("getInstance").invoke(null)
            val info = g.javaClass.getMethod("getDisplayInfo", Int::class.javaPrimitiveType)
            val car = info.invoke(g, id) ?: return false
            val phone = info.invoke(g, Display.DEFAULT_DISPLAY) ?: return false
            val f = car.javaClass.getField("displayGroupId")
            f.getInt(car) != f.getInt(phone)
        }.getOrDefault(false)
    }

    @SuppressLint("BlockedPrivateApi")
    @Suppress("DEPRECATION")
    private fun ensureDisplayAwake(ctx: Context, id: Int, keepPhoneAwakeToo: Boolean) {
        val controller = ensurePowerController(ctx)
        if (controller != null) {
            controller.arm(displayId = id, keepAwake = keepPhoneAwakeToo, keepPhoneLitForIme = !keyboardInCar)
            return
        }
        // Minimal fallback if HandlerThread could not be created
        runCatching {
            val dmBinder = Class.forName("android.os.ServiceManager").getMethod("getService", String::class.java).invoke(null, Context.DISPLAY_SERVICE) as? IBinder
            if (dmBinder != null) {
                val idm = Class.forName("android.hardware.display.IDisplayManager\$Stub").getMethod("asInterface", IBinder::class.java).invoke(null, dmBinder)
                val req = idm?.javaClass?.methods?.firstOrNull { it.name == "requestDisplayPower" && it.parameterTypes.size == 2 }
                if (req != null) {
                    val arg: Any = if (req.parameterTypes[1] == Boolean::class.javaPrimitiveType) true else Display.STATE_ON
                    req.invoke(idm, id, arg)
                }
            }
        }
    }

    @Synchronized
    private fun ensurePowerController(ctx: Context): LaunchPanelPowerController? {
        powerController?.let { return it }
        val created = runCatching { LaunchPanelPowerController(ctx) }.getOrNull()
        powerController = created
        return created
    }

    /**
     * Keeps VirtualDisplay apps alive at 60 FPS when the physical phone screen turns off,
     * especially on Android 10–12 where VirtualDisplay shares Display Group 0 with the phone
     * and lacks FLAG_ALWAYS_UNLOCKED / FLAG_OWN_DISPLAY_GROUP.
     */
    @Suppress("DEPRECATION")
    private inner class LaunchPanelPowerController(private val hostCtx: Context) {
        private val watchIntervalMs = 400L
        private val autoBlankDelayMs = 10_000L
        private val manualWakeGraceMs = 30_000L
        private val wakeSettleMs = 2_500L
        private val fightBlanks = 3
        private val fightWindowMs = 10_000L
        private val powerModeOff = 0
        private val powerModeNormal = 2

        private val powerThread = HandlerThread("aare-panel-power").apply { start() }
        private val handler = Handler(powerThread.looper)
        private val dm: DisplayManager? = resolveDisplayManager(hostCtx)
        private val pm: PowerManager? = runCatching {
            if (!inProcess && Process.myUid() == Process.SHELL_UID) {
                hostCtx.createPackageContext(SHELL_PKG, 0).getSystemService(PowerManager::class.java)
            } else null
        }.getOrNull() ?: hostCtx.getSystemService(PowerManager::class.java)

        private val tagPrefix = if (!inProcess && Process.myUid() == Process.SHELL_UID) SHELL_PKG else "aare"
        private val brightWakeLock: PowerManager.WakeLock? = runCatching {
            pm?.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK,
                "$tagPrefix:panel_bright",
            )?.apply { setReferenceCounted(false) }
        }.getOrNull()
        private val dimWakeLock: PowerManager.WakeLock? = runCatching {
            pm?.newWakeLock(
                PowerManager.SCREEN_DIM_WAKE_LOCK,
                "$tagPrefix:panel_dim",
            )?.apply { setReferenceCounted(false) }
        }.getOrNull()
        private var heldWakeLock: PowerManager.WakeLock? = null
        private var perDisplayWakeLock: PowerManager.WakeLock? = null

        @Volatile private var active = false
        @Volatile private var keepAwake = false
        @Volatile private var targetDisplayId = -1
        @Volatile private var keepPhoneLitForIme = false
        @Volatile private var panelOffMode = false
        @Volatile private var surfaceControlBlanked = false
        @Volatile private var panelFightsOff = false

        private val blankTimestamps = LongArray(fightBlanks)
        private var blankCount = 0
        private var settleUntilMs = 0L

        private var reflectionChecked = false
        private var idmInstance: Any? = null
        private var requestDisplayPowerMethod: Method? = null
        private var setDisplayPowerModeMethod: Method? = null
        private var physicalDisplayTokenCached: IBinder? = null
        private var iwmInstance: Any? = null
        private var dismissKeyguardMethod: Method? = null
        private var screenOffRegistered = false
        private var displayListenerRegistered = false

        private val displayListener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) {}
            override fun onDisplayRemoved(displayId: Int) {}
            override fun onDisplayChanged(displayId: Int) {
                if (displayId == Display.DEFAULT_DISPLAY && active && keepAwake && panelOffMode && !keepPhoneLitForIme && !panelFightsOff) {
                    enforceBlankPulse()
                }
            }
        }

        private val screenOffRx = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_SCREEN_OFF && active && keepAwake) {
                    handler.post { enforceDesiredState() }
                }
            }
        }

        private val watchRunnable = object : Runnable {
            override fun run() {
                if (!active || !keepAwake) return
                enforceDesiredState()
                if (active && keepAwake) {
                    handler.postDelayed(this, watchIntervalMs)
                }
            }
        }

        private val autoBlankRunnable = Runnable {
            if (active && keepAwake && !keepPhoneLitForIme && !panelOffMode && !panelFightsOff) {
                panelOffMode = true
                setSharedPanelOff(true)
                settleUntilMs = SystemClock.uptimeMillis() + wakeSettleMs
                acquireTargetWakeLock()
                setPhysicalPanelPower(off = true)
                ensureVirtualDisplayAwakeInternal()
            }
        }

        private fun enforceBlankPulse() {
            if (!panelOffMode || keepPhoneLitForIme || panelFightsOff) return
            setPhysicalPanelPower(off = true)
            handler.postDelayed({
                if (active && keepAwake && panelOffMode && !keepPhoneLitForIme && !panelFightsOff) {
                    setPhysicalPanelPower(off = true)
                }
            }, 120L)
            handler.postDelayed({
                if (active && keepAwake && panelOffMode && !keepPhoneLitForIme && !panelFightsOff) {
                    setPhysicalPanelPower(off = true)
                }
            }, 320L)
        }

        fun reassertBlankAfterLaunch() {
            handler.post {
                if (panelOffMode || isSharedPanelOffSet()) {
                    panelOffMode = true
                    setSharedPanelOff(true)
                    enforceBlankPulse()
                }
            }
        }

        fun ensureDarkPulseIfSharedOff() {
            if (isSharedPanelOffSet()) {
                handler.post { setPhysicalPanelPower(off = true) }
            }
        }

        fun forceRestorePhysicalPanelNow() {
            setSharedPanelOff(false)
            setPhysicalPanelPower(off = false)
        }

        fun arm(displayId: Int, keepAwake: Boolean, keepPhoneLitForIme: Boolean) {
            handler.post {
                this.targetDisplayId = displayId
                this.active = displayId > 0
                this.keepAwake = keepAwake
                this.keepPhoneLitForIme = keepPhoneLitForIme

                if (!active) {
                    disarmInternal(restorePanelOn = !isSharedPanelOffSet())
                    return@post
                }

                val inheritDark = !keepPhoneLitForIme && !panelFightsOff && (
                    panelOffMode ||
                        isSharedPanelOffSet() ||
                        pm?.isInteractive == false ||
                        dm?.getDisplay(Display.DEFAULT_DISPLAY)?.state == Display.STATE_OFF
                    )
                if (inheritDark) {
                    panelOffMode = true
                    setSharedPanelOff(true)
                    settleUntilMs = SystemClock.uptimeMillis() + wakeSettleMs
                    setPhysicalPanelPower(off = true)
                }

                ensureVirtualDisplayAwakeInternal()
                if (!keepAwake) return@post

                registerScreenOffReceiverIfNeeded()
                registerDisplayListenerIfNeeded()
                if (keepPhoneLitForIme && panelOffMode) {
                    panelOffMode = false
                    surfaceControlBlanked = false
                    setSharedPanelOff(false)
                    setPhysicalPanelPower(off = false)
                }
                enforceDesiredState()
                handler.removeCallbacks(watchRunnable)
                handler.postDelayed(watchRunnable, watchIntervalMs)
                if (!keepPhoneLitForIme && !panelOffMode && !panelFightsOff) {
                    handler.removeCallbacks(autoBlankRunnable)
                    handler.postDelayed(autoBlankRunnable, autoBlankDelayMs)
                }
            }
        }

        fun setKeepPhoneLitForIme(lit: Boolean) {
            handler.post {
                keepPhoneLitForIme = lit
                if (!active || !keepAwake) return@post
                if (lit && panelOffMode) {
                    panelOffMode = false
                    surfaceControlBlanked = false
                    setSharedPanelOff(false)
                    handler.removeCallbacks(autoBlankRunnable)
                    acquireTargetWakeLock()
                    setPhysicalPanelPower(off = false)
                } else if (!lit && !panelOffMode && !panelFightsOff) {
                    handler.removeCallbacks(autoBlankRunnable)
                    handler.postDelayed(autoBlankRunnable, autoBlankDelayMs)
                }
            }
        }

        fun onCarInteraction() {
            if (!active || !keepAwake) return
            handler.post {
                if (pm?.isInteractive == false) {
                    if (!keepPhoneLitForIme && !panelFightsOff) {
                        panelOffMode = true
                        setSharedPanelOff(true)
                        settleUntilMs = SystemClock.uptimeMillis() + wakeSettleMs
                        setPhysicalPanelPower(off = true)
                    }
                    acquireTargetWakeLock()
                    wakeUpSystemInternal()
                    if (panelOffMode) enforceBlankPulse()
                    dismissKeyguardInternal()
                    refocusActiveAppOnDisplay()
                }
                ensureVirtualDisplayAwakeInternal()
            }
        }

        fun prepareForSwitchAndDisarm() {
            val shouldStayDark = panelOffMode ||
                isSharedPanelOffSet() ||
                pm?.isInteractive == false ||
                dm?.getDisplay(Display.DEFAULT_DISPLAY)?.state == Display.STATE_OFF
            if (shouldStayDark) {
                setSharedPanelOff(true)
                setPhysicalPanelPower(off = true)
            }
            handler.post { disarmInternal(restorePanelOn = false) }
        }

        fun disarm(restorePanelOn: Boolean = true) {
            handler.post { disarmInternal(restorePanelOn = restorePanelOn) }
        }

        fun shutdown(restorePanelOn: Boolean = true) {
            val latch = CountDownLatch(1)
            handler.post {
                try {
                    disarmInternal(restorePanelOn = restorePanelOn)
                } finally {
                    latch.countDown()
                }
            }
            runCatching { latch.await(600L, TimeUnit.MILLISECONDS) }
            runCatching { powerThread.quitSafely() }
        }

        private fun disarmInternal(restorePanelOn: Boolean) {
            active = false
            keepAwake = false
            targetDisplayId = -1
            handler.removeCallbacks(watchRunnable)
            handler.removeCallbacks(autoBlankRunnable)
            unregisterScreenOffReceiver()
            unregisterDisplayListener()
            if (restorePanelOn) {
                panelOffMode = false
                surfaceControlBlanked = false
                panelFightsOff = false
                blankCount = 0
                setSharedPanelOff(false)
                setPhysicalPanelPower(off = false)
            }
            releaseHeldWakeLock()
            runCatching {
                if (perDisplayWakeLock?.isHeld == true) perDisplayWakeLock?.release()
            }
            perDisplayWakeLock = null
        }

        private fun registerDisplayListenerIfNeeded() {
            if (displayListenerRegistered) return
            runCatching {
                dm?.registerDisplayListener(displayListener, handler)
                displayListenerRegistered = true
            }
        }

        private fun unregisterDisplayListener() {
            if (!displayListenerRegistered) return
            runCatching { dm?.unregisterDisplayListener(displayListener) }
            displayListenerRegistered = false
        }

        private fun registerScreenOffReceiverIfNeeded() {
            if (screenOffRegistered) return
            runCatching {
                val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
                if (Build.VERSION.SDK_INT >= 33) {
                    hostCtx.registerReceiver(screenOffRx, filter, Context.RECEIVER_EXPORTED)
                } else {
                    @Suppress("UnspecifiedRegisterReceiverFlag")
                    hostCtx.registerReceiver(screenOffRx, filter)
                }
                screenOffRegistered = true
            }
        }

        private fun unregisterScreenOffReceiver() {
            if (!screenOffRegistered) return
            runCatching { hostCtx.unregisterReceiver(screenOffRx) }
            screenOffRegistered = false
        }

        private fun enforceDesiredState() {
            if (!active || !keepAwake) return
            val interactive = pm?.isInteractive ?: true
            val now = SystemClock.uptimeMillis()

            if (!interactive) {
                if (panelOffMode && now > settleUntilMs) {
                    // Panel was ALREADY blanked and user pressed Power button -> wake phone screen ON!
                    panelOffMode = false
                    surfaceControlBlanked = false
                    setSharedPanelOff(false)
                    acquireTargetWakeLock()
                    setPhysicalPanelPower(off = false)
                    wakeUpSystemInternal()
                    ensureVirtualDisplayAwakeInternal()
                    if (!keepPhoneLitForIme && !panelFightsOff) {
                        handler.removeCallbacks(autoBlankRunnable)
                        handler.postDelayed(autoBlankRunnable, manualWakeGraceMs)
                    }
                    return
                }

                // Phone screen was ON and user pressed Power button (or system timed out) ->
                // blank physical panel and keep VirtualDisplay awake!
                handler.removeCallbacks(autoBlankRunnable)
                if (!keepPhoneLitForIme && !panelFightsOff) {
                    panelOffMode = true
                    setSharedPanelOff(true)
                    settleUntilMs = now + wakeSettleMs
                    setPhysicalPanelPower(off = true)
                }
                releaseHeldWakeLock()
                acquireTargetWakeLock()
                wakeUpSystemInternal()
                if (panelOffMode) enforceBlankPulse()
                dismissKeyguardInternal()
                ensureVirtualDisplayAwakeInternal()
                refocusActiveAppOnDisplay()

                handler.postDelayed({
                    if (active && keepAwake) {
                        if (panelOffMode) setPhysicalPanelPower(off = true)
                        if (pm?.isInteractive == false) {
                            acquireTargetWakeLock()
                            wakeUpSystemInternal()
                        }
                        if (panelOffMode) setPhysicalPanelPower(off = true)
                        dismissKeyguardInternal()
                        ensureVirtualDisplayAwakeInternal()
                        refocusActiveAppOnDisplay()
                    }
                }, 130L)
                return
            }

            acquireTargetWakeLock()
            ensureVirtualDisplayAwakeInternal()

            if (panelOffMode && !keepPhoneLitForIme && !panelFightsOff && !surfaceControlBlanked) {
                val d = dm?.getDisplay(Display.DEFAULT_DISPLAY)
                if (d != null && d.state != Display.STATE_OFF) {
                    if (now >= settleUntilMs) {
                        blankTimestamps[blankCount % fightBlanks] = now
                        blankCount++
                        if (blankCount >= fightBlanks &&
                            now - blankTimestamps[blankCount % fightBlanks] < fightWindowMs
                        ) {
                            panelFightsOff = true
                            panelOffMode = false
                            setSharedPanelOff(false)
                            acquireTargetWakeLock()
                            setPhysicalPanelPower(off = false)
                            return
                        }
                    }
                    if (!setPhysicalPanelPower(off = true)) {
                        panelFightsOff = true
                        panelOffMode = false
                        setSharedPanelOff(false)
                    }
                }
            }
        }

        private fun acquireTargetWakeLock() {
            val target = if (panelOffMode && !panelFightsOff && !keepPhoneLitForIme) {
                brightWakeLock ?: dimWakeLock
            } else {
                dimWakeLock ?: brightWakeLock
            } ?: return
            if (heldWakeLock === target && target.isHeld) return
            runCatching { target.acquire() }
            if (heldWakeLock != null && heldWakeLock !== target) {
                runCatching { heldWakeLock?.release() }
            }
            heldWakeLock = target
        }

        private fun releaseHeldWakeLock() {
            runCatching {
                if (heldWakeLock?.isHeld == true) heldWakeLock?.release()
            }
            heldWakeLock = null
        }

        private fun ensureReflection() {
            if (reflectionChecked) return
            reflectionChecked = true
            exemptHiddenApis()

            runCatching {
                val global = Class.forName("android.hardware.display.DisplayManagerGlobal")
                    .getMethod("getInstance")
                    .invoke(null)
                val dmField = global.javaClass.getDeclaredField("mDm").apply { isAccessible = true }
                val idm = dmField.get(global)
                idmInstance = idm
                requestDisplayPowerMethod = idm?.javaClass?.methods?.firstOrNull {
                    it.name == "requestDisplayPower" && it.parameterTypes.size == 2
                }?.apply { isAccessible = true }
            }

            runCatching {
                val sc = Class.forName("android.view.SurfaceControl")
                setDisplayPowerModeMethod = sc.getDeclaredMethod(
                    "setDisplayPowerMode",
                    IBinder::class.java,
                    Int::class.javaPrimitiveType,
                ).apply { isAccessible = true }
                physicalDisplayTokenCached = resolvePhysicalDisplayToken(sc)
            }

            runCatching {
                val binder = Class.forName("android.os.ServiceManager")
                    .getMethod("getService", String::class.java)
                    .invoke(null, Context.WINDOW_SERVICE) as? IBinder
                if (binder != null) {
                    val wm = Class.forName("android.view.IWindowManager\$Stub")
                        .getMethod("asInterface", IBinder::class.java)
                        .invoke(null, binder)
                    iwmInstance = wm
                    dismissKeyguardMethod = wm?.javaClass?.methods?.firstOrNull {
                        it.name == "dismissKeyguard"
                    }?.apply { isAccessible = true }
                }
            }
        }

        private fun resolvePhysicalDisplayToken(scClass: Class<*>): IBinder? {
            // Android 10–13: SurfaceControl.getInternalDisplayToken() / getPhysicalDisplayToken(id)
            runCatching {
                val m = scClass.getDeclaredMethod("getInternalDisplayToken").apply { isAccessible = true }
                (m.invoke(null) as? IBinder)?.let { return it }
            }
            runCatching {
                val getIds = scClass.getDeclaredMethod("getPhysicalDisplayIds").apply { isAccessible = true }
                val ids = getIds.invoke(null) as? LongArray
                val firstId = ids?.firstOrNull() ?: 0L
                val getTok = scClass.getDeclaredMethod("getPhysicalDisplayToken", Long::class.javaPrimitiveType).apply {
                    isAccessible = true
                }
                (getTok.invoke(null, firstId) as? IBinder)?.let { return it }
            }
            // Android 14+: DisplayControl fallback
            return runCatching {
                runCatching { System.loadLibrary("android_servers") }
                val dcClass = runCatching {
                    Class.forName("com.android.server.display.DisplayControl")
                }.getOrElse {
                    val cl = dalvik.system.PathClassLoader("/system/framework/services.jar", ClassLoader.getSystemClassLoader())
                    cl.loadClass("com.android.server.display.DisplayControl")
                }
                val getIds = dcClass.getDeclaredMethod("getPhysicalDisplayIds").apply { isAccessible = true }
                val ids = getIds.invoke(null) as? LongArray
                val firstId = ids?.firstOrNull() ?: return@runCatching null
                val getTok = dcClass.getDeclaredMethod("getPhysicalDisplayToken", Long::class.javaPrimitiveType).apply {
                    isAccessible = true
                }
                getTok.invoke(null, firstId) as? IBinder
            }.getOrNull()
        }

        private fun setPhysicalPanelPower(off: Boolean): Boolean {
            ensureReflection()
            val setMode = setDisplayPowerModeMethod
            val token = physicalDisplayTokenCached
            if (setMode != null && token != null) {
                val scOk = runCatching {
                    setMode.invoke(null, token, if (off) powerModeOff else powerModeNormal)
                    true
                }.getOrDefault(false)
                if (scOk) {
                    surfaceControlBlanked = off
                    return true
                }
            }
            surfaceControlBlanked = false

            val idm = idmInstance
            val req = requestDisplayPowerMethod
            if (idm != null && req != null) {
                return runCatching {
                    val pType = req.parameterTypes[1]
                    val arg: Any = if (pType == Boolean::class.javaPrimitiveType) {
                        !off
                    } else {
                        if (off) Display.STATE_OFF else Display.STATE_UNKNOWN
                    }
                    req.invoke(idm, Display.DEFAULT_DISPLAY, arg)
                    true
                }.getOrDefault(false)
            }
            return false
        }

        private fun ensureVirtualDisplayAwakeInternal() {
            val dispId = targetDisplayId
            if (dispId <= Display.DEFAULT_DISPLAY) return
            ensureReflection()
            val idm = idmInstance
            val req = requestDisplayPowerMethod
            if (idm != null && req != null) {
                runCatching {
                    val pType = req.parameterTypes[1]
                    val arg: Any = if (pType == Boolean::class.javaPrimitiveType) true else Display.STATE_ON
                    req.invoke(idm, dispId, arg)
                }
            }
            if (perDisplayWakeLock == null && pm != null) {
                perDisplayWakeLock = runCatching {
                    val m = PowerManager::class.java.getMethod(
                        "newWakeLock",
                        Int::class.javaPrimitiveType,
                        String::class.java,
                        Int::class.javaPrimitiveType,
                    )
                    (m.invoke(
                        pm,
                        PowerManager.SCREEN_DIM_WAKE_LOCK,
                        "$tagPrefix:aare_vd_$dispId",
                        dispId,
                    ) as? PowerManager.WakeLock)?.apply { setReferenceCounted(false) }
                }.getOrNull()
            }
            runCatching {
                if (perDisplayWakeLock?.isHeld == false) perDisplayWakeLock?.acquire()
            }
        }

        private fun refocusActiveAppOnDisplay() {
            val dispId = targetDisplayId
            if (dispId <= 0) return
            val atm = resolveActivityTaskManager()
            val pkg = activePackage
            if (atm != null && pkg.isNotBlank()) {
                val matched = findRunningTask(atm, pkg)
                if (matched != null && matched.taskId > 0) {
                    if (matched.displayId != dispId) {
                        moveTaskToDisplay(atm, matched.taskId, dispId)
                    } else {
                        runCatching {
                            atm.javaClass.getMethod("setFocusedRootTask", Int::class.javaPrimitiveType)
                                .invoke(atm, matched.taskId)
                        }.onFailure {
                            runCatching {
                                atm.javaClass.getMethod("setFocusedStack", Int::class.javaPrimitiveType)
                                    .invoke(atm, matched.taskId)
                            }
                        }
                    }
                }
            }
            focusDisplayToTop(atm, dispId)
            display?.let { vd -> nudgeDisplayComposite(hostCtx, vd) }
        }

        private fun dismissKeyguardInternal() {
            ensureReflection()
            val wm = iwmInstance ?: return
            val m = dismissKeyguardMethod ?: return
            runCatching {
                when (m.parameterTypes.size) {
                    0 -> m.invoke(wm)
                    1 -> m.invoke(wm, null)
                    2 -> m.invoke(wm, null, null)
                }
            }
        }

        private fun wakeUpSystemInternal() {
            val powerMgr = pm
            val woke = if (powerMgr != null) {
                runCatching {
                    try {
                        powerMgr.javaClass.getMethod(
                            "wakeUp",
                            Long::class.javaPrimitiveType,
                            Int::class.javaPrimitiveType,
                            String::class.java,
                        ).invoke(powerMgr, SystemClock.uptimeMillis(), 0, "$tagPrefix:aare")
                    } catch (_: NoSuchMethodException) {
                        powerMgr.javaClass.getMethod("wakeUp", Long::class.javaPrimitiveType)
                            .invoke(powerMgr, SystemClock.uptimeMillis())
                    }
                    true
                }.getOrDefault(false)
            } else {
                false
            }
            if (!woke) {
                runCatching {
                    val now = SystemClock.uptimeMillis()
                    val down = KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_WAKEUP, 0, 0, -1, 0, 0, SOURCE_KEYBOARD)
                    val up = KeyEvent(now, now + 10L, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_WAKEUP, 0, 0, -1, 0, 0, SOURCE_KEYBOARD)
                    setDisplayId(down, Display.DEFAULT_DISPLAY)
                    setDisplayId(up, Display.DEFAULT_DISPLAY)
                    inject(down)
                    inject(up)
                }
            }
        }
    }

    private fun nudgeDisplayComposite(ctx: Context, vd: VirtualDisplay) {
        val d = vd.display ?: return
        if (!d.isValid) return
        val ht = nudgeThread ?: HandlerThread("aare-vd-nudge").also {
            it.start()
            nudgeThread = it
            nudgeHandler = Handler(it.looper)
        }
        val h = nudgeHandler ?: Handler(ht.looper).also { nudgeHandler = it }
        h.post {
            runCatching {
                if (!d.isValid) return@post
                val dispCtx = ctx.createDisplayContext(d)
                val wm = dispCtx.getSystemService(WindowManager::class.java) ?: return@post
                val pulse = View(dispCtx).apply { setBackgroundColor(0x01000000) }
                val lp = WindowManager.LayoutParams(
                    1,
                    1,
                    WindowManager.LayoutParams.TYPE_PRIVATE_PRESENTATION,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT,
                )
                wm.addView(pulse, lp)
                h.postDelayed({ runCatching { wm.removeViewImmediate(pulse) } }, 48L)
            }
        }
    }

    private fun whitelistPackageForBackground(packageName: String) {
        val clean = packageName.trim()
        if (clean.isEmpty() || !clean.all { it.isLetterOrDigit() || it == '.' || it == '_' }) return
        if (!whitelistedPkgs.add(clean)) return
        Thread {
            runCatching {
                val script = "cmd deviceidle whitelist +'$clean' >/dev/null 2>&1; " +
                    "cmd deviceidle tempwhitelist -d 3600000 '$clean' >/dev/null 2>&1; " +
                    "appops set '$clean' RUN_IN_BACKGROUND allow >/dev/null 2>&1; " +
                    "appops set '$clean' RUN_ANY_IN_BACKGROUND allow >/dev/null 2>&1; " +
                    "appops set '$clean' SYSTEM_ALERT_WINDOW allow >/dev/null 2>&1; " +
                    "appops set '$clean' PICTURE_IN_PICTURE allow >/dev/null 2>&1; " +
                    "am set-standby-bucket '$clean' active >/dev/null 2>&1"
                ProcessBuilder("sh", "-c", script).redirectErrorStream(true).start().waitFor(4, TimeUnit.SECONDS)
            }
        }.apply { isDaemon = true }.start()
    }

    override fun setLocationEnabled(on: Boolean): Boolean = runCatching {
        val cmd = ProcessBuilder("cmd", "location", "set-location-enabled", on.toString()).redirectErrorStream(true).start()
        if (!cmd.waitFor(LOCATION_TIMEOUT_S, TimeUnit.SECONDS)) { cmd.destroy(); return@runCatching false }
        cmd.exitValue() == 0
    }.getOrDefault(false)

    override fun stopAudioPackages(packages: Array<out String>?) {
        val cleanPkgs = packages.orEmpty()
            .map { it.trim() }
            .filter { pkg ->
                pkg.isNotEmpty() &&
                    pkg.all { it.isLetterOrDigit() || it == '.' || it == '_' } &&
                    pkg != "android" &&
                    pkg != SHELL_PKG &&
                    pkg != "com.android.systemui" &&
                    pkg != "com.android.bluetooth" &&
                    pkg != "com.android.phone" &&
                    pkg != "com.android.server.telecom" &&
                    pkg != "com.google.android.gms" &&
                    pkg != "moe.shizuku.privileged.api"
            }
            .distinct()

        // 1. Dispatch system-wide media_session pause & stop first (shell holds MEDIA_CONTENT_CONTROL)
        if (!inProcess) {
            runCatching {
                ProcessBuilder("cmd", "media_session", "dispatch", "pause")
                    .redirectErrorStream(true).start().waitFor(2, TimeUnit.SECONDS)
                ProcessBuilder("cmd", "media_session", "dispatch", "stop")
                    .redirectErrorStream(true).start().waitFor(2, TimeUnit.SECONDS)
            }
        }

        // 2. Force-stop candidate packages that are still actively playing audio
        if (cleanPkgs.isEmpty()) return
        val activeAudioPkgs = resolvePackagesCurrentlyPlayingAudio()
        val targets = if (activeAudioPkgs != null) {
            // AudioManager reported active players with client UIDs/packages -> stop only those still playing!
            cleanPkgs.filter { it in activeAudioPkgs }
        } else {
            cleanPkgs
        }
        if (targets.isEmpty()) return

        val am = runCatching { ActivityManager::class.java.getMethod("getService").invoke(null) }.getOrNull()
        val forceStopMethod = runCatching {
            am?.javaClass?.getMethod("forceStopPackage", String::class.java, Int::class.javaPrimitiveType)
        }.getOrNull()

        for (pkg in targets) {
            val stoppedViaBinder = if (am != null && forceStopMethod != null) {
                runCatching {
                    forceStopMethod.invoke(am, pkg, 0)
                    true
                }.getOrDefault(false)
            } else {
                false
            }
            if (!stoppedViaBinder && !inProcess) {
                runCatching {
                    ProcessBuilder("am", "force-stop", "--user", "0", pkg)
                        .redirectErrorStream(true).start().waitFor(3, TimeUnit.SECONDS)
                }
            }
        }
    }

    override fun enterFloatingBubbleMode(
        surface: Surface,
        width: Int,
        height: Int,
        dpi: Int,
        packageName: String,
        backdropPackage: String,
    ): Int {
        val pkg = packageName.trim()
        if (pkg.isEmpty()) return -1
        val ctx = callerContext() ?: return -1
        val safeW = width.coerceIn(160, 3840)
        val safeH = height.coerceIn(160, 2160)
        val safeDpi = dpi.coerceIn(120, 640)

        whitelistPackageForBackground(pkg)

        // Reuse existing VirtualDisplay if still valid, or create a transparent floating display
        var vd = display
        var id = displayId
        if (vd == null || id <= 0 || vd.display?.isValid != true) {
            stop()
            vd = createFloatingOverlayDisplay(ctx, surface, safeW, safeH, safeDpi) ?: createDisplay(ctx, surface, safeW, safeH, safeDpi) ?: return -1
            display = vd
            id = vd.display?.displayId ?: -1
            if (id < 0) {
                runCatching { vd.release() }
                display = null
                return -1
            }
            displayId = id
        } else {
            runCatching { vd.resize(safeW, safeH, safeDpi) }
            runCatching { vd.surface = surface }
        }
        displayId = id
        baseWidth = safeW
        baseHeight = safeH
        activePackage = pkg
        keepDisplayLandscape(id)
        ensureDisplayAwake(ctx, id, keepPhoneAwakeToo = !hasOwnDisplayGroup(id))

        // Expose active floating display id via Settings.Global property or system property if permitted so LSPosed hook can read it
        publishFloatingDisplayHint(pkg, id)

        // Ensure [pkg]'s task is on [id], focused, and ready to enter PiP / floating mode deterministically:
        val atm = resolveActivityTaskManager()
        val supportsPip = hasPipActivitySupport(ctx, pkg)
        var existing = if (atm != null) findRunningTask(atm, pkg) else null
        if (existing != null && existing.isPinnedPip && existing.displayId == id) {
            nudgeDisplayComposite(ctx, vd)
            return id
        }
        if (existing == null) {
            launchOrMovePackageToDisplay(ctx, pkg, id)
        } else if (existing.displayId != id && atm != null) {
            moveTaskToDisplay(atm, existing.taskId, id)
            if (existing.isPinnedPip) {
                nudgeDisplayComposite(ctx, vd)
                return id
            }
        } else if (atm != null) {
            runCatching { atm.javaClass.getMethod("setFocusedRootTask", Int::class.javaPrimitiveType).invoke(atm, existing.taskId) }
        }
        focusDisplayToTop(atm, id)

        // Poll lightly (20ms steps, max 240ms) until [pkg]'s task is visibly resumed on [id] so Android 14-16
        // `canEnterPictureInPictureState("moveTasksToBack")` succeeds 100% of the time on the first try!
        if (atm != null) {
            val deadline = SystemClock.uptimeMillis() + 240L
            while (SystemClock.uptimeMillis() < deadline) {
                existing = findRunningTask(atm, pkg)
                if (existing != null && existing.displayId == id && existing.isVisible) {
                    runCatching { atm.javaClass.getMethod("setFocusedRootTask", Int::class.javaPrimitiveType).invoke(atm, existing.taskId) }
                    focusDisplayToTop(atm, id)
                    break
                }
                runCatching { Thread.sleep(20L) }
            }
            // Give the relocated Activity 1-2 choreographer frames (~28ms) to finish `relayoutWindow` + `reportResumed`
            runCatching { Thread.sleep(28L) }
        }

        // 1. Trigger `ACTION_MAIN` + `CATEGORY_HOME` transition on [id] so Android WindowManager
        //    activates `autoEnterPipEnabled` / `onUserLeaveHint()` -> `mode=pinned` Picture-in-Picture!
        dispatchHomeOnDisplay(ctx, id)

        if (supportsPip) {
            // Wait up to 160ms in 18ms steps for `WINDOWING_MODE_PINNED` (completes in < 35ms when autoEnterPipEnabled=true)
            var pinned = waitForPinnedPip(pkg, timeoutMs = 160L)
            if (pinned == null && atm != null) {
                val cur = findRunningTask(atm, pkg)
                if (cur != null && cur.taskId > 0) {
                    if (cur.displayId != id) moveTaskToDisplay(atm, cur.taskId, id)
                    runCatching { atm.javaClass.getMethod("setFocusedRootTask", Int::class.javaPrimitiveType).invoke(atm, cur.taskId) }
                    focusDisplayToTop(atm, id)
                    runCatching { Thread.sleep(30L) }
                    dispatchHomeOnDisplay(ctx, id)
                    pinned = waitForPinnedPip(pkg, timeoutMs = 120L)
                    // Fallback for apps with `supportsPictureInPicture=true` but `autoEnterPipEnabled=false`
                    // (e.g. apps that normally enter PiP in `onUserLeaveHint()` or can be pinned directly via ATM):
                    if (pinned == null) {
                        val afterRetry = findRunningTask(atm, pkg)
                        if (afterRetry != null && afterRetry.taskId > 0) {
                            forceEnterPinnedPipIfPossible(atm, afterRetry.taskId, id, safeW, safeH)
                            pinned = waitForPinnedPip(pkg, timeoutMs = 120L)
                        }
                    }
                }
            }
            if (pinned != null) {
                nudgeDisplayComposite(ctx, vd)
                return id
            }
        } else {
            runCatching { Thread.sleep(40L) }
        }

        // 2. Only if [pkg] did NOT enter Picture-in-Picture AND uses `SYSTEM_ALERT_WINDOW` floating overlays
        //    (e.g. GSpeed / Radarbot / VietMap Live overlay bubble on a VirtualDisplay with no Home launcher),
        //    cover the standard stack with FloatingBackdropActivity so [pkg] transitions to `onPause`/`onStop`.
        if (findPinnedPipWindowFast(pkg) == null && hasOverlayPermissionDeclared(ctx, pkg)) {
            val hostPkg = backdropPackage.trim().ifBlank { "com.aamaker.app" }
            val backdropComp = ComponentName(hostPkg, "net.prototux.aare.launch.FloatingBackdropActivity")
            val backdropIntent = Intent()
                .setComponent(backdropComp)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            val opts = ActivityOptions.makeBasic().setLaunchDisplayId(id).toBundle()
            val launchedBackdrop = startOn(ctx, backdropIntent, opts)
            if (!launchedBackdrop && !inProcess) {
                runCatching {
                    ProcessBuilder(
                        "am", "start", "--user", "0",
                        "--display", id.toString(),
                        "--activity-no-animation",
                        "-n", backdropComp.flattenToShortString(),
                    ).redirectErrorStream(true).start().waitFor(1200, TimeUnit.MILLISECONDS)
                }
            }
        }
        nudgeDisplayComposite(ctx, vd)
        return id
    }

    private fun focusDisplayToTop(atm: Any?, id: Int) {
        if (id <= 0) return
        runCatching {
            val binder = Class.forName("android.os.ServiceManager").getMethod("getService", String::class.java).invoke(null, "window") as? IBinder
            if (binder != null) {
                val wm = Class.forName("android.view.IWindowManager\$Stub").getMethod("asInterface", IBinder::class.java).invoke(null, binder)
                wm?.javaClass?.getMethod("moveDisplayToTopIfAllowed", Int::class.javaPrimitiveType)?.invoke(wm, id)
            }
        }
        if (atm != null) {
            runCatching { atm.javaClass.getMethod("focusTopTask", Int::class.javaPrimitiveType).invoke(atm, id) }
        }
    }

    private fun dispatchHomeOnDisplay(ctx: Context, id: Int) {
        val homeOpts = ActivityOptions.makeBasic().setLaunchDisplayId(id).toBundle()
        val homeIntent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
        val sentHome = startOn(ctx, homeIntent, homeOpts)
        if (!sentHome && !inProcess) {
            runCatching {
                ProcessBuilder(
                    "am", "start", "--user", "0",
                    "--display", id.toString(),
                    "--activity-no-animation",
                    "-a", Intent.ACTION_MAIN,
                    "-c", Intent.CATEGORY_HOME,
                ).redirectErrorStream(true).start().waitFor(1200, TimeUnit.MILLISECONDS)
            }
        }
    }

    private fun waitForPinnedPip(pkg: String, timeoutMs: Long): FloatingWindowInspector.OverlayWindowInfo? {
        val deadline = SystemClock.uptimeMillis() + timeoutMs
        while (SystemClock.uptimeMillis() < deadline) {
            findPinnedPipWindowFast(pkg)?.let { return it }
            runCatching { Thread.sleep(18L) }
        }
        return findPinnedPipWindowFast(pkg)
    }

    private fun forceEnterPinnedPipIfPossible(atm: Any, taskId: Int, displayId: Int, dispW: Int, dispH: Int) {
        if (taskId <= 0) return
        runCatching {
            val m = atm.javaClass.getMethod(
                "setTaskWindowingMode",
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                Boolean::class.javaPrimitiveType,
            )
            m.invoke(atm, taskId, 2, false) // 2 = WINDOWING_MODE_PINNED
            val pipW = (dispW * 0.42f).toInt().coerceAtLeast(240)
            val pipH = (pipW * 9 / 16).coerceAtLeast(150)
            val pipRect = android.graphics.Rect(
                (dispW - pipW - 24).coerceAtLeast(0),
                24,
                (dispW - 24).coerceAtLeast(pipW),
                (24 + pipH).coerceAtMost(dispH),
            )
            for (rm in atm.javaClass.methods) {
                if (rm.name == "resizeTask" && rm.parameterTypes.size == 3 &&
                    rm.parameterTypes[0] == Int::class.javaPrimitiveType &&
                    rm.parameterTypes[1] == android.graphics.Rect::class.java &&
                    rm.parameterTypes[2] == Int::class.javaPrimitiveType
                ) {
                    rm.invoke(atm, taskId, pipRect, 0)
                    break
                }
            }
            if (displayId > 0) keepDisplayLandscape(displayId)
        }
    }

    private fun hasOverlayPermissionDeclared(ctx: Context, pkg: String): Boolean {
        overlayPermCache[pkg]?.let { return it }
        val res = runCatching {
            val pm = ctx.packageManager
            @Suppress("DEPRECATION")
            val pi = if (Build.VERSION.SDK_INT >= 33) {
                pm.getPackageInfo(pkg, android.content.pm.PackageManager.PackageInfoFlags.of(android.content.pm.PackageManager.GET_PERMISSIONS.toLong()))
            } else {
                pm.getPackageInfo(pkg, android.content.pm.PackageManager.GET_PERMISSIONS)
            }
            pi.requestedPermissions?.any { it == android.Manifest.permission.SYSTEM_ALERT_WINDOW } == true
        }.getOrDefault(true)
        overlayPermCache[pkg] = res
        return res
    }

    private fun hasPipActivitySupport(ctx: Context, pkg: String): Boolean {
        pipSupportCache[pkg]?.let { return it }
        val res = runCatching {
            val pm = ctx.packageManager
            @Suppress("DEPRECATION")
            val pi = if (Build.VERSION.SDK_INT >= 33) {
                pm.getPackageInfo(pkg, android.content.pm.PackageManager.PackageInfoFlags.of(android.content.pm.PackageManager.GET_ACTIVITIES.toLong()))
            } else {
                pm.getPackageInfo(pkg, android.content.pm.PackageManager.GET_ACTIVITIES)
            }
            pi.activities?.any { (it.flags and 0x00400000) != 0 } == true
        }.getOrDefault(false)
        pipSupportCache[pkg] = res
        return res
    }

    override fun pollFloatingOverlayState(packageName: String, includeFrame: Boolean): Bundle {
        val out = Bundle()
        val pkg = packageName.trim()
        if (pkg.isEmpty()) {
            out.putBoolean("found", false)
            return out
        }
        // 1. Ultra-fast <0.5ms zero-process Binder path via ActivityTaskManager for Picture-in-Picture (`WINDOWING_MODE_PINNED`)!
        val fastPip = findPinnedPipWindowFast(pkg)
        val info = if (fastPip != null) {
            fastPip
        } else {
            val ctx = callerContext()
            // Skip heavy `dumpsys window windows` completely if [pkg] does NOT even declare SYSTEM_ALERT_WINDOW!
            if (ctx != null && !hasOverlayPermissionDeclared(ctx, pkg)) {
                null
            } else {
                val now = SystemClock.uptimeMillis()
                if (now - lastDumpsysMs >= 650L || cachedOverlayPkg != pkg) {
                    lastDumpsysMs = now
                    cachedOverlayPkg = pkg
                    cachedOverlayInfo = FloatingWindowInspector.findOverlayWindow(
                        packageName = pkg,
                        preferredDisplayId = displayId,
                        resolveLogicalSize = ::resolveLogicalDisplaySize,
                    )
                }
                cachedOverlayInfo
            }
        }
        if (info == null) {
            out.putBoolean("found", false)
            return out
        }
        out.putBoolean("found", true)
        out.putInt("display_id", info.displayId)
        out.putInt("left", info.left)
        out.putInt("top", info.top)
        out.putInt("right", info.right)
        out.putInt("bottom", info.bottom)
        out.putInt("disp_w", info.displayWidth)
        out.putInt("disp_h", info.displayHeight)
        if (includeFrame && info.displayId == Display.DEFAULT_DISPLAY) {
            val bmp = FloatingWindowInspector.captureBubbleRegionOnDefaultDisplay(info.toRect())
            if (bmp != null) {
                out.putParcelable("bitmap", bmp)
            }
        }
        return out
    }

    private fun readFieldFromHierarchy(obj: Any, fieldName: String): Any? {
        var cls: Class<*>? = obj.javaClass
        while (cls != null && cls != Any::class.java) {
            try {
                val f = cls.getDeclaredField(fieldName)
                f.isAccessible = true
                return f.get(obj)
            } catch (_: NoSuchFieldException) {
                cls = cls.superclass
            } catch (_: Throwable) {
                break
            }
        }
        return runCatching { obj.javaClass.getField(fieldName).get(obj) }.getOrNull()
    }

    private fun readTaskDisplayId(task: Any): Int {
        (readFieldFromHierarchy(task, "displayId") as? Int)?.let { return it }
        (readFieldFromHierarchy(task, "mDisplayId") as? Int)?.let { return it }
        return Display.DEFAULT_DISPLAY
    }

    private fun readTaskVisible(task: Any): Boolean {
        (readFieldFromHierarchy(task, "visible") as? Boolean)?.let { return it }
        (readFieldFromHierarchy(task, "isVisible") as? Boolean)?.let { return it }
        return true
    }

    /**
     * Queries `IActivityTaskManager.getAllRootTaskInfos()` directly over Binder (< 0.5ms, zero shell processes!)
     * to detect any visible `WINDOWING_MODE_PINNED` (2) Picture-in-Picture task belonging to [pkg].
     */
    private fun findPinnedPipWindowFast(pkg: String): FloatingWindowInspector.OverlayWindowInfo? {
        return runCatching {
            val atm = resolveActivityTaskManager() ?: return null
            val tasks = atm.javaClass.getMethod("getAllRootTaskInfos").invoke(atm) as? List<*> ?: return null
            var fallback: FloatingWindowInspector.OverlayWindowInfo? = null
            for (raw in tasks) {
                val task = raw ?: continue
                val topActivity = readFieldFromHierarchy(task, "topActivity") as? ComponentName
                val baseActivity = readFieldFromHierarchy(task, "baseActivity") as? ComponentName
                val baseIntent = readFieldFromHierarchy(task, "baseIntent") as? Intent
                val childNames = (readFieldFromHierarchy(task, "childTaskNames") as? Array<*>)
                val matchedChild = childNames?.any { (it as? String)?.startsWith("$pkg/") == true || it == pkg } == true
                val matchedPkg = topActivity?.packageName == pkg ||
                    baseActivity?.packageName == pkg ||
                    baseIntent?.component?.packageName == pkg ||
                    baseIntent?.`package` == pkg ||
                    matchedChild
                if (!matchedPkg) continue

                if (!readTaskVisible(task)) continue

                val cfg = readFieldFromHierarchy(task, "configuration") ?: continue
                val winCfg = readFieldFromHierarchy(cfg, "windowConfiguration") ?: continue
                val mode = runCatching { winCfg.javaClass.getMethod("getWindowingMode").invoke(winCfg) as? Int }.getOrNull() ?: 0
                if (mode != 2) continue // 2 = WINDOWING_MODE_PINNED

                val bounds = runCatching { winCfg.javaClass.getMethod("getBounds").invoke(winCfg) as? android.graphics.Rect }.getOrNull() ?: continue
                if (bounds.width() <= 4 || bounds.height() <= 4) continue

                val taskDispId = readTaskDisplayId(task)
                val maxBounds = runCatching { winCfg.javaClass.getMethod("getMaxBounds").invoke(winCfg) as? android.graphics.Rect }.getOrNull()
                val (lw, lh) = resolveLogicalDisplaySize(taskDispId).takeIf { it.first > 0 && it.second > 0 }
                    ?: (maxBounds?.takeIf { it.width() > 0 && it.height() > 0 }?.let { it.width() to it.height() })
                    ?: (baseWidth.coerceAtLeast(1200) to baseHeight.coerceAtLeast(720))

                val candidate = FloatingWindowInspector.OverlayWindowInfo(
                    displayId = taskDispId,
                    left = bounds.left,
                    top = bounds.top,
                    right = bounds.right,
                    bottom = bounds.bottom,
                    displayWidth = lw,
                    displayHeight = lh,
                    layerName = topActivity?.flattenToShortString().orEmpty(),
                )
                if (taskDispId == displayId && displayId > 0) return candidate
                if (fallback == null) fallback = candidate
            }
            fallback
        }.getOrNull()
    }

    override fun touchOnDisplay(
        targetDisplayId: Int,
        downTime: Long,
        eventTime: Long,
        action: Int,
        rawX: Float,
        rawY: Float,
    ) {
        if (targetDisplayId < 0) return
        val now = SystemClock.uptimeMillis()
        val dt = if (downTime > 0L) downTime else now
        val et = if (eventTime >= dt) eventTime else now
        val masked = action and MotionEvent.ACTION_MASK
        if (masked == MotionEvent.ACTION_DOWN) {
            powerController?.onCarInteraction()
        }
        val lifted = masked == MotionEvent.ACTION_UP || masked == MotionEvent.ACTION_CANCEL
        val props = arrayOf(
            MotionEvent.PointerProperties().apply {
                id = 0
                toolType = MotionEvent.TOOL_TYPE_FINGER
            },
        )
        val coords = arrayOf(
            MotionEvent.PointerCoords().apply {
                x = rawX
                y = rawY
                pressure = if (lifted) 0f else 1f
                size = 1f
            },
        )
        val ev = MotionEvent.obtain(dt, et, action, 1, props, coords, 0, 0, 1f, 1f, 0, 0, SOURCE_TOUCHSCREEN, 0)
        setDisplayId(ev, targetDisplayId)
        inject(ev)
        ev.recycle()
    }

    private fun createFloatingOverlayDisplay(ctx: Context, surface: Surface, w: Int, h: Int, dpi: Int): VirtualDisplay? {
        val dm = resolveDisplayManager(ctx)
        val sdk = Build.VERSION.SDK_INT
        // Include FLAG_PRESENTATION | FLAG_PUBLIC | FLAG_OWN_CONTENT_ONLY | FLAG_TRUSTED without opaque background
        val flags = when {
            sdk >= 34 -> FLAG_BASE or FLAG_TRUSTED or FLAG_OWN_DISPLAY_GROUP or FLAG_ALWAYS_UNLOCKED or FLAG_TOUCH_FEEDBACK_DISABLED or FLAG_OWN_FOCUS
            sdk >= 33 -> FLAG_BASE or FLAG_TRUSTED or FLAG_OWN_DISPLAY_GROUP or FLAG_ALWAYS_UNLOCKED or FLAG_TOUCH_FEEDBACK_DISABLED
            sdk >= 30 -> FLAG_BASE or FLAG_TRUSTED or FLAG_ALWAYS_UNLOCKED
            else -> FLAG_BASE or FLAG_TRUSTED
        }
        val vdName = "AARE-Float-${SystemClock.uptimeMillis() % 100000}"
        return runCatching {
            dm?.createVirtualDisplay(vdName, w, h, dpi, surface, flags)
                ?: createVirtualDisplayViaGlobal(ctx, vdName, surface, w, h, dpi, flags)
        }.getOrNull()
    }

    private fun publishFloatingDisplayHint(pkg: String, id: Int) {
        val cleanPkg = pkg.takeIf { it.all { c -> c.isLetterOrDigit() || c == '.' || c == '_' } } ?: return
        val value = if (id > 0) "$cleanPkg:$id" else ""
        if (inProcess) {
            runCatching {
                val ctx = callerContext()
                if (ctx != null) {
                    android.provider.Settings.Global.putString(ctx.contentResolver, "aamaker_car_floating_target", value)
                }
            }
            return
        }
        Thread {
            runCatching {
                ProcessBuilder("settings", "put", "global", "aamaker_car_floating_target", value)
                    .redirectErrorStream(true)
                    .start()
                    .waitFor(1500, TimeUnit.MILLISECONDS)
            }
        }.apply { isDaemon = true }.start()
    }

    private fun resolvePackagesCurrentlyPlayingAudio(): Set<String>? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
        val ctx = callerContext() ?: return null
        val am = ctx.getSystemService(android.media.AudioManager::class.java) ?: return null
        val pm = runCatching { ctx.packageManager }.getOrNull() ?: return null
        return runCatching {
            val configs = am.activePlaybackConfigurations
            val found = LinkedHashSet<String>()
            var resolvedAnyClientUid = false
            for (cfg in configs) {
                val usage = cfg.audioAttributes?.usage ?: continue
                if (usage != android.media.AudioAttributes.USAGE_MEDIA &&
                    usage != android.media.AudioAttributes.USAGE_GAME &&
                    usage != android.media.AudioAttributes.USAGE_UNKNOWN
                ) {
                    continue
                }
                val uid = runCatching {
                    cfg.javaClass.getMethod("getClientUid").invoke(cfg) as? Int ?: -1
                }.getOrDefault(-1)
                if (uid > 0) {
                    resolvedAnyClientUid = true
                    runCatching { pm.getPackagesForUid(uid) }.getOrNull()?.forEach { p ->
                        if (!p.isNullOrBlank()) found += p
                    }
                }
            }
            if (resolvedAnyClientUid) found else null
        }.getOrNull()
    }

    override fun hasVisibleTask(): Boolean {
        val id = displayId
        if (id < 0 || display == null) return false
        return runCatching {
            val atm = resolveActivityTaskManager() ?: return@runCatching true
            val tasks = runCatching {
                atm.javaClass.getMethod("getAllRootTaskInfos").invoke(atm) as? List<*>
            }.getOrNull() ?: return@runCatching true
            if (tasks.isEmpty()) return@runCatching true
            tasks.any { raw ->
                val task = raw ?: return@any false
                if (readTaskDisplayId(task) != id) return@any false
                val topActivity = readFieldFromHierarchy(task, "topActivity") as? ComponentName
                val numActivities = (readFieldFromHierarchy(task, "numActivities") as? Int) ?: if (topActivity != null) 1 else 0
                readTaskVisible(task) && (topActivity != null || numActivities > 0)
            }
        }.getOrDefault(true)
    }

    private data class MatchedTask(
        val taskId: Int,
        val displayId: Int,
        val hasTopActivity: Boolean,
        val isFreeDriveIntent: Boolean,
        val isPinnedPip: Boolean = false,
        val isVisible: Boolean = true,
    )

    private fun resolveActivityTaskManager(): Any? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= 29) {
                Class.forName("android.app.ActivityTaskManager").getMethod("getService").invoke(null)
            } else {
                ActivityManager::class.java.getMethod("getService").invoke(null)
            }
        }.getOrNull() ?: runCatching {
            val binder = Class.forName("android.os.ServiceManager")
                .getMethod("getService", String::class.java)
                .invoke(null, "activity_task") as? IBinder ?: return@runCatching null
            Class.forName("android.app.IActivityTaskManager\$Stub")
                .getMethod("asInterface", IBinder::class.java)
                .invoke(null, binder)
        }.getOrNull()
    }

    private fun findRunningTask(atm: Any, packageName: String): MatchedTask? {
        return runCatching {
            var tasks: List<*>? = null
            for (m in atm.javaClass.methods) {
                if (m.name != "getTasks" || m.parameterTypes.isEmpty()) continue
                val p = m.parameterTypes
                val args = arrayOfNulls<Any>(p.size)
                var supported = true
                var seenFirstInt = false
                for (i in p.indices) {
                    when (p[i]) {
                        Int::class.javaPrimitiveType -> {
                            args[i] = if (!seenFirstInt) { seenFirstInt = true; 60 } else Display.INVALID_DISPLAY
                        }
                        Boolean::class.javaPrimitiveType -> args[i] = false
                        else -> { supported = false; break }
                    }
                }
                if (!supported) continue
                tasks = runCatching { m.invoke(atm, *args) as? List<*> }.getOrNull()
                if (tasks != null) break
            }
            for (task in tasks ?: return null) {
                if (task == null) continue
                val topActivity = readFieldFromHierarchy(task, "topActivity") as? ComponentName
                val baseActivity = readFieldFromHierarchy(task, "baseActivity") as? ComponentName
                val baseIntent = readFieldFromHierarchy(task, "baseIntent") as? Intent
                val topPkg = topActivity?.packageName
                val basePkg = baseActivity?.packageName
                val intentPkg = baseIntent?.component?.packageName ?: baseIntent?.`package`
                if (topPkg == packageName || basePkg == packageName || intentPkg == packageName) {
                    val taskId = (readFieldFromHierarchy(task, "taskId") as? Int) ?: -1
                    if (taskId > 0) {
                        val dispId = readTaskDisplayId(task)
                        val isPinned = runCatching {
                            val cfg = readFieldFromHierarchy(task, "configuration")
                            val winCfg = cfg?.let { readFieldFromHierarchy(it, "windowConfiguration") }
                            val mode = winCfg?.javaClass?.getMethod("getWindowingMode")?.invoke(winCfg) as? Int ?: 0
                            mode == 2 // WINDOWING_MODE_PINNED (Picture-in-Picture)
                        }.getOrDefault(false)
                        val isVisible = readTaskVisible(task)
                        val isFreeDrive = baseIntent?.dataString?.contains("free=1") == true
                        return MatchedTask(taskId, dispId, topActivity != null, isFreeDrive, isPinned, isVisible)
                    }
                }
            }
            null
        }.getOrNull()
    }

    private fun moveTaskToDisplay(atm: Any, taskId: Int, targetDisplayId: Int): Boolean {
        if (taskId <= 0 || targetDisplayId <= 0) return false
        return runCatching {
            val moved = runCatching {
                atm.javaClass.getMethod(
                    "moveRootTaskToDisplay",
                    Int::class.javaPrimitiveType,
                    Int::class.javaPrimitiveType,
                ).invoke(atm, taskId, targetDisplayId)
                true
            }.getOrElse {
                // Android 10–11 (API 29–30) uses moveStackToDisplay instead of moveRootTaskToDisplay.
                atm.javaClass.getMethod(
                    "moveStackToDisplay",
                    Int::class.javaPrimitiveType,
                    Int::class.javaPrimitiveType,
                ).invoke(atm, taskId, targetDisplayId)
                true
            }
            if (!moved) return@runCatching false
            runCatching {
                for (m in atm.javaClass.methods) {
                    if (m.name == "resizeTask" && m.parameterTypes.size == 3 &&
                        m.parameterTypes[0] == Int::class.javaPrimitiveType &&
                        m.parameterTypes[1] == android.graphics.Rect::class.java &&
                        m.parameterTypes[2] == Int::class.javaPrimitiveType
                    ) {
                        m.invoke(atm, taskId, null, 0)
                        break
                    }
                }
            }
            runCatching {
                atm.javaClass.getMethod("setFocusedRootTask", Int::class.javaPrimitiveType).invoke(atm, taskId)
            }.onFailure {
                runCatching {
                    atm.javaClass.getMethod("setFocusedStack", Int::class.javaPrimitiveType).invoke(atm, taskId)
                }
            }
            keepDisplayLandscape(targetDisplayId)
            true
        }.getOrDefault(false)
    }

    override fun startLocationBridge(): Boolean {
        val command = PrivilegedCommand.StartLocationBridge(BuildConfig.APPLICATION_ID)
        val r = command.run()
        val ok = command.succeeded(r)
        if (ok) Log.i(TAG, "location bridge started") else Log.w(TAG, "location bridge not started (${r.outcome}): ${r.output}")
        return ok
    }

    override fun showVoiceSession(packageName: String): Boolean {
        val ctx = callerContext() ?: return false
        if (!mayLaunch(ctx, packageName)) return false
        if (!handlesVoiceCommand(ctx, packageName)) {
            Log.w(TAG, "refused the voice session of $packageName: it has no voice command activity")
            return false
        }
        val active = PrivilegedCommand.ActiveVoiceService.run()
        if (active.ok && PrivilegedCommand.voicePackage(active.output) == packageName) {
            val r = PrivilegedCommand.ShowVoiceSession.run()
            if (PrivilegedCommand.ShowVoiceSession.succeeded(r)) return true
            Log.w(TAG, "voice session of $packageName not shown (${r.outcome}): ${r.output}")
        }
        val command = PrivilegedCommand.VoiceCommand(packageName)
        val r = command.run()
        val ok = command.succeeded(r)
        if (!ok) Log.w(TAG, "voice command of $packageName not opened (${r.outcome}): ${r.output}")
        return ok
    }

    override fun hideVoiceSession(packageName: String): Boolean {
        val ctx = callerContext() ?: return false
        if (!mayLaunch(ctx, packageName)) return false
        val active = PrivilegedCommand.ActiveVoiceService.run()
        if (!active.ok || PrivilegedCommand.voicePackage(active.output) != packageName) return false
        val r = PrivilegedCommand.HideVoiceSession.run()
        val ok = PrivilegedCommand.HideVoiceSession.succeeded(r)
        if (!ok) Log.w(TAG, "voice session of $packageName not hidden (${r.outcome}): ${r.output}")
        return ok
    }

    /** Whether [pkg] has an activity for ACTION_VOICE_COMMAND: what showVoiceSession may open. */
    @SuppressLint("QueryPermissionsNeeded")
    private fun handlesVoiceCommand(ctx: Context, pkg: String): Boolean = runCatching {
        ctx.packageManager.resolveActivity(Intent(Intent.ACTION_VOICE_COMMAND).setPackage(pkg), 0) != null
    }.getOrDefault(false)

    @SuppressLint("QueryPermissionsNeeded")
    private fun resolveLaunchComponent(ctx: Context, pkg: String): Pair<Intent?, ComponentName?> {
        val pm = runCatching { ctx.packageManager }.getOrNull()
        if (pm != null) {
            val launchIntent = runCatching { pm.getLaunchIntentForPackage(pkg) }.getOrNull()
            if (launchIntent?.component != null) {
                return launchIntent to launchIntent.component
            }
            val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(pkg)
            @Suppress("DEPRECATION")
            val resolves = runCatching { pm.queryIntentActivities(query, 0) }.getOrDefault(emptyList())
            val ai = resolves.firstOrNull {
                it.activityInfo != null && !it.activityInfo.name.contains("CarAppPermissionActivity")
            }?.activityInfo
            if (ai != null) {
                val comp = ComponentName(pkg, ai.name)
                return Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(comp) to comp
            }
        }
        val fromCmd = runCatching {
            val proc = ProcessBuilder(
                "cmd", "package", "resolve-activity", "--brief",
                "-a", Intent.ACTION_MAIN, "-c", Intent.CATEGORY_LAUNCHER, pkg,
            ).redirectErrorStream(true).start()
            val lines = proc.inputStream.bufferedReader().readLines().map { it.trim() }.filter { it.isNotEmpty() }
            proc.waitFor(3, TimeUnit.SECONDS)
            lines.lastOrNull { it.contains('/') && !it.startsWith("No ", ignoreCase = true) }
                ?.let { ComponentName.unflattenFromString(it) }
        }.getOrNull()
        if (fromCmd != null) {
            return Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(fromCmd) to fromCmd
        }
        return null to null
    }

    private fun attachOrResumeNavigationOnDisplay(ctx: Context, pkg: String, onDisplay: Int): Boolean {
        val atm = resolveActivityTaskManager()
        if (atm != null) {
            val existing = findRunningTask(atm, pkg)
            if (existing != null && existing.taskId > 0) {
                if (existing.displayId != onDisplay) {
                    moveTaskToDisplay(atm, existing.taskId, onDisplay)
                } else {
                    runCatching { atm.javaClass.getMethod("setFocusedRootTask", Int::class.javaPrimitiveType).invoke(atm, existing.taskId) }
                }
                val after = findRunningTask(atm, pkg)
                if (existing.hasTopActivity && after?.displayId == onDisplay) {
                    Log.i(TAG, "Attached live navigation task ${existing.taskId} of $pkg to display $onDisplay")
                    return true
                }
            }
        }
        // Task was minimized or not yet on a root task: resume main activity with SINGLE_TOP (no CLEAR_TOP so route stays intact)
        val (resolvedIntent, component) = resolveLaunchComponent(ctx, pkg)
        if (resolvedIntent == null && component == null) return false
        val resumeFlags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        val opts = ActivityOptions.makeBasic().setLaunchDisplayId(onDisplay).toBundle()
        if (component != null && atm != null) {
            val startedAtm = runCatching {
                val intent = Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_LAUNCHER)
                    .setComponent(component)
                    .addFlags(resumeFlags)
                val callerPkg = if (inProcess) ctx.packageName else SHELL_PKG
                var ok = false
                for (m: Method in atm.javaClass.methods) {
                    if (m.name != "startActivity") continue
                    val p = m.parameterTypes
                    val args: Array<Any?> = when {
                        p.size == 11 && p[3] == Intent::class.java ->
                            arrayOf(null, callerPkg, null, intent, null, null, null, 0, 0, null, opts)
                        p.size == 10 && p[2] == Intent::class.java ->
                            arrayOf(null, callerPkg, intent, null, null, null, 0, 0, null, opts)
                        else -> continue
                    }
                    val code = m.invoke(atm, *args) as? Int ?: -1
                    if (code >= 0) ok = true
                    break
                }
                ok
            }.getOrDefault(false)
            if (startedAtm) {
                ensureTaskLandedOnDisplay(atm, pkg, component, onDisplay)
                return true
            }
        }
        val fallbackIntent = (resolvedIntent ?: return false).addFlags(resumeFlags)
        val ok = startOn(ctx, fallbackIntent, opts)
        if (ok && atm != null) ensureTaskLandedOnDisplay(atm, pkg, component, onDisplay)
        return ok
    }

    private fun launchDrivingNavOnDisplay(ctx: Context, pkg: String, onDisplay: Int): Boolean {
        val atm = resolveActivityTaskManager()
        val activelyNavigating = isNavigationActive(pkg)
        if (atm != null) {
            val existing = findRunningTask(atm, pkg)
            if (existing != null && existing.taskId > 0) {
                if (existing.displayId != onDisplay) {
                    moveTaskToDisplay(atm, existing.taskId, onDisplay)
                } else {
                    runCatching { atm.javaClass.getMethod("setFocusedRootTask", Int::class.javaPrimitiveType).invoke(atm, existing.taskId) }
                }
                // Preserve an active turn-by-turn route instead of overwriting it with free=1 driving mode!
                if (activelyNavigating && existing.hasTopActivity && findRunningTask(atm, pkg)?.displayId == onDisplay) {
                    Log.i(TAG, "Preserved active navigation route task ${existing.taskId} of $pkg on display $onDisplay")
                    return true
                }
            }
        }
        val drivingUri = "google.navigation:/?free=1&mode=d&entry=fnls"
        val opts = ActivityOptions.makeBasic().setLaunchDisplayId(onDisplay).toBundle()
        val drivingIntent = Intent(Intent.ACTION_VIEW, Uri.parse(drivingUri))
            .setPackage(pkg)
            .addCategory(Intent.CATEGORY_DEFAULT)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)

        if (atm != null) {
            val startedAtm = runCatching {
                val callerPkg = if (inProcess) ctx.packageName else SHELL_PKG
                var ok = false
                for (m: Method in atm.javaClass.methods) {
                    if (m.name != "startActivity") continue
                    val p = m.parameterTypes
                    val args: Array<Any?> = when {
                        p.size == 11 && p[3] == Intent::class.java ->
                            arrayOf(null, callerPkg, null, drivingIntent, null, null, null, 0, 0, null, opts)
                        p.size == 10 && p[2] == Intent::class.java ->
                            arrayOf(null, callerPkg, drivingIntent, null, null, null, 0, 0, null, opts)
                        else -> continue
                    }
                    val code = m.invoke(atm, *args) as? Int ?: -1
                    if (code >= 0) ok = true
                    break
                }
                ok
            }.getOrDefault(false)
            if (startedAtm) {
                ensureTaskLandedOnDisplay(atm, pkg, null, onDisplay)
                return true
            }
        }

        if (!inProcess) {
            val shellOk = runCatching {
                val cmd = arrayOf(
                    "am", "start",
                    "--user", "0",
                    "--display", onDisplay.toString(),
                    "--windowingMode", "1",
                    "-a", Intent.ACTION_VIEW,
                    "-d", drivingUri,
                    "-f", "0x34000000",
                    pkg,
                )
                val proc = ProcessBuilder(*cmd).redirectErrorStream(true).start()
                val out = proc.inputStream.bufferedReader().readText().trim()
                val exit = if (proc.waitFor(4, TimeUnit.SECONDS)) proc.exitValue() else { proc.destroy(); -1 }
                exit == 0 && !out.contains("Error:", ignoreCase = true) && !out.contains("Exception", ignoreCase = true)
            }.getOrDefault(false)
            if (shellOk) {
                if (atm != null) ensureTaskLandedOnDisplay(atm, pkg, null, onDisplay)
                return true
            }
        }

        if (startOn(ctx, drivingIntent, opts)) {
            if (atm != null) ensureTaskLandedOnDisplay(atm, pkg, null, onDisplay)
            return true
        }
        return launchOrMovePackageToDisplay(ctx, pkg, onDisplay)
    }

    private fun launchOrMovePackageToDisplay(ctx: Context, pkg: String, onDisplay: Int): Boolean {
        val atm = resolveActivityTaskManager()
        val isGoogleMaps = pkg == "com.google.android.apps.maps" || pkg.startsWith("com.google.android.apps.gmm")
        // 1. If the app already has a live task on the phone screen (Display 0), relocate it straight to the car display!
        // (For Google Maps, fall through to send ACTION_MAIN + CATEGORY_LAUNCHER + CLEAR_TOP as well so switching from
        // `Bản đồ (AA)` free-driving HUD back to normal `Bản đồ` restores the standard phone Explore UI.)
        var wasPinnedPip = false
        if (atm != null) {
            val existing = findRunningTask(atm, pkg)
            if (existing != null && existing.taskId > 0) {
                wasPinnedPip = existing.isPinnedPip
                if (existing.displayId != onDisplay) {
                    moveTaskToDisplay(atm, existing.taskId, onDisplay)
                } else {
                    runCatching { atm.javaClass.getMethod("setFocusedRootTask", Int::class.javaPrimitiveType).invoke(atm, existing.taskId) }
                }
                if (wasPinnedPip) {
                    // Explicitly exit Picture-in-Picture (`WINDOWING_MODE_PINNED` -> `WINDOWING_MODE_FULLSCREEN`)
                    runCatching {
                        atm.javaClass.getMethod(
                            "setTaskWindowingMode",
                            Int::class.javaPrimitiveType,
                            Int::class.javaPrimitiveType,
                            Boolean::class.javaPrimitiveType,
                        ).invoke(atm, existing.taskId, 1, true)
                    }
                }
                val after = findRunningTask(atm, pkg)
                // Relocate existing task cleanly unless we are exiting an idle `free=1` AA Driving HUD
                // OR expanding a Picture-in-Picture (`WINDOWING_MODE_PINNED`) task back to full-screen!
                val wasIdleFreeDrive = isGoogleMaps && existing.isFreeDriveIntent && !isNavigationActive(pkg)
                if (!wasIdleFreeDrive && !wasPinnedPip && existing.hasTopActivity && after?.displayId == onDisplay) {
                    Log.i(TAG, "Relocated live task ${existing.taskId} of $pkg to display $onDisplay")
                    return true
                }
            }
        }

        val (resolvedIntent, component) = resolveLaunchComponent(ctx, pkg)
        if (resolvedIntent == null && component == null) return false
        val launchFlags = when {
            wasPinnedPip -> Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NO_ANIMATION
            isGoogleMaps -> Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            else -> Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }

        // 2. Direct IActivityTaskManager.startActivity with launchDisplayId
        if (component != null && atm != null) {
            val startedAtm = runCatching {
                val intent = Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_LAUNCHER)
                    .setComponent(component)
                    .addFlags(launchFlags)
                val opts = ActivityOptions.makeBasic().apply {
                    setLaunchDisplayId(onDisplay)
                    runCatching {
                        ActivityOptions::class.java.getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType).invoke(this, 1)
                    }
                }.toBundle()
                val callerPkg = if (inProcess) ctx.packageName else SHELL_PKG
                var ok = false
                for (m: Method in atm.javaClass.methods) {
                    if (m.name != "startActivity") continue
                    val p = m.parameterTypes
                    val args: Array<Any?> = when {
                        p.size == 11 && p[3] == Intent::class.java ->
                            arrayOf(null, callerPkg, null, intent, null, null, null, 0, 0, null, opts)
                        p.size == 10 && p[2] == Intent::class.java ->
                            arrayOf(null, callerPkg, intent, null, null, null, 0, 0, null, opts)
                        else -> continue
                    }
                    val code = m.invoke(atm, *args) as? Int ?: -1
                    if (code >= 0) ok = true
                    break
                }
                ok
            }.getOrDefault(false)
            if (startedAtm) {
                ensureTaskLandedOnDisplay(atm, pkg, component, onDisplay)
                return true
            }
        }

        // 3. `am start --display <id> --windowingMode 1` shell fallback
        if (component != null && !inProcess) {
            val shellOk = runCatching {
                val cmd = arrayOf(
                    "am", "start",
                    "--user", "0",
                    "--display", onDisplay.toString(),
                    "--windowingMode", "1",
                    "-a", Intent.ACTION_MAIN,
                    "-c", Intent.CATEGORY_LAUNCHER,
                    "-f", "0x10200000",
                    "-n", component.flattenToShortString(),
                )
                val proc = ProcessBuilder(*cmd).redirectErrorStream(true).start()
                val out = proc.inputStream.bufferedReader().readText().trim()
                val exit = if (proc.waitFor(4, TimeUnit.SECONDS)) proc.exitValue() else { proc.destroy(); -1 }
                exit == 0 && !out.contains("Error:", ignoreCase = true) && !out.contains("Exception", ignoreCase = true)
            }.getOrDefault(false)
            if (shellOk) {
                if (atm != null) ensureTaskLandedOnDisplay(atm, pkg, component, onDisplay)
                return true
            }
        }

        // 4. ActivityManager / Context.startActivity fallback
        val intent = (resolvedIntent ?: return false)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        val ok = startOn(ctx, intent, ActivityOptions.makeBasic().setLaunchDisplayId(onDisplay).toBundle())
        if (ok && atm != null) {
            ensureTaskLandedOnDisplay(atm, pkg, component, onDisplay)
        }
        return ok
    }

    private fun ensureTaskLandedOnDisplay(atm: Any, pkg: String, component: ComponentName?, onDisplay: Int) {
        val matched = findRunningTask(atm, pkg) ?: return
        if (matched.taskId > 0 && matched.displayId != onDisplay) {
            moveTaskToDisplay(atm, matched.taskId, onDisplay)
            val recheck = findRunningTask(atm, pkg)
            if (recheck != null && recheck.displayId != onDisplay && component != null && !inProcess) {
                runCatching {
                    ProcessBuilder(
                        "am", "start", "--user", "0",
                        "--display", onDisplay.toString(),
                        "--windowingMode", "1",
                        "--activity-new-task", "--activity-multiple-task",
                        "-n", component.flattenToShortString(),
                    ).redirectErrorStream(true).start().waitFor(3, TimeUnit.SECONDS)
                }
            }
        }
    }
    @SuppressLint("NewApi") // Android 8; this helper only runs from Android 12 on (PrivilegedState).
    private fun onDisplay(id: Int): Bundle = ActivityOptions.makeBasic().setLaunchDisplayId(id).toBundle()

    /** Launch [pkg]'s main activity onto [onDisplay]. */
    @SuppressLint("QueryPermissionsNeeded")
    private fun launch(ctx: Context, pkg: String, onDisplay: Int): Boolean = runCatching {
        val intent = ctx.packageManager.getLaunchIntentForPackage(pkg)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK) ?: return false
        startOn(ctx, intent, onDisplay(onDisplay))
    }.onFailure { Log.w(TAG, "startActivity($pkg) failed: ${it.message}") }.getOrDefault(false)

    @SuppressLint("QueryPermissionsNeeded")
    private fun launchAssistant(ctx: Context, pkg: String, onDisplay: Int): Boolean {
        val opts = onDisplay(onDisplay)
        for (action in listOf(Intent.ACTION_VOICE_COMMAND, Intent.ACTION_ASSIST)) {
            val intent = Intent(action).setPackage(pkg)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            @Suppress("DEPRECATION")
            if (runCatching { ctx.packageManager.resolveActivity(intent, 0) }.getOrNull() == null) continue
            val opened = runCatching { startOn(ctx, intent, opts) }.getOrDefault(false)
            if (opened) return true
        }
        return launchOrMovePackageToDisplay(ctx, pkg, onDisplay)
    }

    private fun startOn(ctx: Context, intent: Intent, opts: Bundle): Boolean {
        val am = runCatching { Class.forName("android.app.ActivityManager").getMethod("getService").invoke(null) }.getOrNull()
        val int = Int::class.javaPrimitiveType
        val thread = runCatching { Class.forName("android.app.IApplicationThread") }.getOrNull()
        val profiler = runCatching { Class.forName("android.app.ProfilerInfo") }.getOrNull()
        val callerPkg = if (inProcess) ctx.packageName else SHELL_PKG
        val result = runCatching {
            am!!.javaClass.getMethod(
                "startActivityAsUserWithFeature", thread, String::class.java, String::class.java, Intent::class.java,
                String::class.java, IBinder::class.java, String::class.java, int, int, profiler, Bundle::class.java, int,
            ).invoke(am, null, callerPkg, null, intent, null, null, null, 0, 0, null, opts, USER_CURRENT) as Int
        }.recoverCatching {
            am!!.javaClass.getMethod(
                "startActivityAsUser", thread, String::class.java, Intent::class.java,
                String::class.java, IBinder::class.java, String::class.java, int, int, profiler, Bundle::class.java, int,
            ).invoke(am, null, callerPkg, intent, null, null, null, 0, 0, null, opts, USER_CURRENT) as Int
        }.getOrNull()
        if (result == null) {
            return runCatching { ctx.startActivity(intent, opts); true }.getOrDefault(false)
        }
        return result >= 0
    }

    private fun keyboard(id: Int, inCar: Boolean) = runCatching {
        val binder = Class.forName("android.os.ServiceManager").getMethod("getService", String::class.java).invoke(null, "window")
        val wm = Class.forName("android.view.IWindowManager\$Stub").getMethod("asInterface", IBinder::class.java).invoke(null, binder)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            wm.javaClass.getMethod("setDisplayImePolicy", Int::class.javaPrimitiveType, Int::class.javaPrimitiveType).invoke(
                wm,
                id,
                if (inCar) DISPLAY_IME_POLICY_LOCAL else DISPLAY_IME_POLICY_FALLBACK_DISPLAY,
            )
        } else {
            wm.javaClass.getMethod("setShouldShowIme", Int::class.javaPrimitiveType, Boolean::class.javaPrimitiveType).invoke(wm, id, inCar)
        }
    }.onFailure { Log.w(TAG, "keyboard on display $id: ${(it.cause ?: it).message}") }

    private val dmgInstance: Any? by lazy {
        runCatching { Class.forName("android.hardware.display.DisplayManagerGlobal").getMethod("getInstance").invoke(null) }.getOrNull()
    }
    private val getDisplayInfoMethod: Method? by lazy {
        runCatching { dmgInstance?.javaClass?.getMethod("getDisplayInfo", Int::class.javaPrimitiveType) }.getOrNull()
    }
    @Volatile private var logicalWidthField: java.lang.reflect.Field? = null
    @Volatile private var logicalHeightField: java.lang.reflect.Field? = null

    private fun resolveLogicalDisplaySize(displayId: Int): Pair<Int, Int> {
        if (displayId <= 0) return 0 to 0
        return runCatching {
            val dmg = dmgInstance ?: return 0 to 0
            val info = getDisplayInfoMethod?.invoke(dmg, displayId) ?: return 0 to 0
            val wf = logicalWidthField ?: info.javaClass.getField("logicalWidth").also { logicalWidthField = it }
            val hf = logicalHeightField ?: info.javaClass.getField("logicalHeight").also { logicalHeightField = it }
            wf.getInt(info) to hf.getInt(info)
        }.getOrDefault(0 to 0)
    }

    private fun mapCoordsWithLogical(
        bufX: Float,
        bufY: Float,
        baseW: Int,
        baseH: Int,
        logicalW: Int,
        logicalH: Int,
    ): Pair<Float, Float> {
        if (baseW <= 0 || baseH <= 0 || logicalW <= 0 || logicalH <= 0 || (logicalW == baseW && logicalH == baseH)) {
            return bufX to bufY
        }
        val scale = minOf(baseW.toFloat() / logicalW.toFloat(), baseH.toFloat() / logicalH.toFloat())
        val projW = logicalW * scale
        val projH = logicalH * scale
        val offsetX = (baseW - projW) * 0.5f
        val offsetY = (baseH - projH) * 0.5f
        val lx = (((bufX - offsetX) / projW).coerceIn(0f, 1f) * (logicalW - 1))
        val ly = (((bufY - offsetY) / projH).coerceIn(0f, 1f) * (logicalH - 1))
        return lx to ly
    }

    private fun inject(event: InputEvent) {
        runCatching {
            val im = inputManager ?: return
            val method = injectInputMethod ?: return
            method.invoke(im, event, INJECT_INPUT_EVENT_MODE_ASYNC)
        }.onFailure { Log.w(TAG, "injectInputEvent failed: ${it.message}") }
    }

    private val inputManager: Any? by lazy {
        listOf("android.hardware.input.InputManagerGlobal", "android.hardware.input.InputManager").firstNotNullOfOrNull { name ->
            runCatching { Class.forName(name).getMethod("getInstance").invoke(null) }.getOrNull()
        }
    }

    private val injectInputMethod: Method? by lazy {
        runCatching {
            inputManager?.javaClass?.getMethod("injectInputEvent", InputEvent::class.java, Int::class.javaPrimitiveType)
        }.getOrNull()
    }

    private val setDisplayIdMethod: Method? by lazy {
        runCatching { InputEvent::class.java.getMethod("setDisplayId", Int::class.javaPrimitiveType) }.getOrNull()
    }

    /** Sends [event] to display [id]; false if it can't (it would then go to the phone's own screen). */
    private fun setDisplayId(event: InputEvent, id: Int): Boolean {
        if (id < 0) return false
        return runCatching {
            val m = setDisplayIdMethod ?: event.javaClass.getMethod("setDisplayId", Int::class.javaPrimitiveType)
            m.invoke(event, id)
        }.isSuccess
    }

    @Synchronized
    private fun resolveDisplayManager(ctx: Context): DisplayManager? {
        cachedDisplayManager?.let { return it }
        if (inProcess) {
            val dm = ctx.getSystemService(DisplayManager::class.java)
            cachedDisplayManager = dm
            return dm
        }
        val dm = runCatching {
            val ctor: Constructor<DisplayManager> = DisplayManager::class.java.getDeclaredConstructor(Context::class.java)
            ctor.isAccessible = true
            ctor.newInstance(ctx)
        }.getOrNull() ?: ctx.getSystemService(DisplayManager::class.java)
        cachedDisplayManager = dm
        return dm
    }

    @Synchronized
    private fun callerContext(): Context? {
        cachedShellContext?.let { return it }
        initApplicationSharedMemoryIfNeeded()
        // On Android 10–13, Shizuku running as root (UID 0) injects the host app's package context
        // (com.aamaker.app), which DisplayManagerService rejects because that package doesn't belong to UID 0.
        // Prefer systemContext() when running as root outside Direct Mode.
        val raw = if (!inProcess && Process.myUid() == 0) {
            systemContext() ?: injectedContext
        } else {
            injectedContext ?: systemContext()
        } ?: return null
        if (inProcess) {
            cachedShellContext = raw
            return raw
        }
        val base = if (Process.myUid() == Process.SHELL_UID) {
            runCatching {
                raw.createPackageContext(SHELL_PKG, Context.CONTEXT_INCLUDE_CODE or Context.CONTEXT_IGNORE_SECURITY)
            }.getOrDefault(raw)
        } else {
            raw
        }
        val wrapped = if (Process.myUid() == Process.SHELL_UID) ShellContext(base) else base
        cachedShellContext = wrapped
        return wrapped
    }

    @SuppressLint("PrivateApi")
    private fun systemContext(): Context? = runCatching {
        val at = Class.forName("android.app.ActivityThread")
        var thread = at.getMethod("currentActivityThread").invoke(null)
        if (thread == null) {
            val mainLooper = Looper.getMainLooper()
            if (Looper.myLooper() != null) {
                thread = at.getMethod("systemMain").invoke(null)
            } else if (mainLooper != null) {
                val latch = CountDownLatch(1)
                var resolved: Any? = null
                Handler(mainLooper).post {
                    try {
                        resolved = at.getMethod("currentActivityThread").invoke(null) ?: at.getMethod("systemMain").invoke(null)
                    } finally {
                        latch.countDown()
                    }
                }
                latch.await(3, TimeUnit.SECONDS)
                thread = resolved
            } else {
                Looper.prepare()
                thread = at.getMethod("systemMain").invoke(null)
            }
        }
        at.getMethod("getSystemContext").invoke(thread) as? Context
    }.onFailure { Log.w(TAG, "no system context: ${it.message}") }.getOrNull()

    private class ShellContext(base: Context) : ContextWrapper(base) {
        override fun getPackageName(): String = SHELL_PKG
        override fun getOpPackageName(): String = SHELL_PKG
        override fun getApplicationContext(): Context = this
        override fun getAttributionSource(): AttributionSource {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                AttributionSource.Builder(Process.myUid()).setPackageName(SHELL_PKG).build()
            } else {
                super.getAttributionSource()
            }
        }
    }

    @SuppressLint("PrivateApi", "DiscouragedPrivateApi")
    private fun exemptHiddenApis() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        runCatching {
            val vmRuntimeClass = Class.forName("dalvik.system.VMRuntime")
            val getRuntime = vmRuntimeClass.getDeclaredMethod("getRuntime").apply { isAccessible = true }
            val runtime = getRuntime.invoke(null)
            val setExemptions = vmRuntimeClass.getDeclaredMethod("setHiddenApiExemptions", Array<String>::class.java).apply { isAccessible = true }
            setExemptions.invoke(runtime, arrayOf("L"))
        }
        runCatching {
            HiddenApiBypass.addHiddenApiExemptions("L")
        }
        runCatching {
            HiddenApi.exempt("L")
        }
    }

    private fun initApplicationSharedMemoryIfNeeded() {
        runCatching {
            val asmClass = Class.forName("android.app.ApplicationSharedMemory")
            val getInstance = runCatching { asmClass.getDeclaredMethod("getInstance").apply { isAccessible = true } }.getOrNull()
            if (runCatching { getInstance?.invoke(null) }.getOrNull() != null) return
            val createMethod = asmClass.getDeclaredMethod("create").apply { isAccessible = true }
            val setInstanceMethod = asmClass.getDeclaredMethod("setInstance", asmClass).apply { isAccessible = true }
            val instance = createMethod.invoke(null)
            if (instance != null) setInstanceMethod.invoke(null, instance)
        }
    }

    private companion object {
        const val TAG = "AareLaunchHost"
        const val SHELL_PKG = "com.android.shell"
        const val SOURCE_TOUCHSCREEN = 0x00001002
        const val SOURCE_KEYBOARD = 0x00000101
        const val INJECT_INPUT_EVENT_MODE_ASYNC = 0
        const val DISPLAY_IME_POLICY_LOCAL = 0
        const val DISPLAY_IME_POLICY_FALLBACK_DISPLAY = 1
        const val USER_CURRENT = -2
        const val LOCATION_TIMEOUT_S = 10L
        const val PANEL_OFF_MARKER_PATH = "/data/local/tmp/aare_car_panel_off"

        @Volatile private var sharedPanelOffMode: Boolean = false

        private fun isSharedPanelOffSet(): Boolean =
            sharedPanelOffMode || runCatching { java.io.File(PANEL_OFF_MARKER_PATH).exists() }.getOrDefault(false)

        private fun setSharedPanelOff(off: Boolean) {
            sharedPanelOffMode = off
            runCatching {
                val f = java.io.File(PANEL_OFF_MARKER_PATH)
                if (off) {
                    if (!f.exists()) f.createNewFile()
                } else {
                    if (f.exists()) f.delete()
                }
            }
        }

        // VirtualDisplay flags (public + hidden bits). Hidden ones let a foreign app run and take focus.
        const val FLAG_PUBLIC = 1 shl 0
        const val FLAG_PRESENTATION = 1 shl 1
        const val FLAG_OWN_CONTENT_ONLY = 1 shl 3
        const val FLAG_SUPPORTS_TOUCH = 1 shl 6
        const val FLAG_TRUSTED = 1 shl 10
        const val FLAG_OWN_DISPLAY_GROUP = 1 shl 11
        const val FLAG_ALWAYS_UNLOCKED = 1 shl 12
        const val FLAG_TOUCH_FEEDBACK_DISABLED = 1 shl 13
        const val FLAG_OWN_FOCUS = 1 shl 14
        const val FLAG_BASE = FLAG_PUBLIC or FLAG_PRESENTATION or FLAG_OWN_CONTENT_ONLY or FLAG_SUPPORTS_TOUCH
    }
}

/** How the launch helper names itself to system services. */
internal enum class CallerIdentity {
    OWN,
    SHELL,
    SHELL_EVERYWHERE,
}

internal fun callerIdentity(uid: Int, sdk: Int): CallerIdentity = when {
    uid != android.os.Process.SHELL_UID -> CallerIdentity.OWN
    sdk >= 37 -> CallerIdentity.SHELL_EVERYWHERE
    else -> CallerIdentity.SHELL
}

/** The display to focus before display [gone] goes: another active virtual display first, else the phone's. */
internal fun nextFocus(displays: List<Int>, gone: Int): Int =
    displays.firstOrNull { it != gone && it != Display.DEFAULT_DISPLAY && it > 0 }
        ?: displays.firstOrNull { it != gone }
        ?: Display.DEFAULT_DISPLAY
