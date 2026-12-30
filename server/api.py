#!/usr/bin/env python3
"""Read-only API for the Huawei LTE Monitor Android app."""
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import urlparse, parse_qs, urlencode
from urllib.request import urlopen
from urllib.error import URLError, HTTPError
import json
import os
import time

PROMETHEUS_URL = os.environ.get("PROMETHEUS_URL", "http://127.0.0.1:9090").rstrip("/")
HOST = os.environ.get("LTE_API_HOST", "192.168.9.21")
PORT = int(os.environ.get("LTE_API_PORT", "8787"))
API_TOKEN = os.environ.get("LTE_API_TOKEN", "")

QUERIES = {
    "rsrp": "huawei_rsrp_dbm",
    "rsrq": "huawei_rsrq_db",
    "sinr": "huawei_sinr_db",
    "rssi": "huawei_rssi_dbm",
    "active_cell": "huawei_cell_active",
    "distance_km": "huawei_cell_distance_km * on(cell_id) group_left() huawei_cell_active",
}


def prometheus_request(endpoint, params):
    url = f"{PROMETHEUS_URL}/api/v1/{endpoint}?{urlencode(params)}"
    with urlopen(url, timeout=8) as response:
        payload = json.loads(response.read().decode("utf-8"))
    if payload.get("status") != "success":
        raise RuntimeError("Prometheus query failed")
    return payload.get("data", {}).get("result", [])


def instant_query(expr):
    return prometheus_request("query", {"query": expr})


def sample_value(result):
    if not result:
        return None
    try:
        return float(result[0]["value"][1])
    except (KeyError, IndexError, TypeError, ValueError):
        return None


def cell_history(hours):
    end = time.time()
    start = end - hours * 3600
    series = prometheus_request("query_range", {
        "query": "huawei_cell_active", "start": start, "end": end, "step": "30s",
    })
    samples = []
    for item in series:
        labels = item.get("metric", {})
        for timestamp, value in item.get("values", []):
            try:
                if float(value) > 0:
                    samples.append({
                        "timestamp": float(timestamp), "cell_id": labels.get("cell_id"),
                        "pci": labels.get("pci"), "enodeb": labels.get("enodeb"),
                        "band": labels.get("band"),
                    })
            except (TypeError, ValueError):
                continue
    samples.sort(key=lambda x: x["timestamp"])
    events, previous = [], None
    for sample in samples:
        cell_id = sample.get("cell_id")
        if cell_id and cell_id != previous:
            events.append(sample)
            previous = cell_id
    return events


def map_points():
    locations = instant_query("huawei_cell_location")
    active_series = instant_query("huawei_cell_active")
    active = {x.get("metric", {}).get("cell_id"): x.get("metric", {}) for x in active_series}
    points = []
    for item in locations:
        labels = item.get("metric", {})
        try:
            lat, lon = float(labels["latitude"]), float(labels["longitude"])
        except (KeyError, TypeError, ValueError):
            continue
        cell_id = labels.get("cell_id", "")
        is_home = cell_id == "HOME"
        active_labels = active.get(cell_id, {})
        points.append({
            "cell_id": cell_id,
            "latitude": lat,
            "longitude": lon,
            "distance_km": float(labels.get("distance_km", 0) or 0),
            "range_m": float(labels.get("range_m", 0) or 0),
            "samples": int(float(labels.get("samples", 0) or 0)),
            "is_home": is_home,
            "is_active": bool(active_labels),
            "pci": active_labels.get("pci"),
            "enodeb": active_labels.get("enodeb"),
            "band": active_labels.get("band"),
        })
    return points


class Handler(BaseHTTPRequestHandler):
    def send_json(self, status, data):
        body = json.dumps(data, ensure_ascii=False).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(body)

    def do_GET(self):
        if API_TOKEN and self.headers.get("X-API-Key") != API_TOKEN:
            return self.send_json(401, {"error": "unauthorized"})
        parsed = urlparse(self.path)
        path = parsed.path
        if path == "/api/health":
            try:
                instant_query("up")
                return self.send_json(200, {"ok": True, "prometheus": "reachable"})
            except Exception as exc:
                return self.send_json(503, {"ok": False, "error": str(exc)})
        if path == "/api/status":
            try:
                values = {name: instant_query(query) for name, query in QUERIES.items()}
                active = values["active_cell"]
                cell = active[0].get("metric", {}) if active else {}
                return self.send_json(200, {
                    "ok": True,
                    "timestamp": max((v[0]["value"][0] for v in values.values() if v), default=None),
                    "signal": {
                        "rsrp_dbm": sample_value(values["rsrp"]), "rsrq_db": sample_value(values["rsrq"]),
                        "sinr_db": sample_value(values["sinr"]), "rssi_dbm": sample_value(values["rssi"]),
                    },
                    "cell": {
                        "cell_id": cell.get("cell_id"), "pci": cell.get("pci"),
                        "band": cell.get("band"), "enodeb": cell.get("enodeb"),
                        "distance_km": sample_value(values["distance_km"]),
                    }
                })
            except (URLError, HTTPError, TimeoutError, RuntimeError, ValueError, KeyError) as exc:
                return self.send_json(502, {"ok": False, "error": f"Prometheus unavailable: {exc}"})
        if path == "/api/history":
            try:
                hours = max(1, min(int(parse_qs(parsed.query).get("hours", ["24"])[0]), 168))
                events = cell_history(hours)
                return self.send_json(200, {"ok": True, "hours": hours, "count": len(events), "events": events})
            except (URLError, HTTPError, TimeoutError, RuntimeError, ValueError, KeyError) as exc:
                return self.send_json(502, {"ok": False, "error": f"History unavailable: {exc}"})
        if path == "/api/map":
            try:
                points = map_points()
                return self.send_json(200, {"ok": True, "count": len(points), "points": points})
            except (URLError, HTTPError, TimeoutError, RuntimeError, ValueError, KeyError) as exc:
                return self.send_json(502, {"ok": False, "error": f"Map unavailable: {exc}"})
        return self.send_json(404, {"error": "not_found", "available": ["/api/health", "/api/status", "/api/history", "/api/map"]})

    def log_message(self, fmt, *args):
        print("[lte-api] " + fmt % args, flush=True)


if __name__ == "__main__":
    print(f"LTE API listening on http://{HOST}:{PORT}", flush=True)
    ThreadingHTTPServer((HOST, PORT), Handler).serve_forever()
