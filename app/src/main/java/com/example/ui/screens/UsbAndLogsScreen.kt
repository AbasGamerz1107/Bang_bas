package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.UsbOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DiagnosticSessionEntity
import com.example.ftdi.FtdiConnectionState
import com.example.ftdi.FtdiDeviceDescriptor
import com.example.protocol.GraphSamplePoint
import com.example.protocol.HexDirection
import com.example.ui.components.MultiChannelOscilloscope
import com.example.ui.theme.LocalYdtColors
import com.example.ui.theme.MonoTelemetryStyle
import com.example.viewmodel.KLineInitMode
import com.example.viewmodel.YdtUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class UsbLogsTab(val label: String) {
    FTDI_USB("FTDI Setup"),
    HEX_TERMINAL("Hex Terminal"),
    SAVED_LOGS("Saved Logs")
}

@Composable
fun UsbAndLogsScreen(
    uiState: YdtUiState,
    detectedDevices: List<FtdiDeviceDescriptor>,
    connectionState: FtdiConnectionState,
    connectedChipLabel: String?,
    dtrEnabled: Boolean,
    rtsEnabled: Boolean,
    savedSessions: List<DiagnosticSessionEntity>,
    onRefreshUsb: () -> Unit,
    onConnectFtdi: (FtdiDeviceDescriptor) -> Unit,
    onDisconnectAll: () -> Unit,
    onSelectBaudRate: (Int) -> Unit,
    onSelectInitMode: (KLineInitMode) -> Unit,
    onToggleDtr: () -> Unit,
    onToggleRts: () -> Unit,
    onToggleBenchDemo: (Boolean) -> Unit,
    onSendManualHex: (String) -> Unit,
    onClearHexLogs: () -> Unit,
    onDeleteSession: (Long) -> Unit
) {
    var activeTab by remember { mutableStateOf(UsbLogsTab.FTDI_USB) }
    var hexCommandText by remember { mutableStateOf("81 11 F1 21 01 A5") }
    var replaySession by remember { mutableStateOf<DiagnosticSessionEntity?>(null) }
    val context = LocalContext.current
    val ydtColors = LocalYdtColors.current

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UsbLogsTab.entries.forEach { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text(tab.label) },
                        modifier = Modifier.testTag("usb_subtab_${tab.name.lowercase()}")
                    )
                }
            }
        }

        when (activeTab) {
            UsbLogsTab.FTDI_USB -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Technical DLC Connection Guide Banner
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF0F172A),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Image(
                                    painter = painterResource(id = R.drawable.img_yamaha_dlc_guide_1796899220929),
                                    contentDescription = "Yamaha DLC to FTDI USB OTG Wiring Guide",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(145.dp)
                                        .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                                )
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "${uiState.selectedModel.dlcType.label} — ${uiState.selectedModel.name}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White
                                    )
                                    Text(
                                        text = uiState.selectedModel.dlcType.pinoutNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF94A3B8)
                                    )
                                }
                            }
                        }
                    }

                    // Detected FTDI Devices Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.Usb, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("FTDI USB OTG Adapters", style = MaterialTheme.typography.titleMedium)
                                    }
                                    OutlinedButton(onClick = onRefreshUsb, modifier = Modifier.testTag("scan_usb_button")) {
                                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Scan")
                                    }
                                }

                                connectedChipLabel?.let { label ->
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Active Link: $label",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ydtColors.okGreen
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                if (detectedDevices.isEmpty()) {
                                    Text(
                                        text = "No FTDI adapter detected (VID 0x0403). Connect an FT232R, FT231X, or FT2232 USB-to-K-Line cable via OTG.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    detectedDevices.forEach { dev ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(dev.chipName, style = MaterialTheme.typography.titleSmall)
                                                    Text(
                                                        text = "VID: 0x${dev.vendorId.toString(16).uppercase()} • PID: 0x${dev.productId.toString(16).uppercase()} • ${dev.deviceName}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                if (connectionState == FtdiConnectionState.CONNECTED) {
                                                    OutlinedButton(onClick = onDisconnectAll) {
                                                        Icon(Icons.Filled.UsbOff, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("Close")
                                                    }
                                                } else {
                                                    Button(onClick = { onConnectFtdi(dev) }) {
                                                        Text("Connect")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // K-Line Serial & Init Settings
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Cable, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("FTDI K-Line Port Settings", style = MaterialTheme.typography.titleMedium)
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("Baud Rate (bps)", style = MaterialTheme.typography.labelLarge)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(10400, 15625, 9600, 38400, 115200).forEach { baud ->
                                        FilterChip(
                                            selected = uiState.baudRate == baud,
                                            onClick = { onSelectBaudRate(baud) },
                                            label = { Text("$baud") }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Text("ECU Wakeup Method", style = MaterialTheme.typography.labelLarge)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    KLineInitMode.entries.forEach { mode ->
                                        FilterChip(
                                            selected = uiState.initMode == mode,
                                            onClick = { onSelectInitMode(mode) },
                                            label = { Text(mode.label) }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("FTDI DTR Line (Vbat/L-Line)", style = MaterialTheme.typography.bodyMedium)
                                    Switch(checked = dtrEnabled, onCheckedChange = { onToggleDtr() })
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("FTDI RTS Line (K-Line Control)", style = MaterialTheme.typography.bodyMedium)
                                    Switch(checked = rtsEnabled, onCheckedChange = { onToggleRts() })
                                }
                            }
                        }
                    }

                    // Explicit Bench Simulator Toggle Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, ydtColors.warnAmber.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Bench Simulator Mode", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "Test all YDT screens with simulated Yamaha ECU telemetry when no FTDI hardware is attached.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Switch(
                                    checked = uiState.isBenchDemo,
                                    onCheckedChange = onToggleBenchDemo,
                                    modifier = Modifier.testTag("bench_simulator_switch")
                                )
                            }
                        }
                    }
                }
            }

            UsbLogsTab.HEX_TERMINAL -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = hexCommandText,
                            onValueChange = { hexCommandText = it },
                            label = { Text("Raw K-Line Hex Frame") },
                            singleLine = true,
                            textStyle = MonoTelemetryStyle.copy(fontSize = 13.sp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { onSendManualHex(hexCommandText) },
                            modifier = Modifier.testTag("send_hex_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send Hex", modifier = Modifier.size(16.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Terminal, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("TX / RX Frame Monitor (${uiState.hexLogs.size})", style = MaterialTheme.typography.labelLarge)
                        }
                        TextButton(onClick = onClearHexLogs) { Text("Clear") }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ydtColors.scopeBg)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(uiState.hexLogs, key = { it.id }) { log ->
                            val dirColor = when (log.direction) {
                                HexDirection.TX -> ydtColors.txCyan
                                HexDirection.RX -> ydtColors.rxGreen
                                HexDirection.INFO -> Color(0xFF94A3B8)
                                HexDirection.ERR -> ydtColors.faultRed
                            }
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "[${log.timestamp}] ${log.direction.name}",
                                        style = MonoTelemetryStyle.copy(fontSize = 11.sp, color = dirColor)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = log.annotation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFCBD5E1)
                                    )
                                }
                                if (log.hexPayload != "--") {
                                    Text(
                                        text = log.hexPayload,
                                        style = MonoTelemetryStyle.copy(fontSize = 12.sp, color = Color.White)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            UsbLogsTab.SAVED_LOGS -> {
                if (savedSessions.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("No Recorded Sessions Yet", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Use the Record button in the Monitor screen to save live telemetry & export CSV logs.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()) }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(savedSessions, key = { it.id }) { session ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(session.bikeModelName, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = "${dateFmt.format(Date(session.startedAtMillis))} • ${session.durationSeconds}s • ${session.sampleCount} pts",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (session.isBenchDemo) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = ydtColors.warnContainer
                                            ) {
                                                Text(
                                                    text = "DEMO",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ydtColors.warnAmber,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Peak RPM: ${session.peakRpm} • Max Temp: ${"%.1f".format(session.maxTempC)}°C • ${session.dtcSummary}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { replaySession = session },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Replay Graph")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/csv"
                                                    putExtra(Intent.EXTRA_SUBJECT, "YDT Log - ${session.bikeModelName}")
                                                    putExtra(Intent.EXTRA_TEXT, session.csvData)
                                                }
                                                context.startActivity(Intent.createChooser(sendIntent, "Export YDT CSV Log"))
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Export CSV")
                                        }
                                        IconButton(
                                            onClick = { onDeleteSession(session.id) },
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.Delete,
                                                contentDescription = "Delete Session",
                                                tint = ydtColors.faultRed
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
    }

    // Graph Replay Dialog for Saved Sessions
    replaySession?.let { session ->
        val parsedPoints = remember(session.id) {
            parseCsvToGraphPoints(session.csvData)
        }
        AlertDialog(
            onDismissRequest = { replaySession = null },
            title = { Text("Replay: ${session.bikeModelName}") },
            text = {
                Column {
                    Text(
                        text = "${session.sampleCount} samples • Peak ${session.peakRpm} RPM",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    MultiChannelOscilloscope(
                        samples = parsedPoints,
                        channels = uiState.sensors
                    )
                }
            },
            confirmButton = {
                Button(onClick = { replaySession = null }) {
                    Text("Close")
                }
            }
        )
    }
}

private fun parseCsvToGraphPoints(csv: String): List<GraphSamplePoint> {
    val lines = csv.lineSequence().drop(1).filter { it.isNotBlank() }.toList()
    return lines.mapIndexedNotNull { idx, line ->
        val cols = line.split(",")
        if (cols.size < 6) return@mapIndexedNotNull null
        GraphSamplePoint(
            timestampMs = idx * 180L,
            values = mapOf(
                "rpm" to (cols[1].toFloatOrNull() ?: 0f),
                "tps_deg" to (cols[2].toFloatOrNull() ?: 0f),
                "iap" to (cols[3].toFloatOrNull() ?: 0f),
                "ect" to (cols[4].toFloatOrNull() ?: 0f)
            )
        )
    }
}
