package com.olas1.hmi

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.olas1.hmi.overlay.FloatingNavService
import com.olas1.hmi.ui.AppDrawerScreen
import com.olas1.hmi.ui.DashboardScreen
import com.olas1.hmi.ui.HmiTab
import com.olas1.hmi.ui.HmiViewModel
import com.olas1.hmi.ui.QuickSettingsScreen
import com.olas1.hmi.ui.theme.HMI_WALLPAPERS
import com.olas1.hmi.ui.theme.HmiWallpaper
import com.olas1.hmi.ui.theme.HmiWallpaperBackground
import com.olas1.hmi.ui.theme.OlaHmiTheme

class MainActivity : ComponentActivity() {

    private val viewModel: HmiViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableImmersiveMode()
        handleIntentTab(intent)

        setContent {
            val selectedTab by viewModel.selectedTab.collectAsState()
            val wallpaperId by viewModel.wallpaperId.collectAsState()
            val telemetry by viewModel.telemetry.collectAsState()
            val tripOffsetKm by viewModel.tripOffsetKm.collectAsState()
            val tripResetLabel by viewModel.tripResetLabel.collectAsState()
            val apps by viewModel.installedApps.collectAsState()
            val brightness by viewModel.brightness.collectAsState()
            val volume by viewModel.mediaVolume.collectAsState()
            val simulationMode by viewModel.simulationMode.collectAsState()
            var overlayActive by remember { mutableStateOf(FloatingNavService.isRunning) }

            val activeWallpaper = HMI_WALLPAPERS.getOrElse(wallpaperId) { HMI_WALLPAPERS.first() }

            OlaHmiTheme(darkTheme = true) {
                HmiRootLayout(
                    selectedTab = selectedTab,
                    wallpaper = activeWallpaper,
                    onSelectTab = viewModel::selectTab
                ) {
                    when (selectedTab) {
                        HmiTab.DASHBOARD -> DashboardScreen(
                            telemetry = telemetry,
                            wallpaper = activeWallpaper,
                            tripOffsetKm = tripOffsetKm,
                            tripResetLabel = tripResetLabel,
                            onCycleWallpaper = viewModel::cycleWallpaper,
                            onToggleDemoParked = viewModel::toggleDemoParked,
                            onCycleDemoMode = viewModel::cycleDemoRideMode,
                            onResetTrip = viewModel::resetTrip,
                            onOpenApps = { viewModel.selectTab(HmiTab.APPS) },
                            onOpenSettings = { viewModel.selectTab(HmiTab.SETTINGS) },
                            onExitToStockHmi = { exitToOriginalHmi() },
                            onQuickLaunchMaps = { launchFirstAvailable(listOf("com.google.android.apps.maps", "net.osmand", "com.mappls.app")) },
                            onQuickLaunchMusic = { launchFirstAvailable(listOf("com.spotify.music", "com.google.android.apps.youtube.music", "org.videolan.vlc")) },
                            onQuickLaunchBrowser = { launchFirstAvailable(listOf("org.mozilla.focus", "com.android.chrome", "org.chromium.webview_shell")) }
                        )

                        HmiTab.APPS -> AppDrawerScreen(
                            apps = apps,
                            onLaunchApp = { pkg ->
                                if (!viewModel.launchApp(pkg)) {
                                    Toast.makeText(this, "Unable to launch $pkg", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onRefresh = viewModel::refreshInstalledApps
                        )

                        HmiTab.SETTINGS -> QuickSettingsScreen(
                            brightnessPercent = brightness,
                            volumePercent = volume,
                            selectedWallpaperId = wallpaperId,
                            simulationMode = simulationMode,
                            overlayRunning = overlayActive,
                            onSelectWallpaper = viewModel::selectWallpaper,
                            onBrightnessChange = { pct ->
                                if (!viewModel.setScreenBrightness(pct)) {
                                    startActivity(
                                        Intent(
                                            Settings.ACTION_MANAGE_WRITE_SETTINGS,
                                            Uri.parse("package:$packageName")
                                        )
                                    )
                                }
                            },
                            onVolumeChange = viewModel::setMediaVolume,
                            onToggleSimulation = viewModel::toggleSimulationMode,
                            onToggleOverlay = {
                                overlayActive = toggleFloatingOverlay()
                            },
                            onOpenWifiSettings = { openSystemActivity(Settings.ACTION_WIFI_SETTINGS) },
                            onOpenBluetoothSettings = { openSystemActivity(Settings.ACTION_BLUETOOTH_SETTINGS) },
                            onOpenSystemSettings = { openSystemActivity(Settings.ACTION_SETTINGS) },
                            onExitToStockHmi = { exitToOriginalHmi() }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntentTab(intent)
    }

    private fun handleIntentTab(intent: Intent?) {
        if (intent?.getStringExtra(EXTRA_OPEN_TAB) == "APPS") {
            viewModel.selectTab(HmiTab.APPS)
        }
    }

    private fun toggleFloatingOverlay(): Boolean {
        val serviceIntent = Intent(this, FloatingNavService::class.java)
        if (FloatingNavService.isRunning) {
            stopService(serviceIntent)
            return false
        }
        if (!Settings.canDrawOverlays(this)) {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
            )
            Toast.makeText(this, "Grant 'Display over other apps' permission", Toast.LENGTH_LONG).show()
            return false
        }
        startService(serviceIntent)
        return true
    }

    private fun launchFirstAvailable(candidates: List<String>) {
        val installed = viewModel.installedApps.value.map { it.packageName }.toSet()
        val match = candidates.firstOrNull { it in installed }
        if (match != null) {
            viewModel.launchApp(match)
        } else {
            Toast.makeText(this, "App not installed — opening App Drawer", Toast.LENGTH_SHORT).show()
            viewModel.selectTab(HmiTab.APPS)
        }
    }

    private fun openSystemActivity(action: String) {
        runCatching {
            startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            Toast.makeText(this, "Cannot open settings screen", Toast.LENGTH_SHORT).show()
        }
    }

    private fun exitToOriginalHmi() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        val stockHome = packageManager.queryIntentActivities(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            .firstOrNull { it.activityInfo.packageName != packageName }

        if (stockHome != null) {
            val launch = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                setClassName(stockHome.activityInfo.packageName, stockHome.activityInfo.name)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(launch)
        } else {
            finish()
        }
    }

    private fun enableImmersiveMode() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    companion object {
        const val EXTRA_OPEN_TAB = "extra_open_tab"
    }
}

@Composable
private fun HmiRootLayout(
    selectedTab: HmiTab,
    wallpaper: HmiWallpaper,
    onSelectTab: (HmiTab) -> Unit,
    content: @Composable () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        HmiWallpaperBackground(wallpaper = wallpaper)

        Row(modifier = Modifier.fillMaxSize()) {
            if (selectedTab != HmiTab.DASHBOARD) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight(),
                    containerColor = Color(0xAA0D131C)
                ) {
                    Spacer(Modifier.height(16.dp))
                    NavigationRailItem(
                        selected = false,
                        onClick = { onSelectTab(HmiTab.DASHBOARD) },
                        icon = { Icon(Icons.Rounded.Speed, contentDescription = "Cluster") },
                        label = { Text("Cluster") }
                    )
                    Spacer(Modifier.height(8.dp))
                    NavigationRailItem(
                        selected = selectedTab == HmiTab.APPS,
                        onClick = { onSelectTab(HmiTab.APPS) },
                        icon = { Icon(Icons.Rounded.Apps, contentDescription = "Apps") },
                        label = { Text("Apps") }
                    )
                    Spacer(Modifier.height(8.dp))
                    NavigationRailItem(
                        selected = selectedTab == HmiTab.SETTINGS,
                        onClick = { onSelectTab(HmiTab.SETTINGS) },
                        icon = { Icon(Icons.Rounded.Settings, contentDescription = "Settings") },
                        label = { Text("Settings") }
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "S1 HMI",
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.55f),
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                content()
            }
        }
    }
}
