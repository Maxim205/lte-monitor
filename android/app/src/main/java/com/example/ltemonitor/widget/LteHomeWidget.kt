package com.example.ltemonitor.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.currentState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.action.clickable
import androidx.glance.background
import androidx.glance.unit.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.width
import androidx.glance.layout.padding
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.appwidget.cornerRadius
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
            Column(
                modifier = GlanceModifier.fillMaxSize().background(Color(0xFF14212B))
                    .cornerRadius(20.dp).padding(14.dp)
                    .clickable(actionStartActivity<MainActivity>()),
                verticalAlignment = Alignment.Top,
                horizontalAlignment = Alignment.Start
            ) {
                Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("LTE MONITOR", style = TextStyle(color = ColorProvider(day = Color(0xFF39D98A), night = Color(0xFF39D98A)), fontSize = 12.sp))
                    Spacer(GlanceModifier.width(8.dp))
                    Text("LIVE", style = TextStyle(color = ColorProvider(day = Color(0xFF39D98A), night = Color(0xFF39D98A)), fontSize = 10.sp))
                }
                Spacer(GlanceModifier.height(7.dp))
                Text(prefs[CellKey] ?: "Нет данных", style = TextStyle(color = ColorProvider(day = Color.White, night = Color.White), fontSize = 25.sp))
                Text(prefs[BandKey] ?: "Диапазон неизвестен", style = TextStyle(color = ColorProvider(day = Color(0xFF39D98A), night = Color(0xFF39D98A)), fontSize = 11.sp))
                Spacer(GlanceModifier.height(9.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text("RSRP", style = TextStyle(color = ColorProvider(day = Color(0xFF9BAAB5), night = Color(0xFF9BAAB5)), fontSize = 10.sp))
                        Text("${prefs[RsrpKey] ?: "—"} dBm", style = TextStyle(color = ColorProvider(day = Color.White, night = Color.White), fontSize = 17.sp))
                    }
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text("SINR", style = TextStyle(color = ColorProvider(day = Color(0xFF9BAAB5), night = Color(0xFF9BAAB5)), fontSize = 10.sp))
                        Text("${prefs[SinrKey] ?: "—"} dB", style = TextStyle(color = ColorProvider(day = Color.White, night = Color.White), fontSize = 17.sp))
                    }
                }
                Spacer(GlanceModifier.height(5.dp))
                Text("От дома: ${prefs[DistanceKey] ?: "—"} км", style = TextStyle(color = ColorProvider(day = Color(0xFF9BAAB5), night = Color(0xFF9BAAB5)), fontSize = 11.sp))
                Text(prefs[UpdatedKey] ?: "Ожидание данных", style = TextStyle(color = ColorProvider(day = Color(0xFF738692), night = Color(0xFF738692)), fontSize = 9.sp))
            }
        }
    }
}

class LteWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LteHomeWidget()
}
