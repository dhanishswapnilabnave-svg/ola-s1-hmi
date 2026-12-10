package com.olas1.hmi.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.media.AudioManager
import android.provider.Settings
import android.view.KeyEvent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.olas1.hmi.telemetry.RideMode
import com.olas1.hmi.telemetry.TelemetryRepository
import com.olas1.hmi.telemetry.TelemetrySnapshot
import com.olas1.hmi.ui.theme.HMI_WALLPAPERS
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class HmiTab {
    DASHBOARD,
    APPS,
    SETTINGS
}

data class InstalledAppInfo(
    val label: String,
    val packageName: String,
    val icon: Drawable?
)

@OptIn(ExperimentalCoroutinesApi::class)
class HmiViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("ola_s1_hmi_prefs", Context.MODE_PRIVATE)
    private val telemetryRepo = TelemetryRepository()
    private val audioManager = application.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val _selectedTab = MutableStateFlow(HmiTab.DASHBOARD)
    val selectedTab: StateFlow<HmiTab> = _selectedTab.asStateFlow()

    private val _wallpaperId = MutableStateFlow(prefs.getInt(KEY_WALLPAPER_ID, 0).coerceIn(0, HMI_WALLPAPERS.lastIndex))
    val wallpaperId: StateFlow<Int> = _wallpaperId.asStateFlow()

    private val _simulationMode = MutableStateFlow(true)
    val simulationMode: StateFlow<Boolean> = _simulationMode.asStateFlow()

    private val _demoParked = MutableStateFlow(true)
    val demoParked: StateFlow<Boolean> = _demoParked.asStateFlow()

    private val _demoRideMode = MutableStateFlow(RideMode.NORMAL)
    val demoRideMode: StateFlow<RideMode> = _demoRideMode.asStateFlow()

    private val _tripOffsetKm = MutableStateFlow(prefs.getFloat(KEY_TRIP_OFFSET, 0f))
    val tripOffsetKm: StateFlow<Float> = _tripOffsetKm.asStateFlow()

    private val _tripResetLabel = MutableStateFlow(
        prefs.getString(KEY_TRIP_RESET_LABEL, "Trip has never been reset") ?: "Trip has never been reset"
    )
    val tripResetLabel: StateFlow<String> = _tripResetLabel.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _mediaVolume = MutableStateFlow(readCurrentMediaVolume())
    val mediaVolume: StateFlow<Int> = _mediaVolume.asStateFlow()

    private val _brightness = MutableStateFlow(readCurrentBrightness())
    val brightness: StateFlow<Int> = _brightness.asStateFlow()

    val telemetry: StateFlow<TelemetrySnapshot> = combine(
        _simulationMode,
        _demoParked,
        _demoRideMode
    ) { sim, parked, mode -> Triple(sim, parked, mode) }
        .flatMapLatest { (sim, parked, mode) ->
            telemetryRepo.observeTelemetry(sim, parked, mode)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TelemetrySnapshot()
        )

    init {
        refreshInstalledApps()
    }

    fun selectTab(tab: HmiTab) {
        _selectedTab.value = tab
    }

    fun selectWallpaper(id: Int) {
        val safeId = id.coerceIn(0, HMI_WALLPAPERS.lastIndex)
        _wallpaperId.value = safeId
        prefs.edit().putInt(KEY_WALLPAPER_ID, safeId).apply()
    }

    fun cycleWallpaper() {
        val next = (_wallpaperId.value + 1) % HMI_WALLPAPERS.size
        selectWallpaper(next)
    }

    fun toggleSimulationMode() {
        _simulationMode.value = !_simulationMode.value
    }

    fun toggleDemoParked() {
        _demoParked.value = !_demoParked.value
    }

    fun cycleDemoRideMode() {
        val modes = RideMode.entries
        val next = modes[(_demoRideMode.value.ordinal + 1) % modes.size]
        _demoRideMode.value = next
    }

    fun resetTrip(currentRawTripKm: Float) {
        val time = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
        val label = "Trip reset at $time"
        _tripOffsetKm.value = currentRawTripKm
        _tripResetLabel.value = label
        prefs.edit()
            .putFloat(KEY_TRIP_OFFSET, currentRawTripKm)
            .putString(KEY_TRIP_RESET_LABEL, label)
            .apply()
    }

    fun refreshInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val pm = app.packageManager
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolved = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            val list = resolved
                .asSequence()
                .filter { it.activityInfo.packageName != app.packageName }
                .map { info ->
                    InstalledAppInfo(
                        label = info.loadLabel(pm).toString(),
                        packageName = info.activityInfo.packageName,
                        icon = runCatching { info.loadIcon(pm) }.getOrNull()
                    )
                }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase() }
                .toList()
            _installedApps.value = list
        }
    }

    fun launchApp(packageName: String): Boolean {
        val ctx = getApplication<Application>()
        val launchIntent = ctx.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(launchIntent)
        return true
    }

    fun sendMediaKey(keyCode: Int) {
        val down = KeyEvent(KeyEvent.ACTION_DOWN, keyCode)
        val up = KeyEvent(KeyEvent.ACTION_UP, keyCode)
        audioManager.dispatchMediaKeyEvent(down)
        audioManager.dispatchMediaKeyEvent(up)
    }

    fun setMediaVolume(percent: Int) {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = ((percent.coerceIn(0, 100) / 100f) * max).toInt()
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        _mediaVolume.value = percent.coerceIn(0, 100)
    }

    fun setScreenBrightness(percent: Int): Boolean {
        val ctx = getApplication<Application>()
        if (!Settings.System.canWrite(ctx)) return false
        val value = ((percent.coerceIn(5, 100) / 100f) * 255).toInt().coerceIn(10, 255)
        Settings.System.putInt(
            ctx.contentResolver,
            Settings.System.SCREEN_BRIGHTNESS_MODE,
            Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
        )
        Settings.System.putInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS, value)
        _brightness.value = percent.coerceIn(5, 100)
        return true
    }

    private fun readCurrentMediaVolume(): Int {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        return ((cur.toFloat() / max) * 100).toInt().coerceIn(0, 100)
    }

    private fun readCurrentBrightness(): Int {
        return try {
            val raw = Settings.System.getInt(
                getApplication<Application>().contentResolver,
                Settings.System.SCREEN_BRIGHTNESS
            )
            ((raw / 255f) * 100).toInt().coerceIn(5, 100)
        } catch (_: Exception) {
            80
        }
    }

    companion object {
        private const val KEY_WALLPAPER_ID = "wallpaper_id"
        private const val KEY_TRIP_OFFSET = "trip_offset_km"
        private const val KEY_TRIP_RESET_LABEL = "trip_reset_label"
    }
}
