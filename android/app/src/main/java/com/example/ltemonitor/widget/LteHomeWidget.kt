package com.example.ltemonitor.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.currentState
import androidx.glance.appwidget.state.PreferencesGlanceStateDefinition
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.Color
import androidx.glance.unit.dp
import androidx.glance.unit.sp
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.action.actionStartActivity
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.ltemonitor.MainActivity

private val CellKey = stringPreferencesKey("cell_id")
private val RsrpKey = stringPreferencesKey("rsrp")
private val SinrKey = stringPreferencesKey("sinr")
private val BandKey = stringPreferencesKey("band")
private val DistanceKey = stringPreferencesKey("distance")
private val UpdatedKey = stringPreferencesKey("updated")

class LteHomeWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            WidgetContent(
                cell = prefs[CellKey] ?: "Нет данных",
                rsrp = prefs[RsrpKey] ?: "—",
                sinr = prefs[SinrKey] ?: "—",
                band = prefs[BandKey] ?: "Диапазон неизвестен",
                distance = prefs[DistanceKey] ?: "—",
                updated = prefs[UpdatedKey] ?: "Ожидание данных"
            )
        }
    }
}

@Composable
private fun WidgetContent(cell: String, rsrp: String, sinr: String, band: String, distance: String, updated: String) {
    Column(
        modifier = GlanceModifier.fillMaxSize().background(Color(0xFF14212B)).cornerRadius(20.dp).padding(14.dp),
        verticalAlignment = Alignment.Vertical.Top
    ) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Vertical.CenterVertically) {
            Text("LTE MONITOR", style = TextStyle(color = Color(0xFF39D98A), fontSize = 12.sp))
            Spacer(GlanceModifier.defaultWeight())
            Text("LIVE", style = TextStyle(color = Color(0xFF39D98A), fontSize = 10.sp))
        }
        Spacer(GlanceModifier.height(7.dp))
        Text(cell, style = TextStyle(color = Color.White, fontSize = 25.sp))
        Text(band, style = TextStyle(color = Color(0xFF39D98A), fontSize = 11.sp), maxLines = 2)
        Spacer(GlanceModifier.height(9.dp))
        Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text("RSRP", style = TextStyle(color = Color(0xFF9BAAB5), fontSize = 10.sp))
                Text("$rsrp dBm", style = TextStyle(color = Color.White, fontSize = 17.sp))
            }
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text("SINR", style = TextStyle(color = Color(0xFF9BAAB5), fontSize = 10.sp))
                Text("$sinr dB", style = TextStyle(color = Color.White, fontSize = 17.sp))
            }
        }
        Spacer(GlanceModifier.height(5.dp))
        Text("От дома: $distance км", style = TextStyle(color = Color(0xFF9BAAB5), fontSize = 11.sp))
        Spacer(GlanceModifier.height(4.dp))
        Text(updated, style = TextStyle(color = Color(0xFF738692), fontSize = 9.sp))
    }
}

class LteWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LteHomeWidget()
}
