package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ftdi.FtdiConnectionState
import com.example.ftdi.FtdiDeviceDescriptor
import com.example.protocol.YamahaBikeModel
import com.example.protocol.YamahaModels
import com.example.ui.theme.LocalYdtColors

@Composable
fun ModelSelectorDialog(
    selectedModel: YamahaBikeModel,
    onSelectModel: (YamahaBikeModel) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Yamaha Model & ECU") },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(YamahaModels.catalog, key = { it.id }) { model ->
                    val isSelected = model.id == selectedModel.id
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectModel(model)
                                onDismiss()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.TwoWheeler,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(model.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${model.ecuCode} • ${if (model.hasIsc) "ISC" else "Manual Idle"} • ${model.protocol.defaultBaud} bps",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickUsbConnectionSheet(
    detectedDevices: List<FtdiDeviceDescriptor>,
    connectionState: FtdiConnectionState,
    isBenchDemo: Boolean,
    baudRate: Int,
    onRefreshUsb: () -> Unit,
    onConnectFtdi: (FtdiDeviceDescriptor) -> Unit,
    onDisconnectAll: () -> Unit,
    onEnableBenchDemo: () -> Unit,
    onOpenFullUsbTab: () -> Unit,
    onDismiss: () -> Unit
) {
    val ydtColors = LocalYdtColors.current

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("FTDI USB-to-K-Line Connection", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Baud Rate: $baudRate bps • Target: Yamaha FI ECU",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (detectedDevices.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("No FTDI USB cable detected", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Plug in an FT232R / FT231X adapter via USB-C OTG, then tap Scan USB.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                detectedDevices.forEach { dev ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(dev.chipName, style = MaterialTheme.typography.titleSmall)
                                Text(dev.deviceName, style = MaterialTheme.typography.bodySmall)
                            }
                            if (connectionState == FtdiConnectionState.CONNECTED) {
                                OutlinedButton(onClick = {
                                    onDisconnectAll()
                                    onDismiss()
                                }) { Text("Disconnect") }
                            } else {
                                Button(onClick = {
                                    onConnectFtdi(dev)
                                    onDismiss()
                                }) {
                                    Icon(Icons.Filled.Usb, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Connect")
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onRefreshUsb,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Scan USB")
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenFullUsbTab()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Port Settings")
                }
            }

            if (isBenchDemo) {
                OutlinedButton(
                    onClick = {
                        onDisconnectAll()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("sheet_disable_bench_button")
                ) {
                    Text("Stop Bench Simulator")
                }
            } else {
                Button(
                    onClick = {
                        onEnableBenchDemo()
                        onDismiss()
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = ydtColors.warnAmber
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("sheet_enable_bench_button")
                ) {
                    Icon(Icons.Filled.Science, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Enable Bench Simulator (Preview Without Bike)")
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
