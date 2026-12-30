package com.example.ltemonitor

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ltemonitor.data.MapPoint
import com.example.ltemonitor.data.MapResponse
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.layers.PropertyFactory.*
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.expressions.Expression
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

private val MapPanel = Color(0xFF1B2935)
private val MapAccent = Color(0xFF39D98A)
private val MapMuted = Color(0xFF9BAAB5)

@Composable
fun MapScreen(data: MapResponse?) {
    val points = data?.points.orEmpty()
    val home = points.firstOrNull { it.is_home }
    val active = points.firstOrNull { it.is_active }
    var selected by remember { mutableStateOf<MapPoint?>(null) }

    Card(colors = CardDefaults.cardColors(containerColor = MapPanel), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("СОТОВАЯ КАРТА", color = MapAccent, style = MaterialTheme.typography.labelLarge)
            Text("Обнаружено вышек: ${points.count { !it.is_home }}", color = Color.White)
            AndroidView(
                modifier = Modifier.fillMaxWidth().height(430.dp),
                factory = { context ->
                    MapView(context).apply {
                        onCreate(null)
                        onResume()
                        getMapAsync { map ->
                            map.setStyle(Style.Builder().fromUri("https://tiles.openfreemap.org/styles/dark")) { style ->
                                val features = points.map { point ->
                                    Feature.fromGeometry(Point.fromLngLat(point.longitude, point.latitude)).apply {
                                        addStringProperty("cell_id", if (point.is_home) "HOME" else point.cell_id)
                                        addStringProperty("kind", when {
                                            point.is_home -> "home"
                                            point.is_active -> "active"
                                            else -> "cell"
                                        })
                                    }
                                }
                                style.addSource(GeoJsonSource("lte-points", FeatureCollection.fromFeatures(features)))
                                val routeFeatures = if (home != null && active != null) {
                                    listOf(Feature.fromGeometry(LineString.fromLngLats(listOf(
                                        Point.fromLngLat(home.longitude, home.latitude),
                                        Point.fromLngLat(active.longitude, active.latitude)
                                    ))))
                                } else emptyList()
                                style.addSource(GeoJsonSource("lte-route", FeatureCollection.fromFeatures(routeFeatures)))
                                style.addLayer(LineLayer("lte-route-line", "lte-route").withProperties(
                                    lineColor("#39D98A"), lineWidth(3f), lineOpacity(0.85f)
                                ))
                                style.addLayer(CircleLayer("lte-cell-halo", "lte-points").withProperties(
                                    circleRadius(17f), circleColor("#39D98A"), circleOpacity(0.22f),
                                    circleBlur(0.25f)
                                ).withFilter(Expression.eq(Expression.get("kind"), Expression.literal("active"))))
                                style.addLayer(CircleLayer("lte-cell-dots", "lte-points").withProperties(
                                    circleRadius(Expression.match(
                                        Expression.get("kind"),
                                        Expression.literal("home"), Expression.literal(10f),
                                        Expression.literal("active"), Expression.literal(10f),
                                        Expression.literal(8f)
                                    )),
                                    circleColor(Expression.match(
                                        Expression.get("kind"),
                                        Expression.literal("home"), Expression.literal("#FF5964"),
                                        Expression.literal("active"), Expression.literal("#39D98A"),
                                        Expression.literal("#45A7FF")
                                    )),
                                    circleStrokeColor("#FFFFFF"), circleStrokeWidth(2.5f)
                                ))
                                // Text symbols make the locations identifiable even when zoomed out.
                                style.addLayer(SymbolLayer("lte-point-symbols", "lte-points").withProperties(
                                    textField(Expression.match(
                                        Expression.get("kind"),
                                        Expression.literal("home"), Expression.literal("⌂"),
                                        Expression.literal("active"), Expression.literal("▲"),
                                        Expression.literal("●")
                                    )),
                                    textSize(17f),
                                    textColor("#FFFFFF"),
                                    textHaloColor("#14212B"),
                                    textHaloWidth(1.5f),
                                    textAllowOverlap(true),
                                    textIgnorePlacement(true),
                                    textOffset(arrayOf(0f, 0f))
                                ))
                                val center = home ?: active
                                if (center != null) {
                                    map.cameraPosition = CameraPosition.Builder()
                                        .target(LatLng(center.latitude, center.longitude))
                                        .zoom(10.5).build()
                                }
                                map.addOnMapClickListener { coordinate ->
                                    val nearest = points.minByOrNull {
                                        val dy = it.latitude - coordinate.latitude
                                        val dx = (it.longitude - coordinate.longitude) * kotlin.math.cos(Math.toRadians(coordinate.latitude))
                                        dx * dx + dy * dy
                                    }
                                    selected = nearest
                                    true
                                }
                            }
                        }
                    }
                },
                update = {}
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LegendDot("#FF5964", "Дом")
                LegendDot("#39D98A", "Текущая вышка")
                LegendDot("#45A7FF", "Другие вышки")
            }
            selected?.let { point ->
                Text(
                    if (point.is_home) "Домашняя точка" else "Сота ${point.cell_id}",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium
                )
                Text("Расстояние: ${"%.2f".format(point.distance_km)} км  •  PCI: ${point.pci ?: "—"}",
                    color = MapMuted, style = MaterialTheme.typography.bodySmall)
                Text(point.band ?: if (point.is_home) "Расположение дома" else "Диапазон не указан",
                    color = MapAccent, style = MaterialTheme.typography.bodySmall)
            } ?: Text("Нажми на карту, чтобы выбрать ближайшую вышку.", color = MapMuted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun LegendDot(hex: String, label: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Surface(color = Color(android.graphics.Color.parseColor(hex)), shape = RoundedCornerShape(50), modifier = Modifier.size(10.dp)) {}
        Text(label, color = MapMuted, style = MaterialTheme.typography.labelSmall)
    }
}
