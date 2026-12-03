# Nova Browser (Tsuki Studio)

Nova Browser is a single Android app by Tsuki Studio that combines a real browser
engine with integrated free VPN and proxy support, in an Arabic-first,
international (EN/AR) UI.

## Engine

The browser engine is **GeckoView** (Mozilla's Gecko for Android), consumed as a
precompiled dependency from Mozilla's Maven repository — we never compile the
engine ourselves. Owner-approved engine decision: 2026-12-03 (the earlier
Chromium/Cromite plan was measured to be impossible on free infrastructure; see
KNOWN_LIMITATIONS.md). Nova Browser accurately identifies as Gecko-based.

Current pinned versions:
- GeckoView `160.0.20261116130455` (`org.mozilla.geckoview:geckoview`)
- Mozilla Android Components planned from `161.0.1` (extension manager milestone)

## Repository contents

- `app/` — the single Nova Browser app (`dev.tsukistudio.nova`):
  - `browser/` — GeckoView browser core: tabs + private tabs, address/search bar,
    progress + HTTPS indicators, desktop-site mode, downloads, JS prompts,
    fullscreen video, Room history/bookmarks.
  - `vpn/`, `data/`, `ui/` — integrated VPN/proxy module: WireGuard via the
    official wireguard-android backend, VPN Gate free-server directory, per-app
    (browser-only) and device-wide routing, proxy profile manager, IP
    verification, Keystore-secured storage, English + Arabic.
- `browser/` — superseded Cromite rebrand script (kept as a milestone artifact).
- `patches/` — superseded Cromite integration design (kept as history).
- `.github/workflows/` — CI: builds debug + release APKs, attaches them with
  SHA-256 sums to GitHub Releases on version tags.
- Root docs: PROJECT_STATUS, TASKS, CHANGELOG, ARCHITECTURE, BUILD_GUIDE,
  SECURITY_REPORT, TEST_REPORT, VPN_PROVIDERS, PROXY_PROVIDERS, KNOWN_LIMITATIONS,
  PRIVACY_POLICY, PLAY_COMPLIANCE.

## Honest status

See PROJECT_STATUS.md and KNOWN_LIMITATIONS.md. Short version: the VPN module is
real and released (v0.1.0); the GeckoView single-app build (0.2.0) compiles in CI
and is untested on a device until we say otherwise, with checksums and test
results attached to each release.

## License

MPL-2.0 for GeckoView; Apache-2.0 for the WireGuard backend; project code under
the repo LICENSE. See NOTICE.md for third-party components.
