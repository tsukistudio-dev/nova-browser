# Architecture

## Big picture (target product)

```
┌───────────────────────────── Nova Browser (single APK) ─────────────────────────────┐
│  Cromite / Chromium engine (Blink, V8, network stack, sandboxing — unmodified)      │
│  ┌───────────────┐   ┌───────────────────────────────────────────────────────────┐  │
│  │ Browser UI     │   │ Nova VPN module (merged as a feature module, see patches/)│  │
│  │ + toolbar VPN  │──▶│  VpnService · WireGuard (GoBackend) · OpenVPN (ics-openvpn)│ │
│  │   button/panel │   │  Server directory · Connection manager · IP verifier      │  │
│  └───────────────┘   └───────────────────────────────────────────────────────────┘  │
│  Proxy: Chromium network context proxy config (Cromite proxy page) — browser only   │
└──────────────────────────────────────────────────────────────────────────────────────┘
```

Until a Chromium build machine exists (KNOWN_LIMITATIONS.md #1), the VPN module ships
as its own APK (`dev.tsukistudio.nova`, label "Nova VPN"). The browser foundation is
Cromite v153.0.8010.37 (latest stable release). Neither half is presented as the
finished Nova Browser.

## VPN module layout (app/)

- `data/Models.kt` — state enums, `VpnServer`, `ConnectionSnapshot`, `IpInfo`, flag util.
- `data/VpnGate.kt` — VPN Gate CSV directory client (OkHttp).
- `data/Db.kt` — Room: proxy profiles, connection history, server health, WG profiles.
- `data/CredentialVault.kt` — Android Keystore AES-256-GCM for secrets at rest.
- `data/Settings.kt` — DataStore preferences (routing mode, browser package, IP-check URL).
- `vpn/WgEngine.kt` — official WireGuard GoBackend wrapper; per-app routing via
  `IncludedApplications`.
- `vpn/ConnectionManager.kt` — state machine singleton; verification; history; notification.
- `vpn/Verifier.kt` — external IP checks (default ipinfo.io; user-configurable).
- `vpn/Notifier.kt` — persistent notification + disconnect broadcast receiver.
- `ui/` — Compose screens (Home, Countries, Servers, Import, Proxy, IP info, Settings, About),
  Material 3, English + Arabic (full RTL via standard resources).

## Boundaries (spec section 30)

- Java/Kotlin only. Native code comes exclusively from the audited upstream AAR
  (wireguard-go inside `com.wireguard.android:tunnel`) and, from 0.2, ics-openvpn's
  OpenVPN core. No custom crypto.
- Chromium integration (final product) happens at the Cromite source level as a patch
  series; the VPN module is deliberately browser-free so it can be moved into
  `chrome/android` as a self-contained package.

## Security notes

- No fake VPN: the connect path is `VpnService.prepare()` consent → backend
  `setState(UP)` → external IP verification. Failures surface as FAILED with the error.
- Browser-only mode = Android per-app VPN (allowed applications = the browser package).
- Secrets never in plaintext, never logged.
- See SECURITY_REPORT.md and KNOWN_LIMITATIONS.md.
