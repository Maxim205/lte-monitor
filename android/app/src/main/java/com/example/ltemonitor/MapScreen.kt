package com.example.ltemonitor

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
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

private fun markerBitmap(kind: String): Bitmap {
    val bitmap = Bitmap.createBitmap(96, 112, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val color = when (kind) {
        "home" -> android.graphics.Color.rgb(255, 89, 100)
        "active" -> android.graphics.Color.rgb(57, 217, 138)
        else -> android.graphics.Color.rgb(69, 167, 255)
    }
    val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = android.graphics.Color.argb(90, 0, 0, 0)
        style = Paint.Style.FILL
    }
    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.FILL
    }
    val white = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = android.graphics.Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 5f
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    canvas.drawCircle(48f, 48f, 36f, shadow)
    canvas.drawCircle(48f, 45f, 35f, fill)
    val glyph = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = android.graphics.Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 6f
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    if (kind == "home") {
        val roof = Path().apply {
            moveTo(25f, 46f); lineTo(48f, 26f); lineTo(71f, 46f)
            moveTo(32f, 43f); lineTo(32f, 66f); lineTo(64f, 66f); lineTo(64f, 43f)
            moveTo(44f, 66f); lineTo(44f, 51f); lineTo(53f, 51f); lineTo(53f, 66f)
        }
        canvas.drawPath(roof, glyph)
    } else {
        val tower = Path().apply {
            moveTo(48f, 22f); lineTo(30f, 68f); moveTo(48f, 22f); lineTo(66f, 68f)
            moveTo(36f, 52f); lineTo(60f, 52f); moveTo(33f, 61f); lineTo(63f, 61f)
            moveTo(40f, 42f); lineTo(56f, 42f); moveTo(48f, 22f); lineTo(48f, 68f)
            moveTo(25f, 32f); quadTo(48f, 10f, 71f, 32f)
            moveTo(32f, 39f); quadTo(48f, 25f, 64f, 39f)
        }
        canvas.drawPath(tower, glyph)
    }
    canvas.drawOval(RectF(43f, 82f, 53f, 92f), fill)
    return bitmap
}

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
                                style.addImage("lte-home-marker", markerBitmap("home"))
                                style.addImage("lte-active-marker", markerBitmap("active"))
                                style.addImage("lte-cell-marker", markerBitmap("cell"))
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
                                style.addLayer(SymbolLayer("lte-point-symbols", "lte-points").withProperties(
                                    iconImage(Expression.match(
                                        Expression.get("kind"),
                                        Expression.literal("home"), Expression.literal("lte-home-marker"),
                                        Expression.literal("active"), Expression.literal("lte-active-marker"),
                                        Expression.literal("lte-cell-marker")
                                    )),
                                    iconSize(0.72f),
                                    iconAnchor("bottom"),
                                    iconAllowOverlap(true),
                                    iconIgnorePlacement(true)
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
