package com.aircon.mhi

import android.os.Bundle
import android.view.HapticFeedbackConstants
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import com.aircon.mhi.data.AcPreferences
import com.aircon.mhi.ir.AcMode
import com.aircon.mhi.ir.AcState
import com.aircon.mhi.ir.IrBlaster
import com.aircon.mhi.ir.IrConfig
import com.aircon.mhi.ir.IrTransmitResult
import com.aircon.mhi.ir.LgAcState
import com.aircon.mhi.ir.LgFanSpeed
import com.aircon.mhi.ir.LgIrConfig
import com.aircon.mhi.ir.LgIrEncoder
import com.aircon.mhi.ui.ProtocolTesterScreen
import com.aircon.mhi.ui.RemoteScreen
import com.aircon.mhi.ui.theme.AirConTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private lateinit var irBlaster: IrBlaster
    private lateinit var preferences: AcPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        irBlaster = IrBlaster(applicationContext)
        preferences = AcPreferences(applicationContext)
        val hardwareInfo = irBlaster.inspectHardware()

        setContent {
            AirConTheme {
                val view = LocalView.current

                var activeBrand by remember { mutableStateOf(preferences.loadActiveBrand()) }
                var mhiState by remember { mutableStateOf(preferences.loadState()) }
                var mhiConfig by remember { mutableStateOf(preferences.loadConfig()) }
                var lgState by remember { mutableStateOf(preferences.loadLgState()) }
                var lgConfig by remember { mutableStateOf(preferences.loadLgConfig()) }

                var lastTransmit by remember { mutableStateOf<IrTransmitResult?>(null) }
                var pulseCounter by remember { mutableIntStateOf(0) }
                var pulseVisible by remember { mutableStateOf(false) }
                var showTester by remember { mutableStateOf(false) }

                LaunchedEffect(pulseCounter) {
                    if (pulseCounter > 0) {
                        pulseVisible = true
                        delay(1200)
                        pulseVisible = false
                    }
                }

                fun emitResult(result: IrTransmitResult) {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    lastTransmit = result
                    pulseCounter++
                }

                fun sendMhi(state: AcState, config: IrConfig = mhiConfig) {
                    emitResult(irBlaster.transmit(state, config))
                }

                fun updateMhiAndSend(transform: (AcState) -> AcState) {
                    val updated = transform(mhiState)
                    mhiState = updated
                    preferences.saveState(updated)
                    sendMhi(updated)
                }

                fun sendLgState(state: LgAcState, config: LgIrConfig = lgConfig) {
                    emitResult(irBlaster.transmitLgState(state, config))
                }

                fun sendLgSpecial(code28: Int, config: LgIrConfig = lgConfig) {
                    emitResult(irBlaster.transmitLgCode(code28, config))
                }

                fun updateLgAndSend(transform: (LgAcState) -> LgAcState) {
                    val updated = transform(lgState)
                    lgState = updated
                    preferences.saveLgState(updated)
                    sendLgState(updated)
                }

                if (showTester) {
                    ProtocolTesterScreen(
                        activeBrand = activeBrand,
                        mhiConfig = mhiConfig,
                        lgConfig = lgConfig,
                        hardwareInfo = hardwareInfo,
                        lastTransmit = lastTransmit,
                        onBack = { showTester = false },
                        onUpdateMhiConfig = { updated ->
                            mhiConfig = updated
                            preferences.saveConfig(updated)
                        },
                        onSendMhiTest = { testState, testConfig ->
                            sendMhi(testState, testConfig)
                        },
                        onUpdateLgConfig = { updated ->
                            lgConfig = updated
                            preferences.saveLgConfig(updated)
                        },
                        onSendLgTest = { testState, testConfig ->
                            sendLgState(testState, testConfig)
                        },
                        onSendProbe = { probe ->
                            emitResult(irBlaster.transmitProbe(probe))
                        }
                    )
                } else {
                    RemoteScreen(
                        activeBrand = activeBrand,
                        onSelectBrand = { brand ->
                            activeBrand = brand
                            preferences.saveActiveBrand(brand)
                        },
                        mhiState = mhiState,
                        mhiConfig = mhiConfig,
                        lgState = lgState,
                        lgConfig = lgConfig,
                        hardwareInfo = hardwareInfo,
                        lastTransmit = lastTransmit,
                        transmitPulseVisible = pulseVisible,
                        // MHI callbacks
                        onMhiTogglePower = {
                            updateMhiAndSend { it.copy(power = !it.power) }
                        },
                        onMhiTempDelta = { delta ->
                            updateMhiAndSend { current ->
                                val nextTemp = (current.temperatureC + delta)
                                    .coerceIn(AcState.MIN_TEMP_C, AcState.MAX_TEMP_C)
                                current.copy(power = true, temperatureC = nextTemp)
                            }
                        },
                        onMhiSelectMode = { mode ->
                            updateMhiAndSend { it.copy(power = true, mode = mode) }
                        },
                        onMhiSelectFan = { fan ->
                            updateMhiAndSend { it.copy(power = true, fanSpeed = fan) }
                        },
                        onMhiSelectSwingV = { swing ->
                            updateMhiAndSend { it.copy(power = true, swingV = swing) }
                        },
                        onMhiSelectSwingH = { swing ->
                            updateMhiAndSend { it.copy(power = true, swingH = swing) }
                        },
                        onMhiToggleClean = {
                            updateMhiAndSend { it.copy(clean = !it.clean) }
                        },
                        onMhiToggleSilent = {
                            updateMhiAndSend { it.copy(power = true, silent = !it.silent) }
                        },
                        onMhiApplyPreset = { preset ->
                            updateMhiAndSend { preset.state }
                        },
                        onMhiResendCurrent = {
                            sendMhi(mhiState)
                        },
                        // LG callbacks
                        onLgTogglePower = {
                            updateLgAndSend { it.copy(power = !it.power, jetCool = false) }
                        },
                        onLgTempDelta = { delta ->
                            updateLgAndSend { current ->
                                val nextTemp = (current.temperatureC + delta)
                                    .coerceIn(LgAcState.MIN_TEMP_C, LgAcState.MAX_TEMP_C)
                                current.copy(power = true, temperatureC = nextTemp, jetCool = false)
                            }
                        },
                        onLgSelectMode = { mode ->
                            updateLgAndSend { it.copy(power = true, mode = mode, jetCool = false) }
                        },
                        onLgSelectFan = { fan ->
                            updateLgAndSend { it.copy(power = true, fanSpeed = fan, jetCool = false) }
                        },
                        onLgJetCool = {
                            val updated = lgState.copy(
                                power = true,
                                mode = AcMode.COOL,
                                temperatureC = 18,
                                fanSpeed = LgFanSpeed.MAX,
                                jetCool = true
                            )
                            lgState = updated
                            preferences.saveLgState(updated)
                            if (lgConfig.protocol.isTcl112) {
                                sendLgState(updated)
                            } else {
                                sendLgSpecial(LgIrEncoder.CMD_JET_COOL)
                            }
                        },
                        onLgSelectSwingV = { swingV ->
                            val updated = lgState.copy(power = true, swingV = swingV, jetCool = false)
                            lgState = updated
                            preferences.saveLgState(updated)
                            if (lgConfig.protocol.isTcl112) {
                                sendLgState(updated)
                            } else {
                                sendLgSpecial(LgIrEncoder.encodeSwingVCode(swingV))
                            }
                        },
                        onLgSwingVToggle = {
                            if (lgConfig.protocol.isTcl112) {
                                val nextSwing = if (lgState.swingV == com.aircon.mhi.ir.LgSwingV.AUTO_SWING) {
                                    com.aircon.mhi.ir.LgSwingV.OFF
                                } else {
                                    com.aircon.mhi.ir.LgSwingV.AUTO_SWING
                                }
                                updateLgAndSend { it.copy(power = true, swingV = nextSwing, jetCool = false) }
                            } else {
                                sendLgSpecial(LgIrEncoder.CMD_SWING_V_TOGGLE)
                            }
                        },
                        onLgToggleSwingH = {
                            val nextH = !lgState.swingH
                            val updated = lgState.copy(power = true, swingH = nextH)
                            lgState = updated
                            preferences.saveLgState(updated)
                            if (lgConfig.protocol.isTcl112) {
                                sendLgState(updated)
                            } else {
                                sendLgSpecial(LgIrEncoder.encodeSwingHCode(nextH))
                            }
                        },
                        onLgToggleLight = {
                            if (lgConfig.protocol.isTcl112) {
                                updateLgAndSend { it.copy(lightOn = !it.lightOn) }
                            } else {
                                sendLgSpecial(LgIrEncoder.CMD_LIGHT_TOGGLE)
                            }
                        },
                        onLgApplyPreset = { preset ->
                            val updated = preset.state.copy(lightOn = lgState.lightOn)
                            if (updated.jetCool && !lgConfig.protocol.isTcl112) {
                                lgState = updated
                                preferences.saveLgState(updated)
                                sendLgSpecial(LgIrEncoder.CMD_JET_COOL)
                            } else {
                                updateLgAndSend { updated }
                            }
                        },
                        onLgResendCurrent = {
                            if (lgState.power && lgState.jetCool && !lgConfig.protocol.isTcl112) {
                                sendLgSpecial(LgIrEncoder.CMD_JET_COOL)
                            } else {
                                sendLgState(lgState)
                            }
                        },
                        onOpenTester = { showTester = true }
                    )
                }
            }
        }
    }
}
