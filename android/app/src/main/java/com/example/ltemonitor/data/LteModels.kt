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
