package com.example

import com.example.protocol.YamahaModels
import com.example.protocol.YamahaProtocolEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YamahaProtocolTest {

    @Test
    fun kwpFrameChecksum_isAccurate() {
        val frame = YamahaProtocolEngine.FRAME_READ_LIVE_DATA
        // Expected: 82 11 F1 21 01 A5 -> sum = 0x82+0x11+0xF1+0x21+0x01 = 0x1A6 -> wait:
        // header = 0x80 | 2 = 0x82, target = 0x11, source = 0xF1, payload = 21 01
        // sum = 0x82 + 0x11 + 0xF1 + 0x21 + 0x01 = 422 = 0x1A6 -> checksum = 0xA6
        assertEquals(6, frame.size)
        assertEquals(0x82.toByte(), frame[0])
        assertEquals(0xA6.toByte(), frame[5])
    }

    @Test
    fun benchTelemetryTick_roundTripsThroughKwpParser() {
        val model = YamahaModels.catalog.first()
        val (generated, rxFrame) = YamahaProtocolEngine.generateBenchTelemetryTick(
            tickIndex = 5,
            throttleInputPct = 40f,
            model = model
        )
        val parsed = YamahaProtocolEngine.parseKwpLiveTelemetry(rxFrame)
        assertNotNull(parsed)
        val genRpm = generated.getValue("rpm")
        val parsedRpm = parsed!!.getValue("rpm")
        assertTrue("Expected RPM close to $genRpm, got $parsedRpm", kotlin.math.abs(genRpm - parsedRpm) < 2f)
        assertTrue(kotlin.math.abs(parsed.getValue("o2_learn_pct") - 6.4f) < 0.6f)
        assertEquals(12f, parsed.getValue("isc_corr_step"), 0.01f)
    }

    @Test
    fun kwpDtcParser_decodesYamahaCodes() {
        val rx = byteArrayOf(
            0x88.toByte(), 0xF1.toByte(), 0x11,
            0x58, 0x02,
            0x01, 0x0F, 0x09, // Code 15 (0x0F = 15) active
            0x05, 0x2E, 0x04  // Code 46 (0x2E = 46) stored
        )
        val dtcs = YamahaProtocolEngine.parseKwpDtcResponse(rx, "12:00:00")
        assertEquals(2, dtcs.size)
        assertEquals("15", dtcs[0].yamahaCode)
        assertTrue(dtcs[0].isActive)
        assertEquals("46", dtcs[1].yamahaCode)
        assertTrue(!dtcs[1].isActive)
    }

    @Test
    fun learningResetFrames_andModelIscFlags_areValid() {
        val o2Frame = YamahaProtocolEngine.FRAME_ERASE_O2_LEARNING
        val iscFrame = YamahaProtocolEngine.FRAME_ERASE_ISC_CORRECTION
        assertEquals(7, o2Frame.size)
        assertEquals(0x31.toByte(), o2Frame[3])
        assertEquals(0x03.toByte(), o2Frame[4])

        assertEquals(7, iscFrame.size)
        assertEquals(0x31.toByte(), iscFrame[3])
        assertEquals(0x01.toByte(), iscFrame[4])

        val nmax = YamahaModels.catalog.first { it.id == "nmax_155" }
        val mioM3 = YamahaModels.catalog.first { it.id == "mio_m3" }
        assertTrue(nmax.hasIsc)
        assertTrue(!mioM3.hasIsc)
    }
}
