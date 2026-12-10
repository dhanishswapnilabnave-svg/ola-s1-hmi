package com.olas1.hmi.telemetry

import android.annotation.SuppressLint
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.math.roundToInt
import kotlin.math.sin

enum class RideMode(val label: String, val accentHex: Long, val kmPerPercent: Float) {
    ECO("ECO", 0xFF00E676, 1.55f),
    NORMAL("NORMAL", 0xFF00B0FF, 1.30f),
    SPORT("SPORT", 0xFFFF9100, 1.15f),
    HYPER("HYPER", 0xFFFF1744, 0.95f)
}

data class TelemetrySnapshot(
    val speedKmh: Int = 0,
    val batteryPercent: Int = 87,
    val estimatedRangeKm: Int = 100,
    val rideMode: RideMode = RideMode.NORMAL,
    val powerKw: Float = 0.0f,
    val isParked: Boolean = true,
    val sideStandDown: Boolean = true,
    val motorTempC: Int = 34,
    val batteryTempC: Int = 29,
    val odometerKm: Float = 987.0f,
    val tripKm: Float = 987.3f,
    val diagnosticsPortReachable: Boolean = false,
    val isSimulated: Boolean = true,
    val headUnitModel: String = "Ola S1 Pro"
)

/**
 * Read-only infotainment telemetry provider.
 *
 * Strictly operates in Android userland: probes local read-only system properties and
 * checks if the local MoveOS diagnostics daemon (127.0.0.1:50005) is listening.
 * Never writes to MCU, BMS, or powertrain interfaces.
 */
class TelemetryRepository {

    fun observeTelemetry(
        simulationEnabled: Boolean,
        demoParked: Boolean,
        demoRideMode: RideMode
    ): Flow<TelemetrySnapshot> = flow {
        var tick = 0
        val deviceLabel = readSystemProp("ro.product.model").ifBlank { "Ola S1 Pro" }

        while (true) {
            val diagUp = isLocalPortOpen("127.0.0.1", 50005, timeoutMs = 150)

            val propSoc = readSystemProp("sys.ola.battery.soc").toIntOrNull()
            val propSpeed = readSystemProp("sys.ola.vehicle.speed").toIntOrNull()
            val propRange = readSystemProp("sys.ola.vehicle.range").toIntOrNull()
            val propPower = readSystemProp("sys.ola.power.kw").toFloatOrNull()
            val propMode = readSystemProp("sys.ola.ride.mode")
            val propStand = readSystemProp("sys.ola.sidestand")
            val propParked = readSystemProp("sys.ola.parked")

            val hasLiveProps = propSoc != null && propSpeed != null

            if (hasLiveProps && !simulationEnabled) {
                val soc = (propSoc ?: 0).coerceIn(0, 100)
                val mode = parseRideMode(propMode)
                val speed = (propSpeed ?: 0).coerceAtLeast(0)
                val standDown = propStand.equals("1", true) || propStand.equals("true", true)
                val parked = propParked.equals("1", true) || propParked.equals("true", true) || standDown

                emit(
                    TelemetrySnapshot(
                        speedKmh = if (parked) 0 else speed,
                        batteryPercent = soc,
                        estimatedRangeKm = propRange ?: (soc * mode.kmPerPercent).roundToInt(),
                        rideMode = mode,
                        powerKw = if (parked) 0.0f else (propPower ?: 0.0f),
                        isParked = parked,
                        sideStandDown = standDown,
                        motorTempC = readSystemProp("sys.ola.motor.temp").toIntOrNull() ?: 36,
                        batteryTempC = readSystemProp("sys.ola.battery.temp").toIntOrNull() ?: 30,
                        odometerKm = readSystemProp("sys.ola.odo").toFloatOrNull() ?: 0f,
                        tripKm = readSystemProp("sys.ola.trip").toFloatOrNull() ?: 0f,
                        diagnosticsPortReachable = diagUp,
                        isSimulated = false,
                        headUnitModel = deviceLabel
                    )
                )
            } else {
                val soc = 87
                val rangeKm = (soc * demoRideMode.kmPerPercent).roundToInt()
                if (demoParked) {
                    emit(
                        TelemetrySnapshot(
                            speedKmh = 0,
                            batteryPercent = soc,
                            estimatedRangeKm = rangeKm,
                            rideMode = demoRideMode,
                            powerKw = 0.0f,
                            isParked = true,
                            sideStandDown = true,
                            motorTempC = 34,
                            batteryTempC = 29,
                            odometerKm = 987.0f,
                            tripKm = 987.3f,
                            diagnosticsPortReachable = diagUp,
                            isSimulated = true,
                            headUnitModel = deviceLabel
                        )
                    )
                } else {
                    val phase = tick * 0.16
                    val simSpeed = (48 + 30 * sin(phase)).roundToInt().coerceIn(0, 116)
                    val simPower = ((simSpeed / 116f) * 8.5f - 1.2f).coerceIn(-2.0f, 11.0f)
                    emit(
                        TelemetrySnapshot(
                            speedKmh = simSpeed,
                            batteryPercent = soc,
                            estimatedRangeKm = rangeKm,
                            rideMode = demoRideMode,
                            powerKw = simPower,
                            isParked = false,
                            sideStandDown = false,
                            motorTempC = 38 + (simSpeed / 14),
                            batteryTempC = 31,
                            odometerKm = 987.0f + (tick * 0.01f),
                            tripKm = 987.3f + (tick * 0.01f),
                            diagnosticsPortReachable = diagUp,
                            isSimulated = true,
                            headUnitModel = deviceLabel
                        )
                    )
                }
            }
            tick++
            delay(500L)
        }
    }

    private fun parseRideMode(raw: String): RideMode = when (raw.trim().uppercase()) {
        "ECO" -> RideMode.ECO
        "SPORT" -> RideMode.SPORT
        "HYPER" -> RideMode.HYPER
        else -> RideMode.NORMAL
    }

    private fun isLocalPortOpen(host: String, port: Int, timeoutMs: Int): Boolean {
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), timeoutMs)
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    @SuppressLint("PrivateApi")
    private fun readSystemProp(key: String): String {
        return try {
            val clazz = Class.forName("android.os.SystemProperties")
            val getMethod = clazz.getMethod("get", String::class.java, String::class.java)
            (getMethod.invoke(null, key, "") as? String).orEmpty()
        } catch (_: Exception) {
            ""
        }
    }
}
