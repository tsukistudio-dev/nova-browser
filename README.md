# Nova (Tsuki Studio)

Nova is a Tsuki Studio project building **Nova Browser**: a single Android app that
combines a Cromite (Chromium) browser engine with integrated free VPN and proxy
support and an Arabic-first, international UI.

## Repository contents

- `app/` — **Nova VPN module** (working Kotlin/Compose app): WireGuard via the
  official wireguard-android backend, VPN Gate free-server directory, per-app
  (browser-only) and device-wide routing, proxy profile manager, IP verification,
  Keystore-secured storage, English + Arabic. *Temporary milestone on the way to the
  integrated product — not the finished Nova Browser.*
- `browser/` — Nova Browser foundation build script: rebrands official Cromite
  (branding only) while the real integrated build is blocked on infrastructure.
- `patches/` — design + patch series for merging the VPN module into the Cromite
  source tree (the final single-app integration).
- `.github/workflows/` — CI that builds the APKs and attaches them + SHA-256 sums to
  GitHub Releases.
- Root docs: PROJECT_STATUS, TASKS, CHANGELOG, ARCHITECTURE, BUILD_GUIDE,
  SECURITY_REPORT, TEST_REPORT, VPN_PROVIDERS, PROXY_PROVIDERS, KNOWN_LIMITATIONS,
  PRIVACY_POLICY, PLAY_COMPLIANCE.

## Honest status

See PROJECT_STATUS.md and KNOWN_LIMITATIONS.md. Short version: the VPN module is real
and buildable today; the final single-app Nova Browser needs a Chromium build machine
that free environments cannot provide (measured and documented, not assumed).

## License

- Nova VPN module: GPL-3.0 (compatible with planned Cromite integration).
- Nova Browser foundation: GPL-3.0, as a derivative of Cromite/Chromium/Bromite.
  Upstream licenses and attribution: NOTICE.md and `chrome://credits`.
- wireguard-android: Apache-2.0 (WireGuard LLC). ics-openvpn (from build 0.2): GPL-2.0.
