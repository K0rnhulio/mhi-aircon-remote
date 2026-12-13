package com.aircon.mhi.ir

/**
 * Pure-Kotlin Mitsubishi Heavy Industries (MHI) IR protocol encoder.
 *
 * Byte layouts and inverted byte-pair checksums are ported from and verified against:
 *  - ToniA/arduino-heatpumpir (MitsubishiHeavyHeatpumpIR.cpp)
 *  - crankyoldgit/IRremoteESP8266 (ir_MitsubishiHeavy.cpp / .h)
 *
 * Wire encoding convention used here (matching HeatpumpIR):
 *  - LSB-first per byte
 *  - Logical '1' = bitMark + long space (~1200 µs)
 *  - Logical '0' = bitMark + short space (~400 µs)
 *  - Note: IRremoteESP8266 stores bitwise-inverted bytes and swaps 1/0 spaces,
 *    producing the exact same physical infrared pulse stream.
 */
object MhiIrEncoder {

    // Operating modes (HeatpumpIR non-inverted representation)
    private const val MODE_AUTO = 0x07
    private const val MODE_HEAT = 0x03
    private const val MODE_COOL = 0x06
    private const val MODE_DRY = 0x05
    private const val MODE_FAN = 0x04
    private const val ZMP_MODE_FAN = 0xD4

    private const val POWER_ON = 0x00
    private const val POWER_OFF = 0x08

    // 88-bit ZJ / ZMP fan speeds (upper 3 bits of byte 7)
    private const val FAN88_AUTO = 0xE0
    private const val FAN88_LOW = 0xA0
    private const val FAN88_MED = 0x80
    private const val FAN88_HIGH = 0x60
    private const val ZJ_HIPOWER = 0x40
    private const val ZMP_HIPOWER = 0x20
    private const val FAN88_ECONO = 0x00

    // 88-bit vertical swing (split across byte 5 bit 1 & byte 7 bits 3..4)
    private const val VS88_SWING = 0x0A
    private const val VS88_UP = 0x02
    private const val VS88_MUP = 0x18
    private const val VS88_MIDDLE = 0x10
    private const val VS88_MDOWN = 0x08
    private const val VS88_DOWN = 0x00
    private const val VS88_STOP = 0x1A

    // 88-bit horizontal swing (byte 5 bits 2,3,6,7)
    private const val HS88_SWING = 0x4C
    private const val HS88_MIDDLE = 0x48
    private const val HS88_LEFT = 0xC8
    private const val HS88_MLEFT = 0x88
    private const val HS88_MRIGHT = 0x08
    private const val HS88_RIGHT = 0xC4
    private const val HS88_STOP = 0xCC
    private const val HS88_3DAUTO = 0x04

    private const val CLEAN_ON = 0x00
    private const val CLEAN88_OFF = 0x20

    // 152-bit ZM constants
    private const val ZM_FAN_AUTO = 0x0F
    private const val ZM_FAN_LOW = 0x0E
    private const val ZM_FAN_MED = 0x0D
    private const val ZM_FAN_HIGH = 0x0C
    private const val ZM_FAN_HIPOWER = 0x07
    private const val ZM_FAN_ECONO = 0x09

    private const val ZM_VS_SWING = 0xE0
    private const val ZM_VS_UP = 0xC0
    private const val ZM_VS_MUP = 0xA0
    private const val ZM_VS_MIDDLE = 0x80
    private const val ZM_VS_MDOWN = 0x60
    private const val ZM_VS_DOWN = 0x40
    private const val ZM_VS_STOP = 0x20

    private const val ZM_HS_SWING = 0x0F
    private const val ZM_HS_MIDDLE = 0x0C
    private const val ZM_HS_LEFT = 0x0E
    private const val ZM_HS_MLEFT = 0x0D
    private const val ZM_HS_MRIGHT = 0x0B
    private const val ZM_HS_RIGHT = 0x0A
    private const val ZM_HS_STOP = 0x07

    private const val ZM_CLEAN_OFF = 0x60
    private const val ZM_3DAUTO_ON = 0x00
    private const val ZM_3DAUTO_OFF = 0x12
    private const val ZM_SILENT_ON = 0x00
    private const val ZM_SILENT_OFF = 0x80

    /**
     * Builds the raw MHI IR byte payload (11 bytes for 88-bit variants, 19 bytes for 152-bit).
     */
    fun encodeBytes(state: AcState, variant: MhiProtocolVariant): ByteArray = when (variant) {
        MhiProtocolVariant.ZMP_88 -> encode88Bit(state, isZmp = true)
        MhiProtocolVariant.ZJ_88 -> encode88Bit(state, isZmp = false)
        MhiProtocolVariant.ZM_152 -> encode152Bit(state)
    }

    /**
     * Converts raw MHI bytes into alternating mark/space microsecond durations
     * ready for Android's [android.hardware.ConsumerIrManager.transmit].
     *
     * Always produces an even-length [IntArray] for maximum compatibility with
     * Qualcomm / Vivo / OriginOS IR HAL implementations.
     */
    fun toRawTimings(
        bytes: ByteArray,
        timing: TimingProfile = TimingProfile.STANDARD,
        repeatCount: Int = 1
    ): IntArray {
        val repeats = repeatCount.coerceIn(1, 3)
        // Per frame: 2 (header) + bytes.size * 8 * 2 (bits) + 2 (end mark + trailing space)
        val perFrameLen = 2 + (bytes.size * 8 * 2) + 2
        val result = IntArray(perFrameLen * repeats)
        var idx = 0

        for (r in 0 until repeats) {
            result[idx++] = timing.hdrMarkUs
            result[idx++] = timing.hdrSpaceUs

            for (b in bytes) {
                var value = b.toInt() and 0xFF
                for (bit in 0 until 8) {
                    result[idx++] = timing.bitMarkUs
                    result[idx++] = if ((value and 0x01) != 0) timing.oneSpaceUs else timing.zeroSpaceUs
                    value = value ushr 1
                }
            }

            result[idx++] = timing.bitMarkUs
            result[idx++] = timing.trailingSpaceUs
        }

        return result
    }

    /**
     * Convenience helper that encodes [state] using [config] directly into microsecond timings.
     */
    fun encodeToTimings(state: AcState, config: IrConfig): Pair<ByteArray, IntArray> {
        val bytes = encodeBytes(state, config.protocol)
        val timings = toRawTimings(bytes, config.timingProfile, config.repeatCount)
        return bytes to timings
    }

    fun formatHex(bytes: ByteArray): String =
        bytes.joinToString(" ") { "%02X".format(it.toInt() and 0xFF) }

    /**
     * Verifies MHI's inverted byte-pair integrity rule (bytes 5/6, 7/8, 9/10, ...).
     */
    fun hasValidInvertedPairs(bytes: ByteArray): Boolean {
        if (bytes.size < 7) return false
        var i = 5
        while (i + 1 < bytes.size) {
            val a = bytes[i].toInt() and 0xFF
            val b = bytes[i + 1].toInt() and 0xFF
            if ((a xor b) != 0xFF) return false
            i += 2
        }
        return true
    }

    private fun encode88Bit(state: AcState, isZmp: Boolean): ByteArray {
        val frame = IntArray(11)
        // Signature bytes 0..4
        frame[0] = 0x52
        frame[1] = 0xAE
        frame[2] = 0xC3
        frame[3] = 0x26
        frame[4] = 0xD9
        // Base template bits
        frame[5] = 0x11
        frame[7] = 0x07
        frame[9] = 0x00

        val clampedTemp = state.temperatureC.coerceIn(AcState.MIN_TEMP_C, AcState.MAX_TEMP_C)

        var powerBits = if (state.power) POWER_ON else POWER_OFF
        var cleanBits = CLEAN88_OFF
        if (state.clean && !state.power &&
            (state.mode == AcMode.AUTO || state.mode == AcMode.COOL || state.mode == AcMode.DRY)
        ) {
            powerBits = POWER_ON
            cleanBits = CLEAN_ON
        }

        val modeBits: Int
        val tempBits: Int
        when (state.mode) {
            AcMode.AUTO -> {
                modeBits = MODE_AUTO
                tempBits = if (isZmp) {
                    // ZMP AUTO mode uses offset from 0x80 (neutral = 0x80)
                    val offset = (clampedTemp - 24).coerceIn(-6, 6)
                    (0x80 - (0x10 * offset)) and 0xF0
                } else {
                    encodeTempHighNibble(clampedTemp)
                }
            }
            AcMode.COOL -> {
                modeBits = MODE_COOL
                tempBits = encodeTempHighNibble(clampedTemp)
            }
            AcMode.DRY -> {
                modeBits = MODE_DRY
                tempBits = encodeTempHighNibble(clampedTemp)
            }
            AcMode.HEAT -> {
                modeBits = MODE_HEAT
                tempBits = encodeTempHighNibble(clampedTemp)
            }
            AcMode.FAN -> {
                if (isZmp) {
                    // ZMP encodes FAN mode as 0xD4 with no separate temp nibble
                    modeBits = ZMP_MODE_FAN
                    tempBits = 0x00
                } else {
                    modeBits = MODE_FAN
                    tempBits = encodeTempHighNibble(clampedTemp)
                }
            }
        }

        val fanBits = when (state.fanSpeed) {
            FanSpeed.AUTO -> FAN88_AUTO
            FanSpeed.LOW -> FAN88_LOW
            FanSpeed.MED -> FAN88_MED
            FanSpeed.HIGH -> FAN88_HIGH
            FanSpeed.HI_POWER -> if (isZmp) ZMP_HIPOWER else ZJ_HIPOWER
            FanSpeed.ECONO -> FAN88_ECONO
        }

        val swingVBits = when (state.swingV) {
            SwingV.AUTO_SWING -> VS88_SWING
            SwingV.STOP -> VS88_STOP
            SwingV.HIGHEST -> VS88_UP
            SwingV.HIGH -> VS88_MUP
            SwingV.MIDDLE -> VS88_MIDDLE
            SwingV.LOW -> VS88_MDOWN
            SwingV.LOWEST -> VS88_DOWN
        }

        val swingHBits = if (isZmp) {
            HS88_STOP
        } else if (state.threeDAuto &&
            (state.mode == AcMode.AUTO || state.mode == AcMode.COOL || state.mode == AcMode.HEAT)
        ) {
            HS88_3DAUTO
        } else {
            when (state.swingH) {
                SwingH.STOP -> HS88_STOP
                SwingH.AUTO_SWING -> HS88_SWING
                SwingH.LEFT -> HS88_LEFT
                SwingH.MID_LEFT -> HS88_MLEFT
                SwingH.MIDDLE -> HS88_MIDDLE
                SwingH.MID_RIGHT -> HS88_MRIGHT
                SwingH.RIGHT -> HS88_RIGHT
                SwingH.THREE_D -> HS88_3DAUTO
            }
        }

        frame[5] = frame[5] or swingHBits or (swingVBits and 0x02) or cleanBits
        frame[7] = frame[7] or fanBits or (swingVBits and 0x18)
        frame[9] = frame[9] or modeBits or powerBits or tempBits

        // Inverted byte pairs (error detection)
        frame[6] = frame[5].inv() and 0xFF
        frame[8] = frame[7].inv() and 0xFF
        frame[10] = frame[9].inv() and 0xFF

        return ByteArray(11) { (frame[it] and 0xFF).toByte() }
    }

    private fun encode152Bit(state: AcState): ByteArray {
        val frame = intArrayOf(
            0x52, 0xAE, 0xC3, 0x1A, 0xE5,
            0x90, 0x00,
            0xF0, 0x00,
            0xF0, 0x00,
            0x0D, 0x00,
            0x10, 0x00,
            0xFF, 0x00,
            0x7B, 0x00
        )

        val clampedTemp = state.temperatureC.coerceIn(AcState.MIN_TEMP_C, AcState.MAX_TEMP_C)

        var powerBits = if (state.power) POWER_ON else POWER_OFF
        var cleanBits = ZM_CLEAN_OFF
        if (state.clean && !state.power &&
            (state.mode == AcMode.AUTO || state.mode == AcMode.COOL || state.mode == AcMode.DRY)
        ) {
            powerBits = POWER_ON
            cleanBits = CLEAN_ON
        }

        val modeBits = when (state.mode) {
            AcMode.AUTO -> MODE_AUTO
            AcMode.COOL -> MODE_COOL
            AcMode.DRY -> MODE_DRY
            AcMode.FAN -> MODE_FAN
            AcMode.HEAT -> MODE_HEAT
        }

        val tempBits = (clampedTemp - 17).inv() and 0x0F

        val fanBits = when (state.fanSpeed) {
            FanSpeed.AUTO -> ZM_FAN_AUTO
            FanSpeed.LOW -> ZM_FAN_LOW
            FanSpeed.MED -> ZM_FAN_MED
            FanSpeed.HIGH -> ZM_FAN_HIGH
            FanSpeed.HI_POWER -> ZM_FAN_HIPOWER
            FanSpeed.ECONO -> ZM_FAN_ECONO
        }

        val swingVBits = when (state.swingV) {
            SwingV.AUTO_SWING -> ZM_VS_SWING
            SwingV.STOP -> ZM_VS_STOP
            SwingV.HIGHEST -> ZM_VS_UP
            SwingV.HIGH -> ZM_VS_MUP
            SwingV.MIDDLE -> ZM_VS_MIDDLE
            SwingV.LOW -> ZM_VS_MDOWN
            SwingV.LOWEST -> ZM_VS_DOWN
        }

        val swingHBits = when (state.swingH) {
            SwingH.STOP -> ZM_HS_STOP
            SwingH.AUTO_SWING -> ZM_HS_SWING
            SwingH.LEFT -> ZM_HS_LEFT
            SwingH.MID_LEFT -> ZM_HS_MLEFT
            SwingH.MIDDLE -> ZM_HS_MIDDLE
            SwingH.MID_RIGHT -> ZM_HS_MRIGHT
            SwingH.RIGHT -> ZM_HS_RIGHT
            SwingH.THREE_D -> ZM_HS_SWING
        }

        val threeDAllowed = state.mode != AcMode.DRY && state.mode != AcMode.FAN
        val threeDBits = if ((state.threeDAuto || state.swingH == SwingH.THREE_D) && threeDAllowed) {
            ZM_3DAUTO_ON
        } else {
            ZM_3DAUTO_OFF
        }

        val silentBits = if (state.silent && threeDAllowed) ZM_SILENT_ON else ZM_SILENT_OFF

        frame[5] = frame[5] or modeBits or powerBits or cleanBits
        frame[7] = frame[7] or tempBits
        frame[9] = frame[9] or fanBits
        frame[11] = frame[11] or swingVBits or threeDBits
        // Byte 13 in ZM holds SwingH in lower nibble (HeatpumpIR also ORs 0x10 base)
        frame[13] = 0xF0 or swingHBits
        // Byte 15: bit 7 = Silent (active low), keep bits 0..6 = 1 (0x7F)
        frame[15] = 0x7F or silentBits

        // Inverted byte pairs
        frame[6] = frame[5].inv() and 0xFF
        frame[8] = frame[7].inv() and 0xFF
        frame[10] = frame[9].inv() and 0xFF
        frame[12] = frame[11].inv() and 0xFF
        frame[14] = frame[13].inv() and 0xFF
        frame[16] = frame[15].inv() and 0xFF
        frame[18] = frame[17].inv() and 0xFF

        return ByteArray(19) { (frame[it] and 0xFF).toByte() }
    }

    private fun encodeTempHighNibble(tempC: Int): Int {
        // Maps 17..31 -> (~((tempC - 17) << 4)) & 0xF0
        return ((tempC - 17) shl 4).inv() and 0xF0
    }
}
