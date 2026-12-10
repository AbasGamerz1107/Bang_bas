package com.example.protocol

object YamahaModels {
    val catalog: List<YamahaBikeModel> = listOf(
        YamahaBikeModel(
            id = "nmax_155",
            name = "NMAX 155 / Connected",
            displacementCc = 155,
            yearRange = "2015–2025",
            cylinders = 1,
            redlineRpm = 9500,
            maxGaugeRpm = 11000,
            ecuCode = "B6H-H591A / 2DP",
            protocol = YamahaProtocolType.KWP2000_KLINE,
            dlcType = DlcConnectorType.FOUR_PIN
        ),
        YamahaBikeModel(
            id = "aerox_155",
            name = "Aerox 155 / NVX",
            displacementCc = 155,
            yearRange = "2017–2025",
            cylinders = 1,
            redlineRpm = 9500,
            maxGaugeRpm = 11000,
            ecuCode = "B65-H591A / BBP",
            protocol = YamahaProtocolType.KWP2000_KLINE,
            dlcType = DlcConnectorType.FOUR_PIN
        ),
        YamahaBikeModel(
            id = "r15_v3_v4",
            name = "YZF-R15 V3 / V4 / R15M",
            displacementCc = 155,
            yearRange = "2017–2025",
            cylinders = 1,
            redlineRpm = 11000,
            maxGaugeRpm = 13000,
            ecuCode = "BK6-H591A / BVN",
            protocol = YamahaProtocolType.KWP2000_KLINE,
            dlcType = DlcConnectorType.FOUR_PIN
        ),
        YamahaBikeModel(
            id = "mt15",
            name = "MT-15 / XSR 155",
            displacementCc = 155,
            yearRange = "2019–2025",
            cylinders = 1,
            redlineRpm = 11000,
            maxGaugeRpm = 13000,
            ecuCode = "B7D-H591A / B1V",
            protocol = YamahaProtocolType.KWP2000_KLINE,
            dlcType = DlcConnectorType.FOUR_PIN
        ),
        YamahaBikeModel(
            id = "wr155r",
            name = "WR 155 R",
            displacementCc = 155,
            yearRange = "2020–2025",
            cylinders = 1,
            redlineRpm = 10500,
            maxGaugeRpm = 12000,
            ecuCode = "B3M-H591A",
            protocol = YamahaProtocolType.KWP2000_KLINE,
            dlcType = DlcConnectorType.FOUR_PIN
        ),
        YamahaBikeModel(
            id = "mx_king",
            name = "Jupiter MX King 150 / Y15ZR",
            displacementCc = 150,
            yearRange = "2015–2025",
            cylinders = 1,
            redlineRpm = 10000,
            maxGaugeRpm = 12000,
            ecuCode = "2PV-H591A / B17",
            protocol = YamahaProtocolType.YAMAHA_YDS_KLINE,
            dlcType = DlcConnectorType.THREE_PIN,
            hasIsc = false
        ),
        YamahaBikeModel(
            id = "vixion_r",
            name = "Vixion / Vixion R 155",
            displacementCc = 155,
            yearRange = "2013–2024",
            cylinders = 1,
            redlineRpm = 10500,
            maxGaugeRpm = 12000,
            ecuCode = "1PA / B16-H591A",
            protocol = YamahaProtocolType.YAMAHA_YDS_KLINE,
            dlcType = DlcConnectorType.THREE_PIN,
            hasIsc = false
        ),
        YamahaBikeModel(
            id = "mio_m3",
            name = "Mio M3 / Mio Z 125",
            displacementCc = 125,
            yearRange = "2015–2025",
            cylinders = 1,
            redlineRpm = 8500,
            maxGaugeRpm = 10000,
            ecuCode = "2PH-H591A",
            protocol = YamahaProtocolType.KWP2000_KLINE,
            dlcType = DlcConnectorType.FOUR_PIN,
            hasIsc = false
        ),
        YamahaBikeModel(
            id = "fazzio_filano",
            name = "Fazzio / Grand Filano 125",
            displacementCc = 125,
            yearRange = "2022–2025",
            cylinders = 1,
            redlineRpm = 8500,
            maxGaugeRpm = 10000,
            ecuCode = "BEJ-H591A / BJK",
            protocol = YamahaProtocolType.KWP2000_KLINE,
            dlcType = DlcConnectorType.SIX_PIN_EURO5,
            hasIsc = true
        ),
        YamahaBikeModel(
            id = "xmax_250",
            name = "XMAX 250 / 300",
            displacementCc = 250,
            yearRange = "2017–2025",
            cylinders = 1,
            redlineRpm = 9000,
            maxGaugeRpm = 10000,
            ecuCode = "B74-H591A / BKA",
            protocol = YamahaProtocolType.YAMAHA_EURO5_DIAG,
            dlcType = DlcConnectorType.SIX_PIN_EURO5
        ),
        YamahaBikeModel(
            id = "r25_mt25",
            name = "YZF-R25 / MT-25",
            displacementCc = 250,
            yearRange = "2014–2025",
            cylinders = 2,
            redlineRpm = 14000,
            maxGaugeRpm = 16000,
            ecuCode = "1WD-H591A / BS7",
            protocol = YamahaProtocolType.KWP2000_KLINE,
            dlcType = DlcConnectorType.FOUR_PIN
        ),
        YamahaBikeModel(
            id = "mt07_r7",
            name = "MT-07 / YZF-R7 (CP2)",
            displacementCc = 689,
            yearRange = "2018–2025",
            cylinders = 2,
            redlineRpm = 10500,
            maxGaugeRpm = 12000,
            ecuCode = "BAT-8591A",
            protocol = YamahaProtocolType.YAMAHA_EURO5_DIAG,
            dlcType = DlcConnectorType.SIX_PIN_EURO5
        ),
        YamahaBikeModel(
            id = "mt09",
            name = "MT-09 / Tracer 9 (CP3)",
            displacementCc = 890,
            yearRange = "2017–2025",
            cylinders = 3,
            redlineRpm = 11500,
            maxGaugeRpm = 13000,
            ecuCode = "BME-8591A",
            protocol = YamahaProtocolType.YAMAHA_EURO5_DIAG,
            dlcType = DlcConnectorType.SIX_PIN_EURO5
        ),
        YamahaBikeModel(
            id = "r1_cp4",
            name = "YZF-R1 / R1M (CP4)",
            displacementCc = 998,
            yearRange = "2015–2025",
            cylinders = 4,
            redlineRpm = 14000,
            maxGaugeRpm = 16000,
            ecuCode = "2CR-8591A / B3L",
            protocol = YamahaProtocolType.YAMAHA_EURO5_DIAG,
            dlcType = DlcConnectorType.SIX_PIN_EURO5
        )
    )
}
