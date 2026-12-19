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
import com.aircon.mhi.ir.AcBrand
import com.aircon.mhi.ir.AcMode
import com.aircon.mhi.ir.AcState
import com.aircon.mhi.ir.FanSpeed
import com.aircon.mhi.ir.IrConfig
import com.aircon.mhi.ir.IrHardwareInfo
import com.aircon.mhi.ir.IrTransmitResult
import com.aircon.mhi.ir.LgAcState
import com.aircon.mhi.ir.LgFanSpeed
import com.aircon.mhi.ir.LgIrConfig
import com.aircon.mhi.ir.LgProtocolVariant
import com.aircon.mhi.ir.MhiProtocolVariant
import com.aircon.mhi.ir.OemProbeProtocol
import com.aircon.mhi.ir.TimingProfile
import com.aircon.mhi.ui.theme.AirConColors

private data class MhiTestCandidate(
    val title: String,
    val subtitle: String,
    val protocol: MhiProtocolVariant,
    val freqHz: Int
)

private val MhiTestCandidates = listOf(
    MhiTestCandidate(
        title = "ZMP 88-bit · 38 kHz (Recommended)",
        subtitle = "Matches RKX502A007B / SRK09CTR-S5",
        protocol = MhiProtocolVariant.ZMP_88,
        freqHz = 38000
    ),
    MhiTestCandidate(
        title = "ZMP 88-bit · 36 kHz",
        subtitle = "Same RKX502A007B frame at 36 kHz carrier",
        protocol = MhiProtocolVariant.ZMP_88,
        freqHz = 36000
    ),
    MhiTestCandidate(
        title = "ZJ 88-bit · 38 kHz",
        subtitle = "RKX502A001C / ZJ-S variant (alt Hi-Power & Fan)",
        protocol = MhiProtocolVariant.ZJ_88,
        freqHz = 38000
    ),
    MhiTestCandidate(
        title = "ZM 152-bit · 38 kHz",
        subtitle = "RLA502A700B / newer ZM-S 19-byte protocol",
        protocol = MhiProtocolVariant.ZM_152,
        freqHz = 38000
    ),
    MhiTestCandidate(
        title = "ZM 152-bit · 36 kHz",
        subtitle = "19-byte protocol at 36 kHz carrier",
        protocol = MhiProtocolVariant.ZM_152,
        freqHz = 36000
    )
)

private data class LgTestCandidate(
    val title: String,
    val subtitle: String,
    val protocol: LgProtocolVariant,
    val freqHz: Int,
    val extendedFan: Boolean
)

private val LgTestCandidates = listOf(
    LgTestCandidate(
        title = "TCL 112-bit · 38 kHz (LG IFC12M1 OEM)",
        subtitle = "Matches 22013-005929 remote & Indonesia-made IFC12M1N",
        protocol = LgProtocolVariant.TCL112_STANDARD,
        freqHz = 38000,
        extendedFan = false
    ),
    LgTestCandidate(
        title = "TCL 112-bit Alt (GZ055) · 38 kHz",
        subtitle = "TCL 112-bit OEM variant with isTcl flag cleared",
        protocol = LgProtocolVariant.TCL112_ALT,
        freqHz = 38000,
        extendedFan = false
    ),
    LgTestCandidate(
        title = "TCL 112-bit · 36 kHz",
        subtitle = "Same IFC12M1N / TCL frame at 36 kHz carrier",
        protocol = LgProtocolVariant.TCL112_STANDARD,
        freqHz = 36000,
        extendedFan = false
    ),
    LgTestCandidate(
        title = "LG2 Modern 28-bit · 38 kHz",
        subtitle = "Native LG AKB75215403 / Dual Inverter",
        protocol = LgProtocolVariant.LG2_MODERN,
        freqHz = 38000,
        extendedFan = false
    ),
    LgTestCandidate(
        title = "LG Classic 28-bit · 38 kHz",
        subtitle = "Older native LG 6711A20083V (8500/4250 µs header)",
        protocol = LgProtocolVariant.LG_CLASSIC,
        freqHz = 38000,
        extendedFan = false
    )
)

@Composable
fun ProtocolTesterScreen(
    activeBrand: AcBrand,
    mhiConfig: IrConfig,
    lgConfig: LgIrConfig,
    hardwareInfo: IrHardwareInfo,
    lastTransmit: IrTransmitResult?,
    onBack: () -> Unit,
    onUpdateMhiConfig: (IrConfig) -> Unit,
    onSendMhiTest: (AcState, IrConfig) -> Unit,
    onUpdateLgConfig: (LgIrConfig) -> Unit,
    onSendLgTest: (LgAcState, LgIrConfig) -> Unit,
    onSendProbe: (OemProbeProtocol) -> Unit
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
                    text = "${activeBrand.tabTitle} · Tester & Setup",
                    color = AirConColors.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Point phone top edge at AC and tap ON 24°C",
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

        if (activeBrand == AcBrand.MHI) {
            MhiTesterContent(
                config = mhiConfig,
                onUpdateConfig = onUpdateMhiConfig,
                onSendTest = onSendMhiTest
            )
        } else {
            LgTesterContent(
                config = lgConfig,
                onUpdateConfig = onUpdateLgConfig,
                onSendTest = onSendLgTest,
                onSendProbe = onSendProbe
            )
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
                        text = lastTransmit.payloadHex,
                        color = AirConColors.CoolAccent,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "${lastTransmit.protocolLabel} · ${lastTransmit.bitLength}-bit · " +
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

@Composable
private fun MhiTesterContent(
    config: IrConfig,
    onUpdateConfig: (IrConfig) -> Unit,
    onSendTest: (AcState, IrConfig) -> Unit
) {
    Text(
        text = "MHI ONE-TAP PROTOCOL TESTER",
        color = AirConColors.TextMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp
    )

    MhiTestCandidates.forEach { candidate ->
        val isActive = config.protocol == candidate.protocol &&
            config.carrierFrequencyHz == candidate.freqHz
        val testConfig = config.copy(
            protocol = candidate.protocol,
            carrierFrequencyHz = candidate.freqHz
        )

        TestCandidateCard(
            title = candidate.title,
            subtitle = candidate.subtitle,
            isActive = isActive,
            onSendOn = {
                onSendTest(
                    AcState(power = true, mode = AcMode.COOL, temperatureC = 24, fanSpeed = FanSpeed.AUTO),
                    testConfig
                )
            },
            onSendOff = {
                onSendTest(
                    AcState(power = false, mode = AcMode.COOL, temperatureC = 24, fanSpeed = FanSpeed.AUTO),
                    testConfig
                )
            },
            onUse = { onUpdateConfig(testConfig) }
        )
    }

    Text(
        text = "ADVANCED MHI IR TUNING",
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

            RepeatSelector(
                repeatCount = config.repeatCount,
                onSelect = { onUpdateConfig(config.copy(repeatCount = it)) }
            )

            HeatModeToggleRow(
                checked = config.showHeatMode,
                description = "Off by default (SRK09CTR-S5 is cooling-only)",
                onCheckedChange = { onUpdateConfig(config.copy(showHeatMode = it)) }
            )
        }
    }
}

@Composable
private fun LgTesterContent(
    config: LgIrConfig,
    onUpdateConfig: (LgIrConfig) -> Unit,
    onSendTest: (LgAcState, LgIrConfig) -> Unit,
    onSendProbe: (OemProbeProtocol) -> Unit
) {
    Text(
        text = "LG ONE-TAP PROTOCOL TESTER",
        color = AirConColors.TextMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp
    )

    LgTestCandidates.forEach { candidate ->
        val isActive = config.protocol == candidate.protocol &&
            config.carrierFrequencyHz == candidate.freqHz &&
            config.useExtendedFanCodes == candidate.extendedFan
        val testConfig = config.copy(
            protocol = candidate.protocol,
            carrierFrequencyHz = candidate.freqHz,
            useExtendedFanCodes = candidate.extendedFan
        )

        TestCandidateCard(
            title = candidate.title,
            subtitle = candidate.subtitle,
            isActive = isActive,
            onSendOn = {
                onSendTest(
                    LgAcState(power = true, mode = AcMode.COOL, temperatureC = 24, fanSpeed = LgFanSpeed.AUTO),
                    testConfig
                )
            },
            onSendOff = {
                onSendTest(
                    LgAcState(power = false, mode = AcMode.COOL, temperatureC = 24, fanSpeed = LgFanSpeed.AUTO),
                    testConfig
                )
            },
            onUse = { onUpdateConfig(testConfig) }
        )
    }

    Text(
        text = "ADVANCED LG IR TUNING",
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
            RepeatSelector(
                repeatCount = config.repeatCount,
                onSelect = { onUpdateConfig(config.copy(repeatCount = it)) }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Extended Fan Codes (AKB74955603)",
                        color = AirConColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Enable if Low/High fan speeds don't respond",
                        color = AirConColors.TextSecondary,
                        fontSize = 11.sp
                    )
                }
                Switch(
                    checked = config.useExtendedFanCodes,
                    onCheckedChange = { onUpdateConfig(config.copy(useExtendedFanCodes = it)) }
                )
            }

            HeatModeToggleRow(
                checked = config.showHeatMode,
                description = "Enable if your LG AC supports heating",
                onCheckedChange = { onUpdateConfig(config.copy(showHeatMode = it)) }
            )
        }
    }

    Text(
        text = "UNIVERSAL OEM DISCOVERY PROBES (TAP TO FIND BEEP)",
        color = AirConColors.AutoAccent,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp
    )

    OemProbeProtocol.entries.forEach { probe ->
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = AirConColors.Surface),
            border = BorderStroke(1.dp, AirConColors.Border)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = probe.title,
                        color = AirConColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = probe.subtitle,
                        color = AirConColors.TextSecondary,
                        fontSize = 11.sp
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { onSendProbe(probe) },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AirConColors.AutoAccent,
                        contentColor = Color(0xFF1A1200)
                    )
                ) {
                    Text("Blast", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TestCandidateCard(
    title: String,
    subtitle: String,
    isActive: Boolean,
    onSendOn: () -> Unit,
    onSendOff: () -> Unit,
    onUse: () -> Unit
) {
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
                        text = title,
                        color = AirConColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = subtitle,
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
                Button(
                    onClick = onSendOn,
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
                    onClick = onSendOff,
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
                        onClick = onUse,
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

@Composable
private fun RepeatSelector(
    repeatCount: Int,
    onSelect: (Int) -> Unit
) {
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
            val selected = repeatCount == count
            Surface(
                onClick = { onSelect(count) },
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
}

@Composable
private fun HeatModeToggleRow(
    checked: Boolean,
    description: String,
    onCheckedChange: (Boolean) -> Unit
) {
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
                text = description,
                color = AirConColors.TextSecondary,
                fontSize = 11.sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
