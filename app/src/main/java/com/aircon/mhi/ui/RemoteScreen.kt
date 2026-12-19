package com.aircon.mhi.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aircon.mhi.ir.AcBrand
import com.aircon.mhi.ir.AcMode
import com.aircon.mhi.ir.AcPreset
import com.aircon.mhi.ir.AcState
import com.aircon.mhi.ir.DefaultLgPresets
import com.aircon.mhi.ir.DefaultPresets
import com.aircon.mhi.ir.FanSpeed
import com.aircon.mhi.ir.IrConfig
import com.aircon.mhi.ir.IrHardwareInfo
import com.aircon.mhi.ir.IrTransmitResult
import com.aircon.mhi.ir.LgAcPreset
import com.aircon.mhi.ir.LgAcState
import com.aircon.mhi.ir.LgFanSpeed
import com.aircon.mhi.ir.LgIrConfig
import com.aircon.mhi.ir.LgSwingV
import com.aircon.mhi.ir.SwingH
import com.aircon.mhi.ir.SwingV
import com.aircon.mhi.ui.theme.AirConColors

@Composable
fun RemoteScreen(
    activeBrand: AcBrand,
    onSelectBrand: (AcBrand) -> Unit,
    mhiState: AcState,
    mhiConfig: IrConfig,
    lgState: LgAcState,
    lgConfig: LgIrConfig,
    hardwareInfo: IrHardwareInfo,
    lastTransmit: IrTransmitResult?,
    transmitPulseVisible: Boolean,
    // MHI actions
    onMhiTogglePower: () -> Unit,
    onMhiTempDelta: (Int) -> Unit,
    onMhiSelectMode: (AcMode) -> Unit,
    onMhiSelectFan: (FanSpeed) -> Unit,
    onMhiSelectSwingV: (SwingV) -> Unit,
    onMhiSelectSwingH: (SwingH) -> Unit,
    onMhiToggleClean: () -> Unit,
    onMhiToggleSilent: () -> Unit,
    onMhiApplyPreset: (AcPreset) -> Unit,
    onMhiResendCurrent: () -> Unit,
    // LG actions
    onLgTogglePower: () -> Unit,
    onLgTempDelta: (Int) -> Unit,
    onLgSelectMode: (AcMode) -> Unit,
    onLgSelectFan: (LgFanSpeed) -> Unit,
    onLgJetCool: () -> Unit,
    onLgSelectSwingV: (LgSwingV) -> Unit,
    onLgSwingVToggle: () -> Unit,
    onLgToggleSwingH: () -> Unit,
    onLgToggleLight: () -> Unit,
    onLgApplyPreset: (LgAcPreset) -> Unit,
    onLgResendCurrent: () -> Unit,
    onOpenTester: () -> Unit
) {
    val activePower = if (activeBrand == AcBrand.MHI) mhiState.power else lgState.power
    val activeMode = if (activeBrand == AcBrand.MHI) mhiState.mode else lgState.mode

    val accent by animateColorAsState(
        targetValue = AirConColors.accentFor(activePower, activeMode),
        animationSpec = tween(durationMillis = 300),
        label = "mode_accent"
    )

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AirConColors.Background)
            .statusBarsPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Brand / AC Unit Switcher Bar
        BrandSwitcherBar(
            activeBrand = activeBrand,
            onSelectBrand = onSelectBrand
        )

        // Header Bar (Active AC Status + Setup Button)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activeBrand.subtitle,
                    color = AirConColors.TextPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (hardwareInfo.hasEmitter) AirConColors.Success
                                else AirConColors.Warning
                            )
                    )
                    val protocolBadge = when (activeBrand) {
                        AcBrand.MHI -> "${mhiConfig.protocol.shortName} · ${mhiConfig.carrierFrequencyHz / 1000} kHz"
                        AcBrand.LG -> "${lgConfig.protocol.shortName} · ${lgConfig.carrierFrequencyHz / 1000} kHz"
                    }
                    Text(
                        text = protocolBadge + if (!hardwareInfo.hasEmitter) " · No IR" else "",
                        color = AirConColors.TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                onClick = onOpenTester,
                shape = RoundedCornerShape(12.dp),
                color = AirConColors.SurfaceVariant,
                border = BorderStroke(1.dp, AirConColors.Border)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Signal Tester",
                        tint = AirConColors.CoolAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Test / Setup",
                        color = AirConColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        if (activeBrand == AcBrand.MHI) {
            MhiRemoteBody(
                state = mhiState,
                config = mhiConfig,
                accent = accent,
                lastTransmit = lastTransmit,
                transmitPulseVisible = transmitPulseVisible,
                onTogglePower = onMhiTogglePower,
                onTempDelta = onMhiTempDelta,
                onSelectMode = onMhiSelectMode,
                onSelectFan = onMhiSelectFan,
                onSelectSwingV = onMhiSelectSwingV,
                onSelectSwingH = onMhiSelectSwingH,
                onToggleClean = onMhiToggleClean,
                onToggleSilent = onMhiToggleSilent,
                onApplyPreset = onMhiApplyPreset,
                onResendCurrent = onMhiResendCurrent
            )
        } else {
            LgRemoteBody(
                state = lgState,
                config = lgConfig,
                accent = accent,
                lastTransmit = lastTransmit,
                transmitPulseVisible = transmitPulseVisible,
                onTogglePower = onLgTogglePower,
                onTempDelta = onLgTempDelta,
                onSelectMode = onLgSelectMode,
                onSelectFan = onLgSelectFan,
                onJetCool = onLgJetCool,
                onSelectSwingV = onLgSelectSwingV,
                onSwingVToggle = onLgSwingVToggle,
                onToggleSwingH = onLgToggleSwingH,
                onToggleLight = onLgToggleLight,
                onApplyPreset = onLgApplyPreset,
                onResendCurrent = onLgResendCurrent
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun BrandSwitcherBar(
    activeBrand: AcBrand,
    onSelectBrand: (AcBrand) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = AirConColors.Surface,
        border = BorderStroke(1.dp, AirConColors.Border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AcBrand.entries.forEach { brand ->
                val selected = brand == activeBrand
                Surface(
                    onClick = { onSelectBrand(brand) },
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) AirConColors.CoolAccent else Color.Transparent
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = brand.tabTitle,
                            color = if (selected) Color(0xFF061523) else AirConColors.TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MhiRemoteBody(
    state: AcState,
    config: IrConfig,
    accent: Color,
    lastTransmit: IrTransmitResult?,
    transmitPulseVisible: Boolean,
    onTogglePower: () -> Unit,
    onTempDelta: (Int) -> Unit,
    onSelectMode: (AcMode) -> Unit,
    onSelectFan: (FanSpeed) -> Unit,
    onSelectSwingV: (SwingV) -> Unit,
    onSelectSwingH: (SwingH) -> Unit,
    onToggleClean: () -> Unit,
    onToggleSilent: () -> Unit,
    onApplyPreset: (AcPreset) -> Unit,
    onResendCurrent: () -> Unit
) {
    ThermostatHeroCard(
        power = state.power,
        mode = state.mode,
        temperatureC = state.temperatureC,
        minTempC = AcState.MIN_TEMP_C,
        maxTempC = AcState.MAX_TEMP_C,
        statusBadgeText = if (state.power) "${state.mode.label.uppercase()} · ${state.fanSpeed.label.uppercase()}" else "STANDBY · OFF",
        subLabel = "Louver: ${state.swingV.label}",
        accent = accent,
        transmitPulseVisible = transmitPulseVisible,
        lastTransmit = lastTransmit,
        onTogglePower = onTogglePower,
        onTempDelta = onTempDelta,
        onResendCurrent = onResendCurrent
    )

    SectionLabel(title = "Quick Presets")
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(horizontal = 2.dp)
    ) {
        items(DefaultPresets.all) { preset ->
            PresetChip(
                name = preset.name,
                subtitle = preset.subtitle,
                onClick = { onApplyPreset(preset) }
            )
        }
    }

    SectionLabel(title = "Mode")
    ModeRow(
        selectedMode = state.mode,
        power = state.power,
        showHeatMode = config.showHeatMode,
        onSelectMode = onSelectMode
    )

    SectionLabel(title = "Fan Speed & Power Mode")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(FanSpeed.AUTO, FanSpeed.LOW, FanSpeed.MED, FanSpeed.HIGH).forEach { speed ->
                SelectablePill(
                    modifier = Modifier.weight(1f),
                    label = speed.shortLabel,
                    selected = state.fanSpeed == speed,
                    accent = accent,
                    onClick = { onSelectFan(speed) }
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FeatureToggleButton(
                modifier = Modifier.weight(1f),
                label = "Hi-Power",
                icon = Icons.Rounded.Bolt,
                active = state.fanSpeed == FanSpeed.HI_POWER,
                activeColor = AirConColors.AutoAccent,
                onClick = {
                    onSelectFan(
                        if (state.fanSpeed == FanSpeed.HI_POWER) FanSpeed.AUTO
                        else FanSpeed.HI_POWER
                    )
                }
            )
            FeatureToggleButton(
                modifier = Modifier.weight(1f),
                label = "Econo",
                icon = Icons.Rounded.Eco,
                active = state.fanSpeed == FanSpeed.ECONO,
                activeColor = AirConColors.Success,
                onClick = {
                    onSelectFan(
                        if (state.fanSpeed == FanSpeed.ECONO) FanSpeed.AUTO
                        else FanSpeed.ECONO
                    )
                }
            )
        }
    }

    SectionLabel(title = "Airflow (Vertical Louver)")
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 2.dp)
    ) {
        items(SwingV.entries) { swing ->
            SelectablePill(
                label = swing.label,
                selected = state.swingV == swing,
                accent = accent,
                icon = if (swing == SwingV.AUTO_SWING) Icons.Rounded.SwapVert else null,
                onClick = { onSelectSwingV(swing) }
            )
        }
    }

    if (config.protocol.supportsHorizontalSwing) {
        SectionLabel(title = "Horizontal Louver")
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(SwingH.entries) { swing ->
                SelectablePill(
                    label = swing.label,
                    selected = state.swingH == swing,
                    accent = accent,
                    icon = if (swing == SwingH.AUTO_SWING) Icons.Rounded.SwapHoriz else null,
                    onClick = { onSelectSwingH(swing) }
                )
            }
        }
    }

    SectionLabel(title = "Extra Functions")
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FeatureToggleButton(
            modifier = Modifier.weight(1f),
            label = "Self Clean",
            icon = Icons.Rounded.CleaningServices,
            active = state.clean,
            activeColor = AirConColors.DryAccent,
            onClick = onToggleClean
        )
        if (config.protocol.supportsSilent) {
            FeatureToggleButton(
                modifier = Modifier.weight(1f),
                label = "Silent",
                icon = Icons.Rounded.NightsStay,
                active = state.silent,
                activeColor = AirConColors.FanAccent,
                onClick = onToggleSilent
            )
        }
    }
}

@Composable
private fun LgRemoteBody(
    state: LgAcState,
    config: LgIrConfig,
    accent: Color,
    lastTransmit: IrTransmitResult?,
    transmitPulseVisible: Boolean,
    onTogglePower: () -> Unit,
    onTempDelta: (Int) -> Unit,
    onSelectMode: (AcMode) -> Unit,
    onSelectFan: (LgFanSpeed) -> Unit,
    onJetCool: () -> Unit,
    onSelectSwingV: (LgSwingV) -> Unit,
    onSwingVToggle: () -> Unit,
    onToggleSwingH: () -> Unit,
    onToggleLight: () -> Unit,
    onApplyPreset: (LgAcPreset) -> Unit,
    onResendCurrent: () -> Unit
) {
    val badgeText = when {
        !state.power -> "STANDBY · OFF"
        state.jetCool -> "JET COOL · MAX"
        else -> "${state.mode.label.uppercase()} · ${state.fanSpeed.label.uppercase()}"
    }

    ThermostatHeroCard(
        power = state.power,
        mode = state.mode,
        temperatureC = state.temperatureC,
        minTempC = LgAcState.MIN_TEMP_C,
        maxTempC = LgAcState.MAX_TEMP_C,
        statusBadgeText = badgeText,
        subLabel = "Vane: ${state.swingV.label}" + if (state.swingH) " · H-Swing ON" else "",
        accent = accent,
        transmitPulseVisible = transmitPulseVisible,
        lastTransmit = lastTransmit,
        onTogglePower = onTogglePower,
        onTempDelta = onTempDelta,
        onResendCurrent = onResendCurrent
    )

    SectionLabel(title = "Quick Presets")
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(horizontal = 2.dp)
    ) {
        items(DefaultLgPresets.all) { preset ->
            PresetChip(
                name = preset.name,
                subtitle = preset.subtitle,
                onClick = { onApplyPreset(preset) }
            )
        }
    }

    SectionLabel(title = "Mode")
    ModeRow(
        selectedMode = state.mode,
        power = state.power,
        showHeatMode = config.showHeatMode,
        onSelectMode = onSelectMode
    )

    SectionLabel(title = "Fan Speed")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(LgFanSpeed.AUTO, LgFanSpeed.LOWEST, LgFanSpeed.LOW).forEach { speed ->
                SelectablePill(
                    modifier = Modifier.weight(1f),
                    label = speed.shortLabel,
                    selected = !state.jetCool && state.fanSpeed == speed,
                    accent = accent,
                    onClick = { onSelectFan(speed) }
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(LgFanSpeed.MED, LgFanSpeed.HIGH, LgFanSpeed.MAX).forEach { speed ->
                SelectablePill(
                    modifier = Modifier.weight(1f),
                    label = speed.shortLabel,
                    selected = !state.jetCool && state.fanSpeed == speed,
                    accent = accent,
                    onClick = { onSelectFan(speed) }
                )
            }
        }
    }

    SectionLabel(title = "Airflow (Vertical Swing)")
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 2.dp)
    ) {
        items(LgSwingV.entries) { swing ->
            SelectablePill(
                label = swing.label,
                selected = state.swingV == swing,
                accent = accent,
                icon = if (swing == LgSwingV.AUTO_SWING) Icons.Rounded.SwapVert else null,
                onClick = { onSelectSwingV(swing) }
            )
        }
    }

    SectionLabel(title = "LG Quick Commands")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FeatureToggleButton(
                modifier = Modifier.weight(1f),
                label = "Jet Cool",
                icon = Icons.Rounded.Bolt,
                active = state.jetCool,
                activeColor = AirConColors.AutoAccent,
                onClick = onJetCool
            )
            FeatureToggleButton(
                modifier = Modifier.weight(1f),
                label = if (config.protocol.isTcl112) {
                    if (state.lightOn) "LED: ON" else "LED: OFF"
                } else {
                    "LED Display"
                },
                icon = Icons.Rounded.Lightbulb,
                active = config.protocol.isTcl112 && state.lightOn,
                activeColor = AirConColors.CoolAccent,
                onClick = onToggleLight
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FeatureToggleButton(
                modifier = Modifier.weight(1f),
                label = if (state.swingH) "H-Swing: ON" else "H-Swing: OFF",
                icon = Icons.Rounded.SwapHoriz,
                active = state.swingH,
                activeColor = AirConColors.DryAccent,
                onClick = onToggleSwingH
            )
            FeatureToggleButton(
                modifier = Modifier.weight(1f),
                label = "Swing Toggle",
                icon = Icons.Rounded.SwapVert,
                active = false,
                activeColor = AirConColors.FanAccent,
                onClick = onSwingVToggle
            )
        }
    }
}

@Composable
private fun ModeRow(
    selectedMode: AcMode,
    power: Boolean,
    showHeatMode: Boolean,
    onSelectMode: (AcMode) -> Unit
) {
    val modes = if (showHeatMode) {
        listOf(AcMode.COOL, AcMode.DRY, AcMode.FAN, AcMode.AUTO, AcMode.HEAT)
    } else {
        listOf(AcMode.COOL, AcMode.DRY, AcMode.FAN, AcMode.AUTO)
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        modes.forEach { mode ->
            val selected = selectedMode == mode
            val modeColor = AirConColors.accentFor(true, mode)
            SelectableTile(
                modifier = Modifier.weight(1f),
                label = mode.label,
                icon = modeIcon(mode),
                selected = selected,
                accent = if (power) modeColor else AirConColors.CoolAccent,
                onClick = { onSelectMode(mode) }
            )
        }
    }
}

@Composable
private fun ThermostatHeroCard(
    power: Boolean,
    mode: AcMode,
    temperatureC: Int,
    minTempC: Int,
    maxTempC: Int,
    statusBadgeText: String,
    subLabel: String,
    accent: Color,
    transmitPulseVisible: Boolean,
    lastTransmit: IrTransmitResult?,
    onTogglePower: () -> Unit,
    onTempDelta: (Int) -> Unit,
    onResendCurrent: () -> Unit
) {
    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            accent.copy(alpha = if (power) 0.22f else 0.08f),
            AirConColors.Surface
        )
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = AirConColors.Surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (power) accent.copy(alpha = 0.45f) else AirConColors.Border
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(bgBrush)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (power) accent.copy(alpha = 0.2f) else AirConColors.SurfaceVariant
                ) {
                    Text(
                        text = statusBadgeText,
                        color = if (power) accent else AirConColors.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                Surface(
                    onClick = onResendCurrent,
                    shape = RoundedCornerShape(50),
                    color = if (transmitPulseVisible) {
                        AirConColors.Success.copy(alpha = 0.25f)
                    } else {
                        AirConColors.SurfaceVariant
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sensors,
                            contentDescription = "Send IR",
                            tint = if (transmitPulseVisible) AirConColors.Success else AirConColors.TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = when {
                                transmitPulseVisible && lastTransmit?.simulated == true -> "Simulated"
                                transmitPulseVisible && lastTransmit?.success == true -> "IR Sent"
                                lastTransmit?.success == false -> "IR Error"
                                else -> "Resend"
                            },
                            color = if (transmitPulseVisible) AirConColors.Success else AirConColors.TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircleActionButton(
                    icon = Icons.Rounded.Remove,
                    contentDescription = "Decrease temperature",
                    enabled = mode != AcMode.FAN && temperatureC > minTempC,
                    onClick = { onTempDelta(-1) }
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (mode == AcMode.FAN) {
                        Text(
                            text = "FAN",
                            color = if (power) AirConColors.TextPrimary else AirConColors.TextMuted,
                            fontSize = 52.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "No temp control",
                            color = AirConColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    } else {
                        Row(verticalAlignment = Alignment.Top) {
                            Text(
                                text = "$temperatureC",
                                color = if (power) AirConColors.TextPrimary else AirConColors.TextMuted,
                                fontSize = 68.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 68.sp
                            )
                            Text(
                                text = "°C",
                                color = if (power) accent else AirConColors.TextMuted,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 10.dp)
                            )
                        }
                        Text(
                            text = subLabel,
                            color = AirConColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                CircleActionButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = "Increase temperature",
                    enabled = mode != AcMode.FAN && temperatureC < maxTempC,
                    onClick = { onTempDelta(+1) }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Surface(
                onClick = onTogglePower,
                shape = RoundedCornerShape(18.dp),
                color = if (power) accent else AirConColors.SurfaceElevated,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (power) accent else AirConColors.Border
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = "Power",
                        tint = if (power) Color(0xFF061523) else AirConColors.TextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (power) "TURN OFF" else "TURN ON",
                        color = if (power) Color(0xFF061523) else AirConColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun CircleActionButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = if (enabled) AirConColors.SurfaceElevated else AirConColors.SurfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, AirConColors.Border),
        modifier = Modifier.size(56.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) AirConColors.TextPrimary else AirConColors.TextMuted,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun PresetChip(
    name: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = AirConColors.Surface,
        border = BorderStroke(1.dp, AirConColors.Border)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = name,
                color = AirConColors.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = AirConColors.TextSecondary,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun SelectableTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(72.dp),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accent.copy(alpha = 0.18f) else AirConColors.Surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else AirConColors.Border
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) accent else AirConColors.TextSecondary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                color = if (selected) AirConColors.TextPrimary else AirConColors.TextSecondary,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            )
        }
    }
}

@Composable
private fun SelectablePill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(42.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent.copy(alpha = 0.18f) else AirConColors.Surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else AirConColors.Border
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) accent else AirConColors.TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                color = if (selected) AirConColors.TextPrimary else AirConColors.TextSecondary,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FeatureToggleButton(
    label: String,
    icon: ImageVector,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (active) activeColor.copy(alpha = 0.18f) else AirConColors.Surface,
        border = BorderStroke(
            width = if (active) 1.5.dp else 1.dp,
            color = if (active) activeColor else AirConColors.Border
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) activeColor else AirConColors.TextSecondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                color = if (active) AirConColors.TextPrimary else AirConColors.TextSecondary,
                fontSize = 13.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SectionLabel(title: String) {
    Text(
        text = title.uppercase(),
        color = AirConColors.TextMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(start = 2.dp, top = 2.dp)
    )
}

private fun modeIcon(mode: AcMode): ImageVector = when (mode) {
    AcMode.COOL -> Icons.Rounded.AcUnit
    AcMode.DRY -> Icons.Rounded.WaterDrop
    AcMode.FAN -> Icons.Rounded.Air
    AcMode.AUTO -> Icons.Rounded.AutoMode
    AcMode.HEAT -> Icons.Rounded.WbSunny
}
