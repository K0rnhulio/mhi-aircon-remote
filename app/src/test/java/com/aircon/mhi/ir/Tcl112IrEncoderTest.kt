package com.aircon.mhi.ir

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Tcl112IrEncoderTest {

    @Test
    fun tcl112_cool24_autoFan_matchesIrRemoteEsp8266StateReset() {
        val state = LgAcState(
            power = true,
            mode = AcMode.COOL,
            temperatureC = 24,
            fanSpeed = LgFanSpeed.AUTO,
            swingV = LgSwingV.OFF,
            swingH = false,
            lightOn = true
        )

        // isTclFlag = true -> matches IRTcl112Ac stateReset with isTcl=1 (checksum = 0x03)
        val bytesTcl = Tcl112IrEncoder.encodeBytes(state, isTclFlag = true)
        assertEquals(14, bytesTcl.size)
        assertTrue(Tcl112IrEncoder.hasValidChecksum(bytesTcl))
        val expectedTcl = byteArrayOf(
            0x23, 0xCB.toByte(), 0x26, 0x01, 0x00,
            0x24, 0x03, 0x07, 0x40, 0x00, 0x00, 0x00,
            0x80.toByte(), 0x03
        )
        assertArrayEquals(expectedTcl, bytesTcl)

        // isTclFlag = false (GZ055BE1) -> byte[12] = 0x00, checksum = 0x83
        val bytesAlt = Tcl112IrEncoder.encodeBytes(state, isTclFlag = false)
        assertTrue(Tcl112IrEncoder.hasValidChecksum(bytesAlt))
        assertEquals(0x00, bytesAlt[12].toInt() and 0xFF)
        assertEquals(0x83, bytesAlt[13].toInt() and 0xFF)
    }

    @Test
    fun tcl112_powerOff_clearsPowerBit() {
        val state = LgAcState(power = false, mode = AcMode.COOL, temperatureC = 24)
        val bytes = Tcl112IrEncoder.encodeBytes(state, isTclFlag = true)

        assertTrue(Tcl112IrEncoder.hasValidChecksum(bytes))
        assertEquals(0x20, bytes[5].toInt() and 0xFF)
    }

    @Test
    fun tcl112_lightOff_setsLightOffBit() {
        val state = LgAcState(power = true, mode = AcMode.COOL, temperatureC = 24, lightOn = false)
        val bytes = Tcl112IrEncoder.encodeBytes(state, isTclFlag = true)

        assertTrue(Tcl112IrEncoder.hasValidChecksum(bytes))
        // 0x20 | 0x04 (Power) | 0x40 (LightOff) = 0x64
        assertEquals(0x64, bytes[5].toInt() and 0xFF)
    }

    @Test
    fun tcl112_jetCool_setsTurboHighFanAndSwingOn() {
        val state = LgAcState(
            power = true,
            mode = AcMode.COOL,
            temperatureC = 18,
            jetCool = true
        )
        val bytes = Tcl112IrEncoder.encodeBytes(state, isTclFlag = true)

        assertTrue(Tcl112IrEncoder.hasValidChecksum(bytes))
        assertEquals(0x23, bytes[6].toInt() and 0xFF) // Cool (3) | Turbo (0x20)
        assertEquals(13, bytes[7].toInt() and 0x0F)   // 31 - 18 = 13
        // 0x40 | FanHigh (5) | SwingVOn (7 << 3 = 0x38) = 0x7D
        assertEquals(0x7D, bytes[8].toInt() and 0xFF)
    }

    @Test
    fun tcl112_toRawTimings_lsbFirst_andEvenLength() {
        val state = LgAcState(power = true, mode = AcMode.COOL, temperatureC = 24)
        val bytes = Tcl112IrEncoder.encodeBytes(state, isTclFlag = true)
        val timings = Tcl112IrEncoder.toRawTimings(bytes, repeatCount = 1)

        // 2 (header) + 112*2 (224) + 2 (end mark + trailing space) = 228
        assertEquals(228, timings.size)
        assertEquals(0, timings.size % 2)
        assertEquals(3000, timings[0])
        assertEquals(1650, timings[1])
        // First byte 0x23 = 0b0010_0011 -> LSB bits: 1, 1, 0, 0
        assertEquals(500, timings[2])
        assertEquals(1050, timings[3]) // bit 0 = 1
        assertEquals(1050, timings[5]) // bit 1 = 1
        assertEquals(325, timings[7])  // bit 2 = 0
        assertEquals(325, timings[9])  // bit 3 = 0
    }
}
