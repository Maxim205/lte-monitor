package com.example.ltemonitor.data

data class ApiResponse(
    val ok: Boolean = false,
    val timestamp: Double? = null,
    val signal: Signal = Signal(),
    val cell: Cell = Cell(),
    val error: String? = null
)
data class Signal(
    val rsrp_dbm: Double? = null,
    val rsrq_db: Double? = null,
    val sinr_db: Double? = null,
    val rssi_dbm: Double? = null
)
data class Cell(
    val cell_id: String? = null,
    val pci: String? = null,
    val band: String? = null,
    val enodeb: String? = null,
    val distance_km: Double? = null
)
data class HistoryResponse(
    val ok: Boolean = false,
    val hours: Int = 24,
    val count: Int = 0,
    val events: List<CellEvent> = emptyList(),
    val error: String? = null
)
data class CellEvent(
    val timestamp: Double = 0.0,
    val cell_id: String? = null,
    val pci: String? = null,
    val enodeb: String? = null,
    val band: String? = null
)
data class MapResponse(
    val ok: Boolean = false,
    val count: Int = 0,
    val points: List<MapPoint> = emptyList(),
    val error: String? = null
)
data class MapPoint(
    val cell_id: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val distance_km: Double = 0.0,
    val range_m: Double = 0.0,
    val samples: Int = 0,
    val is_home: Boolean = false,
    val is_active: Boolean = false,
    val pci: String? = null,
    val enodeb: String? = null,
    val band: String? = null
)
