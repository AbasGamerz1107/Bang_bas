package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.protocol.DtcEntry
import com.example.protocol.YamahaDtcCatalog
import com.example.ui.theme.LocalYdtColors
import com.example.ui.theme.MonoTelemetryStyle
import com.example.viewmodel.YdtUiState

enum class FaultSubTab(val label: String) {
    ECU_FAULTS("ECU Faults"),
    FREEZE_FRAME("Freeze Frame"),
    DTC_REFERENCE("DTC Lookup")
}

@Composable
fun FaultsScreen(
    uiState: YdtUiState,
    onReadDtcs: () -> Unit,
    onClearDtcs: () -> Unit
) {
    var activeTab by remember { mutableStateOf(FaultSubTab.ECU_FAULTS) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val ydtColors = LocalYdtColors.current

    Column(modifier = Modifier.fillMaxSize()) {
        // YDT Malfunction Toolbar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onReadDtcs,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("read_dtc_button")
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Read DTC")
                    }
                    OutlinedButton(
                        onClick = { showClearConfirm = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ydtColors.faultRed),
                        border = BorderStroke(1.dp, ydtColors.faultRed.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("erase_dtc_button")
                    ) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Erase DTC")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FaultSubTab.entries.forEach { tab ->
                        FilterChip(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }

        when (activeTab) {
            FaultSubTab.ECU_FAULTS -> {
                if (uiState.dtcs.isEmpty()) {
                    BoxNoDtcsCard(onReadDtcs = onReadDtcs)
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val activeList = uiState.dtcs.filter { it.isActive }
                        val storedList = uiState.dtcs.filter { !it.isActive }

                        if (activeList.isNotEmpty()) {
                            item {
                                Text(
                                    text = "ACTIVE MALFUNCTIONS (${activeList.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ydtColors.faultRed
                                )
                            }
                            items(activeList, key = { "active_${it.yamahaCode}" }) { dtc ->
                                DtcDetailCard(dtc = dtc)
                            }
                        }

                        if (storedList.isNotEmpty()) {
                            item {
                                Text(
                                    text = "STORED / HISTORY (${storedList.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ydtColors.warnAmber
                                )
                            }
                            items(storedList, key = { "stored_${it.yamahaCode}" }) { dtc ->
                                DtcDetailCard(dtc = dtc)
                            }
                        }
                    }
                }
            }

            FaultSubTab.FREEZE_FRAME -> {
                val withFreeze = uiState.dtcs.filter { it.freezeFrame != null }
                if (withFreeze.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("No Freeze Frame Captured", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Freeze frame telemetry appears when an ECU fault triggers.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(withFreeze, key = { "ff_${it.yamahaCode}" }) { dtc ->
                            val ff = dtc.freezeFrame!!
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "Code ${dtc.yamahaCode} (${dtc.obdCode}) — ${dtc.title}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        FreezeCell("RPM", "${ff.rpm}")
                                        FreezeCell("TPS", "${ff.tpsDeg}°")
                                        FreezeCell("IAP", "${ff.iapKpa} kPa")
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        FreezeCell("ECT", "${ff.ectC}°C")
                                        FreezeCell("BATT", "${ff.batteryV} V")
                                        FreezeCell("SPEED", "${ff.speedKmh} km/h")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            FaultSubTab.DTC_REFERENCE -> {
                val filteredRef = remember(searchQuery) {
                    val q = searchQuery.trim().lowercase()
                    if (q.isEmpty()) YamahaDtcCatalog.allDtcList
                    else YamahaDtcCatalog.allDtcList.filter {
                        it.yamahaCode.contains(q) ||
                            it.obdCode.lowercase().contains(q) ||
                            it.title.lowercase().contains(q) ||
                            it.component.lowercase().contains(q)
                    }
                }
                Column(modifier = Modifier.fillMaxSize()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Search Yamaha Code (12, 15, 30) or P-code") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredRef, key = { it.yamahaCode }) { def ->
                            DtcDetailCard(
                                dtc = DtcEntry(
                                    yamahaCode = def.yamahaCode,
                                    obdCode = def.obdCode,
                                    title = def.title,
                                    component = def.component,
                                    symptom = def.symptom,
                                    inspectionSteps = def.inspectionSteps,
                                    isActive = false,
                                    detectedAt = "Reference"
                                ),
                                isReferenceOnly = true
                            )
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Erase ECU Fault Codes?") },
            text = {
                Text("Yamaha YDT Safety: Ensure Ignition Key is ON and Engine is OFF (0 RPM). All stored & active malfunction codes will be erased from ECU memory.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearDtcs()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ydtColors.faultRed)
                ) {
                    Text("Erase All DTCs")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun BoxNoDtcsCard(onReadDtcs: () -> Unit) {
    val ydtColors = LocalYdtColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = ydtColors.okGreen,
            modifier = Modifier.size(56.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text("No Malfunction Codes Detected", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Tap Read DTC to query ECU fault memory via K-Line (0x18).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(14.dp))
        OutlinedButton(onClick = onReadDtcs) {
            Text("Query ECU Fault Memory")
        }
    }
}

@Composable
private fun DtcDetailCard(
    dtc: DtcEntry,
    isReferenceOnly: Boolean = false
) {
    val ydtColors = LocalYdtColors.current
    var expanded by remember { mutableStateOf(!isReferenceOnly) }

    val badgeColor = when {
        isReferenceOnly -> MaterialTheme.colorScheme.primary
        dtc.isActive -> ydtColors.faultRed
        else -> ydtColors.warnAmber
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeColor
                ) {
                    Text(
                        text = dtc.yamahaCode,
                        style = MonoTelemetryStyle.copy(fontSize = 18.sp, color = Color.White),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = dtc.title,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    Text(
                        text = "${dtc.obdCode} • ${dtc.component}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!isReferenceOnly) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (dtc.isActive) ydtColors.faultContainer else ydtColors.warnContainer
                    ) {
                        Text(
                            text = if (dtc.isActive) "ACTIVE" else "HISTORY",
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    Text(
                        text = dtc.symptom,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Workshop Check Steps:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    dtc.inspectionSteps.forEachIndexed { idx, step ->
                        Text(
                            text = "${idx + 1}. $step",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FreezeCell(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MonoTelemetryStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold))
    }
}
