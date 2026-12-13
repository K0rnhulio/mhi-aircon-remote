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
    val rawBytes: ByteArray,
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
        val totalUs = timings.sum()
        val durationMs = totalUs / 1000f

        val manager = irManager
        val hasIr = manager != null && runCatching { manager.hasIrEmitter() }.getOrDefault(false)

        if (!hasIr) {
            return IrTransmitResult(
                success = true,
                simulated = true,
                frequencyHz = config.carrierFrequencyHz,
                rawBytes = bytes,
                pulseCount = timings.size,
                totalDurationMs = durationMs
            )
        }

        return try {
            manager.transmit(config.carrierFrequencyHz, timings)
            IrTransmitResult(
                success = true,
                simulated = false,
                frequencyHz = config.carrierFrequencyHz,
                rawBytes = bytes,
                pulseCount = timings.size,
                totalDurationMs = durationMs
            )
        } catch (t: Throwable) {
            IrTransmitResult(
                success = false,
                simulated = false,
                frequencyHz = config.carrierFrequencyHz,
                rawBytes = bytes,
                pulseCount = timings.size,
                totalDurationMs = durationMs,
                errorMessage = t.message ?: t.javaClass.simpleName
            )
        }
    }
}
