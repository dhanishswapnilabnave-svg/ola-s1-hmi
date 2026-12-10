package com.olas1.hmi.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.olas1.hmi.ui.theme.HMI_WALLPAPERS
import com.olas1.hmi.ui.theme.HmiWallpaper

@Composable
fun QuickSettingsScreen(
    brightnessPercent: Int,
    volumePercent: Int,
    selectedWallpaperId: Int,
    simulationMode: Boolean,
    overlayRunning: Boolean,
    onSelectWallpaper: (Int) -> Unit,
    onBrightnessChange: (Int) -> Unit,
    onVolumeChange: (Int) -> Unit,
    onToggleSimulation: () -> Unit,
    onToggleOverlay: () -> Unit,
    onOpenWifiSettings: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onExitToStockHmi: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "HMI Quick Settings & Wallpapers",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )

        // 10-Wallpaper Selector Carousel
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xCC131922)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Dashboard Wallpapers (10 Themes)",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = Color.White
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(end = 8.dp)
                ) {
                    items(HMI_WALLPAPERS, key = { it.id }) { wp ->
                        WallpaperCard(
                            wallpaper = wp,
                            selected = wp.id == selectedWallpaperId,
                            onClick = { onSelectWallpaper(wp.id) }
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(18.dp),
                color = Color(0xCC131922)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Display Brightness: $brightnessPercent%", fontWeight = FontWeight.SemiBold, color = Color.White)
                    Slider(
                        value = brightnessPercent.toFloat(),
                        onValueChange = { onBrightnessChange(it.toInt()) },
                        valueRange = 10f..100f
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Media Volume: $volumePercent%", fontWeight = FontWeight.SemiBold, color = Color.White)
                    Slider(
                        value = volumePercent.toFloat(),
                        onValueChange = { onVolumeChange(it.toInt()) },
                        valueRange = 0f..100f
                    )
                }
            }

            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(18.dp),
                color = Color(0xCC131922)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SettingToggleRow(
                        title = "Demo Telemetry Simulation",
                        subtitle = "Preview gauges & Park/Ride when parked",
                        checked = simulationMode,
                        onCheckedChange = { onToggleSimulation() }
                    )
                    SettingToggleRow(
                        title = "Floating Return Pill",
                        subtitle = "Keep HMI/Apps/Settings pill over Maps",
                        checked = overlayRunning,
                        onCheckedChange = { onToggleOverlay() }
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xCC131922)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FilledTonalButton(
                    onClick = onOpenWifiSettings,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Wi-Fi Settings")
                }
                FilledTonalButton(
                    onClick = onOpenBluetoothSettings,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Bluetooth Settings")
                }
                Button(
                    onClick = onOpenSystemSettings,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Android Settings")
                }
                Button(
                    onClick = onExitToStockHmi,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Stock Ola HMI")
                }
            }
        }
    }
}

@Composable
private fun WallpaperCard(
    wallpaper: HmiWallpaper,
    selected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (selected) wallpaper.accentColor else Color.White.copy(alpha = 0.16f)
    val borderWidth = if (selected) 2.5.dp else 1.dp

    Box(
        modifier = Modifier
            .width(136.dp)
            .height(76.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(wallpaper.bgTop, wallpaper.glowPrimary, wallpaper.bgBottom)
                )
            )
            .border(borderWidth, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
        contentAlignment = Alignment.BottomStart
    ) {
        Column {
            Text(
                text = "${wallpaper.id + 1}. ${wallpaper.name}",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = wallpaper.subtitle,
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 10.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = Color.White)
            Text(
                subtitle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
