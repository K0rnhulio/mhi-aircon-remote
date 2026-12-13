package com.aircon.mhi.ir

/**
 * Supported Mitsubishi Heavy Industries (MHI) IR protocol variants.
 *
 * - [ZMP_88]: 88-bit (11-byte) protocol for RKX502A007 / RKX502A007B remotes
 *   (SRK09CTR-S5, SRKxxCTR-S5, SRKxxZMP-S, SRKxxZSP-W). Default for your AC.
 * - [ZJ_88]: 88-bit (11-byte) protocol for RKX502A001C remotes (SRKxxZJ-S).
 *   Identical frame structure to ZMP_88 except Hi-Power bit, Fan mode byte,
 *   and horizontal swing / 3D Auto support.
 * - [ZM_152]: 152-bit (19-byte) protocol for RLA502A700B remotes (SRKxxZM-S / ZMXA-S).
 */
enum class MhiProtocolVariant(
    val displayName: String,
    val shortName: String,
    val remoteHint: String,
    val supportsHorizontalSwing: Boolean,
    val supportsSilent: Boolean,
    val supports3DAuto: Boolean
) {
    ZMP_88(
        displayName = "MHI 88-bit (ZMP / RKX502A007B)",
        shortName = "ZMP-88",
        remoteHint = "RKX502A007B · SRK09CTR-S5 (Default)",
        supportsHorizontalSwing = false,
        supportsSilent = false,
        supports3DAuto = false
    ),
    ZJ_88(
        displayName = "MHI 88-bit (ZJ / RKX502A001C)",
        shortName = "ZJ-88",
        remoteHint = "RKX502A001C · SRKxxZJ-S",
        supportsHorizontalSwing = true,
        supportsSilent = false,
        supports3DAuto = true
    ),
    ZM_152(
        displayName = "MHI 152-bit (ZM / RLA502A700B)",
        shortName = "ZM-152",
        remoteHint = "RLA502A700B · SRKxxZM-S",
        supportsHorizontalSwing = true,
        supportsSilent = true,
        supports3DAuto = true
    )
}

enum class AcMode(val label: String) {
    COOL("Cool"),
    DRY("Dry"),
    FAN("Fan"),
    AUTO("Auto"),
    HEAT("Heat")
}

enum class FanSpeed(val label: String, val shortLabel: String) {
    AUTO("Auto", "Auto"),
    LOW("Low", "Low"),
    MED("Medium", "Med"),
    HIGH("High", "High"),
    HI_POWER("Hi-Power", "Hi-Pwr"),
    ECONO("Econo", "Eco")
}

enum class SwingV(val label: String) {
    AUTO_SWING("Auto Swing"),
    STOP("Fixed"),
    HIGHEST("Highest"),
    HIGH("High"),
    MIDDLE("Middle"),
    LOW("Low"),
    LOWEST("Lowest")
}

enum class SwingH(val label: String) {
    STOP("Fixed"),
    AUTO_SWING("Auto Swing"),
    LEFT("Left"),
    MID_LEFT("Mid-Left"),
    MIDDLE("Center"),
    MID_RIGHT("Mid-Right"),
    RIGHT("Right"),
    THREE_D("3D Auto")
}

enum class TimingProfile(
    val label: String,
    val hdrMarkUs: Int,
    val hdrSpaceUs: Int,
    val bitMarkUs: Int,
    val oneSpaceUs: Int,
    val zeroSpaceUs: Int,
    val trailingSpaceUs: Int
) {
    /** ToniA / arduino-heatpumpir standard timings */
    STANDARD(
        label = "Standard (3200/1600 µs)",
        hdrMarkUs = 3200,
        hdrSpaceUs = 1600,
        bitMarkUs = 400,
        oneSpaceUs = 1200,
        zeroSpaceUs = 400,
        trailingSpaceUs = 12000
    ),
    /** crankyoldgit / IRremoteESP8266 measured timings */
    PRECISE(
        label = "Precise (3140/1630 µs)",
        hdrMarkUs = 3140,
        hdrSpaceUs = 1630,
        bitMarkUs = 370,
        oneSpaceUs = 1220,
        zeroSpaceUs = 420,
        trailingSpaceUs = 12000
    )
}

data class AcState(
    val power: Boolean = false,
    val mode: AcMode = AcMode.COOL,
    val temperatureC: Int = 24,
    val fanSpeed: FanSpeed = FanSpeed.AUTO,
    val swingV: SwingV = SwingV.STOP,
    val swingH: SwingH = SwingH.STOP,
    val silent: Boolean = false,
    val clean: Boolean = false,
    val threeDAuto: Boolean = false
) {
    companion object {
        const val MIN_TEMP_C = 18
        const val MAX_TEMP_C = 30
    }
}

data class IrConfig(
    val protocol: MhiProtocolVariant = MhiProtocolVariant.ZMP_88,
    val carrierFrequencyHz: Int = 38000,
    val timingProfile: TimingProfile = TimingProfile.STANDARD,
    val repeatCount: Int = 1,
    val showHeatMode: Boolean = false
)

data class AcPreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val state: AcState
)

object DefaultPresets {
    val all: List<AcPreset> = listOf(
        AcPreset(
            id = "turbo_cool",
            name = "Quick Cool",
            subtitle = "22°C · Hi-Power",
            state = AcState(
                power = true,
                mode = AcMode.COOL,
                temperatureC = 22,
                fanSpeed = FanSpeed.HI_POWER,
                swingV = SwingV.AUTO_SWING
            )
        ),
        AcPreset(
            id = "comfort",
            name = "Comfort",
            subtitle = "25°C · Auto",
            state = AcState(
                power = true,
                mode = AcMode.COOL,
                temperatureC = 25,
                fanSpeed = FanSpeed.AUTO,
                swingV = SwingV.HIGH
            )
        ),
        AcPreset(
            id = "sleep",
            name = "Sleep",
            subtitle = "26°C · Econo",
            state = AcState(
                power = true,
                mode = AcMode.COOL,
                temperatureC = 26,
                fanSpeed = FanSpeed.ECONO,
                swingV = SwingV.HIGHEST,
                silent = true
            )
        ),
        AcPreset(
            id = "dry",
            name = "Dry",
            subtitle = "25°C · Dehumidify",
            state = AcState(
                power = true,
                mode = AcMode.DRY,
                temperatureC = 25,
                fanSpeed = FanSpeed.LOW,
                swingV = SwingV.STOP
            )
        )
    )
}
