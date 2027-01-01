package com.xvoid.wifianalyzer

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

private val Bg = Color(0xFF08090D)
private val Panel = Color(0xFF141720)
private val Red = Color(0xFFFF334F)
private val Muted = Color(0xFF9AA3B2)
private val White = Color(0xFFF4F5F7)

data class NetworkRow(
    val ssid: String,
    val bssid: String,
    val level: Int,
    val frequency: Int,
    val security: String
)

class MainActivity : ComponentActivity() {
    private lateinit var wifi: WifiManager
    private var onScan: (() -> Unit)? = null

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) startScan()
        else onScan?.invoke()
    }

    private val scanReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            onScan?.invoke()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        wifi = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        registerReceiver(scanReceiver, IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION))
        setContent {
            var networks by remember { mutableStateOf(emptyList<NetworkRow>()) }
            var status by remember { mutableStateOf("READY — menunggu pemindaian") }
            var scanning by remember { mutableStateOf(false) }

            onScan = {
                val results = try { wifi.scanResults } catch (_: SecurityException) { emptyList() }
                networks = results
                    .filter { it.SSID.isNotBlank() }
                    .map {
                        NetworkRow(
                            it.SSID, it.BSSID ?: "—", it.level, it.frequency,
                            securityLabel(it.capabilities ?: "")
                        )
                    }
                    .sortedByDescending { it.level }
                scanning = false
                status = if (networks.isEmpty())
                    "Tidak ada hasil. Periksa izin, Wi-Fi, dan layanan lokasi."
                else "PEMINDAIAN SELESAI — ${networks.size} jaringan ditemukan"
            }

            XVoidScreen(
                networks = networks,
                status = status,
                scanning = scanning,
                onScan = {
                    if (!hasScanPermission()) {
                        val permissions = mutableListOf(Manifest.permission.ACCESS_FINE_LOCATION)
                        if (Build.VERSION.SDK_INT >= 33) {
                            permissions.add(Manifest.permission.NEARBY_WIFI_DEVICES)
                        }
                        permissionLauncher.launch(permissions.toTypedArray())
                    } else {
                        scanning = true
                        status = if (wifi.isWifiEnabled) "Meminta hasil scan dari Android…" else "Wi-Fi sedang mati"
                        if (wifi.isWifiEnabled) startScan() else scanning = false
                    }
                }
            )
        }
    }

    private fun hasScanPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    @Suppress("DEPRECATION")
    private fun startScan() {
        try { wifi.startScan() } catch (_: SecurityException) { onScan?.invoke() }
    }

    override fun onDestroy() {
        try { unregisterReceiver(scanReceiver) } catch (_: Exception) {}
        super.onDestroy()
    }

    private fun securityLabel(capabilities: String): String = when {
        capabilities.contains("WPA3", true) -> "WPA3"
        capabilities.contains("WPA2", true) -> "WPA2"
        capabilities.contains("WPA", true) -> "WPA"
        capabilities.contains("WEP", true) -> "WEP"
        capabilities.contains("ESS", true) -> "OPEN"
        else -> "UNKNOWN"
    }
}

@Composable
private fun XVoidScreen(
    networks: List<NetworkRow>,
    status: String,
    scanning: Boolean,
    onScan: () -> Unit
) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Bg, surface = Panel, primary = Red,
            onBackground = White, onSurface = White
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize().background(Bg).padding(18.dp)
        ) {
            Text("X-VOID", color = Red, fontSize = 30.sp, fontWeight = FontWeight.Black)
            Text("WIFI // SECURITY ANALYZER", color = Muted, fontSize = 11.sp, letterSpacing = 2.sp)
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("NETWORK RADAR", color = White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("Pemindaian jaringan Wi-Fi sekitar", color = Muted, fontSize = 12.sp)
                }
                Button(onClick = onScan, enabled = !scanning,
                    colors = ButtonDefaults.buttonColors(containerColor = Red),
                    shape = RoundedCornerShape(10.dp)) {
                    Text(if (scanning) "SCANNING…" else "SCAN")
                }
            }
            Spacer(Modifier.height(12.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Panel),
                shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("SYSTEM STATUS", color = Red, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(5.dp))
                    Text(status, color = White, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("DETECTED NETWORKS", color = White, fontWeight = FontWeight.Bold)
                Text("${networks.size} FOUND", color = Red, fontSize = 11.sp)
            }
            Spacer(Modifier.height(8.dp))
            if (networks.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Belum ada data. Tekan SCAN untuk memulai.", color = Muted, fontSize = 13.sp)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    items(networks) { network ->
                        NetworkCard(network)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("X-VOID // LOCAL NETWORK AUDIT", color = Muted, fontSize = 9.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

@Composable
private fun NetworkCard(network: NetworkRow) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(13.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(network.ssid, color = White, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f), maxLines = 1)
                Text(network.security, color = Red, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
            Spacer(Modifier.height(5.dp))
            Text(network.bssid, color = Muted, fontSize = 10.sp)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("${network.level} dBm", color = White, fontSize = 11.sp)
                Text("${network.frequency} MHz", color = Muted, fontSize = 11.sp)
                Text(signalLabel(network.level), color = Red, fontSize = 11.sp)
            }
        }
    }
}

private fun signalLabel(dbm: Int): String = when {
    dbm >= -55 -> "EXCELLENT"
    dbm >= -67 -> "GOOD"
    dbm >= -75 -> "FAIR"
    else -> "WEAK"
}
