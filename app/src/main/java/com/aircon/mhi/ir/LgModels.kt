package com.aircon.mhi.ir

enum class AcBrand(val tabTitle: String, val subtitle: String) {
    MHI("MHI SRK09", "MHI SRK09CTR-S5"),
    LG("LG IFC12M1", "LG IFC12M1N")
}

/**
 * Supported protocols on the LG tab:
 *
 * - [TCL112_STANDARD]: TCL 112-bit (14-byte) protocol with `isTcl=1`. Used by TCL-manufactured
 *   OEM units such as the 2026 LG IFC12M1N (Made in Indonesia, 22013-005929 remote).
 * - [TCL112_ALT]: TCL 112-bit (14-byte) protocol with `isTcl=0` (GZ055BE1 variant).
 * - [LG2_MODERN]: Native LG2 28-bit protocol (3200 / 9900 µs header, AKB75215403 / AKB74955603).
 * - [LG_CLASSIC]: Native LG Classic 28-bit protocol (8500 / 4250 µs header, 6711A20083V).
 */
enum class LgProtocolVariant(
    val displayName: String,
    val shortName: String,
    val remoteHint: String,
    val isTcl112: Boolean,
    val tclFlag: Boolean = true,
    val hdrMarkUs: Int = 3200,
    val hdrSpaceUs: Int = 9900,
    val bitMarkUs: Int = 480,
    val oneSpaceUs: Int = 1600,
    val zeroSpaceUs: Int = 550,
    val trailingSpaceUs: Int = 39750
) {
    TCL112_STANDARD(
        displayName = "TCL 112-bit (LG IFC12M1 OEM)",
        shortName = "TCL-112",
        remoteHint = "22013-005929 · LG IFC12M1N / TCL OEM (Default)",
        isTcl112 = true,
        tclFlag = true
    ),
    TCL112_ALT(
        displayName = "TCL 112-bit Alt (GZ055)",
        shortName = "TCL-112B",
        remoteHint = "TCL 112-bit alternate OEM flag (GZ055BE1)",
        isTcl112 = true,
        tclFlag = false
    ),
    LG2_MODERN(
        displayName = "LG2 Modern (28-bit)",
        shortName = "LG2-28",
        remoteHint = "AKB75215403 / AKB74955603 / Dual Inverter",
        isTcl112 = false,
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
        remoteHint = "6711A20083V / 6711AR2853M (Older native LG)",
        isTcl112 = false,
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
    val jetCool: Boolean = false,
    val lightOn: Boolean = true
) {
    companion object {
        const val MIN_TEMP_C = 16
        const val MAX_TEMP_C = 30
    }
}

data class LgIrConfig(
    val protocol: LgProtocolVariant = LgProtocolVariant.TCL112_STANDARD,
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
