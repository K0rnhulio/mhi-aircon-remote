package com.aircon.mhi.ir

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LgIrEncoderTest {

    @Test
    fun lg_cool24_autoFan_matchesIrRemoteEsp8266() {
        val state = LgAcState(
            power = true,
            mode = AcMode.COOL,
            temperatureC = 24,
            fanSpeed = LgFanSpeed.AUTO
        )
        val code = LgIrEncoder.encodeStateCode(state)

        // Sign=0x88, Power=0, Mode=0 (Cool), Temp=24-15=9, Fan=5 (Auto), Sum=(0+0+9+5)=0xE
        assertEquals(0x880095E, code)
        assertTrue(LgIrEncoder.hasValidChecksum(code))
        assertEquals("0x880095E", LgIrEncoder.formatHex(code))
    }

    @Test
    fun lg_powerOff_returnsDedicatedOffCommand() {
        val state = LgAcState(power = false, mode = AcMode.COOL, temperatureC = 24)
        val code = LgIrEncoder.encodeStateCode(state)

        assertEquals(0x88C0051, code)
        assertTrue(LgIrEncoder.hasValidChecksum(code))
    }

    @Test
    fun lg_specialCommands_haveValidChecksums() {
        val specials = listOf(
            LgIrEncoder.CMD_OFF,
            LgIrEncoder.CMD_LIGHT_TOGGLE,
            LgIrEncoder.CMD_JET_COOL,
            LgIrEncoder.CMD_SWING_V_TOGGLE,
            LgIrEncoder.CMD_SWING_V_AUTO,
            LgIrEncoder.CMD_SWING_V_OFF,
            LgIrEncoder.CMD_SWING_V_HIGHEST,
            LgIrEncoder.CMD_SWING_V_LOWEST,
            LgIrEncoder.CMD_SWING_H_AUTO,
            LgIrEncoder.CMD_SWING_H_OFF
        )
        specials.forEach { code ->
            assertTrue("Invalid checksum for ${LgIrEncoder.formatHex(code)}", LgIrEncoder.hasValidChecksum(code))
        }
    }

    @Test
    fun lg_extendedFanCodes_matchAkb74955603() {
        val standard = LgIrConfig(useExtendedFanCodes = false)
        val extended = LgIrConfig(useExtendedFanCodes = true)

        val lowState = LgAcState(power = true, mode = AcMode.COOL, temperatureC = 22, fanSpeed = LgFanSpeed.LOW)
        val highState = LgAcState(power = true, mode = AcMode.COOL, temperatureC = 22, fanSpeed = LgFanSpeed.HIGH)

        // Temp=22-15=7
        assertEquals(0x8800718, LgIrEncoder.encodeStateCode(lowState, standard))  // Fan=1, sum=7+1=8
        assertEquals(0x8800790, LgIrEncoder.encodeStateCode(lowState, extended))  // Fan=9, sum=7+9=16->0
        assertEquals(0x880074B, LgIrEncoder.encodeStateCode(highState, standard)) // Fan=4, sum=7+4=11=B
        assertEquals(0x88007A1, LgIrEncoder.encodeStateCode(highState, extended)) // Fan=10(A), sum=7+10=17->1
    }

    @Test
    fun lg_toRawTimings_msbFirst_andEvenLength() {
        val code = 0x880095E // MSB nibble 0x8 = 0b1000
        val lg2 = LgIrEncoder.toRawTimings(code, LgProtocolVariant.LG2_MODERN, repeatCount = 1)
        val lgClassic = LgIrEncoder.toRawTimings(code, LgProtocolVariant.LG_CLASSIC, repeatCount = 1)

        // 2 (header) + 28*2 (bits) + 2 (end mark + trailing space) = 60
        assertEquals(60, lg2.size)
        assertEquals(60, lgClassic.size)
        assertEquals(0, lg2.size % 2)

        // LG2 header
        assertEquals(3200, lg2[0])
        assertEquals(9900, lg2[1])
        // First 4 bits = 1, 0, 0, 0 (0x8)
        assertEquals(480, lg2[2])
        assertEquals(1600, lg2[3]) // bit 27 = 1
        assertEquals(550, lg2[5])  // bit 26 = 0
        assertEquals(550, lg2[7])  // bit 25 = 0
        assertEquals(550, lg2[9])  // bit 24 = 0

        // Classic LG header
        assertEquals(8500, lgClassic[0])
        assertEquals(4250, lgClassic[1])
    }
}
