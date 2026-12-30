# LTE Monitor

Android client + read-only Raspberry Pi API for Huawei B535 LTE metrics.

## Current status

- `server/api.py` exposes `/api/health` and `/api/status`.
- The API queries the existing Prometheus instance at `127.0.0.1:9090`.
- It binds to the home LAN address `192.168.9.21:8787`; no router port-forwarding is needed.
- Android project is in `android/` and contains a first Jetpack Compose screen for live LTE metrics.

## API setup

```bash
sudo cp server/lte-api.service /etc/systemd/system/lte-api.service
sudo systemctl daemon-reload
sudo systemctl enable --now lte-api
curl http://192.168.9.21:8787/api/health
curl http://192.168.9.21:8787/api/status
```

Do not expose port 8787 to the public internet. For remote access, use Tailscale.

## Android app

The Android app currently reads `/api/status` from `http://192.168.9.21:8787`.

GitHub Actions builds a debug APK using the workflow in `.github/workflows/android.yml` (manual dispatch or push changes). This is a development prototype; add secure API authentication before exposing access beyond the trusted home LAN/Tailscale.
