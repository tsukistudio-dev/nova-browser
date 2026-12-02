# Changelog

## 0.1.0 — 2026-12-03 (VPN module milestone)

First working code drop:

- Real WireGuard tunnels (official wireguard-android GoBackend), with per-app
  (browser-only) or device-wide routing.
- VPN Gate live directory: countries, per-country servers, provider-reported
  ping/speed/sessions. OpenVPN connections marked as build 0.2 (no fake connect).
- WireGuard config import (file/paste) with validation and Keystore-encrypted storage.
- Proxy manager: HTTP/HTTPS/SOCKS5 profiles, Keystore-encrypted passwords,
  TCP reachability test. No bundled unverified proxy providers.
- Connection state machine + persistent notification (disconnect action) +
  connection history (Room).
- On-demand IP verification (ipinfo.io; configurable).
- English + Arabic UI.
- Docs: full spec-required set. CI: build workflow for the VPN module APK.
