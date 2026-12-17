package com.aircon.mhi.ir

enum class AcBrand(val tabTitle: String, val subtitle: String) {
    MHI("MHI SRK09", "MHI SRK09CTR-S5"),
    LG("LG AirCon", "LG Split AC")
}

/**
 * LG 28-bit IR protocol timing variants (ported from IRremoteESP8266 ir_LG.cpp).
 *
 * - [LG2_MODERN]: 3200 / 9900 µs header, 480 µs bit mark. Used by modern LG remotes
 *   (AKB75215403, AKB74955603, AKB74395308, AKB73757604, Dual Inverter / Dualcool).
 * - [LG_CLASSIC]: 8500 / 4250 µs header, 550 µs bit mark. Used by older LG remotes
 *   (6711A20083V, 6711AR2853M).
 */
enum class LgProtocolVariant(
    val displayName: String,
    val shortName: String,
    val remoteHint: String,
    val hdrMarkUs: Int,
    val hdrSpaceUs: Int,
    val bitMarkUs: Int,
    val oneSpaceUs: Int,
    val zeroSpaceUs: Int,
    val trailingSpaceUs: Int
) {
    LG2_MODERN(
        displayName = "LG2 Modern (28-bit)",
        shortName = "LG2-28",
        remoteHint = "AKB75215403 / AKB74955603 / Dual Inverter (Default)",
        hdrMarkUs = 3200,
        hdrSpaceUs = 9900,
        bitMarkUs = 480,
        oneSpaceUs = 1600,
        zeroSpaceUs = 550,
        trailingSpaceUs = 39750
    ),
    LG_CLASSIC(
        displayName = "LG Classic (28-bit)",
        shortName = "LG-28",
        remoteHint = "6711A20083V / 6711AR2853M (Older models)",
        hdrMarkUs = 8500,
        hdrSpaceUs = 4250,
        bitMarkUs = 550,
        oneSpaceUs = 1600,
        zeroSpaceUs = 550,
        trailingSpaceUs = 39750
    )
}

enum class LgFanSpeed(val label: String, val shortLabel: String) {
    AUTO("Auto", "Auto"),
    LOWEST("Lowest", "Quiet"),
    LOW("Low", "Low"),
    MED("Medium", "Med"),
    HIGH("High", "High"),
    MAX("Max", "Max")
}

enum class LgSwingV(val label: String) {
    AUTO_SWING("Auto Swing"),
    OFF("Fixed"),
    HIGHEST("Highest"),
    HIGH("High"),
    UPPER_MID("Mid-High"),
    MIDDLE("Middle"),
    LOW("Low"),
    LOWEST("Lowest")
}

data class LgAcState(
    val power: Boolean = false,
    val mode: AcMode = AcMode.COOL,
    val temperatureC: Int = 24,
    val fanSpeed: LgFanSpeed = LgFanSpeed.AUTO,
    val swingV: LgSwingV = LgSwingV.OFF,
    val swingH: Boolean = false,
    val jetCool: Boolean = false
) {
    companion object {
        const val MIN_TEMP_C = 16
        const val MAX_TEMP_C = 30
    }
}

data class LgIrConfig(
    val protocol: LgProtocolVariant = LgProtocolVariant.LG2_MODERN,
    val carrierFrequencyHz: Int = 38000,
    val useExtendedFanCodes: Boolean = false, // AKB74955603 uses 9/10 for Low/High
    val repeatCount: Int = 1,
    val showHeatMode: Boolean = false
)

data class LgAcPreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val state: LgAcState
)

object DefaultLgPresets {
    val all: List<LgAcPreset> = listOf(
        LgAcPreset(
            id = "lg_jet_cool",
            name = "Jet Cool",
            subtitle = "18°C · Max",
            state = LgAcState(
                power = true,
                mode = AcMode.COOL,
                temperatureC = 18,
                fanSpeed = LgFanSpeed.MAX,
                jetCool = true
            )
        ),
        LgAcPreset(
            id = "lg_comfort",
            name = "Comfort",
            subtitle = "24°C · Auto",
            state = LgAcState(
                power = true,
                mode = AcMode.COOL,
                temperatureC = 24,
                fanSpeed = LgFanSpeed.AUTO
            )
        ),
        LgAcPreset(
            id = "lg_sleep",
            name = "Sleep",
            subtitle = "26°C · Quiet",
            state = LgAcState(
                power = true,
                mode = AcMode.COOL,
                temperatureC = 26,
                fanSpeed = LgFanSpeed.LOWEST
            )
        ),
        LgAcPreset(
            id = "lg_dry",
            name = "Dry",
            subtitle = "25°C · Dehumidify",
            state = LgAcState(
                power = true,
                mode = AcMode.DRY,
                temperatureC = 25,
                fanSpeed = LgFanSpeed.LOW
            )
        )
    )
}
