package com.olas1.hmi.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val CockpitBgDark = Color(0xFF0A0E14)
val CockpitSurfaceDark = Color(0xFF131922)
val CockpitCardDark = Color(0xFF1B2330)
val ElectricCyan = Color(0xFF00E5FF)
val EmeraldGreen = Color(0xFF00E676)
val AmberWarn = Color(0xFFFFAB00)
val CrimsonAlert = Color(0xFFFF1744)

private val DarkCockpitColors = darkColorScheme(
    primary = ElectricCyan,
    secondary = EmeraldGreen,
    background = CockpitBgDark,
    surface = CockpitSurfaceDark,
    surfaceVariant = CockpitCardDark,
    onPrimary = Color.Black,
    onBackground = Color(0xFFF0F4F8),
    onSurface = Color(0xFFF0F4F8),
    onSurfaceVariant = Color(0xFF94A3B8)
)

private val DayCockpitColors = lightColorScheme(
    primary = Color(0xFF0284C7),
    secondary = Color(0xFF059669),
    background = Color(0xFFF1F5F9),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE2E8F0),
    onPrimary = Color.White,
    onBackground = Color(0xFF0F172A),
    onSurface = Color(0xFF0F172A),
    onSurfaceVariant = Color(0xFF475569)
)

@Composable
fun OlaHmiTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkCockpitColors else DayCockpitColors,
        content = content
    )
}
