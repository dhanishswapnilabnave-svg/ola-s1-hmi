package com.olas1.mods.companion.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.File
import java.net.Inet6Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket

data class DiscoveredScooter(
    val host: String,
    val diagnosticsPortOpen: Boolean,
    val adbPortOpen: Boolean,
    val source: String
)

object ScooterDiscovery {

    const val DIAGNOSTICS_PORT = 50005
    const val ADB_PORT = 5555

    /**
     * Converts a 48-bit Wi-Fi MAC address (e.g. "AA:BB:CC:DD:EE:FF") into an
     * IPv6 Link-Local SLAAC EUI-64 address ("fe80::a8bb:ccff:fedd:eeff").
     */
    fun macToIpv6LinkLocal(mac: String): String? {
        val clean = mac.trim().replace("-", ":").lowercase()
        val parts = clean.split(":")
        if (parts.size != 6) return null
        val bytes = parts.mapNotNull { it.toIntOrNull(16) }
        if (bytes.size != 6 || bytes.any { it !in 0..255 }) return null

        // Flip the Universal/Local (7th) bit of the first byte
        val b0 = bytes[0] xor 0x02
        val b1 = bytes[1]
        val b2 = bytes[2]
        val b3 = bytes[3]
        val b4 = bytes[4]
        val b5 = bytes[5]

        return String.format(
            "fe80::%02x%02x:%02xff:fe%02x:%02x%02x",
            b0, b1, b2, b3, b4, b5
        )
    }

    /**
     * Finds the active hotspot/Wi-Fi interface name (e.g. wlan0, ap0, swlan0) for IPv6 %iface scoping.
     */
    fun findHotspotInterfaceName(): String? {
        return try {
            NetworkInterface.getNetworkInterfaces().toList()
                .firstOrNull { iface ->
                    iface.isUp && !iface.isLoopback &&
                        (iface.name.startsWith("ap") ||
                            iface.name.startsWith("swlan") ||
                            iface.name.startsWith("wlan"))
                }?.name
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Probes a specific host (IPv4 or IPv6%iface) on ports 50005 and 5555.
     */
    suspend fun probeHost(host: String, source: String): DiscoveredScooter = withContext(Dispatchers.IO) {
        val scopedHost = if (host.startsWith("fe80:") && !host.contains("%")) {
            val iface = findHotspotInterfaceName()
            if (iface != null) "$host%$iface" else host
        } else {
            host
        }
        val diagOpen = isPortOpen(scopedHost, DIAGNOSTICS_PORT, 350)
        val adbOpen = isPortOpen(scopedHost, ADB_PORT, 350)
        DiscoveredScooter(
            host = scopedHost,
            diagnosticsPortOpen = diagOpen,
            adbPortOpen = adbOpen,
            source = source
        )
    }

    /**
     * Scans local ARP/neighbor entries and common Android hotspot subnets for ports 50005 / 5555.
     */
    suspend fun scanHotspot(): List<DiscoveredScooter> = withContext(Dispatchers.IO) {
        val candidates = linkedSetOf<Pair<String, String>>()

        // 1. Check /proc/net/arp if readable
        runCatching {
            val arpFile = File("/proc/net/arp")
            if (arpFile.canRead()) {
                arpFile.readLines().drop(1).forEach { line ->
                    val cols = line.trim().split(Regex("\\s+"))
                    if (cols.isNotEmpty() && cols[0].contains(".")) {
                        candidates.add(cols[0] to "Hotspot ARP")
                    }
                }
            }
        }

        // 2. Probe local IPv4 subnet hosts around active interfaces
        runCatching {
            NetworkInterface.getNetworkInterfaces().toList()
                .filter { it.isUp && !it.isLoopback }
                .flatMap { it.inetAddresses.toList() }
                .filter { it !is Inet6Address }
                .mapNotNull { it.hostAddress }
                .filter { it.startsWith("192.168.") || it.startsWith("172.") || it.startsWith("10.") }
                .forEach { localIp ->
                    val prefix = localIp.substringBeforeLast(".")
                    for (hostId in 2..254) {
                        val ip = "$prefix.$hostId"
                        if (ip != localIp) {
                            candidates.add(ip to "Subnet Scan")
                        }
                    }
                }
        }

        coroutineScope {
            candidates.chunked(32).flatMap { batch ->
                batch.map { (ip, src) ->
                    async { probeHost(ip, src) }
                }.awaitAll()
            }.filter { it.diagnosticsPortOpen || it.adbPortOpen }
        }
    }

    private fun isPortOpen(host: String, port: Int, timeoutMs: Int): Boolean {
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), timeoutMs)
                true
            }
        } catch (_: Exception) {
            false
        }
    }
}
