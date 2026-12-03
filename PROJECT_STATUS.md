# Nova Browser — Project Status

Last updated: 2026-12-03 (build 0.2.0 in CI)

## Product definition (owner: Mostafa Amin, 2026-12-03)

A **single** Android application named **Nova Browser**, developed under **Tsuki Studio**,
with VPN and proxy integrated directly into the browser UI, including a toolbar VPN
button (connect/disconnect, country and server selection, VPN/proxy mode switch,
current public IP, browser-only or device-wide protection). No separate VPN app in
the final product.

**Engine (owner-approved 2026-12-03):** precompiled **GeckoView** from Mozilla's
Maven repository + Mozilla Android Components. The earlier Cromite/Chromium plan was
retired after measuring that no free environment can compile Chromium
(KNOWN_LIMITATIONS.md). The owner approved the engine change only — all original
functionality, quality, privacy and customization requirements stand.

## Current phase

**0.2.0: single-app GeckoView build in CI.** The VPN module milestone (0.1.0,
released) is integrated unchanged into the Nova Browser app; the standalone build
remains published as a milestone artifact only.

Done in this milestone (real, working code):

- `app/`: full Kotlin/Compose Android app `dev.tsukistudio.nova` ("Nova VPN" module):
  - Real VPN tunnel via Android VpnService + the official WireGuard for Android
    userspace backend (`com.wireguard.android:tunnel` 1.0.20260102).
  - Browser-only vs device-wide routing via per-app VPN (`IncludedApplications` ->
    `VpnService.Builder.addAllowedApplication`).
  - VPN Gate live server directory (CSV API), country grouping, search, per-country
    server lists with real ping/speed/session data.
  - WireGuard config import (file or paste), validation, Keystore-encrypted storage.
  - Connection state machine (disconnected…verifying…connected/failed), external IP
    verification (ipinfo.io, on demand only), persistent notification with disconnect
    action, connection history (Room), proxy profile manager (HTTP/HTTPS/SOCKS5,
    Keystore-encrypted passwords, reachability test), English + Arabic (RTL) UI,
    VPN Gate logging disclosure shown in-app.
  - OpenVPN engine: NOT in build 0.1. VPN Gate servers therefore cannot be connected
    yet; the UI labels them "OpenVPN (0.2)" and explains. Nothing fakes a connection.

Blocked:

- **Compiling Cromite from source (needed for the final single-app Nova Browser with
  integrated VPN UI).** Numbers verified 2026-12-03 — see KNOWN_LIMITATIONS.md:
  Chromium Android builds need an x86-64 Linux machine, 100 GB+ free disk, 16 GB+ RAM
  (chromium.googlesource.com/chromium/src/+/main/docs/android_build_instructions.md);
  Cromite's own CI uses self-hosted runners (`runs-on: ci`, job timeout 1440 min) and
  ~27 GB ready-to-build Docker images (uazo/cromite-build on Docker Hub). Free CI
  (GitHub-hosted: 4 vCPU/16 GB RAM/~14 GB disk, 6 h job cap) cannot do it.

Next milestones:

1. **0.2**: OpenVPN engine (ics-openvpn submodule) -> VPN Gate servers connectable.
2. **0.3**: Nova browser APK = Cromite rebranded (branding only, no VPN claims) +
   VPN module interop (browser package detection, proxy page hand-off).
3. **1.0**: single-app integration — requires a Chromium build machine (see
   KNOWN_LIMITATIONS.md for options and costs). Cromite source patch series in
   `patches/` is the integration design.
