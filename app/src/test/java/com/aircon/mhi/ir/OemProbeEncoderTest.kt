package com.aircon.mhi.ir

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OemProbeEncoderTest {

    @Test
    fun allProbes_produceValidEvenLengthPositiveTimings() {
        OemProbeProtocol.entries.forEach { proto ->
            val packet = OemProbeEncoder.buildProbe(proto)
            assertTrue("${proto.name} timings should not be empty", packet.timings.isNotEmpty())
            assertEquals("${proto.name} timings must be even length", 0, packet.timings.size % 2)
            assertTrue("${proto.name} all durations must be > 0", packet.timings.all { it > 0 })
        }
    }

    @Test
    fun tcl96_matchesIrRemoteEsp8266PulseCountAndHeader() {
        val packet = OemProbeEncoder.buildProbe(OemProbeProtocol.TCL96)
        // 2 (header) + 48*2 (96 bits @ 2 bits/pulse) + 2 (end mark + trailing space) = 100
        assertEquals(100, packet.timings.size)
        assertEquals(1056, packet.timings[0])
        assertEquals(550, packet.timings[1])
        // First byte 0xB6 = 0b10_11_01_10 -> spaces: 2182, 1444, 838, 2182
        assertEquals(2182, packet.timings[3])
        assertEquals(1444, packet.timings[5])
        assertEquals(838, packet.timings[7])
        assertEquals(2182, packet.timings[9])
    }

    @Test
    fun gree_and_coolix_haveExpectedLengths() {
        val gree = OemProbeEncoder.buildProbe(OemProbeProtocol.GREE_YAW1F)
        // 2 + 32*2 + 3*2 + 2 + 32*2 + 2 = 140
        assertEquals(140, gree.timings.size)
        assertEquals(9000, gree.timings[0])
        assertEquals(4500, gree.timings[1])

        val coolix = OemProbeEncoder.buildProbe(OemProbeProtocol.COOLIX)
        // 2 frames * (2 + 48*2 + 2) = 200
        assertEquals(200, coolix.timings.size)
    }
}
