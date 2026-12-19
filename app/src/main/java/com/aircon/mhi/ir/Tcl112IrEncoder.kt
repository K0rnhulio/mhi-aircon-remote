package com.aircon.mhi.ir

/**
 * Pure-Kotlin TCL 112-bit (14-byte) Air Conditioner IR protocol encoder.
 *
 * Used by TCL split ACs and TCL-manufactured OEM units such as the 2026 LG IFC12M1N
 * (Made in Indonesia, 77.7 x 25.0 x 20.1 cm chassis, 22013-xxxxxx factory remote).
 *
 * Byte layout, checksum, and pulse timings are ported from and verified against:
 *  - crankyoldgit/IRremoteESP8266 (ir_Tcl.h / ir_Tcl.cpp)
 *
 * Wire encoding:
 *  - LSB-first per byte
 *  - 38 kHz carrier (36 kHz optional)
 *  - Header: 3000 µs mark / 1650 µs space
 *  - Bit mark: 500 µs; '1' space: 1050 µs; '0' space: 325 µs
 *  - Checksum (byte 13): sum of bytes 0..12 mod 256
 */
object Tcl112IrEncoder {

    const val HDR_MARK_US = 3000
    const val HDR_SPACE_US = 1650
    const val BIT_MARK_US = 500
    const val ONE_SPACE_US = 1050
    const val ZERO_SPACE_US = 325
    const val TRAILING_SPACE_US = 15000

    private const val MODE_HEAT = 1
    private const val MODE_DRY = 2
    private const val MODE_COOL = 3
    private const val MODE_FAN = 7
    private const val MODE_AUTO = 8

    private const val FAN_AUTO = 0b000
    private const val FAN_MIN = 0b001  // Quiet / Night
    private const val FAN_LOW = 0b010
    private const val FAN_MED = 0b011
    private const val FAN_HIGH = 0b101

    private const val SWING_V_OFF = 0b000
    private const val SWING_V_HIGHEST = 0b001
    private const val SWING_V_HIGH = 0b010
    private const val SWING_V_MIDDLE = 0b011
    private const val SWING_V_LOW = 0b100
    private const val SWING_V_LOWEST = 0b101
    private const val SWING_V_ON = 0b111

    fun calcChecksum(bytes: ByteArray): Int {
        var sum = 0
        for (i in 0 until (bytes.size - 1)) {
            sum += bytes[i].toInt() and 0xFF
        }
        return sum and 0xFF
    }

    fun hasValidChecksum(bytes: ByteArray): Boolean =
        bytes.size == 14 && (bytes[13].toInt() and 0xFF) == calcChecksum(bytes)

    /**
     * Encodes [LgAcState] into a 14-byte (112-bit) TCL112AC frame.
     *
     * @param isTclFlag Sets bit 7 of byte 12 (`true` = standard TCL / TAC09CHSD,
     *                  `false` = GZ055BE1 variant).
     */
    fun encodeBytes(state: LgAcState, isTclFlag: Boolean = true): ByteArray {
        val frame = IntArray(14)

        // Signature bytes 0..2 + MsgType = Normal (0x01) + byte 4 (0x00)
        frame[0] = 0x23
        frame[1] = 0xCB
        frame[2] = 0x26
        frame[3] = 0x01
        frame[4] = 0x00

        // Byte 5: base 0x20 | Power (bit 2) | LightOff (bit 6, cleared when light ON) | Econo (bit 7)
        val powerBit = if (state.power) 0x04 else 0x00
        val lightOffBit = if (!state.lightOn) 0x40 else 0x00
        frame[5] = 0x20 or powerBit or lightOffBit

        // Byte 6: Mode (bits 0..3) | Health (bit 4) | Turbo (bit 5)
        val modeBits = when (state.mode) {
            AcMode.HEAT -> MODE_HEAT
            AcMode.DRY -> MODE_DRY
            AcMode.COOL -> MODE_COOL
            AcMode.FAN -> MODE_FAN
            AcMode.AUTO -> MODE_AUTO
        }
        val turboBit = if (state.jetCool) 0x20 else 0x00
        frame[6] = modeBits or turboBit

        // Byte 7: Temp = 31 - tempC (bits 0..3)
        val clampedTemp = state.temperatureC.coerceIn(16, 31)
        frame[7] = (31 - clampedTemp) and 0x0F

        // Byte 8: base 0x40 | Fan (bits 0..2) | SwingV (bits 3..5)
        val fanBits = when {
            state.jetCool -> FAN_HIGH
            state.mode == AcMode.FAN -> FAN_HIGH
            else -> when (state.fanSpeed) {
                LgFanSpeed.AUTO -> FAN_AUTO
                LgFanSpeed.LOWEST -> FAN_MIN
                LgFanSpeed.LOW -> FAN_LOW
                LgFanSpeed.MED -> FAN_MED
                LgFanSpeed.HIGH, LgFanSpeed.MAX -> FAN_HIGH
            }
        }
        val swingVBits = if (state.jetCool) {
            SWING_V_ON
        } else {
            when (state.swingV) {
                LgSwingV.AUTO_SWING -> SWING_V_ON
                LgSwingV.OFF -> SWING_V_OFF
                LgSwingV.HIGHEST -> SWING_V_HIGHEST
                LgSwingV.HIGH, LgSwingV.UPPER_MID -> SWING_V_HIGH
                LgSwingV.MIDDLE -> SWING_V_MIDDLE
                LgSwingV.LOW -> SWING_V_LOW
                LgSwingV.LOWEST -> SWING_V_LOWEST
            }
        }
        frame[8] = 0x40 or fanBits or (swingVBits shl 3)

        // Bytes 9..11: timers unused (0x00)
        frame[9] = 0x00
        frame[10] = 0x00
        frame[11] = 0x00

        // Byte 12: SwingH (bit 3) | HalfDegree (bit 5) | isTcl (bit 7)
        val swingHBit = if (state.swingH) 0x08 else 0x00
        val tclBit = if (isTclFlag) 0x80 else 0x00
        frame[12] = swingHBit or tclBit

        val bytes = ByteArray(14) { (frame[it] and 0xFF).toByte() }
        bytes[13] = calcChecksum(bytes).toByte()
        return bytes
    }

    /**
     * Converts a 14-byte TCL112AC frame into alternating mark/space microsecond durations
     * (LSB-first) for Android's [android.hardware.ConsumerIrManager.transmit].
     * Always produces an even-length [IntArray] (228 entries per frame).
     */
    fun toRawTimings(bytes: ByteArray, repeatCount: Int = 1): IntArray {
        val repeats = repeatCount.coerceIn(1, 3)
        // 2 (header) + 14*8*2 (224 bit entries) + 2 (end mark + trailing space) = 228
        val perFrame = 2 + (bytes.size * 8 * 2) + 2
        val result = IntArray(perFrame * repeats)
        var idx = 0

        for (r in 0 until repeats) {
            result[idx++] = HDR_MARK_US
            result[idx++] = HDR_SPACE_US

            for (b in bytes) {
                var value = b.toInt() and 0xFF
                for (bit in 0 until 8) {
                    result[idx++] = BIT_MARK_US
                    result[idx++] = if ((value and 0x01) != 0) ONE_SPACE_US else ZERO_SPACE_US
                    value = value ushr 1
                }
            }

            result[idx++] = BIT_MARK_US
            result[idx++] = TRAILING_SPACE_US
        }

        return result
    }

    fun formatHex(bytes: ByteArray): String =
        bytes.joinToString(" ") { "%02X".format(it.toInt() and 0xFF) }
}
