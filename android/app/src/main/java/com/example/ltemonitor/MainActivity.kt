package com.example.ltemonitor

import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ltemonitor.data.ApiResponse
import com.example.ltemonitor.data.CellEvent
import com.example.ltemonitor.data.HistoryResponse
import com.example.ltemonitor.data.LteRepository
import com.example.ltemonitor.data.MapResponse
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Bg = Color(0xFF101820)
private val Panel = Color(0xFF1B2935)
private val Accent = Color(0xFF39D98A)
private val Muted = Color(0xFF9BAAB5)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        org.maplibre.android.MapLibre.getInstance(this)
        com.example.ltemonitor.notifications.LteMonitorScheduler.start(this)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1001)
        }
        setContent { MaterialTheme { LteScreen() } }
    }
}

@Composable
private fun LteScreen() {
    val repository = remember { LteRepository() }
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf<ApiResponse?>(null) }
    var history by remember { mutableStateOf<HistoryResponse?>(null) }
    var mapData by remember { mutableStateOf<MapResponse?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var historyLoading by remember { mutableStateOf(false) }
    var mapLoading by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf("now") }
    var selectedHours by remember { mutableIntStateOf(24) }

    fun refreshStatus() { scope.launch {
        loading = true; error = null
        try { status = repository.loadStatus() } catch (t: Throwable) { error = t.message ?: "Connection error" }
        finally { loading = false }
    } }
    fun refreshHistory(hours: Int = selectedHours) { scope.launch {
        historyLoading = true; error = null
        try { history = repository.loadHistory(hours) } catch (t: Throwable) { error = t.message ?: "History error" }
        finally { historyLoading = false }
    } }
    fun refreshMap() { scope.launch {
        mapLoading = true; error = null
        try { mapData = repository.loadMap() } catch (t: Throwable) { error = t.message ?: "Map error" }
        finally { mapLoading = false }
    } }

    LaunchedEffect(Unit) { refreshStatus() }

    Surface(modifier = Modifier.fillMaxSize(), color = Bg) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("LTE MONITOR", color = Accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text(when (selectedTab) { "history" -> "История сот"; "map" -> "Карта вышек"; else -> "Домашняя сеть" }, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                }
                Button(onClick = { when (selectedTab) { "history" -> refreshHistory(); "map" -> refreshMap(); else -> refreshStatus() } },
                    enabled = !loading && !historyLoading && !mapLoading) { Text("Обновить") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = selectedTab == "now", onClick = { selectedTab = "now" }, label = { Text("Сейчас") })
                FilterChip(selected = selectedTab == "history", onClick = {
                    selectedTab = "history"; if (history == null) refreshHistory()
                }, label = { Text("История") })
                FilterChip(selected = selectedTab == "map", onClick = {
                    selectedTab = "map"; if (mapData == null) refreshMap()
                }, label = { Text("Карта") })
            }

            when (selectedTab) {
                "now" -> {
                    if (loading && status == null) CircularProgressIndicator(color = Accent)
                    error?.let { Text("Ошибка: $it", color = Color(0xFFFF7B7B)) }
                    status?.let { data ->
                        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                            Column(Modifier.padding(18.dp)) {
                                Text("ТЕКУЩАЯ СОТА", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(8.dp))
                                Text(data.cell.cell_id ?: "—", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                                Text("PCI ${data.cell.pci ?: "—"}   •   eNodeB ${data.cell.enodeb ?: "—"}", color = Muted)
                                Text(data.cell.band ?: "Диапазон неизвестен", color = Accent, modifier = Modifier.padding(top = 8.dp))
                                Text(data.cell.distance_km?.let { "${"%.2f".format(it)} км от дома" } ?: "Расстояние неизвестно", color = Muted)
                            }
                        }
                        Text("ПОКАЗАТЕЛИ СИГНАЛА", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricCard("RSRP", data.signal.rsrp_dbm, "dBm", Modifier.weight(1f))
                            MetricCard("RSRQ", data.signal.rsrq_db, "dB", Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricCard("SINR", data.signal.sinr_db, "dB", Modifier.weight(1f))
                            MetricCard("RSSI", data.signal.rssi_dbm, "dBm", Modifier.weight(1f))
                        }
                    }
                }
                "history" -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(24, 72, 168).forEach { hours ->
                            FilterChip(selected = selectedHours == hours, onClick = { selectedHours = hours; refreshHistory(hours) },
                                label = { Text(when (hours) { 24 -> "24 часа"; 72 -> "3 дня"; else -> "7 дней" }) })
                        }
                    }
                    if (historyLoading) CircularProgressIndicator(color = Accent)
                    error?.let { Text("Ошибка: $it", color = Color(0xFFFF7B7B)) }
                    val events = history?.events.orEmpty().asReversed()
                    Text("Переключений за период: ${history?.count ?: 0}", color = Muted, fontSize = 13.sp)
                    if (!historyLoading && events.isEmpty()) Text("За выбранный период переключений не найдено.", color = Color.White)
                    events.forEachIndexed { index, event -> CellHistoryCard(event, index == 0) }
                }
                "map" -> {
                    if (mapLoading) CircularProgressIndicator(color = Accent)
                    error?.let { Text("Ошибка: $it", color = Color(0xFFFF7B7B)) }
                    MapScreen(mapData)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Источник: Huawei B535 → Raspberry Pi → Prometheus", color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun CellHistoryCard(event: CellEvent, latest: Boolean) {
    val date = remember(event.timestamp) { SimpleDateFormat("dd.MM.yyyy • HH:mm:ss", Locale.getDefault()).format(Date((event.timestamp * 1000).toLong())) }
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Сота ${event.cell_id ?: "—"}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                if (latest) Text("ПОСЛЕДНЯЯ", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Text(date, color = Muted, fontSize = 12.sp)
            Text("PCI ${event.pci ?: "—"}  •  eNodeB ${event.enodeb ?: "—"}", color = Color.White, fontSize = 13.sp)
            Text(event.band ?: "Диапазон неизвестен", color = Accent, fontSize = 12.sp)
        }
    }
}

@Composable
private fun MetricCard(title: String, value: Double?, unit: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(title, color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(value?.let { "%.0f".format(it) } ?: "—", color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.Bold)
            Text(unit, color = Accent, fontSize = 12.sp)
        }
    }
}
