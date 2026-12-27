package net.prototux.aare.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.projection.MediaProjectionConfig
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.provider.Settings as AndroidSettings
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.app.ActivityCompat
import androidx.core.graphics.drawable.toBitmap
import java.text.DateFormat
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.prototux.aare.BuildConfig
import net.prototux.aare.DiagLog
import net.prototux.aare.KnownHeadUnits
import net.prototux.aare.R
import net.prototux.aare.SessionAapLog
import net.prototux.aare.Settings
import net.prototux.aare.SettingsBackup
import net.prototux.aare.UpdateChecker
import net.prototux.aare.audio.CaptureMethod
import net.prototux.aare.audio.CaptureOrder
import net.prototux.aare.root.Root
import net.prototux.aare.audio.CarMicForApps
import net.prototux.aare.car.CarData
import net.prototux.aare.car.CarKeyAction
import net.prototux.aare.car.carKeyLabelRes
import net.prototux.aare.car.QuirkChoice
import net.prototux.aare.car.QuirkSettings
import net.prototux.aare.cert.CertificateDownload
import net.prototux.aare.cert.CertificateStore
import net.prototux.aare.cert.CertificateUpdates
import net.prototux.aare.devlog.DevLog
import net.prototux.aare.home.HomeStore
import net.prototux.aare.host.AndroidAutoApps
import net.prototux.aare.host.AppCatalogSnapshot
import net.prototux.aare.host.AppListCache
import net.prototux.aare.host.AssistantApp
import net.prototux.aare.host.Assistants
import net.prototux.aare.host.CarAppCatalog
import net.prototux.aare.host.CarAppInfo
import net.prototux.aare.host.CarRuntime
import net.prototux.aare.host.PhoneApp
import net.prototux.aare.host.UnsupportedCarApp
import net.prototux.aare.launch.StandaloneDrivingRule
import net.prototux.aare.ui.car.KnownFloatingBubbleApps
import net.prototux.aare.launch.effectiveDrivingRule
import net.prototux.aare.launch.isNavigationApp
import net.prototux.aare.launch.isStandaloneNavigation
import net.prototux.aare.mirror.MirrorTouchService
import net.prototux.aare.permissions.Capability
import net.prototux.aare.permissions.SetupChecklist
import net.prototux.aare.service.ProjectionService
import net.prototux.aare.privileged.Privileged
import net.prototux.aare.setup.SetupPermissions
import net.prototux.aare.setup.ShizukuSetup
import net.prototux.aare.setup.ShizukuSetupClient
import net.prototux.aare.transport.wireless.CarCompanion
import net.prototux.aare.transport.wireless.HandshakeChoice
import net.prototux.aare.ui.car.DashCard
import net.prototux.aare.ui.car.DashItem
import net.prototux.aare.ui.car.rotateOptions
import net.prototux.aare.ui.car.DashboardCardsEditor
import net.prototux.aare.ui.car.RailWidget
import net.prototux.aare.ui.car.RailWidgetsEditor
import net.prototux.aare.ui.car.SplitPairShortcut
import net.prototux.aare.ui.car.StyleChoices
import net.prototux.aare.ui.car.Swatch
import net.prototux.aare.ui.car.WALLPAPER_NAMES
import net.prototux.aare.ui.car.composeSplitPairBitmap
import net.prototux.aare.ui.car.dtcText
import net.prototux.aare.launch.AppLauncher
import net.prototux.aare.ui.car.fallbackSplitEndpointLabel
import net.prototux.aare.ui.car.isPackagePinned
import net.prototux.aare.ui.car.matchesAppSearch
import net.prototux.aare.ui.car.movedAmong
import net.prototux.aare.ui.car.movedBy
import net.prototux.aare.ui.car.railGapDp
import net.prototux.aare.ui.car.styleSwatch
import net.prototux.aare.ui.car.togglePinnedPackageKeys
import net.prototux.aare.ui.car.withKey
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import net.prototux.aare.ui.theme.CarTextSize
import net.prototux.aare.ui.theme.PhoneTheme
import rikka.shizuku.Shizuku

/** The phone side: what's connected, what's set up, and the settings. */
class MainActivity : ComponentActivity() {
    // Each time the app comes to the front, not only when it starts: a release published while
    // AARE stayed in memory shows the next time it's opened (UpdateChecker limits how often it asks).
    override fun onResume() {
        super.onResume()
        UpdateChecker.refresh(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        AppListCache.warmUp(this)
        applyDebugExtras(intent)
        setContent { PhoneTheme(dark = isSystemInDarkTheme()) { Surface(Modifier.fillMaxSize()) { Home() } } }
        if (savedInstanceState == null)
            net.prototux.aare.audio.CaptureConsentActivity.takeBackIfSilent(this, ProjectionService.state.value.audioCapture, "AARE opened")
    }

    // singleTask: when AARE is already open, ./headunit.sh's intent arrives here.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (applyDebugExtras(intent)) {
            ProjectionService.startIdleIfEnabled(this)
            recreate() // the settings screen shows the new state
        }
    }

    /** Debug builds only: lets ./headunit.sh switch the head unit server on over adb. Returns true if applied. */
    private fun applyDebugExtras(intent: Intent?): Boolean {
        if (!net.prototux.aare.BuildConfig.DEBUG || intent?.hasExtra("hu_server") != true) return false
        Settings(this).headUnitServer = intent.getBooleanExtra("hu_server", false)
        return true
    }
}

/** The settings pages, Android Auto style: one per topic, opened from the home page or embedded in AAMaKer. */
enum class AareSettingsPage(val titleRes: Int, val subtitleRes: Int, val icon: ImageVector, val parent: AareSettingsPage? = null) {
    CAR_SCREEN(R.string.setup_page_car_screen_title, R.string.setup_page_car_screen_subtitle, Icons.Rounded.Dashboard),
    FACES(R.string.faces_page_title, R.string.faces_page_subtitle, Icons.Rounded.Schedule, parent = CAR_SCREEN),
    APPS(R.string.setup_page_apps_title, R.string.setup_page_apps_subtitle, Icons.Rounded.Apps),
    ASSISTANT(R.string.assistant_settings_title, R.string.assistant_page_subtitle, Icons.Rounded.Mic),
    MESSAGES(R.string.msg_settings_title, R.string.msg_page_subtitle, Icons.Rounded.Forum),
    AUDIO(R.string.audio_settings_title, R.string.audio_page_subtitle, Icons.AutoMirrored.Rounded.VolumeUp),
    CONNECTION(R.string.setup_page_connection_title, R.string.setup_page_connection_subtitle, Icons.Rounded.Bluetooth),
    CAR_DATA(R.string.setup_page_car_data_title, R.string.setup_page_car_data_subtitle, Icons.Rounded.DirectionsCar),
    HOME_ACTIONS(R.string.home_page_title, R.string.home_page_subtitle, Icons.Rounded.Home),
    ADVANCED(R.string.setup_page_advanced_title, R.string.setup_page_advanced_subtitle, Icons.Rounded.Tune),
    ABOUT(R.string.setup_page_about_title, R.string.setup_page_about_subtitle, Icons.Rounded.Info),
    /** Opened from [AUDIO], not listed on the home screen. */
    VISUALS(R.string.visuals_title, R.string.visualizer_toggle_subtitle, Icons.Rounded.GraphicEq, parent = AUDIO),
}

private typealias Page = AareSettingsPage

/**
 * Renders the full setup checklist (permissions, notification listener, car audio) and the 10 AARE
 * settings categories inline so AAMaKer's Car Connection screen can host and synchronize every AARE
 * setting directly without launching a separate Activity.
 */
@Composable
fun EmbeddedAareSettingsMenu(onOpenPage: (AareSettingsPage) -> Unit) {
    val ctx = LocalContext.current
    LaunchedEffect(ctx) { AppListCache.warmUp(ctx) }
    val state by ProjectionService.state.collectAsState()
    var refresh by remember { mutableIntStateOf(0) }
    val lifecycle = androidx.compose.ui.platform.LocalLifecycleOwner.current
    DisposableEffect(lifecycle) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) refresh++
        }
        lifecycle.lifecycle.addObserver(observer)
        onDispose { lifecycle.lifecycle.removeObserver(observer) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Setup(state, refresh, { refresh++ }, onOpenPage)
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
        ) {
            val pages = AareSettingsPage.entries.filter { it != AareSettingsPage.ABOUT && it.parent == null }
            pages.forEachIndexed { idx, p ->
                CategoryRow(p) { onOpenPage(p) }
                if (idx < pages.lastIndex) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
        }
    }
}

/**
 * Renders an individual [AareSettingsPage] inline inside AAMaKer's Car Connection screen,
 * synchronized in real time with `Settings(ctx)` and `CarConnectionModeManager`.
 *
 * When [deduplicateHostManagedItems] is `true` (used when embedded inside AAMaKer), sections already
 * managed by AAMaKer's top-level Car Connection & Advanced Settings screens (Wireless Hub, Companion
 * auto-start, Google Android Auto package freeze, duplicate Default Nav App card, and Certificate
 * manager) are omitted so there is zero UI duplication.
 */
@Composable
fun EmbeddedAareSettingsPageContent(
    page: AareSettingsPage,
    onBack: () -> Unit,
    onSettingsChanged: () -> Unit = {},
    showTopBar: Boolean = false,
    deduplicateHostManagedItems: Boolean = true,
) {
    val ctx = LocalContext.current
    val settings = remember { Settings(ctx) }
    val certs = remember { CertificateStore(ctx) }
    val state by ProjectionService.state.collectAsState()
    var refresh by remember { mutableIntStateOf(0) }
    var settingsGeneration by remember { mutableIntStateOf(0) }

    val lifecycle = androidx.compose.ui.platform.LocalLifecycleOwner.current
    DisposableEffect(lifecycle, settings) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                refresh++
                onSettingsChanged()
            }
        }
        val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            onSettingsChanged()
        }
        lifecycle.lifecycle.addObserver(observer)
        settings.registerListener(prefListener)
        onDispose {
            lifecycle.lifecycle.removeObserver(observer)
            settings.unregisterListener(prefListener)
        }
    }

    var subPage by rememberSaveable(page) { mutableStateOf<AareSettingsPage?>(null) }
    val activePage = subPage ?: page

    BackHandler {
        if (subPage != null) subPage = null else onBack()
    }

    key(settingsGeneration) {
        Column(Modifier.fillMaxSize()) {
            if (showTopBar) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { if (subPage != null) subPage = null else onBack() }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.common_back))
                        }
                        Spacer(Modifier.width(6.dp))
                        Icon(activePage.icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(activePage.titleRes), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(activePage.subtitleRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            }
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                when (activePage) {
                    AareSettingsPage.CAR_SCREEN -> {
                        item { CarScreenSettings(settings, refresh) { subPage = AareSettingsPage.FACES } }
                        item { TouchCalibrationCard() }
                        item { BleKnobCard(settings) }
                    }
                    AareSettingsPage.FACES -> item { FacesSettings(settings) }
                    AareSettingsPage.APPS -> item {
                        AppsCard(settings, showDefaultNavSection = true)
                    }
                    AareSettingsPage.ASSISTANT -> item { AssistantCard(settings) }
                    AareSettingsPage.MESSAGES -> item { MessageSettings(settings, refresh) }
                    AareSettingsPage.AUDIO -> item {
                        AudioSettings(
                            settings = settings,
                            state = state,
                            refresh = refresh,
                            showHostManagedShizukuActions = !deduplicateHostManagedItems,
                            recheck = { refresh++ },
                            openVisuals = { subPage = AareSettingsPage.VISUALS },
                        )
                    }
                    AareSettingsPage.VISUALS -> item { VisualizerSection(settings) }
                    AareSettingsPage.CONNECTION -> item {
                        ConnectionSettings(
                            settings = settings,
                            refresh = refresh,
                            showHostManagedItems = !deduplicateHostManagedItems,
                        )
                    }
                    AareSettingsPage.CAR_DATA -> item { CarDataCard() }
                    AareSettingsPage.HOME_ACTIONS -> item { HomeActionsSettings() }
                    AareSettingsPage.ADVANCED -> {
                        item { RootCard(settings) }
                        item { HeadUnitServerSettings(settings) }
                        if (!deduplicateHostManagedItems) {
                            item { CertificatesCard(certs, state) }
                        }
                        item { VehicleOverridesCard() }
                        item { CarQuirksCard(settings) }
                        item { LogCard() }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) item { DeveloperLogCard() }
                        item { SettingsBackupCard(settings) { settingsGeneration++; onSettingsChanged() } }
                        item { CarButtonsCard(settings) }
                    }
                    AareSettingsPage.ABOUT -> item { AboutScreen() }
                }
            }
        }
    }
}

@Composable
private fun Home() {
    val ctx = LocalContext.current
    val settings = remember { Settings(ctx) }
    val certs = remember { CertificateStore(ctx) }
    val state by ProjectionService.state.collectAsState()
    var refresh by remember { mutableIntStateOf(0) }
    var page by rememberSaveable { mutableStateOf<Page?>(null) }
    // Bumped after a settings import: every card below is rebuilt and re-reads Settings, instead of
    // showing (and, on the next tap, writing back) the values it remembered from before.
    var settingsGeneration by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { ProjectionService.startIdleIfEnabled(ctx); ProjectionService.probeUsb(ctx); ProjectionService.probeWireless(ctx); CertificateUpdates.refresh(ctx) }
    // Re-check permissions, capture methods, Shizuku and root whenever the user comes back to the app.
    val lifecycle = androidx.compose.ui.platform.LocalLifecycleOwner.current
    DisposableEffect(lifecycle) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) { Privileged.refresh(ctx); refresh++ }
        }
        lifecycle.lifecycle.addObserver(observer)
        onDispose { lifecycle.lifecycle.removeObserver(observer) }
    }
    BackHandler(enabled = page != null) { page = page?.parent }
    OldAndroidNotice(settings)

    key(settingsGeneration) { AnimatedContent(page, label = "page", transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(100)) }) { p ->
        if (p == null) {
            LazyColumn(
                Modifier.fillMaxSize().systemBarsPadding(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item { Header() }
                item { UpdateBanner() }
                item { CertificateExpiryBanner() }
                item { StatusCard(state) }
                item { Setup(state, refresh, { refresh++ }) { page = it } }
                item {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceContainer)) {
                        Page.entries.filter { it.parent == null }.forEach { CategoryRow(it) { page = it } }
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize().systemBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { page = p.parent }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.common_back)) }
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(p.titleRes), style = MaterialTheme.typography.titleLarge)
                }
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    when (p) {
                        Page.CAR_SCREEN -> {
                            item { CarScreenSettings(settings, refresh) { page = Page.FACES } }
                            item { TouchCalibrationCard() }
                            item { BleKnobCard(settings) }
                        }
                        Page.FACES -> item { FacesSettings(settings) }
                        Page.APPS -> item { AppsCard(settings) }
                        Page.ASSISTANT -> item { AssistantCard(settings) }
                        Page.MESSAGES -> item { MessageSettings(settings, refresh) }
                        Page.AUDIO -> item { AudioSettings(settings, state, refresh, recheck = { refresh++ }) { page = Page.VISUALS } }
                        Page.VISUALS -> item { VisualizerSection(settings) }
                        Page.CONNECTION -> item { ConnectionSettings(settings, refresh) }
                        Page.CAR_DATA -> item { CarDataCard() }
                        Page.HOME_ACTIONS -> item { HomeActionsSettings() }
                        Page.ADVANCED -> {
                            item { RootCard(settings) }
                            item { HeadUnitServerSettings(settings) }
                            item { CertificatesCard(certs, state) }
                            item { VehicleOverridesCard() }
                            item { CarQuirksCard(settings) }
                            item { LogCard() }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) item { DeveloperLogCard() }
                            item { SettingsBackupCard(settings) { settingsGeneration++ } }
                            item { CarButtonsCard(settings) }
                        }
                        Page.ABOUT -> item { AboutScreen() }
                    }
                }
            }
        }
    } }
}

@Composable
private fun CategoryRow(page: Page, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(page.icon, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(page.titleRes), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(page.subtitleRes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Header() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.DirectionsCar, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(stringResource(R.string.aare_engine_name), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.setup_tagline), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun Section(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(20.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        content()
    }
}

/** A quiet warning when a newer release is on GitHub: tap to view it, or dismiss it. No popup. */
@Composable
private fun UpdateBanner() {
    val ctx = LocalContext.current
    val update by UpdateChecker.available.collectAsState()
    update?.let { u ->
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.tertiaryContainer)
                .clickable { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u.url))) }
                .padding(start = 18.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.SystemUpdate, null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.update_available_title, u.version), style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onTertiaryContainer)
                Text(stringResource(R.string.update_available_subtitle, net.prototux.aare.BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
            }
            IconButton(onClick = { UpdateChecker.dismiss(ctx) }) {
                Icon(Icons.Rounded.Close, stringResource(R.string.common_dismiss), tint = MaterialTheme.colorScheme.onTertiaryContainer)
            }
        }
    }
}

/** The Google-issued certificate expires soon or has expired (see CertificateUpdates): tap to download a newer one. */
@Composable
private fun CertificateExpiryBanner() {
    val ctx = LocalContext.current
    val expiring by CertificateUpdates.expiring.collectAsState()
    expiring?.let { e ->
        val date = DateFormat.getDateInstance().format(e.notAfter)
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.errorContainer)
                .clickable { ctx.startService(Intent(ctx, ProjectionService::class.java).setAction(ProjectionService.ACTION_DOWNLOAD_CERT)) }
                .padding(start = 18.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Warning, null, tint = MaterialTheme.colorScheme.onErrorContainer)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(if (e.expired) R.string.cert_expired_banner_title else R.string.cert_expiring_banner_title, date),
                    style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onErrorContainer)
                Text(stringResource(R.string.cert_expiry_banner_subtitle),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
            }
            IconButton(onClick = { CertificateUpdates.dismiss(ctx) }) {
                Icon(Icons.Rounded.Close, stringResource(R.string.common_dismiss), tint = MaterialTheme.colorScheme.onErrorContainer)
            }
        }
    }
}

/**
 * Once per launch on Android 7 (minSdk 24; Android 8 is otherwise the baseline): what falls
 * back to an older, more limited method there. "Don't show again" persists in [Settings]; OK
 * alone shows it again next launch.
 */
@Composable
private fun OldAndroidNotice(settings: Settings) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O || settings.oldAndroidNoticeDismissed) return
    var open by remember { mutableStateOf(true) }
    if (!open) return
    var dontShowAgain by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(stringResource(R.string.setup_old_android_title)) },
        text = {
            Column {
                Text(stringResource(R.string.setup_old_android_message), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(12.dp))
                Toggle(stringResource(R.string.setup_old_android_dont_show_again), "", dontShowAgain) { dontShowAgain = it }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (dontShowAgain) settings.oldAndroidNoticeDismissed = true
                open = false
            }) { Text(stringResource(R.string.common_ok)) }
        },
    )
}

@Composable
private fun StatusCard(state: ProjectionService.State) {
    val ctx = LocalContext.current
    val bg = if (state.connected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(bg).padding(24.dp)) {
        Text(if (state.connected) state.status else stringResource(R.string.notif_status_not_connected), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(6.dp))
        val certLabel = stringResource(R.string.setup_status_certificate, state.certificate)
        val disconnectedHint = stringResource(R.string.setup_status_disconnected_hint)
        val detail = when {
            state.connected -> listOf(state.transport, state.video, certLabel).filter { it.isNotBlank() }.joinToString("\n")
            else -> disconnectedHint
        }
        Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        state.lastError?.let {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.setup_status_last_error, it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        // The same Trust as the notification's, for when notifications are off.
        state.pendingTrust?.let { p ->
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.notif_trust_reconnect_suffix, stringResource(R.string.notif_trust_warning)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            val trustLabel = stringResource(if (p.changed) R.string.setup_trust_new_cert else R.string.setup_trust_head_unit)
            Pill(stringResource(R.string.setup_trust_fingerprint_suffix, trustLabel, p.fingerprint.take(16)), null) { ProjectionService.trust(ctx, p.peerKey, p.fingerprint) }
        }
        Spacer(Modifier.height(16.dp))
        // Disconnect goes below the preview when both don't fit: squeezed beside it, it had no
        // room left and its label wrapped a letter a line.
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill(stringResource(R.string.setup_preview_car_screen), Icons.Rounded.Tv) { ctx.startActivity(Intent(ctx, CarPreviewActivity::class.java)) }
            if (state.connected) Pill(stringResource(R.string.setup_disconnect), null) { ProjectionService.disconnect(ctx) }
        }
    }
}

@Composable
internal fun Pill(label: String, icon: ImageVector?, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.primary).clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let { Icon(it, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
        Text(label, color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelLarge)
    }
}

// ---------------------------------------------------------------- setup checklist

@Composable
private fun Setup(state: ProjectionService.State, refresh: Int, recheck: () -> Unit, open: (Page) -> Unit) {
    val ctx = LocalContext.current
    val activity = ctx as? android.app.Activity
    val settings = remember { Settings(ctx) }
    fun rationale(p: String) = activity != null && ActivityCompat.shouldShowRequestPermissionRationale(activity, p)
    // The rationale of each permission just before the request, and the ones asked for in an earlier one.
    var rationaleBefore by remember { mutableStateOf(emptySet<String>()) }
    var askedBefore by remember { mutableStateOf(emptySet<String>()) }
    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        recheck()
        // Denied twice, a permission is no longer asked for: the request answers at once and the row
        // would seem dead, so open AARE's system settings to grant it there.
        val blocked = activity != null && result.filterValues { !it }.keys.any {
            permissionBlocked(it in rationaleBefore, rationale(it), it in askedBefore)
        }
        if (blocked) ctx.startSafely(appDetails(ctx))
    }
    val runtimePerms = SetupPermissions.forSdk(Build.VERSION.SDK_INT)
    @Suppress("UNUSED_EXPRESSION") refresh
    val privileged = rememberPrivileged()
    // The consent from the collected service state, so the card follows it.
    val rows = SetupChecklist.rows(privileged) { if (it == Capability.SCREEN_CAPTURE) state.audioCapture else it.granted(ctx) }
    // Shown even once everything is granted: the result is the confirmation.
    var granted by remember { mutableStateOf<List<ShizukuSetupClient.Item>?>(null) }
    granted?.let { ShizukuGrantResult(it) { granted = null } }
    if (rows.isEmpty()) return

    val scope = rememberCoroutineScope()
    var granting by remember { mutableStateOf(false) }
    Section(stringResource(R.string.setup_finish_title)) {
        for (row in rows) when (row.item) {
            SetupChecklist.Item.SHIZUKU_GRANT -> Check(stringResource(R.string.shizuku_setup_title),
                stringResource(if (granting) R.string.shizuku_setup_working else R.string.shizuku_setup_subtitle), row.done) {
                if (granting) return@Check
                granting = true
                scope.launch {
                    val result = withContext(Dispatchers.IO) { ShizukuSetupClient(ctx).grantAll() }
                    granting = false
                    if (result == null) Toast.makeText(ctx, R.string.shizuku_setup_helper_failed, Toast.LENGTH_LONG).show()
                    else granted = result
                    recheck()
                }
            }
            SetupChecklist.Item.PERMISSIONS ->
                Check(stringResource(R.string.setup_check_permissions_title), stringResource(R.string.setup_check_permissions_subtitle), row.done) {
                    rationaleBefore = runtimePerms.filter(::rationale).toSet()
                    askedBefore = settings.requestedPermissions
                    settings.requestedPermissions = askedBefore + runtimePerms
                    permissions.launch(runtimePerms.toTypedArray())
                }
            SetupChecklist.Item.NOTIFICATION_ACCESS -> Check(stringResource(R.string.setup_check_notification_access_title),
                stringResource(R.string.setup_check_notification_access_subtitle), row.done) { ctx.openFix(Capability.NOTIFICATION_LISTENER) }
            SetupChecklist.Item.AUDIO ->
                Check(stringResource(R.string.audio_settings_title), stringResource(R.string.setup_check_audio_subtitle), row.done) { open(Page.AUDIO) }
        }
    }
}

/** What "Grant AARE's permissions with Shizuku" did, one line per permission. */
@Composable
private fun ShizukuGrantResult(items: List<ShizukuSetupClient.Item>, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.shizuku_setup_result_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (items.isEmpty()) Text(stringResource(R.string.shizuku_setup_nothing_to_grant))
                items.forEach { item ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (item.ok) Icons.Rounded.CheckCircle else Icons.Rounded.Warning, null, Modifier.size(20.dp),
                            tint = if (item.ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(item.label, style = MaterialTheme.typography.bodyMedium)
                            if (!item.ok) Text(stringResource(R.string.shizuku_setup_not_granted, item.detail),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_ok)) } },
    )
}

@Composable
internal fun Check(title: String, subtitle: String, done: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(enabled = !done, onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, null,
            tint = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!done) Text(stringResource(R.string.setup_action_set_up), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
    }
}

/**
 * Whether a permission the request just denied can no longer be asked for (main setup row). Since Android 11,
 * backing out of the dialog also denies with no rationale, as before any request: so it counts as refused for
 * good only if the rationale went from shown to gone (refused a second time), or it was asked for in an earlier
 * request and still has none (blocked back then).
 */
internal fun permissionBlocked(rationaleBefore: Boolean, rationaleAfter: Boolean, askedBefore: Boolean): Boolean =
    !rationaleAfter && (rationaleBefore || askedBefore)

/** AARE's page in the system settings, where every permission and access can be granted by hand. */
private fun appDetails(ctx: Context) = Capability.appDetails(ctx)

/** Opens the screen that grants [capability] ([Capability.fixIntent]), else AARE's app settings. */
private fun Context.openFix(capability: Capability) {
    val details = appDetails(this)
    val screen = capability.fixIntent(this) ?: details
    startSafely(screen, details.takeUnless { screen.action == it.action })
}

/**
 * Opens a settings screen or a link. Some phones lack the screen (Go builds and OEM ROMs drop some)
 * or have no browser: then [fallback] opens instead, or a short message, rather than a crash. No
 * resolveActivity() check first: package visibility hides browsers from it without a <queries> entry.
 */
internal fun Context.startSafely(intent: Intent, fallback: Intent? = null) {
    val opened = listOfNotNull(intent, fallback).any { runCatching { startActivity(it) }.isSuccess }
    if (!opened) Toast.makeText(this, R.string.setup_nothing_to_open, Toast.LENGTH_SHORT).show()
}

// ---------------------------------------------------------------- settings

@Composable
private fun ConnectionSettings(
    settings: Settings,
    refresh: Int,
    showHostManagedItems: Boolean = true,
) {
    var wireless by remember { mutableStateOf(settings.wireless) }
    var wirelessCompat by remember { mutableStateOf(settings.wirelessCompatibility) }
    var checkUpdates by remember { mutableStateOf(settings.checkUpdates) }
    // What "Check now" found, shown next to it; [checking] while it asks.
    var updateStatus by remember { mutableStateOf<String?>(null) }
    val checking = stringResource(R.string.update_checking)
    var fps60 by remember { mutableStateOf(settings.prefer60fps) }
    var maxH by remember { mutableIntStateOf(settings.maxVideoHeight) }
    var forceH264 by remember { mutableStateOf(settings.forceH264) }
    var softwareH264 by remember { mutableStateOf(settings.softwareH264Encoder) }
    var constantBitrate by remember { mutableStateOf(settings.constantBitrateVideo) }
    var resume by remember { mutableStateOf(settings.resumeMedia) }
    var stopAudioOnDisconnect by remember { mutableStateOf(settings.stopAudioOnDisconnect) }
    var pauseWhileRecording by remember { mutableStateOf(settings.pauseWhileRecording) }
    var callsOnSpeaker by remember { mutableStateOf(settings.callsOnPhoneSpeaker) }
    var resumeAfterCall by remember { mutableStateOf(settings.resumeAfterCall) }
    var callsToCar by remember { mutableStateOf(settings.callsToCar) }
    var autoPair by remember { mutableStateOf(settings.autoPairCarBluetooth) }
    var cars by remember { mutableStateOf(settings.knownCars) }
    // The car "Forget" was pressed for, asked about first.
    var forgetting by remember { mutableStateOf<String?>(null) }
    var carGps by remember { mutableStateOf(settings.carGpsForPhone) }
    var btAddr by remember { mutableStateOf(settings.phoneBluetoothAddress) }
    val ctx = LocalContext.current
    val pinned = remember { net.prototux.aare.PinnedHeadUnits(ctx) }
    var pins by remember { mutableStateOf(pinned.all) }
    // A head unit trusted from the notification while this screen is open shows up right away.
    DisposableEffect(pinned) { onDispose(pinned.listen { pins = pinned.all }) }
    // Read here, not in the Section's lambda, so coming back from Developer options re-checks it.
    @Suppress("UNUSED_EXPRESSION") refresh
    val mockAllowed = Capability.MOCK_LOCATION.granted(ctx)
    val backgroundLocation = Capability.BACKGROUND_LOCATION.granted(ctx)
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Section(stringResource(R.string.setup_section_connecting)) {
            if (showHostManagedItems) {
                Toggle(stringResource(R.string.setup_toggle_wireless_title), stringResource(R.string.setup_toggle_wireless_subtitle), wireless) { wireless = it; settings.wireless = it; if (it) ProjectionService.probeWireless(ctx) }
                if (wireless) {
                    Choices(stringResource(R.string.setup_choice_wireless_compat), listOf(
                        HandshakeChoice.AUTO to stringResource(R.string.setup_choice_wireless_compat_auto),
                        HandshakeChoice.BUILT_IN to stringResource(R.string.setup_choice_wireless_compat_builtin),
                        HandshakeChoice.ADAPTER to stringResource(R.string.setup_choice_wireless_compat_adapter),
                    ), wirelessCompat) { wirelessCompat = it; settings.wirelessCompatibility = it }
                    Text(stringResource(R.string.setup_hint_wireless_compat), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                }
            }
            Toggle(stringResource(R.string.setup_toggle_resume_music_title), stringResource(R.string.setup_toggle_resume_music_subtitle), resume) { resume = it; settings.resumeMedia = it }
            Toggle(stringResource(R.string.setup_toggle_stop_audio_disconnect_title), stringResource(R.string.setup_toggle_stop_audio_disconnect_subtitle), stopAudioOnDisconnect) {
                stopAudioOnDisconnect = it; settings.stopAudioOnDisconnect = it
            }
            Toggle(stringResource(R.string.setup_toggle_pause_while_recording_title), stringResource(R.string.setup_toggle_pause_while_recording_subtitle), pauseWhileRecording) {
                pauseWhileRecording = it; settings.pauseWhileRecording = it
            }
            Toggle(stringResource(R.string.setup_toggle_calls_speaker_title), stringResource(R.string.setup_toggle_calls_speaker_subtitle), callsOnSpeaker) {
                callsOnSpeaker = it; settings.callsOnPhoneSpeaker = it
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Toggle(stringResource(R.string.setup_toggle_resume_after_call_title), stringResource(R.string.setup_toggle_resume_after_call_subtitle), resumeAfterCall) {
                    resumeAfterCall = it; settings.resumeAfterCall = it
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !callsOnSpeaker) {
                Toggle(stringResource(R.string.setup_toggle_calls_to_car_title), stringResource(R.string.setup_toggle_calls_to_car_subtitle), callsToCar) {
                    callsToCar = it; settings.callsToCar = it
                }
            }
            Toggle(stringResource(R.string.setup_toggle_auto_pair_title), stringResource(R.string.setup_toggle_auto_pair_subtitle), autoPair) {
                autoPair = it; settings.autoPairCarBluetooth = it
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(btAddr, { btAddr = it; settings.phoneBluetoothAddress = it.trim() }, Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.setup_bt_address_label)) },
                supportingText = { Text(stringResource(R.string.setup_bt_address_hint)) },
                singleLine = true)
        }
        if (showHostManagedItems && wireless && CarCompanion.supported(ctx)) CompanionCars(settings, pins.keys)
        if (showHostManagedItems) AndroidAutoCard(refresh)
        // Builds without the check (stores that update the app themselves) have nothing to set here.
        if (BuildConfig.UPDATE_CHECK) Section(stringResource(R.string.setup_section_updates)) {
            Toggle(stringResource(R.string.setup_toggle_updates_title), stringResource(R.string.setup_toggle_updates_subtitle), checkUpdates) {
                checkUpdates = it; settings.checkUpdates = it; UpdateChecker.refresh(ctx, force = it)
                updateStatus = null
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(enabled = checkUpdates && updateStatus != checking, onClick = {
                    updateStatus = checking
                    UpdateChecker.checkNow(ctx) { r ->
                        updateStatus = when {
                            r.version == null -> ctx.getString(R.string.update_check_failed)
                            r.newer -> ctx.getString(R.string.update_check_available, r.version)
                            else -> ctx.getString(R.string.update_check_latest, BuildConfig.VERSION_NAME)
                        }
                    }
                }) { Text(stringResource(R.string.update_check_now)) }
                updateStatus?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Section(stringResource(R.string.setup_section_location)) {
            val locationPrivileged = rememberPrivileged()
            if (locationPrivileged.locationBridge) {
                var bridge by remember { mutableStateOf(settings.locationForCarApps) }
                Toggle(stringResource(R.string.setup_toggle_location_for_car_apps_title), stringResource(R.string.setup_toggle_location_for_car_apps_subtitle), bridge) {
                    bridge = it; settings.locationForCarApps = it
                }
            }
            if (locationPrivileged.locationSwitch) {
                var locationOn by remember { mutableStateOf(settings.locationOnInCar) }
                Toggle(stringResource(R.string.setup_toggle_location_on_title), stringResource(R.string.setup_toggle_location_on_subtitle), locationOn) {
                    locationOn = it; settings.locationOnInCar = it
                }
                var locationOff by remember { mutableStateOf(settings.locationOffAfterCar) }
                Toggle(stringResource(R.string.setup_toggle_location_off_title), stringResource(R.string.setup_toggle_location_off_subtitle), locationOff) {
                    locationOff = it; settings.locationOffAfterCar = it
                }
                if (locationOff) {
                    var offAlways by remember { mutableStateOf(settings.locationOffAlways) }
                    Toggle(stringResource(R.string.setup_toggle_location_off_always_title), stringResource(R.string.setup_toggle_location_off_always_subtitle), offAlways) {
                        offAlways = it; settings.locationOffAlways = it
                    }
                }
            }
            Toggle(stringResource(R.string.setup_toggle_car_gps_title), stringResource(R.string.setup_toggle_car_gps_subtitle), carGps) {
                carGps = it; settings.carGpsForPhone = it
            }
            if (carGps) Check(stringResource(R.string.setup_check_mock_location_title), stringResource(R.string.setup_check_mock_location_subtitle), mockAllowed) {
                ctx.openFix(Capability.MOCK_LOCATION)
            }
            if (Capability.BACKGROUND_LOCATION.appliesOn(Build.VERSION.SDK_INT)) {
                Check(stringResource(R.string.setup_check_background_location_title), stringResource(R.string.setup_check_background_location_subtitle),
                    backgroundLocation) { ctx.openFix(Capability.BACKGROUND_LOCATION) }
            }
        }
        Section(stringResource(R.string.setup_section_video)) {
            Toggle(stringResource(R.string.setup_toggle_60fps_title), stringResource(R.string.setup_toggle_60fps_subtitle), fps60) { fps60 = it; settings.prefer60fps = it }
            Choices(stringResource(R.string.setup_choice_max_resolution), listOf(480, 720, 1080, 1440).map { "$it" to "${it}p" }, "$maxH") {
                maxH = it.toInt(); settings.maxVideoHeight = maxH
            }
            Text(stringResource(R.string.setup_hint_lower_resolution), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Toggle(stringResource(R.string.setup_toggle_force_h264_title), stringResource(R.string.setup_toggle_force_h264_subtitle), forceH264) { forceH264 = it; settings.forceH264 = it }
            if (forceH264) {
                Toggle(stringResource(R.string.setup_toggle_software_h264_title), stringResource(R.string.setup_toggle_software_h264_subtitle), softwareH264) {
                    softwareH264 = it; settings.softwareH264Encoder = it
                }
            }
            Toggle(stringResource(R.string.setup_toggle_constant_bitrate_title), stringResource(R.string.setup_toggle_constant_bitrate_subtitle), constantBitrate) {
                constantBitrate = it; settings.constantBitrateVideo = it
            }
        }
        Section(stringResource(R.string.setup_section_your_cars)) {
            if (cars.isEmpty()) Text(stringResource(R.string.setup_cars_empty), style = MaterialTheme.typography.bodyMedium)
            cars.entries.sortedByDescending { it.value }.forEach { (name, time) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.DirectionsCar, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(name, style = MaterialTheme.typography.bodyLarge)
                        Text(stringResource(R.string.setup_car_last_connected, DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(time)),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { forgetting = name }) { Text(stringResource(R.string.setup_action_forget)) }
                }
            }
            forgetting?.let { name ->
                AlertDialog(
                    onDismissRequest = { forgetting = null },
                    title = { Text(stringResource(R.string.setup_forget_car_title, name)) },
                    text = { Text(stringResource(R.string.setup_forget_car_body)) },
                    confirmButton = {
                        TextButton(onClick = { settings.forgetCar(name); cars = settings.knownCars; forgetting = null }) {
                            Text(stringResource(R.string.setup_action_forget))
                        }
                    },
                    dismissButton = { TextButton(onClick = { forgetting = null }) { Text(stringResource(R.string.common_cancel)) } },
                )
            }
        }
        Section(stringResource(R.string.setup_section_trusted_head_units)) {
            Text(stringResource(R.string.setup_trusted_head_units_hint),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (pins.isEmpty()) Text(stringResource(R.string.setup_trusted_head_units_empty), style = MaterialTheme.typography.bodyMedium)
            // The trusted head unit "Forget" was pressed for (its key), asked about first.
            var forgettingPin by remember { mutableStateOf<String?>(null) }
            forgettingPin?.let { key ->
                AlertDialog(
                    onDismissRequest = { forgettingPin = null },
                    title = { Text(stringResource(R.string.setup_forget_car_title, headUnitLabel(ctx, key))) },
                    text = { Text(stringResource(R.string.setup_forget_trusted_body)) },
                    confirmButton = {
                        TextButton(onClick = { pinned.forget(key); pins = pinned.all; forgettingPin = null }) {
                            Text(stringResource(R.string.setup_action_forget))
                        }
                    },
                    dismissButton = { TextButton(onClick = { forgettingPin = null }) { Text(stringResource(R.string.common_cancel)) } },
                )
            }
            pins.entries.sortedBy { it.key }.forEach { (key, shas) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(headUnitLabel(ctx, key), style = MaterialTheme.typography.bodyLarge)
                        // stringResource can't run inside joinToString's lambda: get the template once, format each.
                        val fpTemplate = stringResource(R.string.setup_sha256_fingerprint)
                        Text(shas.joinToString { fpTemplate.format(it.take(16)) }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { forgettingPin = key }) { Text(stringResource(R.string.setup_action_forget)) }
                }
            }
        }
    }
}

/**
 * One-tap wireless: cars associated as companion devices start the wireless connection when their
 * Bluetooth connects, and can have their Wi-Fi approved through Shizuku. Offered for the cars
 * already used wirelessly: their Bluetooth address is a trusted head unit's key.
 */
@Composable
private fun CompanionCars(settings: Settings, trustedKeys: Set<String>) {
    val ctx = LocalContext.current
    var cars by remember { mutableStateOf(CarCompanion.cars(ctx)) }
    var shizukuWifi by remember { mutableStateOf(settings.companionWifiShizuku) }
    var failure by remember { mutableStateOf<String?>(null) }
    // The association's own callback reports the result; this only notices a dismissed dialog.
    val confirm = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { cars = CarCompanion.cars(ctx) }
    val candidates = trustedKeys.map { it.uppercase() }.filter { android.bluetooth.BluetoothAdapter.checkBluetoothAddress(it) && cars.none { c -> c.address == it } }.sorted()
    Section(stringResource(R.string.setup_section_companion)) {
        Text(stringResource(R.string.setup_companion_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        cars.forEach { car ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.DirectionsCar, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(14.dp))
                Text(car.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                TextButton(onClick = { CarCompanion.remove(ctx, car); cars = CarCompanion.cars(ctx) }) { Text(stringResource(R.string.setup_action_forget)) }
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) candidates.forEach { address ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(headUnitLabel(ctx, address), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                TextButton(onClick = {
                    failure = null
                    CarCompanion.associate(ctx, address,
                        onPending = { confirm.launch(IntentSenderRequest.Builder(it).build()) },
                        onDone = { ok, why -> cars = CarCompanion.cars(ctx); failure = if (ok) null else why.orEmpty() })
                }) { Text(stringResource(R.string.setup_action_associate)) }
            }
        }
        if (cars.isEmpty() && candidates.isEmpty()) Text(stringResource(R.string.setup_companion_empty), style = MaterialTheme.typography.bodyMedium)
        failure?.let { Text(stringResource(R.string.setup_companion_failed, it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
        if (cars.isNotEmpty()) Toggle(stringResource(R.string.setup_toggle_companion_shizuku_title), stringResource(R.string.setup_toggle_companion_shizuku_subtitle), shizukuWifi) {
            shizukuWifi = it; settings.companionWifiShizuku = it
        }
    }
}

/**
 * Google's Android Auto answers the same cars: switch it off, and on again, through Shizuku
 * (pm disable-user / pm enable, never uninstalling it or clearing its data). Hidden when it isn't installed.
 */
@Composable
private fun AndroidAutoCard(refresh: Int) {
    val ctx = LocalContext.current
    val client = remember { ShizukuSetupClient(ctx) }
    var changed by remember { mutableIntStateOf(0) }
    val state = remember(refresh, changed) { client.androidAutoState() }
    if (state == ShizukuSetup.AndroidAutoState.NOT_INSTALLED) return
    val shizuku = rememberPrivileged().setupGrants
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<String?>(null) }
    var confirm by remember { mutableStateOf(false) }
    fun setEnabled(enabled: Boolean) {
        busy = true
        failure = null
        scope.launch {
            failure = withContext(Dispatchers.IO) { client.setAndroidAutoEnabled(enabled) }
            busy = false
            changed++
        }
    }
    Section(stringResource(R.string.aa_section_title)) {
        val enabled = state == ShizukuSetup.AndroidAutoState.ENABLED
        Text(stringResource(if (enabled) R.string.aa_state_enabled else R.string.aa_state_disabled), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(12.dp))
        when {
            busy -> Text(stringResource(R.string.aa_working), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            !shizuku -> {
                Text(stringResource(R.string.aa_needs_shizuku), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = {
                    ctx.startSafely(Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", ShizukuSetup.ANDROID_AUTO, null)))
                }) { Text(stringResource(R.string.aa_app_info)) }
            }
            enabled -> Pill(stringResource(R.string.aa_action_disable), null) { confirm = true }
            else -> Pill(stringResource(R.string.aa_action_enable), null) { setEnabled(true) }
        }
        failure?.let {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.aa_failed, it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text(stringResource(R.string.aa_confirm_title)) },
        text = { Text(stringResource(R.string.aa_confirm_text)) },
        confirmButton = { TextButton(onClick = { confirm = false; setEnabled(false) }) { Text(stringResource(R.string.aa_confirm_action)) } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text(stringResource(R.string.common_cancel)) } },
    )
}

/** A trusted head unit's key as the user knows it: the paired car's name, the USB accessory, or the developer server. */
@android.annotation.SuppressLint("MissingPermission") // wrapped: without BLUETOOTH_CONNECT the address is shown
private fun headUnitLabel(ctx: android.content.Context, key: String): String = when {
    key == "tcp" -> ctx.getString(R.string.huserver_label)
    key.startsWith("usb:") -> key.removePrefix("usb:").replace('|', ' ').trim().ifBlank { key }
    else -> runCatching { ctx.getSystemService(android.bluetooth.BluetoothManager::class.java)?.adapter?.getRemoteDevice(key)?.name }.getOrNull() ?: key
}

/**
 * Root for the whole app (see Root): off until the user turns it on, which asks the root manager
 * once. Before that AARE only looks for su, to say whether there is any. Allowed but refused by su
 * since (in this run) shows as off and refused, so turning it on asks again.
 */
@Composable
private fun RootCard(settings: Settings) {
    val ctx = LocalContext.current
    val privileged = rememberPrivileged()
    var allowed by remember { mutableStateOf(settings.rootAllowed) }
    var asking by remember { mutableStateOf(false) }
    var refused by remember { mutableStateOf(false) }
    // No answer in time (a prompt left open) isn't a refusal: say so, and root stays unmarked.
    var noAnswer by remember { mutableStateOf(false) }
    val found = remember { Root.found() }
    val usable = allowed && !privileged.rootRefused
    Section(stringResource(R.string.root_title)) {
        Toggle(stringResource(R.string.root_toggle_title), stringResource(when {
            asking -> R.string.root_asking
            usable -> R.string.root_allowed
            refused || privileged.rootRefused -> R.string.root_refused
            noAnswer -> R.string.root_no_answer
            found -> R.string.root_found
            else -> R.string.root_not_found
        }), usable) { on ->
            if (!on) {
                Root.forbid(ctx)
                allowed = false
            } else if (!asking) {
                asking = true
                refused = false
                noAnswer = false
                Root.ask(ctx) { granted ->
                    asking = false
                    allowed = granted
                    // Root.ask marks a clear no in Privileged before calling back; anything else timed out.
                    refused = !granted && Privileged.state.value.rootRefused
                    noAnswer = !granted && !refused
                }
            }
        }
    }
}

/** Android Auto's developer "head unit server": for the desktop head unit and other test tools. */
@Composable
private fun HeadUnitServerSettings(settings: Settings) {
    val ctx = LocalContext.current
    var huServer by remember { mutableStateOf(settings.headUnitServer) }
    var lan by remember { mutableStateOf(settings.headUnitServerLan) }
    // The service switches the LAN option off when a session ends: pick that up.
    val connected = ProjectionService.state.collectAsState().value.connected
    LaunchedEffect(connected) { lan = settings.headUnitServerLan }
    var lanOnce by remember { mutableStateOf(settings.headUnitServerLanOnce) }
    var mirror by remember { mutableStateOf(settings.headUnitServerMirror) }
    var localhost by remember { mutableStateOf(settings.headUnitServerLocalhost) }
    Section(stringResource(R.string.huserver_label)) {
        Toggle(stringResource(R.string.huserver_label), stringResource(R.string.huserver_toggle_subtitle), huServer) {
            huServer = it; settings.headUnitServer = it
            // Off only closes the listener: the service stays for a session, a wireless attempt or the
            // audio consent, and goes away by itself when it has nothing left.
            ProjectionService.startIdleIfEnabled(ctx)
        }
        if (huServer) Toggle(stringResource(R.string.huserver_toggle_network_title), stringResource(R.string.huserver_toggle_network_subtitle), lan) {
            lan = it; settings.headUnitServerLan = it
            ProjectionService.startIdleIfEnabled(ctx)
        }
        if (huServer) Toggle(stringResource(R.string.huserver_toggle_lanonce_title), stringResource(R.string.huserver_toggle_lanonce_subtitle), lanOnce) {
            lanOnce = it; settings.headUnitServerLanOnce = it
        }
        if (huServer) Toggle(stringResource(R.string.huserver_toggle_mirror_title), stringResource(R.string.huserver_toggle_mirror_subtitle), mirror) {
            mirror = it; settings.headUnitServerMirror = it
        }
        if (huServer) Toggle(stringResource(R.string.huserver_toggle_localhost_title), stringResource(R.string.huserver_toggle_localhost_subtitle), localhost) {
            localhost = it; settings.headUnitServerLocalhost = it
            ProjectionService.startIdleIfEnabled(ctx)
        }
    }
}

@Composable
private fun MessageSettings(settings: Settings, refresh: Int) {
    val ctx = LocalContext.current
    var banners by remember { mutableStateOf(settings.messageBanners) }
    var groups by remember { mutableStateOf(settings.groupMessages) }
    var aloud by remember { mutableStateOf(settings.readMessagesAloud) }
    var dnd by remember { mutableStateOf(settings.dndWhileDriving) }
    var autoReply by remember { mutableStateOf(settings.autoReply) }
    var voiceReply by remember { mutableStateOf(settings.voiceReply) }
    var replyText by remember { mutableStateOf(settings.autoReplyText) }
    @Suppress("UNUSED_EXPRESSION") refresh
    val access = Capability.NOTIFICATION_LISTENER.granted(ctx)
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
    Section(stringResource(R.string.msg_settings_title)) {
        if (!access) Check(stringResource(R.string.setup_check_notification_access_title), stringResource(R.string.msg_check_notification_access_subtitle), false) {
            ctx.openFix(Capability.NOTIFICATION_LISTENER)
        }
        Toggle(stringResource(R.string.msg_toggle_banners_title), stringResource(R.string.msg_toggle_banners_subtitle), banners) { banners = it; settings.messageBanners = it }
        Toggle(stringResource(R.string.msg_toggle_group_title), stringResource(R.string.msg_toggle_group_subtitle), groups) { groups = it; settings.groupMessages = it }
        Toggle(stringResource(R.string.msg_toggle_read_aloud_title), stringResource(R.string.msg_toggle_read_aloud_subtitle), aloud) { aloud = it; settings.readMessagesAloud = it }
        // Which apps' messages show in the car: all of them until one is switched off.
        val initialMsgApps = remember(ctx) { AppListCache.peek(ctx)?.messagingApps.orEmpty() }
        val apps by produceState(initialMsgApps) {
            value = AppListCache.getOrLoad(ctx).messagingApps
        }
        var muted by remember { mutableStateOf(settings.mutedMessageApps) }
        if (apps.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.msg_apps_title), style = MaterialTheme.typography.titleSmall)
            apps.forEach { app ->
                Toggle(app.label, stringResource(R.string.msg_apps_subtitle), app.packageName !in muted) { on ->
                    muted = if (on) muted - app.packageName else muted + app.packageName
                    settings.mutedMessageApps = muted
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.msg_hint_apps),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Section(stringResource(R.string.msg_section_while_driving)) {
        Toggle(stringResource(R.string.msg_toggle_dnd_title), stringResource(R.string.msg_toggle_dnd_subtitle), dnd) {
            dnd = it; settings.dndWhileDriving = it
        }
        if (dnd) Check(stringResource(R.string.msg_check_dnd_access_title), stringResource(R.string.msg_check_dnd_access_subtitle), Capability.DO_NOT_DISTURB.granted(ctx)) {
            ctx.openFix(Capability.DO_NOT_DISTURB)
        }
        Toggle(stringResource(R.string.msg_toggle_autoreply_title), stringResource(R.string.msg_toggle_autoreply_subtitle), autoReply) {
            autoReply = it; settings.autoReply = it
        }
        if (autoReply) OutlinedTextField(replyText, { replyText = it; settings.autoReplyText = it }, Modifier.fillMaxWidth().padding(top = 8.dp),
            label = { Text(stringResource(R.string.msg_autoreply_field_label)) }, singleLine = true)
        Toggle(stringResource(R.string.msg_toggle_voice_reply_title), stringResource(R.string.msg_toggle_voice_reply_subtitle), voiceReply) {
            voiceReply = it; settings.voiceReply = it
        }
    }
    }
}

@Composable
internal fun Toggle(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun CarScreenSettings(settings: Settings, refresh: Int, openFaces: () -> Unit) {
    val ctx = LocalContext.current
    var theme by remember { mutableStateOf(settings.carTheme) }
    var nightSource by remember { mutableStateOf(settings.nightSource) }
    var themeId by remember { mutableStateOf(settings.carThemeId) }
    var layoutId by remember { mutableStateOf(settings.carLayoutId) }
    var accent by remember { mutableStateOf(settings.carAccent) }
    var rail by remember { mutableStateOf(settings.railPosition) }
    var chrome by remember { mutableStateOf(settings.carChrome) }
    var phoneScreen by remember { mutableStateOf(settings.phoneScreen) }
    var darkBar by remember { mutableStateOf(settings.darkBar) }
    var hideBar by remember { mutableStateOf(settings.hideBar) }
    var splitScreen by remember { mutableStateOf(settings.splitScreen) }
    var railWidgets by remember { mutableStateOf(RailWidget.parse(settings.railWidgets)) }
    var textSize by remember { mutableStateOf(settings.carTextSize) }
    var controlSize by remember { mutableStateOf(settings.carControlSize) }
    var cards by remember { mutableStateOf(DashCard.parse(settings.dashboardCards)) }
    var mapBig by remember { mutableStateOf(settings.dashboardMapBig) }
    var takeTurns by remember { mutableStateOf(settings.dashboardTakeTurns) }
    var rotate by remember { mutableIntStateOf(settings.dashboardRotateSeconds) }
    LaunchedEffect(Unit) { net.prototux.aare.faces.FaceStore.load(ctx) }
    val own by net.prototux.aare.faces.FaceStore.own.collectAsState()
    val ownCards = remember(own) { own.mapNotNull { f -> f.spec?.let { net.prototux.aare.ui.car.FaceCard(f.id).id to it.name } }.toMap() }
    var dashCustom by remember { mutableStateOf(settings.dashboardCustom) }
    var passenger by remember { mutableStateOf(settings.ignoreDriving) }
    var weather by remember { mutableStateOf(settings.showWeather) }
    var agendaCount by remember { mutableStateOf(settings.calendarAgendaCount) }
    var wallpaper by remember { mutableStateOf(settings.wallpaper) }
    var mapInset by remember { mutableStateOf(settings.mapCardBottomInset) }
    val scope = rememberCoroutineScope()
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            val ok = withContext(Dispatchers.IO) { saveWallpaper(ctx, uri) }
            if (ok) {
                // Through "none", so the car reloads the photo even if one was already set.
                settings.wallpaper = "none"; settings.wallpaper = Settings.WALLPAPER_CUSTOM
                wallpaper = Settings.WALLPAPER_CUSTOM
            } else {
                Toast.makeText(ctx, R.string.setup_wallpaper_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }
    @Suppress("UNUSED_EXPRESSION") refresh
    val touch = Capability.ACCESSIBILITY_TOUCH.granted(ctx)
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Section(stringResource(R.string.setup_section_look)) {
            StyleChoices(
                themeId, layoutId, accent,
                choice = { title, options, selected, onSelect -> Choices(title, options, selected, onSelect) },
                onChange = { t, l -> themeId = t; layoutId = l; settings.carThemeId = t; settings.carLayoutId = l },
                onAccent = { accent = it; settings.carAccent = it },
                select = { title, options, selected, onSelect -> Select(title, options, selected, ::styleSwatch, onSelect) },
            )
            Spacer(Modifier.height(12.dp))
            Choices(stringResource(R.string.setup_choice_colors), listOf(Settings.THEME_AUTO to stringResource(R.string.setup_choice_colors_auto), Settings.THEME_DARK to stringResource(R.string.setup_choice_dark), Settings.THEME_LIGHT to stringResource(R.string.setup_choice_light)), theme) {
                theme = it; settings.carTheme = it
            }
            // Only matters with "Car's day/night": a fixed theme has no night mode to source.
            if (theme == Settings.THEME_AUTO) {
                Spacer(Modifier.height(12.dp))
                Choices(stringResource(R.string.setup_choice_night_source), listOf(
                    Settings.NIGHT_SOURCE_CAR to stringResource(R.string.setup_choice_night_source_car),
                    Settings.NIGHT_SOURCE_LIGHT_SENSOR to stringResource(R.string.setup_choice_night_source_light_sensor),
                ), nightSource) { nightSource = it; settings.nightSource = it }
            }
            Spacer(Modifier.height(12.dp))
            Select(stringResource(R.string.setup_choice_bar), listOf(Settings.RAIL_AUTO to stringResource(R.string.setup_choice_bar_auto), Settings.RAIL_LEFT to stringResource(R.string.setup_choice_left), Settings.RAIL_RIGHT to stringResource(R.string.setup_choice_right), Settings.RAIL_BOTTOM to stringResource(R.string.setup_choice_bottom)), rail) {
                rail = it; settings.railPosition = it
            }
            Spacer(Modifier.height(12.dp))
            Choices(stringResource(R.string.setup_choice_status_items), listOf(Settings.CHROME_AUTO to stringResource(R.string.setup_choice_status_items_auto), Settings.CHROME_SHOW to stringResource(R.string.setup_choice_status_items_show), Settings.CHROME_HIDE to stringResource(R.string.setup_choice_status_items_hide)), chrome) {
                chrome = it; settings.carChrome = it
            }
            Text(stringResource(R.string.setup_hint_status_items), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Toggle(stringResource(R.string.setup_toggle_dark_bar_title), stringResource(R.string.setup_toggle_dark_bar_subtitle), darkBar) { darkBar = it; settings.darkBar = it }
            Toggle(stringResource(R.string.setup_toggle_hide_bar_title), stringResource(R.string.setup_toggle_hide_bar_subtitle), hideBar) { hideBar = it; settings.hideBar = it }
            Toggle(stringResource(R.string.setup_toggle_split_screen_title), stringResource(R.string.setup_toggle_split_screen_subtitle), splitScreen) {
                splitScreen = it; settings.splitScreen = it
            }
            Spacer(Modifier.height(12.dp))
            RailWidgetsEditor(railWidgets, 48.dp) { railWidgets = it; settings.railWidgets = it.map(RailWidget::id) }
            Spacer(Modifier.height(12.dp))
            val sizeOptions = listOf(
                CarTextSize.DEFAULT.id to stringResource(R.string.setup_choice_size_default),
                CarTextSize.LARGER.id to stringResource(R.string.setup_choice_size_larger),
                CarTextSize.LARGEST.id to stringResource(R.string.setup_choice_size_largest),
            )
            // Text and control size are independent settings (one changes the font scale, the
            // other CarDimens' touch targets), so a user who needs only one doesn't grow both.
            Choices(stringResource(R.string.setup_choice_text_size), sizeOptions, textSize) { textSize = it; settings.carTextSize = it }
            Spacer(Modifier.height(12.dp))
            Choices(stringResource(R.string.setup_choice_control_size), sizeOptions, controlSize) { controlSize = it; settings.carControlSize = it }
        }
        Section(stringResource(R.string.setup_section_dashboard)) {
            DefaultNavAppField(settings)
            Spacer(Modifier.height(12.dp))
            Select(stringResource(R.string.setup_choice_wallpaper), listOf("none" to stringResource(R.string.setup_wallpaper_none)) + WALLPAPER_NAMES.map { it to it.replaceFirstChar(Char::uppercase) } +
                listOf(Settings.WALLPAPER_CUSTOM to stringResource(R.string.setup_wallpaper_photo)), wallpaper) { choice ->
                if (choice == Settings.WALLPAPER_CUSTOM) photoPicker.launch("image/*")
                else { wallpaper = choice; settings.wallpaper = choice }
            }
            Spacer(Modifier.height(8.dp))
            Toggle(stringResource(R.string.setup_toggle_weather_title), stringResource(R.string.setup_toggle_weather_subtitle), weather) {
                weather = it; settings.showWeather = it
            }
            // Automatic (the cards in order and the big map) or the layouts made in the layout editor;
            // the switch picks what the car shows, and the options for it.
            Spacer(Modifier.height(12.dp))
            Choices(stringResource(R.string.dash_mode_title), listOf("auto" to stringResource(R.string.dash_mode_auto), "custom" to stringResource(R.string.dash_mode_custom)),
                if (dashCustom) "custom" else "auto") { dashCustom = it == "custom"; settings.dashboardCustom = dashCustom }
            Text(stringResource(if (dashCustom) R.string.dash_mode_custom_hint else R.string.dash_mode_auto_hint),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            if (dashCustom) {
                DashLayoutPhoneEditor(settings)
            } else {
                DashboardCardsEditor(cards, 48.dp, own = ownCards, mapBig = mapBig, takeTurns = takeTurns) { cards = it; settings.dashboardCards = it.map(DashItem::id) }
                Spacer(Modifier.height(8.dp))
                Toggle(stringResource(R.string.dash_map_big_title), stringResource(R.string.dash_map_big_subtitle), mapBig) {
                    mapBig = it; settings.dashboardMapBig = it
                }
                Spacer(Modifier.height(8.dp))
                Toggle(stringResource(R.string.dash_take_turns_title), stringResource(R.string.dash_take_turns_subtitle), takeTurns) {
                    takeTurns = it; settings.dashboardTakeTurns = it
                }
                if (takeTurns) {
                    Spacer(Modifier.height(8.dp))
                    Select(stringResource(R.string.dash_rotate_title), rotateOptions(rotate), rotate.toString()) { rotate = it.toInt(); settings.dashboardRotateSeconds = rotate }
                }
            }
            Spacer(Modifier.height(16.dp))
            HorizontalDivider()
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.dash_settings_card_options_title), style = MaterialTheme.typography.titleMedium)
            Row(Modifier.fillMaxWidth().clickable(onClick = openFaces).padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.faces_page_title), style = MaterialTheme.typography.bodyLarge)
                    Text(stringResource(R.string.faces_page_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(8.dp))
            Choices(stringResource(R.string.setup_choice_map_inset), listOf("0" to stringResource(R.string.setup_map_inset_none), "24" to stringResource(R.string.setup_map_inset_small),
                "40" to stringResource(R.string.setup_map_inset_medium), "56" to stringResource(R.string.setup_map_inset_large)), mapInset.toString()) {
                mapInset = it.toInt(); settings.mapCardBottomInset = mapInset
            }
            Text(stringResource(R.string.setup_hint_map_inset),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            Choices(stringResource(R.string.setup_choice_agenda_count), (1..5).map { it.toString() to it.toString() }, agendaCount.toString()) {
                agendaCount = it.toInt(); settings.calendarAgendaCount = it.toInt()
            }
            Text(stringResource(R.string.setup_agenda_count_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Section(stringResource(R.string.setup_section_driving)) {
            Toggle(stringResource(R.string.setup_toggle_passenger_title), stringResource(R.string.setup_toggle_passenger_subtitle), passenger) {
                passenger = it; settings.ignoreDriving = it
            }
        }
        Section(stringResource(R.string.phone_section_title)) {
            Toggle(stringResource(R.string.phone_toggle_enable_title), stringResource(R.string.phone_toggle_enable_subtitle), phoneScreen) {
                phoneScreen = it; settings.phoneScreen = it
            }
            if (phoneScreen) {
                Check(stringResource(R.string.phone_check_touch_title), stringResource(R.string.phone_check_touch_subtitle), touch) {
                    ctx.openFix(Capability.ACCESSIBILITY_TOUCH)
                }
                Text(stringResource(R.string.phone_hint_touch_capture),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Copies the chosen photo into AARE's files, at most 1920 pixels on its longest side, as the car's wallpaper. */
private fun saveWallpaper(context: android.content.Context, uri: Uri): Boolean {
    // Written to a temporary file and renamed over the current one only once complete, so a photo
    // that can't be read or written (a full disk) leaves the current wallpaper alone.
    val tmp = java.io.File(context.filesDir, Settings.WALLPAPER_FILE + ".tmp")
    val ok = runCatching {
        val bmp = decodeWallpaper(context, uri, 1920)
        tmp.outputStream().use { check(bmp.compress(Bitmap.CompressFormat.JPEG, 90, it)) }
        check(tmp.renameTo(java.io.File(context.filesDir, Settings.WALLPAPER_FILE)))
    }.isSuccess
    if (!ok) tmp.delete()
    return ok
}

/**
 * Decodes [uri] upright (cameras store portrait photos sideways with an EXIF orientation tag) and
 * already scaled down towards [maxPx], so a 200 MP photo is never decoded at full size.
 */
internal fun decodeWallpaper(context: android.content.Context, uri: Uri, maxPx: Int): Bitmap {
    val resolver = context.contentResolver
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        // ImageDecoder applies the EXIF orientation itself.
        return ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE // compress() needs a software bitmap
            val (w, h) = info.size.width to info.size.height
            val scale = maxPx.toFloat() / maxOf(w, h)
            if (scale < 1f) decoder.setTargetSize((w * scale).roundToInt().coerceAtLeast(1), (h * scale).roundToInt().coerceAtLeast(1))
        }
    }
    // Android 8: a power-of-two sample size, then the exact scale and the EXIF rotation in one matrix.
    // Each pass opens its own stream: a content stream can be read only once.
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxPx) sample *= 2
    val src = resolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
        ?: error("can't decode the photo")
    val orientation = runCatching {
        resolver.openInputStream(uri)!!.use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) }
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    val scale = minOf(1f, maxPx.toFloat() / maxOf(src.width, src.height))
    val m = Matrix().apply {
        postScale(scale, scale)
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> { postRotate(90f); postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> { postRotate(-90f); postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(-90f)
        }
    }
    val out = Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
    if (out !== src) src.recycle()
    return out
}

internal const val SHIZUKU_REQUEST = 42

/** A labelled drop-down of mutually exclusive options, for lists too long for a row of [Choices]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Select(title: String?, options: List<Pair<String, String>>, selected: String, swatch: (String) -> List<Color> = { emptyList() }, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    if (title != null) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(6.dp))
    }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = options.firstOrNull { it.first == selected }?.second.orEmpty(),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            leadingIcon = swatch(selected).takeIf { it.isNotEmpty() }?.let { { Swatch(it, 20.dp) } },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (value, label) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = { expanded = false; onSelect(value) },
                    leadingIcon = swatch(value).takeIf { it.isNotEmpty() }?.let { { Swatch(it, 20.dp) } },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

/** A labelled row of mutually exclusive options. */
@Composable
internal fun Choices(title: String, options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    Text(title, style = MaterialTheme.typography.bodyLarge)
    Spacer(Modifier.height(6.dp))
    // One height for the row, so a label that wraps doesn't leave its segment taller than the rest.
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        options.forEachIndexed { i, (value, label) ->
            // No check mark: the filled segment already shows the choice, and the mark took the
            // room a longer word needs ("Fahrerseite", "Barre des tâches"). Those wrap, not cut.
            SegmentedButton(selected = value == selected, onClick = { onSelect(value) }, shape = SegmentedButtonDefaults.itemShape(i, options.size), modifier = Modifier.fillMaxHeight(), icon = {}) {
                Text(label, maxLines = 2, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

// ---------------------------------------------------------------- apps

/**
 * Dropdown selector for choosing which navigation app loads directly in the Home map card
 * (defaulting to Google Maps when unset).
 */
private fun buildNavChoicesFromSnapshot(
    ctx: Context,
    settings: Settings,
    snapshot: AppCatalogSnapshot,
): List<Pair<String, String>> {
    val hidden = settings.hiddenApps
    val aaFmt = ctx.getString(R.string.app_label_android_auto_format)
    val allPhone = if (settings.standaloneApps) snapshot.launchablePhoneApps else emptyList()
    val standaloneCandidates: Set<String> = when {
        !settings.standaloneApps -> emptySet()
        settings.showAllPhoneApps -> allPhone.mapTo(HashSet()) { it.packageName }
        else -> settings.standaloneAppPackages
    }
    val rules = settings.standaloneDrivingRules
    val out = ArrayList<Triple<String, String, String>>() // (id, pkg, label)
    val aaAdded = HashSet<String>()

    for (c in snapshot.carApps) {
        if (!c.isNavigation) continue
        val id = CarRuntime.carId(c)
        if (c.packageName in hidden || id in hidden) continue
        val dual = c.packageName in standaloneCandidates && CarRuntime.standaloneId(c.packageName) !in hidden
        out += Triple(id, c.packageName, if (dual) aaFmt.format(c.label) else c.label)
        aaAdded += c.packageName
    }
    for (p in snapshot.projectedNavApps) {
        val id = CarRuntime.carDrivingId(p.packageName)
        if (p.packageName in hidden || id in hidden || p.packageName in aaAdded) continue
        val dual = p.packageName in standaloneCandidates && CarRuntime.standaloneId(p.packageName) !in hidden
        out += Triple(id, p.packageName, if (dual) aaFmt.format(p.label) else p.label)
        aaAdded += p.packageName
    }
    for (p in allPhone) {
        val pkg = p.packageName
        if (pkg !in standaloneCandidates) continue
        val id = CarRuntime.standaloneId(pkg)
        if (pkg in hidden || id in hidden) continue
        val navApp = isNavigationApp(pkg, p.category)
        val isNav = isStandaloneNavigation(
            rules[pkg] ?: if (navApp) StandaloneDrivingRule.NAVIGATION else null,
            navApp,
        )
        if (isNav) {
            out += Triple(id, pkg, p.label)
        }
    }
    return out.sortedWith(
        compareBy<Triple<String, String, String>>(
            { (id, pkg, _) ->
                when {
                    pkg == "com.google.android.apps.maps" && id.startsWith("standalone:") -> 0
                    pkg == "com.google.android.apps.maps" -> 1
                    else -> 2
                }
            },
            { it.third.lowercase() },
        ),
    ).map { it.first to it.third }
}

@Composable
private fun DefaultNavAppField(settings: Settings) {
    val ctx = LocalContext.current
    var prefRev by remember { mutableIntStateOf(0) }
    DisposableEffect(settings) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "default_nav_app" || key == "standalone_apps" || key == "show_all_phone_apps" ||
                key == "standalone_app_pkgs" || key == "standalone_driving_rules" || key == "hidden_apps"
            ) {
                prefRev++
            }
        }
        settings.registerListener(listener)
        onDispose { settings.unregisterListener(listener) }
    }
    val initialNavChoices = remember(ctx, prefRev) {
        AppListCache.peek(ctx)?.let { buildNavChoicesFromSnapshot(ctx, settings, it) }.orEmpty()
    }
    val navChoices by produceState(initialNavChoices, prefRev) {
        val snap = AppListCache.getOrLoad(ctx)
        value = withContext(Dispatchers.Default) {
            buildNavChoicesFromSnapshot(ctx, settings, snap)
        }
    }
    if (navChoices.isEmpty()) return
    val saved = settings.defaultNavApp
    val currentSelected = navChoices.firstOrNull { it.first == saved }?.first
        ?: navChoices.firstOrNull { saved != null && it.first.endsWith(":$saved") }?.first
        ?: navChoices.firstOrNull { it.first == "standalone:com.google.android.apps.maps" }?.first
        ?: navChoices.firstOrNull { it.first.endsWith(":com.google.android.apps.maps") }?.first
        ?: navChoices.first().first

    Select(
        title = stringResource(R.string.setup_choice_default_nav_app),
        options = navChoices,
        selected = currentSelected,
    ) { chosenId ->
        settings.defaultNavApp = chosenId
        settings.lastNavApp = chosenId
        prefRev++
    }
    Spacer(Modifier.height(4.dp))
    Text(
        text = stringResource(R.string.setup_hint_default_nav_app),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Everything the car's launcher lists, as it groups it. */
private class LauncherLists(
    val carApps: List<CarAppInfo>,
    val projectedNav: List<PhoneApp>,
    val media: List<PhoneApp>,
    val messaging: List<PhoneApp>,
    val allLaunchable: List<LaunchableApp>,
    val unsupported: List<UnsupportedCarApp>,
)

private fun AppCatalogSnapshot.toLauncherLists(): LauncherLists {
    val carPkgs = carApps.mapTo(HashSet()) { it.packageName }
    val navPkgs = carPkgs + projectedNavApps.map { it.packageName }
    val shown = navPkgs + mediaApps.map { it.packageName }
    val messages = messagingApps.filter { it.packageName !in shown }
    val allLaunchable = launchablePhoneApps.map { app ->
        LaunchableApp(
            pkg = app.packageName,
            label = app.label,
            icon = app.icon,
            navigation = isNavigationApp(app.packageName, app.category),
        )
    }
    return LauncherLists(
        carApps = carApps,
        projectedNav = projectedNavApps,
        media = mediaApps,
        messaging = messages,
        allLaunchable = allLaunchable,
        unsupported = unsupportedApps,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppsCard(settings: Settings, showDefaultNavSection: Boolean = false) {
    val ctx = LocalContext.current
    var hidden by remember { mutableStateOf(settings.hiddenApps) }
    var standaloneApps by remember { mutableStateOf(settings.standaloneApps) }
    var showAllPhoneApps by remember { mutableStateOf(settings.showAllPhoneApps) }
    var standaloneAppPackages by remember { mutableStateOf(settings.standaloneAppPackages) }
    var keepAwake by remember { mutableStateOf(settings.standaloneKeepScreenAwake) }
    var mediaVideo by remember { mutableStateOf(settings.mediaVideo) }
    var rules by remember { mutableStateOf(settings.standaloneDrivingRules) }
    var pinnedApps by remember { mutableStateOf(settings.pinnedApps) }
    var splitShortcuts by remember { mutableStateOf(settings.splitShortcuts) }
    var floatingBubbleMode by remember { mutableStateOf(settings.floatingBubbleMode) }
    var floatingBubblePkgs by remember { mutableStateOf(settings.floatingBubblePackages) }
    var floatingBubbleDisabledPkgs by remember { mutableStateOf(settings.floatingBubbleDisabledPackages) }
    var phoneScreen by remember { mutableStateOf(settings.phoneScreen) }
    var browser by remember { mutableStateOf(settings.browser) }
    var browserUrl by remember { mutableStateOf(settings.browserUrl) }
    var ignoreDriving by remember { mutableStateOf(settings.ignoreDriving) }
    var videos by remember { mutableStateOf(settings.videos) }
    var videosAllowed by remember { mutableStateOf(net.prototux.aare.player.LocalVideos.granted(ctx)) }
    val videoPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        videosAllowed = ok
        val activity = ctx as? android.app.Activity
        if (!ok && activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(activity, net.prototux.aare.player.LocalVideos.permission)) {
            ctx.startSafely(appDetails(ctx))
        }
    }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filterMode by rememberSaveable { mutableStateOf(PhoneAppFilterMode.ALL) }
    var phoneListExpanded by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(settings) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            when (key) {
                "hidden_apps" -> hidden = settings.hiddenApps
                "standalone_apps" -> standaloneApps = settings.standaloneApps
                "show_all_phone_apps" -> showAllPhoneApps = settings.showAllPhoneApps
                "standalone_app_pkgs" -> standaloneAppPackages = settings.standaloneAppPackages
                "standalone_keep_screen_awake" -> keepAwake = settings.standaloneKeepScreenAwake
                "media_video" -> mediaVideo = settings.mediaVideo
                "standalone_driving_rules" -> rules = settings.standaloneDrivingRules
                "pinned_apps" -> pinnedApps = settings.pinnedApps
                "split_shortcuts" -> splitShortcuts = settings.splitShortcuts
                "floating_bubble_mode" -> floatingBubbleMode = settings.floatingBubbleMode
                "floating_bubble_pkgs" -> floatingBubblePkgs = settings.floatingBubblePackages
                "floating_bubble_disabled_pkgs" -> floatingBubbleDisabledPkgs = settings.floatingBubbleDisabledPackages
                "phone_screen" -> phoneScreen = settings.phoneScreen
                "browser" -> browser = settings.browser
                "videos" -> videos = settings.videos
                "ignore_driving" -> ignoreDriving = settings.ignoreDriving
            }
        }
        settings.registerListener(listener)
        onDispose { settings.unregisterListener(listener) }
    }

    val initialLists = remember(ctx) { AppListCache.peek(ctx)?.toLauncherLists() }
    val lists by produceState<LauncherLists?>(initialLists) {
        if (value == null) {
            val snap = AppListCache.getOrLoad(ctx)
            value = withContext(Dispatchers.Default) { snap.toLauncherLists() }
        }
    }

    fun applyPhoneToggleResult(res: AareAppsSelectionLogic.PhoneAppToggleResult) {
        if (standaloneApps != res.standaloneApps) {
            standaloneApps = res.standaloneApps
            settings.standaloneApps = res.standaloneApps
        }
        if (showAllPhoneApps != res.showAllPhoneApps) {
            showAllPhoneApps = res.showAllPhoneApps
            settings.showAllPhoneApps = res.showAllPhoneApps
        }
        if (standaloneAppPackages != res.standaloneAppPackages) {
            standaloneAppPackages = res.standaloneAppPackages
            settings.standaloneAppPackages = res.standaloneAppPackages
        }
        if (hidden != res.hiddenApps) {
            hidden = res.hiddenApps
            settings.hiddenApps = res.hiddenApps
        }
    }

    fun togglePin(pkg: String) {
        val next = togglePinnedPackageKeys(pinnedApps, pkg)
        pinnedApps = next
        settings.pinnedApps = next
    }

    fun toggleFloatingBubbleApp(pkg: String) {
        val currentlyEnabled = KnownFloatingBubbleApps.isFloatingCandidate(
            packageName = pkg,
            enabledPackages = floatingBubblePkgs,
            disabledPackages = floatingBubbleDisabledPkgs,
            context = ctx,
        )
        if (currentlyEnabled) {
            val nextEnabled = floatingBubblePkgs - pkg
            val nextDisabled = floatingBubbleDisabledPkgs + pkg
            floatingBubblePkgs = nextEnabled
            floatingBubbleDisabledPkgs = nextDisabled
            settings.floatingBubblePackages = nextEnabled
            settings.floatingBubbleDisabledPackages = nextDisabled
        } else {
            val nextEnabled = floatingBubblePkgs + pkg
            val nextDisabled = floatingBubbleDisabledPkgs - pkg
            floatingBubblePkgs = nextEnabled
            floatingBubbleDisabledPkgs = nextDisabled
            settings.floatingBubblePackages = nextEnabled
            settings.floatingBubbleDisabledPackages = nextDisabled
        }
    }

    fun toggleAaEntry(entryId: String, pkg: String, visible: Boolean) {
        val nextHidden = AareAppsSelectionLogic.toggleAaEntryVisibility(entryId, pkg, visible, hidden)
        hidden = nextHidden
        settings.hiddenApps = nextHidden
    }

    fun toggleBuiltin(entryId: String, visible: Boolean) {
        val nextHidden = if (visible) hidden - entryId else hidden + entryId
        hidden = nextHidden
        settings.hiddenApps = nextHidden
    }

    val l = lists
    val available = remember { AppLauncher.available(ctx) }
    val aaFmt = stringResource(R.string.app_label_android_auto_format)

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (showDefaultNavSection) {
            Section(stringResource(R.string.setup_choice_default_nav_app)) {
                DefaultNavAppField(settings)
            }
        }

        // 0.5. One-Tap Split-Screen Pair Shortcuts (pre-seeded with Google Maps (phone) + YouTube (phone))
        SplitShortcutsSection(
            settings = settings,
            shortcuts = splitShortcuts,
            onShortcutsChange = { next ->
                splitShortcuts = next
                settings.splitShortcuts = next
            },
            pinnedApps = pinnedApps,
            onPinnedChange = { nextPinned ->
                pinnedApps = nextPinned
                settings.pinnedApps = nextPinned
            },
            lists = l,
            standaloneApps = standaloneApps,
            showAllPhoneApps = showAllPhoneApps,
            standaloneAppPackages = standaloneAppPackages,
            hidden = hidden,
            phoneScreen = phoneScreen,
            browser = browser,
        )

        // 1. Primary Phone Apps Selector with Search, Filter Chips, Pin, and Bulk Select/Deselect
        Section(stringResource(R.string.apps_phone_group_title)) {
            Toggle(
                stringResource(R.string.standalone_toggle_title),
                stringResource(R.string.standalone_toggle_subtitle),
                standaloneApps,
            ) {
                standaloneApps = it
                settings.standaloneApps = it
            }
            if (standaloneApps && !available) {
                Text(
                    stringResource(R.string.standalone_need_root),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
                )
            }
            if (standaloneApps) {
                Toggle(
                    stringResource(R.string.standalone_show_all_title),
                    stringResource(R.string.standalone_show_all_subtitle),
                    showAllPhoneApps,
                ) { nextShowAll ->
                    if (!nextShowAll && showAllPhoneApps && standaloneAppPackages.isEmpty() && l != null) {
                        // Preserve currently visible phone apps when switching from Auto to Manual mode
                        val currentVisible = l.allLaunchable.map { it.pkg }.filterTo(HashSet()) { pkg ->
                            AareAppsSelectionLogic.isPhoneAppVisibleInCar(
                                pkg = pkg,
                                standaloneApps = standaloneApps,
                                showAllPhoneApps = true,
                                standaloneAppPackages = standaloneAppPackages,
                                hiddenApps = hidden,
                            )
                        }
                        standaloneAppPackages = currentVisible
                        settings.standaloneAppPackages = currentVisible
                    }
                    showAllPhoneApps = nextShowAll
                    settings.showAllPhoneApps = nextShowAll
                }

                Toggle(
                    stringResource(R.string.floating_bubble_toggle_title),
                    stringResource(R.string.floating_bubble_toggle_subtitle),
                    floatingBubbleMode,
                ) {
                    floatingBubbleMode = it
                    settings.floatingBubbleMode = it
                }

                if (l == null) {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.5.dp)
                        Text(stringResource(R.string.setup_app_list_loading), style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    val allInstalledPkgs = remember(l.allLaunchable) { l.allLaunchable.map { it.pkg } }
                    val visiblePhonePkgs = remember(l.allLaunchable, standaloneApps, showAllPhoneApps, standaloneAppPackages, hidden) {
                        l.allLaunchable.map { it.pkg }.filterTo(HashSet()) { pkg ->
                            AareAppsSelectionLogic.isPhoneAppVisibleInCar(
                                pkg = pkg,
                                standaloneApps = standaloneApps,
                                showAllPhoneApps = showAllPhoneApps,
                                standaloneAppPackages = standaloneAppPackages,
                                hiddenApps = hidden,
                            )
                        }
                    }
                    val pinnedCount = remember(l.allLaunchable, pinnedApps) {
                        l.allLaunchable.count { isPackagePinned(it.pkg, pinnedApps) }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Search bar (case & diacritic insensitive)
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                stringResource(R.string.launcher_search_hint),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(20.dp))
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.common_clear),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(Modifier.height(8.dp))

                    // Filter chips: All / Selected / Pinned
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        FilterChip(
                            selected = filterMode == PhoneAppFilterMode.ALL,
                            onClick = { filterMode = PhoneAppFilterMode.ALL },
                            label = { Text(stringResource(R.string.apps_filter_all)) },
                        )
                        FilterChip(
                            selected = filterMode == PhoneAppFilterMode.SELECTED,
                            onClick = { filterMode = PhoneAppFilterMode.SELECTED },
                            label = { Text(stringResource(R.string.apps_filter_selected, visiblePhonePkgs.size)) },
                        )
                        FilterChip(
                            selected = filterMode == PhoneAppFilterMode.PINNED,
                            onClick = { filterMode = PhoneAppFilterMode.PINNED },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (filterMode == PhoneAppFilterMode.PINNED) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = { Text(stringResource(R.string.apps_filter_pinned, pinnedCount)) },
                        )
                    }

                    val searchMatchedApps = remember(l.allLaunchable, searchQuery) {
                        if (searchQuery.isBlank()) l.allLaunchable
                        else l.allLaunchable.filter { matchesAppSearch(it.label, it.pkg, searchQuery) }
                    }

                    val filteredPhoneApps = remember(searchMatchedApps, visiblePhonePkgs, pinnedApps, filterMode) {
                        searchMatchedApps.filter { app ->
                            when (filterMode) {
                                PhoneAppFilterMode.ALL -> true
                                PhoneAppFilterMode.SELECTED -> app.pkg in visiblePhonePkgs
                                PhoneAppFilterMode.PINNED -> isPackagePinned(app.pkg, pinnedApps)
                            }
                        }.sortedWith(
                            compareBy<LaunchableApp>(
                                { AareAppsSelectionLogic.packagePinRank(it.pkg, pinnedApps) },
                                { it.label.lowercase() },
                            ),
                        )
                    }

                    Spacer(Modifier.height(6.dp))

                    // Status count + Select All / Deselect All row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.apps_visible_count_format, visiblePhonePkgs.size, l.allLaunchable.size),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            enabled = searchMatchedApps.isNotEmpty(),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            onClick = {
                                applyPhoneToggleResult(
                                    AareAppsSelectionLogic.bulkSetPhoneAppsVisibility(
                                        targetPackages = searchMatchedApps.map { it.pkg },
                                        allInstalledPackages = allInstalledPkgs,
                                        visible = true,
                                        standaloneApps = standaloneApps,
                                        showAllPhoneApps = showAllPhoneApps,
                                        standaloneAppPackages = standaloneAppPackages,
                                        hiddenApps = hidden,
                                    ),
                                )
                            },
                        ) {
                            Text(stringResource(R.string.apps_select_all), style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(
                            enabled = searchMatchedApps.isNotEmpty(),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            onClick = {
                                applyPhoneToggleResult(
                                    AareAppsSelectionLogic.bulkSetPhoneAppsVisibility(
                                        targetPackages = searchMatchedApps.map { it.pkg },
                                        allInstalledPackages = allInstalledPkgs,
                                        visible = false,
                                        standaloneApps = standaloneApps,
                                        showAllPhoneApps = showAllPhoneApps,
                                        standaloneAppPackages = standaloneAppPackages,
                                        hiddenApps = hidden,
                                    ),
                                )
                            },
                        ) {
                            Text(stringResource(R.string.apps_deselect_all), style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        modifier = Modifier.padding(vertical = 4.dp),
                    )

                    if (filteredPhoneApps.isEmpty()) {
                        Text(
                            text = stringResource(R.string.apps_no_search_results),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    } else {
                        val shouldCap = searchQuery.isBlank() && filterMode == PhoneAppFilterMode.ALL && !phoneListExpanded && filteredPhoneApps.size > 25
                        val displayedPhoneApps = if (shouldCap) filteredPhoneApps.take(25) else filteredPhoneApps

                        displayedPhoneApps.forEach { app ->
                            key(app.pkg) {
                                val isVisible = app.pkg in visiblePhonePkgs
                                val isPinned = isPackagePinned(app.pkg, pinnedApps)
                                val isFloating = remember(app.pkg, floatingBubblePkgs, floatingBubbleDisabledPkgs) {
                                    KnownFloatingBubbleApps.isFloatingCandidate(
                                        packageName = app.pkg,
                                        enabledPackages = floatingBubblePkgs,
                                        disabledPackages = floatingBubbleDisabledPkgs,
                                        context = ctx,
                                    )
                                }
                                AppRow(
                                    icon = app.icon,
                                    label = app.label,
                                    kind = app.pkg,
                                    visible = isVisible,
                                    pinned = isPinned,
                                    onTogglePin = { togglePin(app.pkg) },
                                    floatingBubble = isFloating,
                                    onToggleFloatingBubble = if (floatingBubbleMode) ({ toggleFloatingBubbleApp(app.pkg) }) else null,
                                ) { nextOn ->
                                    applyPhoneToggleResult(
                                        AareAppsSelectionLogic.togglePhoneAppVisibility(
                                            pkg = app.pkg,
                                            visible = nextOn,
                                            standaloneApps = standaloneApps,
                                            showAllPhoneApps = showAllPhoneApps,
                                            standaloneAppPackages = standaloneAppPackages,
                                            hiddenApps = hidden,
                                        ),
                                    )
                                }
                                if (isVisible && !ignoreDriving) {
                                    DrivingRuleChoice(rules[app.pkg], app.navigation) { rule ->
                                        rules = rules + (app.pkg to rule)
                                        settings.standaloneDrivingRules = rules
                                    }
                                }
                            }
                        }

                        if (searchQuery.isBlank() && filterMode == PhoneAppFilterMode.ALL && filteredPhoneApps.size > 25) {
                            TextButton(
                                onClick = { phoneListExpanded = !phoneListExpanded },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = if (phoneListExpanded) {
                                        stringResource(R.string.apps_show_less)
                                    } else {
                                        stringResource(R.string.apps_show_more_format, filteredPhoneApps.size)
                                    },
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    modifier = Modifier.padding(vertical = 8.dp),
                )

                Toggle(
                    stringResource(R.string.standalone_keep_awake_title),
                    stringResource(R.string.standalone_keep_awake_subtitle),
                    keepAwake,
                ) {
                    keepAwake = it
                    settings.standaloneKeepScreenAwake = it
                }
                Toggle(
                    stringResource(R.string.standalone_media_video_title),
                    stringResource(R.string.standalone_media_video_subtitle),
                    mediaVideo,
                ) {
                    mediaVideo = it
                    settings.mediaVideo = it
                }
            }
        }

        // 2. Android Auto interfaces & built-in AARE apps (also filtered seamlessly by searchQuery!)
        Section(stringResource(R.string.setup_section_app_list)) {
            Text(stringResource(R.string.setup_app_list_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (l == null) {
                Text(stringResource(R.string.setup_app_list_loading), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 12.dp))
                return@Section
            }
            val visiblePhonePkgSet = remember(l.allLaunchable, standaloneApps, showAllPhoneApps, standaloneAppPackages, hidden) {
                l.allLaunchable.map { it.pkg }.filterTo(HashSet()) { pkg ->
                    AareAppsSelectionLogic.isPhoneAppVisibleInCar(pkg, standaloneApps, showAllPhoneApps, standaloneAppPackages, hidden)
                }
            }

            val navigationKind = stringResource(R.string.setup_app_kind_navigation)
            val genericKind = stringResource(R.string.setup_app_kind_generic)
            val mediaKind = stringResource(R.string.setup_app_kind_media)
            val messagingKind = stringResource(R.string.setup_app_kind_messaging)
            val builtinSubtitle = stringResource(R.string.setup_app_builtin_subtitle)
            val phoneEntryTitle = stringResource(R.string.setup_app_entry_phone)
            val notifEntryTitle = stringResource(R.string.setup_app_entry_notifications)
            val phoneScreenTitle = stringResource(R.string.phone_section_title)
            val browserTitle = stringResource(R.string.browser_app_label)

            val matchedCarApps = l.carApps.filter { app ->
                val id = CarRuntime.carId(app)
                val vis = AareAppsSelectionLogic.isAaEntryVisibleInCar(id, app.packageName, hidden)
                AareAppsSelectionLogic.matchesFilter(app.label, app.packageName, vis, pinnedApps, searchQuery, filterMode)
            }
            val matchedProjectedNav = l.projectedNav.filter { app ->
                val id = CarRuntime.carDrivingId(app.packageName)
                val vis = AareAppsSelectionLogic.isAaEntryVisibleInCar(id, app.packageName, hidden)
                AareAppsSelectionLogic.matchesFilter(app.label, app.packageName, vis, pinnedApps, searchQuery, filterMode)
            }
            val matchedMedia = l.media.filter { app ->
                val id = CarRuntime.mediaId(app.packageName)
                val vis = AareAppsSelectionLogic.isAaEntryVisibleInCar(id, app.packageName, hidden)
                AareAppsSelectionLogic.matchesFilter(app.label, app.packageName, vis, pinnedApps, searchQuery, filterMode)
            }
            val matchedMessaging = l.messaging.filter { app ->
                val id = CarRuntime.messagingId(app.packageName)
                val vis = AareAppsSelectionLogic.isAaEntryVisibleInCar(id, app.packageName, hidden)
                AareAppsSelectionLogic.matchesFilter(app.label, app.packageName, vis, pinnedApps, searchQuery, filterMode)
            }

            if (matchedCarApps.isNotEmpty() || matchedProjectedNav.isNotEmpty() || (searchQuery.isBlank() && filterMode == PhoneAppFilterMode.ALL)) {
                AppGroup(stringResource(R.string.setup_app_group_nav))
                if (matchedCarApps.isEmpty() && matchedProjectedNav.isEmpty()) {
                    Text(stringResource(R.string.setup_app_list_no_nav), style = MaterialTheme.typography.bodyMedium)
                }
                matchedCarApps.forEach { app ->
                    val id = CarRuntime.carId(app)
                    val kind = if (app.isNavigation) navigationKind
                        else app.categories.firstOrNull()?.substringAfterLast('.')?.lowercase()?.replaceFirstChar { it.uppercase() } ?: genericKind
                    val lbl = if (app.packageName in visiblePhonePkgSet) aaFmt.format(app.label) else app.label
                    AppRow(
                        icon = app.icon,
                        label = lbl,
                        kind = kind,
                        visible = AareAppsSelectionLogic.isAaEntryVisibleInCar(id, app.packageName, hidden),
                        pinned = isPackagePinned(app.packageName, pinnedApps),
                        onTogglePin = { togglePin(app.packageName) },
                    ) { toggleAaEntry(id, app.packageName, it) }
                }
                matchedProjectedNav.forEach { app ->
                    val id = CarRuntime.carDrivingId(app.packageName)
                    val lbl = if (app.packageName in visiblePhonePkgSet) aaFmt.format(app.label) else app.label
                    AppRow(
                        icon = app.icon,
                        label = lbl,
                        kind = navigationKind,
                        visible = AareAppsSelectionLogic.isAaEntryVisibleInCar(id, app.packageName, hidden),
                        pinned = isPackagePinned(app.packageName, pinnedApps),
                        onTogglePin = { togglePin(app.packageName) },
                    ) { toggleAaEntry(id, app.packageName, it) }
                }
            }

            if (matchedMedia.isNotEmpty()) {
                AppGroup(stringResource(R.string.setup_app_group_media))
                matchedMedia.forEach { app ->
                    val id = CarRuntime.mediaId(app.packageName)
                    val lbl = if (app.packageName in visiblePhonePkgSet) aaFmt.format(app.label) else app.label
                    AppRow(
                        icon = app.icon,
                        label = lbl,
                        kind = mediaKind,
                        visible = AareAppsSelectionLogic.isAaEntryVisibleInCar(id, app.packageName, hidden),
                        pinned = isPackagePinned(app.packageName, pinnedApps),
                        onTogglePin = { togglePin(app.packageName) },
                    ) { toggleAaEntry(id, app.packageName, it) }
                }
            }

            if (matchedMessaging.isNotEmpty()) {
                AppGroup(stringResource(R.string.setup_app_group_messaging))
                matchedMessaging.forEach { app ->
                    val id = CarRuntime.messagingId(app.packageName)
                    val lbl = if (app.packageName in visiblePhonePkgSet) aaFmt.format(app.label) else app.label
                    AppRow(
                        icon = app.icon,
                        label = lbl,
                        kind = messagingKind,
                        visible = AareAppsSelectionLogic.isAaEntryVisibleInCar(id, app.packageName, hidden),
                        pinned = isPackagePinned(app.packageName, pinnedApps),
                        onTogglePin = { togglePin(app.packageName) },
                    ) { toggleAaEntry(id, app.packageName, it) }
                }
            }

            val showBuiltinPhone = filterMode != PhoneAppFilterMode.PINNED &&
                matchesAppSearch(phoneEntryTitle, CarRuntime.PHONE_ID, searchQuery) &&
                (filterMode == PhoneAppFilterMode.ALL || CarRuntime.PHONE_ID !in hidden)
            val showBuiltinNotif = filterMode != PhoneAppFilterMode.PINNED &&
                matchesAppSearch(notifEntryTitle, CarRuntime.NOTIFICATIONS_ID, searchQuery) &&
                (filterMode == PhoneAppFilterMode.ALL || CarRuntime.NOTIFICATIONS_ID !in hidden)
            val showBuiltinMirror = filterMode != PhoneAppFilterMode.PINNED &&
                matchesAppSearch(phoneScreenTitle, CarRuntime.PHONE_SCREEN_ID, searchQuery) &&
                (filterMode == PhoneAppFilterMode.ALL || phoneScreen)
            val showBuiltinBrowser = filterMode != PhoneAppFilterMode.PINNED &&
                matchesAppSearch(browserTitle, CarRuntime.BROWSER_ID, searchQuery) &&
                (filterMode == PhoneAppFilterMode.ALL || browser)

            if (showBuiltinPhone || showBuiltinNotif || showBuiltinMirror || showBuiltinBrowser) {
                AppGroup(stringResource(R.string.setup_app_group_aare))
                if (showBuiltinPhone) {
                    AppRow(null, phoneEntryTitle, builtinSubtitle, CarRuntime.PHONE_ID !in hidden) { toggleBuiltin(CarRuntime.PHONE_ID, it) }
                }
                if (showBuiltinNotif) {
                    AppRow(null, notifEntryTitle, builtinSubtitle, CarRuntime.NOTIFICATIONS_ID !in hidden) { toggleBuiltin(CarRuntime.NOTIFICATIONS_ID, it) }
                }
                if (showBuiltinMirror) {
                    AppRow(null, phoneScreenTitle, stringResource(R.string.phone_app_row_subtitle), phoneScreen) { phoneScreen = it; settings.phoneScreen = it }
                }
                if (showBuiltinBrowser) {
                    AppRow(null, browserTitle, stringResource(R.string.browser_app_row_subtitle), browser) { browser = it; settings.browser = it }
                    if (browser) {
                        OutlinedTextField(
                            value = browserUrl, onValueChange = { browserUrl = it; settings.browserUrl = it },
                            label = { Text(stringResource(R.string.browser_url_label)) }, singleLine = true,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        )
                        Text(stringResource(R.string.browser_hint_parked), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
            AppRow(null, stringResource(R.string.videos_app_label), stringResource(R.string.videos_app_row_subtitle), videos) { videos = it; settings.videos = it }
            if (videos) {
                Check(stringResource(R.string.videos_check_permission_title), stringResource(R.string.videos_check_permission_subtitle), videosAllowed) {
                    videoPermission.launch(net.prototux.aare.player.LocalVideos.permission)
                }
                JellyfinSettings(settings)
            }
        }
        if (l != null) {
            val activeLaunched = remember(l.allLaunchable, standaloneApps, showAllPhoneApps, standaloneAppPackages, hidden) {
                l.allLaunchable.filter { app ->
                    AareAppsSelectionLogic.isPhoneAppVisibleInCar(
                        pkg = app.pkg,
                        standaloneApps = standaloneApps,
                        showAllPhoneApps = showAllPhoneApps,
                        standaloneAppPackages = standaloneAppPackages,
                        hiddenApps = hidden,
                    )
                }
            }
            AppOrder(settings, l, activeLaunched, hidden, phoneScreen, browser, videos, splitShortcuts, searchQuery)
            RailAppsSection(settings, l, activeLaunched, hidden, phoneScreen, browser, videos, splitShortcuts, searchQuery)
        }

        val unsupported = l?.unsupported.orEmpty()
        val filteredUnsupported = remember(unsupported, searchQuery) {
            if (searchQuery.isBlank()) unsupported
            else unsupported.filter { matchesAppSearch(it.label, it.packageName, searchQuery) }
        }
        if (filteredUnsupported.isNotEmpty()) {
            Section(stringResource(R.string.setup_section_unsupported_apps)) {
                filteredUnsupported.forEach { UnsupportedRow(it) }
            }
        }
        Text(stringResource(R.string.setup_hint_allowlist),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SplitShortcutsSection(
    settings: Settings,
    shortcuts: List<SplitPairShortcut>,
    onShortcutsChange: (List<SplitPairShortcut>) -> Unit,
    pinnedApps: List<String>,
    onPinnedChange: (List<String>) -> Unit,
    lists: LauncherLists?,
    standaloneApps: Boolean,
    showAllPhoneApps: Boolean,
    standaloneAppPackages: Set<String>,
    hidden: Set<String>,
    phoneScreen: Boolean,
    browser: Boolean,
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    val activeLaunched = remember(lists, standaloneApps, showAllPhoneApps, standaloneAppPackages, hidden) {
        lists?.allLaunchable?.filter { app ->
            AareAppsSelectionLogic.isPhoneAppVisibleInCar(
                pkg = app.pkg,
                standaloneApps = standaloneApps,
                showAllPhoneApps = showAllPhoneApps,
                standaloneAppPackages = standaloneAppPackages,
                hiddenApps = hidden,
            )
        }.orEmpty()
    }
    val singleCandidates = if (lists != null) {
        singleAppCandidates(lists, activeLaunched, hidden, phoneScreen, browser)
    } else {
        emptyList()
    }
    val byId = remember(singleCandidates) { singleCandidates.associateBy { it.first } }

    fun resolveCandidate(key: String): Triple<String, String, Bitmap?>? {
        byId[key]?.let { return it }
        if (key == SplitPairShortcut.SAMPLE_SECONDARY_KEY) {
            byId["standalone:app.revanced.android.youtube"]?.let { return it }
            byId["standalone:app.rvx.android.youtube"]?.let { return it }
        }
        return null
    }

    val hasSample = shortcuts.any { it.id == SplitPairShortcut.SAMPLE_MAPS_YOUTUBE_ID }

    Section(stringResource(R.string.split_shortcuts_section_title)) {
        Text(
            text = stringResource(R.string.split_shortcuts_section_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))

        if (shortcuts.isEmpty()) {
            Text(
                text = stringResource(R.string.split_shortcuts_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 6.dp),
            )
        } else {
            shortcuts.forEachIndexed { idx, sc ->
                key(sc.id) {
                    val c1 = resolveCandidate(sc.primaryKey)
                    val c2 = resolveCandidate(sc.secondaryKey)
                    val label1 = c1?.second ?: fallbackSplitEndpointLabel(sc.primaryKey)
                    val label2 = c2?.second ?: fallbackSplitEndpointLabel(sc.secondaryKey)
                    val displayLabel = sc.customLabel.ifBlank { "$label1 + $label2" }
                    val compositeBmp = remember(c1?.third, c2?.third, label1, label2) {
                        composeSplitPairBitmap(c1?.third, c2?.third, label1, label2, sizePx = 96)
                    }
                    val pct1 = (sc.ratio * 100f).roundToInt().coerceIn(22, 78)
                    val pct2 = 100 - pct1
                    val isPinned = sc.entryId in pinnedApps

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            bitmap = compositeBmp.asImageBitmap(),
                            contentDescription = displayLabel,
                            modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = displayLabel,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "$pct1:$pct2 • $label1 | $label2",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = {
                                val swapped = sc.copy(
                                    primaryKey = sc.secondaryKey,
                                    secondaryKey = sc.primaryKey,
                                    ratio = (1f - sc.ratio).coerceIn(0.22f, 0.78f),
                                )
                                onShortcutsChange(shortcuts.map { if (it.id == sc.id) swapped else it })
                            },
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = stringResource(R.string.car_split_swap),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(
                            onClick = {
                                val nextPinned = if (isPinned) pinnedApps - sc.entryId else (pinnedApps + sc.entryId).distinct()
                                onPinnedChange(nextPinned)
                            },
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                imageVector = if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                contentDescription = stringResource(if (isPinned) R.string.app_unpin else R.string.app_pin_to_top),
                                tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(
                            onClick = {
                                onShortcutsChange(shortcuts.filterNot { it.id == sc.id })
                            },
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = stringResource(R.string.common_clear),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    if (idx < shortcuts.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalButton(
                enabled = singleCandidates.size >= 2,
                onClick = { showCreateDialog = true },
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.split_shortcut_add_button))
            }
            if (!hasSample) {
                OutlinedButton(
                    onClick = {
                        if (!settings.splitScreen) settings.splitScreen = true
                        onShortcutsChange(listOf(SplitPairShortcut.defaultSampleMapsYoutube()) + shortcuts)
                    },
                ) {
                    Icon(Icons.Rounded.VerticalSplit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.split_shortcut_restore_sample))
                }
            }
        }
    }

    if (showCreateDialog && singleCandidates.size >= 2) {
        val defaultPrimary = singleCandidates.firstOrNull { it.first == SplitPairShortcut.SAMPLE_PRIMARY_KEY }?.first
            ?: singleCandidates.first().first
        val defaultSecondary = singleCandidates.firstOrNull {
            it.first != defaultPrimary && (it.first == SplitPairShortcut.SAMPLE_SECONDARY_KEY || it.first.contains("youtube", ignoreCase = true))
        }?.first ?: singleCandidates.first { it.first != defaultPrimary }.first

        var primaryId by remember { mutableStateOf(defaultPrimary) }
        var secondaryId by remember { mutableStateOf(defaultSecondary) }
        var selectedRatio by remember { mutableStateOf(0.5f) }
        var customName by remember { mutableStateOf("") }
        var pickingSlot by remember { mutableStateOf<Int?>(null) } // 1 = first app, 2 = second app

        val secondaryCandidates = remember(singleCandidates, primaryId) {
            singleCandidates.filter { it.first != primaryId }
        }
        LaunchedEffect(primaryId, secondaryCandidates) {
            if (secondaryCandidates.none { it.first == secondaryId } && secondaryCandidates.isNotEmpty()) {
                secondaryId = secondaryCandidates.first().first
            }
        }

        val chosenPrimary = byId[primaryId] ?: singleCandidates.first()
        val chosenSecondary = byId[secondaryId] ?: secondaryCandidates.firstOrNull() ?: singleCandidates.last()

        Dialog(
            onDismissRequest = { showCreateDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 24.dp)
                    .widthIn(max = 420.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Aligned Dialog Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerticalSplit,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Text(
                            text = stringResource(R.string.split_shortcut_create_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = { showCreateDialog = false },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.common_cancel),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    // Live Symmetric Pair Preview + 1-Tap Swap
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SplitCandidateAvatar(chosenPrimary.third, chosenPrimary.second, 28)
                            Text(
                                text = chosenPrimary.second,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        IconButton(
                            onClick = {
                                val oldP = primaryId
                                primaryId = secondaryId
                                secondaryId = oldP
                                selectedRatio = (1f - selectedRatio).coerceIn(0.22f, 0.78f)
                            },
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = stringResource(R.string.car_split_swap),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SplitCandidateAvatar(chosenSecondary.third, chosenSecondary.second, 28)
                            Text(
                                text = chosenSecondary.second,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // App 1 Selector Field (single-line, icon-aligned)
                    SplitAppPickerField(
                        title = stringResource(R.string.split_shortcut_pick_first),
                        selected = chosenPrimary,
                        onClick = { pickingSlot = 1 },
                    )

                    // App 2 Selector Field (single-line, icon-aligned)
                    SplitAppPickerField(
                        title = stringResource(R.string.split_shortcut_pick_second),
                        selected = chosenSecondary,
                        onClick = { pickingSlot = 2 },
                    )

                    // Equal-Weight 4-Column Ratio Selector (never wraps or misaligns rows)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.split_shortcut_ratio_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            listOf(0.5f to "50:50", 0.6f to "60:40", 0.4f to "40:60", 0.7f to "70:30").forEach { (r, lbl) ->
                                val isSelected = kotlin.math.abs(selectedRatio - r) < 0.02f
                                val shape = RoundedCornerShape(10.dp)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clip(shape)
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceContainer,
                                        )
                                        .border(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outlineVariant,
                                            shape = shape,
                                        )
                                        .clickable { selectedRatio = r },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = lbl,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }

                    // Optional Custom Shortcut Name
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it },
                        label = {
                            Text(
                                text = stringResource(R.string.split_shortcut_name_hint),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // Aligned Action Footer Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = { showCreateDialog = false }) {
                            Text(
                                text = stringResource(R.string.common_cancel),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        Button(
                            enabled = primaryId.isNotBlank() && secondaryId.isNotBlank() && primaryId != secondaryId,
                            onClick = {
                                if (!settings.splitScreen) settings.splitScreen = true
                                val created = SplitPairShortcut(
                                    id = SplitPairShortcut.newCustomId(),
                                    primaryKey = primaryId,
                                    secondaryKey = secondaryId,
                                    customLabel = customName.trim(),
                                    ratio = selectedRatio,
                                )
                                onShortcutsChange(shortcuts + created)
                                showCreateDialog = false
                            },
                        ) {
                            Text(
                                text = stringResource(R.string.split_shortcut_confirm_create),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }

        val activeSlot = pickingSlot
        if (activeSlot != null) {
            val slotTitle = stringResource(
                if (activeSlot == 1) R.string.split_shortcut_pick_first
                else R.string.split_shortcut_pick_second,
            )
            val slotCandidates = if (activeSlot == 1) singleCandidates else secondaryCandidates
            val currentChosenId = if (activeSlot == 1) primaryId else secondaryId
            SplitCandidatePickerDialog(
                title = slotTitle,
                candidates = slotCandidates,
                selectedId = currentChosenId,
                onDismiss = { pickingSlot = null },
                onSelect = { chosenId ->
                    if (activeSlot == 1) {
                        if (chosenId == secondaryId) {
                            secondaryId = primaryId
                        }
                        primaryId = chosenId
                    } else {
                        secondaryId = chosenId
                    }
                    pickingSlot = null
                },
            )
        }
    }
}

@Composable
private fun SplitCandidateAvatar(icon: Bitmap?, label: String, sizeDp: Int) {
    val shape = RoundedCornerShape((sizeDp * 0.28f).dp.coerceAtLeast(6.dp))
    if (icon != null) {
        Image(
            bitmap = icon.asImageBitmap(),
            contentDescription = null,
            modifier = Modifier.size(sizeDp.dp).clip(shape),
        )
    } else {
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(shape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label.take(1).uppercase(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun SplitAppPickerField(
    title: String,
    selected: Triple<String, String, Bitmap?>,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        val fieldShape = RoundedCornerShape(12.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(fieldShape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, fieldShape)
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SplitCandidateAvatar(selected.third, selected.second, 28)
            Text(
                text = selected.second,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun SplitCandidatePickerDialog(
    title: String,
    candidates: List<Triple<String, String, Bitmap?>>,
    selectedId: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(candidates, search) {
        if (search.isBlank()) candidates
        else candidates.filter { (id, lbl, _) -> matchesAppSearch(lbl, id, search) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.80f)
                .padding(horizontal = 18.dp, vertical = 24.dp)
                .widthIn(max = 420.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.common_cancel),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.launcher_search_hint),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(20.dp))
                    },
                    trailingIcon = {
                        if (search.isNotEmpty()) {
                            IconButton(onClick = { search = "" }) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.common_clear),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (filtered.isEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.apps_no_search_results),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 16.dp, horizontal = 8.dp),
                            )
                        }
                    } else {
                        items(filtered, key = { it.first }) { (id, label, icon) ->
                            val isChosen = id == selectedId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isChosen) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                        else Color.Transparent,
                                    )
                                    .clickable { onSelect(id) }
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                SplitCandidateAvatar(icon, label, 32)
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (isChosen) FontWeight.SemiBold else FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (isChosen) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun singleAppCandidates(
    l: LauncherLists,
    activeLaunched: List<LaunchableApp>,
    hidden: Set<String>,
    phoneScreen: Boolean,
    browser: Boolean,
    videos: Boolean = false,
): List<Triple<String, String, android.graphics.Bitmap?>> {
    val ctx = LocalContext.current
    val homeApp = remember { HomeStore(ctx).load().hasContent }
    val aaFmt = stringResource(R.string.app_label_android_auto_format)
    val launchedPkgs = remember(activeLaunched) { activeLaunched.mapTo(HashSet()) { it.pkg } }
    val phoneLabel = stringResource(R.string.setup_app_entry_phone)
    val settingsLabel = stringResource(R.string.setup_app_entry_settings)
    val notifLabel = stringResource(R.string.setup_app_entry_notifications)
    val phoneScreenLabel = stringResource(R.string.phone_section_title)
    val browserLabel = stringResource(R.string.browser_app_label)
    val videosLabel = stringResource(R.string.videos_app_label)
    val homeLabel = stringResource(R.string.home_app_label)
    return remember(
        l,
        activeLaunched,
        hidden,
        phoneScreen,
        browser,
        videos,
        homeApp,
        aaFmt,
        phoneLabel,
        settingsLabel,
        notifLabel,
        phoneScreenLabel,
        browserLabel,
        videosLabel,
        homeLabel,
    ) {
        buildList {
            activeLaunched.forEach { add(Triple(CarRuntime.standaloneId(it.pkg), it.label, it.icon)) }
            l.carApps.forEach {
                val id = CarRuntime.carId(it)
                if (AareAppsSelectionLogic.isAaEntryVisibleInCar(id, it.packageName, hidden)) {
                    val lbl = if (it.packageName in launchedPkgs) aaFmt.format(it.label) else it.label
                    add(Triple(id, lbl, it.icon))
                }
            }
            l.projectedNav.forEach {
                val id = CarRuntime.carDrivingId(it.packageName)
                if (AareAppsSelectionLogic.isAaEntryVisibleInCar(id, it.packageName, hidden)) {
                    val lbl = if (it.packageName in launchedPkgs) aaFmt.format(it.label) else it.label
                    add(Triple(id, lbl, it.icon))
                }
            }
            l.media.forEach {
                val id = CarRuntime.mediaId(it.packageName)
                if (AareAppsSelectionLogic.isAaEntryVisibleInCar(id, it.packageName, hidden)) {
                    val lbl = if (it.packageName in launchedPkgs) aaFmt.format(it.label) else it.label
                    add(Triple(id, lbl, it.icon))
                }
            }
            l.messaging.forEach {
                val id = CarRuntime.messagingId(it.packageName)
                if (AareAppsSelectionLogic.isAaEntryVisibleInCar(id, it.packageName, hidden)) {
                    val lbl = if (it.packageName in launchedPkgs) aaFmt.format(it.label) else it.label
                    add(Triple(id, lbl, it.icon))
                }
            }
            if (CarRuntime.PHONE_ID !in hidden) add(Triple(CarRuntime.PHONE_ID, phoneLabel, null))
            add(Triple(CarRuntime.SETTINGS_ID, settingsLabel, null))
            if (CarRuntime.NOTIFICATIONS_ID !in hidden) add(Triple(CarRuntime.NOTIFICATIONS_ID, notifLabel, null))
            if (phoneScreen) add(Triple(CarRuntime.PHONE_SCREEN_ID, phoneScreenLabel, null))
            if (browser) add(Triple(CarRuntime.BROWSER_ID, browserLabel, null))
            if (videos) add(Triple(CarRuntime.VIDEOS_ID, videosLabel, null))
            if (homeApp) add(Triple(CarRuntime.HOME_ID, homeLabel, null))
        }
    }
}

/**
 * Everything the car launcher can list, keyed as `CarRuntime` does (explicit entry ids):
 * shared by the launcher's own order ([AppOrder]) and the rail's ([RailAppsSection]).
 */
@Composable
private fun launcherCandidates(
    l: LauncherLists,
    activeLaunched: List<LaunchableApp>,
    hidden: Set<String>,
    phoneScreen: Boolean,
    browser: Boolean,
    videos: Boolean = false,
    splitShortcuts: List<SplitPairShortcut> = emptyList(),
): List<Triple<String, String, android.graphics.Bitmap?>> {
    val singles = singleAppCandidates(l, activeLaunched, hidden, phoneScreen, browser, videos)
    val byId = remember(singles) { singles.associateBy { it.first } }
    val shortcutTriples = remember(splitShortcuts, byId, hidden) {
        splitShortcuts.mapNotNull { sc ->
            if (sc.entryId in hidden) return@mapNotNull null
            val c1 = byId[sc.primaryKey]
            val c2 = byId[sc.secondaryKey]
                ?: if (sc.secondaryKey == SplitPairShortcut.SAMPLE_SECONDARY_KEY) {
                    byId["standalone:app.revanced.android.youtube"] ?: byId["standalone:app.rvx.android.youtube"]
                } else null
            if (c1 == null || c2 == null || c1.first == c2.first) return@mapNotNull null
            val lbl = sc.customLabel.ifBlank { "${c1.second} + ${c2.second}" }
            val bmp = composeSplitPairBitmap(c1.third, c2.third, c1.second, c2.second, sizePx = 96)
            Triple(sc.entryId, lbl, bmp)
        }
    }
    return shortcutTriples + singles
}

/** Signing in to a Jellyfin server for the car's Videos app. The password is sent once and not kept. */
@Composable
private fun JellyfinSettings(settings: Settings) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var account by remember { mutableStateOf(net.prototux.aare.player.JellyfinAccount.load(settings)) }
    var server by remember {
        mutableStateOf(settings.jellyfinServer?.ifBlank { null } ?: net.prototux.aare.player.JellyfinClient.DEFAULT_SERVER)
    }
    var allowLanHttp by remember { mutableStateOf(settings.jellyfinAllowLanHttp) }
    var user by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.jellyfin_title), style = MaterialTheme.typography.titleSmall)
        val a = account
        if (a != null) {
            Text(stringResource(R.string.jellyfin_signed_in, a.userName, a.serverLabel), style = MaterialTheme.typography.bodyMedium)
            androidx.compose.material3.OutlinedButton(onClick = {
                net.prototux.aare.player.JellyfinAccount.clear(settings)
                DiagLog.add("jellyfin: signed out")
                account = null
            }) { Text(stringResource(R.string.jellyfin_sign_out)) }
            if (a.server.startsWith("http://", ignoreCase = true)) {
                Toggle(
                    stringResource(R.string.jellyfin_http_lan_title),
                    stringResource(R.string.jellyfin_http_lan_subtitle),
                    allowLanHttp,
                ) {
                    allowLanHttp = it
                    settings.jellyfinAllowLanHttp = it
                    account = net.prototux.aare.player.JellyfinAccount.load(settings)
                }
            }
            var maxKbps by remember { mutableIntStateOf(settings.jellyfinMaxKbps) }
            Choices(stringResource(R.string.jellyfin_quality_title), listOf(0, 8_000, 4_000, 2_000).map {
                "$it" to if (it == 0) stringResource(R.string.jellyfin_quality_original) else "${it / 1000} Mbps"
            }, "$maxKbps") { maxKbps = it.toInt(); settings.jellyfinMaxKbps = maxKbps }
            Text(stringResource(R.string.jellyfin_quality_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@Column
        }
        Text(stringResource(R.string.jellyfin_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(value = server, onValueChange = { server = it }, label = { Text(stringResource(R.string.jellyfin_server_label)) },
            singleLine = true, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Uri))
        val refusal = net.prototux.aare.player.JellyfinClient.plainHttpRefusal(server, allowLanHttp)
        if (refusal != null) {
            Text(refusal.userMessage(ctx), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        Toggle(
            stringResource(R.string.jellyfin_http_lan_title),
            stringResource(R.string.jellyfin_http_lan_subtitle),
            allowLanHttp,
        ) { allowLanHttp = it; settings.jellyfinAllowLanHttp = it }
        OutlinedTextField(value = user, onValueChange = { user = it }, label = { Text(stringResource(R.string.jellyfin_user_label)) },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text(stringResource(R.string.jellyfin_password_label)) },
            singleLine = true, modifier = Modifier.fillMaxWidth(),
            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Password))
        error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
        val serverOk = net.prototux.aare.player.JellyfinClient.hasValidServer(server) && refusal == null
        androidx.compose.material3.Button(enabled = !busy && serverOk && user.isNotBlank(), onClick = {
            busy = true; error = null
            val s = server; val u = user; val p = password; val lan = allowLanHttp
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching { net.prototux.aare.player.JellyfinClient.signIn(s, u, p, settings.instanceId, lan) }
                }
                busy = false
                result.onSuccess {
                    it.save(settings)
                    // No server or user name: people post this log in issues.
                    DiagLog.add("jellyfin: signed in")
                    password = ""
                    account = it
                }.onFailure {
                    // The message never holds the password or the token (JellyfinClient).
                    error = (it as? net.prototux.aare.player.PlainHttpRefused)?.userMessage(ctx) ?: it.message ?: it.javaClass.simpleName
                    // The class only: a message can name the server.
                    DiagLog.add("jellyfin: sign-in failed (${it.javaClass.simpleName})")
                }
            }
        }) { Text(stringResource(if (busy) R.string.jellyfin_signing_in else R.string.jellyfin_sign_in)) }
    }
}

/** The order of the car's app list: the visible apps, sorted by dragging. */
@Composable
private fun AppOrder(
    settings: Settings,
    l: LauncherLists,
    activeLaunched: List<LaunchableApp>,
    hidden: Set<String>,
    phoneScreen: Boolean,
    browser: Boolean,
    videos: Boolean,
    splitShortcuts: List<SplitPairShortcut>,
    searchQuery: String,
) {
    val all = launcherCandidates(l, activeLaunched, hidden, phoneScreen, browser, videos, splitShortcuts)
    var order by remember { mutableStateOf(settings.appOrder) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    val index = order.withIndex().associate { (i, k) -> k to i }
    val sorted = all.sortedWith(compareBy({ index[it.first] ?: Int.MAX_VALUE }, { it.second.lowercase() }))
    val filtered = remember(sorted, searchQuery) {
        if (searchQuery.isBlank()) sorted
        else sorted.filter { (k, label, _) -> matchesAppSearch(label, k, searchQuery) }
    }
    fun move(i: Int, by: Int) {
        val merged = order.movedAmong(sorted.map { it.first }, i, by)
        order = merged; settings.appOrder = merged
    }
    Section(stringResource(R.string.setup_section_app_order)) {
        val drag = remember { RowDrag() }
        val sortable = searchQuery.isBlank()
        val capped = sortable && !expanded && filtered.size > 20
        val shown = if (capped) filtered.take(20) else filtered
        shown.forEachIndexed { i, (key, label, icon) -> key(key) {
            SortableRow(key, i, shown.size, drag, Modifier.padding(vertical = 4.dp), sortable = sortable, move = { move(i, it) }) {
                if (icon != null) Image(icon.asImageBitmap(), null, Modifier.size(32.dp).clip(CircleShape))
                else Box(Modifier.size(32.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer))
                Spacer(Modifier.width(12.dp))
                Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            }
        } }
        if (sortable && filtered.size > 20) {
            TextButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) {
                Text(if (expanded) stringResource(R.string.apps_show_less) else stringResource(R.string.apps_show_more_format, filtered.size))
            }
        }
    }
}

/**
 * The rail's own, shorter app list, picked on the phone: a switch per candidate (the same ones the
 * launcher order lists) to put it on the rail, and dragging to order the chosen ones. Nothing chosen
 * (the default): the rail keeps its built-in set (today's behaviour) — see CarShell.RailContent.
 */
@Composable
private fun RailAppsSection(
    settings: Settings,
    l: LauncherLists,
    activeLaunched: List<LaunchableApp>,
    hidden: Set<String>,
    phoneScreen: Boolean,
    browser: Boolean,
    videos: Boolean,
    splitShortcuts: List<SplitPairShortcut>,
    searchQuery: String,
) {
    val candidates = launcherCandidates(l, activeLaunched, hidden, phoneScreen, browser, videos, splitShortcuts)
    var compact by remember { mutableStateOf(settings.compactRail) }
    var spacing by remember { mutableStateOf(settings.railSpacing) }
    var chosen by remember { mutableStateOf(settings.railApps) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    fun setChosen(keys: List<String>) { chosen = keys; settings.railApps = keys }
    val chosenIndex = chosen.withIndex().associate { (i, k) -> k to i }
    val sorted = candidates.sortedWith(compareBy({ chosenIndex[it.first] ?: Int.MAX_VALUE }, { it.second.lowercase() }))
    val filtered = remember(sorted, searchQuery) {
        if (searchQuery.isBlank()) sorted
        else sorted.filter { (k, label, _) -> matchesAppSearch(label, k, searchQuery) }
    }
    Section(stringResource(R.string.setup_section_car_rail)) {
        Text(stringResource(R.string.setup_car_rail_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Toggle(stringResource(R.string.setup_toggle_compact_rail_title), stringResource(R.string.setup_toggle_compact_rail_subtitle), compact) {
            compact = it; settings.compactRail = it
        }
        Spacer(Modifier.height(8.dp))
        val gap = spacing ?: railGapDp(compact, bottom = settings.railPosition == Settings.RAIL_BOTTOM)
        fun setSpacing(dp: Int?) { spacing = dp; settings.railSpacing = dp }
        Text(stringResource(R.string.setup_rail_spacing), style = MaterialTheme.typography.bodyLarge)
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { setSpacing(gap - 1) }, enabled = gap > 0) { Text("\u2212") }
            Text(stringResource(R.string.setup_rail_spacing_dp, gap), style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center, modifier = Modifier.width(80.dp))
            OutlinedButton(onClick = { setSpacing(gap + 1) }, enabled = gap < 40) { Text("+") }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { setSpacing(null) }, enabled = spacing != null) { Text(stringResource(R.string.setup_rail_spacing_reset)) }
        }
        Spacer(Modifier.height(8.dp))
        val drag = remember { RowDrag() }
        val shownChosen = sorted.map { it.first }.filter { it in chosenIndex }
        val sortable = searchQuery.isBlank()
        val capped = sortable && !expanded && filtered.size > 20
        val shownList = if (capped) filtered.take(maxOf(20, shownChosen.size)) else filtered
        shownList.forEach { (key, label, icon) -> key(key) {
            val i = shownChosen.indexOf(key)
            val on = i >= 0
            SortableRow(key, i, shownChosen.size, drag, Modifier.clickable { setChosen(chosen.withKey(key, !on)) }.padding(vertical = 4.dp),
                sortable = on && sortable, move = { setChosen(chosen.movedAmong(shownChosen, i, it)) }) {
                Switch(checked = on, onCheckedChange = { setChosen(chosen.withKey(key, it)) })
                Spacer(Modifier.width(12.dp))
                if (icon != null) Image(icon.asImageBitmap(), null, Modifier.size(32.dp).clip(CircleShape))
                else Box(Modifier.size(32.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer))
                Spacer(Modifier.width(12.dp))
                Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            }
        } }
        if (sortable && filtered.size > maxOf(20, shownChosen.size)) {
            TextButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) {
                Text(if (expanded) stringResource(R.string.apps_show_less) else stringResource(R.string.apps_show_more_format, filtered.size))
            }
        }
    }
}

@Composable
private fun AppGroup(title: String) {
    Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
}


/**
 * What a launched app may do while driving. "Navigation" is offered to navigation apps only: any
 * other app a passenger wants to use while driving is what passenger mode is for.
 */
@Composable
private fun DrivingRuleChoice(rule: StandaloneDrivingRule?, navigation: Boolean, onSelect: (StandaloneDrivingRule) -> Unit) {
    val current = effectiveDrivingRule(rule, navigation)
    Column(Modifier.padding(start = 52.dp, bottom = 12.dp)) {
        Choices(
            stringResource(R.string.standalone_rule_title),
            StandaloneDrivingRule.offered(navigation).map { r ->
                r.key to stringResource(when (r) {
                    StandaloneDrivingRule.PARKED_ONLY -> R.string.standalone_rule_parked
                    StandaloneDrivingRule.AUDIO_ONLY -> R.string.standalone_rule_audio
                    StandaloneDrivingRule.NAVIGATION -> R.string.standalone_rule_navigation
                })
            },
            current.key,
        ) { key -> StandaloneDrivingRule.byKey(key)?.let(onSelect) }
        if (current == StandaloneDrivingRule.NAVIGATION) {
            Text(stringResource(R.string.standalone_rule_navigation_note),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        }
    }
}

/** A launchable app for the standalone allow-list; [navigation]: it may be given the navigation rule. */
private data class LaunchableApp(val pkg: String, val label: String, val icon: android.graphics.Bitmap?, val navigation: Boolean)

/** Every app with a launcher icon, except AARE itself and Google Android Auto, with calendar-aware icons. */
private fun launchableApps(ctx: android.content.Context): List<LaunchableApp> =
    AndroidAutoApps.allLaunchablePhoneApps(ctx, iconSizePx = 96).map { app ->
        LaunchableApp(
            pkg = app.packageName,
            label = app.label,
            icon = app.icon,
            navigation = isNavigationApp(app.packageName, app.category),
        )
    }

@Composable
private fun AppRow(
    icon: android.graphics.Bitmap?,
    label: String,
    kind: String,
    visible: Boolean,
    pinned: Boolean = false,
    onTogglePin: (() -> Unit)? = null,
    floatingBubble: Boolean = false,
    onToggleFloatingBubble: (() -> Unit)? = null,
    onVisible: (Boolean) -> Unit,
) {
    Row(Modifier.fillMaxWidth().clickable { onVisible(!visible) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) Image(icon.asImageBitmap(), null, Modifier.size(40.dp).clip(CircleShape))
        else Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
            Text(label.take(1), color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(kind, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (onToggleFloatingBubble != null) {
            IconButton(onClick = onToggleFloatingBubble, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Rounded.BubbleChart,
                    contentDescription = stringResource(R.string.floating_bubble_app_toggle),
                    tint = if (floatingBubble) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        if (onTogglePin != null) {
            IconButton(onClick = onTogglePin, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = if (pinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                    contentDescription = stringResource(if (pinned) R.string.app_unpin else R.string.app_pin_to_top),
                    tint = if (pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(4.dp))
        }
        Switch(checked = visible, onCheckedChange = onVisible)
    }
}

@Composable
private fun UnsupportedRow(app: UnsupportedCarApp) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        app.icon?.let { Image(it.asImageBitmap(), null, Modifier.size(40.dp).clip(CircleShape)) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(app.label, style = MaterialTheme.typography.bodyLarge)
            Text(app.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ---------------------------------------------------------------- assistant

/** Which assistant the steering-wheel voice button opens: the phone's default, or one picked here. */
@Composable
private fun AssistantCard(settings: Settings) {
    val ctx = LocalContext.current
    val choices = remember(ctx) {
        val car = AppListCache.peek(ctx)?.carApps ?: CarAppCatalog.query(ctx)
        Assistants.query(ctx, car)
    }
    val phoneDefault = remember { Assistants.phoneDefault(ctx) }
    var chosen by remember { mutableStateOf(settings.assistantPackage) }
    var onCarScreen by remember { mutableStateOf(settings.assistantOnCarScreen) }
    val launcherAvailable = rememberPrivileged().appLauncher
    fun choose(pkg: String?) { chosen = pkg; settings.assistantPackage = pkg }
    Section(stringResource(R.string.assistant_settings_title)) {
        val defaultLabel = phoneDefault?.let { pkg -> choices.firstOrNull { it.packageName == pkg }?.label ?: Assistants.label(ctx, pkg) ?: pkg }
        AssistantRow(
            title = stringResource(R.string.assistant_same_as_phone),
            subtitle = defaultLabel ?: stringResource(R.string.assistant_no_default),
            app = null, selected = chosen == null, onSelect = { choose(null) },
        )
        val hasCarAppSubtitle = stringResource(R.string.assistant_has_car_app_subtitle)
        val opensOnCarScreenSubtitle = stringResource(R.string.assistant_opens_on_car_screen)
        val opensOnPhoneSubtitle = stringResource(R.string.assistant_opens_on_phone)
        choices.forEach { app ->
            AssistantRow(
                title = app.label,
                subtitle = when {
                    app.hasCarApp -> hasCarAppSubtitle
                    onCarScreen && launcherAvailable -> opensOnCarScreenSubtitle
                    else -> opensOnPhoneSubtitle
                },
                app = app, selected = chosen == app.packageName, onSelect = { choose(app.packageName) },
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.assistant_hint),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (launcherAvailable) {
            Spacer(Modifier.height(8.dp))
            Toggle(
                stringResource(R.string.assistant_car_screen_toggle_title),
                stringResource(R.string.assistant_car_screen_toggle_subtitle),
                onCarScreen,
            ) { onCarScreen = it; settings.assistantOnCarScreen = it }
        }
        var stopStyle by remember { mutableStateOf(settings.assistantStopStyle) }
        Spacer(Modifier.height(8.dp))
        Select(stringResource(R.string.assistant_stop_style_title), listOf(
            Settings.ASSISTANT_STOP_VOICE_BUTTON to stringResource(R.string.assistant_stop_style_voice_button),
            Settings.ASSISTANT_STOP_RED_RESTART to stringResource(R.string.assistant_stop_style_red_restart),
            Settings.ASSISTANT_STOP_RED_STOP to stringResource(R.string.assistant_stop_style_red_stop),
        ), stopStyle) { stopStyle = it; settings.assistantStopStyle = it }
        var links by remember { mutableStateOf(settings.assistantLinks) }
        Spacer(Modifier.height(8.dp))
        Toggle(stringResource(R.string.assistant_links_title), stringResource(R.string.assistant_links_subtitle), links) {
            links = it; settings.assistantLinks = it
        }
    }
}

@Composable
private fun AssistantRow(title: String, subtitle: String, app: AssistantApp?, selected: Boolean, onSelect: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onSelect).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = onSelect)
        Spacer(Modifier.width(8.dp))
        app?.icon?.let {
            Image(it.asImageBitmap(), null, Modifier.size(40.dp).clip(CircleShape))
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ---------------------------------------------------------------- certificates

@Composable
private fun CertificatesCard(certs: CertificateStore, state: ProjectionService.State) {
    val ctx = LocalContext.current
    var entries by remember { mutableStateOf(certs.entries()) }
    // Saveable: the system picker can outlive the activity, and the key picker's result needs the certificate.
    var pickCert by rememberSaveable { mutableStateOf<Uri?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var p12 by rememberSaveable { mutableStateOf<Uri?>(null) }
    var downloading by remember { mutableStateOf(false) }
    val settings = remember { Settings(ctx) }
    var autoUpdate by remember { mutableStateOf(settings.certAutoUpdate) }
    val scope = rememberCoroutineScope()
    val keyPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { keyUri ->
        val certUri = pickCert ?: return@rememberLauncherForActivityResult
        if (keyUri == null) return@rememberLauncherForActivityResult
        error = runCatching {
            val cert = ctx.contentResolver.openInputStream(certUri)!!.use { it.readBytes().decodeToString() }
            val key = ctx.contentResolver.openInputStream(keyUri)!!.use { it.readBytes().decodeToString() }
            certs.importPem(displayName(ctx, certUri), cert, key)
            entries = certs.entries()
        }.exceptionOrNull()?.message
    }
    val certPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        // Document URIs (msf:1234) carry no extension: ask the provider for the file name and type.
        val name = displayName(ctx, uri)
        val type = ctx.contentResolver.getType(uri)
        if (name.endsWith(".p12", true) || name.endsWith(".pfx", true) || type == "application/x-pkcs12") p12 = uri
        else { pickCert = uri; keyPicker.launch(arrayOf("*/*")) }
    }
    Section(stringResource(R.string.cert_section_title)) {
        Text(stringResource(R.string.cert_hint),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        entries.forEach { e ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(e.name, style = MaterialTheme.typography.bodyLarge)
                    Text(stringResource(R.string.cert_entry_subtitle, e.subject.take(60), DateFormat.getDateInstance().format(e.notAfter)), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (e.removable) TextButton(onClick = { certs.remove(e); entries = certs.entries() }) { Text(stringResource(R.string.cert_action_remove)) }
            }
        }
        Row {
            TextButton(onClick = { certPicker.launch(arrayOf("*/*")) }) { Text(stringResource(R.string.cert_action_import)) }
            TextButton(enabled = !downloading, onClick = {
                downloading = true
                error = null
                scope.launch {
                    error = runCatching {
                        val d = withContext(Dispatchers.IO) { CertificateDownload.fetch() }
                        certs.importDownloaded(d)
                        entries = certs.entries()
                        CertificateUpdates.refresh(ctx)
                    }.exceptionOrNull()?.let { downloadError(ctx, it) }
                    downloading = false
                }
            }) { Text(stringResource(if (downloading) R.string.cert_action_downloading else R.string.cert_action_download)) }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        Toggle(stringResource(R.string.cert_auto_update_title), stringResource(R.string.cert_auto_update_subtitle), autoUpdate) {
            autoUpdate = it; settings.certAutoUpdate = it; CertificateUpdates.refresh(ctx)
        }
    }
    p12?.let { uri ->
        var password by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { p12 = null },
            title = { Text(stringResource(R.string.cert_p12_dialog_title)) },
            text = { OutlinedTextField(password, { password = it }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    error = runCatching { certs.importPkcs12(displayName(ctx, uri), uri, password.toCharArray()); entries = certs.entries() }
                        .exceptionOrNull()?.message
                    p12 = null
                }) { Text(stringResource(R.string.cert_action_import_confirm)) }
            },
            dismissButton = { TextButton(onClick = { p12 = null }) { Text(stringResource(R.string.common_cancel)) } },
        )
    }
}

/** What to tell the user when Download certificate fails. */
private fun downloadError(ctx: Context, e: Throwable): String = when (e) {
    is CertificateDownload.Unavailable -> ctx.getString(R.string.cert_download_unavailable, CertificateDownload.SOURCE)
    is CertificateDownload.Invalid -> ctx.getString(R.string.cert_download_invalid, e.message)
    is java.io.IOException -> ctx.getString(R.string.cert_download_network, e.message ?: e.toString())
    else -> e.message ?: e.toString()
}

/** The picked file's name as the provider shows it, for naming an imported certificate. */
private fun displayName(ctx: Context, uri: Uri): String =
    runCatching {
        ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/') ?: ctx.getString(R.string.cert_imported_fallback)

/** One label/value line; renders nothing when the car hasn't reported this value yet. */
@Composable
private fun DataRow(label: String, value: String?) {
    if (value == null) return
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace))
    }
}

/**
 * A read-only view of everything the head unit tells AARE about the car: its identity and the live
 * value of every sensor it reports (an "OBD-ish" viewer, but for the AAP sensor stream). All values
 * come from [CarData.state] and [ProjectionService.state], which update themselves.
 */
@Composable
private fun CarDataCard() {
    val car by CarData.state.collectAsState()
    val proj by ProjectionService.state.collectAsState()
    val ctx = LocalContext.current
    val settings = remember { Settings(ctx) }
    var inCar by remember { mutableStateOf(settings.carDataApp) }
    var obdOn by remember { mutableStateOf(settings.obdAdapter) }
    var obdFake by remember { mutableStateOf(settings.obdSimulated) }
    val obdStatus by net.prototux.aare.obd.ObdReader.status.collectAsState()
    val obd by net.prototux.aare.obd.ObdReader.readings.collectAsState()
    Section(stringResource(R.string.setup_page_car_data_title)) {
        Toggle(stringResource(R.string.car_data_show_in_car_title), stringResource(R.string.car_data_show_in_car_subtitle), inCar) { inCar = it; settings.carDataApp = it }
        // Takes effect at the next connection (the reader runs with the car session).
        Toggle(stringResource(R.string.obd_adapter_title), stringResource(R.string.obd_adapter_subtitle), obdOn) { obdOn = it; settings.obdAdapter = it }
        if (obdOn) {
            // Which paired device to read: by default any clearly named adapter, or the one picked here.
            val paired = remember { net.prototux.aare.obd.BluetoothObdLink.pairedDevices(ctx) }
            var chosen by remember { mutableStateOf(settings.obdAdapterAddress.orEmpty()) }
            val options = listOf("" to stringResource(R.string.obd_adapter_auto)) + paired +
                listOfNotNull(chosen.takeIf { c -> c.isNotEmpty() && paired.none { it.first == c } }?.let { it to it })
            Spacer(Modifier.height(8.dp))
            Select(stringResource(R.string.obd_adapter_pick), options, chosen) { chosen = it; settings.obdAdapterAddress = it.ifEmpty { null } }
        }
        if (obdOn && net.prototux.aare.BuildConfig.DEBUG) {
            Toggle(stringResource(R.string.obd_simulated_title), stringResource(R.string.obd_simulated_subtitle), obdFake) { obdFake = it; settings.obdSimulated = it }
        }
        if (!car.connected) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.car_data_not_connected), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (!car.connected) return
    Spacer(Modifier.height(16.dp))
    val on = stringResource(R.string.car_data_on); val off = stringResource(R.string.car_data_off)
    val yes = stringResource(R.string.car_data_yes); val no = stringResource(R.string.car_data_no)
    fun onOff(b: Boolean?) = b?.let { if (it) on else off }
    fun yesNo(b: Boolean?) = b?.let { if (it) yes else no }

    Section(stringResource(R.string.car_data_section_car)) {
        val id = car.identity
        DataRow(stringResource(R.string.car_data_identity),
            id?.let { listOfNotNull(it.make.ifBlank { null }, it.model.ifBlank { null }, it.year?.toString()).joinToString(" ").ifBlank { null } })
        DataRow(stringResource(R.string.car_data_head_unit), proj.headUnit.ifBlank { null })
        DataRow(stringResource(R.string.car_data_connection), proj.transport.ifBlank { null })
        DataRow(stringResource(R.string.car_data_video), proj.video.ifBlank { null })
        if (car.advertised.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.car_data_advertised), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(car.advertised.map { it.name.removePrefix("SENSOR_") }.sorted().joinToString(", "),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    Spacer(Modifier.height(16.dp))
    Section(stringResource(R.string.car_data_section_live)) {
        DataRow(stringResource(R.string.car_data_driving), car.drivingStatus?.let { if (it.value == 0) stringResource(R.string.car_data_parked) else stringResource(R.string.car_data_moving) })
        DataRow(stringResource(R.string.car_data_night), car.nightMode?.let { if (it.value) stringResource(R.string.car_data_night_on) else stringResource(R.string.car_data_night_off) })
        DataRow(stringResource(R.string.car_data_speed), car.speed?.let { "%.0f km/h".format(it.value.metersPerSecond * 3.6f) })
        DataRow(stringResource(R.string.car_data_cruise), car.speed?.value?.cruiseSetSpeed?.let { "$it" })
        DataRow(stringResource(R.string.car_data_rpm), car.rpm?.let { "%.0f".format(it.value) })
        DataRow(stringResource(R.string.car_data_gear), car.gearName)
        DataRow(stringResource(R.string.car_data_parking_brake), onOff(car.parkingBrake?.value))
        DataRow(stringResource(R.string.car_data_odometer), car.odometer?.let { o ->
            "%.0f km".format(o.value.km) + (o.value.tripKm?.let { " · trip %.0f km".format(it) } ?: "") })
        DataRow(stringResource(R.string.car_data_fuel), car.fuel?.let { f ->
            listOfNotNull(f.value.levelPercent?.let { "$it%" }, f.value.rangeKm?.let { "$it km" }, if (f.value.low == true) stringResource(R.string.car_data_low) else null)
                .joinToString(" · ").ifBlank { null } })
        DataRow(stringResource(R.string.car_data_compass), car.compass?.let { "%.0f°".format(it.value.bearingDeg) })
        DataRow(stringResource(R.string.car_data_satellites), car.satellites?.let { s -> "${s.value.inUse}" + (s.value.inView?.let { " / $it" } ?: "") })
        DataRow(stringResource(R.string.car_data_environment), car.environment?.let { e ->
            listOfNotNull(e.value.temperatureC?.let { "%.1f °C".format(it) }, e.value.pressureKpa?.let { "%.0f kPa".format(it) }, e.value.rain?.let { if (it > 0) stringResource(R.string.car_data_rain) else null })
                .joinToString(" · ").ifBlank { null } })
        DataRow(stringResource(R.string.car_data_climate), car.hvac?.let { h ->
            listOfNotNull(h.value.targetC?.let { "→ %.0f °C".format(it) }, h.value.currentC?.let { "%.0f °C".format(it) }).joinToString(" · ").ifBlank { null } })
        DataRow(stringResource(R.string.car_data_steering), car.deadReckoning?.value?.steeringAngleDeg?.let { "%.0f°".format(it) })
        DataRow(stringResource(R.string.car_data_tyres), car.tirePressuresKpa?.let { t -> t.value.joinToString(" · ") { "%.0f".format(it) } + " kPa" })
        DataRow(stringResource(R.string.car_data_doors), car.doors?.let { d ->
            val open = buildList {
                if (d.value.hoodOpen == true) add(stringResource(R.string.car_data_hood))
                if (d.value.trunkOpen == true) add(stringResource(R.string.car_data_trunk))
                repeat(d.value.doorsOpen.count { it }) { add(stringResource(R.string.car_data_door)) }
            }
            if (open.isEmpty()) stringResource(R.string.car_data_closed) else open.joinToString(", ") })
        DataRow(stringResource(R.string.car_data_lights), car.lights?.let { l ->
            listOfNotNull(l.value.headLights?.name?.lowercase(), l.value.turn?.takeIf { it != CarData.Turn.NONE }?.name?.lowercase(),
                if (l.value.hazard == true) stringResource(R.string.car_data_hazard) else null).joinToString(" · ").ifBlank { null } })
        DataRow(stringResource(R.string.car_data_passenger), yesNo(car.passengerPresent?.value))
        DataRow(stringResource(R.string.car_data_toll), yesNo(car.tollCardPresent?.value))
        DataRow(stringResource(R.string.car_data_accelerometer), car.accelerometer?.let { a -> xyz(a.value) }?.let { "$it m/s²" })
        DataRow(stringResource(R.string.car_data_gyroscope), car.gyroscope?.let { g -> xyz(g.value) }?.let { "$it rad/s" })
        DataRow(stringResource(R.string.car_data_dtc), dtcText(car.diagnostics?.value))
    }
    if (obdOn) {
        Spacer(Modifier.height(16.dp))
        Section(stringResource(R.string.obd_section)) {
            net.prototux.aare.ui.car.obdDataLines(obdStatus, obd).forEach { (label, value) -> DataRow(label, value) }
        }
    }
}

private fun xyz(v: CarData.Vector3): String? =
    listOf(v.x, v.y, v.z).let { if (it.all { c -> c == null }) null else it.joinToString(", ") { c -> c?.let { "%.2f".format(it) } ?: "–" } }

@Composable
private fun VehicleOverridesCard() {
    val ctx = LocalContext.current
    val settings = remember { Settings(ctx) }
    var carFixes by remember { mutableStateOf(settings.builtInCarFixes) }
    val file = remember { net.prototux.aare.car.VehicleOverrides.file(ctx) }
    var count by remember { mutableIntStateOf(net.prototux.aare.car.VehicleOverrides.ruleCount(ctx)) }
    var problem by remember { mutableStateOf(net.prototux.aare.car.VehicleOverrides.problem(ctx)) }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            ctx.contentResolver.openInputStream(uri)?.use { input -> file.outputStream().use { input.copyTo(it) } }
        }.onFailure { Toast.makeText(ctx, it.message, Toast.LENGTH_SHORT).show() }
        count = net.prototux.aare.car.VehicleOverrides.ruleCount(ctx)
        problem = net.prototux.aare.car.VehicleOverrides.problem(ctx)
    }
    Section(stringResource(R.string.vehicles_section_title)) {
        Text(stringResource(R.string.vehicles_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Toggle(stringResource(R.string.vehicles_builtin_fixes_title), stringResource(R.string.vehicles_builtin_fixes_subtitle), carFixes) {
            carFixes = it; settings.builtInCarFixes = it
        }
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.vehicles_rule_count, count), style = MaterialTheme.typography.bodyMedium)
        problem?.let { p ->
            Text(
                if (p.line != null && p.column != null) stringResource(R.string.vehicles_malformed_at, p.line, p.column, p.reason)
                else stringResource(R.string.vehicles_malformed, p.reason),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error,
            )
        }
        Text(file.absolutePath, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
        Row {
            TextButton(onClick = { import.launch(arrayOf("application/json", "text/plain", "*/*")) }) { Text(stringResource(R.string.vehicles_import)) }
            TextButton(onClick = {
                runCatching { file.parentFile?.mkdirs(); file.writeText(net.prototux.aare.car.VehicleOverrides.template()) }
                    .onFailure { Toast.makeText(ctx, it.message, Toast.LENGTH_SHORT).show() }
                count = net.prototux.aare.car.VehicleOverrides.ruleCount(ctx)
                problem = net.prototux.aare.car.VehicleOverrides.problem(ctx)
                Toast.makeText(ctx, file.absolutePath, Toast.LENGTH_LONG).show()
            }) { Text(stringResource(R.string.vehicles_template)) }
        }
    }
}

/** One vehicles.json quirk, with its choice for one car (see VehicleOverrides.effective). */
@Composable
private fun QuirkRow(title: String, subtitle: String, value: QuirkChoice, onLabel: String, offLabel: String, onSelect: (QuirkChoice) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        val options = listOf(QuirkChoice.AUTOMATIC to stringResource(R.string.quirks_automatic), QuirkChoice.ON to onLabel, QuirkChoice.OFF to offLabel)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            options.forEachIndexed { i, (v, label) ->
                SegmentedButton(selected = v == value, onClick = { onSelect(v) }, shape = SegmentedButtonDefaults.itemShape(i, options.size)) {
                    Text(label, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

/**
 * "Car quirks": every vehicles.json quirk that has a clear on/off meaning, overridable for one car,
 * the head unit connected last (kept with it in KnownHeadUnits, so Forget clears it). Automatic
 * keeps what the built-in car fixes and the user's vehicles.json say for it; On/Off force it.
 */
@Composable
private fun CarQuirksCard(settings: Settings) {
    val ctx = LocalContext.current
    val known = remember { KnownHeadUnits(ctx) }
    val car = remember { settings.lastHeadUnit?.takeIf { known.carName(it) != null } }
    Section(stringResource(R.string.quirks_section_title)) {
        Text(stringResource(R.string.quirks_subtitle), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.quirks_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        if (car == null) {
            Text(stringResource(R.string.quirks_no_car), style = MaterialTheme.typography.bodyMedium)
        } else {
            CarQuirkRows(car, known)
        }
    }
}

@Composable
private fun CarQuirkRows(car: String, known: KnownHeadUnits) {
    var q by remember(car) { mutableStateOf(known.quirks(car)) }
    fun set(next: QuirkSettings) { q = next; known.setQuirks(car, next) }
    val on = stringResource(R.string.quirks_on)
    val off = stringResource(R.string.quirks_off)
    Text(stringResource(R.string.quirks_for_car, known.carName(car).orEmpty().ifBlank { car }), style = MaterialTheme.typography.titleSmall)
    QuirkRow(stringResource(R.string.quirks_pixel_aspect_title), stringResource(R.string.quirks_pixel_aspect_subtitle), q.pixelAspect, on, off) {
        set(q.copy(pixelAspect = it))
    }
    QuirkRow(stringResource(R.string.quirks_video_resolutions_title), stringResource(R.string.quirks_video_resolutions_subtitle), q.videoResolutions, on, off) {
        set(q.copy(videoResolutions = it))
    }
    QuirkRow(stringResource(R.string.quirks_single_channel_capture_title), stringResource(R.string.quirks_single_channel_capture_subtitle), q.singleChannelCapture, on, off) {
        set(q.copy(singleChannelCapture = it))
    }
    QuirkRow(stringResource(R.string.quirks_wifi_media_silence_title), stringResource(R.string.quirks_wifi_media_silence_subtitle), q.wifiMediaStartSilence, on, off) {
        set(q.copy(wifiMediaStartSilence = it))
    }
    QuirkRow(stringResource(R.string.quirks_wifi_guidance_silence_title), stringResource(R.string.quirks_wifi_guidance_silence_subtitle), q.wifiGuidanceStartSilence, on, off) {
        set(q.copy(wifiGuidanceStartSilence = it))
    }
    QuirkRow(stringResource(R.string.quirks_media_on_gain_transient_title), stringResource(R.string.quirks_media_on_gain_transient_subtitle), q.mediaOnGainTransient, on, off) {
        set(q.copy(mediaOnGainTransient = it))
    }
    QuirkRow(stringResource(R.string.quirks_pause_on_guidance_only_title), stringResource(R.string.quirks_pause_on_guidance_only_subtitle), q.pauseOnGuidanceOnly, on, off) {
        set(q.copy(pauseOnGuidanceOnly = it))
    }
    QuirkRow(stringResource(R.string.quirks_ask_again_when_refused_title), stringResource(R.string.quirks_ask_again_when_refused_subtitle), q.askAgainWhenRefused, on, off) {
        set(q.copy(askAgainWhenRefused = it))
    }
    QuirkRow(stringResource(R.string.quirks_wireless_title), stringResource(R.string.quirks_wireless_subtitle), q.wireless,
        stringResource(R.string.quirks_wireless_allow), stringResource(R.string.quirks_wireless_block)) {
        set(q.copy(wireless = it))
    }
    QuirkRow(stringResource(R.string.quirks_changing_wifi_title), stringResource(R.string.quirks_changing_wifi_subtitle), q.changingWifi, on, off) {
        set(q.copy(changingWifi = it))
    }
    QuirkRow(stringResource(R.string.quirks_force_electric_title), stringResource(R.string.quirks_force_electric_subtitle), q.forceElectric, on, off) {
        set(q.copy(forceElectric = it))
    }
    QuirkRow(stringResource(R.string.quirks_exit_to_car_title), stringResource(R.string.quirks_exit_to_car_subtitle), q.exitToCar, on, off) {
        set(q.copy(exitToCar = it))
    }
    QuirkRow(stringResource(R.string.quirks_mic_setup_title), stringResource(R.string.quirks_mic_setup_subtitle), q.micSetup, on, off) {
        set(q.copy(micSetup = it))
    }
    QuirkRow(stringResource(R.string.quirks_video_headers_once_title), stringResource(R.string.quirks_video_headers_once_subtitle), q.videoHeadersOnce, on, off) {
        set(q.copy(videoHeadersOnce = it))
    }
    QuirkRow(stringResource(R.string.quirks_start_video_on_focus_title), stringResource(R.string.quirks_start_video_on_focus_subtitle), q.startVideoOnFocus, on, off) {
        set(q.copy(startVideoOnFocus = it))
    }
    AskProjectionRow(q.askProjectionSeconds) { set(q.copy(askProjectionSeconds = it)) }
}

/** "Ask to be shown at connection": Automatic (null), Off (0), or how many seconds to keep asking. */
@Composable
private fun AskProjectionRow(value: Int?, onSelect: (Int?) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Text(stringResource(R.string.quirks_ask_projection_title), style = MaterialTheme.typography.bodyLarge)
        Text(stringResource(R.string.quirks_ask_projection_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        val options = listOf<Pair<Int?, String>>(null to stringResource(R.string.quirks_automatic), 0 to stringResource(R.string.quirks_off)) +
            QuirkSettings.ASK_PROJECTION_CHOICES.map { it to stringResource(R.string.quirks_seconds, it) }
        // Chips, not segments: five segments squeeze "Automatic" out on a narrow phone; chips wrap.
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { (v, label) ->
                FilterChip(selected = v == value, onClick = { onSelect(v) }, label = { Text(label, maxLines = 1) })
            }
        }
    }
}

@Composable
private fun LogCard() {
    val ctx = LocalContext.current
    val settings = remember { Settings(ctx) }
    val log by DiagLog.lines.collectAsState()
    val title = stringResource(R.string.setup_section_connection_log)
    // Writes every retained line to a file the user picks, to attach to a bug report.
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            ctx.contentResolver.openOutputStream(uri)?.use { it.write(DiagLog.lines.value.joinToString("\n").toByteArray()) }
        }.onFailure { Toast.makeText(ctx, it.message, Toast.LENGTH_SHORT).show() }
    }
    Section(title) {
        // Always shown, so the trace can be turned on before connecting.
        var verbose by remember { mutableStateOf(settings.verboseProtocolLog) }
        Toggle(stringResource(R.string.setup_toggle_verbose_log_title), stringResource(R.string.setup_toggle_verbose_log_subtitle), verbose) {
            verbose = it; settings.verboseProtocolLog = it; SessionAapLog.verbose = it
        }
        if (log.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            log.takeLast(40).forEach {
                Text(it, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row {
                // Copies every retained line, not only the ones shown above.
                TextButton(onClick = {
                    ctx.getSystemService(ClipboardManager::class.java)
                        ?.setPrimaryClip(ClipData.newPlainText(title, log.joinToString("\n")))
                }) { Text(stringResource(android.R.string.copy)) }
                TextButton(onClick = { save.launch("aare-log.txt") }) { Text(stringResource(R.string.setup_log_save)) }
                TextButton(onClick = { DiagLog.clear() }) { Text(stringResource(R.string.common_clear)) }
            }
        }
    }
}

/**
 * Exports the settings SettingsBackup allows to a JSON file the user picks (SAF), and imports one
 * back, with a confirmation before overwriting. What's left out and why is documented on
 * SettingsBackup itself. The file is read and parsed off the main thread, with a size limit;
 * [onImported] then has every card re-read the new values.
 */
@Composable
private fun SettingsBackupCard(settings: Settings, onImported: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingImport by remember { mutableStateOf<Uri?>(null) }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val json = SettingsBackup.export(settings.all).toString(2)
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching { ctx.contentResolver.openOutputStream(uri)!!.use { it.write(json.toByteArray()) } }
                    .onFailure { DiagLog.add("settings export failed: ${it.javaClass.simpleName}") }.isSuccess
            }
            if (!ok) Toast.makeText(ctx, R.string.setup_backup_export_failed, Toast.LENGTH_LONG).show()
        }
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingImport = uri
    }
    Section(stringResource(R.string.setup_section_backup)) {
        Text(stringResource(R.string.setup_backup_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Row {
            TextButton(onClick = { export.launch("aare-settings.json") }) { Text(stringResource(R.string.setup_backup_export)) }
            TextButton(onClick = { import.launch(arrayOf("application/json", "text/plain", "*/*")) }) { Text(stringResource(R.string.setup_backup_import)) }
        }
    }
    pendingImport?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text(stringResource(R.string.setup_backup_import_confirm_title)) },
            text = { Text(stringResource(R.string.setup_backup_import_confirm_text)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingImport = null
                    scope.launch {
                        val imported = withContext(Dispatchers.IO) {
                            // On failure, log only the kind: a JSON error's message quotes the whole file.
                            runCatching {
                                val bytes = ctx.contentResolver.openInputStream(uri)!!.use { SettingsBackup.readLimited(it) }
                                SettingsBackup.import(org.json.JSONObject(bytes.toString(Charsets.UTF_8)))
                            }.onFailure { DiagLog.add("settings import failed: ${it.javaClass.simpleName}") }.getOrNull()
                        }
                        if (imported == null) {
                            Toast.makeText(ctx, R.string.setup_backup_import_failed, Toast.LENGTH_LONG).show()
                            return@launch
                        }
                        settings.restore(imported.values)
                        if (imported.skipped.isNotEmpty()) DiagLog.add("settings import skipped ${imported.skipped.size}: ${imported.skipped.joinToString(limit = 10)}")
                        if (imported.blocked.isNotEmpty()) DiagLog.add("settings import left blocked keys unchanged: ${imported.blocked.joinToString()}")
                        val done = (if (imported.skipped.isEmpty()) ctx.getString(R.string.setup_backup_import_done)
                        else ctx.getString(R.string.setup_backup_import_done_skipped, imported.skipped.size)) +
                            (if (imported.blocked.isEmpty()) ""
                            else "\n" + ctx.getString(R.string.setup_backup_import_blocked, imported.blocked.joinToString()))
                        Toast.makeText(ctx, done, Toast.LENGTH_LONG).show()
                        onImported()
                    }
                }) { Text(stringResource(R.string.setup_backup_import_confirm_action)) }
            },
            dismissButton = { TextButton(onClick = { pendingImport = null }) { Text(stringResource(R.string.common_cancel)) } },
        )
    }
}

private const val CAR_BUTTON_DEFAULT = "default"

/**
 * The Bluetooth LE knob (knob.BleKnob), for head units without one: find it, pick it (which
 * pairs with it, as AARE only connects to a paired knob), forget it. AARE connects to the one
 * picked while it projects.
 */
@Composable
private fun BleKnobCard(settings: Settings) {
    val ctx = LocalContext.current
    var address by remember { mutableStateOf(settings.bleKnobAddress) }
    var name by remember { mutableStateOf(settings.bleKnobName) }
    val connected by net.prototux.aare.knob.BleKnob.connected.collectAsState()
    var bonded by remember(address) { mutableStateOf(address?.let { net.prototux.aare.knob.BleKnob.bonded(ctx, it) } ?: false) }
    var pairing by remember { mutableStateOf<net.prototux.aare.knob.BleKnobPairing?>(null) }
    var pairFailed by remember { mutableStateOf(false) }
    var scanner by remember { mutableStateOf<net.prototux.aare.knob.BleKnobScanner?>(null) }
    var scanning by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val found = remember { androidx.compose.runtime.mutableStateListOf<Pair<String, String?>>() }
    fun scan() {
        found.clear(); failed = false; scanning = true
        scanner = net.prototux.aare.knob.BleKnobScanner(ctx,
            onFound = { a, n -> found += a to n },
            onDone = { started -> scanning = false; if (!started) failed = true },
        ).also { it.start() }
    }
    // Saved once it's paired: AARE takes no events from an unpaired knob.
    fun pair(a: String, n: String?) {
        pairFailed = false
        pairing = net.prototux.aare.knob.BleKnobPairing(ctx, a) { ok ->
            pairing = null
            if (ok) {
                settings.bleKnobAddress = a; settings.bleKnobName = n; address = a; name = n; bonded = true
            } else {
                pairFailed = true
            }
        }.also { it.start() }
    }
    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.all { it }) scan() else failed = true
    }
    DisposableEffect(Unit) { onDispose { scanner?.stop(); pairing?.cancel() } }
    // Paired some other way meanwhile (the knob asked, Android's own dialog): told by its connection.
    LaunchedEffect(connected, address) {
        address?.let { bonded = net.prototux.aare.knob.BleKnob.bonded(ctx, it) }
        if (bonded) pairFailed = false
    }
    Section(stringResource(R.string.ble_knob_title)) {
        Text(stringResource(R.string.ble_knob_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        address?.let { a ->
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.ble_knob_picked, name ?: a, a), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(when {
                    !bonded -> R.string.ble_knob_not_bonded
                    connected -> R.string.ble_knob_connected
                    else -> R.string.ble_knob_not_connected
                }), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(R.string.ble_knob_buttons_hint), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            Row {
                // Paired again by its address: while AARE is connected to it, it doesn't advertise,
                // so Find knob wouldn't list it.
                if (!bonded) {
                    TextButton(enabled = pairing == null, onClick = { pair(a, name) }) { Text(stringResource(R.string.ble_knob_pair)) }
                }
                TextButton(onClick = {
                    settings.bleKnobAddress = null; settings.bleKnobName = null; address = null; name = null
                }) { Text(stringResource(R.string.ble_knob_forget)) }
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(enabled = !scanning && pairing == null, onClick = {
            pairFailed = false
            if (net.prototux.aare.knob.BleKnobScanner.permitted(ctx)) scan()
            else permissions.launch(net.prototux.aare.knob.BleKnobScanner.permissions())
        }) {
            Text(stringResource(when {
                pairing != null -> R.string.ble_knob_pairing
                scanning -> R.string.ble_knob_scanning
                else -> R.string.ble_knob_scan
            }))
        }
        found.forEach { (a, n) ->
            Row(Modifier.fillMaxWidth().clickable {
                scanner?.stop()
                found.clear()
                pair(a, n)
            }.padding(vertical = 10.dp)) {
                Text("${n ?: a}  ·  $a", style = MaterialTheme.typography.bodyLarge)
            }
        }
        if (pairFailed) {
            Text(stringResource(R.string.ble_knob_pair_failed), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        if (failed) {
            Text(stringResource(R.string.ble_knob_scan_failed), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        } else if (!scanning && scanner != null && found.isEmpty() && address == null && pairing == null && !pairFailed) {
            Text(stringResource(R.string.ble_knob_none_found), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Lets the user remap a key the car has sent (CarSession.onKey) to one of AARE's own actions. */
@Composable
private fun CarButtonsCard(settings: Settings) {
    val seen = remember { settings.carKeysSeen }
    var map by remember { mutableStateOf(settings.carKeyMap) }
    val options = listOf(CAR_BUTTON_DEFAULT to stringResource(R.string.setup_car_button_default)) +
        CarKeyAction.entries.map { it.id to stringResource(it.labelRes) }
    Section(stringResource(R.string.setup_section_car_buttons)) {
        Text(stringResource(R.string.setup_car_buttons_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (seen.isEmpty()) {
            Text(stringResource(R.string.setup_car_buttons_empty), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
        }
        val ctx = LocalContext.current
        // A readable name for each key ("Back", "Button 1"), the stored one ("KEYCODE_…") for the rest.
        val labelled = seen.map { (code, name) ->
            val res = carKeyLabelRes(code)
            code to when {
                res == null -> name.removePrefix("KEYCODE_")
                code in KeyEvent.KEYCODE_BUTTON_1..KeyEvent.KEYCODE_BUTTON_16 -> ctx.getString(res, code - KeyEvent.KEYCODE_BUTTON_1 + 1)
                else -> ctx.getString(res)
            }
        }
        // Eleven actions don't fit a row of Choices: a drop-down each.
        labelled.sortedBy { (_, label) -> label }.forEach { (code, label) ->
            Spacer(Modifier.height(12.dp))
            Select(label, options, map[code] ?: CAR_BUTTON_DEFAULT) { choice ->
                map = if (choice == CAR_BUTTON_DEFAULT) map - code else map + (code to choice)
                settings.carKeyMap = map
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
private fun DeveloperLogCard() {
    val ctx = LocalContext.current
    val settings = remember { Settings(ctx) }
    val scope = rememberCoroutineScope()
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    ctx.contentResolver.openOutputStream(uri)?.use { DevLog.export(ctx, it) } ?: false
                }
            }
            saved.onSuccess { if (!it) Toast.makeText(ctx, R.string.setup_dev_log_empty, Toast.LENGTH_SHORT).show() }
                .onFailure { Toast.makeText(ctx, it.message, Toast.LENGTH_SHORT).show() }
        }
    }
    Section(stringResource(R.string.setup_section_developer_log)) {
        var enabled by remember { mutableStateOf(settings.developerMode) }
        val path = remember { DevLog.folderPath(ctx) }
        Toggle(stringResource(R.string.setup_toggle_dev_log_title), stringResource(R.string.setup_toggle_dev_log_subtitle, path), enabled) {
            enabled = it; settings.developerMode = it
            if (it) DevLog.start(ctx) else DevLog.stop(ctx)
        }
        var privacy by remember { mutableStateOf(settings.developerLogPrivacy) }
        Toggle(stringResource(R.string.setup_toggle_dev_log_privacy_title), stringResource(R.string.setup_toggle_dev_log_privacy_subtitle), privacy) {
            privacy = it; settings.developerLogPrivacy = it
            if (settings.developerMode) DevLog.restart(ctx)
        }
        TextButton(onClick = { save.launch("aare-developer-log.txt") }) { Text(stringResource(R.string.setup_dev_log_save)) }
    }
}

@Composable
private fun LicenceLine() {
    Column(Modifier.fillMaxWidth().padding(8.dp)) {
        HorizontalDivider()
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.setup_about_text, net.prototux.aare.BuildConfig.VERSION_NAME),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** The About page: what AARE is, links to the project, and everyone who helped build it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AboutScreen() {
    val ctx = LocalContext.current
    Section(stringResource(R.string.about_section_what_title)) {
        Text(stringResource(R.string.about_text), style = MaterialTheme.typography.bodyMedium)
    }
    Spacer(Modifier.height(16.dp))
    Section(stringResource(R.string.about_section_links_title)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill(stringResource(R.string.about_link_repository), Icons.Rounded.Code) {
                ctx.startSafely(Intent(Intent.ACTION_VIEW, Uri.parse(AboutLinks.REPOSITORY)))
            }
            Pill(stringResource(R.string.about_link_issues), Icons.Rounded.BugReport) {
                ctx.startSafely(Intent(Intent.ACTION_VIEW, Uri.parse(AboutLinks.ISSUES)))
            }
            Pill(stringResource(R.string.about_link_discussions), Icons.Rounded.Forum) {
                ctx.startSafely(Intent(Intent.ACTION_VIEW, Uri.parse(AboutLinks.DISCUSSIONS)))
            }
        }
    }
    Spacer(Modifier.height(16.dp))
    Section(stringResource(R.string.about_section_thanks_title)) {
        AboutThanks.GROUPS.forEachIndexed { i, group ->
            if (i > 0) Spacer(Modifier.height(12.dp))
            Text(stringResource(group.titleRes), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            ThanksHandles(group.handles)
        }
    }
    Spacer(Modifier.height(16.dp))
    Section(stringResource(R.string.about_section_oss_title)) {
        AboutOss.GROUPS.forEachIndexed { i, group ->
            if (i > 0) Spacer(Modifier.height(12.dp))
            Text(stringResource(group.titleRes), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            group.components.forEach { OssComponentRow(it) }
        }
    }
    Spacer(Modifier.height(16.dp))
    LicenceLine()
}

/** One open-source component's name and licence; tapping it opens its project or licence page. */
@Composable
private fun OssComponentRow(component: OssComponent) {
    val ctx = LocalContext.current
    Row(
        Modifier.fillMaxWidth().clickable { ctx.startSafely(Intent(Intent.ACTION_VIEW, Uri.parse(component.url))) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(component.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(
            component.licence,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

/** The handles of one Thanks group, wrapped onto as many lines as needed; each opens its GitHub profile. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThanksHandles(handles: List<String>) {
    val ctx = LocalContext.current
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        handles.forEach { handle ->
            Text(
                "@$handle",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable { ctx.startSafely(Intent(Intent.ACTION_VIEW, Uri.parse(AboutLinks.profile(handle)))) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}
