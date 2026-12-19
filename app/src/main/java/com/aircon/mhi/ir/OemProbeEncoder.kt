package com.aircon.mhi.ir

/**
 * Verified single-shot discovery probe signals for major OEM / regional AC protocols
 * (ported from crankyoldgit/IRremoteESP8266 unit tests).
 *
 * Used in the Test / Setup screen to identify unknown OEM AC boards (e.g. LG IFC12M1N)
 * in seconds by listening for the AC's confirmation beep.
 */
enum class OemProbeProtocol(
    val id: String,
    val title: String,
    val subtitle: String,
    val frequencyHz: Int = 38000
) {
    TCL96(
        id = "tcl96",
        title = "Probe 1: TCL 96-bit (GYKQ-58)",
        subtitle = "4-level PPM (1056/550 µs hdr) · Newer TCL / OEM"
    ),
    LG2_ALT_REPEAT(
        id = "lg2_alt_repeat",
        title = "Probe 2: LG2 Alt (0x8808956 + Repeat)",
        subtitle = "3200/9900 µs hdr + bit15 update flag + repeat burst"
    ),
    LG_NEC_HDR(
        id = "lg_nec_hdr",
        title = "Probe 3: LG Classic Alt (8950/4200 µs)",
        subtitle = "0x880095E with 8950/4200 µs header + repeat burst"
    ),
    COOLIX(
        id = "coolix",
        title = "Probe 4: Coolix / Midea 24×2",
        subtitle = "4692/4416 µs hdr · 0xB29F00 (Cool 17°C ON)"
    ),
    MIDEA_48(
        id = "midea48",
        title = "Probe 5: Midea 48-bit",
        subtitle = "4480/4480 µs hdr · 0xA19867FFFF7E (Cool ON)"
    ),
    GREE_YAW1F(
        id = "gree",
        title = "Probe 6: Gree 64-bit (YAW1F / YBOFB)",
        subtitle = "9000/4500 µs hdr · Cool 24°C ON (35+32 bits)"
    ),
    ELECTRA_AUX(
        id = "electra",
        title = "Probe 7: AUX / Electra 104-bit",
        subtitle = "9166/4470 µs hdr · 13-byte C3 frame (Cool ON)"
    ),
    KELON_HISENSE(
        id = "kelon",
        title = "Probe 8: Kelon / Hisense 48-bit",
        subtitle = "9000/4600 µs hdr · 0x82000683 (Cool 26°C ON)"
    )
}

data class ProbePacket(
    val protocol: OemProbeProtocol,
    val payloadHex: String,
    val bitLength: Int,
    val timings: IntArray
)

object OemProbeEncoder {

    fun buildProbe(protocol: OemProbeProtocol): ProbePacket = when (protocol) {
        OemProbeProtocol.TCL96 -> buildTcl96()
        OemProbeProtocol.LG2_ALT_REPEAT -> buildLg2AltRepeat()
        OemProbeProtocol.LG_NEC_HDR -> buildLgNecHdr()
        OemProbeProtocol.COOLIX -> buildCoolix()
        OemProbeProtocol.MIDEA_48 -> buildMidea48()
        OemProbeProtocol.GREE_YAW1F -> buildGree()
        OemProbeProtocol.ELECTRA_AUX -> buildElectra()
        OemProbeProtocol.KELON_HISENSE -> buildKelon()
    }

    /** TCL96AC (GYKQ-58) — 12 bytes, 2 bits per pulse via 4 space durations (IRremoteESP8266 #1810) */
    private fun buildTcl96(): ProbePacket {
        val state = byteArrayOf(
            0xB6.toByte(), 0x23, 0x00, 0x10, 0x85.toByte(), 0x09,
            0x63, 0x34, 0x00, 0x04, 0x00, 0x5A
        )
        val spaces = intArrayOf(360, 838, 2182, 1444)
        val list = ArrayList<Int>(100)
        list.add(1056)
        list.add(550)
        for (b in state) {
            var v = b.toInt() and 0xFF
            repeat(4) {
                val twoBits = (v ushr 6) and 0x03
                list.add(600)
                list.add(spaces[twoBits])
                v = (v shl 2) and 0xFF
            }
        }
        list.add(600)
        list.add(15000)
        return ProbePacket(
            protocol = OemProbeProtocol.TCL96,
            payloadHex = state.joinToString(" ") { "%02X".format(it.toInt() and 0xFF) },
            bitLength = 96,
            timings = list.toIntArray()
        )
    }

    /** LG2 0x8808956 (bit15=1 update/on) + LG2 repeat burst */
    private fun buildLg2AltRepeat(): ProbePacket {
        val code = 0x8808956 // Checksum: (0+8+9+5)=22 -> 0x6
        val list = ArrayList<Int>(66)
        list.add(3200)
        list.add(9900)
        for (bit in 27 downTo 0) {
            list.add(480)
            list.add(if (((code ushr bit) and 1) != 0) 1600 else 550)
        }
        list.add(480)
        list.add(39750)
        // Mandatory LG2 repeat burst
        list.add(3200)
        list.add(2250)
        list.add(480)
        list.add(15000)
        return ProbePacket(
            protocol = OemProbeProtocol.LG2_ALT_REPEAT,
            payloadHex = "0x8808956 (+rpt)",
            bitLength = 28,
            timings = list.toIntArray()
        )
    }

    /** LG 0x880095E with 8950/4200 µs header + repeat burst */
    private fun buildLgNecHdr(): ProbePacket {
        val code = 0x880095E
        val list = ArrayList<Int>(66)
        list.add(8950)
        list.add(4200)
        for (bit in 27 downTo 0) {
            list.add(550)
            list.add(if (((code ushr bit) and 1) != 0) 1600 else 550)
        }
        list.add(550)
        list.add(39750)
        list.add(8950)
        list.add(2250)
        list.add(550)
        list.add(15000)
        return ProbePacket(
            protocol = OemProbeProtocol.LG_NEC_HDR,
            payloadHex = "0x880095E (8950/4200)",
            bitLength = 28,
            timings = list.toIntArray()
        )
    }

    /** Coolix 24-bit (byte + inverted byte, sent twice) — 0xB29F00 = Power ON, Cool 17°C */
    private fun buildCoolix(): ProbePacket {
        val data = 0xB29F00
        val list = ArrayList<Int>(204)
        repeat(2) {
            list.add(4692)
            list.add(4416)
            for (shift in listOf(16, 8, 0)) {
                val seg = (data ushr shift) and 0xFF
                appendMsbByte(list, seg, 552, 1656, 552)
                appendMsbByte(list, seg xor 0xFF, 552, 1656, 552)
            }
            list.add(552)
            list.add(5244)
        }
        return ProbePacket(
            protocol = OemProbeProtocol.COOLIX,
            payloadHex = "0xB29F00 (×2)",
            bitLength = 48,
            timings = list.toIntArray()
        )
    }

    /** Midea 48-bit (normal + inverted 48-bit) — 0xA19867FFFF7E = Power ON, Cool */
    private fun buildMidea48(): ProbePacket {
        val data = 0xA19867FFFF7EL
        val list = ArrayList<Int>(204)
        var current = data
        repeat(2) {
            list.add(4480)
            list.add(4480)
            for (shift in 40 downTo 0 step 8) {
                val seg = ((current ushr shift) and 0xFFL).toInt()
                appendMsbByte(list, seg, 560, 1680, 560)
            }
            list.add(560)
            list.add(5600)
            current = current.inv()
        }
        return ProbePacket(
            protocol = OemProbeProtocol.MIDEA_48,
            payloadHex = "0xA19867FFFF7E",
            bitLength = 48,
            timings = list.toIntArray()
        )
    }

    /** Gree 64-bit (YAW1F): Cool 24°C ON — 09 08 20 50 00 20 00 D0 */
    private fun buildGree(): ProbePacket {
        val state = byteArrayOf(0x09, 0x08, 0x20, 0x50, 0x00, 0x20, 0x00, 0xD0.toByte())
        val list = ArrayList<Int>(142)
        list.add(9000)
        list.add(4500)
        for (i in 0 until 4) {
            appendLsbByte(list, state[i].toInt() and 0xFF, 620, 1600, 540)
        }
        // 3-bit mid-footer 0b010 (LSB-first: 0, 1, 0)
        list.add(620); list.add(540)
        list.add(620); list.add(1600)
        list.add(620); list.add(540)
        list.add(620); list.add(19980)
        for (i in 4 until 8) {
            appendLsbByte(list, state[i].toInt() and 0xFF, 620, 1600, 540)
        }
        list.add(620)
        list.add(19980)
        return ProbePacket(
            protocol = OemProbeProtocol.GREE_YAW1F,
            payloadHex = state.joinToString(" ") { "%02X".format(it.toInt() and 0xFF) },
            bitLength = 64,
            timings = list.toIntArray()
        )
    }

    /** Electra / AUX 104-bit (13 bytes, LSB-first): verified Cool ON frame from IRremoteESP8266 #778 */
    private fun buildElectra(): ProbePacket {
        val state = byteArrayOf(
            0xC3.toByte(), 0xC7.toByte(), 0xE0.toByte(), 0x00, 0xA0.toByte(),
            0x00, 0x20, 0x00, 0x00, 0x20, 0x00, 0x40, 0x8A.toByte()
        )
        val list = ArrayList<Int>(214)
        list.add(9166)
        list.add(4470)
        for (b in state) {
            appendLsbByte(list, b.toInt() and 0xFF, 646, 1647, 547)
        }
        list.add(646)
        list.add(15000)
        return ProbePacket(
            protocol = OemProbeProtocol.ELECTRA_AUX,
            payloadHex = state.joinToString(" ") { "%02X".format(it.toInt() and 0xFF) },
            bitLength = 104,
            timings = list.toIntArray()
        )
    }

    /** Kelon / Hisense 48-bit (LSB-first): 0x82000683 = Cool 26°C Auto */
    private fun buildKelon(): ProbePacket {
        val data = 0x000082000683L
        val list = ArrayList<Int>(100)
        list.add(9000)
        list.add(4600)
        for (bit in 0 until 48) {
            list.add(560)
            list.add(if (((data ushr bit) and 1L) != 0L) 1680 else 600)
        }
        list.add(560)
        list.add(15000)
        return ProbePacket(
            protocol = OemProbeProtocol.KELON_HISENSE,
            payloadHex = "0x000082000683",
            bitLength = 48,
            timings = list.toIntArray()
        )
    }

    private fun appendMsbByte(
        out: MutableList<Int>,
        byteVal: Int,
        mark: Int,
        oneSpace: Int,
        zeroSpace: Int
    ) {
        for (bit in 7 downTo 0) {
            out.add(mark)
            out.add(if (((byteVal ushr bit) and 1) != 0) oneSpace else zeroSpace)
        }
    }

    private fun appendLsbByte(
        out: MutableList<Int>,
        byteVal: Int,
        mark: Int,
        oneSpace: Int,
        zeroSpace: Int
    ) {
        for (bit in 0 until 8) {
            out.add(mark)
            out.add(if (((byteVal ushr bit) and 1) != 0) oneSpace else zeroSpace)
        }
    }
}
