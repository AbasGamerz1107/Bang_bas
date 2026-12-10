package com.example.protocol

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object YamahaProtocolEngine {

    // Sensor palette tailored for dark/light high-contrast oscilloscope rendering
    const val COLOR_RPM = 0xFF00D4FF
    const val COLOR_TPS = 0xFF22C55E
    const val COLOR_IAP = 0xFFF59E0B
    const val COLOR_ECT = 0xFFEF4444
    const val COLOR_IAT = 0xFFA855F7
    const val COLOR_BATT = 0xFF38BDF8
    const val COLOR_O2 = 0xFFEC4899
    const val COLOR_INJ = 0xFF14B8A6
    const val COLOR_IGN = 0xFFF97316
    const val COLOR_ISC = 0xFF6366F1

    fun createEmptySensors(): List<SensorChannel> = listOf(
        SensorChannel("rpm", "d:00", "Engine Speed", "RPM", "rpm", null, "--", null, null, 1100f, 11500f, "1300–1700 idle", SensorCategory.ENGINE_LOAD, COLOR_RPM, isSelectedForGraph = true),
        SensorChannel("tps_deg", "d:01", "Throttle Position (Angle)", "TPS°", "°", null, "--", null, null, 14f, 104f, "14–18° closed", SensorCategory.ENGINE_LOAD, COLOR_TPS, isSelectedForGraph = true),
        SensorChannel("tps_v", "d:13", "Throttle Position (Volt)", "TPS V", "V", null, "--", null, null, 0.55f, 4.75f, "0.63–0.73 V closed", SensorCategory.ENGINE_LOAD, COLOR_TPS),
        SensorChannel("iap", "d:03", "Intake Air Pressure", "IAP", "kPa", null, "--", null, null, 20f, 105f, "25–42 kPa idle", SensorCategory.ENGINE_LOAD, COLOR_IAP, isSelectedForGraph = true),
        SensorChannel("ect", "d:06", "Coolant / Engine Temp", "ECT", "°C", null, "--", null, null, 10f, 112f, "75–102 °C warm", SensorCategory.TEMPERATURES, COLOR_ECT, isSelectedForGraph = true),
        SensorChannel("iat", "d:05", "Intake Air Temp", "IAT", "°C", null, "--", null, null, 5f, 65f, "Ambient ±5 °C", SensorCategory.TEMPERATURES, COLOR_IAT),
        SensorChannel("batt_v", "d:09", "Battery / Fuel Sys Volt", "BATT", "V", null, "--", null, null, 11.8f, 15.0f, "12.4–14.6 V", SensorCategory.SWITCHES_SYSTEM, COLOR_BATT),
        SensorChannel("o2_v", "d:24", "O2 Sensor Voltage", "O2", "V", null, "--", null, null, 0.05f, 0.98f, "0.1–0.9 V osc", SensorCategory.FUEL_IGNITION, COLOR_O2),
        SensorChannel("inj_ms", "d:36", "Fuel Injection Duration", "INJ", "ms", null, "--", null, null, 1.2f, 14.0f, "1.8–3.2 ms idle", SensorCategory.FUEL_IGNITION, COLOR_INJ),
        SensorChannel("ign_adv", "d:30", "Ignition Timing Advance", "IGN", "°BTDC", null, "--", null, null, 5f, 45f, "10–14° idle", SensorCategory.FUEL_IGNITION, COLOR_IGN),
        SensorChannel("isc_step", "d:54", "ISC Valve Opening", "ISC", "step", null, "--", null, null, 10f, 120f, "25–75 steps", SensorCategory.FUEL_IGNITION, COLOR_ISC),
        SensorChannel("speed", "d:07", "Vehicle Speed", "SPD", "km/h", null, "--", null, null, 0f, 220f, "0 stationary", SensorCategory.ENGINE_LOAD, COLOR_BATT),
        SensorChannel("lean_v", "d:08", "Lean Angle Sensor", "LEAN", "V", null, "--", null, null, 0.4f, 1.5f, "0.4–1.4 V upright", SensorCategory.SWITCHES_SYSTEM, COLOR_IAP),
        SensorChannel("sidestand", "d:20", "Sidestand Switch", "SIDE", "", null, "--", null, null, 0f, 1f, "ON (Up)", SensorCategory.SWITCHES_SYSTEM, COLOR_TPS, isSwitchBinary = true),
        SensorChannel("neutral", "d:21", "Neutral Gear Switch", "NEUT", "", null, "--", null, null, 0f, 1f, "ON (Neutral)", SensorCategory.SWITCHES_SYSTEM, COLOR_RPM, isSwitchBinary = true)
    )

    /**
     * Builds a KWP2000 (ISO 14230) frame with header + target(0x11) + source(0xF1) + payload + checksum.
     */
    fun buildKwpFrame(payload: ByteArray, targetAddr: Byte = 0x11, sourceAddr: Byte = 0xF1.toByte()): ByteArray {
        val header = (0x80 or (payload.size and 0x3F)).toByte()
        val frameWithoutCsum = ByteArray(3 + payload.size)
        frameWithoutCsum[0] = header
        frameWithoutCsum[1] = targetAddr
        frameWithoutCsum[2] = sourceAddr
        payload.copyInto(frameWithoutCsum, destinationOffset = 3)
        var sum = 0
        for (b in frameWithoutCsum) {
            sum += (b.toInt() and 0xFF)
        }
        return frameWithoutCsum + byteArrayOf((sum and 0xFF).toByte())
    }

    val FRAME_FAST_INIT_START_COMM: ByteArray = buildKwpFrame(byteArrayOf(0x81.toByte()))
    val FRAME_START_DIAG_SESSION: ByteArray = buildKwpFrame(byteArrayOf(0x10, 0x81.toByte()))
    val FRAME_TESTER_PRESENT: ByteArray = buildKwpFrame(byteArrayOf(0x3E))
    val FRAME_READ_ECU_ID: ByteArray = buildKwpFrame(byteArrayOf(0x1A, 0x80.toByte()))
    val FRAME_READ_LIVE_DATA: ByteArray = buildKwpFrame(byteArrayOf(0x21, 0x01))
    val FRAME_READ_DTC: ByteArray = buildKwpFrame(byteArrayOf(0x18, 0x00, 0xFF.toByte(), 0x00))
    val FRAME_CLEAR_DTC: ByteArray = buildKwpFrame(byteArrayOf(0x14, 0xFF.toByte(), 0x00))
    val FRAME_ERASE_ISC_CORRECTION: ByteArray = buildKwpFrame(byteArrayOf(0x31, 0x01, 0x00))
    val FRAME_RESET_TPS_ZERO: ByteArray = buildKwpFrame(byteArrayOf(0x31, 0x02, 0x00))
    val FRAME_ERASE_O2_LEARNING: ByteArray = buildKwpFrame(byteArrayOf(0x31, 0x03, 0x00))

    fun buildActuatorFrame(actuatorId: String): ByteArray {
        val subId = when (actuatorId) {
            "act_injector" -> 0x01
            "act_coil" -> 0x02
            "act_fuel_pump" -> 0x03
            "act_fan" -> 0x04
            "act_isc" -> 0x05
            else -> 0x06
        }.toByte()
        return buildKwpFrame(byteArrayOf(0x30, subId, 0x07, 0x05))
    }

    fun buildCoWriteFrame(cylinderIndex: Int, trimValue: Int): ByteArray {
        val encoded = (trimValue + 128).coerceIn(0, 255).toByte()
        return buildKwpFrame(byteArrayOf(0x3B, (0x10 + cylinderIndex).toByte(), encoded))
    }

    fun formatHex(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        return bytes.joinToString(" ") { "%02X".format(it.toInt() and 0xFF) }
    }

    fun parseHexString(hex: String): ByteArray? {
        val cleaned = hex.trim().replace("0x", "", ignoreCase = true)
            .split(Regex("[\\s,:-]+"))
            .filter { it.isNotEmpty() }
        if (cleaned.isEmpty()) return null
        return try {
            cleaned.map { it.toInt(16).toByte() }.toByteArray()
        } catch (_: NumberFormatException) {
            null
        }
    }

    /**
     * Parses a KWP2000 0x61 (ReadDataByLocalIdentifier positive response) payload from a real Yamaha ECU.
     * Supports standard KWP2000 3-byte header + 0x61 + LID + telemetry data bytes.
     */
    fun parseKwpLiveTelemetry(rxBytes: ByteArray): Map<String, Float>? {
        if (rxBytes.size < 6) return null
        // Locate 0x61 positive response byte
        val sidIndex = rxBytes.indexOfFirst { (it.toInt() and 0xFF) == 0x61 }
        if (sidIndex < 0 || sidIndex + 10 >= rxBytes.size) return null

        val d = { offset: Int -> rxBytes[sidIndex + offset].toInt() and 0xFF }
        val rpm = ((d(2) shl 8) or d(3)) / 4f
        val tpsDeg = d(4) * (125f / 255f)
        val tpsV = 0.65f + (tpsDeg / 100f) * 3.85f
        val iapKpa = d(5).toFloat()
        val ectC = d(6) - 40f
        val iatC = d(7) - 40f
        val battV = d(8) / 10f
        val o2V = d(9) / 200f
        val injMs = ((d(10) shl 8) or (if (sidIndex + 11 < rxBytes.size) d(11) else 0)) / 100f
        val ignAdv = if (sidIndex + 12 < rxBytes.size) (d(12) / 2f) - 10f else 12f
        val iscStep = if (sidIndex + 13 < rxBytes.size) d(13).toFloat() else 42f
        val speedKmh = if (sidIndex + 14 < rxBytes.size) d(14).toFloat() else 0f
        val o2LearnPct = if (sidIndex + 15 < rxBytes.size) ((d(15) - 128) / 2f) else 0f
        val iscCorrStep = if (sidIndex + 16 < rxBytes.size) (d(16) - 128).toFloat() else 0f

        return mapOf(
            "rpm" to rpm,
            "tps_deg" to tpsDeg,
            "tps_v" to tpsV,
            "iap" to iapKpa,
            "ect" to ectC,
            "iat" to iatC,
            "batt_v" to battV,
            "o2_v" to o2V,
            "inj_ms" to injMs,
            "ign_adv" to ignAdv,
            "isc_step" to iscStep,
            "speed" to speedKmh,
            "lean_v" to 0.88f,
            "sidestand" to 1f,
            "neutral" to 1f,
            "o2_learn_pct" to o2LearnPct,
            "isc_corr_step" to iscCorrStep
        )
    }

    /**
     * Parses KWP2000 0x58 (ReadDTC positive response) into Yamaha DTC entries.
     */
    fun parseKwpDtcResponse(rxBytes: ByteArray, timestamp: String): List<DtcEntry> {
        val sidIdx = rxBytes.indexOfFirst { (it.toInt() and 0xFF) == 0x58 }
        if (sidIdx < 0 || sidIdx + 1 >= rxBytes.size) return emptyList()
        val count = rxBytes[sidIdx + 1].toInt() and 0xFF
        val result = mutableListOf<DtcEntry>()
        var cursor = sidIdx + 2
        for (i in 0 until count) {
            if (cursor + 2 >= rxBytes.size) break
            val hi = rxBytes[cursor].toInt() and 0xFF
            val lo = rxBytes[cursor + 1].toInt() and 0xFF
            val status = rxBytes[cursor + 2].toInt() and 0xFF
            cursor += 3

            val codeNum = "%02d".format(lo)
            val def = YamahaDtcCatalog.dtcMap[codeNum]
            val pCode = "P%02X%02X".format(hi, lo)
            result.add(
                DtcEntry(
                    yamahaCode = def?.yamahaCode ?: codeNum,
                    obdCode = def?.obdCode ?: pCode,
                    title = def?.title ?: "ECU Diagnostic Code $codeNum",
                    component = def?.component ?: "FI Control Circuit",
                    symptom = def?.symptom ?: "Detected abnormal signal on K-Line DTC frame.",
                    inspectionSteps = def?.inspectionSteps ?: listOf("Inspect wiring harness & ECU coupler"),
                    isActive = (status and 0x01) != 0 || (status and 0x08) != 0,
                    detectedAt = timestamp
                )
            )
        }
        return result
    }

    /**
     * Generates realistic Yamaha single/multi-cylinder bench telemetry ONLY when the user
     * explicitly activates Bench Simulator Mode (when no physical bike/FTDI is connected).
     */
    fun generateBenchTelemetryTick(
        tickIndex: Int,
        throttleInputPct: Float,
        model: YamahaBikeModel,
        o2LearningPct: Float = 6.4f,
        iscCorrectionSteps: Int = 12
    ): Pair<Map<String, Float>, ByteArray> {
        val phase = tickIndex * 0.16
        val baseIdle = 1480f + (sin(phase) * 32f).toFloat()
        val revRange = (model.redlineRpm - 1500).coerceAtLeast(5000)
        val rpm = (baseIdle + (throttleInputPct / 100f) * revRange + (cos(phase * 1.7) * 45f).toFloat())
            .coerceIn(1350f, model.redlineRpm.toFloat())

        val tpsDeg = (15.5f + (throttleInputPct / 100f) * 84.5f).coerceIn(15f, 100f)
        val tpsV = (0.68f + (tpsDeg - 15f) / 85f * 3.72f).coerceIn(0.63f, 4.65f)
        val iapKpa = (31f + (throttleInputPct / 100f) * 67f + (sin(phase * 2.1) * 2.4f).toFloat())
            .coerceIn(24f, 101f)
        val ectC = (84.2f + (sin(phase * 0.08) * 3.5f).toFloat() + (throttleInputPct / 100f) * 4.2f)
            .coerceIn(72f, 99f)
        val iatC = (34.5f + (sin(phase * 0.05) * 1.2f).toFloat())
        val battV = (14.1f + (if (rpm > 2000f) 0.25f else -0.15f) + (sin(phase * 0.7) * 0.06f).toFloat())
        val o2V = (0.48f + 0.36f * sin(phase * 2.8).toFloat()).coerceIn(0.08f, 0.92f)
        val injMs = ((2.15f + (throttleInputPct / 100f) * 7.4f) * (1f + o2LearningPct / 100f) + (sin(phase * 1.4) * 0.09f).toFloat())
        val ignAdv = (12.0f + (rpm / model.redlineRpm.toFloat()) * 24.5f).coerceIn(10f, 39f)
        val iscStep = if (model.hasIsc) {
            (36f + iscCorrectionSteps - (ectC - 80f) * 0.5f + (sin(phase * 0.3) * 1.5f).toFloat()).coerceIn(18f, 95f)
        } else {
            0f
        }
        val speedKmh = if (throttleInputPct > 8f) ((throttleInputPct - 8f) * 1.15f) else 0f

        val values = mapOf(
            "rpm" to rpm,
            "tps_deg" to tpsDeg,
            "tps_v" to tpsV,
            "iap" to iapKpa,
            "ect" to ectC,
            "iat" to iatC,
            "batt_v" to battV,
            "o2_v" to o2V,
            "inj_ms" to injMs,
            "ign_adv" to ignAdv,
            "isc_step" to iscStep,
            "speed" to speedKmh,
            "lean_v" to 0.86f,
            "sidestand" to 1f,
            "neutral" to (if (speedKmh > 1f) 0f else 1f),
            "o2_learn_pct" to o2LearningPct,
            "isc_corr_step" to (if (model.hasIsc) iscCorrectionSteps.toFloat() else 0f)
        )

        // Encode matching KWP2000 0x61 binary response frame for authentic hex terminal visibility
        val rpmEncoded = (rpm * 4f).toInt().coerceIn(0, 65535)
        val tpsEncoded = ((tpsDeg / 125f) * 255f).toInt().coerceIn(0, 255)
        val injEncoded = (injMs * 100f).toInt().coerceIn(0, 65535)
        val o2LearnEncoded = (128 + (o2LearningPct * 2f).toInt()).coerceIn(0, 255)
        val iscCorrEncoded = (128 + (if (model.hasIsc) iscCorrectionSteps else 0)).coerceIn(0, 255)
        val payload = byteArrayOf(
            0x61, 0x01,
            ((rpmEncoded shr 8) and 0xFF).toByte(),
            (rpmEncoded and 0xFF).toByte(),
            tpsEncoded.toByte(),
            iapKpa.toInt().coerceIn(0, 255).toByte(),
            (ectC.toInt() + 40).coerceIn(0, 255).toByte(),
            (iatC.toInt() + 40).coerceIn(0, 255).toByte(),
            (battV * 10f).toInt().coerceIn(0, 255).toByte(),
            (o2V * 200f).toInt().coerceIn(0, 255).toByte(),
            ((injEncoded shr 8) and 0xFF).toByte(),
            (injEncoded and 0xFF).toByte(),
            ((ignAdv + 10f) * 2f).toInt().coerceIn(0, 255).toByte(),
            iscStep.toInt().coerceIn(0, 255).toByte(),
            speedKmh.toInt().coerceIn(0, 255).toByte(),
            o2LearnEncoded.toByte(),
            iscCorrEncoded.toByte()
        )
        val rxFrame = buildKwpFrame(payload, targetAddr = 0xF1.toByte(), sourceAddr = 0x11)
        return values to rxFrame
    }
}
