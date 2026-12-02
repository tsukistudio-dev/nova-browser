# TASKS

## Done (build 0.1.0, 2026-12-03)
- [x] Environment + infrastructure investigation with measured limits (KNOWN_LIMITATIONS.md).
- [x] Provider evaluation: VPN Gate (integrated), WireGuard (import-only), proxies (custom-only).
- [x] VPN module app: full Kotlin/Compose source (see PROJECT_STATUS.md for the feature list).
- [x] CI workflow for the VPN module APK.
- [x] Cromite rebrand script for the browser foundation APK.
- [x] Spec-required documentation set.

## In progress
- [ ] Local/CI compile verification of build 0.1.0; fix any errors; publish APK + checksums.

## Next (ordered)
- [ ] 0.2: ics-openvpn submodule; OpenVPN engine; VPN Gate connect end-to-end; unit tests
      (CSV parser, config validator, proxy tester); server-health recording.
- [ ] 0.3: browser foundation APK built in CI; VPN module <-> browser interop
      (detect browser package, launch Cromite proxy page, per-app VPN default).
- [ ] 0.4: QR config import; favorites/recent servers; fastest-server auto-selection
      (measured latency); connection stats (bytes via WireGuard Statistics API).
- [ ] 1.0: single-app integration (patches/); requires build machine (owner decision).
- [ ] Play preparation: privacy policy hosting, Data Safety form, VpnService policy
      declaration (PLAY_COMPLIANCE.md).
