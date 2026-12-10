package com.example.protocol

data class YamahaDtcDefinition(
    val yamahaCode: String,
    val obdCode: String,
    val title: String,
    val component: String,
    val symptom: String,
    val inspectionSteps: List<String>
)

data class YamahaFidCodeDefinition(
    val diagCode: String,
    val parameterName: String,
    val unit: String,
    val normalRange: String,
    val sensorChannelId: String? = null
)

object YamahaDtcCatalog {

    val dtcMap: Map<String, YamahaDtcDefinition> = listOf(
        YamahaDtcDefinition(
            yamahaCode = "12",
            obdCode = "P0335",
            title = "Crankshaft Position Sensor (CKP)",
            component = "Pulser / Crankshaft Position Sensor",
            symptom = "No normal signals received from crankshaft position sensor while cranking.",
            inspectionSteps = listOf(
                "Check CKP coupler continuity & lock condition",
                "Measure CKP coil resistance (248–372 Ω at 20°C)",
                "Inspect rotor pickup teeth for metal debris or damage"
            )
        ),
        YamahaDtcDefinition(
            yamahaCode = "13",
            obdCode = "P0107 / P0108",
            title = "Intake Air Pressure Sensor (IAP)",
            component = "Intake Air Pressure (MAP) Sensor",
            symptom = "Open or short circuit detected in intake air pressure sensor circuit.",
            inspectionSteps = listOf(
                "Verify 5V reference supply (Blue/Yellow to Black/Blue)",
                "Check signal voltage at key ON (~3.4–4.1V at sea level)",
                "Inspect sensor connector pins for corrosion"
            )
        ),
        YamahaDtcDefinition(
            yamahaCode = "14",
            obdCode = "P0105",
            title = "Intake Air Pressure Sensor Hose",
            component = "IAP Vacuum Passage / Hose",
            symptom = "Malfunction of intake air pressure hose system (clogged, kinked, or detached).",
            inspectionSteps = listOf(
                "Check vacuum hose between throttle body and IAP sensor",
                "Clean throttle body pressure port",
                "Verify pressure fluctuates when cranking"
            )
        ),
        YamahaDtcDefinition(
            yamahaCode = "15",
            obdCode = "P0122 / P0123",
            title = "Throttle Position Sensor (TPS)",
            component = "Throttle Body TPS Sensor",
            symptom = "Open or short circuit detected in TPS sensor circuit.",
            inspectionSteps = listOf(
                "Check TPS output in d:01 (Closed: 14–18°, WOT: 96–104°)",
                "Verify 5V sensor supply and sensor ground",
                "Check throttle cable free play and sensor alignment"
            )
        ),
        YamahaDtcDefinition(
            yamahaCode = "19",
            obdCode = "P1601",
            title = "Sidestand Switch Circuit",
            component = "Sidestand Switch / Relay",
            symptom = "Open circuit detected in sidestand switch input lead to ECU.",
            inspectionSteps = listOf(
                "Check sidestand switch continuity in UP/DOWN positions",
                "Inspect Blue/Yellow lead to ECU for break",
                "Verify d:20 switch status toggle"
            )
        ),
        YamahaDtcDefinition(
            yamahaCode = "21",
            obdCode = "P0117 / P0118",
            title = "Coolant / Engine Temp Sensor (ECT/EOT)",
            component = "Engine Temperature Sensor",
            symptom = "Open or short circuit detected in coolant/engine temperature sensor.",
            inspectionSteps = listOf(
                "Check sensor resistance (2.3–2.7 kΩ at 20°C; ~310 Ω at 80°C)",
                "Inspect coupler & wire harness near cylinder head",
                "Verify d:06 reading matches ambient temperature cold"
            )
        ),
        YamahaDtcDefinition(
            yamahaCode = "22",
            obdCode = "P0112 / P0113",
            title = "Intake Air Temperature Sensor (IAT)",
            component = "Airbox / Integrated IAT Sensor",
            symptom = "Open or short circuit detected in intake air temperature sensor.",
            inspectionSteps = listOf(
                "Check IAT coupler at air filter housing",
                "Measure IAT resistance (2.2–2.7 kΩ at 20°C)",
                "Verify d:05 reading matches ambient air"
            )
        ),
        YamahaDtcDefinition(
            yamahaCode = "24",
            obdCode = "P0131 / P0132",
            title = "O2 Sensor Feedback Error",
            component = "Exhaust Oxygen (Lambda) Sensor",
            symptom = "No normal signal received from O2 sensor during closed-loop operation.",
            inspectionSteps = listOf(
                "Check exhaust leaks before O2 sensor",
                "Inspect O2 sensor heater & signal wire continuity",
                "Check fuel pressure and injector spray pattern"
            )
        ),
        YamahaDtcDefinition(
            yamahaCode = "30",
            obdCode = "P1600",
            title = "Lean Angle Sensor Latched (Tip-Over)",
            component = "Lean Angle Cut-Off Sensor",
            symptom = "Vehicle tipped over (>65°); fuel & ignition cut off until key cycle.",
            inspectionSteps = listOf(
                "Stand motorcycle upright",
                "Turn ignition key OFF, wait 5s, turn key ON",
                "Check d:08 reading (0.4–1.4V upright; 3.7–4.4V tilted)"
            )
        ),
        YamahaDtcDefinition(
            yamahaCode = "33",
            obdCode = "P0351",
            title = "Ignition Coil Primary Circuit",
            component = "Ignition Coil #1",
            symptom = "Open or short detected in primary lead of ignition coil.",
            inspectionSteps = listOf(
                "Check 12V battery feed to ignition coil",
                "Run Actuator Test d:30 (5x spark check)",
                "Measure primary coil resistance (2.1–2.8 Ω)"
            )
        ),
        YamahaDtcDefinition(
            yamahaCode = "37",
            obdCode = "P0505",
            title = "ISC Valve Stuck / Idle Speed High",
            component = "Idle Speed Control (ISC) Stepper",
            symptom = "Engine idle speed remains excessively high or ISC valve fails to respond.",
            inspectionSteps = listOf(
                "Clean carbon deposits from ISC bypass air passage",
                "Perform ISC Reset via Actuator Test d:50",
                "Check for intake manifold vacuum leaks"
            )
        ),
        YamahaDtcDefinition(
            yamahaCode = "39",
            obdCode = "P0201",
            title = "Fuel Injector Open / Short",
            component = "Fuel Injector #1",
            symptom = "Open or short detected in primary injector control circuit.",
            inspectionSteps = listOf(
                "Verify +12V feed at injector coupler when key ON",
                "Measure injector coil resistance (~11.5–12.5 Ω at 20°C)",
                "Run Actuator Test d:36 / Injector test"
            )
        ),
        YamahaDtcDefinition(
            yamahaCode = "41",
            obdCode = "P1602",
            title = "Lean Angle Sensor Open / Short",
            component = "Lean Angle Sensor",
            symptom = "Open or short circuit in lean angle sensor wiring.",
            inspectionSteps = listOf(
                "Check sensor mounting orientation ('UP' arrow)",
                "Verify 5V reference and ground at coupler",
                "Inspect signal value in d:08"
            )
        ),
        YamahaDtcDefinition(
            yamahaCode = "42",
            obdCode = "P0500",
            title = "Speed Sensor / Neutral Switch",
            component = "Front/Rear Wheel Speed Sensor",
            symptom = "No normal signal received from speed sensor while vehicle is moving.",
            inspectionSteps = listOf(
                "Spin wheel and monitor d:07 pulse counter",
                "Inspect ABS/speed sensor air gap & tone ring",
                "Check neutral switch ground continuity"
            )
        ),
        YamahaDtcDefinition(
            yamahaCode = "43",
            obdCode = "P0560",
            title = "Fuel System Voltage Abnormal",
            component = "Fuel Pump / Injector Power Supply",
            symptom = "ECU unable to monitor battery voltage or supply to injector/pump.",
            inspectionSteps = listOf(
                "Check FI main fuse and fuel injection relay",
                "Inspect charging regulator/rectifier output (13.8–14.8V)",
                "Check d:09 Fuel System Voltage"
            )
        ),
        YamahaDtcDefinition(
            yamahaCode = "44",
            obdCode = "P0601",
            title = "EEPROM Write Error (CO / Learned)",
            component = "ECU Internal EEPROM",
            symptom = "Error reading or writing CO adjustment / ISC learned value to EEPROM.",
            inspectionSteps = listOf(
                "Ensure stable battery voltage (>12.4V) before writing",
                "Re-write CO adjustment value and cycle key OFF/ON",
                "Replace ECU if error persists after key cycle"
            )
        ),
        YamahaDtcDefinition(
            yamahaCode = "46",
            obdCode = "P0562 / P0563",
            title = "Vehicle System Power Supply",
            component = "Charging System / Battery",
            symptom = "Power supply to FI system is not normal (under-voltage or over-voltage).",
            inspectionSteps = listOf(
                "Load-test battery (must hold >12.3V key ON, >10V cranking)",
                "Measure stator AC output & rectifier DC output",
                "Clean battery terminals & main chassis ground"
            )
        ),
        YamahaDtcDefinition(
            yamahaCode = "61",
            obdCode = "P0508",
            title = "ISC Stepper Coil Open / Short",
            component = "ISC Valve Stepper Motor",
            symptom = "Open or short detected in ISC stepper motor driver circuit.",
            inspectionSteps = listOf(
                "Check 4-pin or 6-pin ISC coupler continuity",
                "Measure stepper coil resistance (~20–30 Ω per phase)",
                "Command ISC Valve Reset in Active Test"
            )
        ),
        YamahaDtcDefinition(
            yamahaCode = "79",
            obdCode = "P0010",
            title = "VVA Solenoid Circuit (Variable Valve)",
            component = "VVA Actuator Solenoid",
            symptom = "Open or short circuit detected in VVA solenoid driver.",
            inspectionSteps = listOf(
                "Check VVA solenoid connector on cylinder head",
                "Measure solenoid resistance (~7–10 Ω)",
                "Test actuation in Active Test"
            )
        )
    ).associateBy { it.yamahaCode }

    val allDtcList: List<YamahaDtcDefinition> = dtcMap.values.sortedBy { it.yamahaCode.toIntOrNull() ?: 999 }

    val fidCodes: List<YamahaFidCodeDefinition> = listOf(
        YamahaFidCodeDefinition("d:01", "Throttle Valve Angle (TPS)", "°", "14–18° closed / 95–104° open", "tps_deg"),
        YamahaFidCodeDefinition("d:03", "Intake Air Pressure (IAP)", "kPa", "95–103 kPa KOEO / 25–42 kPa idle", "iap"),
        YamahaFidCodeDefinition("d:05", "Intake Air Temperature (IAT)", "°C", "Ambient ±5°C", "iat"),
        YamahaFidCodeDefinition("d:06", "Coolant / Engine Temp (ECT)", "°C", "75–105°C operating", "ect"),
        YamahaFidCodeDefinition("d:07", "Vehicle Speed Pulse", "km/h", "0 stationary / increments spinning", "speed"),
        YamahaFidCodeDefinition("d:08", "Lean Angle Sensor", "V", "0.4–1.4 V upright / 3.7–4.4 V tilted", "lean_v"),
        YamahaFidCodeDefinition("d:09", "Fuel System Battery Voltage", "V", "12.0–14.8 V", "batt_v"),
        YamahaFidCodeDefinition("d:13", "TPS Sensor Output Voltage", "V", "0.63–0.73 V closed", "tps_v"),
        YamahaFidCodeDefinition("d:20", "Sidestand Switch", "ON/OFF", "ON (Up) / OFF (Down)", "sidestand"),
        YamahaFidCodeDefinition("d:21", "Neutral Switch", "ON/OFF", "ON (Neutral) / OFF (In Gear)", "neutral"),
        YamahaFidCodeDefinition("d:30", "Ignition Coil #1 Spark Test", "ACT", "Fires 5 times on command", null),
        YamahaFidCodeDefinition("d:36", "Fuel Injector #1 Pulse Test", "ACT", "Pulses 5 times on command", null),
        YamahaFidCodeDefinition("d:48", "Radiator Fan / Solenoid Relay", "ACT", "Cycles ON/OFF 5 times", null),
        YamahaFidCodeDefinition("d:50", "ISC Stepper Valve Reset", "ACT", "Homes & calibrates ISC steps", null),
        YamahaFidCodeDefinition("d:54", "ISC Opening Step / Duty", "step", "25–85 steps at warm idle", "isc_step"),
        YamahaFidCodeDefinition("d:60", "EEPROM Fault Code Display", "code", "00 = No stored faults", null),
        YamahaFidCodeDefinition("d:61", "Fault Code History Display", "code", "Lists stored fault codes", null),
        YamahaFidCodeDefinition("d:62", "Fault History Erase", "cmd", "Toggle kill switch to erase", null),
        YamahaFidCodeDefinition("d:70", "ECU Control Program Number", "ver", "00–255 checksum/ID", null)
    )

    val defaultActuators: List<ActuatorItem> = listOf(
        ActuatorItem(
            id = "act_injector",
            diagCode = "d:36",
            name = "Fuel Injector Pulse Test",
            targetComponent = "Primary Fuel Injector",
            description = "Pulses the fuel injector 5 times (listen for crisp clicking sound).",
            safetyPrecondition = "Ignition Key ON • Engine OFF (0 RPM) • Kill Switch RUN",
            commandHex = "30 01 07 05"
        ),
        ActuatorItem(
            id = "act_coil",
            diagCode = "d:30",
            name = "Ignition Coil Spark Test",
            targetComponent = "Ignition Coil #1",
            description = "Triggers ignition coil primary 5 times to verify spark output.",
            safetyPrecondition = "Spark plug grounded to cylinder head • Engine OFF",
            commandHex = "30 02 07 05"
        ),
        ActuatorItem(
            id = "act_fuel_pump",
            diagCode = "d:37",
            name = "Fuel Pump Relay Activation",
            targetComponent = "Fuel Pump & Prime Relay",
            description = "Energizes fuel pump relay for 3 seconds to check line pressure & prime.",
            safetyPrecondition = "Ignition Key ON • Fuel hose securely fastened",
            commandHex = "30 03 07 01"
        ),
        ActuatorItem(
            id = "act_fan",
            diagCode = "d:48",
            name = "Radiator Fan Motor Relay",
            targetComponent = "Cooling Fan Relay",
            description = "Cycles radiator cooling fan ON/OFF to confirm relay & motor operation.",
            safetyPrecondition = "Keep hands clear of radiator fan blades",
            commandHex = "30 04 07 05"
        ),
        ActuatorItem(
            id = "act_isc",
            diagCode = "d:50",
            name = "ISC Valve Stepper Calibration",
            targetComponent = "Idle Speed Control (ISC)",
            description = "Drives ISC stepper motor full close to full open and re-centers idle step.",
            safetyPrecondition = "Ignition Key ON • Engine OFF • Coolant > 20°C",
            commandHex = "30 05 07 01"
        ),
        ActuatorItem(
            id = "act_vva",
            diagCode = "d:51",
            name = "VVA / Solenoid Valve Test",
            targetComponent = "VVA / Purge Solenoid",
            description = "Cycles Variable Valve Actuation (VVA) or EVAP solenoid 5 times.",
            safetyPrecondition = "Ignition Key ON • Engine OFF",
            commandHex = "30 06 07 05"
        )
    )
}
