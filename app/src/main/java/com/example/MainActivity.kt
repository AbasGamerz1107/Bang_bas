package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.ElectricBolt
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.YdtTopToolbar
import com.example.ui.screens.ActuatorScreen
import com.example.ui.screens.AdjustScreen
import com.example.ui.screens.FaultsScreen
import com.example.ui.screens.ModelSelectorDialog
import com.example.ui.screens.MonitorScreen
import com.example.ui.screens.QuickUsbConnectionSheet
import com.example.ui.screens.UsbAndLogsScreen
import com.example.ui.theme.YdtScannerTheme
import com.example.viewmodel.YdtViewModel

object YdtRoutes {
    const val MONITOR = "monitor"
    const val FAULTS = "faults"
    const val ACTUATOR = "actuator"
    const val ADJUST = "adjust"
    const val USB_LOGS = "usb_logs"
}

private data class YdtNavDestination(
    val route: String,
    val labelResId: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {

    private val viewModel: YdtViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModel.refreshUsbDevices()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            YdtScannerTheme(darkTheme = uiState.isDarkTheme) {
                YdtScannerApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.refreshUsbDevices()
    }
}

@Composable
fun YdtScannerApp(viewModel: YdtViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val detectedDevices by viewModel.detectedDevices.collectAsStateWithLifecycle()
    val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
    val connectedChipLabel by viewModel.connectedChipLabel.collectAsStateWithLifecycle()
    val dtrEnabled by viewModel.dtrEnabled.collectAsStateWithLifecycle()
    val rtsEnabled by viewModel.rtsEnabled.collectAsStateWithLifecycle()
    val savedSessions by viewModel.savedSessions.collectAsStateWithLifecycle()

    var showModelDialog by remember { mutableStateOf(false) }
    var showUsbSheet by remember { mutableStateOf(false) }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: YdtRoutes.MONITOR

    val destinations = remember {
        listOf(
            YdtNavDestination(
                route = YdtRoutes.MONITOR,
                labelResId = R.string.nav_monitor,
                selectedIcon = Icons.Filled.MonitorHeart,
                unselectedIcon = Icons.Outlined.MonitorHeart,
                testTag = "nav_monitor"
            ),
            YdtNavDestination(
                route = YdtRoutes.FAULTS,
                labelResId = R.string.nav_faults,
                selectedIcon = Icons.Filled.ReportProblem,
                unselectedIcon = Icons.Outlined.ReportProblem,
                testTag = "nav_faults"
            ),
            YdtNavDestination(
                route = YdtRoutes.ACTUATOR,
                labelResId = R.string.nav_actuator,
                selectedIcon = Icons.Filled.ElectricBolt,
                unselectedIcon = Icons.Outlined.ElectricBolt,
                testTag = "nav_actuator"
            ),
            YdtNavDestination(
                route = YdtRoutes.ADJUST,
                labelResId = R.string.nav_adjust,
                selectedIcon = Icons.Filled.Build,
                unselectedIcon = Icons.Outlined.Build,
                testTag = "nav_adjust"
            ),
            YdtNavDestination(
                route = YdtRoutes.USB_LOGS,
                labelResId = R.string.nav_usb_logs,
                selectedIcon = Icons.Filled.Usb,
                unselectedIcon = Icons.Outlined.Usb,
                testTag = "nav_usb_logs"
            )
        )
    }

    val navigateTo: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                YdtTopToolbar(
                    selectedModel = uiState.selectedModel,
                    connectionState = connectionState,
                    isBenchDemo = uiState.isBenchDemo,
                    baudRate = uiState.baudRate,
                    txPulse = uiState.txPulse,
                    rxPulse = uiState.rxPulse,
                    isDarkTheme = uiState.isDarkTheme,
                    activeDtcCount = uiState.dtcs.size,
                    onOpenModelSelector = { showModelDialog = true },
                    onOpenUsbConnect = { showUsbSheet = true },
                    onToggleTheme = { viewModel.toggleTheme() }
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val label = stringResource(dest.labelResId)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    NavIconWithBadge(
                                        dest = dest,
                                        selected = selected,
                                        dtcCount = uiState.dtcs.size
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val label = stringResource(dest.labelResId)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    NavIconWithBadge(
                                        dest = dest,
                                        selected = selected,
                                        dtcCount = uiState.dtcs.size
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = YdtRoutes.MONITOR,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(YdtRoutes.MONITOR) {
                            MonitorScreen(
                                uiState = uiState,
                                connectionState = connectionState,
                                onTogglePause = viewModel::togglePollingPause,
                                onResetMinMax = viewModel::resetMinMax,
                                onToggleRecord = viewModel::toggleRecording,
                                onToggleGraphChannel = viewModel::toggleSensorForGraph,
                                onBenchThrottleChange = viewModel::setBenchThrottle,
                                onOpenUsbSheet = { showUsbSheet = true }
                            )
                        }
                        composable(YdtRoutes.FAULTS) {
                            FaultsScreen(
                                uiState = uiState,
                                onReadDtcs = viewModel::readDtcs,
                                onClearDtcs = viewModel::clearDtcs
                            )
                        }
                        composable(YdtRoutes.ACTUATOR) {
                            ActuatorScreen(
                                uiState = uiState,
                                connectionState = connectionState,
                                onRunActuator = viewModel::runActuatorTest
                            )
                        }
                        composable(YdtRoutes.ADJUST) {
                            AdjustScreen(
                                uiState = uiState,
                                connectionState = connectionState,
                                onAdjustCo = viewModel::adjustCoTrim,
                                onResetCo = viewModel::resetCoTrim,
                                onWriteCoToEcu = viewModel::writeCoToEcu,
                                onRunEcuReset = viewModel::runEcuResetCommand,
                                onEraseO2Learning = viewModel::eraseO2FeedbackLearning,
                                onEraseIscCorrection = viewModel::eraseIscCorrection
                            )
                        }
                        composable(YdtRoutes.USB_LOGS) {
                            UsbAndLogsScreen(
                                uiState = uiState,
                                detectedDevices = detectedDevices,
                                connectionState = connectionState,
                                connectedChipLabel = connectedChipLabel,
                                dtrEnabled = dtrEnabled,
                                rtsEnabled = rtsEnabled,
                                savedSessions = savedSessions,
                                onRefreshUsb = viewModel::refreshUsbDevices,
                                onConnectFtdi = { desc -> viewModel.connectToFtdiDevice(desc.device) },
                                onDisconnectAll = viewModel::disconnectAll,
                                onSelectBaudRate = viewModel::setBaudRate,
                                onSelectInitMode = viewModel::setInitMode,
                                onToggleDtr = viewModel::toggleDtr,
                                onToggleRts = viewModel::toggleRts,
                                onToggleBenchDemo = { enabled ->
                                    if (enabled) viewModel.enableBenchDemo() else viewModel.disableBenchDemo()
                                },
                                onSendManualHex = viewModel::sendManualHex,
                                onClearHexLogs = viewModel::clearHexLogs,
                                onDeleteSession = viewModel::deleteSavedSession
                            )
                        }
                    }
                }
            }
        }
    }

    if (showModelDialog) {
        ModelSelectorDialog(
            selectedModel = uiState.selectedModel,
            onSelectModel = viewModel::selectBikeModel,
            onDismiss = { showModelDialog = false }
        )
    }

    if (showUsbSheet) {
        QuickUsbConnectionSheet(
            detectedDevices = detectedDevices,
            connectionState = connectionState,
            isBenchDemo = uiState.isBenchDemo,
            baudRate = uiState.baudRate,
            onRefreshUsb = viewModel::refreshUsbDevices,
            onConnectFtdi = { desc -> viewModel.connectToFtdiDevice(desc.device) },
            onDisconnectAll = viewModel::disconnectAll,
            onEnableBenchDemo = viewModel::enableBenchDemo,
            onOpenFullUsbTab = { navigateTo(YdtRoutes.USB_LOGS) },
            onDismiss = { showUsbSheet = false }
        )
    }
}

@Composable
private fun NavIconWithBadge(
    dest: YdtNavDestination,
    selected: Boolean,
    dtcCount: Int
) {
    val icon = if (selected) dest.selectedIcon else dest.unselectedIcon
    if (dest.route == YdtRoutes.FAULTS && dtcCount > 0) {
        BadgedBox(
            badge = {
                Badge { Text(dtcCount.toString()) }
            }
        ) {
            Icon(icon, contentDescription = stringResource(dest.labelResId))
        }
    } else {
        Icon(icon, contentDescription = stringResource(dest.labelResId))
    }
}
