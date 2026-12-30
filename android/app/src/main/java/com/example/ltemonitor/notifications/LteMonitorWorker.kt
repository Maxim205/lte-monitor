package com.example.ltemonitor.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.appwidget.state.PreferencesGlanceStateDefinition
import com.example.ltemonitor.MainActivity
import com.example.ltemonitor.data.LteRepository
import com.example.ltemonitor.widget.LteHomeWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val CHANNEL_ID = "lte_monitor_events"
private val CellPref = stringPreferencesKey("last_cell")
private val ConnectedPref = stringPreferencesKey("connected")
private val WeakPref = stringPreferencesKey("weak_signal")

class LteMonitorWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val status = LteRepository().loadStatus()
            val prefs = applicationContext.getSharedPreferences("lte_monitor_worker", Context.MODE_PRIVATE)
            val currentCell = status.cell.cell_id
            val previousCell = prefs.getString("last_cell", null)
            val wasConnected = prefs.getBoolean("connected", false)
            val hadPreviousState = prefs.contains("last_cell") || prefs.contains("connected")
            val rsrp = status.signal.rsrp_dbm
            val sinr = status.signal.sinr_db
            if (currentCell.isNullOrBlank()) {
                if (wasConnected) notifyUser("Связь потеряна", "Роутер не сообщает текущую LTE-соту.")
                prefs.edit().putBoolean("connected", false).apply()
            } else {
                if (previousCell != null && previousCell != currentCell) {
                    notifyUser("Смена LTE-соты", "Теперь подключение к соте $currentCell.")
                } else if (hadPreviousState && !wasConnected) {
                    notifyUser("Связь восстановлена", "Текущая сота: $currentCell.")
                }
                prefs.edit().putString("last_cell", currentCell).putBoolean("connected", true).apply()
            }
            val weakNow = (rsrp != null && rsrp <= -110.0) || (sinr != null && sinr <= 0.0)
            val weakBefore = prefs.getBoolean("weak_signal", false)
            if (weakNow && !weakBefore) {
                notifyUser("Слабый LTE-сигнал", "RSRP: ${rsrp?.toInt() ?: "—"} dBm, SINR: ${sinr?.toInt() ?: "—"} dB.")
            }
            prefs.edit().putBoolean("weak_signal", weakNow).apply()
            updateWidget(status.cell.cell_id ?: "Нет связи", rsrp?.let { it.toInt().toString() } ?: "—",
                sinr?.let { it.toInt().toString() } ?: "—", status.cell.band ?: "Диапазон неизвестен",
                status.cell.distance_km?.let { "%.2f".format(it) } ?: "—")
            Result.success()
        } catch (_: Exception) {
            val prefs = applicationContext.getSharedPreferences("lte_monitor_worker", Context.MODE_PRIVATE)
            val wasConnected = prefs.getBoolean("connected", false)
            if (wasConnected) notifyUser("Связь с мониторингом потеряна", "Raspberry Pi или API недоступен.")
            prefs.edit().putBoolean("connected", false).apply()
            updateWidget("Нет связи", "—", "—", "API недоступен", "—")
            Result.retry()
        }
    }

    private fun notifyUser(title: String, message: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, "LTE Monitor", NotificationManager.IMPORTANCE_DEFAULT))
        }
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(applicationContext).notify((title + message).hashCode(), notification)
    }

    private suspend fun updateWidget(cell: String, rsrp: String, sinr: String, band: String, distance: String) {
        val manager = GlanceAppWidgetManager(applicationContext)
        val ids = manager.getGlanceIds(LteHomeWidget::class.java)
        ids.forEach { id ->
            updateAppWidgetState(applicationContext, id) { prefs ->
                prefs[stringPreferencesKey("cell_id")] = cell
                prefs[stringPreferencesKey("rsrp")] = rsrp
                prefs[stringPreferencesKey("sinr")] = sinr
                prefs[stringPreferencesKey("band")] = band
                prefs[stringPreferencesKey("distance")] = distance
                prefs[stringPreferencesKey("updated")] = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            }
            LteHomeWidget().update(applicationContext, id)
        }
    }
}
