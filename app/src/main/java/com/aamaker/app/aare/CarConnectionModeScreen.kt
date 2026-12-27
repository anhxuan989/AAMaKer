package com.aamaker.app.aare

import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BubbleChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SettingsBluetooth
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.VerticalSplit
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aamaker.app.i18n.AareIntegrationStrings
import com.aamaker.app.stage.CarStageBridge
import com.aamaker.app.ui.DiagDivider
import com.aamaker.app.ui.SectionGroup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.prototux.aare.cert.CertificateUpdates
import net.prototux.aare.host.AppListCache
import net.prototux.aare.service.ProjectionService
import net.prototux.aare.transport.wireless.CarCompanion
import net.prototux.aare.transport.wireless.HandshakeChoice
import net.prototux.aare.ui.AareSettingsPage
import net.prototux.aare.ui.EmbeddedAareSettingsPageContent

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CarConnectionModeScreen(
    strings: AareIntegrationStrings,
    onAppendLog: (String) -> Unit = {},
    onSubNavigationStateChanged: (subTitle: String?, backHandler: (() -> Unit)?) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by CarConnectionModeManager.state.collectAsState()
    val projectionState by ProjectionService.state.collectAsState()
    val stageState by CarStageBridge.state.collectAsState()
    var bannerText by remember { mutableStateOf<String?>(null) }
    var bannerIsError by remember { mutableStateOf(false) }
    var showAdvancedSettings by rememberSaveable { mutableStateOf(false) }
    var showCertSubPage by rememberSaveable { mutableStateOf(false) }
    var activeAarePageName by rememberSaveable { mutableStateOf<String?>(null) }
    val activeAarePage = remember(activeAarePageName) {
        activeAarePageName?.let { name -> AareSettingsPage.entries.firstOrNull { it.name == name } }
    }

    SideEffect {
        when {
            showCertSubPage -> {
                onSubNavigationStateChanged("${strings.advancedSettingsTitle} • ${strings.certCategoryTitle}") {
                    showCertSubPage = false
                    CarConnectionModeManager.refreshState(context)
                }
            }
            activeAarePage != null -> {
                val pageTitle = if (activeAarePage == AareSettingsPage.ADVANCED) {
                    strings.categoryAdvancedTitle
                } else {
                    runCatching { context.getString(activeAarePage.titleRes) }.getOrNull()
                }
                val title = if (pageTitle != null) "${strings.advancedSettingsTitle} • $pageTitle" else strings.advancedSettingsTitle
                onSubNavigationStateChanged(title) {
                    activeAarePageName = null
                    CarConnectionModeManager.refreshState(context)
                }
            }
            showAdvancedSettings -> {
                onSubNavigationStateChanged(strings.advancedSettingsTitle) {
                    showAdvancedSettings = false
                }
            }
            else -> {
                onSubNavigationStateChanged(null, null)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { onSubNavigationStateChanged(null, null) }
    }

    LaunchedEffect(Unit) {
        CarConnectionModeManager.init(context)
        AppListCache.warmUp(context)
        ProjectionService.startIdleIfEnabled(context)
        ProjectionService.probeUsb(context)
        ProjectionService.probeWireless(context)
        CertificateUpdates.refresh(context)
        while (true) {
            delay(2_000L)
            CarConnectionModeManager.refreshState(context)
        }
    }

    val lifecycle = androidx.compose.ui.platform.LocalLifecycleOwner.current
    DisposableEffect(lifecycle) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                CarConnectionModeManager.refreshState(context)
            }
        }
        lifecycle.lifecycle.addObserver(observer)
        onDispose { lifecycle.lifecycle.removeObserver(observer) }
    }

    // Sub-level 2A: Head Unit mTLS Certificate Sub-Page
    if (showCertSubPage) {
        BackHandler {
            showCertSubPage = false
            CarConnectionModeManager.refreshState(context)
        }

        var pendingP12Uri by rememberSaveable { mutableStateOf<Uri?>(null) }
        var pendingPemCertUri by rememberSaveable { mutableStateOf<Uri?>(null) }

        val certKeyFilePicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { keyUri ->
            val certUri = pendingPemCertUri
            pendingPemCertUri = null
            if (certUri != null && keyUri != null) {
                scope.launch {
                    val res = CarConnectionModeManager.importSeparatePemCertificateAndKey(context, certUri, keyUri)
                    res.fold(
                        onSuccess = { item ->
                            bannerIsError = false
                            bannerText = String.format(strings.msgImportSuccess, item.name)
                            onAppendLog("[CAR OS] Imported PEM certificate + key: ${item.name}")
                        },
                        onFailure = { err ->
                            bannerIsError = true
                            bannerText = String.format(strings.msgOperationFailedFormat, err.message ?: err.toString())
                            onAppendLog("[CAR OS] Certificate key import failed: ${err.message}")
                        }
                    )
                }
            }
        }

        val certFilePicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                if (CarConnectionModeManager.isPkcs12Uri(context, uri)) {
                    pendingP12Uri = uri
                } else {
                    scope.launch {
                        val res = CarConnectionModeManager.extractCertFromExternalUri(context, uri)
                        res.fold(
                            onSuccess = { item ->
                                bannerIsError = false
                                bannerText = String.format(strings.msgImportSuccess, item.name)
                                onAppendLog("[CAR OS] Imported certificate: ${item.name}")
                            },
                            onFailure = { err ->
                                if (err is CarConnectionModeManager.SeparateKeyRequiredException) {
                                    pendingPemCertUri = uri
                                    certKeyFilePicker.launch(arrayOf("*/*"))
                                } else {
                                    bannerIsError = true
                                    bannerText = String.format(strings.msgOperationFailedFormat, err.message ?: err.toString())
                                    onAppendLog("[CAR OS] Certificate import failed: ${err.message}")
                                }
                            }
                        )
                    }
                }
            }
        }

        pendingP12Uri?.let { p12Uri ->
            var p12Password by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { pendingP12Uri = null },
                title = { Text(strings.certP12DialogTitle) },
                text = {
                    OutlinedTextField(
                        value = p12Password,
                        onValueChange = { p12Password = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val targetUri = p12Uri
                            val pw = p12Password
                            pendingP12Uri = null
                            scope.launch {
                                val res = CarConnectionModeManager.importPkcs12Certificate(context, targetUri, pw)
                                res.fold(
                                    onSuccess = { item ->
                                        bannerIsError = false
                                        bannerText = String.format(strings.msgImportSuccess, item.name)
                                        onAppendLog("[CAR OS] Imported PKCS#12 certificate: ${item.name}")
                                    },
                                    onFailure = { err ->
                                        bannerIsError = true
                                        bannerText = String.format(strings.msgOperationFailedFormat, err.message ?: err.toString())
                                        onAppendLog("[CAR OS] PKCS#12 import failed: ${err.message}")
                                    }
                                )
                            }
                        }
                    ) {
                        Text(strings.btnConfirmImport)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingP12Uri = null }) {
                        Text(strings.btnCancel)
                    }
                }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            bannerText?.let { msg ->
                FeedbackBanner(msg = msg, isError = bannerIsError)
            }

            SectionGroup(title = strings.certCategoryTitle) {
                SettingStatusHeaderRow(
                    icon = if (state.hasGoogleCert) Icons.Default.CheckCircle else Icons.Default.Warning,
                    iconTint = if (state.hasGoogleCert) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    title = if (state.hasGoogleCert) strings.certGoogleReady else strings.certSelfSignedOnly,
                    description = strings.certSectionHint
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    if (state.gearheadInstalled) {
                        FilledTonalButton(
                            enabled = !state.isBusy,
                            onClick = {
                                scope.launch {
                                    val res = CarConnectionModeManager.extractCertFromInstalledGearhead(context)
                                    res.fold(
                                        onSuccess = { item ->
                                            bannerIsError = false
                                            bannerText = String.format(strings.msgExtractSuccess, item.name)
                                            onAppendLog("[CAR OS] Extracted mTLS certificate: ${item.name}")
                                        },
                                        onFailure = { err ->
                                            bannerIsError = true
                                            bannerText = String.format(strings.msgOperationFailedFormat, err.message ?: err.toString())
                                            onAppendLog("[CAR OS] Extraction failed: ${err.message}")
                                        }
                                    )
                                }
                            }
                        ) {
                            Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.btnExtractFromGearhead)
                        }
                    }

                    FilledTonalButton(
                        enabled = !state.isBusy,
                        onClick = {
                            scope.launch {
                                val res = CarConnectionModeManager.downloadLatestOnlineCertificate(context)
                                res.fold(
                                    onSuccess = { item ->
                                        bannerIsError = false
                                        bannerText = String.format(strings.msgDownloadSuccess, item.name)
                                        onAppendLog("[CAR OS] Downloaded mTLS certificate: ${item.name}")
                                    },
                                    onFailure = { err ->
                                        bannerIsError = true
                                        bannerText = String.format(strings.msgOperationFailedFormat, err.message ?: err.toString())
                                        onAppendLog("[CAR OS] Certificate download failed: ${err.message}")
                                    }
                                )
                            }
                        }
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.btnDownloadOnlineCert)
                    }

                    OutlinedButton(
                        enabled = !state.isBusy,
                        onClick = { certFilePicker.launch(arrayOf("*/*")) }
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.btnImportCertOrApk)
                    }
                }

                DiagDivider()

                SettingSwitchRow(
                    icon = Icons.Default.Refresh,
                    title = strings.certAutoUpdateTitle,
                    description = strings.certAutoUpdateDesc,
                    checked = state.certAutoUpdate,
                    onCheckedChange = { CarConnectionModeManager.setCertAutoUpdate(context, it) }
                )

                DiagDivider()

                if (state.certs.isEmpty()) {
                    Text(
                        text = strings.noCertificatesInstalled,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                } else {
                    state.certs.forEachIndexed { idx, cert ->
                        CertificateItemRow(
                            cert = cert,
                            strings = strings,
                            onRemove = { CarConnectionModeManager.removeCertificate(context, cert.name) }
                        )
                        if (idx < state.certs.lastIndex) {
                            DiagDivider()
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
        return
    }

    // Sub-level 2B: Individual AARE Settings Page Content (embedded seamlessly without duplicate top app bar)
    if (activeAarePage != null) {
        EmbeddedAareSettingsPageContent(
            page = activeAarePage,
            onBack = {
                activeAarePageName = null
                CarConnectionModeManager.refreshState(context)
            },
            onSettingsChanged = {
                CarConnectionModeManager.refreshState(context)
            },
            showTopBar = false
        )
        return
    }

    val isAareMode = state.selectedMode.isAareReplacement
    val isCarConnected = if (isAareMode) {
        projectionState.connected
    } else {
        state.isStandardAaCarModeActive || stageState.isCarSurfaceAttached || projectionState.connected
    }
    val isCarConnecting = isAareMode && !projectionState.connected && projectionState.running &&
        projectionState.status != "Not connected"

    val wirelessPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        CarConnectionModeManager.refreshBluetoothSdpAndCars(context)
        if (state.wirelessEnabledInAare && state.selectedMode.isAareReplacement) {
            ProjectionService.probeWireless(context)
        }
    }

    val companionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { _ ->
        CarConnectionModeManager.refreshState(context)
    }

    val onRequestWirelessPermissions: () -> Unit = {
        scope.launch {
            val privilegedGranted = CarConnectionModeManager.grantAllAarePermissionsPrivileged(context, onAppendLog)
            CarConnectionModeManager.refreshState(context)
            if (privilegedGranted == null || CarConnectionModeManager.state.value.missingWirelessPermissions.isNotEmpty()) {
                wirelessPermissionsLauncher.launch(
                    CarConnectionModeManager.requiredWirelessRuntimePermissions().toTypedArray()
                )
            } else if (state.wirelessEnabledInAare && state.selectedMode.isAareReplacement) {
                ProjectionService.probeWireless(context)
            }
        }
    }

    // Sub-level 1: Harmonized Advanced Settings Page (Single Unified Menu Group)
    if (showAdvancedSettings) {
        BackHandler { showAdvancedSettings = false }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            bannerText?.let { msg ->
                FeedbackBanner(msg = msg, isError = bannerIsError)
            }

            SectionGroup {
                val pages = AareSettingsPage.entries.filter { it != AareSettingsPage.ABOUT && it.parent == null }
                pages.forEach { page ->
                    CategoryNavigationRow(
                        page = page,
                        strings = strings,
                        onClick = { activeAarePageName = page.name }
                    )
                    DiagDivider()
                }

                CustomCategoryNavigationRow(
                    icon = Icons.Default.Key,
                    title = strings.certCategoryTitle,
                    subtitle = if (state.hasGoogleCert) {
                        strings.certCategorySubtitleReady
                    } else {
                        strings.certCategorySubtitleMissing
                    },
                    onClick = { showCertSubPage = true }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
        return
    }

    // =========================================================================
    // Main Car Connection Screen (Synchronized with AAMaKer Design Language)
    // =========================================================================
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header (matching Car Stage tab style)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = strings.screenTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = strings.screenSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 1. Connected Status Banner
        LiveCarConnectionBanner(
            connected = isCarConnected,
            connecting = isCarConnecting,
            isAareMode = isAareMode,
            projectionState = projectionState,
            attachedUsbCarName = state.attachedUsbCarName,
            strings = strings,
            onDisconnect = { ProjectionService.stop(context) },
            onTrust = { peerKey, sha -> ProjectionService.trust(context, peerKey, sha) },
            onOpenVpnSettings = { CarConnectionModeManager.openSystemVpnSettings(context) }
        )

        bannerText?.let { msg ->
            FeedbackBanner(msg = msg, isError = bannerIsError)
        }

        // 2. Connect Mode Selector inside SectionGroup
        SectionGroup(title = strings.connectModeSimpleTitle) {
            ModeOptionRow(
                selected = state.selectedMode == CarConnectionMode.GOOGLE_ANDROID_AUTO,
                title = strings.modeGoogleAaTitle,
                description = strings.modeGoogleAaDesc,
                enabled = !state.isBusy,
                onClick = {
                    scope.launch {
                        CarConnectionModeManager.switchConnectionMode(
                            context,
                            CarConnectionMode.GOOGLE_ANDROID_AUTO,
                            onAppendLog
                        )
                        bannerIsError = false
                        bannerText = strings.msgModeSwitched
                    }
                }
            )
            DiagDivider()
            ModeOptionRow(
                selected = state.selectedMode == CarConnectionMode.AARE_CAR_OS,
                title = strings.modeAareOsTitle,
                description = strings.modeAareOsDesc,
                enabled = !state.isBusy,
                onClick = {
                    scope.launch {
                        CarConnectionModeManager.switchConnectionMode(
                            context,
                            CarConnectionMode.AARE_CAR_OS,
                            onAppendLog
                        )
                        bannerIsError = false
                        bannerText = strings.msgModeSwitched
                    }
                }
            )
            DiagDivider()
            ModeOptionRow(
                selected = state.selectedMode == CarConnectionMode.AARE_DIRECT_STAGE,
                title = strings.modeAareDirectStageTitle,
                description = strings.modeAareDirectStageDesc,
                enabled = !state.isBusy,
                onClick = {
                    scope.launch {
                        CarConnectionModeManager.switchConnectionMode(
                            context,
                            CarConnectionMode.AARE_DIRECT_STAGE,
                            onAppendLog
                        )
                        bannerIsError = false
                        bannerText = strings.msgModeSwitched
                    }
                }
            )
        }

        // 2.2 System Integration & Tools (directly below Connect Mode)
        SectionGroup(title = strings.systemIntegrationSectionTitle) {
            // Preview Car Screen
            SettingActionRow(
                icon = Icons.Default.Visibility,
                title = strings.btnPreviewCarScreen,
                description = strings.previewCarScreenDesc,
                actionLabel = strings.btnPreviewShort,
                onAction = { CarConnectionModeManager.openAarePreview(context) }
            )
            DiagDivider()

            // Split-Screen Pair Shortcuts (1-tap access to create & manage split pairs including Google Maps + YouTube)
            SettingActionRow(
                icon = Icons.Default.VerticalSplit,
                title = strings.splitShortcutsRowTitle,
                description = strings.splitShortcutsRowDesc,
                actionLabel = strings.btnManageShort,
                onAction = { activeAarePageName = AareSettingsPage.APPS.name }
            )
            DiagDivider()

            // Floating Bubble Mode on Car OS Home
            SettingSwitchRow(
                icon = Icons.Default.BubbleChart,
                title = strings.floatingBubbleToggleTitle,
                description = strings.floatingBubbleToggleDesc,
                checked = state.floatingBubbleEnabledInAare,
                onCheckedChange = { CarConnectionModeManager.setFloatingBubbleInAare(context, it) }
            )
            DiagDivider()

            // Auto-freeze Gearhead on mode switch
            SettingSwitchRow(
                icon = Icons.Default.PauseCircle,
                title = strings.autoFreezeTitle,
                description = strings.autoFreezeDesc,
                checked = state.autoFreezeGearhead,
                onCheckedChange = { CarConnectionModeManager.setAutoFreezeGearhead(context, it) }
            )
            DiagDivider()

            // Stop all audio apps on car disconnect (default ON)
            SettingSwitchRow(
                icon = Icons.Default.MusicOff,
                title = strings.stopAudioOnDisconnectTitle,
                description = strings.stopAudioOnDisconnectDesc,
                checked = state.stopAudioOnDisconnectInAare,
                onCheckedChange = { CarConnectionModeManager.setStopAudioOnDisconnectInAare(context, it) }
            )
            DiagDivider()

            // Google AA Package Control
            if (state.gearheadInstalled) {
                SettingActionRow(
                    icon = Icons.Default.DirectionsCar,
                    title = strings.statusGearheadLabel,
                    description = if (state.gearheadEnabled) strings.statusGearheadEnabled else strings.statusGearheadDisabled,
                    actionLabel = if (state.gearheadEnabled) strings.btnFreezeShort else strings.btnEnableShort,
                    onAction = {
                        scope.launch {
                            CarConnectionModeManager.setGearheadPackageEnabled(
                                context,
                                enabled = !state.gearheadEnabled,
                                onLog = onAppendLog
                            )
                        }
                    },
                    secondaryAction = {
                        IconButton(
                            onClick = { CarConnectionModeManager.openGearheadSystemAppInfo(context) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = strings.btnOpenGearheadInfo,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                )
                DiagDivider()
            }

            // USB Receiver status
            SettingStatusRow(
                icon = Icons.Default.Usb,
                title = strings.statusUsbInterceptLabel,
                description = if (state.usbInterceptEnabled) strings.statusUsbActiveDetail else strings.statusUsbInactiveDetail,
                value = if (state.usbInterceptEnabled) strings.statusUsbActiveShort else strings.statusUsbInactiveShort,
                isPositive = state.usbInterceptEnabled == state.selectedMode.isAareReplacement
            )
        }

        // 2.5 Wireless AARE Hub (visible directly when an AARE mode is selected)
        if (isAareMode) {
            WirelessAareHubSection(
                state = state,
                strings = strings,
                onToggleWireless = { enabled ->
                    CarConnectionModeManager.setWirelessEnabledInAare(context, enabled)
                    if (enabled && state.missingWirelessPermissions.isNotEmpty()) {
                        onRequestWirelessPermissions()
                    }
                },
                onRequestPermissions = onRequestWirelessPermissions,
                onSelectCompatibility = { compat ->
                    CarConnectionModeManager.setWirelessCompatibility(context, compat)
                },
                onToggleAutoApproveWifi = { enabled ->
                    CarConnectionModeManager.setAutoApproveCarWifi(context, enabled)
                },
                onScanBluetooth = {
                    CarConnectionModeManager.refreshBluetoothSdpAndCars(context)
                    ProjectionService.probeWireless(context)
                },
                onOpenBluetoothSettings = {
                    CarConnectionModeManager.openSystemBluetoothSettings(context)
                },
                onOpenVpnSettings = {
                    CarConnectionModeManager.openSystemVpnSettings(context)
                },
                onConnectCar = { car ->
                    CarConnectionModeManager.connectWirelessCarNow(context, car.address, onAppendLog)
                },
                onAssociateCompanion = { car ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        CarCompanion.associate(
                            context = context,
                            address = car.address,
                            onPending = { sender ->
                                companionLauncher.launch(IntentSenderRequest.Builder(sender).build())
                            },
                            onDone = { ok, err ->
                                CarConnectionModeManager.refreshState(context)
                                if (!ok && !err.isNullOrBlank()) {
                                    bannerIsError = true
                                    bannerText = String.format(strings.msgOperationFailedFormat, err)
                                }
                            }
                        )
                    }
                },
                onRemoveCompanion = { car ->
                    val comp = CarCompanion.cars(context).firstOrNull { it.address.equals(car.address, ignoreCase = true) }
                    if (comp != null) {
                        CarCompanion.remove(context, comp)
                        CarConnectionModeManager.refreshState(context)
                    }
                }
            )
        }

        // 3. Advanced Settings Entry inside SectionGroup
        SectionGroup {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showAdvancedSettings = true }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.advancedSettingsTitle,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = strings.advancedSettingsSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun FeedbackBanner(msg: String, isError: Boolean) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isError) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.primaryContainer
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = msg,
            style = MaterialTheme.typography.bodySmall,
            color = if (isError) {
                MaterialTheme.colorScheme.onErrorContainer
            } else {
                MaterialTheme.colorScheme.onPrimaryContainer
            },
            modifier = Modifier.padding(12.dp)
        )
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 13.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun SettingActionRow(
    icon: ImageVector,
    title: String,
    description: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    secondaryAction: (@Composable () -> Unit)? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = onAction != null && actionLabel == null) { onAction?.invoke() }
            .padding(horizontal = 16.dp, vertical = 13.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                FilledTonalButton(
                    onClick = onAction,
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (secondaryAction != null) {
                    secondaryAction()
                }
            }
        } else if (secondaryAction != null) {
            Spacer(modifier = Modifier.width(4.dp))
            secondaryAction()
        }
    }
}

@Composable
private fun SettingStatusRow(
    icon: ImageVector,
    title: String,
    description: String? = null,
    value: String,
    isPositive: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!description.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (isPositive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                softWrap = false,
                color = if (isPositive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun SettingStatusHeaderRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    description: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconTint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = iconTint
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CertificateItemRow(
    cert: CertSummaryItem,
    strings: AareIntegrationStrings,
    onRemove: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Key,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = cert.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val expiryText = "${strings.certExpiryPrefix}${cert.validUntilText}" +
                if (cert.isExpired) " (${strings.certExpiredTag})" else ""
            Text(
                text = expiryText,
                style = MaterialTheme.typography.bodySmall,
                color = if (cert.isExpired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (cert.removable) {
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = strings.btnRemoveCert,
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun CategoryNavigationRow(
    page: AareSettingsPage,
    strings: AareIntegrationStrings,
    onClick: () -> Unit
) {
    val titleText = when (page) {
        AareSettingsPage.ADVANCED -> strings.categoryAdvancedTitle
        else -> stringResource(page.titleRes)
    }
    val subtitleText = when (page) {
        AareSettingsPage.CONNECTION -> strings.categoryConnectionDeduplicatedSubtitle
        AareSettingsPage.ADVANCED -> strings.categoryAdvancedDeduplicatedSubtitle
        else -> stringResource(page.subtitleRes)
    }
    CustomCategoryNavigationRow(
        icon = page.icon,
        title = titleText,
        subtitle = subtitleText,
        onClick = onClick
    )
}

@Composable
private fun CustomCategoryNavigationRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ModeOptionRow(
    selected: Boolean,
    title: String,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            enabled = enabled
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LiveCarConnectionBanner(
    connected: Boolean,
    connecting: Boolean,
    isAareMode: Boolean,
    projectionState: ProjectionService.State,
    attachedUsbCarName: String,
    strings: AareIntegrationStrings,
    onDisconnect: () -> Unit,
    onTrust: (String, String) -> Unit,
    onOpenVpnSettings: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val containerColor = when {
        connected -> scheme.primaryContainer
        connecting -> scheme.secondaryContainer
        else -> scheme.surfaceContainerLow
    }
    val contentColor = when {
        connected -> scheme.onPrimaryContainer
        connecting -> scheme.onSecondaryContainer
        else -> scheme.onSurface
    }
    val indicatorColor = when {
        connected -> scheme.primary
        connecting -> scheme.tertiary
        else -> scheme.outline
    }

    val headline = when {
        connected -> {
            val carName = projectionState.headUnit.ifBlank { attachedUsbCarName }
            if (carName.isNotBlank()) "${strings.liveBannerConnectedTitle} • $carName" else strings.liveBannerConnectedTitle
        }
        connecting -> strings.liveBannerConnectingTitle
        else -> strings.liveBannerDisconnectedTitle
    }

    val subtitle = when {
        connected && projectionState.connected -> {
            listOf(projectionState.transport, projectionState.video, projectionState.certificate)
                .filter { it.isNotBlank() }
                .joinToString(" • ")
                .ifBlank { projectionState.status }
        }
        connected -> strings.liveBannerConnectedGoogleAaSubtitle
        connecting -> projectionState.status
        isAareMode -> strings.liveBannerDisconnectedHintAare
        else -> strings.liveBannerDisconnectedHintGoogleAa
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        border = BorderStroke(
            width = if (connected) 1.5.dp else 1.dp,
            color = if (connected) scheme.primary else scheme.outlineVariant.copy(alpha = 0.45f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(indicatorColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (connecting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp,
                            color = indicatorColor
                        )
                    } else {
                        Icon(
                            imageVector = if (connected) Icons.Default.CheckCircle else Icons.Default.DirectionsCar,
                            contentDescription = null,
                            tint = indicatorColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(indicatorColor)
                        )
                        Text(
                            text = headline,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor.copy(alpha = 0.85f)
                    )
                }
            }

            projectionState.lastError?.takeIf { it.isNotBlank() && !connected }?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.error
                )
                if (err.contains("VPN", ignoreCase = true)) {
                    OutlinedButton(
                        onClick = onOpenVpnSettings,
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(strings.btnOpenVpnSettings, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            projectionState.pendingTrust?.let { pending ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${pending.peerKey} (SHA-256 ${pending.fingerprint.take(16)}…)",
                        style = MaterialTheme.typography.labelMedium,
                        color = contentColor,
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(onClick = { onTrust(pending.peerKey, pending.fingerprint) }) {
                        Text(strings.btnTrustHeadUnit)
                    }
                }
            }

            if (projectionState.connected) {
                OutlinedButton(onClick = onDisconnect) {
                    Text(strings.btnDisconnectCarSession)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WirelessAareHubSection(
    state: CarConnectionUiState,
    strings: AareIntegrationStrings,
    onToggleWireless: (Boolean) -> Unit,
    onRequestPermissions: () -> Unit,
    onSelectCompatibility: (String) -> Unit,
    onToggleAutoApproveWifi: (Boolean) -> Unit,
    onScanBluetooth: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onOpenVpnSettings: () -> Unit,
    onConnectCar: (WirelessBondedCarItem) -> Unit,
    onAssociateCompanion: (WirelessBondedCarItem) -> Unit,
    onRemoveCompanion: (WirelessBondedCarItem) -> Unit
) {
    var showAllBondedDevices by rememberSaveable { mutableStateOf(false) }

    SectionGroup(title = strings.wirelessSectionTitle) {
        // 1. Wireless Master Toggle
        SettingSwitchRow(
            icon = Icons.Default.Wifi,
            title = strings.wirelessToggleTitle,
            description = strings.wirelessToggleDesc,
            checked = state.wirelessEnabledInAare,
            onCheckedChange = onToggleWireless
        )

        if (state.wirelessEnabledInAare) {
            DiagDivider()

            // 1.5 Active Phone VPN Detection & Split-Tunneling / Privileged Bypass Guidance
            if (state.isVpnActive) {
                SettingActionRow(
                    icon = if (state.canPrivilegedBypassVpnSocket) Icons.Default.Security else Icons.Default.Warning,
                    title = if (state.canPrivilegedBypassVpnSocket) {
                        strings.vpnDetectedBypassReadyTitle
                    } else {
                        strings.vpnDetectedActionNeededTitle
                    },
                    description = if (state.canPrivilegedBypassVpnSocket) {
                        strings.vpnDetectedBypassReadyDesc
                    } else {
                        strings.vpnDetectedActionNeededDesc
                    },
                    actionLabel = strings.btnOpenVpnSettings,
                    onAction = onOpenVpnSettings
                )
                DiagDivider()
            }

            // 2. Missing Permissions Warning (if any)
            if (state.missingWirelessPermissions.isNotEmpty()) {
                SettingActionRow(
                    icon = Icons.Default.Warning,
                    title = strings.wirelessPermissionsMissingTitle,
                    description = strings.wirelessPermissionsMissingDesc,
                    actionLabel = strings.btnGrantWirelessPermissions,
                    onAction = onRequestPermissions
                )
                DiagDivider()
            }

            // 3. Handshake Protocol Compatibility (Auto / Built-in / USB Adapter)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = strings.wirelessProtocolLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val options = listOf(
                        HandshakeChoice.AUTO to strings.wirelessCompatAuto,
                        HandshakeChoice.BUILT_IN to strings.wirelessCompatBuiltIn,
                        HandshakeChoice.ADAPTER to strings.wirelessCompatAdapter
                    )
                    options.forEach { (id, label) ->
                        FilterChip(
                            selected = state.wirelessCompatibility == id,
                            onClick = { onSelectCompatibility(id) },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
                Text(
                    text = strings.wirelessProtocolDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 4. Privileged Auto-Approve Car Wi-Fi (Shizuku / Root / Local Wireless ADB)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                DiagDivider()
                SettingSwitchRow(
                    icon = Icons.Default.Security,
                    title = strings.wirelessAutoApproveWifiTitle,
                    description = strings.wirelessAutoApproveWifiDesc,
                    checked = state.autoApproveCarWifi,
                    onCheckedChange = onToggleAutoApproveWifi
                )
            }

            DiagDivider()

            // 5. Paired Bluetooth Cars & Adapters Header + Actions
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Bluetooth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.wirelessPairedCarsTitle,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onScanBluetooth,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.btnRefreshBluetoothCars, style = MaterialTheme.typography.labelMedium)
                }
                IconButton(onClick = onOpenBluetoothSettings, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Default.SettingsBluetooth,
                        contentDescription = strings.btnOpenBluetoothSettings,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            val primaryCars = state.wirelessCars.filter {
                it.hasAaWirelessUuid || it.isDongleHint || it.isCompanionAssociated || it.isBluetoothConnected
            }
            val otherCarsCount = state.wirelessCars.size - primaryCars.size
            val visibleCars = if (showAllBondedDevices || primaryCars.isEmpty()) state.wirelessCars else primaryCars

            if (visibleCars.isEmpty()) {
                Text(
                    text = strings.wirelessNoPairedCarsHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            } else {
                visibleCars.forEachIndexed { idx, car ->
                    WirelessCarItemRow(
                        car = car,
                        companionSupported = state.companionSupported,
                        strings = strings,
                        onConnect = { onConnectCar(car) },
                        onAssociateCompanion = { onAssociateCompanion(car) },
                        onRemoveCompanion = { onRemoveCompanion(car) }
                    )
                    if (idx < visibleCars.lastIndex) {
                        DiagDivider()
                    }
                }

                if (!showAllBondedDevices && otherCarsCount > 0) {
                    TextButton(
                        onClick = { showAllBondedDevices = true },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${strings.wirelessShowOtherBluetoothDevices} ($otherCarsCount)",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WirelessCarItemRow(
    car: WirelessBondedCarItem,
    companionSupported: Boolean,
    strings: AareIntegrationStrings,
    onConnect: () -> Unit,
    onAssociateCompanion: () -> Unit,
    onRemoveCompanion: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 11.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (car.isBluetoothConnected) scheme.primaryContainer else scheme.surfaceContainerHigh
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (car.isBluetoothConnected) Icons.Default.BluetoothConnected else Icons.Default.DirectionsCar,
                contentDescription = null,
                tint = if (car.isBluetoothConnected) scheme.primary else scheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = car.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = car.address,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                if (car.isBluetoothConnected) {
                    SmallWirelessBadge(
                        text = strings.badgeBluetoothActive,
                        container = scheme.primaryContainer,
                        content = scheme.onPrimaryContainer
                    )
                }
                if (car.hasAaWirelessUuid || car.isDongleHint) {
                    SmallWirelessBadge(
                        text = strings.badgeAaWirelessUuid,
                        container = scheme.secondaryContainer,
                        content = scheme.onSecondaryContainer
                    )
                }
                if (car.isCompanionAssociated) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = scheme.tertiaryContainer,
                        modifier = Modifier.clickable { onRemoveCompanion() }
                    ) {
                        Text(
                            text = strings.badgeCompanionAssociated,
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilledTonalButton(
                onClick = onConnect,
                shape = MaterialTheme.shapes.small,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = strings.btnConnectWirelessNow,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1
                )
            }
            if (companionSupported && !car.isCompanionAssociated) {
                OutlinedButton(
                    onClick = onAssociateCompanion,
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = strings.btnAssociateCompanion,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun SmallWirelessBadge(
    text: String,
    container: Color,
    content: Color
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = container
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = content,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
