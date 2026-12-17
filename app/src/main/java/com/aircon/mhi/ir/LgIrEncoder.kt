package com.aircon.mhi.ir

/**
 * Pure-Kotlin LG 28-bit Air Conditioner IR encoder.
 *
 * Bit layout, checksums, and command codes are ported from and verified against:
 *  - crankyoldgit/IRremoteESP8266 (ir_LG.h / ir_LG.cpp)
 *
 * 28-bit frame structure (transmitted MSB-first, bit 27 down to bit 0):
 *  - Bits 27..20: Signature (0x88)
 *  - Bits 19..18: Power (0 = ON, 3 = OFF)
 *  - Bits 17..15: Reserved (0)
 *  - Bits 14..12: Mode (0=Cool, 1=Dry, 2=Fan, 3=Auto, 4=Heat)
 *  - Bits 11..8 : Temperature (degreesC - 15; 16..30 -> 1..15)
 *  - Bits 7..4  : Fan speed
 *  - Bits 3..0  : 4-bit checksum = sum of the four command nibbles (bits 19..4) mod 16
 */
object LgIrEncoder {

    private const val SIGNATURE = 0x88

    private const val MODE_COOL = 0
    private const val MODE_DRY = 1
    private const val MODE_FAN = 2
    private const val MODE_AUTO = 3
    private const val MODE_HEAT = 4

    private const val FAN_LOWEST = 0
    private const val FAN_LOW = 1
    private const val FAN_MED = 2
    private const val FAN_MAX = 4
    private const val FAN_AUTO = 5
    private const val FAN_LOW_ALT = 9   // AKB74955603
    private const val FAN_HIGH_ALT = 10 // AKB74955603

    const val CMD_OFF: Int = 0x88C0051
    const val CMD_LIGHT_TOGGLE: Int = 0x88C00A6
    const val CMD_JET_COOL: Int = 0x8810089
    const val CMD_SWING_V_TOGGLE: Int = 0x8810001

    const val CMD_SWING_V_LOWEST: Int = 0x8813048
    const val CMD_SWING_V_LOW: Int = 0x8813059
    const val CMD_SWING_V_MIDDLE: Int = 0x881306A
    const val CMD_SWING_V_UPPER_MID: Int = 0x881307B
    const val CMD_SWING_V_HIGH: Int = 0x881308C
    const val CMD_SWING_V_HIGHEST: Int = 0x881309D
    const val CMD_SWING_V_AUTO: Int = 0x8813149
    const val CMD_SWING_V_OFF: Int = 0x881315A

    const val CMD_SWING_H_AUTO: Int = 0x881316B
    const val CMD_SWING_H_OFF: Int = 0x881317C

    /**
     * Computes LG's 4-bit checksum: sum of the 4 nibbles of the 16-bit command (bits 19..4).
     */
    fun calcChecksum(codeWithoutChecksum: Int): Int {
        val command16 = (codeWithoutChecksum ushr 4) and 0xFFFF
        val sum = (command16 and 0xF) +
            ((command16 ushr 4) and 0xF) +
            ((command16 ushr 8) and 0xF) +
            ((command16 ushr 12) and 0xF)
        return sum and 0xF
    }

    fun hasValidChecksum(code28: Int): Boolean =
        (code28 and 0xF) == calcChecksum(code28)

    /**
     * Encodes an [LgAcState] into a 28-bit LG command code.
     * When [LgAcState.power] is false, returns the dedicated LG OFF command [CMD_OFF].
     */
    fun encodeStateCode(state: LgAcState, config: LgIrConfig = LgIrConfig()): Int {
        if (!state.power) return CMD_OFF

        val modeBits = when (state.mode) {
            AcMode.COOL -> MODE_COOL
            AcMode.DRY -> MODE_DRY
            AcMode.FAN -> MODE_FAN
            AcMode.AUTO -> MODE_AUTO
            AcMode.HEAT -> MODE_HEAT
        }

        val clampedTemp = state.temperatureC.coerceIn(LgAcState.MIN_TEMP_C, LgAcState.MAX_TEMP_C)
        val tempBits = (clampedTemp - 15) and 0xF

        val fanBits = when (state.fanSpeed) {
            LgFanSpeed.AUTO -> FAN_AUTO
            LgFanSpeed.LOWEST -> FAN_LOWEST
            LgFanSpeed.LOW -> if (config.useExtendedFanCodes) FAN_LOW_ALT else FAN_LOW
            LgFanSpeed.MED -> FAN_MED
            LgFanSpeed.HIGH -> if (config.useExtendedFanCodes) FAN_HIGH_ALT else FAN_MAX
            LgFanSpeed.MAX -> FAN_MAX
        }

        val body = (SIGNATURE shl 20) or
            (modeBits shl 12) or
            (tempBits shl 8) or
            (fanBits shl 4)

        return body or calcChecksum(body)
    }

    fun encodeSwingVCode(swingV: LgSwingV): Int = when (swingV) {
        LgSwingV.AUTO_SWING -> CMD_SWING_V_AUTO
        LgSwingV.OFF -> CMD_SWING_V_OFF
        LgSwingV.HIGHEST -> CMD_SWING_V_HIGHEST
        LgSwingV.HIGH -> CMD_SWING_V_HIGH
        LgSwingV.UPPER_MID -> CMD_SWING_V_UPPER_MID
        LgSwingV.MIDDLE -> CMD_SWING_V_MIDDLE
        LgSwingV.LOW -> CMD_SWING_V_LOW
        LgSwingV.LOWEST -> CMD_SWING_V_LOWEST
    }

    fun encodeSwingHCode(autoSwing: Boolean): Int =
        if (autoSwing) CMD_SWING_H_AUTO else CMD_SWING_H_OFF

    /**
     * Converts a 28-bit LG code into alternating mark/space microsecond durations
     * (MSB-first) for Android's [android.hardware.ConsumerIrManager.transmit].
     * Always produces an even-length [IntArray] (60 entries per frame).
     */
    fun toRawTimings(
        code28: Int,
        variant: LgProtocolVariant = LgProtocolVariant.LG2_MODERN,
        repeatCount: Int = 1
    ): IntArray {
        val repeats = repeatCount.coerceIn(1, 3)
        // 2 (header) + 28 * 2 (data bits) + 2 (end mark + trailing space) = 60
        val perFrame = 2 + (28 * 2) + 2
        val timings = IntArray(perFrame * repeats)
        var idx = 0

        for (r in 0 until repeats) {
            timings[idx++] = variant.hdrMarkUs
            timings[idx++] = variant.hdrSpaceUs

            for (bit in 27 downTo 0) {
                timings[idx++] = variant.bitMarkUs
                val isOne = ((code28 ushr bit) and 0x1) != 0
                timings[idx++] = if (isOne) variant.oneSpaceUs else variant.zeroSpaceUs
            }

            timings[idx++] = variant.bitMarkUs
            timings[idx++] = variant.trailingSpaceUs
        }

        return timings
    }

    fun formatHex(code28: Int): String = "0x%07X".format(code28 and 0x0FFFFFFF)
}
