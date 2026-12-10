package com.example.protocol

enum class YamahaProtocolType(val displayName: String, val defaultBaud: Int) {
    KWP2000_KLINE("ISO 14230 KWP2000 K-Line", 10400),
    YAMAHA_YDS_KLINE("Yamaha YDS / FID K-Line", 15625),
    YAMAHA_EURO5_DIAG("Yamaha Euro-5 (6-Pin) K-Line/CAN", 10400)
}

enum class DlcConnectorType(val label: String, val pinoutNote: String) {
    THREE_PIN("3-Pin Triangular DLC", "Pin 1: K-Line (Light Green) • Pin 2: GND (Black) • Pin 3: +12V"),
    FOUR_PIN("4-Pin White DLC", "Pin 1: K-Line (Lt Green) • Pin 2: CAN-H • Pin 3: GND • Pin 4: +12V"),
    SIX_PIN_EURO5("6-Pin Red Euro-5 DLC", "Pin 1: CAN-H • Pin 2: CAN-L • Pin 3: K-Line • Pin 4: GND • Pin 6: +12V")
}

data class YamahaBikeModel(
    val id: String,
    val name: String,
    val displacementCc: Int,
    val yearRange: String,
    val cylinders: Int,
    val redlineRpm: Int,
    val maxGaugeRpm: Int,
    val ecuCode: String,
    val protocol: YamahaProtocolType,
    val dlcType: DlcConnectorType,
    val hasIsc: Boolean = true
)

enum class SensorCategory {
    ENGINE_LOAD,
    TEMPERATURES,
    FUEL_IGNITION,
    SWITCHES_SYSTEM
}

data class SensorChannel(
    val id: String,
    val fidCode: String,
    val name: String,
    val shortName: String,
    val unit: String,
    val currentValue: Float?,
    val formattedValue: String,
    val minRecorded: Float?,
    val maxRecorded: Float?,
    val specMin: Float,
    val specMax: Float,
    val normalSpecText: String,
    val category: SensorCategory,
    val colorHex: Long,
    val isSelectedForGraph: Boolean = false,
    val isSwitchBinary: Boolean = false
) {
    val isOutOfSpec: Boolean
        get() = currentValue != null && !isSwitchBinary && (currentValue < specMin || currentValue > specMax)
}

data class FreezeFrameData(
    val rpm: Int,
    val tpsDeg: Float,
    val iapKpa: Float,
    val ectC: Float,
    val batteryV: Float,
    val speedKmh: Int
)

data class DtcEntry(
    val yamahaCode: String,
    val obdCode: String,
    val title: String,
    val component: String,
    val symptom: String,
    val inspectionSteps: List<String>,
    val isActive: Boolean,
    val detectedAt: String,
    val freezeFrame: FreezeFrameData? = null
)

data class ActuatorItem(
    val id: String,
    val diagCode: String,
    val name: String,
    val targetComponent: String,
    val description: String,
    val safetyPrecondition: String,
    val commandHex: String,
    val cycleCount: Int = 5
)

data class CylinderCoTrim(
    val cylinderIndex: Int,
    val value: Int // -128..+127
)

data class EcuInfo(
    val modelCode: String,
    val ecuPartNumber: String,
    val hardwareVersion: String,
    val softwareVersion: String,
    val serialOrVin: String,
    val engineRunHours: String,
    val maxRpmHistory: String,
    val overheatEvents: String,
    val immobilizerStatus: String
)

enum class HexDirection {
    TX,
    RX,
    INFO,
    ERR
}

data class HexFrameLog(
    val id: Long,
    val timestamp: String,
    val direction: HexDirection,
    val hexPayload: String,
    val annotation: String
)

data class GraphSamplePoint(
    val timestampMs: Long,
    val values: Map<String, Float>
)
