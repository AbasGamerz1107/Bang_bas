package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ftdi.FtdiConnectionState
import com.example.protocol.SensorCategory
import com.example.protocol.SensorChannel
import com.example.protocol.YamahaDtcCatalog
import com.example.ui.components.MultiChannelOscilloscope
import com.example.ui.components.RecordingIndicatorPill
import com.example.ui.components.YamahaTachometerGauge
import com.example.ui.theme.LocalYdtColors
import com.example.ui.theme.MonoTelemetryStyle
import com.example.viewmodel.YdtUiState
import kotlin.math.roundToInt

enum class MonitorDisplayMode(val label: String) {
    TABLE("Numeric"),
    GRAPH("Graph"),
    GAUGES("Gauges"),
    FID_CODES("d:Codes")
}

@Composable
fun MonitorScreen(
    uiState: YdtUiState,
    connectionState: FtdiConnectionState,
    onTogglePause: () -> Unit,
    onResetMinMax: () -> Unit,
    onToggleRecord: () -> Unit,
    onToggleGraphChannel: (String) -> Unit,
    onBenchThrottleChange: (Float) -> Unit,
    onOpenUsbSheet: () -> Unit
) {
    var displayMode by remember { mutableStateOf(MonitorDisplayMode.TABLE) }
    var selectedCategory by remember { mutableStateOf<SensorCategory?>(null) }

    val isConnected = connectionState == FtdiConnectionState.CONNECTED || uiState.isBenchDemo
    val filteredSensors = remember(uiState.sensors, selectedCategory) {
        if (selectedCategory == null) uiState.sensors
        else uiState.sensors.filter { it.category == selectedCategory }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // YDT Action Control Strip
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Mode Switcher Chips (Table / Graph / Gauges / d:Codes)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MonitorDisplayMode.entries.forEach { mode ->
                            val icon = when (mode) {
                                MonitorDisplayMode.TABLE -> Icons.Filled.TableChart
                                MonitorDisplayMode.GRAPH -> Icons.Filled.Timeline
                                MonitorDisplayMode.GAUGES -> Icons.Filled.Speed
                                MonitorDisplayMode.FID_CODES -> Icons.Filled.Tune
                            }
                            FilterChip(
                                selected = displayMode == mode,
                                onClick = { displayMode = mode },
                                label = { Text(mode.label, style = MaterialTheme.typography.labelLarge) },
                                leadingIcon = {
                                    Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier.testTag("monitor_mode_${mode.name.lowercase()}")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onTogglePause,
                            modifier = Modifier.size(38.dp).testTag("pause_polling_button")
                        ) {
                            Icon(
                                imageVector = if (uiState.isPollingPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                contentDescription = if (uiState.isPollingPaused) "Resume Polling" else "Pause Polling",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = onResetMinMax,
                            modifier = Modifier.size(38.dp).testTag("reset_minmax_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Reset Min/Max",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = uiState.statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(155.dp)
                        )
                    }

                    RecordingIndicatorPill(
                        isRecording = uiState.isRecording,
                        sampleCount = uiState.recordedSampleCount,
                        onToggleRecord = onToggleRecord
                    )
                }

                // Bench Simulator Throttle Slider (ONLY shown when Bench Demo is explicitly active)
                if (uiState.isBenchDemo) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Bench Throttle: ${uiState.benchThrottlePct.roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.width(126.dp)
                        )
                        Slider(
                            value = uiState.benchThrottlePct,
                            onValueChange = onBenchThrottleChange,
                            valueRange = 0f..100f,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Disconnected Callout Card (when no FTDI cable or Bench Simulator is active)
        if (!isConnected) {
            DisconnectedHardwareBanner(onOpenUsbSheet = onOpenUsbSheet)
        }

        // Main Content by Display Mode
        when (displayMode) {
            MonitorDisplayMode.TABLE -> {
                CategoryFilterRow(
                    selectedCategory = selectedCategory,
                    onSelectCategory = { selectedCategory = it }
                )
                SensorTableList(
                    sensors = filteredSensors,
                    onToggleGraphChannel = onToggleGraphChannel
                )
            }

            MonitorDisplayMode.GRAPH -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        MultiChannelOscilloscope(
                            samples = uiState.graphSamples,
                            channels = uiState.sensors
                        )
                    }
                    item {
                        Text(
                            text = "Select Channels to Plot (Max 4)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    itemsIndexed(uiState.sensors, key = { _, item -> item.id }) { _, ch ->
                        GraphChannelSelectorRow(
                            channel = ch,
                            onToggle = { onToggleGraphChannel(ch.id) }
                        )
                    }
                }
            }

            MonitorDisplayMode.GAUGES -> {
                val rpm = uiState.sensors.firstOrNull { it.id == "rpm" }?.currentValue
                val tps = uiState.sensors.firstOrNull { it.id == "tps_deg" }?.currentValue
                val ect = uiState.sensors.firstOrNull { it.id == "ect" }?.currentValue
                val batt = uiState.sensors.firstOrNull { it.id == "batt_v" }?.currentValue

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        YamahaTachometerGauge(
                            rpm = rpm,
                            maxGaugeRpm = uiState.selectedModel.maxGaugeRpm,
                            redlineRpm = uiState.selectedModel.redlineRpm,
                            tpsDeg = tps,
                            ectC = ect,
                            battV = batt
                        )
                    }
                    item {
                        val keyMetrics = uiState.sensors.filter {
                            it.id in setOf("iap", "inj_ms", "ign_adv", "o2_v", "isc_step", "iat", "speed", "lean_v")
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            keyMetrics.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { ch ->
                                        MetricTileCard(
                                            channel = ch,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            MonitorDisplayMode.FID_CODES -> {
                FidCodeReferenceTable(sensors = uiState.sensors)
            }
        }
    }
}

@Composable
private fun DisconnectedHardwareBanner(onOpenUsbSheet: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "FTDI USB Adapter Not Connected",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "Connect an FT232R/FT231X OTG cable to the Yamaha DLC port, or open USB setup.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onOpenUsbSheet,
                modifier = Modifier.testTag("banner_connect_usb_button")
            ) {
                Icon(Icons.Filled.Usb, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Connect")
            }
        }
    }
}

@Composable
private fun CategoryFilterRow(
    selectedCategory: SensorCategory?,
    onSelectCategory: (SensorCategory?) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        FilterChip(
            selected = selectedCategory == null,
            onClick = { onSelectCategory(null) },
            label = { Text("All (15)") }
        )
        FilterChip(
            selected = selectedCategory == SensorCategory.ENGINE_LOAD,
            onClick = { onSelectCategory(SensorCategory.ENGINE_LOAD) },
            label = { Text("Engine / Load") }
        )
        FilterChip(
            selected = selectedCategory == SensorCategory.TEMPERATURES,
            onClick = { onSelectCategory(SensorCategory.TEMPERATURES) },
            label = { Text("Temps") }
        )
        FilterChip(
            selected = selectedCategory == SensorCategory.FUEL_IGNITION,
            onClick = { onSelectCategory(SensorCategory.FUEL_IGNITION) },
            label = { Text("Fuel & Ign") }
        )
        FilterChip(
            selected = selectedCategory == SensorCategory.SWITCHES_SYSTEM,
            onClick = { onSelectCategory(SensorCategory.SWITCHES_SYSTEM) },
            label = { Text("Switches & Volt") }
        )
    }
}

@Composable
private fun SensorTableList(
    sensors: List<SensorChannel>,
    onToggleGraphChannel: (String) -> Unit
) {
    val ydtColors = LocalYdtColors.current

    Column(modifier = Modifier.fillMaxSize()) {
        // YDT Table Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("CH", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(34.dp))
            Text("PARAMETER (FID)", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1.4f))
            Text("VALUE", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.End, modifier = Modifier.weight(0.9f))
            Text("MIN / MAX", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.End, modifier = Modifier.weight(0.95f))
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            itemsIndexed(sensors, key = { _, s -> s.id }) { idx, sensor ->
                val rowBg = if (idx % 2 == 1) ydtColors.tableRowAlt else MaterialTheme.colorScheme.surface
                val valueColor = when {
                    sensor.currentValue == null -> MaterialTheme.colorScheme.onSurfaceVariant
                    sensor.isOutOfSpec -> ydtColors.faultRed
                    else -> MaterialTheme.colorScheme.onSurface
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(rowBg)
                        .clickable { onToggleGraphChannel(sensor.id) }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.width(34.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(
                                    if (sensor.isSelectedForGraph) Color(sensor.colorHex)
                                    else MaterialTheme.colorScheme.outline
                                )
                        )
                    }

                    Column(modifier = Modifier.weight(1.4f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = sensor.fidCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = sensor.name,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "Spec: ${sensor.normalSpecText}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Column(
                        modifier = Modifier.weight(0.9f),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = if (sensor.unit.isNotEmpty() && sensor.currentValue != null) {
                                "${sensor.formattedValue} ${sensor.unit}"
                            } else {
                                sensor.formattedValue
                            },
                            style = MonoTelemetryStyle.copy(fontSize = 15.sp, color = valueColor)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(0.95f),
                        horizontalAlignment = Alignment.End
                    ) {
                        val minTxt = sensor.minRecorded?.let {
                            if (sensor.id == "rpm") it.roundToInt().toString() else "%.1f".format(it)
                        } ?: "--"
                        val maxTxt = sensor.maxRecorded?.let {
                            if (sensor.id == "rpm") it.roundToInt().toString() else "%.1f".format(it)
                        } ?: "--"
                        Text(
                            text = "$minTxt / $maxTxt",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GraphChannelSelectorRow(
    channel: SensorChannel,
    onToggle: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (channel.isSelectedForGraph) Color(channel.colorHex) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = channel.isSelectedForGraph,
                onCheckedChange = { onToggle() }
            )
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(Color(channel.colorHex))
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "${channel.fidCode} • ${channel.name}", style = MaterialTheme.typography.bodyMedium)
                Text(text = channel.normalSpecText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                text = if (channel.currentValue != null) "${channel.formattedValue} ${channel.unit}" else "--",
                style = MonoTelemetryStyle.copy(fontSize = 14.sp)
            )
        }
    }
}

@Composable
private fun MetricTileCard(channel: SensorChannel, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = channel.shortName,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(channel.colorHex)
                )
                Text(
                    text = channel.fidCode,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (channel.currentValue != null) "${channel.formattedValue} ${channel.unit}" else "--",
                style = MonoTelemetryStyle.copy(fontSize = 20.sp)
            )
            Text(
                text = channel.normalSpecText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FidCodeReferenceTable(sensors: List<SensorChannel>) {
    val sensorMap = remember(sensors) { sensors.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(
                text = "Yamaha Diagnostic Mode (d:01 – d:70)",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Classic Yamaha FID diagnostic channel map synced with live ECU polling.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        itemsIndexed(YamahaDtcCatalog.fidCodes) { _, fid ->
            val liveSensor = fid.sensorChannelId?.let { sensorMap[it] }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = fid.diagCode,
                            style = MonoTelemetryStyle.copy(fontSize = 13.sp, color = Color.White),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = fid.parameterName, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Normal: ${fid.normalRange}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = liveSensor?.let {
                            if (it.currentValue != null) "${it.formattedValue} ${it.unit}" else "--"
                        } ?: fid.unit.uppercase(),
                        style = MonoTelemetryStyle.copy(
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
        }
    }
}
