package net.prototux.aare.host

import kotlinx.coroutines.flow.first
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.location.Location
import android.media.projection.MediaProjection
import android.os.Handler
import android.os.Looper
import android.telephony.PhoneNumberUtils
import android.telephony.TelephonyManager
import android.util.Log
import androidx.car.app.CarContext
import androidx.car.app.constraints.ConstraintManager
import androidx.car.app.model.Alert
import androidx.car.app.navigation.model.Trip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import net.prototux.aare.ui.theme.OverMap
import net.prototux.aare.DiagLog
import net.prototux.aare.R
import net.prototux.aare.Settings
import net.prototux.aare.car.Calls
import net.prototux.aare.car.CarChrome
import net.prototux.aare.car.DashboardInfo
import net.prototux.aare.faces.FaceNeed
import net.prototux.aare.faces.FaceStore
import net.prototux.aare.home.HomeAction
import net.prototux.aare.home.HomeHub
import net.prototux.aare.car.LightSensorFeed
import net.prototux.aare.media.MediaHub
import net.prototux.aare.media.pickDefaultMediaApp
import net.prototux.aare.mirror.MirrorScreen
import net.prototux.aare.notify.CarNotificationListener
import net.prototux.aare.notify.MessagingScreen
import net.prototux.aare.privileged.Privileged
import net.prototux.aare.launch.AppLauncher
import net.prototux.aare.launch.StandaloneDisplay
import net.prototux.aare.launch.isNavigationApp
import net.prototux.aare.launch.isStandaloneNavigation
import net.prototux.aare.launch.StandalonePlaybackGuard
import net.prototux.aare.launch.standaloneDisplay
import net.prototux.aare.notify.PhoneGuidance
import net.prototux.aare.player.VideosScreen
import net.prototux.aare.ui.car.BrowserScreen
import net.prototux.aare.ui.car.CarActions
import net.prototux.aare.ui.car.CarAppEntry
import net.prototux.aare.ui.car.HISTORY_MAX
import net.prototux.aare.ui.car.CarAppKind
import net.prototux.aare.ui.car.CarCall
import net.prototux.aare.ui.car.CarLayout
import net.prototux.aare.ui.car.CarNotice
import net.prototux.aare.ui.car.CarPane
import net.prototux.aare.ui.car.CarScreen
import net.prototux.aare.ui.car.CarSettingsScreen
import net.prototux.aare.ui.car.CarShell
import net.prototux.aare.ui.car.DashCardHooks
import net.prototux.aare.ui.car.QueueTrack
import net.prototux.aare.ui.car.LocalDashCardHooks
import net.prototux.aare.ui.car.DashLayoutStore
import net.prototux.aare.ui.car.headUnitKey
import net.prototux.aare.ui.car.LocalMediaCardBackdrop
import net.prototux.aare.ui.car.CarUiState
import net.prototux.aare.ui.car.barHideable
import net.prototux.aare.ui.car.DashCard
import net.prototux.aare.ui.car.DashboardLiveNavBox
import net.prototux.aare.ui.car.resolveConfiguredNavApp
import net.prototux.aare.ui.car.HomeButton
import net.prototux.aare.ui.car.HomeScreen
import net.prototux.aare.ui.car.HomeTileUi
import net.prototux.aare.ui.car.HomeUi
import net.prototux.aare.ui.car.KnownFloatingBubbleApps
import net.prototux.aare.ui.car.NotificationsScreen
import net.prototux.aare.ui.car.NowPlaying
import net.prototux.aare.ui.car.RailWidget
import net.prototux.aare.ui.car.SplitPairShortcut
import net.prototux.aare.ui.car.composeSplitPairBitmap
import net.prototux.aare.ui.car.matchesActivePair
import net.prototux.aare.ui.car.orderKey
import net.prototux.aare.ui.car.resolveSplitEndpoint
import net.prototux.aare.ui.car.CarDataScreen
import net.prototux.aare.ui.car.MediaVideoScreen
import net.prototux.aare.ui.car.PhoneScreen
import net.prototux.aare.ui.car.StandaloneAppScreen
import net.prototux.aare.ui.car.backClosesPane
import net.prototux.aare.ui.car.canOpenBeside
import net.prototux.aare.ui.car.leftAlone
import net.prototux.aare.ui.car.messageApp
import net.prototux.aare.ui.car.openInPanes
import net.prototux.aare.ui.car.pinRankOf
import net.prototux.aare.ui.car.snapSplitRatio
import net.prototux.aare.ui.car.togglePinnedEntryKeys
import net.prototux.aare.ui.theme.CarControlSize
import net.prototux.aare.ui.theme.CarTextSize
import net.prototux.aare.ui.theme.CarTheme
import net.prototux.aare.ui.theme.CarThemes
import net.prototux.aare.ui.theme.LocalCarControlScale
import net.prototux.aare.ui.theme.forPhone
import net.prototux.aare.ui.theme.withAccent

/**
 * Everything on the car screen that doesn't depend on how it reaches the car: the app list,
 * hosted car apps, media, notices and the root composable. A projection session (real head unit)
 * and the on-phone preview both drive one of these.
 *
 * Main thread only, except the properties documented as thread-safe for [HostEnvironment].
 */
class CarRuntime(
    val context: Context,
    private val scope: CoroutineScope,
    val settings: Settings,
    val media: MediaHub,
    /** Release [media] in [stop]: true when this runtime created it (the preview), false when shared. */
    private val ownsMedia: Boolean = true,
    /** The car session's runtime (false for the on-phone preview): it takes [active] over a preview. */
    private val primary: Boolean = true,
    /** Offer the "Phone screen" entry at all (off for sessions from the developer TCP server unless opted in). */
    private val phoneScreenAllowed: Boolean = true,
) : HostEnvironment {

    val ui = CarUiState()
    val icons = IconLoader(context, this)
    private val main = Handler(Looper.getMainLooper())

    /** Hosted car app connections by entry id. */
    private val connections = mutableStateMapOf<String, CarAppConnection>()
    /** Apps that finished themselves: only an explicit open ([connection]) starts them again, not the composition. */
    private val finished = HashSet<String>()
    private val carApps = HashMap<String, CarAppInfo>()
    private val visibleCount = HashMap<CarAppConnection, Int>()

    /** Hooks the projection session sets: navigation status to the cluster, microphone, etc. */
    var onTrip: ((CarAppConnection, Trip?) -> Unit)? = null
    var microphone: ((sink: (ByteArray, Int, Int) -> Unit, onStopped: () -> Unit) -> MicHandle?)? = null
    var onAssistant: (() -> Unit)? = null
    /** Called when an embedded GPU surface (e.g. a standalone phone app) renders a new frame onto the car Presentation. */
    var onExternalFrameRendered: (() -> Unit)? = null
    /** A phone assistant opened by the voice button, run as a session: music paused, the car's mic, a bar. */
    private val phoneAssistant = PhoneAssistantController(context, scope) { ui.phoneAssistant = it }
    /**
     * The car session's hook: the car's microphone for the phone's apps during a phone assistant's
     * session (true), whatever the setting, or back to the setting (false). Main thread.
     */
    var phoneAssistantMic: ((Boolean) -> Unit)?
        get() = phoneAssistant.carMic
        set(value) { phoneAssistant.carMic = value }
    /** The screen-capture consent (car audio), which also lets the phone screen be mirrored. */
    var projection: () -> MediaProjection? = { null }
    /** Guidance from a navigation app on the phone (Google Maps, Waze…) changed, or ended (null). */
    var onPhoneGuidance: ((PhoneGuidance?) -> Unit)? = null
    /** Hands the screen back to the car's own UI; null (no "Exit to car" entry) without a head unit. Set before [start]. */
    var exitToCar: (() -> Unit)? = null
    /** The "Exit to car" entry's label after the car (see ExitLabel), or null for the generic one. Main thread, then [refreshApps]. */
    var exitLabel: String? = null

    /** The driving restrictions came on or went off (the car's signal, or the passenger-mode setting). */
    var onDrivingRestricted: (() -> Unit)? = null

    // ------------------------------------------------------------------ HostEnvironment

    override val driving: Boolean get() = ui.drivingRestricted
    override val night: Boolean get() = ui.night
    override var screenWidthDp by mutableIntStateOf(1280)
    override var screenHeightDp by mutableIntStateOf(720)
    override var densityDpi by mutableIntStateOf(160)
    /** The car's screen takes touch (false for cars with only a knob or a touchpad), from its input service. */
    var touchscreen by mutableStateOf(true)
    @Volatile override var carLocation: Location? = null
    @Volatile override var carHeading: Float? = null
    // From the setting at once: an app asking before the car's first sensor batch must get the right answer.
    @Volatile override var carLocationShared: Boolean = settings.carGpsForPhone

    override fun contentLimit(type: Int): Int = when (type) {
        // Android Auto's usual limits: generous when parked, shorter lists while driving.
        ConstraintManager.CONTENT_LIMIT_TYPE_LIST -> if (ui.drivingRestricted) 6 else 100
        ConstraintManager.CONTENT_LIMIT_TYPE_GRID -> if (ui.drivingRestricted) 6 else 100
        ConstraintManager.CONTENT_LIMIT_TYPE_PLACE_LIST -> 6
        ConstraintManager.CONTENT_LIMIT_TYPE_ROUTE_LIST -> 3
        ConstraintManager.CONTENT_LIMIT_TYPE_PANE -> 4
        else -> 6
    }

    override fun toast(app: CarAppConnection, text: CharSequence, long: Boolean) {
        notice(app.info.label, text.toString(), app.info.icon, if (long) 6_000 else 3_500)
    }

    override fun startCarApp(from: CarAppConnection, intent: Intent) {
        val action = intent.action
        // CarContext.startCarApp's documented phone call. Like Android Auto, the host places it for any car app
        // (they use ACTION_DIAL precisely because they don't hold CALL_PHONE). Vanity letters (1-800-FLOWERS) become
        // digits, then only ASCII digits and '+' are kept, so spacing doesn't count toward the length cap. A '*' or
        // '#' makes it a USSD/MMI code ("**21*...#" call forwarding), not a number: refused, as stripping them would
        // dial a different number.
        if ((action == Intent.ACTION_DIAL || action == Intent.ACTION_CALL) && intent.data?.scheme == "tel") {
            val raw = PhoneNumberUtils.convertKeypadLettersToDigits(
                intent.data?.schemeSpecificPart.orEmpty().substringBefore(',').substringBefore(';'),
            )
            // An unescaped '#' starts the URI's fragment, so it isn't in the scheme-specific part: check that too.
            val code = raw.any { it == '*' || it == '#' } || intent.data?.encodedFragment != null
            val number = if (code) "" else raw.filter { it in '0'..'9' || it == '+' }.take(20)
            val id = idOf(from)
            // Car apps stay connected in the background, and AARE hosts any car app (not only Play-approved
            // ones): only the app on screen, or in the assistant bar, calls straight away; any other is asked.
            val onScreen = id != null && (shows(id) || ui.assistantAppId == id)
            when {
                code -> {
                    notice(context.getString(R.string.notif_not_calling_title), context.getString(R.string.notif_not_calling_text, from.info.label))
                    if (onScreen) showApp(PHONE_ID)
                }
                number.isBlank() -> if (onScreen) showApp(PHONE_ID)
                onScreen -> {
                    Calls.place(context, number)
                    notice(context.getString(R.string.notif_calling_title, number), context.getString(R.string.notif_asked_by, from.info.label))
                    showApp(PHONE_ID)
                }
                else -> notice(context.getString(R.string.notif_call_confirm_title, number), context.getString(R.string.notif_asked_by, from.info.label), durationMs = 10_000, actions = listOf(context.getString(R.string.common_call) to {
                    Calls.place(context, number)
                    showApp(PHONE_ID)
                }))
            }
            return
        }
        val isNavigate = action == CarContext.ACTION_NAVIGATE || isNavigationData(intent.dataString)
        // As in CarContext.startCarApp's contract, an explicit component may only start the calling app itself:
        // otherwise any app could hand another a crafted intent and take over the screen. A navigation intent
        // naming another app goes to the driver's navigation app instead.
        val own = intent.component?.takeIf { it.packageName == from.info.packageName }
        // A phone navigation app on the car screen takes the place it understands, a geo: URI.
        val standaloneNav = ui.app(ui.activeNavAppId)?.takeIf { it.kind == CarAppKind.STANDALONE && it.isNavigation }
        if (own == null && isNavigate && standaloneNav != null && intent.data?.scheme == "geo") {
            viewStandalone(standaloneNav, intent.data.toString())
            return
        }
        val target = when {
            own != null -> connections.values.firstOrNull { it.info.service == own }
                ?: carApps.entries.firstOrNull { it.value.service == own && it.value.packageName !in settings.hiddenApps }?.let { connection(it.key) }
            isNavigate -> navConnection()
            else -> null
        }
        if (target == null) {
            notice(from.info.label, if (isNavigate) context.getString(R.string.notif_no_nav_app) else context.getString(R.string.notif_cant_open))
            return
        }
        target.connect(if (isNavigate) navigationIntent(intent, target, forNavigationApp = own == null) else intent)
        show(target)
    }

    /**
     * [intent] as the navigation app [target] gets it. A car app's request
     * for the navigation app ([forNavigationApp]) goes on as a Google Maps URL, and every
     * navigation intent is then put in the format the target takes (see [toCarAppNavigation]):
     * the Car App Library's geo: form, or Waze's own for the Waze versions that take it.
     */
    private fun navigationIntent(intent: Intent, target: CarAppConnection, forNavigationApp: Boolean): Intent {
        val alias = intent.hasExtra(EXTRA_LOCATION_ALIAS)
        var action = intent.action
        var data = intent.dataString
        if (forNavigationApp && !alias) {
            // Other navigation data (google.navigation:, a Maps URL) and VIEW intents go on as they are;
            // any other action becomes a navigation.
            val maps = data?.takeIf { it.startsWith("geo:") }?.let(::mapsUrlOf)
            when {
                maps != null -> { action = Intent.ACTION_VIEW; data = maps }
                action != Intent.ACTION_VIEW -> action = CarContext.ACTION_NAVIGATE
            }
        }
        val waze = AppQuirks.takesWazeNavigationFormat(target.info.packageName, target.info.versionCode)
        val out = runCatching {
            val request = toCarAppNavigation(action, data, alias, waze)
            if (waze && !wazeTakes(request, alias, target.info.packageName)) return@runCatching null
            Intent(intent).setAction(request.action).setData(request.data?.let(android.net.Uri::parse)).apply {
                if (forNavigationApp) component = null
                request.avoid?.let { putExtra("avoid", it) }
            }
        }.onFailure { Log.w(TAG, "navigation intent for ${target.info.packageName} not converted", it) }.getOrNull()
        // A Waze request that isn't well formed, or that Waze has nothing to open with, goes as the plain
        // navigation intent the app has always been given, so a Waze update can't lose the destination.
        return out ?: if (intent.action != CarContext.ACTION_NAVIGATE) Intent(CarContext.ACTION_NAVIGATE, intent.data) else intent
    }

    /**
     * Whether Waze ([pkg]) takes [request]: well formed, and for a search or a command, one of its
     * activities answers it (a navigation goes to its car app session, which always takes it).
     */
    private fun wazeTakes(request: NavigationRequest, alias: Boolean, pkg: String): Boolean {
        if (!isWazeRequest(request, alias)) return false
        if (request.action == CarContext.ACTION_NAVIGATE) return true
        val probe = Intent(request.action, request.data?.let(android.net.Uri::parse)).setPackage(pkg)
        return context.packageManager.queryIntentActivities(probe, 0).isNotEmpty()
    }

    override fun finish(app: CarAppConnection) {
        val id = idOf(app) ?: return
        if (shows(id)) {
            ui.screen = leftAlone(id, (ui.screen as? CarScreen.App)?.appId, ui.secondaryAppId)?.let { CarScreen.App(it) } ?: CarScreen.Dashboard
            actions.closeSplit()
        }
        if (ui.assistantAppId == id) ui.assistantAppId = null
        // The dashboard's map card would start it again at once. Don't start another one in its
        // place either: two apps that both finish on start would take turns forever.
        if (ui.activeNavAppId == id) ui.activeNavAppId = null
        if (navigatingApp === app) navigationEnded(app)
        visibleCount.remove(app)
        app.release()
        // Before the removal: the screen fading out recomposes on it and would otherwise bind the app again.
        finished += id
        connections.remove(id)
    }

    /** The app whose trip the dashboard and the cluster show. */
    private var navigatingApp: CarAppConnection? = null

    override fun navigationStarted(app: CarAppConnection) {
        if (app.cluster) return
        // One navigation at a time, as in Android Auto: the other app is told to stop.
        connections.values.filter { it !== app && it.navigating }.forEach { it.stopNavigation() }
        navigatingApp = app
        idOf(app)?.let { ui.activeNavAppId = it; settings.lastNavApp = app.info.packageName }
    }

    override fun navigationEnded(app: CarAppConnection) {
        // An app we stopped may end after the new one started: keep the new one's trip.
        if (app.cluster || navigatingApp !== app) return
        navigatingApp = null
        ui.trip = null
        ui.tripPackage = null
        onTrip?.invoke(app, null)
    }

    override fun tripUpdated(app: CarAppConnection, trip: Trip) {
        if (app.cluster) return // the main session reports the same trip
        if (navigatingApp != null && navigatingApp !== app) return
        ui.trip = trip
        ui.tripPackage = app.info.packageName
        onTrip?.invoke(app, trip)
    }

    /** Heads-up notices standing in for apps' alerts while the app's screen isn't up. */
    private val alertNotices = HashMap<CarAppConnection, CarNotice>()

    override fun alertChanged(app: CarAppConnection, alert: Alert?) {
        alertNotices.remove(app)?.let { ui.notices.remove(it) }
        if (alert == null || app.cluster) return
        if (!AppQuirks.NAVIGATION_ALERTS_AS_NOTIFICATIONS.matches(app.info.packageName, app.info.versionCode)) return
        // These apps' alerts ("Accept new route?") also reach a driver who
        // isn't looking at the app (its dashboard card, another app): on its screen, its own card shows it.
        val id = idOf(app) ?: return
        if (shows(id)) return
        val duration = alert.durationMillis.takeIf { it > 0 } ?: ALERT_NOTICE_MS
        val actions = alert.actions.take(2).map { action ->
            (action.title?.toString() ?: context.getString(R.string.common_ok)) to { app.alertAction(alert, action) }
        }
        val n = CarNotice("n${++noticeSeq}", alert.title.toString(), alert.subtitle?.toString().orEmpty(), app.info.icon, actions,
            actionIcons = alert.actions.take(2).map { a -> if (a.title != null) null else a.icon?.let { icons.load(it, 96, app.info.packageName) } })
        ui.notices.add(n)
        alertNotices[app] = n
        main.postDelayed({
            ui.notices.remove(n)
            if (alertNotices[app] === n) app.alertTimedOut(alert)
        }, duration)
    }

    /** The instrument cluster's session of [nav], if the app has one (FEATURE_CLUSTER). */
    private val clusterConnections = HashMap<String, CarAppConnection>()

    fun clusterConnection(nav: CarAppEntry): CarAppConnection? {
        if (stopped) return null // see connection()
        clusterConnections[nav.id]?.let { return it }
        // Some versions of some apps get no cluster session (AppQuirks.CLUSTER_DISABLED).
        val info = carApps[nav.id]?.takeIf {
            CarAppInfo.CATEGORY_CLUSTER in it.categories && !AppQuirks.CLUSTER_DISABLED.matches(it.packageName, it.versionCode)
        } ?: return null
        return CarAppConnection(context, info, this, cluster = true).also { clusterConnections[nav.id] = it }
    }

    override fun openMicrophone(app: CarAppConnection, sink: (ByteArray, Int, Int) -> Unit, onStopped: () -> Unit): MicHandle? {
        // Binder thread. Car apps stay bound in the background: only one the driver sees (on screen, on the
        // dashboard's map card, in the assistant bar) or the assistant just asked to listen may open the mic.
        if (!app.shown && ui.assistantAppId?.let { connections[it] } !== app) {
            Log.w(TAG, "${app.info.packageName}: microphone refused, not on screen")
            return null
        }
        // The rail's mic and the assistant bar show when an app listens.
        val handle = microphone?.invoke(sink) { main.post { ui.listening = false }; onStopped() } ?: return null
        main.post { ui.listening = true }
        return MicHandle { handle.close(); main.post { ui.listening = false } }
    }

    // ------------------------------------------------------------------ car screen settings

    /** The car's own day/night signal, if it sent one. */
    private var carNight: Boolean? = null
    /** The phone's light sensor's night/day reading, while Settings.nightSource asks for it. */
    private var lightNight: Boolean? = null
    private var lightSensor: LightSensorFeed? = null
    /** Set by [stop]: a settings change queued before it must not start the light sensor again. */
    private var stopped = false
    @Volatile var disconnecting: Boolean = false
    /** The head unit's driver position. */
    var rightHandDrive = false
        set(v) { field = v; applyScreenSettings() }
    /** The status items the head unit draws itself: the bar leaves them out unless a setting says otherwise. */
    var headUnitChrome = CarChrome.NONE
        set(v) { field = v; applyScreenSettings() }

    /** The car's driving signal (parked or not), before the passenger-mode setting. */
    private var carDriving = false

    /** The car says it's moving (true) or parked. */
    fun carDriving(driving: Boolean) {
        carDriving = driving
        applyScreenSettings()
    }

    /** The car is moving by its speed, whatever it says itself: see [net.prototux.aare.car.MovingBySpeed]. */
    private var carMoving = false

    fun carMoving(moving: Boolean) {
        carMoving = moving
        applyScreenSettings()
    }

    /** Whether a speed would change anything: the limits aren't on already, nor lifted by passenger mode. */
    val speedDecidesLimits: Boolean get() = !carDriving && !settings.ignoreDriving

    /** The car's day/night signal changed. */
    fun carNightMode(night: Boolean) {
        carNight = night
        applyScreenSettings()
    }

    /** Applies the theme and bar position settings (also when they change during a drive). */
    private fun applyScreenSettings() {
        updateLightSensor()
        ui.assistantStopStyle = settings.assistantStopStyle
        val night = when (settings.carTheme) {
            Settings.THEME_DARK -> true
            Settings.THEME_LIGHT -> false
            // The light sensor hasn't reported yet (just switched on, or unavailable): fall back
            // to the car's own signal rather than guessing, so the screen doesn't start wrong.
            else -> if (settings.nightSource == Settings.NIGHT_SOURCE_LIGHT_SENSOR) lightNight ?: carNight ?: true else carNight ?: true
        }
        if (ui.night != night) {
            ui.night = night
            configurationChanged()
        }
        val position = settings.railPosition
        // Passenger mode lifts the driving restrictions (keyboard, list lengths, phone screen).
        val restricted = (carDriving || carMoving) && !settings.ignoreDriving
        val changed = ui.drivingRestricted != restricted
        ui.drivingRestricted = restricted
        // A phone assistant shown through the launcher is parked only, like other launched apps.
        if (ui.drivingRestricted) ui.assistantStandalonePkg = null
        // The Cockpit's track pages (timed runs, lap timer, dyno) are parked only too.
        net.prototux.aare.obdapp.ObdApp.trackAllowed = !ui.drivingRestricted
        if (changed) onDrivingRestricted?.invoke()
        ui.theme = CarThemes.byId(settings.carThemeId).forPhone(context).withAccent(settings.carAccent, context)
        ui.layout = CarLayout.byId(settings.carLayoutId)
        ui.textScale = CarTextSize.byId(settings.carTextSize).fontScale
        ui.controlScale = CarControlSize.byId(settings.carControlSize).scale
        ui.darkBar = settings.darkBar
        ui.hideBar = settings.hideBar
        ui.barButtonPosition = settings.barButtonPosition
        // Shown again for good (setting off, or driving): the next time it hides, it starts hidden.
        if (!ui.barHideable) ui.barRevealed = false
        ui.dashboardCards = DashCard.parse(settings.dashboardCards)
        ui.dashboardMapBig = settings.dashboardMapBig
        ui.dashLayouts = DashLayoutStore.fromJson(settings.dashboardLayouts)
        ui.dashboardCustom = settings.dashboardCustom
        ui.dashTakeTurns = settings.dashboardTakeTurns
        ui.dashRotateSeconds = settings.dashboardRotateSeconds
        applyClockFace(settings.clockFace)
        // Driving without Passenger mode: no layout editing.
        // The classic style has no dashboard to edit.
        if (ui.drivingRestricted || ui.layout == CarLayout.CLASSIC) ui.editingLayout = false
        ui.weatherInBar = settings.showWeather
        ui.chrome = CarChrome.shown(settings.carChrome, headUnitChrome)
        ui.railWidgets = RailWidget.parse(settings.railWidgets)
        ui.railApps = settings.railApps
        ui.compactRail = settings.compactRail
        ui.autoHideRail = settings.autoHideRail
        ui.autoHideSeconds = settings.autoHideSeconds
        ui.allPhoneAppsNativeUi = settings.standaloneApps && settings.showAllPhoneApps
        ui.railSpacing = settings.railSpacing
        val wallpaper = settings.wallpaper
        if (wallpaper != ui.wallpaper || (wallpaper == Settings.WALLPAPER_CUSTOM && ui.wallpaperImage == null)) {
            ui.wallpaper = wallpaper
            ui.wallpaperImage = null
            if (wallpaper == Settings.WALLPAPER_CUSTOM) scope.launch {
                ui.wallpaperImage = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching { android.graphics.BitmapFactory.decodeFile(java.io.File(context.filesDir, Settings.WALLPAPER_FILE).path) }.getOrNull()
                }
            }
        }
        ui.railBottom = position == Settings.RAIL_BOTTOM
        ui.driverOnRight = rightHandDrive
        ui.railOnRight = when (position) {
            Settings.RAIL_LEFT -> false
            Settings.RAIL_RIGHT -> true
            else -> rightHandDrive
        }
        ui.splitScreenSetting = settings.splitScreen
        ui.splitShortcuts = settings.splitShortcuts
        if (!settings.floatingBubbleMode) {
            ui.activeFloatingBubblePkg = null
        } else {
            val curFloat = ui.activeFloatingBubblePkg
            if (curFloat != null && !KnownFloatingBubbleApps.isFloatingCandidate(
                    curFloat,
                    settings.floatingBubblePackages,
                    settings.floatingBubbleDisabledPackages,
                    context,
                )
            ) {
                ui.activeFloatingBubblePkg = null
            }
        }
        if (!ui.splitScreenSetting) {
            ui.secondaryAppId = null
            ui.pickingSplitApp = false
            ui.splitReversed = false
            ui.splitResizing = false
            ui.rememberedSplitPrimaryId = null
            ui.rememberedSplitSecondaryId = null
            ui.rememberedSplitReversed = false
            ui.creatingSplitShortcut = false
        }
    }

    private var clockFaceId: String? = null
    private var clockFaceJob: Job? = null

    /** The clock card's style, its design file read off the main thread. */
    private fun applyClockFace(id: String) {
        if (id == clockFaceId) return
        clockFaceId = id
        clockFaceJob?.cancel()
        clockFaceJob = scope.launch { ui.clockFace = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { FaceStore.clock(context, id) } }
    }

    /** The weather for the bar's clock, the weather card, or a clock style or card of the user's that shows it. */
    private fun weatherWanted() = ui.weatherInBar || ui.dashboardUses(DashCard.WEATHER) || FaceNeed.WEATHER in ui.dashboardFaceNeeds()

    /** The calendar for its card, or a clock style or card of the user's that shows the next event. */
    private fun calendarWanted() = ui.dashboardUses(DashCard.CALENDAR) || FaceNeed.CALENDAR in ui.dashboardFaceNeeds()

    /**
     * Starts or stops the phone's light sensor: on only while the colours follow day/night
     * ([Settings.THEME_AUTO]) and [Settings.nightSource] is the light sensor, so a fixed dark or
     * light theme never keeps the sensor awake.
     */
    private fun updateLightSensor() {
        val wanted = !stopped && settings.carTheme == Settings.THEME_AUTO && settings.nightSource == Settings.NIGHT_SOURCE_LIGHT_SENSOR
        if (wanted && lightSensor == null) {
            // Called on the main thread, and never after the feed's stop() (it drops queued callbacks).
            val feed = LightSensorFeed(context) { night -> lightNight = night; applyScreenSettings() }
            // No light sensor on this phone: nothing to start: carNight (or "always dark") still applies.
            if (feed.available) { feed.start(); lightSensor = feed }
        } else if (!wanted && lightSensor != null) {
            lightSensor?.stop()
            lightSensor = null
            lightNight = null
        }
    }

    private val settingsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when (key) {
            "car_theme", "rail_position", "style_theme", "style_layout", "style_accent", "dark_bar", "hide_bar", "bar_button_x", "bar_button_y",
            "dashboard_cards", "dashboard_map_big", "dashboard_layouts", "dashboard_custom", "dashboard_take_turns", "dashboard_rotate_seconds", "clock_face",
            "show_weather", "car_chrome", "ignore_driving",
            "car_text_size", "car_control_size", "night_source", "assistant_stop", "rail_apps", "compact_rail", "auto_hide_rail", "auto_hide_seconds",
            "rail_spacing", "rail_widgets", "split_screen",
            "floating_bubble_mode", "floating_bubble_pkgs", "floating_bubble_disabled_pkgs" -> main.post { applyScreenSettings() }
            "wallpaper" -> main.post { ui.wallpaper = ""; applyScreenSettings() }
            "default_nav_app" -> main.post {
                val navCandidates = ui.apps.filter { it.isNavigation && it.id !in finished }
                val chosen = resolveConfiguredNavApp(navCandidates, settings.defaultNavApp, settings.lastNavApp)
                ui.activeNavAppId = chosen?.id
                if (chosen?.kind == CarAppKind.NAVIGATION) {
                    connection(chosen.id)?.connect()
                }
            }
            // Apps shown, hidden or pinned from the phone: update the car's app list now.
            "hidden_apps", "phone_screen", "assistant_pkg", "app_order", "pinned_apps", "standalone_driving_rules",
            "standalone_apps", "show_all_phone_apps", "standalone_app_pkgs", "browser", "car_data_app", "videos", "split_shortcuts" -> main.post {
                ui.splitShortcuts = settings.splitShortcuts
                refreshApps()
            }
        }
    }

    // ------------------------------------------------------------------ apps

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            AppListCache.invalidate(context)
            refreshApps(forceRescan = true)
        }
    }

    /** A calendar app's icon shows today's date (dynamicCalendarIcon): redrawn when the clock or the time zone changes. */
    private val dateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            AppListCache.invalidate(context)
            refreshApps(forceRescan = true)
            scheduleMidnightRefresh()
        }
    }

    private var midnightRefresh: Job? = null

    /** Redraws the app list just after every midnight, for as long as the car is connected. */
    private fun scheduleMidnightRefresh() {
        midnightRefresh?.cancel()
        midnightRefresh = scope.launch {
            while (true) {
                delay(msUntilNextDay(System.currentTimeMillis()))
                AppListCache.invalidate(context)
                refreshApps(forceRescan = true)
            }
        }
    }

    fun start() {
        running += this
        // Messages, directions and now playing all need the listener bound: make sure it is.
        CarNotificationListener.rebind(context)
        applyScreenSettings()
        settings.registerListener(settingsListener)
        refreshApps()
        context.registerReceiver(packageReceiver, IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED); addAction(Intent.ACTION_PACKAGE_REMOVED); addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        })
        context.registerReceiver(dateReceiver, IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED); addAction(Intent.ACTION_TIME_CHANGED); addAction(Intent.ACTION_TIMEZONE_CHANGED)
        })
        scheduleMidnightRefresh()
        scope.launch { media.apps.collectLatest { refreshApps() } }
        scope.launch { watchCalls() }
        // Parked-only launched apps stay paused while driving (not in passenger mode), on screen or not.
        scope.launch {
            snapshotFlow { if (ui.drivingRestricted) parkedOnlyPackages() else emptySet() }
                .collect { playbackGuard.keepPaused(it) }
        }
        scope.launch { watchDashboardInfo() }
        // The user's cards: read once, then followed as they're imported or deleted on the phone.
        scope.launch {
            FaceStore.load(context)
            FaceStore.own.collect { all -> ui.faces = all.mapNotNull { f -> f.spec?.let { f.id to it } }.toMap() }
        }
        startHome()
        scope.launch {
            CarNotificationListener.guidance.collect { g ->
                // A navigation app hosted on the car screen shows its own guidance.
                val shown = g?.takeUnless { p -> ui.apps.any { it.kind == CarAppKind.NAVIGATION && it.packageName == p.packageName } }
                ui.phoneGuidance = shown
                if (shown != null) {
                    ui.activeStandaloneNavPkg = shown.packageName
                }
                onPhoneGuidance?.invoke(shown)
            }
        }
        scope.launch { watchStandaloneNavigation() }
        scope.launch {
            media.queue.collect { q -> ui.mediaQueue = q.map { QueueTrack(it.id, it.title, it.subtitle, it.current) } }
        }
        scope.launch {
            media.playback.collectLatest { p ->
                val resolvedId = p?.let { pb ->
                    val currentActive = ui.app(ui.activeMediaAppId)
                    if (currentActive != null && currentActive.packageName == pb.packageName) {
                        currentActive.id
                    } else {
                        val preferredId = if (settings.standaloneApps && settings.showAllPhoneApps) {
                            standaloneId(pb.packageName)
                        } else {
                            mediaId(pb.packageName)
                        }
                        ui.app(preferredId)?.id ?: ui.apps.firstOrNull { it.packageName == pb.packageName }?.id ?: mediaId(pb.packageName)
                    }
                }
                ui.nowPlaying = p?.let {
                    NowPlaying(resolvedId ?: mediaId(it.packageName), it.title, listOf(it.artist, it.album).filter { s -> s.isNotBlank() }.joinToString(" · "),
                        it.art, it.playing, it.positionMs, it.durationMs, it.sampledAtMs)
                }
                if (p != null && resolvedId != null && (ui.activeMediaAppId == null || p.playing)) {
                    ui.activeMediaAppId = resolvedId
                }
            }
        }
    }

    private var navProbeLauncher: AppLauncher? = null

    /**
     * Detects active turn-by-turn navigation for Google Maps / active standalone navigation apps
     * even when Notification Listener access has not been granted on the phone.
     */
    private suspend fun watchStandaloneNavigation() {
        while (!stopped) {
            val guidancePkg = ui.phoneGuidance?.packageName
            if (guidancePkg != null) {
                if (ui.activeStandaloneNavPkg != guidancePkg) ui.activeStandaloneNavPkg = guidancePkg
                delay(2_000)
                continue
            }
            if (ui.screen != CarScreen.Dashboard || !AppLauncher.available(context)) {
                delay(2_000)
                continue
            }
            val candidates = buildList {
                add("com.google.android.apps.maps")
                ui.app(ui.activeNavAppId)?.takeIf {
                    it.kind == CarAppKind.STANDALONE || it.kind == CarAppKind.CAR_DRIVING_NAV
                }?.packageName?.let { add(it) }
            }.distinct()
            val detected = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val probe = navProbeLauncher ?: AppLauncher(context.applicationContext, key = "dash_nav_probe").also { navProbeLauncher = it }
                if (!probe.connect()) return@withContext null
                candidates.firstOrNull { pkg -> probe.isNavigationActive(pkg) }
            }
            if (ui.phoneGuidance == null && ui.activeStandaloneNavPkg != detected) {
                ui.activeStandaloneNavPkg = detected
            }
            delay(2_500)
        }
    }

    /** Packages that were opened or played during this car session, for stopping lingering audio on disconnect. */
    fun activeSessionPackages(): Set<String> = buildSet {
        val selfPkg = context.packageName
        fun addPkg(pkg: String?) {
            if (!pkg.isNullOrBlank() && pkg != selfPkg) add(pkg)
        }
        (ui.screen as? CarScreen.App)?.appId?.let { addPkg(ui.app(it)?.packageName) }
        ui.secondaryAppId?.let { addPkg(ui.app(it)?.packageName) }
        ui.rememberedSplitPrimaryId?.let { addPkg(ui.app(it)?.packageName) }
        ui.rememberedSplitSecondaryId?.let { addPkg(ui.app(it)?.packageName) }
        ui.activeMediaAppId?.let { addPkg(ui.app(it)?.packageName) }
        ui.nowPlaying?.let { addPkg(ui.app(it.appId)?.packageName) }
        addPkg(ui.activeFloatingBubblePkg)
        ui.recentAppIds.forEach { id -> addPkg(ui.app(id)?.packageName) }
    }

    fun stop() {
        stopped = true
        disconnecting = true
        ui.activeFloatingBubblePkg = null
        running.remove(this)
        phoneAssistant.disconnect()
        HomeHub.stop(this)
        runCatching { context.unregisterReceiver(packageReceiver) }
        runCatching { context.unregisterReceiver(dateReceiver) }
        midnightRefresh?.cancel()
        midnightRefresh = null
        settings.unregisterListener(settingsListener)
        playbackGuard.release()
        lightSensor?.stop()
        lightSensor = null
        connections.values.forEach { it.release() }
        connections.clear()
        finished.clear()
        clusterConnections.values.forEach { it.release() }
        clusterConnections.clear()
        navProbeLauncher?.let { probe ->
            navProbeLauncher = null
            Thread { probe.release() }.apply { isDaemon = true }.start()
        }
        if (ownsMedia) media.release()
    }

    private val playbackGuard = StandalonePlaybackGuard(context)

    /**
     * The launched apps whose rule pauses them while driving. Not one that is also a hosted media app:
     * its sound is allowed while driving, through the car's media screen.
     */
    private fun parkedOnlyPackages(): Set<String> {
        val rules = settings.standaloneDrivingRules
        val hostedMedia = ui.apps.filter { it.kind == CarAppKind.MEDIA }.mapTo(HashSet()) { it.packageName }
        return ui.apps.filter {
            it.kind == CarAppKind.STANDALONE && it.packageName !in hostedMedia &&
                standaloneDisplay(rules[it.packageName], drivingRestricted = true, navigation = it.isNavigation) == StandaloneDisplay.PAUSED
        }.mapTo(HashSet()) { it.packageName }
    }

    /** Rescans or re-applies cached car apps and phone apps instantly when warm in [AppListCache]. */
    fun refreshApps(forceRescan: Boolean = false) {
        if (!forceRescan) {
            val cached = AppListCache.peek(context)
            if (cached != null) {
                val phone = if (settings.standaloneApps) cached.launchablePhoneApps else emptyList()
                applyApps(cached.carApps, cached.projectedNavApps, cached.messagingApps, phone)
                return
            }
        }
        scope.launch {
            val snapshot = AppListCache.getOrLoad(context, forceRefresh = forceRescan)
            val phone = if (settings.standaloneApps) snapshot.launchablePhoneApps else emptyList()
            applyApps(snapshot.carApps, snapshot.projectedNavApps, snapshot.messagingApps, phone)
        }
    }

    private fun applyApps(
        found: List<CarAppInfo>,
        projectedNav: List<PhoneApp>,
        messaging: List<PhoneApp>,
        launchablePhoneApps: List<PhoneApp>,
    ) {
        val hidden = settings.hiddenApps
        val assistantPkg = assistantPackage()
        val preferPhoneUi = settings.standaloneApps && settings.showAllPhoneApps
        val standaloneCandidatePkgs: Set<String> = when {
            !settings.standaloneApps -> emptySet()
            settings.showAllPhoneApps -> launchablePhoneApps.mapTo(HashSet()) { it.packageName }
            else -> settings.standaloneAppPackages
        }

        carApps.clear()
        val entries = ArrayList<CarAppEntry>()
        val aaAddedPackages = HashSet<String>()
        val baseLabelByPkg = HashMap<String, String>()

        // 1. Register Android Auto interfaces (CarAppService, MediaBrowserService, Messaging)
        // as independent Android Auto icons alongside normal phone icons!
        for (app in found) {
            val id = carId(app)
            carApps[id] = app
            if (app.packageName in hidden || id in hidden) continue
            val kind = when {
                app.isNavigation -> CarAppKind.NAVIGATION
                app.packageName == assistantPkg -> CarAppKind.ASSISTANT
                else -> CarAppKind.TEMPLATED
            }
            if (!inAppList(app.packageName, kind, hidden)) continue
            val dual = app.packageName in standaloneCandidatePkgs && standaloneId(app.packageName) !in hidden
            baseLabelByPkg.putIfAbsent(app.packageName, app.label)
            val label = if (dual) context.getString(R.string.app_label_android_auto_format, app.label) else app.label
            entries += CarAppEntry(id, app.packageName, label, app.icon, kind, hasDualEntry = dual)
            aaAddedPackages += app.packageName
        }

        // 1b. Projected navigation apps (e.g. Google Maps `GmmCarProjectionService` which does not use CarAppService):
        // expose an independent `(AA)` Car Driving HUD icon alongside the normal phone Maps icon!
        for (p in projectedNav) {
            val id = carDrivingId(p.packageName)
            if (p.packageName in hidden || id in hidden || p.packageName in aaAddedPackages) continue
            val dual = p.packageName in standaloneCandidatePkgs && standaloneId(p.packageName) !in hidden
            baseLabelByPkg.putIfAbsent(p.packageName, p.label)
            val label = if (dual) context.getString(R.string.app_label_android_auto_format, p.label) else p.label
            entries += CarAppEntry(
                id = id,
                packageName = p.packageName,
                label = label,
                icon = p.icon,
                kind = CarAppKind.CAR_DRIVING_NAV,
                isNavigation = true,
                hasDualEntry = dual,
            )
            aaAddedPackages += p.packageName
        }

        val messagingOnly = AndroidAutoApps.messagingOnly(messaging)
        for (m in media.apps.value) {
            val id = mediaId(m.packageName)
            if (!inAppList(m.packageName, CarAppKind.MEDIA, hidden) || id in hidden || m.packageName in messagingOnly || m.packageName in aaAddedPackages) continue
            val dual = m.packageName in standaloneCandidatePkgs && standaloneId(m.packageName) !in hidden
            baseLabelByPkg.putIfAbsent(m.packageName, m.label)
            val label = if (dual) context.getString(R.string.app_label_android_auto_format, m.label) else m.label
            entries += CarAppEntry(id, m.packageName, label, m.icon, CarAppKind.MEDIA, hasDualEntry = dual)
            aaAddedPackages += m.packageName
        }

        // Built in: calls, the car-side settings and notifications.
        entries += CarAppEntry(PHONE_ID, context.packageName, context.getString(R.string.setup_app_entry_phone), builtinIcon(R.drawable.ic_car_phone), CarAppKind.PHONE)
        entries += CarAppEntry(SETTINGS_ID, context.packageName, context.getString(R.string.setup_app_entry_settings), builtinIcon(R.drawable.ic_car_settings), CarAppKind.SETTINGS)
        entries += CarAppEntry(NOTIFICATIONS_ID, context.packageName, context.getString(R.string.setup_app_entry_notifications), builtinIcon(R.drawable.ic_car_notifications), CarAppKind.NOTIFICATIONS)
        if (settings.phoneScreen && phoneScreenAllowed) {
            entries += CarAppEntry(PHONE_SCREEN_ID, context.packageName, context.getString(R.string.phone_section_title), builtinIcon(R.drawable.ic_phone_screen), CarAppKind.PHONE_SCREEN)
        }
        for (m in messaging) {
            val id = messagingId(m.packageName)
            if (!inAppList(m.packageName, CarAppKind.MESSAGING, hidden) || id in hidden || m.packageName in aaAddedPackages) continue
            val dual = m.packageName in standaloneCandidatePkgs && standaloneId(m.packageName) !in hidden
            baseLabelByPkg.putIfAbsent(m.packageName, m.label)
            val label = if (dual) context.getString(R.string.app_label_android_auto_format, m.label) else m.label
            entries += CarAppEntry(id, m.packageName, label, m.icon, CarAppKind.MESSAGING, hasDualEntry = dual)
            aaAddedPackages += m.packageName
        }

        // 2. Register normal phone apps (`CarAppKind.STANDALONE` — native phone UI) independently:
        if (settings.standaloneApps) {
            val rules = settings.standaloneDrivingRules
            val showAll = settings.showAllPhoneApps
            val explicitPackages = settings.standaloneAppPackages
            val byPkg = launchablePhoneApps.associateBy { it.packageName }

            if (showAll) {
                for (p in launchablePhoneApps) {
                    val pkg = p.packageName
                    if (pkg in hidden || standaloneId(pkg) in hidden) continue
                    baseLabelByPkg[pkg] = p.label
                    val navApp = isNavigationApp(pkg, p.category)
                    val isNav = isStandaloneNavigation(
                        rules[pkg] ?: if (navApp) net.prototux.aare.launch.StandaloneDrivingRule.NAVIGATION else null,
                        navApp,
                    )
                    entries += CarAppEntry(
                        id = standaloneId(pkg),
                        packageName = pkg,
                        label = p.label,
                        icon = p.icon,
                        kind = CarAppKind.STANDALONE,
                        isNavigation = isNav,
                        hasDualEntry = pkg in aaAddedPackages,
                    )
                }
            } else {
                for (pkg in explicitPackages) {
                    if (pkg in hidden || standaloneId(pkg) in hidden) continue
                    val cached = byPkg[pkg]
                    val info = if (cached == null) {
                        runCatching { context.packageManager.getApplicationInfo(pkg, 0) }.getOrNull()
                    } else null
                    if (cached == null && info == null) continue
                    val label = cached?.label ?: context.packageManager.getApplicationLabel(info!!).toString()
                    baseLabelByPkg[pkg] = label
                    val category = cached?.category ?: info!!.category
                    val icon = cached?.icon
                        ?: dynamicCalendarIcon(context, pkg, 128)
                        ?: runCatching { context.packageManager.getApplicationIcon(info!!).toBitmap(128, 128) }.getOrNull()
                    val navApp = isNavigationApp(pkg, category)
                    val isNav = isStandaloneNavigation(
                        rules[pkg] ?: if (navApp) net.prototux.aare.launch.StandaloneDrivingRule.NAVIGATION else null,
                        navApp,
                    )
                    entries += CarAppEntry(
                        id = standaloneId(pkg),
                        packageName = pkg,
                        label = label,
                        icon = icon,
                        kind = CarAppKind.STANDALONE,
                        isNavigation = isNav,
                        hasDualEntry = pkg in aaAddedPackages,
                    )
                }
            }
        }
        if (settings.browser) {
            entries += CarAppEntry(BROWSER_ID, context.packageName, context.getString(R.string.browser_app_label), builtinIcon(R.drawable.ic_car_browser), CarAppKind.BROWSER)
        }
        if (HomeHub.config.value.hasContent) {
            entries += CarAppEntry(HOME_ID, context.packageName, context.getString(R.string.home_app_label), builtinIcon(R.drawable.ic_car_home), CarAppKind.HOME)
        }
        // The OBD2 app: only with the adapter setting on, so turning that off removes it all.
        if (settings.obdAdapter) {
            entries += CarAppEntry(OBD_ID, context.packageName, context.getString(R.string.obd_app_label), builtinIcon(R.drawable.ic_car_obd), CarAppKind.OBD)
        }
        if (settings.carDataApp) {
            entries += CarAppEntry(CAR_DATA_ID, context.packageName, context.getString(R.string.car_data_app_label), builtinIcon(R.drawable.ic_car_data), CarAppKind.CAR_DATA)
        }
        if (settings.videos) {
            entries += CarAppEntry(VIDEOS_ID, context.packageName, context.getString(R.string.videos_app_label), builtinIcon(R.drawable.ic_car_videos), CarAppKind.VIDEOS)
        }

        // 3. Register 1-tap Split-Screen Pair Shortcuts (pre-seeded with Google Maps (phone) + YouTube (phone)):
        val configuredSplitShortcuts = settings.splitShortcuts
        ui.splitShortcuts = configuredSplitShortcuts
        if (settings.splitScreen) {
            for (sc in configuredSplitShortcuts) {
                if (sc.entryId in hidden) continue
                val firstEntry = resolveSplitEndpoint(sc.primaryKey, entries) ?: continue
                val secondEntry = resolveSplitEndpoint(sc.secondaryKey, entries)?.takeIf { it.id != firstEntry.id } ?: continue
                val shortcutLabel = sc.customLabel.ifBlank { "${firstEntry.label} + ${secondEntry.label}" }
                val compositeIcon = composeSplitPairBitmap(
                    firstIcon = firstEntry.icon,
                    secondIcon = secondEntry.icon,
                    firstLabel = firstEntry.label,
                    secondLabel = secondEntry.label,
                    sizePx = 128,
                )
                entries += CarAppEntry(
                    id = sc.entryId,
                    packageName = context.packageName,
                    label = shortcutLabel,
                    icon = compositeIcon,
                    kind = CarAppKind.SPLIT_PAIR,
                    splitPrimaryId = firstEntry.id,
                    splitSecondaryId = secondEntry.id,
                    splitShortcutRatio = sc.ratio.coerceIn(0.22f, 0.78f),
                )
            }
        }

        // Sort pinned apps to the very top (in pin order), then user's custom order, then base app name
        // (placing the normal icon first and the AA icon right next to it).
        val pinnedKeys = settings.pinnedApps
        val selfPkg = context.packageName
        val order = settings.appOrder.withIndex().associate { (i, k) -> k to i }
        val sortedEntries = entries.map { e ->
            val rank = pinRankOf(e, pinnedKeys, selfPkg)
            if (rank != Int.MAX_VALUE) {
                CarAppEntry(
                    id = e.id,
                    packageName = e.packageName,
                    label = e.label,
                    icon = e.icon,
                    kind = e.kind,
                    isNavigation = e.isNavigation,
                    hasDualEntry = e.hasDualEntry,
                    isPinned = true,
                    splitPrimaryId = e.splitPrimaryId,
                    splitSecondaryId = e.splitSecondaryId,
                    splitShortcutRatio = e.splitShortcutRatio,
                )
            } else {
                e
            }
        }.sortedWith(
            compareBy<CarAppEntry>(
                { pinRankOf(it, pinnedKeys, selfPkg) },
                { order[it.id] ?: order[orderKey(it)] ?: Int.MAX_VALUE },
                { if (it.kind == CarAppKind.SPLIT_PAIR) 0 else 1 },
                { (baseLabelByPkg[it.packageName] ?: it.label).lowercase() },
                { if (it.kind == CarAppKind.STANDALONE) 0 else 1 },
            ),
        ).toMutableList()
        // Not an app, so outside the user's order: always last, like Android Auto's "Exit".
        if (exitToCar != null) {
            sortedEntries += CarAppEntry(EXIT_ID, context.packageName, exitLabel ?: context.getString(R.string.dash_menu_exit_to_car),
                builtinIcon(R.drawable.ic_car_exit), CarAppKind.EXIT)
        }
        ui.apps.clear()
        ui.apps.addAll(sortedEntries)
        ui.allPhoneAppsNativeUi = preferPhoneUi
        // Clear stale active navigation / media app ids if they no longer exist in the current mode's app list
        if (ui.app(ui.activeNavAppId)?.isNavigation != true) ui.activeNavAppId = null
        if (ui.app(ui.activeMediaAppId) == null) ui.activeMediaAppId = null
        ui.launcherHidden = launcherHiddenIds(hidden)
        // Resolve the configured navigation app (defaults to Google Maps unless changed in Settings).
        val navCandidates = sortedEntries.filter { it.isNavigation && it.id !in finished }
        ui.activeNavAppId = resolveConfiguredNavApp(
            navApps = navCandidates,
            configuredNav = settings.defaultNavApp,
            lastNav = settings.lastNavApp,
        )?.id
        if (ui.activeMediaAppId == null) {
            val savedMedia = settings.lastMediaApp
            val mediaPackages = media.apps.value.mapTo(HashSet()) { it.packageName }
            val mediaEntries = sortedEntries.filter {
                it.kind == CarAppKind.MEDIA || (preferPhoneUi && it.kind == CarAppKind.STANDALONE && it.packageName in mediaPackages)
            }.sortedBy { it.kind != CarAppKind.MEDIA }
            val lastPicked = sortedEntries.firstOrNull { it.id == savedMedia && it.kind != CarAppKind.EXIT }
                ?: mediaEntries.firstOrNull { it.packageName == savedMedia }
            val fallback = if (lastPicked == null && savedMedia == null && media.playback.value == null)
                pickDefaultMediaApp(mediaEntries.map { it.packageName }.distinct())?.let { pkg -> mediaEntries.firstOrNull { it.packageName == pkg } }
            else null
            val chosen = lastPicked ?: fallback
            ui.activeMediaAppId = chosen?.id
            if (chosen != null && media.playback.value == null) {
                media.selectPackage(chosen.packageName, pauseOtherPlaying = false)
            }
        }
    }

    /** The weather (every 30 minutes) and the next calendar event (every 5), for the rail and the dashboard. */
    private suspend fun watchDashboardInfo() {
        var lastWeather = 0L
        while (true) {
            val now = System.currentTimeMillis()
            // For the bar's clock or the dashboard's weather card.
            if (!weatherWanted()) ui.weather = null
            else if (now - lastWeather > 30 * 60_000) {
                val where = carLocation ?: DashboardInfo.phoneLocation(context)
                if (where != null) {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { DashboardInfo.weather(where) }?.let { ui.weather = it; lastWeather = now }
                }
            }
            ui.nextEvents = if (calendarWanted())
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { DashboardInfo.nextEvents(context, settings.calendarAgendaCount) } else emptyList()
            // Nothing in the next 12 hours: a week ahead, for a card kept on screen when empty. An
            // agenda (more than one event) already looks a week ahead.
            ui.laterEvents = if (ui.nextEvents.isNotEmpty() || settings.calendarAgendaCount > 1 || !ui.dashboardUses(DashCard.CALENDAR)) emptyList()
                else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { DashboardInfo.nextEvents(context, 1, weekAhead = true) }
            // Every 5 minutes, or sooner when a layout starts (or stops) showing the weather or the calendar.
            val uses = { weatherWanted() to calendarWanted() }
            val before = uses()
            kotlinx.coroutines.withTimeoutOrNull(5 * 60_000L) {
                androidx.compose.runtime.snapshotFlow(uses).first { it != before }
            }
        }
    }

    // ------------------------------------------------------------------ home actions

    /** The smart-home buttons and values: the hub's state on the car's UI, the Home app shown while there are any. */
    private fun startHome() {
        HomeHub.start(context, this, primary, { carLocation ?: DashboardInfo.phoneLocation(context) }, ::homeArrival)
        scope.launch {
            var hadContent = HomeHub.config.value.hasContent
            combine(HomeHub.config, HomeHub.values, HomeHub.running) { c, v, r -> Triple(c, v, r) }.collect { (c, values, busy) ->
                ui.home = if (!c.enabled) HomeUi() else HomeUi(
                    buttons = c.actions.map { HomeButton(it.id, it.name.ifBlank { "?" }, it.confirm, it.onCard, it.id in busy) },
                    tiles = c.tiles.map { t -> values[t.id].let { HomeTileUi(t.id, t.name, it?.text, t.unit, it?.failed == true) } },
                )
                if (c.hasContent != hadContent) { hadContent = c.hasContent; refreshApps() }
            }
        }
    }

    private fun runHome(action: HomeAction) {
        scope.launch {
            val error = HomeHub.run(action)
            if (error == null) notice(action.name, context.getString(R.string.home_action_done), durationMs = 2_500)
            else notice(action.name, context.getString(R.string.home_action_failed, HomeHub.reason(context, error)))
        }
    }

    /**
     * The car arrived at an action's place: always ask, whatever the action's own "Ask first". A
     * position can be wrong (a fix near home on the way past, a neighbour's street), and nobody is
     * looking at the screen when it fires, so a door or a gate never opens without one tap.
     */
    private fun homeArrival(action: HomeAction) {
        notice(context.getString(R.string.home_arrival_title), context.getString(R.string.home_confirm_question, action.name), durationMs = 30_000,
            actions = listOf(context.getString(R.string.home_confirm_run) to { runHome(action) }))
    }

    /** Navigates to [place] in the car's navigation app (geo: query), or false without one. */
    fun navigateTo(place: String): Boolean {
        val nav = ui.app(ui.activeNavAppId) ?: ui.apps.firstOrNull { it.isNavigation } ?: return false
        if (nav.kind == CarAppKind.CAR_DRIVING_NAV) {
            viewStandalone(nav, "google.navigation:q=${android.net.Uri.encode(place)}&mode=d")
            return true
        }
        val uri = geoQueryUri(place)
        if (nav.kind == CarAppKind.STANDALONE) {
            viewStandalone(nav, uri)
            return true
        }
        val conn = connection(nav.id) ?: return false
        conn.connect(Intent(CarContext.ACTION_NAVIGATE).setData(android.net.Uri.parse(uri)))
        ui.activeNavAppId = nav.id
        showApp(nav.id)
        return true
    }

    /**
     * Tells the driver the place asked for was opened in no navigation app: there is none, or the
     * launched phone app that is the car's did not take it (see StandaloneAppScreen).
     */
    fun noticeNoNavigation() =
        notice(context.getString(R.string.notif_navigation_title), context.getString(R.string.notif_navigation_no_app_text))

    /** A launched navigation app on screen didn't take the place it was sent. */
    fun noticeDestinationNotOpened() =
        notice(context.getString(R.string.notif_navigation_title), context.getString(R.string.notif_navigation_not_opened_text))

    /**
     * URIs (geo: places) waiting for a launched phone app, by package: its screen opens them on the
     * app's display once it's up (see StandaloneAppScreen). Main thread.
     */
    val standaloneViews = mutableStateMapOf<String, String>()

    /** Opens the launched phone app [entry] full screen and has it open [uri] there. */
    private fun viewStandalone(entry: CarAppEntry, uri: String) {
        standaloneViews[entry.packageName] = uri
        ui.activeNavAppId = entry.id
        ui.screen = CarScreen.App(entry.id)
    }

    /** Phone calls for the car's call card: polled, as no telephony listener needs fewer permissions. */
    private suspend fun watchCalls() {
        var since = 0L
        var last = TelephonyManager.CALL_STATE_IDLE
        while (true) {
            val state = Calls.state(context)
            if (state != last) { since = System.currentTimeMillis(); last = state }
            val name = CarNotificationListener.caller.value
            val call = when (state) {
                TelephonyManager.CALL_STATE_RINGING -> CarCall(ringing = true, name = name ?: context.getString(R.string.phone_incoming_call), sinceMs = since)
                TelephonyManager.CALL_STATE_OFFHOOK -> CarCall(ringing = false, name = name ?: context.getString(R.string.phone_call_fallback_name), sinceMs = since)
                else -> null
            }
            if (call != ui.call) ui.call = call
            kotlinx.coroutines.delay(if (state == TelephonyManager.CALL_STATE_IDLE) 1_500 else 500)
        }
    }

    /** Starts the last media app playing again (the "resume music" setting). */
    fun resumeMedia() {
        scope.launch {
            // The app list and the media apps come in asynchronously: give them a moment.
            kotlinx.coroutines.delay(1_500)
            val savedMedia = settings.lastMediaApp ?: return@launch
            val savedPkg = savedMedia.substringAfter(':')
            val app = media.apps.value.firstOrNull { it.packageName == savedMedia || it.packageName == savedPkg } ?: return@launch
            media.select(app)
            // A play before the app is connected is dropped (playPause then only connects).
            val waitMs = 10_000L
            if (!media.awaitConnection(waitMs)) {
                val line = "resume music: ${app.label} wasn't ready, not playing (waited up to ${waitMs / 1_000} s)"
                Log.w(TAG, line)
                DiagLog.add(line)
                return@launch
            }
            if (media.playback.value?.playWanted != true) media.playPause()
        }
    }

    /** How [Settings.appOrder] names an entry: its package, or its id for AARE's own apps. */
    private fun orderKey(e: CarAppEntry) = e.orderKey(context.packageName)

    private fun builtinIcon(res: Int) = ContextCompat.getDrawable(context, res)?.toBitmap(128, 128)

    /** Packages of the navigation apps hosted on the car screen. */
    fun navigationPackages(): Set<String> = carApps.values.filter { it.isNavigation }.mapTo(HashSet()) { it.packageName }

    /** The connection for a car app entry, created on first use. */
    fun connection(id: String): CarAppConnection? {
        // The car has gone: the screen, still drawn for a moment, can ask for its map again. A
        // connection made now is never released, and kept the app (and its GPS) running for hours.
        if (stopped) { DiagLog.add("car apps: $id asked for after the car left; not started"); return null }
        finished.remove(id)
        connections[id]?.let { return it }
        val info = carApps[id] ?: return null
        return CarAppConnection(context, info, this).also { connections[id] = it }
    }

    /** The connection the car screen draws: like [connection], but doesn't start an app that finished itself again. */
    private fun shownConnection(id: String): CarAppConnection? = if (id in finished) connections[id] else connection(id)

    private fun navConnection(): CarAppConnection? {
        val id = ui.activeNavAppId ?: ui.apps.firstOrNull { it.kind == CarAppKind.NAVIGATION }?.id ?: return null
        ui.activeNavAppId = id
        return connection(id)
    }

    private fun idOf(conn: CarAppConnection): String? = connections.entries.firstOrNull { it.value === conn }?.key

    private fun show(conn: CarAppConnection) {
        idOf(conn)?.let(::showApp)
    }

    fun acquireVisible(conn: CarAppConnection) {
        val n = (visibleCount[conn] ?: 0) + 1
        visibleCount[conn] = n
        if (n == 1) conn.setVisible(true)
    }

    fun releaseVisible(conn: CarAppConnection) {
        val n = (visibleCount[conn] ?: 1) - 1
        if (n <= 0) {
            visibleCount.remove(conn)
            // Let the other copy (dashboard card ↔ full screen) take over before stopping the app.
            main.postDelayed({ if ((visibleCount[conn] ?: 0) == 0) conn.setVisible(false) }, 500)
        } else visibleCount[conn] = n
    }

    /** Pushes the car's GPS ([location]) and/or compass ([compass]) to subscribed apps. Any thread. */
    fun carSensorsChanged(location: Boolean, compass: Boolean) =
        main.post { connections.values.forEach { it.carSensorsChanged(location, compass) } }

    /** Night mode or screen size changed: tell running apps. */
    fun configurationChanged() {
        connections.values.forEach { it.configurationChanged() }
        clusterConnections.values.forEach { it.configurationChanged() }
    }

    // ------------------------------------------------------------------ notices

    /** Notice keys (LazyColumn keys): two notices in the same millisecond must not collide. */
    private var noticeSeq = 0L

    /** Opens [packageName]'s app on the car screen, as a tap on its message does; null if the car screen has none. */
    fun opener(packageName: String): (() -> Unit)? {
        val id = messageApp(ui.apps, packageName)?.id ?: return null
        // Looked up again at the tap: the message outlives a refresh of the app list.
        return { ui.app(id)?.let(actions::openApp) }
    }

    /** Keeps a notification (a message) for the notification centre. */
    fun remember(title: String, text: String, icon: Bitmap?, actions: List<Pair<String, () -> Unit>>, source: String? = null, open: (() -> Unit)? = null) {
        ui.history.add(0, CarNotice("h${++noticeSeq}", title, text, icon, actions, message = source != null, source = source, open = open))
        while (ui.history.size > HISTORY_MAX) ui.history.removeAt(ui.history.lastIndex)
        if ((ui.screen as? CarScreen.App)?.appId != NOTIFICATIONS_ID) ui.unseen++
    }

    /** The phone notification [source] was read or removed: drop its entries from the notification centre. */
    fun forget(source: String) {
        ui.unseen = unseenAfterForget(ui.history.map { it.source }, ui.unseen, source)
        ui.history.removeAll { it.source == source }
        // Its banner too, if still up.
        ui.notices.removeAll { it.source == source }
    }

    fun notice(title: String, text: String, icon: Bitmap? = null, durationMs: Long = 4_000, actions: List<Pair<String, () -> Unit>> = emptyList(), message: Boolean = false, source: String? = null, open: (() -> Unit)? = null) {
        val n = CarNotice("n${++noticeSeq}", title, text, icon, actions, message = message, source = source, open = open)
        ui.notices.add(n)
        main.postDelayed({ ui.notices.remove(n) }, durationMs)
    }

    // ------------------------------------------------------------------ actions from the car UI

    private fun isFloatingCapableEntry(entry: CarAppEntry): Boolean {
        if (entry.kind != CarAppKind.STANDALONE &&
            entry.kind != CarAppKind.CAR_DRIVING_NAV &&
            entry.kind != CarAppKind.NAVIGATION &&
            entry.kind != CarAppKind.MEDIA
        ) {
            return false
        }
        return KnownFloatingBubbleApps.isFloatingCandidate(
            entry.packageName,
            settings.floatingBubblePackages,
            settings.floatingBubbleDisabledPackages,
            context,
        )
    }

    /**
     * Activates Floating/PiP bubble mode whenever a floating/PiP-capable app was open on screen
     * and the user navigates away to ANY other Car OS screen (Home Dashboard, App Grid Launcher,
     * another App on the Dock/Launcher, Car Settings, Notifications, Phone, or another Split Pair)
     * where that package is no longer foregrounded.
     */
    private fun maybeActivateFloatingBubbleBeforeTransition(nextForegroundIds: Set<String> = emptySet()) {
        if (!settings.floatingBubbleMode || !AppLauncher.available(context)) return
        val nextPkgs = nextForegroundIds.mapNotNull { ui.app(it)?.packageName }.toSet()
        val activePrimary = (ui.screen as? CarScreen.App)?.appId
        val activeSecondary = ui.secondaryAppId
        val leavingFloatingApp = listOfNotNull(activePrimary, activeSecondary)
            .mapNotNull(ui::app)
            .firstOrNull { entry ->
                entry.packageName !in nextPkgs && isFloatingCapableEntry(entry)
            }
        if (leavingFloatingApp != null) {
            ui.activeFloatingBubblePkg = leavingFloatingApp.packageName
        }
    }

    /**
     * Puts [appId] on screen without it ever being in both panes: an app already beside the main
     * one (the phone during a call, say) just takes the focus there (see [openInPanes]).
     */
    private fun showApp(appId: String) {
        val canSecondary = ui.app(appId)?.let { canOpenBeside(it.kind) } == true
        val panes = openInPanes(
            appId = appId,
            primary = (ui.screen as? CarScreen.App)?.appId,
            secondary = ui.secondaryAppId,
            focused = ui.focusedPane,
            canTakeSecondary = canSecondary,
        )
        maybeActivateFloatingBubbleBeforeTransition(setOfNotNull(panes.primary, panes.secondary))
        ui.pickingSplitApp = false
        ui.creatingSplitShortcut = false
        if (panes.secondary == null) {
            ui.splitReversed = false
            ui.rememberedSplitPrimaryId = null
            ui.rememberedSplitSecondaryId = null
            ui.rememberedSplitReversed = false
        } else {
            ui.rememberedSplitPrimaryId = panes.primary
            ui.rememberedSplitSecondaryId = panes.secondary
            ui.rememberedSplitReversed = ui.splitReversed
        }
        ui.screen = CarScreen.App(panes.primary)
        ui.secondaryAppId = panes.secondary
        ui.focusedPane = panes.focused
    }

    private fun CarAppEntry.isNavigationLike() =
        kind == CarAppKind.NAVIGATION || kind == CarAppKind.CAR_DRIVING_NAV || (kind == CarAppKind.STANDALONE && isNavigation)

    /** Whether [appId] is on screen, alone or in one of the panes. */
    private fun shows(appId: String): Boolean =
        (ui.screen as? CarScreen.App)?.let { it.appId == appId || ui.secondaryAppId == appId } == true

    /**
     * Gets [app] ready to be shown: connected, or chosen as the active media or navigation app. A
     * navigation app opened [beside] another stays connected only: the dashboard and the cluster
     * keep following the active one.
     */
    private fun start(app: CarAppEntry, beside: Boolean = false) {
        if (beside && app.isNavigationLike()) { connection(app.id)?.connect(); return }
        when (app.kind) {
            CarAppKind.MEDIA -> {
                ui.activeMediaAppId = app.id
                settings.lastMediaApp = app.id
                media.apps.value.firstOrNull { it.packageName == app.packageName }?.let { media.select(it) }
            }
            CarAppKind.NAVIGATION -> {
                if (settings.defaultNavApp == null) ui.activeNavAppId = app.id
                settings.lastNavApp = app.id
                connection(app.id)?.connect()
            }
            CarAppKind.CAR_DRIVING_NAV -> {
                if (settings.defaultNavApp == null) ui.activeNavAppId = app.id
                settings.lastNavApp = app.id
            }
            CarAppKind.STANDALONE -> {
                if (app.isNavigation) {
                    if (settings.defaultNavApp == null) ui.activeNavAppId = app.id
                    settings.lastNavApp = app.id
                } else if (media.apps.value.any { it.packageName == app.packageName }) {
                    ui.activeMediaAppId = app.id
                    settings.lastMediaApp = app.id
                    media.apps.value.firstOrNull { it.packageName == app.packageName }?.let { media.select(it) }
                }
            }
            else -> connection(app.id)?.connect()
        }
    }

    private fun recordRecent(appId: String) {
        ui.recentAppIds.remove(appId)
        ui.recentAppIds.add(0, appId)
        while (ui.recentAppIds.size > 10) ui.recentAppIds.removeAt(ui.recentAppIds.lastIndex)
    }

    val actions = object : CarActions {
        override fun openApp(app: CarAppEntry) {
            // No screen of its own and not a recent app: the projection stays as it is until the car takes focus.
            if (app.kind == CarAppKind.EXIT) { exitToCar?.invoke(); return }
            if (app.kind == CarAppKind.SPLIT_PAIR) {
                val p = ui.app(app.splitPrimaryId) ?: return
                val s = ui.app(app.splitSecondaryId)?.takeIf { it.id != p.id } ?: return
                openSplitPair(p, s, ratio = app.splitShortcutRatio)
                recordRecent(app.id)
                return
            }
            val currentPrimaryId = (ui.screen as? CarScreen.App)?.appId
            if (ui.pickingSplitApp && currentPrimaryId != null) {
                if (app.id == currentPrimaryId) {
                    ui.pickingSplitApp = false
                    return
                }
                if (canOpenBeside(app.kind)) {
                    openBeside(app)
                    return
                }
            }
            ui.pickingMediaApp = false
            ui.creatingSplitShortcut = false
            start(app)
            showApp(app.id)
            recordRecent(app.id)
        }

        override fun goBack() = this@CarRuntime.back()

        override fun goHome() {
            val activePrimary = (ui.screen as? CarScreen.App)?.appId
            val activeSecondary = ui.secondaryAppId
            if (activePrimary != null && activeSecondary != null && activePrimary != activeSecondary) {
                ui.rememberedSplitPrimaryId = activePrimary
                ui.rememberedSplitSecondaryId = activeSecondary
                ui.rememberedSplitReversed = ui.splitReversed
            }
            maybeActivateFloatingBubbleBeforeTransition(emptySet())
            ui.pickingMediaApp = false
            ui.pickingSplitApp = false
            ui.creatingSplitShortcut = false
            ui.secondaryAppId = null
            ui.splitReversed = false
            ui.splitResizing = false
            ui.lastPrimaryBeforeLauncher = null
            ui.screen = CarScreen.Dashboard
        }
        override fun openLauncher() {
            val activePrimary = (ui.screen as? CarScreen.App)?.appId
            val activeSecondary = ui.secondaryAppId
            if (activePrimary != null && activeSecondary != null && activePrimary != activeSecondary) {
                ui.rememberedSplitPrimaryId = activePrimary
                ui.rememberedSplitSecondaryId = activeSecondary
                ui.rememberedSplitReversed = ui.splitReversed
            }
            maybeActivateFloatingBubbleBeforeTransition(emptySet())
            ui.lastPrimaryBeforeLauncher = activePrimary
            ui.pickingMediaApp = false
            ui.pickingSplitApp = false
            ui.creatingSplitShortcut = false
            ui.secondaryAppId = null
            ui.splitReversed = false
            ui.splitResizing = false
            ui.screen = CarScreen.Launcher
        }
        override fun assistant() { this@CarRuntime.assistant() }
        override fun mediaPlayPause() {
            val active = ui.app(ui.activeMediaAppId)
            if (ui.nowPlaying == null && active != null && !media.hasControllableSession(active.packageName)) {
                openApp(active)
                return
            }
            media.playPause()
        }
        override fun mediaNext() = media.next()
        override fun mediaPrevious() = media.previous()
        override fun mediaSkipTo(track: QueueTrack) = media.skipTo(track.id)
        override fun openVisualizer(app: CarAppEntry) {
            openApp(app)
            // Leaving it (a tap, Back, the knob) lands in the player.
            media.enterFullScreen(ui.drivingRestricted)
        }
        override fun dismissNotice(notice: CarNotice) { ui.notices.remove(notice) }
        override fun answerCall() = Calls.answer(context)
        override fun endCall() = Calls.end(context)
        override fun navigateTo(place: String) {
            if (!this@CarRuntime.navigateTo(place)) noticeNoNavigation()
        }
        override fun saveDashLayouts(json: String) {
            ui.dashLayouts = DashLayoutStore.fromJson(json)
            settings.dashboardLayouts = json
        }

        override fun moveBarButton(x: Float, y: Float) {
            settings.barButtonPosition = x to y
            ui.barButtonPosition = settings.barButtonPosition
        }
        override fun switchDashLayout(layoutId: String?) {
            val key = ui.headUnitKey ?: return
            val store = ui.dashLayouts.selectLayout(key, layoutId)
            if (store !== ui.dashLayouts) saveDashLayouts(store.toJson())
            // A saved layout shows only with the dashboard set to Custom.
            if (layoutId != null && !ui.dashboardCustom) {
                settings.dashboardCustom = true
                ui.dashboardCustom = true
            }
        }

        override fun openBeside(app: CarAppEntry) {
            if (!ui.splitScreenSetting || !canOpenBeside(app.kind)) return
            val activePrimary = (ui.screen as? CarScreen.App)?.appId
                ?: (if (ui.screen == CarScreen.Launcher) ui.lastPrimaryBeforeLauncher?.takeIf { ui.app(it) != null && ui.app(it)?.kind != CarAppKind.SPLIT_PAIR } else null)
                ?: return
            if (app.id == activePrimary) {
                ui.pickingSplitApp = false
                return
            }
            if (ui.screen !is CarScreen.App) {
                ui.app(activePrimary)?.let { start(it) }
                ui.screen = CarScreen.App(activePrimary)
            }
            start(app, beside = true)
            recordRecent(app.id)
            ui.pickingSplitApp = false
            ui.creatingSplitShortcut = false
            // The ratio isn't reset here: reopening a split during the same session resumes at the
            // width the driver last chose, rather than snapping back to an even half every time.
            ui.secondaryAppId = app.id
            ui.rememberedSplitPrimaryId = activePrimary
            ui.rememberedSplitSecondaryId = app.id
            ui.rememberedSplitReversed = ui.splitReversed
            ui.focusedPane = CarPane.SECONDARY
        }

        override fun toggleSplitPicker() {
            if (!ui.splitScreenSetting) return
            if (ui.screen is CarScreen.App) {
                ui.pickingSplitApp = !ui.pickingSplitApp
                return
            }
            val candidate = ui.recentAppIds.mapNotNull(ui::app).firstOrNull { it.kind != CarAppKind.EXIT && it.kind != CarAppKind.SPLIT_PAIR }
                ?: ui.launcherApps.firstOrNull { it.kind != CarAppKind.EXIT && it.kind != CarAppKind.SPLIT_PAIR }
                ?: return
            start(candidate)
            ui.screen = CarScreen.App(candidate.id)
            recordRecent(candidate.id)
            ui.pickingSplitApp = true
        }

        override fun swapSplitPanes() {
            val primaryId = (ui.screen as? CarScreen.App)?.appId ?: return
            if (ui.secondaryAppId == null) return
            if (ui.app(primaryId)?.let { canOpenBeside(it.kind) } != true) return
            ui.pickingSplitApp = false
            ui.splitReversed = !ui.splitReversed
            ui.rememberedSplitReversed = ui.splitReversed
            ui.splitRatio = (1f - ui.splitRatio).coerceIn(0.22f, 0.78f)
        }

        override fun closeSplit() {
            val primaryId = (ui.screen as? CarScreen.App)?.appId
            maybeActivateFloatingBubbleBeforeTransition(setOfNotNull(primaryId))
            ui.pickingSplitApp = false
            ui.secondaryAppId = null
            ui.splitReversed = false
            ui.splitResizing = false
            ui.rememberedSplitPrimaryId = null
            ui.rememberedSplitSecondaryId = null
            ui.rememberedSplitReversed = false
            ui.focusedPane = CarPane.PRIMARY
        }

        override fun commitSplitRatio(raw: Float) {
            when (val snapped = snapSplitRatio(raw)) {
                // Dragged to the left/top edge: keep whichever app was on the right/bottom.
                0f -> {
                    val keptId = if (!ui.splitReversed) ui.secondaryAppId else (ui.screen as? CarScreen.App)?.appId
                    maybeActivateFloatingBubbleBeforeTransition(setOfNotNull(keptId))
                    if (!ui.splitReversed) {
                        ui.secondaryAppId?.let { sec -> ui.screen = CarScreen.App(sec) }
                    }
                    ui.pickingSplitApp = false
                    ui.secondaryAppId = null
                    ui.splitReversed = false
                    ui.splitResizing = false
                    ui.rememberedSplitPrimaryId = null
                    ui.rememberedSplitSecondaryId = null
                    ui.rememberedSplitReversed = false
                    ui.focusedPane = CarPane.PRIMARY
                }
                // Dragged to the right/bottom edge: keep whichever app was on the left/top.
                1f -> {
                    val keptId = if (ui.splitReversed) ui.secondaryAppId else (ui.screen as? CarScreen.App)?.appId
                    maybeActivateFloatingBubbleBeforeTransition(setOfNotNull(keptId))
                    if (ui.splitReversed) {
                        ui.secondaryAppId?.let { sec -> ui.screen = CarScreen.App(sec) }
                    }
                    ui.pickingSplitApp = false
                    ui.secondaryAppId = null
                    ui.splitReversed = false
                    ui.splitResizing = false
                    ui.rememberedSplitPrimaryId = null
                    ui.rememberedSplitSecondaryId = null
                    ui.rememberedSplitReversed = false
                    ui.focusedPane = CarPane.PRIMARY
                }
                else -> ui.splitRatio = snapped
            }
        }

        override fun focusPane(pane: CarPane) { ui.focusedPane = pane }
        override fun togglePinApp(app: CarAppEntry) {
            if (app.kind == CarAppKind.EXIT) return
            settings.pinnedApps = togglePinnedEntryKeys(
                currentPinned = settings.pinnedApps,
                target = app,
                allApps = ui.apps,
                selfPackage = context.packageName,
            )
            refreshApps()
        }
        override fun toggleMediaAppPicker() {
            ui.pickingMediaApp = !ui.pickingMediaApp
        }
        override fun selectMediaApp(app: CarAppEntry) {
            if (app.kind == CarAppKind.EXIT || app.kind == CarAppKind.SPLIT_PAIR) return
            ui.activeMediaAppId = app.id
            settings.lastMediaApp = app.id
            ui.pickingMediaApp = false
            if (ui.nowPlaying != null && ui.app(ui.nowPlaying?.appId)?.packageName != app.packageName) {
                ui.nowPlaying = null
            }
            media.selectPackage(app.packageName, pauseOtherPlaying = true)
        }
        override fun openSplitPair(primary: CarAppEntry, secondary: CarAppEntry, ratio: Float?) {
            if (primary.id == secondary.id) return
            if (!settings.splitScreen) {
                settings.splitScreen = true
                ui.splitScreenSetting = true
            }
            if (!canOpenBeside(secondary.kind) && !canOpenBeside(primary.kind)) {
                openApp(primary)
                return
            }
            val (effectivePrimary, effectiveSecondary) = if (canOpenBeside(secondary.kind)) {
                primary to secondary
            } else {
                secondary to primary
            }
            maybeActivateFloatingBubbleBeforeTransition(setOf(effectivePrimary.id, effectiveSecondary.id))
            ui.pickingMediaApp = false
            ui.pickingSplitApp = false
            ui.creatingSplitShortcut = false
            ui.splitResizing = false
            // If resuming the exact remembered pair in reversed order, preserve its visual order cleanly!
            val remP = ui.rememberedSplitPrimaryId
            val remS = ui.rememberedSplitSecondaryId
            if (ratio == null && remP != null && remS != null &&
                ((remP == effectivePrimary.id && remS == effectiveSecondary.id) || (remP == effectiveSecondary.id && remS == effectivePrimary.id))
            ) {
                val pApp = ui.app(remP) ?: effectivePrimary
                val sApp = ui.app(remS) ?: effectiveSecondary
                start(pApp)
                start(sApp, beside = true)
                ui.splitReversed = ui.rememberedSplitReversed
                ui.screen = CarScreen.App(pApp.id)
                ui.secondaryAppId = sApp.id
                ui.focusedPane = CarPane.PRIMARY
                return
            }
            start(effectivePrimary)
            start(effectiveSecondary, beside = true)
            if (ratio != null) {
                ui.splitRatio = ratio.coerceIn(0.22f, 0.78f)
            }
            ui.splitReversed = false
            ui.screen = CarScreen.App(effectivePrimary.id)
            ui.secondaryAppId = effectiveSecondary.id
            ui.rememberedSplitPrimaryId = effectivePrimary.id
            ui.rememberedSplitSecondaryId = effectiveSecondary.id
            ui.rememberedSplitReversed = false
            ui.focusedPane = CarPane.PRIMARY
            recordRecent(effectivePrimary.id)
            recordRecent(effectiveSecondary.id)
        }
        override fun toggleCurrentSplitPairShortcut() {
            val rawPrimaryId = (ui.screen as? CarScreen.App)?.appId ?: return
            val rawSecondaryId = ui.secondaryAppId ?: return
            if (rawPrimaryId == rawSecondaryId) return
            val leftId = if (ui.splitReversed) rawSecondaryId else rawPrimaryId
            val rightId = if (ui.splitReversed) rawPrimaryId else rawSecondaryId
            val currentList = settings.splitShortcuts
            val existing = currentList.firstOrNull { it.matchesActivePair(leftId, rightId, ui.apps) }
            if (existing != null) {
                settings.splitShortcuts = currentList.filterNot { it.id == existing.id }
                notice(
                    context.getString(R.string.split_shortcut_removed_title),
                    "${ui.app(leftId)?.label.orEmpty()} + ${ui.app(rightId)?.label.orEmpty()}",
                    durationMs = 2_500,
                )
            } else {
                val ratio = (if (ui.splitReversed) 1f - ui.splitRatio else ui.splitRatio).coerceIn(0.22f, 0.78f)
                val added = SplitPairShortcut(
                    id = SplitPairShortcut.newCustomId(),
                    primaryKey = leftId,
                    secondaryKey = rightId,
                    ratio = ratio,
                )
                settings.splitShortcuts = currentList + added
                notice(
                    context.getString(R.string.split_shortcut_saved_title),
                    "${ui.app(leftId)?.label.orEmpty()} + ${ui.app(rightId)?.label.orEmpty()}",
                    durationMs = 2_800,
                )
            }
        }
        override fun createSplitShortcut(primary: CarAppEntry, secondary: CarAppEntry, openNow: Boolean) {
            if (primary.id == secondary.id || primary.kind == CarAppKind.SPLIT_PAIR || secondary.kind == CarAppKind.SPLIT_PAIR) return
            val currentList = settings.splitShortcuts
            val existing = currentList.firstOrNull { it.matchesActivePair(primary.id, secondary.id, ui.apps) }
            if (existing == null) {
                val added = SplitPairShortcut(
                    id = SplitPairShortcut.newCustomId(),
                    primaryKey = primary.id,
                    secondaryKey = secondary.id,
                    ratio = 0.5f,
                )
                settings.splitShortcuts = currentList + added
            } else if (existing.entryId in settings.hiddenApps) {
                settings.hiddenApps = settings.hiddenApps - existing.entryId
            }
            ui.creatingSplitShortcut = false
            notice(
                context.getString(R.string.split_shortcut_saved_title),
                "${primary.label} + ${secondary.label}",
                durationMs = 2_800,
            )
            if (openNow) {
                openSplitPair(primary, secondary, ratio = 0.5f)
            }
        }
        override fun deleteSplitShortcut(entry: CarAppEntry) {
            if (entry.kind != CarAppKind.SPLIT_PAIR) return
            val rawId = entry.id.removePrefix(SplitPairShortcut.ENTRY_PREFIX)
            settings.splitShortcuts = settings.splitShortcuts.filterNot { it.id == rawId }
        }
        override fun toggleCreateSplitShortcutModal() {
            ui.creatingSplitShortcut = !ui.creatingSplitShortcut
        }
        override fun runHomeAction(id: String) {
            HomeHub.config.value.actions.firstOrNull { it.id == id }?.let(::runHome)
        }
    }

    /** The chosen assistant's package, or the phone's default assistant. */
    private fun assistantPackage(): String? = settings.assistantPackage ?: Assistants.phoneDefault(context)

    /**
     * Steering-wheel voice button or the rail's mic. An assistant with a car app (Lapin, for example)
     * opens on the car screen and is asked to listen with ACTION_VOICE_COMMAND. Any other assistant
     * opens on the phone, unless [Settings.assistantOnCarScreen] and the launcher are available: then,
     * while parked (or in passenger mode), its voice UI is shown on the car screen instead (see
     * [CarUiState.assistantStandalonePkg]), parked only like other launched phone apps.
     */
    fun assistant() {
        onAssistant?.invoke()
        // Before the assistant's bar or screen: one that isn't a message opens full screen, before the mic.
        makeWayForVoice()
        // A press while the assistant is on stops it, like Back (unless the chosen style is the red
        // stop with the voice button asking again): the assistant opened on the car screen closes, the
        // assistant bar closes and its app loses the car's microphone.
        val stops = settings.assistantStopStyle != Settings.ASSISTANT_STOP_RED_RESTART
        if (stops && ui.assistantStandalonePkg != null) { ui.assistantStandalonePkg = null; return }
        if (stops && ui.assistantAppId != null) { stopAssistant(); return }
        // A phone assistant's session: stopped the same way; with the voice button asking again, it opens again.
        if (stops && phoneAssistant.running) { phoneAssistant.stop(); return }
        val pkg = assistantPackage()
        if (pkg == null) {
            notice(context.getString(R.string.notif_assistant_title), context.getString(R.string.notif_assistant_choose_text))
            return
        }
        val entry = ui.apps.firstOrNull { it.packageName == pkg && it.kind != CarAppKind.MEDIA && it.kind != CarAppKind.NAVIGATION }
        val conn = entry?.let { connection(it.id) }
        // The assistant's own app open full screen and listening: the press stops the listening.
        if (stops && entry != null && conn != null && conn.listening && shows(entry.id)) {
            conn.stopMicrophone()
            return
        }
        if (entry != null && conn != null) {
            // Like Android Auto's assistant: a bar over whatever is on screen, not the app full screen. Set before
            // the intent goes out: the app may open the microphone before the bar is drawn (see openMicrophone).
            if (!shows(entry.id)) ui.assistantAppId = entry.id
            conn.connect(Intent(Intent.ACTION_VOICE_COMMAND).setComponent(conn.info.service))
            return
        }
        if (settings.assistantOnCarScreen && !ui.drivingRestricted && Privileged.now(context).appLauncher) {
            phoneAssistant.notOpened()
            ui.assistantStandalonePkg = pkg
            return
        }
        assistantOnPhone(pkg)
    }

    /** The assistant opened on the car screen through the launcher ([ui].assistantStandalonePkg) failed to start. */
    fun assistantStandaloneFailed(pkg: String) {
        if (ui.assistantStandalonePkg != pkg) return
        ui.assistantStandalonePkg = null
        assistantOnPhone(pkg)
    }

    /**
     * Opens the assistant [pkg] on the phone, for one with no car app, as a session
     * ([PhoneAssistantController]): the music pauses and the car's microphone is given before it
     * opens, and its bar on the car screen says it is on the phone. Through the launcher's helper
     * when Shizuku or root allows it, which opens it with AARE in the background too; else (or if
     * that fails) AARE opens it itself. If it can't be opened, the session ends and a notice says why.
     */
    private fun assistantOnPhone(pkg: String) {
        val label = Assistants.label(context, pkg) ?: pkg
        phoneAssistant.start(pkg, label)
        if (!Privileged.now(context).voiceSession) { assistantOpenedByAare(pkg, label); return }
        scope.launch {
            val shown = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { AppLauncher.showVoiceSession(context, pkg) }
            if (!shown) assistantOpenedByAare(pkg, label)
        }
    }

    /** [assistantOnPhone] without the helper: Android drops the start while AARE is in the background, and the notice says so. */
    private fun assistantOpenedByAare(pkg: String, label: String) {
        val text = when (Assistants.phoneNotice(Assistants.startOnPhone(context, pkg), Assistants.startBlocked(context))) {
            // The session's bar says it opened on the phone.
            Assistants.PhoneNotice.OPENED -> return
            Assistants.PhoneNotice.OPEN_AARE_ONCE -> R.string.notif_assistant_open_aare_once
            Assistants.PhoneNotice.CANT_OPEN -> R.string.notif_assistant_cant_open
        }
        phoneAssistant.notOpened()
        notice(context.getString(R.string.notif_assistant_title), context.getString(text, label))
    }

    /** The phone assistant's session runs (its bar shows). Main thread. */
    val phoneAssistantRunning: Boolean get() = phoneAssistant.running

    /**
     * Screens with their own back stack (a conversation open in messaging, a browser's page
     * history, a launched standalone app, the phone mirror's launcher), keyed by the app id that
     * installed the handler. With split screen, two such screens can be on-screen together, each
     * in its own pane: a single global hook (as before split screen) would have one stomp the
     * other's, so [back] looks the handler up by whichever app owns the focused pane.
     */
    private val screenBacks = HashMap<String, () -> Boolean>()

    /**
     * Set by a screen that intercepts car keys before normal routing (the video player: waking
     * hidden controls on the first knob press or turn, and taking the car's media keys). Set on
     * the main thread; the car session reads it from its reader thread too.
     */
    @Volatile var screenInput: CarScreenInput? = null

    interface CarScreenInput {
        /** A car key went down or up; true if handled (the car screen's focus doesn't see it). */
        fun onKey(code: Int, down: Boolean, longPress: Boolean): Boolean
        /** The knob turned [delta] detents (positive: clockwise); true if handled. */
        fun onRotary(delta: Int): Boolean
    }

    fun registerScreenBack(appId: String, handler: () -> Boolean) { screenBacks[appId] = handler }

    fun unregisterScreenBack(appId: String, handler: () -> Boolean) {
        if (screenBacks[appId] === handler) screenBacks.remove(appId)
    }

    /** Called when a launched standalone phone app finishes/exits its last visible activity on its VirtualDisplay. */
    fun onStandaloneAppExited(appId: String) {
        val exitedPkg = ui.app(appId)?.packageName
        if (exitedPkg != null && ui.activeFloatingBubblePkg == exitedPkg) {
            // User explicitly backed all the way out of the app -> also dismiss its floating bubble!
            ui.activeFloatingBubblePkg = null
        }
        if (ui.secondaryAppId == appId) {
            ui.secondaryAppId = null
            ui.splitReversed = false
            ui.rememberedSplitPrimaryId = null
            ui.rememberedSplitSecondaryId = null
            ui.rememberedSplitReversed = false
            ui.focusedPane = CarPane.PRIMARY
            return
        }
        if ((ui.screen as? CarScreen.App)?.appId == appId) {
            val sec = ui.secondaryAppId
            if (sec != null) {
                ui.screen = CarScreen.App(sec)
                ui.secondaryAppId = null
                ui.splitReversed = false
                ui.rememberedSplitPrimaryId = null
                ui.rememberedSplitSecondaryId = null
                ui.rememberedSplitReversed = false
                ui.focusedPane = CarPane.PRIMARY
            } else {
                ui.splitReversed = false
                ui.screen = CarScreen.Launcher
            }
        }
    }

    /**
     * The driver closed the assistant bar (its stop button, the back key, or the voice button again): the assistant gets
     * back, which Lapin takes as "stop" (it stops listening or speaking), then the bar closes.
     * Back goes first, while the app is still started: hiding the bar stops it.
     */
    fun stopAssistant() {
        val conn = ui.assistantAppId?.let { connections[it] }
        if (conn != null && conn.status == CarAppConnection.Status.READY) conn.back()
        // An app that doesn't take back as "stop" still loses the car's microphone.
        conn?.stopMicrophone()
        ui.assistantAppId = null
    }

    /**
     * A media view on the whole screen (the full-screen visualizer), over the rail too. Back and a
     * knob press leave it. It holds the focus and keeps the knob's turns and the D-pad, so they
     * can't move the focus on the screen hidden under it. Leaving the screen it was opened from closes it.
     */
    private val afterVoice = FullScreenAfterVoice<CarScreen>()
    /** A phone app records for a voice input (CarSession). */
    private var micVoice by mutableStateOf(false)

    /** A voice input starts: the full-screen visualizer makes way, and comes back after (see [FullScreenAfterVoice]). Main thread. */
    private fun makeWayForVoice() {
        afterVoice.begin(if (media.fullScreen) ui.screen else null, android.os.SystemClock.uptimeMillis())
        media.exitFullScreen()
    }

    /** A phone app started recording (the assistant, voice typing). Main thread. */
    fun voiceStarted() { makeWayForVoice(); micVoice = true }

    /** The recording is done. Main thread. */
    fun voiceEnded() { micVoice = false }

    /** A call took over from the voice input: the full screen stays closed. Main thread. */
    fun voiceCancelled() = afterVoice.cancel()

    @Composable
    private fun FullScreenAfterVoiceEffect() {
        val playing = media.playback.collectAsState().value?.playing == true
        // A phone app recording, a car app listening on the car's mic, or the assistant's bar up (car app, standalone, or phone session).
        val active = micVoice || ui.listening || ui.assistantAppId != null || ui.assistantStandalonePkg != null || ui.phoneAssistant != null
        LaunchedEffect(ui.screen, playing, active) {
            if (afterVoice.shouldReopen(ui.screen, playing, active, android.os.SystemClock.uptimeMillis())) media.enterFullScreen(ui.drivingRestricted)
        }
    }

    @Composable
    private fun MediaFullScreen(modifier: Modifier) {
        val openedOn = remember { ui.screen }
        // The car's Back reaches Compose's handlers first (CarSession.back), and the media screen
        // under this one has its own (now playing -> browse): this one, composed later, comes first.
        androidx.activity.compose.BackHandler { media.exitFullScreen() }
        LaunchedEffect(ui.screen) { if (ui.screen != openedOn) media.exitFullScreen() }
        val focus = remember { FocusRequester() }
        LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
        media.FullScreen(ui.drivingRestricted, modifier.fillMaxSize()
            .focusRequester(focus)
            .onPreviewKeyEvent { e ->
                when (e.key) {
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> { if (e.type == KeyEventType.KeyUp) media.exitFullScreen(); true }
                    // The knob's turns (Tab) and the D-pad: nothing to move to here.
                    Key.Tab, Key.DirectionLeft, Key.DirectionRight, Key.DirectionUp, Key.DirectionDown -> true
                    else -> false
                }
            }
            .focusable())
    }

    /** Back key from the car: applies to the focused pane while split, the one app otherwise. */
    fun back() {
        if (ui.assistantStandalonePkg != null) { ui.assistantStandalonePkg = null; return }
        if (ui.assistantAppId != null) { stopAssistant(); return }
        if (phoneAssistant.running) { phoneAssistant.stop(); return }
        if (ui.splitResizing) { ui.splitResizing = false; return }
        if (ui.creatingSplitShortcut) { ui.creatingSplitShortcut = false; return }
        if (ui.pickingSplitApp) { ui.pickingSplitApp = false; return }
        if (ui.pickingMediaApp) { ui.pickingMediaApp = false; return }
        val secondaryId = ui.secondaryAppId
        if (secondaryId != null && ui.focusedPane == CarPane.SECONDARY) {
            // The secondary pane has no screen stack of the dashboard's own (it's not a CarScreen):
            // its own back stack (if any) first, otherwise back simply closes that pane.
            if (screenBacks[secondaryId]?.invoke() == true) return
            val conn = connections[secondaryId]
            // A car app goes back itself, as full screen; on its first screen, or still connecting,
            // Back closes the pane instead (with a knob, the way to close just that pane).
            if (conn == null || backClosesPane(conn.status == CarAppConnection.Status.READY, conn.screens)) actions.closeSplit() else conn.back()
            return
        }
        if (ui.editingLayout && ui.screen == CarScreen.Dashboard) {
            if (ui.layoutEditorBack?.invoke() != true) ui.editingLayout = false
            return
        }
        when (val s = ui.screen) {
            is CarScreen.App -> {
                if (screenBacks[s.appId]?.invoke() == true) return
                val conn = connections[s.appId]
                // An app still connecting or that failed has no screen to go back in: leave it.
                if (conn != null && conn.status == CarAppConnection.Status.READY) conn.back()
                else {
                    maybeActivateFloatingBubbleBeforeTransition(emptySet())
                    ui.screen = CarScreen.Dashboard
                    ui.secondaryAppId = null
                }
            }
            CarScreen.Launcher -> { ui.screen = CarScreen.Dashboard; ui.secondaryAppId = null }
            CarScreen.Dashboard -> Unit
        }
    }

    // ------------------------------------------------------------------ UI

    /** The whole car screen. */
    @Composable
    fun Root(modifier: Modifier = Modifier) {
        val mediaApps by media.apps.collectAsState()
        // Ambient, not reset by a nested CarTheme (the dark-bar rail calls it again): see LocalCarControlScale.
        val baseDensity = LocalDensity.current
        // No bars while driving (the sound tap is let go too).
        val dashCardHooks = androidx.compose.runtime.remember {
            DashCardHooks(icon = icons::load, visualizer = { mod, channel, bars ->
                if (!ui.drivingRestricted) media.CardVisual(mod, ownCard = true, channel = channel, bars = bars)
            })
        }
        val cardBackdrop = remember<@Composable (Modifier) -> Unit> { { mod -> if (!ui.drivingRestricted) media.CardVisual(mod) } }
        CompositionLocalProvider(
            LocalDensity provides Density(baseDensity.density, baseDensity.fontScale * ui.textScale),
            LocalCarControlScale provides ui.controlScale,
            LocalDashCardHooks provides dashCardHooks,
            LocalMediaCardBackdrop provides cardBackdrop,
        ) {
            CarTheme(night = ui.night, theme = ui.theme) {
                CarShell(
                    state = ui,
                    actions = actions,
                    floatingBubbleContent = { mod ->
                        val floatPkg = ui.activeFloatingBubblePkg
                        val warmFloatingPkg = if (floatPkg != null) {
                            floatPkg
                        } else if (settings.floatingBubbleMode) {
                            listOfNotNull((ui.screen as? CarScreen.App)?.appId, ui.secondaryAppId)
                                .mapNotNull(ui::app)
                                .firstOrNull(::isFloatingCapableEntry)?.packageName
                        } else {
                            null
                        }
                        if (warmFloatingPkg != null) {
                            val fgPrimaryPkg = (ui.screen as? CarScreen.App)?.let { ui.app(it.appId)?.packageName }
                            val fgSecondaryPkg = ui.secondaryAppId?.let { ui.app(it)?.packageName }
                            val bubbleVisible = floatPkg == warmFloatingPkg &&
                                fgPrimaryPkg != warmFloatingPkg &&
                                fgSecondaryPkg != warmFloatingPkg
                            // Pre-warm privileged helper while the floating/PiP app is open full-screen,
                            // and keep it warm across toggles so pressing Home enters PiP with 0ms startup lag!
                            net.prototux.aare.ui.car.FloatingBubbleOverlay(
                                runtime = this@CarRuntime,
                                packageName = warmFloatingPkg,
                                visible = bubbleVisible,
                                onReopenAppFullScreen = {
                                    val target = ui.apps.firstOrNull {
                                        it.packageName == warmFloatingPkg && it.kind == CarAppKind.STANDALONE
                                    } ?: ui.apps.firstOrNull { it.packageName == warmFloatingPkg }
                                    if (target != null) actions.openApp(target)
                                },
                                onDismiss = {
                                    ui.activeFloatingBubblePkg = null
                                },
                                modifier = mod,
                            )
                        }
                    },
                    appContent = { app, mod ->
                        when (app.kind) {
                            CarAppKind.MEDIA -> {
                                val m = mediaApps.firstOrNull { it.packageName == app.packageName }
                                if (m != null) MediaVideoScreen(this, m, ui.drivingRestricted, mod)
                            }
                            CarAppKind.MESSAGING -> MessagingScreen(app, ui.drivingRestricted, this, mod)
                            CarAppKind.PHONE_SCREEN -> MirrorScreen(this, ui.drivingRestricted, mod)
                            CarAppKind.CAR_DRIVING_NAV -> {
                                StandaloneAppScreen(this, driving = false, app.packageName, mod, drivingNavMode = true, appId = app.id)
                            }
                            CarAppKind.STANDALONE -> {
                                // isNavigation: a navigation app with the navigation rule, shown while driving.
                                val shown = standaloneDisplay(settings.standaloneDrivingRules[app.packageName],
                                    ui.drivingRestricted, navigation = app.isNavigation)
                                // Parked only also means its sound stops: see playbackGuard.
                                StandaloneAppScreen(this, shown != StandaloneDisplay.SHOWN, app.packageName, mod,
                                    audioOnly = shown == StandaloneDisplay.AUDIO_ONLY)
                            }
                            CarAppKind.BROWSER -> BrowserScreen(this, ui.drivingRestricted, settings.browserUrl, mod)
                            CarAppKind.CAR_DATA -> CarDataScreen(mod)
                            CarAppKind.VIDEOS -> VideosScreen(this, ui.drivingRestricted, settings, mod)
                            CarAppKind.HOME -> HomeScreen(ui.home, actions, mod)
                            CarAppKind.OBD -> net.prototux.aare.ui.car.obd.ObdAppScreen(mod, ui.drivingRestricted, location = { carLocation })
                            CarAppKind.PHONE -> PhoneScreen(this, mod)
                            CarAppKind.SETTINGS -> CarSettingsScreen(
                                settings,
                                ui,
                                mod,
                                layoutEditorAllowed = !ui.drivingRestricted && ui.headUnitKey != null && ui.layout != CarLayout.CLASSIC,
                                layoutEditorShown = ui.layout != CarLayout.CLASSIC,
                            ) {
                                // Personalizing means using the layouts: switch the dashboard to them.
                                if (!settings.dashboardCustom) settings.dashboardCustom = true
                                ui.dashboardCustom = true
                                ui.editingLayout = true
                                ui.screen = CarScreen.Dashboard
                            }
                            CarAppKind.NOTIFICATIONS -> NotificationsScreen(ui, mod)
                            else -> shownConnection(app.id)?.let { CarAppScreen(it, this, mod) }
                        }
                    },
                    navMap = { app, mod ->
                        if (app.kind == CarAppKind.STANDALONE || app.kind == CarAppKind.CAR_DRIVING_NAV) {
                            // Never mount a competing Dashboard VirtualDisplay for the same package that is
                            // currently rendered as an active Floating/PiP bubble!
                            if (ui.activeFloatingBubblePkg == app.packageName) {
                                Box(
                                    modifier = mod
                                        .fillMaxSize()
                                        .background(androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow)
                                        .clickable { actions.openApp(app) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    val iconBmp = app.icon
                                    if (iconBmp != null) {
                                        androidx.compose.foundation.Image(
                                            bitmap = iconBmp.asImageBitmap(),
                                            contentDescription = app.label,
                                            modifier = Modifier.size(56.dp),
                                        )
                                    }
                                }
                            } else {
                                val activelyGuiding = ui.phoneGuidance?.packageName == app.packageName ||
                                    ui.activeStandaloneNavPkg == app.packageName
                                DashboardLiveNavBox(onExpandFullScreen = { actions.openApp(app) }, modifier = mod) {
                                    androidx.compose.runtime.key(app.id) {
                                        StandaloneAppScreen(
                                            runtime = this@CarRuntime,
                                            driving = false,
                                            packageName = app.packageName,
                                            modifier = Modifier.fillMaxSize(),
                                            drivingNavMode = app.kind == CarAppKind.CAR_DRIVING_NAV,
                                            preserveNavigationRoute = activelyGuiding,
                                            dpiScale = 0.88f,
                                            appId = "dash_nav:${app.id}",
                                        )
                                    }
                                }
                            }
                        } else {
                            val info = carApps[app.id]
                            if (info != null && !AppQuirks.dashboardNavigationSupported(info.packageName, info.versionCode)) {
                                CarAppLauncherCard(info, mod) { actions.openApp(app) }
                            } else {
                                shownConnection(app.id)?.let { CarAppScreen(it, this, mod, compact = true, onOpen = { actions.openApp(app) }) }
                            }
                        }
                    },
                    // The assistant bar can sit over a navigation app's map: solid in a glass theme.
                    overlay = { mod ->
                        FullScreenAfterVoiceEffect()
                        if (media.fullScreen) MediaFullScreen(mod)
                        OverMap {
                        val entry = ui.app(ui.assistantAppId)
                        val conn = entry?.let { shownConnection(it.id) }
                        val standalonePkg = ui.assistantStandalonePkg
                        val onPhone = ui.phoneAssistant
                        if (entry != null && conn != null) {
                            AssistantBar(entry, conn, this, mod,
                                onClose = { ui.assistantAppId = null },
                                onStop = ::stopAssistant,
                                bigStop = ui.assistantStopStyle != Settings.ASSISTANT_STOP_VOICE_BUTTON,
                                onExpand = { ui.assistantAppId = null; showApp(entry.id) })
                        } else if (standalonePkg != null) {
                            StandaloneAssistantBar(standalonePkg, this, mod, onClose = { ui.assistantStandalonePkg = null })
                        } else if (onPhone != null) {
                            PhoneAssistantBar(onPhone, this, mod, onStop = phoneAssistant::stop,
                                bigStop = ui.assistantStopStyle != Settings.ASSISTANT_STOP_VOICE_BUTTON)
                        }
                    } },
                    modifier = modifier,
                )
            }
        }
    }

    companion object {
        private const val TAG = "AareRuntime"
        /** How long an app's alert shows as a notice when it gives no duration. */
        private const val ALERT_NOTICE_MS = 10_000L
        fun carId(app: CarAppInfo) = "car:${app.service.flattenToShortString()}"
        fun carDrivingId(pkg: String) = "car_driving:$pkg"
        fun mediaId(pkg: String) = "media:$pkg"
        fun messagingId(pkg: String) = "messages:$pkg"
        fun standaloneId(pkg: String) = "standalone:$pkg"
        const val PHONE_SCREEN_ID = "phone-screen"
        const val BROWSER_ID = "browser"
        const val CAR_DATA_ID = "car-data"
        const val VIDEOS_ID = "videos"
        const val HOME_ID = "home"
        const val OBD_ID = "obd"
        const val PHONE_ID = "phone"
        const val SETTINGS_ID = "car-settings"
        const val NOTIFICATIONS_ID = "notifications"
        const val EXIT_ID = "exit-to-car"

        /**
         * Built-in apps the user may hide from the car's app grid, the same way as any third-party
         * app (`Settings.hiddenApps`, keyed by these fixed ids instead of a package). Only the grid:
         * they stay in [CarUiState.apps] for the bell, the call card and the call keys.
         * [SETTINGS_ID] is deliberately not here: hiding it would lock the user out of the car-side
         * settings from the car itself, with no way back in short of reconnecting and using the phone.
         */
        val HIDEABLE_BUILTIN_IDS = setOf(PHONE_ID, NOTIFICATIONS_ID)

        /** The built-ins of [hidden] (Settings.hiddenApps) the app grid leaves out; never Settings. */
        fun launcherHiddenIds(hidden: Set<String>): Set<String> = HIDEABLE_BUILTIN_IDS intersect hidden

        /**
         * Whether [pkg]'s entry of [kind] goes in the car's app list, with [hidden] the packages
         * hidden on the phone (Settings.hiddenApps). Hiding a package takes its native entries off
         * (car app, media, messaging). A launched phone app ([CarAppKind.STANDALONE]) stays: picking
         * it is a later, more explicit choice than hiding the package. The native entries stay as
         * they are, not replaced by it: the launched version is parked-only by default, so a visible
         * native media entry is what keeps working while driving.
         */
        fun inAppList(pkg: String, kind: CarAppKind, hidden: Set<String>): Boolean =
            kind == CarAppKind.STANDALONE || pkg !in hidden

        /** Started runtimes, oldest first. Main thread. */
        private val running = ArrayList<CarRuntime>()

        /**
         * The car screen being driven now, for the voice assistant's car tools: the car session's
         * runtime, or the preview's when no car is connected (opening or closing the preview
         * during a drive doesn't take the car away). Main thread.
         */
        val active: CarRuntime? get() = running.lastOrNull { it.primary } ?: running.lastOrNull()
    }
}

/**
 * The bell's unseen count once [source]'s entries leave the notification centre (read, or gone on
 * the phone). [sources] is the centre's entries' sources, newest first: the unseen ones are the
 * newest [unseen], so only those of [source] among them come off the count.
 */
internal fun unseenAfterForget(sources: List<String?>, unseen: Int, source: String): Int {
    val newest = sources.take(unseen.coerceAtLeast(0))
    return (newest.size - newest.count { it == source }).coerceAtLeast(0)
}
