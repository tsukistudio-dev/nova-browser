# TASKS

## Done
- [x] 0.1.0 (2026-12-03): VPN module standalone milestone — released on GitHub
      with APKs + SHA-256. CI green.
- [x] Engine pivot approved by owner (2026-12-03): precompiled GeckoView from
      Mozilla Maven; Chromium/Cromite plan retired (measured impossible on free
      infra, KNOWN_LIMITATIONS.md).
- [x] 0.2.0 code: single-app restructure — GeckoView browser core (tabs, private
      tabs, address/search, desktop mode, downloads, JS prompts, fullscreen
      video, Room history/bookmarks) + VPN module integrated unchanged, toolbar
      VPN button. Build stack: AGP 9.5.3 (built-in Kotlin), Gradle 9.9.3,
      compileSdk 37, Kotlin 2.3.21, KSP 2.3.15.

## In progress
- [ ] 0.3.0: extension manager + Nova Proxy bundled extension + apply-proxy-to-
      browser are implemented and compile clean; CI verification and release
      pending. Remaining for 0.3.0: bookmarks + history UI, reader mode,
      find-in-page, themes (dark/AMOLED), top/bottom toolbar option.

## Next (ordered)
- [ ] 0.2.1: ABI splits + AAB for release (universal debug APK is 560 MB;
      owner requirement #13 needs small per-ABI artifacts).
- [ ] 0.4.0 (in progress): ics-openvpn engine embedded as library fork
      (tsukistudio-dev/ics-openvpn, branch nova-lib, v0.7.69 base, OpenVPN2
      only, skeleton sourceset, no swig/flavors/signing). VPN Gate server list
      now connects for real (consent -> parse .ovpn -> OpenVPNService).
      State + byte counts bridged into ConnectionManager. Fastest-server
      button existed since 0.1. Native build verified by CI only (no local
      NDK). Remaining: QR import (deferred, needs camera+barcode deps),
      session restore hardening, stats surfaced in UI, TCP profile label
      (currently reports UDP), device testing.
- [ ] 0.5.0: device test matrix (owner requirement #19): website compatibility,
      JS-heavy sites, video, downloads, tabs, private mode, extensions, VPN,
      proxy, IP/country change, browser-only vs device-wide routing, failure
      handling, leak prevention, performance/memory. Only claim what is tested.
- [ ] Security-update workflow for GeckoView/AC bumps (owner requirement #20).
