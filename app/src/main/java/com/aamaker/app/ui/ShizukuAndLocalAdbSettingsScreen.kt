package com.aamaker.app.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aamaker.app.aare.CarConnectionModeManager
import com.aamaker.app.i18n.AareIntegrationStrings
import com.aamaker.app.i18n.AppStrings
import com.aamaker.app.i18n.CarStageStrings
import com.aamaker.app.stage.CarStageBridge
import com.aamaker.app.stage.ShizukuStylePairingDialog
import com.aamaker.app.stage.StageBridgeMode
import com.aamaker.app.stage.arePairingNotificationsEnabled
import com.aamaker.core.installer.adb.LocalAdbConnectionManager
import com.aamaker.core.installer.model.EnvironmentStatus
import kotlinx.coroutines.launch
import net.prototux.aare.setup.ShizukuSetupClient

private const val SHIZUKU_PACKAGE_NAME = "moe.shizuku.privileged.api"

@Composable
internal fun ShizukuAndLocalAdbSettingsScreen(
    env: EnvironmentStatus?,
    strings: AppStrings,
    carStageStrings: CarStageStrings,
    aareStrings: AareIntegrationStrings,
    onRequestShizuku: () -> Unit,
    onRefreshEnvironment: () -> Unit,
    onAppendLog: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val stageState by CarStageBridge.state.collectAsState()
    val connModeState by CarConnectionModeManager.state.collectAsState()

    var showPairingDialog by remember { mutableStateOf(false) }
    var bannerText by remember { mutableStateOf<String?>(null) }

    if (showPairingDialog) {
        ShizukuStylePairingDialog(
            strings = carStageStrings,
            onDismiss = { showPairingDialog = false }
        )
    }

    LaunchedEffect(Unit) {
        CarStageBridge.init(context)
        CarConnectionModeManager.refreshState(context)
        onRefreshEnvironment()
    }

    LaunchedEffect(stageState.isBound, stageState.isPaired) {
        if (stageState.isBound || stageState.isPaired) {
            onRefreshEnvironment()
            CarConnectionModeManager.refreshState(context)
        }
    }

    val shizukuReady = remember(env, stageState.isBound, stageState.isBinding, stageState.lastError) {
        env?.isShizukuPermissionGranted == true || CarStageBridge.isShizukuReady()
    }

    val localAdbActive = stageState.isBound && stageState.config.bridgeMode == StageBridgeMode.LOCAL_WIRELESS_ADB ||
        runCatching { LocalAdbConnectionManager.getInstance(context).isConnected }.getOrDefault(false)

    val shizukuInstalled = remember(context, env) {
        runCatching {
            context.packageManager.getLaunchIntentForPackage(SHIZUKU_PACKAGE_NAME) != null
        }.getOrDefault(false)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        bannerText?.let { msg ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // 1. Unified Shizuku & Local Wireless ADB Connection Card
        SectionGroup(title = strings.otherShizukuAdbMenuTitle) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Bridge Status Row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = carStageStrings.bridgeCardTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val anyConnected = stageState.isBound || shizukuReady || localAdbActive
                        Icon(
                            imageVector = if (anyConnected) Icons.Default.CheckCircle else Icons.Default.Warning,
                            contentDescription = null,
                            tint = if (anyConnected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                stageState.isBound || localAdbActive || shizukuReady -> carStageStrings.statusConnected
                                stageState.isBinding -> carStageStrings.statusConnecting
                                else -> carStageStrings.statusDisconnected
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (anyConnected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }

                // Mode selector: Shizuku vs Local Wireless ADB
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = stageState.config.bridgeMode == StageBridgeMode.SHIZUKU,
                        onClick = { CarStageBridge.setBridgeMode(context, StageBridgeMode.SHIZUKU) },
                        label = {
                            Text(
                                text = carStageStrings.bridgeModeShizuku,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = stageState.config.bridgeMode == StageBridgeMode.LOCAL_WIRELESS_ADB,
                        onClick = { CarStageBridge.setBridgeMode(context, StageBridgeMode.LOCAL_WIRELESS_ADB) },
                        label = {
                            Text(
                                text = carStageStrings.bridgeModeLocalAdb,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                val engineLabel = when (stageState.engineMode) {
                    "VIRTUAL_DEVICE" -> carStageStrings.engineVirtualDevice
                    "TRUSTED_DISPLAY" -> carStageStrings.engineTrustedDisplay
                    "LOCAL_ADB" -> carStageStrings.engineLocalAdb
                    else -> carStageStrings.engineStopped
                }
                Text(
                    text = if (stageState.activeDisplayId > 0) {
                        "$engineLabel • ${carStageStrings.displayIdLabel}: ${stageState.activeDisplayId}"
                    } else {
                        engineLabel
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Mode-specific controls
                if (stageState.config.bridgeMode == StageBridgeMode.SHIZUKU) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        ) {
                            Icon(
                                imageVector = if (shizukuReady) Icons.Default.CheckCircle else Icons.Default.Security,
                                contentDescription = null,
                                tint = if (shizukuReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.diagShizukuTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = when {
                                        env?.isShizukuPermissionGranted == true -> strings.diagShizukuGranted
                                        env?.isShizukuAvailable == true -> strings.diagShizukuRunningNotGranted
                                        else -> strings.diagShizukuNotRunning
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (shizukuInstalled) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.packageManager
                                                .getLaunchIntentForPackage(SHIZUKU_PACKAGE_NAME)
                                                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                ?.let { context.startActivity(it) }
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = strings.openShizukuAppButton,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Local Wireless ADB pairing & connection UI
                    var hostText by remember(stageState.config.adbHost) { mutableStateOf(stageState.config.adbHost) }
                    var portText by remember(stageState.config.adbPort) { mutableStateOf(stageState.config.adbPort.toString()) }
                    var pairingPortText by remember(stageState.discoveredPairingPort) {
                        mutableStateOf(stageState.discoveredPairingPort?.toString().orEmpty())
                    }
                    var pairingCodeText by remember { mutableStateOf("") }

                    Text(
                        text = carStageStrings.adbPairingGuide,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilledTonalButton(
                            onClick = {
                                if (stageState.isPairingServiceRunning) {
                                    CarStageBridge.stopShizukuStylePairingService(context)
                                } else {
                                    showPairingDialog = true
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (stageState.isPairingServiceRunning) carStageStrings.btnStopPairing else carStageStrings.btnPairAdb,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                if (arePairingNotificationsEnabled(context)) {
                                    CarStageBridge.startShizukuStylePairingService(context)
                                }
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(carStageStrings.btnOpenDevOptions, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    if (stageState.isScanningMdns || stageState.isPairingServiceRunning || stageState.discoveredPairingPort != null) {
                        val foundPairingPort = stageState.discoveredPairingPort
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (foundPairingPort != null && foundPairingPort > 0) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (foundPairingPort != null && foundPairingPort > 0 && !stageState.isBinding) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    } else {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = when {
                                                stageState.isBinding -> carStageStrings.statusConnecting
                                                foundPairingPort != null && foundPairingPort > 0 ->
                                                    "${carStageStrings.notifPairFoundTitle} ($foundPairingPort)"
                                                else -> carStageStrings.notifPairSearchingTitle
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = when {
                                                stageState.isBinding -> carStageStrings.notifPairWorkingText
                                                foundPairingPort != null && foundPairingPort > 0 -> carStageStrings.notifPairFoundText
                                                else -> carStageStrings.notifPairSearchingText
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedTextField(
                                        value = pairingPortText,
                                        onValueChange = { value ->
                                            pairingPortText = value.filter { it.isDigit() }.take(5)
                                        },
                                        label = { Text(carStageStrings.adbPortLabel) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(0.9f)
                                    )
                                    OutlinedTextField(
                                        value = pairingCodeText,
                                        onValueChange = { value ->
                                            val clean = value.filter { it.isDigit() }.take(6)
                                            pairingCodeText = clean
                                            val pPort = pairingPortText.toIntOrNull() ?: stageState.discoveredPairingPort ?: -1
                                            if (clean.length == 6 && pPort > 0 && !stageState.isBinding) {
                                                CarStageBridge.pairWithCodeFromUi(context, pPort, clean)
                                            }
                                        },
                                        label = { Text(carStageStrings.adbPairingCodeLabel) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1.3f)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = hostText,
                            onValueChange = { value ->
                                hostText = value
                                CarStageBridge.updateConfig(context) { it.copy(adbHost = value.trim()) }
                            },
                            label = { Text(carStageStrings.adbHostLabel) },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                        OutlinedTextField(
                            value = portText,
                            onValueChange = { value ->
                                portText = value.filter { it.isDigit() }.take(5)
                                portText.toIntOrNull()?.let { p ->
                                    CarStageBridge.updateConfig(context) { it.copy(adbPort = p) }
                                }
                            },
                            label = { Text(carStageStrings.adbPortLabel) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (stageState.discoveredAdbPort != null) {
                        Text(
                            text = "${carStageStrings.adbFoundPortFormat}: ${stageState.discoveredAdbPort}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (stageState.isScanningMdns || stageState.isPairingServiceRunning) {
                                CarStageBridge.stopMdnsScan()
                                CarStageBridge.stopShizukuStylePairingService(context)
                            } else {
                                showPairingDialog = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (stageState.isScanningMdns || stageState.isPairingServiceRunning) {
                                carStageStrings.btnStopScan
                            } else {
                                carStageStrings.btnScanMdns
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (stageState.lastError.isNotBlank()) {
                    Text(
                        text = stageState.lastError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                // Connect / Grant / Disconnect Primary Action Row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (stageState.config.bridgeMode == StageBridgeMode.SHIZUKU && !shizukuReady) {
                        Button(
                            onClick = onRequestShizuku,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(carStageStrings.btnGrantShizuku, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    } else if (!stageState.isBound) {
                        Button(
                            onClick = { CarStageBridge.connect(context) },
                            enabled = !stageState.isBinding,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(carStageStrings.btnConnect, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    } else {
                        FilledTonalButton(
                            onClick = { CarStageBridge.startDisplay() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(carStageStrings.btnStartDisplay, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = {
                                CarStageBridge.disconnect()
                                onRefreshEnvironment()
                            }
                        ) {
                            Text(carStageStrings.btnDisconnect, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // 2. Grant System Permissions via Shizuku / Root / Local ADB (moved from Car OS & centralized here)
        SectionGroup {
            val shizukuOrAdbAvailable = ShizukuSetupClient.available() ||
                connModeState.canPrivilegedAutoApproveWifi ||
                localAdbActive ||
                shizukuReady

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Usb,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = aareStrings.shizukuPermissionTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (shizukuOrAdbAvailable && connModeState.missingWirelessPermissions.isEmpty()) {
                            aareStrings.shizukuPermissionGranted
                        } else {
                            aareStrings.shizukuPermissionNeeded
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalButton(
                    onClick = {
                        scope.launch {
                            val grantedCount = CarConnectionModeManager.grantAllAarePermissionsPrivileged(
                                context,
                                onAppendLog
                            )
                            if (grantedCount != null) {
                                bannerText = aareStrings.msgPermissionsVerifiedFormat(grantedCount)
                            } else if (stageState.config.bridgeMode == StageBridgeMode.SHIZUKU && !shizukuReady) {
                                onRequestShizuku()
                            } else {
                                showPairingDialog = true
                            }
                            onRefreshEnvironment()
                            CarConnectionModeManager.refreshState(context)
                        }
                    },
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = aareStrings.btnGrantShort,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }
            }
        }

        OutlinedButton(
            onClick = {
                onRefreshEnvironment()
                CarConnectionModeManager.refreshState(context)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.recheckButton)
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}
