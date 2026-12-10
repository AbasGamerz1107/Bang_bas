package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ftdi.FtdiConnectionState
import com.example.ui.theme.LocalYdtColors
import com.example.ui.theme.MonoTelemetryStyle
import com.example.viewmodel.YdtUiState

private enum class PendingEcuEraseAction {
    NONE,
    ERASE_O2_LEARNING,
    ERASE_ISC_CORRECTION
}

@Composable
fun AdjustScreen(
    uiState: YdtUiState,
    connectionState: FtdiConnectionState,
    onAdjustCo: (Int, Int) -> Unit,
    onResetCo: (Int) -> Unit,
    onWriteCoToEcu: () -> Unit,
    onRunEcuReset: (String, ByteArray) -> Unit,
    onEraseO2Learning: () -> Unit,
    onEraseIscCorrection: () -> Unit
) {
    val ydtColors = LocalYdtColors.current
    val canWrite = connectionState == FtdiConnectionState.CONNECTED || uiState.isBenchDemo
    var pendingEraseAction by remember { mutableStateOf(PendingEcuEraseAction.NONE) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Classic Yamaha YDT CO Adjustment Panel
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "CO Adjustment (Idle Fuel Trim)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${uiState.selectedModel.name} • ${uiState.selectedModel.cylinders} Cylinder(s) • Range -128 to +127",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    uiState.coTrims.forEach { trim ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Cylinder #${trim.cylinderIndex}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = if (trim.value > 0) "+${trim.value}" else "${trim.value}",
                                        style = MonoTelemetryStyle.copy(
                                            fontSize = 24.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = { onAdjustCo(trim.cylinderIndex, -10) },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("-10") }
                                    FilledTonalButton(
                                        onClick = { onAdjustCo(trim.cylinderIndex, -1) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.Remove, contentDescription = "Decrease CO", modifier = Modifier.size(16.dp))
                                    }
                                    OutlinedButton(
                                        onClick = { onResetCo(trim.cylinderIndex) },
                                        modifier = Modifier.weight(0.9f)
                                    ) { Text("0") }
                                    FilledTonalButton(
                                        onClick = { onAdjustCo(trim.cylinderIndex, 1) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = "Increase CO", modifier = Modifier.size(16.dp))
                                    }
                                    OutlinedButton(
                                        onClick = { onAdjustCo(trim.cylinderIndex, 10) },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("+10") }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = onWriteCoToEcu,
                        enabled = canWrite,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("write_co_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Write CO Adjustment to ECU EEPROM")
                    }

                    uiState.coWriteStatus?.let { msg ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = null,
                                tint = ydtColors.okGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = ydtColors.okGreen
                            )
                        }
                    }
                }
            }
        }

        // 2. Penghapusan Data Pembelajaran Umpan Balik O2 (O2 Feedback Learning Erasure)
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Filled.Sensors,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Pembelajaran Umpan Balik O2",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "O2 FB RESET",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = "Menghapus data pembelajaran umpan balik sensor O2 (O2 Feedback Learning Value) yang tersimpan di ECU setelah pembersihan injektor, ganti sensor O2, atau servis sistem bahan bakar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val o2Pct = uiState.o2FeedbackLearningPct
                    val o2Factor = uiState.o2FeedbackFactor
                    val o2Volt = uiState.sensors.firstOrNull { it.id == "o2_v" }?.formattedValue ?: "--"
                    val injMs = uiState.sensors.firstOrNull { it.id == "inj_ms" }?.formattedValue ?: "--"

                    val o2PctText = o2Pct?.let {
                        val sign = if (it > 0f) "+" else ""
                        "$sign${"%.1f".format(it)} %"
                    } ?: "--"
                    val o2FactorText = o2Factor?.let { "%.3f".format(it) } ?: "--"
                    val o2ValueColor = when {
                        o2Pct == null -> MaterialTheme.colorScheme.onSurfaceVariant
                        kotlin.math.abs(o2Pct) < 0.1f -> ydtColors.okGreen
                        kotlin.math.abs(o2Pct) > 10f -> ydtColors.warnAmber
                        else -> MaterialTheme.colorScheme.primary
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LearningValueTile(
                                    label = "NILAI PEMBELAJARAN O2",
                                    value = o2PctText,
                                    valueColor = o2ValueColor,
                                    modifier = Modifier.weight(1f)
                                )
                                LearningValueTile(
                                    label = "FAKTOR KOREKSI (λ)",
                                    value = o2FactorText,
                                    valueColor = o2ValueColor,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LearningValueTile(
                                    label = "SENSOR O2 (d:24)",
                                    value = if (o2Volt == "--") "--" else "$o2Volt V",
                                    valueColor = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                LearningValueTile(
                                    label = "DURASI INJEKSI (d:36)",
                                    value = if (injMs == "--") "--" else "$injMs ms",
                                    valueColor = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { pendingEraseAction = PendingEcuEraseAction.ERASE_O2_LEARNING },
                        enabled = canWrite,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("erase_o2_learning_button")
                    ) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Hapus Data Pembelajaran Umpan Balik O2")
                    }

                    uiState.o2LearningEraseStatus?.let { status ->
                        val isError = status.startsWith("Gagal") || status.startsWith("Tidak")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isError) Icons.Filled.Info else Icons.Filled.Check,
                                contentDescription = null,
                                tint = if (isError) ydtColors.faultRed else ydtColors.okGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = status,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isError) ydtColors.faultRed else ydtColors.okGreen
                            )
                        }
                    }
                }
            }
        }

        // 3. Penghapusan Koreksi ISC (Khusus Motor yang Sudah Memiliki ISC)
        item {
            val hasIsc = uiState.selectedModel.hasIsc
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (hasIsc) MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Filled.Air,
                                contentDescription = null,
                                tint = if (hasIsc) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Penghapusan Koreksi ISC",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (hasIsc) ydtColors.okContainer else ydtColors.warnContainer
                        ) {
                            Text(
                                text = if (hasIsc) "ISC EQUIPPED" else "NON-ISC",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hasIsc) ydtColors.okGreen else ydtColors.warnAmber,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = if (hasIsc) {
                            "Khusus motor dengan katup ISC (${uiState.selectedModel.name}). Menghapus nilai koreksi/adaptasi langkah ISC di ECU setelah pembersihan throttle body atau penggantian unit ISC."
                        } else {
                            "Model ${uiState.selectedModel.name} tidak dilengkapi katup ISC (menggunakan setelan sekrup langsam manual). Penghapusan koreksi ISC dinonaktifkan."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val iscCorr = uiState.iscCorrectionSteps
                    val iscOpening = uiState.sensors.firstOrNull { it.id == "isc_step" }?.formattedValue ?: "--"
                    val rpmVal = uiState.sensors.firstOrNull { it.id == "rpm" }?.formattedValue ?: "--"
                    val ectVal = uiState.sensors.firstOrNull { it.id == "ect" }?.formattedValue ?: "--"

                    val iscCorrText = when {
                        !hasIsc -> "N/A (Non-ISC)"
                        iscCorr == null -> "--"
                        iscCorr > 0 -> "+$iscCorr step"
                        else -> "$iscCorr step"
                    }
                    val iscValueColor = when {
                        !hasIsc || iscCorr == null -> MaterialTheme.colorScheme.onSurfaceVariant
                        iscCorr == 0 -> ydtColors.okGreen
                        kotlin.math.abs(iscCorr) > 20 -> ydtColors.warnAmber
                        else -> MaterialTheme.colorScheme.primary
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LearningValueTile(
                                    label = "NILAI KOREKSI ISC",
                                    value = iscCorrText,
                                    valueColor = iscValueColor,
                                    modifier = Modifier.weight(1f)
                                )
                                LearningValueTile(
                                    label = "BUKAAN ISC (d:54)",
                                    value = if (!hasIsc) "N/A" else if (iscOpening == "--") "--" else "$iscOpening step",
                                    valueColor = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LearningValueTile(
                                    label = "PUTARAN MESIN",
                                    value = if (rpmVal == "--") "--" else "$rpmVal rpm",
                                    valueColor = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                LearningValueTile(
                                    label = "SUHU MESIN (d:06)",
                                    value = if (ectVal == "--") "--" else "$ectVal °C",
                                    valueColor = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    FilledTonalButton(
                        onClick = { pendingEraseAction = PendingEcuEraseAction.ERASE_ISC_CORRECTION },
                        enabled = canWrite && hasIsc,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("erase_isc_correction_button")
                    ) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (hasIsc) "Hapus Koreksi ISC (Reset ISC Learning)"
                            else "Hapus Koreksi ISC (Hanya Motor Ber-ISC)"
                        )
                    }

                    uiState.iscCorrectionEraseStatus?.let { status ->
                        val isError = status.startsWith("Gagal") || status.startsWith("Tidak") || status.contains("tidak memiliki")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isError) Icons.Filled.Info else Icons.Filled.Check,
                                contentDescription = null,
                                tint = if (isError) ydtColors.faultRed else ydtColors.okGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = status,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isError) ydtColors.faultRed else ydtColors.okGreen
                            )
                        }
                    }
                }
            }
        }

        // 4. Reset TPS Zero Position
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Kalibrasi Sensor Throttle (TPS)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Reset posisi nol bukaan gas tertutup (FID d:01) setelah penggantian sensor TPS atau throttle body.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            onRunEcuReset("TPS Closed-Throttle Zero Reset", byteArrayOf(0x31, 0x02, 0x00))
                        },
                        enabled = canWrite,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reset_tps_button")
                    ) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset Posisi Nol TPS (FID d:01)")
                    }
                }
            }
        }

        // 5. ECU Identification & Operating History
        item {
            val ecu = uiState.ecuInfo
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Memory,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ECU Identification & History", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    EcuInfoRow("Model / ECU Code", ecu?.modelCode ?: uiState.selectedModel.ecuCode)
                    EcuInfoRow("Sistem Idle", if (uiState.selectedModel.hasIsc) "ISC Valve (Elektronik)" else "Sekrup Manual (Non-ISC)")
                    EcuInfoRow("ECU Part Number", ecu?.ecuPartNumber ?: "--")
                    EcuInfoRow("Hardware / Protocol", ecu?.hardwareVersion ?: uiState.selectedModel.protocol.displayName)
                    EcuInfoRow("Software Version", ecu?.softwareVersion ?: "--")
                    EcuInfoRow("VIN / Serial", ecu?.serialOrVin ?: "--")
                    EcuInfoRow("Engine Run Hours", ecu?.engineRunHours ?: "--")
                    EcuInfoRow("Peak RPM Recorded", ecu?.maxRpmHistory ?: "--")
                    EcuInfoRow("Overheat Events", ecu?.overheatEvents ?: "--")
                    EcuInfoRow("Immobilizer", ecu?.immobilizerStatus ?: "--")
                }
            }
        }
    }

    // YDT Safety Confirmation Dialog for O2 Learning & ISC Correction Erasure
    if (pendingEraseAction != PendingEcuEraseAction.NONE) {
        val isO2 = pendingEraseAction == PendingEcuEraseAction.ERASE_O2_LEARNING
        AlertDialog(
            onDismissRequest = { pendingEraseAction = PendingEcuEraseAction.NONE },
            title = {
                Text(
                    if (isO2) "Hapus Data Pembelajaran Umpan Balik O2?"
                    else "Hapus Koreksi ISC (${uiState.selectedModel.name})?"
                )
            },
            text = {
                Text(
                    if (isO2) {
                        "Pastikan Kunci Kontak ON dan Mesin MATI (0 RPM). Semua nilai pembelajaran umpan balik sensor O2 di ECU akan dihapus dan kembali ke setelan pabrik."
                    } else {
                        "Pastikan Kunci Kontak ON dan Mesin MATI (0 RPM). Nilai koreksi langkah ISC di ECU akan dihapus. Setelah selesai, nyalakan mesin tanpa memutar gas selama 5 menit agar ECU mempelajari ulang posisi idle ISC."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val action = pendingEraseAction
                        pendingEraseAction = PendingEcuEraseAction.NONE
                        if (action == PendingEcuEraseAction.ERASE_O2_LEARNING) {
                            onEraseO2Learning()
                        } else {
                            onEraseIscCorrection()
                        }
                    }
                ) {
                    Text("Ya, Hapus Sekarang")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingEraseAction = PendingEcuEraseAction.NONE }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun LearningValueTile(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MonoTelemetryStyle.copy(fontSize = 16.sp, color = valueColor)
            )
        }
    }
}

@Composable
private fun EcuInfoRow(label: String, value: String) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MonoTelemetryStyle.copy(fontSize = 13.sp))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    }
}
