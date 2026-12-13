package com.aircon.mhi.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aircon.mhi.ir.AcMode
import com.aircon.mhi.ir.AcState
import com.aircon.mhi.ir.FanSpeed
import com.aircon.mhi.ir.IrConfig
import com.aircon.mhi.ir.IrHardwareInfo
import com.aircon.mhi.ir.IrTransmitResult
import com.aircon.mhi.ir.MhiIrEncoder
import com.aircon.mhi.ir.MhiProtocolVariant
import com.aircon.mhi.ir.TimingProfile
import com.aircon.mhi.ui.theme.AirConColors

private data class TestCandidate(
    val title: String,
    val subtitle: String,
    val protocol: MhiProtocolVariant,
    val freqHz: Int
)

private val TestCandidates = listOf(
    TestCandidate(
        title = "ZMP 88-bit · 38 kHz (Recommended)",
        subtitle = "Matches RKX502A007B / SRK09CTR-S5",
        protocol = MhiProtocolVariant.ZMP_88,
        freqHz = 38000
    ),
    TestCandidate(
        title = "ZMP 88-bit · 36 kHz",
        subtitle = "Same RKX502A007B frame at 36 kHz carrier",
        protocol = MhiProtocolVariant.ZMP_88,
        freqHz = 36000
    ),
    TestCandidate(
        title = "ZJ 88-bit · 38 kHz",
        subtitle = "RKX502A001C / ZJ-S variant (alt Hi-Power & Fan)",
        protocol = MhiProtocolVariant.ZJ_88,
        freqHz = 38000
    ),
    TestCandidate(
        title = "ZM 152-bit · 38 kHz",
        subtitle = "RLA502A700B / newer ZM-S 19-byte protocol",
        protocol = MhiProtocolVariant.ZM_152,
        freqHz = 38000
    ),
    TestCandidate(
        title = "ZM 152-bit · 36 kHz",
        subtitle = "19-byte protocol at 36 kHz carrier",
        protocol = MhiProtocolVariant.ZM_152,
        freqHz = 36000
    )
)

@Composable
fun ProtocolTesterScreen(
    config: IrConfig,
    hardwareInfo: IrHardwareInfo,
    lastTransmit: IrTransmitResult?,
    onBack: () -> Unit,
    onUpdateConfig: (IrConfig) -> Unit,
    onSendTest: (AcState, IrConfig) -> Unit
) {
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AirConColors.Background)
            .statusBarsPadding()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Navigation
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = AirConColors.TextPrimary
                )
            }
            Column {
                Text(
                    text = "Signal Tester & Setup",
                    color = AirConColors.TextPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Point phone top edge at AC and tap Send ON",
                    color = AirConColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        // Hardware Status Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = AirConColors.Surface),
            border = BorderStroke(
                1.dp,
                if (hardwareInfo.hasEmitter) AirConColors.Success.copy(alpha = 0.4f)
                else AirConColors.Warning.copy(alpha = 0.5f)
            )
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Sensors,
                    contentDescription = null,
                    tint = if (hardwareInfo.hasEmitter) AirConColors.Success else AirConColors.Warning,
                    modifier = Modifier.size(28.dp)
                )
                Column {
                    Text(
                        text = if (hardwareInfo.hasEmitter) "IR Blaster Detected" else "IR Blaster Not Detected",
                        color = AirConColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = hardwareInfo.statusSummary,
                        color = AirConColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Protocol Quick Test Cards
        Text(
            text = "ONE-TAP PROTOCOL TESTER",
            color = AirConColors.TextMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )

        TestCandidates.forEach { candidate ->
            val isActive = config.protocol == candidate.protocol &&
                config.carrierFrequencyHz == candidate.freqHz

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = AirConColors.Surface),
                border = BorderStroke(
                    width = if (isActive) 1.5.dp else 1.dp,
                    color = if (isActive) AirConColors.CoolAccent else AirConColors.Border
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = candidate.title,
                                color = AirConColors.TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = candidate.subtitle,
                                color = AirConColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        if (isActive) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Active",
                                tint = AirConColors.CoolAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val testConfig = config.copy(
                            protocol = candidate.protocol,
                            carrierFrequencyHz = candidate.freqHz
                        )
                        Button(
                            onClick = {
                                onSendTest(
                                    AcState(
                                        power = true,
                                        mode = AcMode.COOL,
                                        temperatureC = 24,
                                        fanSpeed = FanSpeed.AUTO
                                    ),
                                    testConfig
                                )
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AirConColors.CoolAccent,
                                contentColor = Color(0xFF061523)
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ON 24°C", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                onSendTest(
                                    AcState(
                                        power = false,
                                        mode = AcMode.COOL,
                                        temperatureC = 24,
                                        fanSpeed = FanSpeed.AUTO
                                    ),
                                    testConfig
                                )
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, AirConColors.Border)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PowerSettingsNew,
                                contentDescription = null,
                                tint = AirConColors.TextPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("OFF", color = AirConColors.TextPrimary, fontSize = 12.sp)
                        }

                        if (!isActive) {
                            OutlinedButton(
                                onClick = { onUpdateConfig(testConfig) },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, AirConColors.CoolAccent)
                            ) {
                                Text("Use", color = AirConColors.CoolAccent, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // Fine-Tuning Options
        Text(
            text = "ADVANCED IR TUNING",
            color = AirConColors.TextMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = AirConColors.Surface),
            border = BorderStroke(1.dp, AirConColors.Border)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Pulse Timing Profile",
                    color = AirConColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TimingProfile.entries.forEach { profile ->
                        val selected = config.timingProfile == profile
                        Surface(
                            onClick = { onUpdateConfig(config.copy(timingProfile = profile)) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) AirConColors.CoolAccent.copy(alpha = 0.2f)
                            else AirConColors.SurfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (selected) AirConColors.CoolAccent else AirConColors.Border
                            )
                        ) {
                            Text(
                                text = profile.label,
                                color = AirConColors.TextPrimary,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "Frame Repeats per Press",
                    color = AirConColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(1, 2).forEach { count ->
                        val selected = config.repeatCount == count
                        Surface(
                            onClick = { onUpdateConfig(config.copy(repeatCount = count)) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) AirConColors.CoolAccent.copy(alpha = 0.2f)
                            else AirConColors.SurfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (selected) AirConColors.CoolAccent else AirConColors.Border
                            )
                        ) {
                            Text(
                                text = if (count == 1) "1× (Standard)" else "2× (Double burst)",
                                color = AirConColors.TextPrimary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Show Heat Mode",
                            color = AirConColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Off by default (SRK09CTR-S5 is cooling-only)",
                            color = AirConColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = config.showHeatMode,
                        onCheckedChange = { onUpdateConfig(config.copy(showHeatMode = it)) }
                    )
                }
            }
        }

        // Last Transmitted Packet Inspector
        if (lastTransmit != null) {
            Text(
                text = "LAST TRANSMITTED IR PACKET",
                color = AirConColors.TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = AirConColors.Surface),
                border = BorderStroke(1.dp, AirConColors.Border)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = MhiIrEncoder.formatHex(lastTransmit.rawBytes),
                        color = AirConColors.CoolAccent,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "${lastTransmit.rawBytes.size} bytes (${lastTransmit.rawBytes.size * 8}-bit) · " +
                            "${lastTransmit.frequencyHz} Hz · ${lastTransmit.pulseCount} pulses · " +
                            "%.1f ms".format(lastTransmit.totalDurationMs) +
                            if (lastTransmit.simulated) " · SIMULATED" else "",
                        color = AirConColors.TextSecondary,
                        fontSize = 11.sp
                    )
                    lastTransmit.errorMessage?.let { err ->
                        Text(
                            text = "Error: $err",
                            color = AirConColors.Danger,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}
