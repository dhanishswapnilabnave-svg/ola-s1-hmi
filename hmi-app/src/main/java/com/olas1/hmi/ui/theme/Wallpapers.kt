package com.olas1.hmi.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

data class HmiWallpaper(
    val id: Int,
    val name: String,
    val subtitle: String,
    val bgTop: Color,
    val bgBottom: Color,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val accentColor: Color,
    val showGrid: Boolean = false
)

val HMI_WALLPAPERS = listOf(
    HmiWallpaper(
        id = 0,
        name = "Midnight MoveOS",
        subtitle = "Classic S1 Pro slate glow",
        bgTop = Color(0xFF0D1520),
        bgBottom = Color(0xFF06090E),
        glowPrimary = Color(0xFF1E3A5F),
        glowSecondary = Color(0xFF00B0FF),
        accentColor = Color(0xFF00E5FF)
    ),
    HmiWallpaper(
        id = 1,
        name = "Carbon Stealth",
        subtitle = "Matte dark + cyan rim",
        bgTop = Color(0xFF111317),
        bgBottom = Color(0xFF07080A),
        glowPrimary = Color(0xFF1E293B),
        glowSecondary = Color(0xFF06B6D4),
        accentColor = Color(0xFF22D3EE),
        showGrid = true
    ),
    HmiWallpaper(
        id = 2,
        name = "Hyper Crimson",
        subtitle = "Sport racing red",
        bgTop = Color(0xFF1A0B10),
        bgBottom = Color(0xFF080406),
        glowPrimary = Color(0xFF7F1D1D),
        glowSecondary = Color(0xFFFF1744),
        accentColor = Color(0xFFFF5252)
    ),
    HmiWallpaper(
        id = 3,
        name = "Emerald Eco",
        subtitle = "Aurora green efficiency",
        bgTop = Color(0xFF071A14),
        bgBottom = Color(0xFF040B09),
        glowPrimary = Color(0xFF065F46),
        glowSecondary = Color(0xFF00E676),
        accentColor = Color(0xFF00E676)
    ),
    HmiWallpaper(
        id = 4,
        name = "Cyber Neon",
        subtitle = "Synthwave violet grid",
        bgTop = Color(0xFF160B2E),
        bgBottom = Color(0xFF070510),
        glowPrimary = Color(0xFF6D28D9),
        glowSecondary = Color(0xFF00E5FF),
        accentColor = Color(0xFFE879F9),
        showGrid = true
    ),
    HmiWallpaper(
        id = 5,
        name = "Solar Amber",
        subtitle = "Warm bronze horizon",
        bgTop = Color(0xFF1C1308),
        bgBottom = Color(0xFF090704),
        glowPrimary = Color(0xFF92400E),
        glowSecondary = Color(0xFFFFAB00),
        accentColor = Color(0xFFFFCA28)
    ),
    HmiWallpaper(
        id = 6,
        name = "Arctic Titanium",
        subtitle = "Cool metallic frost",
        bgTop = Color(0xFF16202A),
        bgBottom = Color(0xFF0A0F14),
        glowPrimary = Color(0xFF475569),
        glowSecondary = Color(0xFF38BDF8),
        accentColor = Color(0xFF7DD3FC)
    ),
    HmiWallpaper(
        id = 7,
        name = "Cobalt Storm",
        subtitle = "Deep electric blue",
        bgTop = Color(0xFF0A1633),
        bgBottom = Color(0xFF040814),
        glowPrimary = Color(0xFF1D4ED8),
        glowSecondary = Color(0xFF60A5FA),
        accentColor = Color(0xFF3B82F6)
    ),
    HmiWallpaper(
        id = 8,
        name = "Amethyst Dusk",
        subtitle = "Plum indigo mist",
        bgTop = Color(0xFF1E0F24),
        bgBottom = Color(0xFF09050C),
        glowPrimary = Color(0xFF86198F),
        glowSecondary = Color(0xFFF472B6),
        accentColor = Color(0xFFF472B6)
    ),
    HmiWallpaper(
        id = 9,
        name = "Pure OLED Black",
        subtitle = "Zero-glare night ride",
        bgTop = Color(0xFF000000),
        bgBottom = Color(0xFF000000),
        glowPrimary = Color(0xFF0F172A),
        glowSecondary = Color(0xFF00E5FF),
        accentColor = Color(0xFF00E5FF)
    )
)

@Composable
fun HmiWallpaperBackground(
    wallpaper: HmiWallpaper,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(wallpaper.bgTop, wallpaper.bgBottom)
            )
        )

        // Center speedometer halo glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    wallpaper.glowPrimary.copy(alpha = 0.42f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.48f, size.height * 0.52f),
                radius = size.minDimension * 0.55f
            ),
            radius = size.minDimension * 0.55f,
            center = Offset(size.width * 0.48f, size.height * 0.52f)
        )

        // Right battery ring subtle glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    wallpaper.glowSecondary.copy(alpha = 0.16f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.83f, size.height * 0.48f),
                radius = size.minDimension * 0.30f
            ),
            radius = size.minDimension * 0.30f,
            center = Offset(size.width * 0.83f, size.height * 0.48f)
        )

        if (wallpaper.showGrid) {
            val step = 42f
            val gridColor = wallpaper.accentColor.copy(alpha = 0.05f)
            var x = 0f
            while (x < size.width) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += step
            }
        }
    }
}
