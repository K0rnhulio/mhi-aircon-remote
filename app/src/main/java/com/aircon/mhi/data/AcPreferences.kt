package com.aircon.mhi.data

import android.content.Context
import com.aircon.mhi.ir.AcBrand
import com.aircon.mhi.ir.AcMode
import com.aircon.mhi.ir.AcState
import com.aircon.mhi.ir.FanSpeed
import com.aircon.mhi.ir.IrConfig
import com.aircon.mhi.ir.LgAcState
import com.aircon.mhi.ir.LgFanSpeed
import com.aircon.mhi.ir.LgIrConfig
import com.aircon.mhi.ir.LgProtocolVariant
import com.aircon.mhi.ir.LgSwingV
import com.aircon.mhi.ir.MhiProtocolVariant
import com.aircon.mhi.ir.SwingH
import com.aircon.mhi.ir.SwingV
import com.aircon.mhi.ir.TimingProfile

class AcPreferences(context: Context) {

    private val prefs = context.getSharedPreferences("mhi_aircon_prefs", Context.MODE_PRIVATE)

    fun loadActiveBrand(): AcBrand =
        enumOrDefault(prefs.getString(KEY_ACTIVE_BRAND, null), AcBrand.MHI)

    fun saveActiveBrand(brand: AcBrand) {
        prefs.edit().putString(KEY_ACTIVE_BRAND, brand.name).apply()
    }

    // --- MHI State & Config (preserves existing keys) ---

    fun loadState(): AcState {
        return AcState(
            power = prefs.getBoolean(KEY_POWER, false),
            mode = enumOrDefault(prefs.getString(KEY_MODE, null), AcMode.COOL),
            temperatureC = prefs.getInt(KEY_TEMP, 24).coerceIn(AcState.MIN_TEMP_C, AcState.MAX_TEMP_C),
            fanSpeed = enumOrDefault(prefs.getString(KEY_FAN, null), FanSpeed.AUTO),
            swingV = enumOrDefault(prefs.getString(KEY_SWING_V, null), SwingV.STOP),
            swingH = enumOrDefault(prefs.getString(KEY_SWING_H, null), SwingH.STOP),
            silent = prefs.getBoolean(KEY_SILENT, false),
            clean = prefs.getBoolean(KEY_CLEAN, false),
            threeDAuto = prefs.getBoolean(KEY_3D_AUTO, false)
        )
    }

    fun saveState(state: AcState) {
        prefs.edit()
            .putBoolean(KEY_POWER, state.power)
            .putString(KEY_MODE, state.mode.name)
            .putInt(KEY_TEMP, state.temperatureC)
            .putString(KEY_FAN, state.fanSpeed.name)
            .putString(KEY_SWING_V, state.swingV.name)
            .putString(KEY_SWING_H, state.swingH.name)
            .putBoolean(KEY_SILENT, state.silent)
            .putBoolean(KEY_CLEAN, state.clean)
            .putBoolean(KEY_3D_AUTO, state.threeDAuto)
            .apply()
    }

    fun loadConfig(): IrConfig {
        return IrConfig(
            protocol = enumOrDefault(prefs.getString(KEY_PROTOCOL, null), MhiProtocolVariant.ZMP_88),
            carrierFrequencyHz = prefs.getInt(KEY_FREQ, 38000),
            timingProfile = enumOrDefault(prefs.getString(KEY_TIMING, null), TimingProfile.STANDARD),
            repeatCount = prefs.getInt(KEY_REPEAT, 1).coerceIn(1, 3),
            showHeatMode = prefs.getBoolean(KEY_SHOW_HEAT, false)
        )
    }

    fun saveConfig(config: IrConfig) {
        prefs.edit()
            .putString(KEY_PROTOCOL, config.protocol.name)
            .putInt(KEY_FREQ, config.carrierFrequencyHz)
            .putString(KEY_TIMING, config.timingProfile.name)
            .putInt(KEY_REPEAT, config.repeatCount)
            .putBoolean(KEY_SHOW_HEAT, config.showHeatMode)
            .apply()
    }

    // --- LG State & Config ---

    fun loadLgState(): LgAcState {
        return LgAcState(
            power = prefs.getBoolean(KEY_LG_POWER, false),
            mode = enumOrDefault(prefs.getString(KEY_LG_MODE, null), AcMode.COOL),
            temperatureC = prefs.getInt(KEY_LG_TEMP, 24)
                .coerceIn(LgAcState.MIN_TEMP_C, LgAcState.MAX_TEMP_C),
            fanSpeed = enumOrDefault(prefs.getString(KEY_LG_FAN, null), LgFanSpeed.AUTO),
            swingV = enumOrDefault(prefs.getString(KEY_LG_SWING_V, null), LgSwingV.OFF),
            swingH = prefs.getBoolean(KEY_LG_SWING_H, false),
            jetCool = prefs.getBoolean(KEY_LG_JET, false),
            lightOn = prefs.getBoolean(KEY_LG_LIGHT, true)
        )
    }

    fun saveLgState(state: LgAcState) {
        prefs.edit()
            .putBoolean(KEY_LG_POWER, state.power)
            .putString(KEY_LG_MODE, state.mode.name)
            .putInt(KEY_LG_TEMP, state.temperatureC)
            .putString(KEY_LG_FAN, state.fanSpeed.name)
            .putString(KEY_LG_SWING_V, state.swingV.name)
            .putBoolean(KEY_LG_SWING_H, state.swingH)
            .putBoolean(KEY_LG_JET, state.jetCool)
            .putBoolean(KEY_LG_LIGHT, state.lightOn)
            .apply()
    }

    fun loadLgConfig(): LgIrConfig {
        val migratedV12 = prefs.getBoolean(KEY_LG_MIGRATED_V12, false)
        val protocol = if (!migratedV12) {
            prefs.edit()
                .putBoolean(KEY_LG_MIGRATED_V12, true)
                .putString(KEY_LG_PROTOCOL, LgProtocolVariant.TCL112_STANDARD.name)
                .apply()
            LgProtocolVariant.TCL112_STANDARD
        } else {
            enumOrDefault(prefs.getString(KEY_LG_PROTOCOL, null), LgProtocolVariant.TCL112_STANDARD)
        }
        return LgIrConfig(
            protocol = protocol,
            carrierFrequencyHz = prefs.getInt(KEY_LG_FREQ, 38000),
            useExtendedFanCodes = prefs.getBoolean(KEY_LG_EXT_FAN, false),
            repeatCount = prefs.getInt(KEY_LG_REPEAT, 1).coerceIn(1, 3),
            showHeatMode = prefs.getBoolean(KEY_LG_SHOW_HEAT, false)
        )
    }

    fun saveLgConfig(config: LgIrConfig) {
        prefs.edit()
            .putString(KEY_LG_PROTOCOL, config.protocol.name)
            .putInt(KEY_LG_FREQ, config.carrierFrequencyHz)
            .putBoolean(KEY_LG_EXT_FAN, config.useExtendedFanCodes)
            .putInt(KEY_LG_REPEAT, config.repeatCount)
            .putBoolean(KEY_LG_SHOW_HEAT, config.showHeatMode)
            .apply()
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw == null) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }

    companion object {
        private const val KEY_ACTIVE_BRAND = "active_brand"

        private const val KEY_POWER = "power"
        private const val KEY_MODE = "mode"
        private const val KEY_TEMP = "temp"
        private const val KEY_FAN = "fan"
        private const val KEY_SWING_V = "swing_v"
        private const val KEY_SWING_H = "swing_h"
        private const val KEY_SILENT = "silent"
        private const val KEY_CLEAN = "clean"
        private const val KEY_3D_AUTO = "three_d_auto"

        private const val KEY_PROTOCOL = "protocol"
        private const val KEY_FREQ = "freq"
        private const val KEY_TIMING = "timing"
        private const val KEY_REPEAT = "repeat"
        private const val KEY_SHOW_HEAT = "show_heat"

        private const val KEY_LG_POWER = "lg_power"
        private const val KEY_LG_MODE = "lg_mode"
        private const val KEY_LG_TEMP = "lg_temp"
        private const val KEY_LG_FAN = "lg_fan"
        private const val KEY_LG_SWING_V = "lg_swing_v"
        private const val KEY_LG_SWING_H = "lg_swing_h"
        private const val KEY_LG_JET = "lg_jet"
        private const val KEY_LG_LIGHT = "lg_light"

        private const val KEY_LG_PROTOCOL = "lg_protocol"
        private const val KEY_LG_MIGRATED_V12 = "lg_migrated_v12"
        private const val KEY_LG_FREQ = "lg_freq"
        private const val KEY_LG_EXT_FAN = "lg_ext_fan"
        private const val KEY_LG_REPEAT = "lg_repeat"
        private const val KEY_LG_SHOW_HEAT = "lg_show_heat"
    }
}
