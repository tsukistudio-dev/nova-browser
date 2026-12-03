# Nova Browser 0.5.0 device test matrix

Gate: nothing in this app is "working" until the relevant row here passes on a
real device. Target device: Honor 200 Pro (arm64-v8a), owner-installed signed
release APK from GitHub releases. Mark each row: PASS / FAIL / notes + date.

## 1. Browser core (GeckoView)
- [ ] Cold start to start page; address bar accepts URL and search terms
- [ ] Website compatibility: google.com, wikipedia.org, github.com (login form renders)
- [ ] JS-heavy sites: youtube.com plays video, x.com or reddit.com loads feeds
- [ ] Fullscreen video enter/exit; back button exits fullscreen first
- [ ] Downloads: file downloads complete and appear in system Downloads
- [ ] Tabs: open 10+ tabs, switch via tray, close, restore after process death
- [ ] Private tabs: no history written (check History screen after session)
- [ ] Desktop mode toggle reloads page with desktop UA
- [ ] Find in page: matches highlighted, next/prev, close restores page
- [ ] Reader mode on a news article; toggle off restores original page
- [ ] JS prompts (alert/confirm/prompt) render and respond
- [ ] Content permissions (camera/mic/location) prompt and respect deny
- [ ] External links (tel:, mailto:, intent:) hand off to Android correctly

## 2. Extensions
- [ ] Nova Proxy bundled extension installed and listed
- [ ] Nova Reader bundled extension installed and listed
- [ ] Install uBlock Origin from curated button; ads blocked on a test page
- [ ] Enable/disable/uninstall cycles survive app restart
- [ ] AMO install failure path shows honest error (airplane mode)

## 3. VPN (WireGuard)
- [ ] Import WireGuard config (authorized config only); connects; IP changes
- [ ] Browser-only routing: only Nova traffic uses tunnel (check via IP site
      in Nova vs another browser)
- [ ] Device-wide routing: all apps use tunnel
- [ ] Disconnect: IP returns to normal; notification clears

## 4. VPN (OpenVPN / VPN Gate)
- [ ] Country list loads; server list shows speed/ping
- [ ] Connect to a VPN Gate server: session establishes, IP/country changes
- [ ] TCP config detected and labelled OpenVPN TCP (vs UDP)
- [ ] Server drop mid-session: state shows Not Protected; kill switch engages
- [ ] Reconnect from interstitial restores protection
- [ ] "Browse unprotected" requires the second tap and lifts the block
- [ ] VPN Gate logging disclosure visible in app (Settings + server flow)
- [ ] Connection stats (up/down bytes) advance while connected

## 5. Kill switch (default ON)
- [ ] Enable VPN, then force a drop (airplane mode 30s / kill server):
      page loads blocked, interstitial appears, no IP leak (check with
      IP site from another app that Nova is NOT loading pages in clear)
- [ ] Kill switch OFF in Settings: drop no longer blocks browsing
- [ ] Manual disconnect never triggers the interstitial

## 6. Proxy
- [ ] Set HTTP/SOCKS5 proxy with auth: browser traffic goes via proxy,
      IP check in-browser shows proxy IP; label shows in toolbar/menu
- [ ] Clear proxy restores direct connection
- [ ] Proxy + VPN interaction documented (expected order/limitations)

## 7. UI / localization
- [ ] Theme: system / light / dark all apply without restart glitches
- [ ] RTL: Arabic locale with toolbar TOP: toolbar, tab tray, menus aligned
- [ ] RTL: Arabic locale with toolbar BOTTOM: same checks (4 combos total)
- [ ] Toolbar position switch works; no layout breakage with keyboard open
- [ ] VPN state pill shows Off / connecting / VPN + country correctly
- [ ] Bookmarks: add, open, delete, persist across restart
- [ ] History: recorded, opens, clear-all works
- [ ] EN/AR strings: no missing translations on any screen

## 8. Failure handling / performance
- [ ] Airplane mode: browser shows error page, VPN fails with honest error
- [ ] OOM pressure: process death mid-browse; tabs + session restore
- [ ] Memory: 10 tabs + VPN + extension for 30 min; no runaway growth
- [ ] Battery: VPN connected 1h idle; no excessive drain

## Explicitly NOT verified yet (do not claim)
- All of the above until rows pass. Build/CI verification only confirms the
  APK compiles, signs, and ships; it says nothing about runtime behavior.
