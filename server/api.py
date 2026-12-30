#!/usr/bin/env python3
"""Small read-only API for the Huawei LTE Monitor Android app."""
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import urlparse
from urllib.request import urlopen
from urllib.error import URLError, HTTPError
import json
import os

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


def instant_query(expr):
    url = f"{PROMETHEUS_URL}/api/v1/query?query={expr.replace(' ', '%20')}"
    with urlopen(url, timeout=4) as response:
        payload = json.loads(response.read().decode("utf-8"))
    if payload.get("status") != "success":
        raise RuntimeError("Prometheus query failed")
    return payload.get("data", {}).get("result", [])


def sample_value(result):
    if not result:
        return None
    try:
        return float(result[0]["value"][1])
    except (KeyError, IndexError, TypeError, ValueError):
        return None


class Handler(BaseHTTPRequestHandler):
    def send_json(self, status, data):
        body = json.dumps(data, ensure_ascii=False).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Cache-Control", "no-store")
        self.send_header("Access-Control-Allow-Origin", "*")
        self.end_headers()
        self.wfile.write(body)

    def do_GET(self):
        if API_TOKEN and self.headers.get("X-API-Key") != API_TOKEN:
            return self.send_json(401, {"error": "unauthorized"})
        path = urlparse(self.path).path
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
                        "rsrp_dbm": sample_value(values["rsrp"]),
                        "rsrq_db": sample_value(values["rsrq"]),
                        "sinr_db": sample_value(values["sinr"]),
                        "rssi_dbm": sample_value(values["rssi"]),
                    },
                    "cell": {
                        "cell_id": cell.get("cell_id"),
                        "pci": cell.get("pci"),
                        "band": cell.get("band"),
                        "enodeb": cell.get("enodeb"),
                        "distance_km": sample_value(values["distance_km"]),
                    }
                })
            except (URLError, HTTPError, TimeoutError, RuntimeError, ValueError, KeyError) as exc:
                return self.send_json(502, {"ok": False, "error": f"Prometheus unavailable: {exc}"})
        return self.send_json(404, {"error": "not_found", "available": ["/api/health", "/api/status"]})

    def log_message(self, fmt, *args):
        print("[lte-api] " + fmt % args, flush=True)


if __name__ == "__main__":
    print(f"LTE API listening on http://{HOST}:{PORT}", flush=True)
    ThreadingHTTPServer((HOST, PORT), Handler).serve_forever()
