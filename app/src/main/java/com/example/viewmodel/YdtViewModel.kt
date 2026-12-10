package com.example.viewmodel

import android.app.Application
import android.hardware.usb.UsbDevice
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DiagnosticLogRepository
import com.example.data.DiagnosticSessionEntity
import com.example.data.YdtDatabase
import com.example.ftdi.FtdiConnectionState
import com.example.ftdi.FtdiDeviceDescriptor
import com.example.ftdi.FtdiUsbDriver
import com.example.protocol.ActuatorItem
import com.example.protocol.CylinderCoTrim
import com.example.protocol.DtcEntry
import com.example.protocol.EcuInfo
import com.example.protocol.FreezeFrameData
import com.example.protocol.GraphSamplePoint
import com.example.protocol.HexDirection
import com.example.protocol.HexFrameLog
import com.example.protocol.SensorChannel
import com.example.protocol.YamahaBikeModel
import com.example.protocol.YamahaDtcCatalog
import com.example.protocol.YamahaModels
import com.example.protocol.YamahaProtocolEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class KLineInitMode(val label: String) {
    FAST_INIT("Fast Init (25ms)"),
    FIVE_BAUD("5-Baud Init (0x33)"),
    DIRECT_POLL("Direct Poll")
}

data class YdtUiState(
    val selectedModel: YamahaBikeModel = YamahaModels.catalog.first(),
    val baudRate: Int = 10400,
    val initMode: KLineInitMode = KLineInitMode.FAST_INIT,
    val isBenchDemo: Boolean = false,
    val benchThrottlePct: Float = 0f,
    val isPollingPaused: Boolean = false,
    val isDarkTheme: Boolean = false,
    val txPulse: Boolean = false,
    val rxPulse: Boolean = false,
    val sensors: List<SensorChannel> = YamahaProtocolEngine.createEmptySensors(),
    val graphSamples: List<GraphSamplePoint> = emptyList(),
    val dtcs: List<DtcEntry> = emptyList(),
    val ecuInfo: EcuInfo? = null,
    val actuators: List<ActuatorItem> = YamahaDtcCatalog.defaultActuators,
    val runningActuatorId: String? = null,
    val actuatorFeedback: String? = null,
    val coTrims: List<CylinderCoTrim> = listOf(CylinderCoTrim(1, 0)),
    val coWriteStatus: String? = null,
    val o2FeedbackLearningPct: Float? = null,
    val o2FeedbackFactor: Float? = null,
    val o2LearningEraseStatus: String? = null,
    val iscCorrectionSteps: Int? = null,
    val iscCorrectionEraseStatus: String? = null,
    val hexLogs: List<HexFrameLog> = emptyList(),
    val isRecording: Boolean = false,
    val recordedSampleCount: Int = 0,
    val statusMessage: String = "Plug FTDI USB OTG cable & turn Ignition ON"
)

class YdtViewModel(application: Application) : AndroidViewModel(application) {

    private val ftdiDriver = FtdiUsbDriver(application)
    private val repository = DiagnosticLogRepository(
        YdtDatabase.getInstance(application).diagnosticDao()
    )

    val detectedDevices: StateFlow<List<FtdiDeviceDescriptor>> = ftdiDriver.detectedDevices
    val connectionState: StateFlow<FtdiConnectionState> = ftdiDriver.connectionState
    val connectedChipLabel: StateFlow<String?> = ftdiDriver.connectedChipLabel
    val dtrEnabled: StateFlow<Boolean> = ftdiDriver.dtrEnabled
    val rtsEnabled: StateFlow<Boolean> = ftdiDriver.rtsEnabled

    val savedSessions: StateFlow<List<DiagnosticSessionEntity>> = repository.sessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(YdtUiState())
    val uiState: StateFlow<YdtUiState> = _uiState.asStateFlow()

    private var pollingJob: Job? = null
    private var tickCounter = 0
    private var hexLogCounter = 0L

    private var recordStartTimeMs = 0L
    private val recordedRows = mutableListOf<String>()
    private var recordPeakRpm = 0
    private var recordMaxTemp = 0f

    private val timeFmt = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

    init {
        ftdiDriver.registerReceiver()
        addHexLog(HexDirection.INFO, "--", "YDT Scanner initialized. Waiting for FTDI USB (VID 0x0403).")
    }

    override fun onCleared() {
        super.onCleared()
        pollingJob?.cancel()
        ftdiDriver.close()
        ftdiDriver.unregisterReceiver()
    }

    fun refreshUsbDevices() {
        val list = ftdiDriver.refreshDevices()
        addHexLog(
            HexDirection.INFO,
            "--",
            "USB Scan: found ${list.size} FTDI adapter(s)."
        )
    }

    fun selectBikeModel(model: YamahaBikeModel) {
        val trims = (1..model.cylinders).map { CylinderCoTrim(it, 0) }
        _uiState.update {
            it.copy(
                selectedModel = model,
                baudRate = model.protocol.defaultBaud,
                coTrims = trims,
                o2LearningEraseStatus = null,
                iscCorrectionEraseStatus = null,
                iscCorrectionSteps = when {
                    !model.hasIsc -> null
                    it.isBenchDemo -> 12
                    else -> it.iscCorrectionSteps
                },
                statusMessage = "Selected ${model.name} (${model.protocol.displayName})"
            )
        }
        if (connectionState.value == FtdiConnectionState.CONNECTED) {
            ftdiDriver.setBaudRate(model.protocol.defaultBaud)
        }
        addHexLog(
            HexDirection.INFO,
            "--",
            "Profile set: ${model.name} | Baud ${model.protocol.defaultBaud} | ${model.dlcType.label}"
        )
    }

    fun setBaudRate(baud: Int) {
        _uiState.update { it.copy(baudRate = baud) }
        if (connectionState.value == FtdiConnectionState.CONNECTED) {
            ftdiDriver.setBaudRate(baud)
        }
        addHexLog(HexDirection.INFO, "--", "FTDI Baud rate set to $baud bps")
    }

    fun setInitMode(mode: KLineInitMode) {
        _uiState.update { it.copy(initMode = mode) }
    }

    fun toggleTheme() {
        _uiState.update { it.copy(isDarkTheme = !it.isDarkTheme) }
    }

    fun toggleDtr() {
        ftdiDriver.setDtrRts(!dtrEnabled.value, rtsEnabled.value)
    }

    fun toggleRts() {
        ftdiDriver.setDtrRts(dtrEnabled.value, !rtsEnabled.value)
    }

    fun togglePollingPause() {
        _uiState.update { it.copy(isPollingPaused = !it.isPollingPaused) }
    }

    fun setBenchThrottle(pct: Float) {
        _uiState.update { it.copy(benchThrottlePct = pct.coerceIn(0f, 100f)) }
    }

    fun toggleSensorForGraph(sensorId: String) {
        _uiState.update { state ->
            val currentSelected = state.sensors.count { it.isSelectedForGraph }
            val updated = state.sensors.map { ch ->
                if (ch.id == sensorId) {
                    if (ch.isSelectedForGraph) {
                        ch.copy(isSelectedForGraph = false)
                    } else if (currentSelected < 4) {
                        ch.copy(isSelectedForGraph = true)
                    } else {
                        ch
                    }
                } else ch
            }
            state.copy(sensors = updated)
        }
    }

    fun resetMinMax() {
        _uiState.update { state ->
            state.copy(
                sensors = state.sensors.map { it.copy(minRecorded = null, maxRecorded = null) },
                graphSamples = emptyList()
            )
        }
    }

    fun connectToFtdiDevice(device: UsbDevice) {
        if (_uiState.value.isBenchDemo) {
            disableBenchDemo()
        }
        ftdiDriver.requestPermission(device) { grantedDevice, granted ->
            if (!granted) {
                addHexLog(HexDirection.ERR, "--", "USB permission denied for ${grantedDevice.deviceName}")
                _uiState.update { it.copy(statusMessage = "USB permission denied") }
                return@requestPermission
            }
            viewModelScope.launch {
                val baud = _uiState.value.baudRate
                val result = ftdiDriver.open(grantedDevice, baud)
                result.onSuccess { chip ->
                    addHexLog(HexDirection.INFO, "--", "FTDI Opened: $chip @ $baud bps")
                    performKLineHandshakeAndPoll()
                }.onFailure { err ->
                    addHexLog(HexDirection.ERR, "--", "FTDI Open Failed: ${err.message}")
                    _uiState.update { it.copy(statusMessage = "FTDI error: ${err.message}") }
                }
            }
        }
    }

    fun disconnectAll() {
        pollingJob?.cancel()
        pollingJob = null
        if (_uiState.value.isRecording) {
            stopAndSaveRecording()
        }
        ftdiDriver.close()
        _uiState.update {
            it.copy(
                isBenchDemo = false,
                sensors = YamahaProtocolEngine.createEmptySensors(),
                graphSamples = emptyList(),
                ecuInfo = null,
                dtcs = emptyList(),
                o2FeedbackLearningPct = null,
                o2FeedbackFactor = null,
                iscCorrectionSteps = null,
                o2LearningEraseStatus = null,
                iscCorrectionEraseStatus = null,
                statusMessage = "Disconnected"
            )
        }
        addHexLog(HexDirection.INFO, "--", "Diagnostic session closed.")
    }

    fun enableBenchDemo() {
        pollingJob?.cancel()
        ftdiDriver.close()
        val model = _uiState.value.selectedModel
        val nowTime = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        val sampleDtcs = listOf(
            YamahaDtcCatalog.dtcMap.getValue("15").let { def ->
                DtcEntry(
                    yamahaCode = def.yamahaCode,
                    obdCode = def.obdCode,
                    title = def.title,
                    component = def.component,
                    symptom = def.symptom,
                    inspectionSteps = def.inspectionSteps,
                    isActive = true,
                    detectedAt = nowTime,
                    freezeFrame = FreezeFrameData(
                        rpm = 3420,
                        tpsDeg = 12.0f,
                        iapKpa = 46.5f,
                        ectC = 86.2f,
                        batteryV = 13.9f,
                        speedKmh = 38
                    )
                )
            },
            YamahaDtcCatalog.dtcMap.getValue("46").let { def ->
                DtcEntry(
                    yamahaCode = def.yamahaCode,
                    obdCode = def.obdCode,
                    title = def.title,
                    component = def.component,
                    symptom = def.symptom,
                    inspectionSteps = def.inspectionSteps,
                    isActive = false,
                    detectedAt = "Stored History",
                    freezeFrame = FreezeFrameData(
                        rpm = 1490,
                        tpsDeg = 16.0f,
                        iapKpa = 33.0f,
                        ectC = 79.4f,
                        batteryV = 11.4f,
                        speedKmh = 0
                    )
                )
            }
        )

        _uiState.update {
            it.copy(
                isBenchDemo = true,
                isPollingPaused = false,
                dtcs = sampleDtcs,
                ecuInfo = EcuInfo(
                    modelCode = model.ecuCode,
                    ecuPartNumber = "${model.ecuCode}-00-00",
                    hardwareVersion = "YEC-HW-3.2",
                    softwareVersion = "YDT-FI-v4.08",
                    serialOrVin = "MH3SG5620PK004819",
                    engineRunHours = "142h 38m",
                    maxRpmHistory = "${model.redlineRpm - 350} RPM",
                    overheatEvents = "0 events",
                    immobilizerStatus = "Unarmed / OK"
                ),
                statusMessage = "Bench Simulator Active (${model.name})",
                o2FeedbackLearningPct = 6.4f,
                o2FeedbackFactor = 1.064f,
                iscCorrectionSteps = if (model.hasIsc) 12 else null,
                o2LearningEraseStatus = null,
                iscCorrectionEraseStatus = null
            )
        }
        addHexLog(HexDirection.INFO, "--", "Bench Simulator started for ${model.name} (no FTDI hardware)")

        pollingJob = viewModelScope.launch {
            while (isActive) {
                if (!_uiState.value.isPollingPaused) {
                    tickCounter++
                    val currentState = _uiState.value
                    val txFrame = YamahaProtocolEngine.FRAME_READ_LIVE_DATA
                    pulseTx()
                    val (values, rxFrame) = YamahaProtocolEngine.generateBenchTelemetryTick(
                        tickIndex = tickCounter,
                        throttleInputPct = currentState.benchThrottlePct,
                        model = currentState.selectedModel,
                        o2LearningPct = currentState.o2FeedbackLearningPct ?: 6.4f,
                        iscCorrectionSteps = currentState.iscCorrectionSteps ?: 12
                    )
                    pulseRx()
                    if (tickCounter % 8 == 1) {
                        addHexLog(HexDirection.TX, YamahaProtocolEngine.formatHex(txFrame), "Read Live Data (0x21 0x01)")
                        addHexLog(HexDirection.RX, YamahaProtocolEngine.formatHex(rxFrame), "ECU Telemetry Payload")
                    }
                    applyTelemetrySnapshot(values)
                }
                delay(180L)
            }
        }
    }

    fun disableBenchDemo() {
        disconnectAll()
    }

    private fun performKLineHandshakeAndPoll() {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            val mode = _uiState.value.initMode
            _uiState.update { it.copy(statusMessage = "Running ${mode.label}…") }

            when (mode) {
                KLineInitMode.FAST_INIT -> {
                    addHexLog(HexDirection.INFO, "--", "K-Line Fast Init: 25ms LOW / 25ms HIGH")
                    ftdiDriver.performKLineFastInit()
                }
                KLineInitMode.FIVE_BAUD -> {
                    addHexLog(HexDirection.INFO, "--", "K-Line 5-Baud Init: 0x33 @ 5 bps")
                    ftdiDriver.performKLineFiveBaudInit(0x33)
                }
                KLineInitMode.DIRECT_POLL -> {
                    addHexLog(HexDirection.INFO, "--", "Direct K-Line polling (skipping wakeup pulse)")
                }
            }

            // Send StartCommunication + StartDiagnosticSession
            val startFrame = YamahaProtocolEngine.FRAME_FAST_INIT_START_COMM
            pulseTx()
            addHexLog(HexDirection.TX, YamahaProtocolEngine.formatHex(startFrame), "StartCommunication (0x81)")
            val startResp = ftdiDriver.transactKLine(startFrame, responseTimeoutMs = 260)
            if (startResp.isNotEmpty()) {
                pulseRx()
                addHexLog(HexDirection.RX, YamahaProtocolEngine.formatHex(startResp), "ECU Wakeup Ack")
                _uiState.update {
                    val m = it.selectedModel
                    it.copy(
                        statusMessage = "ECU Connected via FTDI K-Line",
                        ecuInfo = EcuInfo(
                            modelCode = m.ecuCode,
                            ecuPartNumber = "${m.ecuCode} (Live)",
                            hardwareVersion = "K-Line ISO14230",
                            softwareVersion = "Detected",
                            serialOrVin = "Connected via FTDI",
                            engineRunHours = "--",
                            maxRpmHistory = "--",
                            overheatEvents = "--",
                            immobilizerStatus = "Active Link"
                        )
                    )
                }
            } else {
                addHexLog(HexDirection.ERR, "--", "No ECU reply to 0x81 (check Ignition ON, K-Line wiring, or baud rate)")
                _uiState.update {
                    it.copy(statusMessage = "FTDI Open • Waiting for ECU K-Line reply…")
                }
            }

            // Continuous K-Line polling loop
            var consecutiveNoReply = 0
            while (isActive && connectionState.value == FtdiConnectionState.CONNECTED) {
                if (!_uiState.value.isPollingPaused) {
                    val req = YamahaProtocolEngine.FRAME_READ_LIVE_DATA
                    pulseTx()
                    val rx = ftdiDriver.transactKLine(req, responseTimeoutMs = 220)
                    if (rx.isNotEmpty()) {
                        pulseRx()
                        consecutiveNoReply = 0
                        val parsed = YamahaProtocolEngine.parseKwpLiveTelemetry(rx)
                        if (parsed != null) {
                            applyTelemetrySnapshot(parsed)
                            _uiState.update { it.copy(statusMessage = "ECU Streaming Live Data") }
                        } else {
                            addHexLog(HexDirection.RX, YamahaProtocolEngine.formatHex(rx), "Raw ECU Frame")
                        }
                    } else {
                        consecutiveNoReply++
                        if (consecutiveNoReply % 10 == 1) {
                            addHexLog(HexDirection.TX, YamahaProtocolEngine.formatHex(req), "Poll Live Data (no reply)")
                        }
                    }
                }
                delay(180L)
            }
        }
    }

    private fun applyTelemetrySnapshot(values: Map<String, Float>) {
        val now = System.currentTimeMillis()
        _uiState.update { state ->
            val updatedSensors = state.sensors.map { ch ->
                val v = values[ch.id]
                if (v != null) {
                    val formatted = when {
                        ch.isSwitchBinary -> if (v >= 0.5f) "ON" else "OFF"
                        ch.id == "rpm" || ch.id == "iap" || ch.id == "isc_step" || ch.id == "speed" ->
                            v.roundToInt().toString()
                        ch.id == "tps_v" || ch.id == "o2_v" || ch.id == "inj_ms" || ch.id == "lean_v" ->
                            "%.2f".format(Locale.US, v)
                        else -> "%.1f".format(Locale.US, v)
                    }
                    val newMin = ch.minRecorded?.let { minOf(it, v) } ?: v
                    val newMax = ch.maxRecorded?.let { maxOf(it, v) } ?: v
                    ch.copy(
                        currentValue = v,
                        formattedValue = formatted,
                        minRecorded = newMin,
                        maxRecorded = newMax
                    )
                } else ch
            }

            val updatedSamples = (state.graphSamples + GraphSamplePoint(now, values)).takeLast(90)
            val o2Pct = values["o2_learn_pct"] ?: state.o2FeedbackLearningPct
            val o2Factor = o2Pct?.let { 1f + (it / 100f) } ?: state.o2FeedbackFactor
            val iscCorr = if (state.selectedModel.hasIsc) {
                values["isc_corr_step"]?.roundToInt() ?: state.iscCorrectionSteps
            } else {
                null
            }
            state.copy(
                sensors = updatedSensors,
                graphSamples = updatedSamples,
                o2FeedbackLearningPct = o2Pct,
                o2FeedbackFactor = o2Factor,
                iscCorrectionSteps = iscCorr
            )
        }

        if (_uiState.value.isRecording) {
            val rpm = (values["rpm"] ?: 0f).roundToInt()
            val ect = values["ect"] ?: 0f
            if (rpm > recordPeakRpm) recordPeakRpm = rpm
            if (ect > recordMaxTemp) recordMaxTemp = ect
            val elapsed = (now - recordStartTimeMs) / 1000.0
            val row = listOf(
                "%.2f".format(Locale.US, elapsed),
                rpm.toString(),
                "%.1f".format(Locale.US, values["tps_deg"] ?: 0f),
                "%.1f".format(Locale.US, values["iap"] ?: 0f),
                "%.1f".format(Locale.US, ect),
                "%.1f".format(Locale.US, values["iat"] ?: 0f),
                "%.2f".format(Locale.US, values["batt_v"] ?: 0f),
                "%.2f".format(Locale.US, values["o2_v"] ?: 0f),
                "%.2f".format(Locale.US, values["inj_ms"] ?: 0f),
                "%.1f".format(Locale.US, values["ign_adv"] ?: 0f),
                "%.0f".format(Locale.US, values["isc_step"] ?: 0f),
                "%.0f".format(Locale.US, values["speed"] ?: 0f)
            ).joinToString(",")
            recordedRows.add(row)
            _uiState.update { it.copy(recordedSampleCount = recordedRows.size) }
        }
    }

    fun readDtcs() {
        viewModelScope.launch {
            val frame = YamahaProtocolEngine.FRAME_READ_DTC
            pulseTx()
            addHexLog(HexDirection.TX, YamahaProtocolEngine.formatHex(frame), "Read DTCs (0x18)")
            if (_uiState.value.isBenchDemo) {
                pulseRx()
                addHexLog(HexDirection.RX, "86 F1 11 58 02 01 15 09 05 46 04", "2 DTCs returned (Bench)")
                _uiState.update { it.copy(statusMessage = "Read ${_uiState.value.dtcs.size} fault code(s)") }
            } else if (connectionState.value == FtdiConnectionState.CONNECTED) {
                val rx = ftdiDriver.transactKLine(frame, responseTimeoutMs = 300)
                if (rx.isNotEmpty()) {
                    pulseRx()
                    addHexLog(HexDirection.RX, YamahaProtocolEngine.formatHex(rx), "DTC Response")
                    val nowStr = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
                    val parsed = YamahaProtocolEngine.parseKwpDtcResponse(rx, nowStr)
                    _uiState.update {
                        it.copy(
                            dtcs = parsed,
                            statusMessage = if (parsed.isEmpty()) "No DTCs stored in ECU" else "Found ${parsed.size} DTC(s)"
                        )
                    }
                } else {
                    addHexLog(HexDirection.ERR, "--", "No DTC reply from ECU")
                    _uiState.update { it.copy(statusMessage = "ECU did not reply to Read DTC") }
                }
            } else {
                _uiState.update { it.copy(statusMessage = "Connect FTDI or enable Bench Simulator first") }
            }
        }
    }

    fun clearDtcs() {
        viewModelScope.launch {
            val frame = YamahaProtocolEngine.FRAME_CLEAR_DTC
            pulseTx()
            addHexLog(HexDirection.TX, YamahaProtocolEngine.formatHex(frame), "Clear All DTCs (0x14)")
            if (_uiState.value.isBenchDemo) {
                pulseRx()
                addHexLog(HexDirection.RX, "83 F1 11 54 FF 00 D8", "Positive Response: DTCs Erased")
                _uiState.update {
                    it.copy(
                        dtcs = emptyList(),
                        statusMessage = "All fault codes erased from ECU memory"
                    )
                }
            } else if (connectionState.value == FtdiConnectionState.CONNECTED) {
                val rx = ftdiDriver.transactKLine(frame, responseTimeoutMs = 350)
                if (rx.isNotEmpty()) {
                    pulseRx()
                    addHexLog(HexDirection.RX, YamahaProtocolEngine.formatHex(rx), "Clear DTC Ack")
                    _uiState.update {
                        it.copy(
                            dtcs = emptyList(),
                            statusMessage = "Clear DTC command sent & acknowledged"
                        )
                    }
                } else {
                    addHexLog(HexDirection.ERR, "--", "No Clear DTC response from ECU")
                }
            }
        }
    }

    fun runActuatorTest(actuator: ActuatorItem) {
        if (_uiState.value.runningActuatorId != null) return
        val currentRpm = _uiState.value.sensors.firstOrNull { it.id == "rpm" }?.currentValue ?: 0f
        if (currentRpm > 350f) {
            _uiState.update {
                it.copy(actuatorFeedback = "Safety Lock: Turn engine OFF (0 RPM) before running ${actuator.name}!")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    runningActuatorId = actuator.id,
                    actuatorFeedback = "Actuating ${actuator.name} (${actuator.diagCode})…"
                )
            }
            val frame = YamahaProtocolEngine.buildActuatorFrame(actuator.id)
            pulseTx()
            addHexLog(HexDirection.TX, YamahaProtocolEngine.formatHex(frame), "Actuator ${actuator.diagCode}: ${actuator.name}")

            if (connectionState.value == FtdiConnectionState.CONNECTED) {
                val rx = ftdiDriver.transactKLine(frame, responseTimeoutMs = 400)
                if (rx.isNotEmpty()) {
                    pulseRx()
                    addHexLog(HexDirection.RX, YamahaProtocolEngine.formatHex(rx), "Actuator Ack")
                }
            } else if (_uiState.value.isBenchDemo) {
                delay(300L)
                pulseRx()
                addHexLog(HexDirection.RX, "83 F1 11 70 01 07 FC", "Actuator ${actuator.diagCode} Complete")
            }

            delay(1400L)
            _uiState.update {
                it.copy(
                    runningActuatorId = null,
                    actuatorFeedback = "Completed: ${actuator.name} (${actuator.diagCode})"
                )
            }
        }
    }

    fun adjustCoTrim(cylinderIndex: Int, delta: Int) {
        _uiState.update { state ->
            val updated = state.coTrims.map { trim ->
                if (trim.cylinderIndex == cylinderIndex) {
                    trim.copy(value = (trim.value + delta).coerceIn(-128, 127))
                } else trim
            }
            state.copy(coTrims = updated, coWriteStatus = null)
        }
    }

    fun resetCoTrim(cylinderIndex: Int) {
        _uiState.update { state ->
            val updated = state.coTrims.map { trim ->
                if (trim.cylinderIndex == cylinderIndex) trim.copy(value = 0) else trim
            }
            state.copy(coTrims = updated, coWriteStatus = null)
        }
    }

    fun writeCoToEcu() {
        viewModelScope.launch {
            val trims = _uiState.value.coTrims
            trims.forEach { trim ->
                val frame = YamahaProtocolEngine.buildCoWriteFrame(trim.cylinderIndex, trim.value)
                pulseTx()
                addHexLog(
                    HexDirection.TX,
                    YamahaProtocolEngine.formatHex(frame),
                    "Write CO Cyl #${trim.cylinderIndex} = ${trim.value}"
                )
                if (connectionState.value == FtdiConnectionState.CONNECTED) {
                    val rx = ftdiDriver.transactKLine(frame, responseTimeoutMs = 300)
                    if (rx.isNotEmpty()) {
                        pulseRx()
                        addHexLog(HexDirection.RX, YamahaProtocolEngine.formatHex(rx), "CO Write Ack")
                    }
                } else if (_uiState.value.isBenchDemo) {
                    delay(120L)
                    pulseRx()
                    addHexLog(HexDirection.RX, "82 F1 11 7B 11 0F", "EEPROM CO Trim Saved")
                }
            }
            _uiState.update {
                it.copy(coWriteStatus = "CO trim written to ECU (${trims.joinToString { c -> "C${c.cylinderIndex}:${c.value}" }})")
            }
        }
    }

    fun runEcuResetCommand(name: String, serviceHex: ByteArray) {
        viewModelScope.launch {
            val frame = YamahaProtocolEngine.buildKwpFrame(serviceHex)
            pulseTx()
            addHexLog(HexDirection.TX, YamahaProtocolEngine.formatHex(frame), name)
            if (connectionState.value == FtdiConnectionState.CONNECTED) {
                val rx = ftdiDriver.transactKLine(frame, responseTimeoutMs = 300)
                if (rx.isNotEmpty()) {
                    pulseRx()
                    addHexLog(HexDirection.RX, YamahaProtocolEngine.formatHex(rx), "$name Ack")
                }
            } else if (_uiState.value.isBenchDemo) {
                delay(250L)
                pulseRx()
                addHexLog(HexDirection.RX, "82 F1 11 71 00 F6", "$name Completed")
            }
            _uiState.update { it.copy(coWriteStatus = "$name executed") }
        }
    }

    fun eraseO2FeedbackLearning() {
        val state = _uiState.value
        val currentRpm = state.sensors.firstOrNull { it.id == "rpm" }?.currentValue ?: 0f
        if ((!state.isBenchDemo && currentRpm > 350f) || (state.isBenchDemo && state.benchThrottlePct > 1f)) {
            _uiState.update {
                it.copy(o2LearningEraseStatus = "Gagal: Matikan mesin terlebih dahulu (0 RPM, Kunci Kontak ON).")
            }
            return
        }

        viewModelScope.launch {
            val frame = YamahaProtocolEngine.FRAME_ERASE_O2_LEARNING
            pulseTx()
            addHexLog(
                HexDirection.TX,
                YamahaProtocolEngine.formatHex(frame),
                "Penghapusan Data Pembelajaran Umpan Balik O2 (0x31 0x03 0x00)"
            )
            if (connectionState.value == FtdiConnectionState.CONNECTED) {
                val rx = ftdiDriver.transactKLine(frame, responseTimeoutMs = 350)
                if (rx.isNotEmpty()) {
                    pulseRx()
                    addHexLog(HexDirection.RX, YamahaProtocolEngine.formatHex(rx), "O2 Feedback Learning Erased")
                    _uiState.update {
                        it.copy(
                            o2FeedbackLearningPct = 0.0f,
                            o2FeedbackFactor = 1.000f,
                            o2LearningEraseStatus = "Data pembelajaran umpan balik O2 berhasil dihapus dari EEPROM ECU (0.0%).",
                            statusMessage = "Pembelajaran O2 berhasil dihapus"
                        )
                    }
                } else {
                    addHexLog(HexDirection.ERR, "--", "Tidak ada respon ECU untuk penghapusan pembelajaran O2")
                    _uiState.update {
                        it.copy(o2LearningEraseStatus = "Tidak ada respon ECU. Periksa kunci kontak ON & koneksi K-Line.")
                    }
                }
            } else if (_uiState.value.isBenchDemo) {
                delay(300L)
                pulseRx()
                addHexLog(HexDirection.RX, "83 F1 11 71 03 00 F9", "O2 Feedback Learning Erased (Bench)")
                _uiState.update {
                    it.copy(
                        o2FeedbackLearningPct = 0.0f,
                        o2FeedbackFactor = 1.000f,
                        o2LearningEraseStatus = "Data pembelajaran umpan balik O2 berhasil dihapus (0.0% / Faktor 1.000).",
                        statusMessage = "Pembelajaran O2 berhasil dihapus"
                    )
                }
            }
        }
    }

    fun eraseIscCorrection() {
        val state = _uiState.value
        val model = state.selectedModel
        if (!model.hasIsc) {
            _uiState.update {
                it.copy(iscCorrectionEraseStatus = "${model.name} tidak memiliki katup ISC (setelan langsam manual).")
            }
            return
        }
        val currentRpm = state.sensors.firstOrNull { it.id == "rpm" }?.currentValue ?: 0f
        if ((!state.isBenchDemo && currentRpm > 350f) || (state.isBenchDemo && state.benchThrottlePct > 1f)) {
            _uiState.update {
                it.copy(iscCorrectionEraseStatus = "Gagal: Matikan mesin terlebih dahulu (0 RPM, Kunci Kontak ON).")
            }
            return
        }

        viewModelScope.launch {
            val frame = YamahaProtocolEngine.FRAME_ERASE_ISC_CORRECTION
            pulseTx()
            addHexLog(
                HexDirection.TX,
                YamahaProtocolEngine.formatHex(frame),
                "Penghapusan Koreksi ISC (0x31 0x01 0x00) — ${model.name}"
            )
            if (connectionState.value == FtdiConnectionState.CONNECTED) {
                val rx = ftdiDriver.transactKLine(frame, responseTimeoutMs = 350)
                if (rx.isNotEmpty()) {
                    pulseRx()
                    addHexLog(HexDirection.RX, YamahaProtocolEngine.formatHex(rx), "ISC Correction Erased")
                    _uiState.update {
                        it.copy(
                            iscCorrectionSteps = 0,
                            iscCorrectionEraseStatus = "Koreksi ISC berhasil dihapus (0 step). Hidupkan mesin & biarkan langsam 5 menit.",
                            statusMessage = "Koreksi ISC berhasil dihapus"
                        )
                    }
                } else {
                    addHexLog(HexDirection.ERR, "--", "Tidak ada respon ECU untuk penghapusan koreksi ISC")
                    _uiState.update {
                        it.copy(iscCorrectionEraseStatus = "Tidak ada respon ECU. Periksa kunci kontak ON & koneksi K-Line.")
                    }
                }
            } else if (_uiState.value.isBenchDemo) {
                delay(300L)
                pulseRx()
                addHexLog(HexDirection.RX, "83 F1 11 71 01 00 F7", "ISC Correction Erased (Bench)")
                _uiState.update {
                    it.copy(
                        iscCorrectionSteps = 0,
                        iscCorrectionEraseStatus = "Koreksi ISC berhasil dihapus (0 step). Posisi ISC kembali ke setelan awal pabrik.",
                        statusMessage = "Koreksi ISC berhasil dihapus"
                    )
                }
            }
        }
    }

    fun sendManualHex(hexInput: String) {
        val bytes = YamahaProtocolEngine.parseHexString(hexInput)
        if (bytes == null) {
            addHexLog(HexDirection.ERR, hexInput, "Invalid hex bytes")
            return
        }
        viewModelScope.launch {
            pulseTx()
            addHexLog(HexDirection.TX, YamahaProtocolEngine.formatHex(bytes), "Manual TX")
            if (connectionState.value == FtdiConnectionState.CONNECTED) {
                val rx = ftdiDriver.transactKLine(bytes, responseTimeoutMs = 300)
                if (rx.isNotEmpty()) {
                    pulseRx()
                    addHexLog(HexDirection.RX, YamahaProtocolEngine.formatHex(rx), "Manual RX")
                } else {
                    addHexLog(HexDirection.ERR, "--", "No RX bytes received")
                }
            } else {
                addHexLog(HexDirection.INFO, "--", "Connect FTDI adapter to receive hardware RX")
            }
        }
    }

    fun clearHexLogs() {
        _uiState.update { it.copy(hexLogs = emptyList()) }
    }

    fun toggleRecording() {
        if (_uiState.value.isRecording) {
            stopAndSaveRecording()
        } else {
            recordStartTimeMs = System.currentTimeMillis()
            recordedRows.clear()
            recordPeakRpm = 0
            recordMaxTemp = 0f
            _uiState.update {
                it.copy(
                    isRecording = true,
                    recordedSampleCount = 0,
                    statusMessage = "Recording live ECU telemetry…"
                )
            }
        }
    }

    private fun stopAndSaveRecording() {
        val sampleCount = recordedRows.size
        val durationSec = ((System.currentTimeMillis() - recordStartTimeMs) / 1000L).toInt().coerceAtLeast(1)
        val header = "Time_s,RPM,TPS_Deg,IAP_kPa,ECT_C,IAT_C,Batt_V,O2_V,Inj_ms,Ign_Deg,ISC_Step,Speed_kmh"
        val csv = buildString {
            appendLine(header)
            recordedRows.forEach { appendLine(it) }
        }
        val state = _uiState.value
        val dtcSummary = if (state.dtcs.isEmpty()) "No DTCs" else state.dtcs.joinToString { "Code ${it.yamahaCode}" }

        _uiState.update {
            it.copy(
                isRecording = false,
                recordedSampleCount = 0,
                statusMessage = if (sampleCount > 0) "Saved log ($sampleCount samples)" else "Recording cancelled (0 samples)"
            )
        }

        if (sampleCount > 0) {
            viewModelScope.launch {
                repository.saveSession(
                    DiagnosticSessionEntity(
                        bikeModelName = state.selectedModel.name,
                        ecuCode = state.selectedModel.ecuCode,
                        startedAtMillis = recordStartTimeMs,
                        durationSeconds = durationSec,
                        sampleCount = sampleCount,
                        peakRpm = recordPeakRpm,
                        maxTempC = recordMaxTemp,
                        dtcSummary = dtcSummary,
                        csvData = csv,
                        isBenchDemo = state.isBenchDemo
                    )
                )
            }
        }
    }

    fun deleteSavedSession(id: Long) {
        viewModelScope.launch {
            repository.deleteSession(id)
        }
    }

    private fun pulseTx() {
        viewModelScope.launch {
            _uiState.update { it.copy(txPulse = true) }
            delay(85L)
            _uiState.update { it.copy(txPulse = false) }
        }
    }

    private fun pulseRx() {
        viewModelScope.launch {
            _uiState.update { it.copy(rxPulse = true) }
            delay(85L)
            _uiState.update { it.copy(rxPulse = false) }
        }
    }

    private fun addHexLog(dir: HexDirection, hex: String, note: String) {
        val entry = HexFrameLog(
            id = ++hexLogCounter,
            timestamp = timeFmt.format(Date()),
            direction = dir,
            hexPayload = hex,
            annotation = note
        )
        _uiState.update { state ->
            state.copy(hexLogs = (listOf(entry) + state.hexLogs).take(120))
        }
    }
}
