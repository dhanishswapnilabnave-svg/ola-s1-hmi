package com.olas1.mods.companion

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.olas1.mods.companion.network.DiscoveredScooter
import com.olas1.mods.companion.network.ScooterDiscovery
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF00E5FF),
                    secondary = Color(0xFF00E676),
                    background = Color(0xFF0A0E14),
                    surface = Color(0xFF131922)
                )
            ) {
                CompanionScreen()
            }
        }
    }
}

@Composable
private fun CompanionScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var macOrIpInput by remember { mutableStateOf("") }
    var selectedHost by remember { mutableStateOf<DiscoveredScooter?>(null) }
    var isScanning by remember { mutableStateOf(false) }
    val discoveredList = remember { mutableStateListOf<DiscoveredScooter>() }
    val logs = remember {
        mutableStateListOf(
            "Ready. Turn on Personal Hotspot and connect your Ola S1 Pro to it.",
            "Ensure side stand is UP and scooter display is awake."
        )
    }

    fun appendLog(msg: String) {
        logs.add(0, msg)
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        appendLog(
            if (granted) "Location permission granted."
            else "Location permission denied — use MAC/IP manual entry."
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "S1 Pro HMI Installer",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "MoveOS 4.0.5+ / 5.x • Userland HMI Only • Zero Flash Writes",
            fontSize = 12.sp,
            color = Color(0xFF94A3B8)
        )

        // Manual MAC / IP input + Probe
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = macOrIpInput,
                    onValueChange = { macOrIpInput = it },
                    label = { Text("Scooter MAC (e.g. AA:BB:CC:DD:EE:FF) or IP") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val hasLoc = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!hasLoc) {
                                permLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                            }
                            isScanning = true
                            discoveredList.clear()
                            appendLog("Scanning hotspot subnet for MoveOS (:50005 / :5555)...")
                            scope.launch {
                                val found = ScooterDiscovery.scanHotspot()
                                discoveredList.addAll(found)
                                if (found.isNotEmpty()) {
                                    selectedHost = found.first()
                                    appendLog("Found ${found.size} device(s): ${found.first().host}")
                                } else {
                                    appendLog("No scooter found via subnet scan. Paste MAC or IP above.")
                                }
                                isScanning = false
                            }
                        },
                        enabled = !isScanning,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isScanning) "Scanning..." else "Scan Hotspot")
                    }

                    FilledTonalButton(
                        onClick = {
                            val raw = macOrIpInput.trim()
                            val target = ScooterDiscovery.macToIpv6LinkLocal(raw) ?: raw
                            if (target.isBlank()) {
                                appendLog("Enter a valid MAC address or IP first.")
                                return@FilledTonalButton
                            }
                            appendLog("Probing $target ...")
                            scope.launch {
                                val result = ScooterDiscovery.probeHost(target, "Manual")
                                selectedHost = result
                                appendLog(
                                    "Probe $target -> Diag(:50005)=${result.diagnosticsPortOpen}, ADB(:5555)=${result.adbPortOpen}"
                                )
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Probe MAC / IP")
                    }
                }
            }
        }

        // Selected Scooter Status & ADB Commands Reference
        selectedHost?.let { scooter ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Target: ${scooter.host} (${scooter.source})",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Diagnostics :50005 = ${if (scooter.diagnosticsPortOpen) "OPEN" else "CLOSED"} | ADB :5555 = ${if (scooter.adbPortOpen) "OPEN" else "CLOSED"}",
                        fontSize = 13.sp,
                        color = Color(0xFFE2E8F0)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Once ADB :5555 is authorized (via S1Mods / ola-s1-rea), install HMI:\n" +
                            "adb connect ${scooter.host}:5555\n" +
                            "adb install -r hmi-app-release.apk\n" +
                            "adb shell appops set com.olas1.hmi SYSTEM_ALERT_WINDOW allow\n" +
                            "adb shell appops set com.olas1.hmi WRITE_SETTINGS allow",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8)
                    )
                }
            }
        }

        // Console Log
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(logs) { line ->
                    Text(
                        text = "• $line",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = Color(0xFFCBD5E1)
                    )
                }
            }
        }
    }
}
