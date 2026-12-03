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
- [ ] CI verification of 0.2.0 (GeckoView build); fix compile errors; publish
      APK + checksums.

## Next (ordered)
- [ ] 0.3.0: extension manager (Android Components feature-addons): install /
      remove / enable / disable; uBlock Origin + Dark Reader priority; bundled
      "Nova Proxy" WebExtension (browser.proxy API) for in-browser HTTP/SOCKS5
      proxy control; bookmarks + history UI; reader mode; find-in-page; themes
      (dark/AMOLED), top/bottom toolbar option.
- [ ] 0.4.0: ics-openvpn engine for VPN Gate OpenVPN servers; QR import;
      fastest-server selection; connection stats; session restore.
- [ ] 0.5.0: device test matrix (owner requirement #19): website compatibility,
      JS-heavy sites, video, downloads, tabs, private mode, extensions, VPN,
      proxy, IP/country change, browser-only vs device-wide routing, failure
      handling, leak prevention, performance/memory. Only claim what is tested.
- [ ] Security-update workflow for GeckoView/AC bumps (owner requirement #20).
