package com.aircon.mhi.data

import android.content.Context
import com.aircon.mhi.ir.AcMode
import com.aircon.mhi.ir.AcState
import com.aircon.mhi.ir.FanSpeed
import com.aircon.mhi.ir.IrConfig
import com.aircon.mhi.ir.MhiProtocolVariant
import com.aircon.mhi.ir.SwingH
import com.aircon.mhi.ir.SwingV
import com.aircon.mhi.ir.TimingProfile

class AcPreferences(context: Context) {

    private val prefs = context.getSharedPreferences("mhi_aircon_prefs", Context.MODE_PRIVATE)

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

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw == null) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }

    companion object {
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
    }
}
