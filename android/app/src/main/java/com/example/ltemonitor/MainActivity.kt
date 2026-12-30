package com.example.ltemonitor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ltemonitor.data.ApiResponse
import com.example.ltemonitor.data.LteRepository
import kotlinx.coroutines.launch

private val Bg = Color(0xFF101820)
private val Panel = Color(0xFF1B2935)
private val Accent = Color(0xFF39D98A)
private val Muted = Color(0xFF9BAAB5)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { LteScreen() } }
    }
}

@Composable
private fun LteScreen() {
    val repository = remember { LteRepository() }
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf<ApiResponse?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }

    fun refresh() {
        scope.launch {
            loading = true
            error = null
            try { status = repository.loadStatus() }
            catch (t: Throwable) { error = t.message ?: "Connection error" }
            finally { loading = false }
        }
    }
    LaunchedEffect(Unit) { refresh() }

    Surface(modifier = Modifier.fillMaxSize(), color = Bg) {
        Column(modifier = Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("LTE MONITOR", color = Accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text("Домашняя сеть", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                }
                Button(onClick = { refresh() }, enabled = !loading) { Text("Обновить") }
            }
            if (loading && status == null) CircularProgressIndicator(color = Accent)
            error?.let { Text("Нет связи: $it", color = Color(0xFFFF7B7B)) }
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
            Spacer(Modifier.weight(1f))
            Text("Источник: Huawei B535 → Raspberry Pi → Prometheus", color = Muted, fontSize = 11.sp)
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
