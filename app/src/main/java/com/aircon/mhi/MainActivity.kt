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
import com.aircon.mhi.ir.AcState
import com.aircon.mhi.ir.IrBlaster
import com.aircon.mhi.ir.IrConfig
import com.aircon.mhi.ir.IrTransmitResult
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

                var acState by remember { mutableStateOf(preferences.loadState()) }
                var irConfig by remember { mutableStateOf(preferences.loadConfig()) }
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

                fun sendCommand(newState: AcState, overrideConfig: IrConfig = irConfig) {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    lastTransmit = irBlaster.transmit(newState, overrideConfig)
                    pulseCounter++
                }

                fun updateAndSend(transform: (AcState) -> AcState) {
                    val updated = transform(acState)
                    acState = updated
                    preferences.saveState(updated)
                    sendCommand(updated)
                }

                if (showTester) {
                    ProtocolTesterScreen(
                        config = irConfig,
                        hardwareInfo = hardwareInfo,
                        lastTransmit = lastTransmit,
                        onBack = { showTester = false },
                        onUpdateConfig = { updated ->
                            irConfig = updated
                            preferences.saveConfig(updated)
                        },
                        onSendTest = { testState, testConfig ->
                            sendCommand(testState, testConfig)
                        }
                    )
                } else {
                    RemoteScreen(
                        state = acState,
                        config = irConfig,
                        hardwareInfo = hardwareInfo,
                        lastTransmit = lastTransmit,
                        transmitPulseVisible = pulseVisible,
                        onTogglePower = {
                            updateAndSend { it.copy(power = !it.power) }
                        },
                        onTempDelta = { delta ->
                            updateAndSend { current ->
                                val nextTemp = (current.temperatureC + delta)
                                    .coerceIn(AcState.MIN_TEMP_C, AcState.MAX_TEMP_C)
                                current.copy(power = true, temperatureC = nextTemp)
                            }
                        },
                        onSelectMode = { mode ->
                            updateAndSend { it.copy(power = true, mode = mode) }
                        },
                        onSelectFan = { fan ->
                            updateAndSend { it.copy(power = true, fanSpeed = fan) }
                        },
                        onSelectSwingV = { swing ->
                            updateAndSend { it.copy(power = true, swingV = swing) }
                        },
                        onSelectSwingH = { swing ->
                            updateAndSend { it.copy(power = true, swingH = swing) }
                        },
                        onToggleClean = {
                            updateAndSend { it.copy(clean = !it.clean) }
                        },
                        onToggleSilent = {
                            updateAndSend { it.copy(power = true, silent = !it.silent) }
                        },
                        onApplyPreset = { preset ->
                            updateAndSend { preset.state }
                        },
                        onResendCurrent = {
                            sendCommand(acState)
                        },
                        onOpenTester = { showTester = true }
                    )
                }
            }
        }
    }
}
