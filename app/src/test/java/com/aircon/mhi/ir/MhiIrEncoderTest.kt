package com.aircon.mhi.ir

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MhiIrEncoderTest {

    @Test
    fun zmp88_cool24_matchesReferenceWaveformAndIrRemoteEsp8266() {
        val state = AcState(
            power = true,
            mode = AcMode.COOL,
            temperatureC = 24,
            fanSpeed = FanSpeed.AUTO,
            swingV = SwingV.STOP
        )
        val bytes = MhiIrEncoder.encodeBytes(state, MhiProtocolVariant.ZMP_88)

        assertEquals(11, bytes.size)
        assertTrue("Inverted byte pairs must be valid", MhiIrEncoder.hasValidInvertedPairs(bytes))

        // Signature 52 AE C3 26 D9, byte5=FF, byte6=00, byte7=FF, byte8=00, byte9=86, byte10=79
        val expected = byteArrayOf(
            0x52.toByte(), 0xAE.toByte(), 0xC3.toByte(), 0x26.toByte(), 0xD9.toByte(),
            0xFF.toByte(), 0x00.toByte(),
            0xFF.toByte(), 0x00.toByte(),
            0x86.toByte(), 0x79.toByte()
        )
        assertArrayEquals(expected, bytes)

        // Cross-check bitwise inversion against IRremoteESP8266 MITSUBISHI_HEAVY_88:
        // ~0x52=0xAD, ~0xAE=0x51, ~0xC3=0x3C, ~0x26=0xD9, ~0xD9=0x26
        // ~0x86 = 0x79 -> Mode=1 (Cool), Power=1 (On), Temp=7 (24-17)
        val espByte9 = (bytes[9].toInt().inv()) and 0xFF
        assertEquals(1, espByte9 and 0x07)         // kMitsubishiHeavyCool
        assertEquals(1, (espByte9 ushr 3) and 0x01) // Power ON
        assertEquals(24 - 17, (espByte9 ushr 4) and 0x0F)
    }

    @Test
    fun zmp88_powerOff_setsPowerOffBit() {
        val state = AcState(
            power = false,
            mode = AcMode.COOL,
            temperatureC = 24,
            fanSpeed = FanSpeed.AUTO,
            swingV = SwingV.STOP
        )
        val bytes = MhiIrEncoder.encodeBytes(state, MhiProtocolVariant.ZMP_88)

        assertTrue(MhiIrEncoder.hasValidInvertedPairs(bytes))
        // 0x86 | 0x08 (POWER_OFF) = 0x8E; inverted = 0x71
        assertEquals(0x8E, bytes[9].toInt() and 0xFF)
        assertEquals(0x71, bytes[10].toInt() and 0xFF)
    }

    @Test
    fun zmp88_hiPowerDiffersFromZj88_hiPower() {
        val state = AcState(
            power = true,
            mode = AcMode.COOL,
            temperatureC = 22,
            fanSpeed = FanSpeed.HI_POWER,
            swingV = SwingV.STOP
        )
        val zmpBytes = MhiIrEncoder.encodeBytes(state, MhiProtocolVariant.ZMP_88)
        val zjBytes = MhiIrEncoder.encodeBytes(state, MhiProtocolVariant.ZJ_88)

        assertTrue(MhiIrEncoder.hasValidInvertedPairs(zmpBytes))
        assertTrue(MhiIrEncoder.hasValidInvertedPairs(zjBytes))

        // Byte 7: 0x07 | 0x18 (VS_STOP) | fanBits
        // ZMP HiPower = 0x20 -> 0x3F; ZJ HiPower = 0x40 -> 0x5F
        assertEquals(0x3F, zmpBytes[7].toInt() and 0xFF)
        assertEquals(0x5F, zjBytes[7].toInt() and 0xFF)
    }

    @Test
    fun zmp88_fanMode_usesZmpSpecialByte() {
        val state = AcState(
            power = true,
            mode = AcMode.FAN,
            temperatureC = 24,
            fanSpeed = FanSpeed.MED
        )
        val bytes = MhiIrEncoder.encodeBytes(state, MhiProtocolVariant.ZMP_88)

        assertTrue(MhiIrEncoder.hasValidInvertedPairs(bytes))
        assertEquals(0xD4, bytes[9].toInt() and 0xFF)
        assertEquals(0x2B, bytes[10].toInt() and 0xFF)
    }

    @Test
    fun zm152_cool24_hasValidSignatureAndInvertedPairs() {
        val state = AcState(
            power = true,
            mode = AcMode.COOL,
            temperatureC = 24,
            fanSpeed = FanSpeed.AUTO,
            swingV = SwingV.STOP,
            swingH = SwingH.STOP,
            silent = false,
            threeDAuto = false
        )
        val bytes = MhiIrEncoder.encodeBytes(state, MhiProtocolVariant.ZM_152)

        assertEquals(19, bytes.size)
        assertTrue(MhiIrEncoder.hasValidInvertedPairs(bytes))

        // Signature: 52 AE C3 1A E5
        assertEquals(0x52, bytes[0].toInt() and 0xFF)
        assertEquals(0xAE, bytes[1].toInt() and 0xFF)
        assertEquals(0xC3, bytes[2].toInt() and 0xFF)
        assertEquals(0x1A, bytes[3].toInt() and 0xFF)
        assertEquals(0xE5, bytes[4].toInt() and 0xFF)

        // Byte 5 inverted should have Mode=1 (Cool), Power=1 (On)
        val espByte5 = (bytes[5].toInt().inv()) and 0xFF
        assertEquals(1, espByte5 and 0x07)
        assertEquals(1, (espByte5 ushr 3) and 0x01)

        // Byte 7 inverted should have Temp = 24 - 17 = 7
        val espByte7 = (bytes[7].toInt().inv()) and 0xFF
        assertEquals(7, espByte7 and 0x0F)

        // Byte 11 should be 0x3F (~0xC0: SwingV=Off=6, 3D=0)
        assertEquals(0x3F, bytes[11].toInt() and 0xFF)
    }

    @Test
    fun toRawTimings_hasExpectedEvenLengthAndHeader() {
        val state = AcState(power = true, mode = AcMode.COOL, temperatureC = 24)
        val bytes = MhiIrEncoder.encodeBytes(state, MhiProtocolVariant.ZMP_88)
        val timings = MhiIrEncoder.toRawTimings(bytes, TimingProfile.STANDARD, repeatCount = 1)

        // 2 (header) + 88*2 (bits) + 2 (end mark + trailing space) = 180
        assertEquals(180, timings.size)
        assertEquals(0, timings.size % 2)
        assertEquals(3200, timings[0])
        assertEquals(1600, timings[1])
        assertEquals(400, timings[timings.size - 2])
        assertEquals(12000, timings[timings.size - 1])

        // Verify repeatCount = 2 doubles length
        val repeated = MhiIrEncoder.toRawTimings(bytes, TimingProfile.PRECISE, repeatCount = 2)
        assertEquals(360, repeated.size)
        assertEquals(3140, repeated[0])
        assertEquals(3140, repeated[180])
    }
}
