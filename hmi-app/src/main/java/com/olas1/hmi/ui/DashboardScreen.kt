package com.olas1.hmi.ui

import android.graphics.Paint
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.ExitToApp
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.olas1.hmi.telemetry.TelemetrySnapshot
import com.olas1.hmi.ui.theme.AmberWarn
import com.olas1.hmi.ui.theme.HmiWallpaper
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun DashboardScreen(
    telemetry: TelemetrySnapshot,
    wallpaper: HmiWallpaper,
    tripOffsetKm: Float,
    tripResetLabel: String,
    onCycleWallpaper: () -> Unit,
    onToggleDemoParked: () -> Unit,
    onCycleDemoMode: () -> Unit,
    onResetTrip: (Float) -> Unit,
    onOpenApps: () -> Unit,
    onOpenSettings: () -> Unit,
    onExitToStockHmi: () -> Unit,
    onQuickLaunchMaps: () -> Unit,
    onQuickLaunchMusic: () -> Unit,
    onQuickLaunchBrowser: () -> Unit,
    modifier: Modifier = Modifier
) {
    var clockText by remember { mutableStateOf(currentTimeFormatted()) }
    LaunchedEffect(Unit) {
        while (true) {
            clockText = currentTimeFormatted()
            delay(15_000L)
        }
    }

    val displayedTrip = (telemetry.tripKm - tripOffsetKm).coerceAtLeast(0f)
    val accent = wallpaper.accentColor

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // 1. Top Status Bar (matches S1 Pro top bar)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = Color(telemetry.rideMode.accentHex).copy(alpha = 0.22f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.clickable(onClick = onCycleDemoMode)
                ) {
                    Text(
                        text = telemetry.rideMode.label,
                        color = Color(telemetry.rideMode.accentHex),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                if (telemetry.sideStandDown) {
                    Surface(
                        color = AmberWarn,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "SIDE STAND",
                            color = Color.Black,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Surface(
                    color = Color(0x44FFFFFF),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.clickable(onClick = onCycleWallpaper)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = "Wallpaper",
                            tint = accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${wallpaper.id + 1}/10",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Text(
                text = clockText,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(onClick = onOpenApps, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Apps, contentDescription = "Apps", tint = Color.White, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onOpenSettings, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = Color.White, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onExitToStockHmi, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.ExitToApp, contentDescription = "Exit to Stock HMI", tint = Color(0xFFFFAB00), modifier = Modifier.size(18.dp))
                }
                Icon(Icons.Rounded.Wifi, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Icon(Icons.Rounded.Bluetooth, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Icon(Icons.Rounded.Navigation, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            }
        }

        // 2. Main Cluster Row: Left App Shortcuts | Center P/Speed Dial | Right Battery Ring & e-Range
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left floating shortcut tiles (like NewPipe / TuxR in the photo)
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ShortcutGlassTile(
                        label = "Maps",
                        icon = Icons.Rounded.Directions,
                        accent = accent,
                        onClick = onQuickLaunchMaps
                    )
                    ShortcutGlassTile(
                        label = "Music",
                        icon = Icons.Rounded.MusicNote,
                        accent = accent,
                        onClick = onQuickLaunchMusic
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ShortcutGlassTile(
                        label = "Browser",
                        icon = Icons.Rounded.Public,
                        accent = accent,
                        onClick = onQuickLaunchBrowser
                    )
                    ShortcutGlassTile(
                        label = "All Apps",
                        icon = Icons.Rounded.Apps,
                        accent = accent,
                        onClick = onOpenApps
                    )
                }
            }

            // Center Circular Speedometer / Park Dial
            S1CenterDial(
                telemetry = telemetry,
                accentColor = accent,
                onClick = onToggleDemoParked,
                modifier = Modifier.size(275.dp)
            )

            // Right Battery % Ring + e-Range
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(end = 10.dp)
            ) {
                BatteryRingGauge(
                    percent = telemetry.batteryPercent,
                    accentColor = accent,
                    modifier = Modifier.size(116.dp)
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "${telemetry.estimatedRangeKm} km",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "e-range",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 12.sp
                )
            }
        }

        // 3. Bottom Odometer & Trip Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = String.format(Locale.US, "%.0f km", telemetry.odometerKm),
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "odometer",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 12.sp
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { onResetTrip(telemetry.tripKm) }
            ) {
                Text(
                    text = String.format(Locale.US, "%.1f km", displayedTrip),
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "trip",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 12.sp
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Reset Trip",
                    tint = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(14.dp)
                )
            }

            Text(
                text = tripResetLabel,
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 12.sp
            )

            Spacer(Modifier.weight(1f))

            if (telemetry.isSimulated) {
                Text(
                    text = "TAP DIAL: PARK/RIDE",
                    color = accent.copy(alpha = 0.75f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun ShortcutGlassTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .size(width = 72.dp, height = 68.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x551A2535))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 11.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun S1CenterDial(
    telemetry: TelemetrySnapshot,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedSpeed by animateFloatAsState(
        targetValue = if (telemetry.isParked) 0f else telemetry.speedKmh.coerceIn(0, 120).toFloat(),
        animationSpec = tween(durationMillis = 320),
        label = "dialSpeed"
    )

    Box(
        modifier = modifier.clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pad = 26.dp.toPx()
            val radius = (size.minDimension / 2f) - pad
            val center = Offset(size.width / 2f, size.height / 2f)
            val arcSize = Size(radius * 2f, radius * 2f)
            val topLeft = Offset(center.x - radius, center.y - radius)

            // Subtle inner dial disc
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x55223044), Color(0x220E141E)),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )

            // Base 270-degree ring
            drawArc(
                color = Color.White.copy(alpha = 0.22f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // Active speed sweep
            if (animatedSpeed > 0.5f) {
                val sweep = (animatedSpeed / 120f) * 270f
                drawArc(
                    color = accentColor,
                    startAngle = 135f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Tick marks & numeric labels: 0, 20, 40, 60, 80, 100, 120
            val textPaint = Paint().apply {
                color = android.graphics.Color.argb(200, 226, 232, 240)
                textSize = 11.sp.toPx()
                textAlign = Paint.Align.CENTER
                isAntiAlias = true
            }

            for (v in 0..120 step 20) {
                val angleDeg = 135.0 + (v / 120.0) * 270.0
                val rad = Math.toRadians(angleDeg)
                val inner = Offset(
                    x = center.x + (radius - 6.dp.toPx()) * cos(rad).toFloat(),
                    y = center.y + (radius - 6.dp.toPx()) * sin(rad).toFloat()
                )
                val outer = Offset(
                    x = center.x + (radius + 4.dp.toPx()) * cos(rad).toFloat(),
                    y = center.y + (radius + 4.dp.toPx()) * sin(rad).toFloat()
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.65f),
                    start = inner,
                    end = outer,
                    strokeWidth = 2.dp.toPx()
                )

                val labelPos = Offset(
                    x = center.x + (radius + 17.dp.toPx()) * cos(rad).toFloat(),
                    y = center.y + (radius + 17.dp.toPx()) * sin(rad).toFloat() + 4.dp.toPx()
                )
                drawContext.canvas.nativeCanvas.drawText(
                    v.toString(),
                    labelPos.x,
                    labelPos.y,
                    textPaint
                )
            }
        }

        // Center P / Speed + Power kW bar + PARKED
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(Modifier.height(14.dp))
            if (telemetry.isParked) {
                Text(
                    text = "P",
                    color = Color.White,
                    fontSize = 68.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            } else {
                Text(
                    text = telemetry.speedKmh.toString(),
                    color = Color.White,
                    fontSize = 62.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "km/h",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 13.sp
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "power",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 11.sp
                )
                LinearProgressIndicator(
                    progress = { (kotlin.math.abs(telemetry.powerKw) / 11f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .width(64.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = if (telemetry.powerKw < 0f) Color(0xFF00E676) else accentColor,
                    trackColor = Color.White.copy(alpha = 0.2f)
                )
                Text(
                    text = String.format(Locale.US, "%.1f kW", telemetry.powerKw),
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = if (telemetry.isParked) "PARKED" else telemetry.rideMode.label,
                color = if (telemetry.isParked) Color.White.copy(alpha = 0.7f) else accentColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.5.sp
            )
        }
    }
}

@Composable
private fun BatteryRingGauge(
    percent: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val clamped = percent.coerceIn(0, 100)
    val ringColor = when {
        clamped <= 15 -> Color(0xFFFF1744)
        clamped <= 30 -> AmberWarn
        else -> accentColor
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 7.dp.toPx()
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(stroke / 2f, stroke / 2f)

            drawArc(
                color = Color.White.copy(alpha = 0.16f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = (clamped / 100f) * 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }

        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = clamped.toString(),
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "%",
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 14.sp,
                modifier = Modifier.padding(bottom = 4.dp, start = 2.dp)
            )
        }
    }
}

private fun currentTimeFormatted(): String {
    return SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
}
