package com.aircon.mhi.ir

import android.content.Context
import android.hardware.ConsumerIrManager

data class IrHardwareInfo(
    val hasEmitter: Boolean,
    val supportedRangesHz: List<IntRange>,
    val statusSummary: String
)

data class IrTransmitResult(
    val success: Boolean,
    val simulated: Boolean,
    val frequencyHz: Int,
    val payloadHex: String,
    val bitLength: Int,
    val protocolLabel: String,
    val pulseCount: Int,
    val totalDurationMs: Float,
    val errorMessage: String? = null
)

class IrBlaster(context: Context) {

    private val irManager: ConsumerIrManager? =
        context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager

    fun inspectHardware(): IrHardwareInfo {
        val manager = irManager
        if (manager == null) {
            return IrHardwareInfo(
                hasEmitter = false,
                supportedRangesHz = emptyList(),
                statusSummary = "ConsumerIrManager service unavailable"
            )
        }

        val hasIr = runCatching { manager.hasIrEmitter() }.getOrDefault(false)
        if (!hasIr) {
            return IrHardwareInfo(
                hasEmitter = false,
                supportedRangesHz = emptyList(),
                statusSummary = "No built-in IR emitter detected (preview mode)"
            )
        }

        val ranges = runCatching {
            manager.carrierFrequencies?.map { it.minFrequency..it.maxFrequency }.orEmpty()
        }.getOrDefault(emptyList())

        val rangeText = if (ranges.isEmpty()) {
            "IR blaster ready"
        } else {
            val formatted = ranges.joinToString(", ") { "${it.first / 1000}–${it.last / 1000} kHz" }
            "IR blaster ready ($formatted)"
        }

        return IrHardwareInfo(
            hasEmitter = true,
            supportedRangesHz = ranges,
            statusSummary = rangeText
        )
    }

    fun transmit(state: AcState, config: IrConfig): IrTransmitResult {
        val (bytes, timings) = MhiIrEncoder.encodeToTimings(state, config)
        return transmitRaw(
            frequencyHz = config.carrierFrequencyHz,
            timings = timings,
            payloadHex = MhiIrEncoder.formatHex(bytes),
            bitLength = bytes.size * 8,
            protocolLabel = config.protocol.shortName
        )
    }

    fun transmitLgState(state: LgAcState, config: LgIrConfig): IrTransmitResult {
        if (config.protocol.isTcl112) {
            val bytes = Tcl112IrEncoder.encodeBytes(state, isTclFlag = config.protocol.tclFlag)
            val timings = Tcl112IrEncoder.toRawTimings(bytes, config.repeatCount)
            return transmitRaw(
                frequencyHz = config.carrierFrequencyHz,
                timings = timings,
                payloadHex = Tcl112IrEncoder.formatHex(bytes),
                bitLength = bytes.size * 8,
                protocolLabel = config.protocol.shortName
            )
        }
        val code28 = LgIrEncoder.encodeStateCode(state, config)
        return transmitLgCode(code28, config)
    }

    fun transmitLgCode(code28: Int, config: LgIrConfig): IrTransmitResult {
        val timings = LgIrEncoder.toRawTimings(code28, config.protocol, config.repeatCount)
        return transmitRaw(
            frequencyHz = config.carrierFrequencyHz,
            timings = timings,
            payloadHex = LgIrEncoder.formatHex(code28),
            bitLength = 28,
            protocolLabel = config.protocol.shortName
        )
    }

    fun transmitProbe(protocol: OemProbeProtocol): IrTransmitResult {
        val packet = OemProbeEncoder.buildProbe(protocol)
        return transmitRaw(
            frequencyHz = protocol.frequencyHz,
            timings = packet.timings,
            payloadHex = packet.payloadHex,
            bitLength = packet.bitLength,
            protocolLabel = protocol.id.uppercase()
        )
    }

    private fun transmitRaw(
        frequencyHz: Int,
        timings: IntArray,
        payloadHex: String,
        bitLength: Int,
        protocolLabel: String
    ): IrTransmitResult {
        val totalUs = timings.sum()
        val durationMs = totalUs / 1000f

        val manager = irManager
        val hasIr = manager != null && runCatching { manager.hasIrEmitter() }.getOrDefault(false)

        if (!hasIr) {
            return IrTransmitResult(
                success = true,
                simulated = true,
                frequencyHz = frequencyHz,
                payloadHex = payloadHex,
                bitLength = bitLength,
                protocolLabel = protocolLabel,
                pulseCount = timings.size,
                totalDurationMs = durationMs
            )
        }

        return try {
            manager.transmit(frequencyHz, timings)
            IrTransmitResult(
                success = true,
                simulated = false,
                frequencyHz = frequencyHz,
                payloadHex = payloadHex,
                bitLength = bitLength,
                protocolLabel = protocolLabel,
                pulseCount = timings.size,
                totalDurationMs = durationMs
            )
        } catch (t: Throwable) {
            IrTransmitResult(
                success = false,
                simulated = false,
                frequencyHz = frequencyHz,
                payloadHex = payloadHex,
                bitLength = bitLength,
                protocolLabel = protocolLabel,
                pulseCount = timings.size,
                totalDurationMs = durationMs,
                errorMessage = t.message ?: t.javaClass.simpleName
            )
        }
    }
}
