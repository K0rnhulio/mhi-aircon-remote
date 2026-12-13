package com.aircon.mhi.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.aircon.mhi.ir.AcMode

object AirConColors {
    val Background = Color(0xFF0A1018)
    val Surface = Color(0xFF121C2A)
    val SurfaceVariant = Color(0xFF1A2738)
    val SurfaceElevated = Color(0xFF223349)
    val Border = Color(0xFF283A52)
    val TextPrimary = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)

    val CoolAccent = Color(0xFF38BDF8)
    val DryAccent = Color(0xFF2DD4BF)
    val FanAccent = Color(0xFFA78BFA)
    val AutoAccent = Color(0xFFFBBF24)
    val HeatAccent = Color(0xFFFB7185)
    val OffAccent = Color(0xFF475569)

    val Success = Color(0xFF34D399)
    val Warning = Color(0xFFFBBF24)
    val Danger = Color(0xFFF87171)

    fun accentFor(power: Boolean, mode: AcMode): Color {
        if (!power) return OffAccent
        return when (mode) {
            AcMode.COOL -> CoolAccent
            AcMode.DRY -> DryAccent
            AcMode.FAN -> FanAccent
            AcMode.AUTO -> AutoAccent
            AcMode.HEAT -> HeatAccent
        }
    }
}

private val DarkColorScheme = darkColorScheme(
    primary = AirConColors.CoolAccent,
    onPrimary = Color(0xFF062033),
    secondary = AirConColors.DryAccent,
    background = AirConColors.Background,
    surface = AirConColors.Surface,
    surfaceVariant = AirConColors.SurfaceVariant,
    onBackground = AirConColors.TextPrimary,
    onSurface = AirConColors.TextPrimary,
    onSurfaceVariant = AirConColors.TextSecondary,
    outline = AirConColors.Border
)

@Composable
fun AirConTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        content = content
    )
}
