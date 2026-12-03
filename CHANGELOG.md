## [0.2.0] - 2026-12-03 (in CI)

### Changed
- **Engine pivot (owner-approved):** Chromium/Cromite base replaced with
  precompiled GeckoView 160.0.20261116130455 from Mozilla Maven. Single app:
  browser + VPN module in one APK (`dev.tsukistudio.nova`, "Nova Browser").
- Build stack upgraded for GeckoView: AGP 9.5.3 (built-in Kotlin), Gradle 9.9.3,
  compileSdk 37, Kotlin 2.3.21, KSP 2.3.15.

### Added
- Browser core: tabs and private tabs, address/search bar, progress + HTTPS
  indicator, desktop-site mode, downloads (system DownloadManager), JS prompts
  (alert/confirm/prompt/HTTP auth/choice), fullscreen video, external-app
  intents, window.open as real tabs, toolbar VPN button, start page.
- Room v2: history + bookmarks tables; history recorded for non-private tabs.

### Kept
- VPN module unchanged: WireGuard, VPN Gate, per-app/device-wide routing, proxy
  manager, IP verification, EN/AR UI, VPN Gate logging disclosure.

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
