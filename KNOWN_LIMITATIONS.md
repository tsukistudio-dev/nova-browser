# Known limitations — Nova project

## 0. Engine note (2026-12-03, supersedes section 1 for the product)

The owner approved replacing the Chromium/Cromite base with **precompiled
GeckoView**. Section 1's Chromium-build measurements remain true and are kept as
the record of why; they no longer block the product, because GeckoView is a
precompiled dependency. New engine-specific limits:

- **No first-class proxy API in GeckoView** (Mozilla bug 1525486, open since
  2019; geckoview issue #206 open): no programmatic per-app proxy or prefs API
  exists. In-browser proxy is implemented via a bundled WebExtension using the
  `browser.proxy` API (Android-supported per MDN compat data); device
  verification pending. Verified routing paths remain the VPN layer (WireGuard,
  per-app or device-wide).
- File pickers, color inputs and date/time inputs from web pages are dismissed
  in 0.2.0 (custom pickers planned); JavaScript alert/confirm/prompt, HTTP auth
  and single-choice select are handled natively.
- GeckoView 160+ AARs are compiled against Android API 37, which forces AGP 9.x
  and the android-37.1 platform in CI. This pins our minimum toolchain.

# Known limitations — Nova project

## 1. The final single-app Nova Browser cannot be built in this environment

**Verified facts (2026-12-03):**

| Requirement | Cromite/Chromium needs | Available for free |
|---|---|---|
| Disk | 100 GB+ (official Chromium Android build docs); Cromite's ready-to-build Docker image alone is ~27 GB (Docker Hub `uazo/cromite-build`, v138 tag measured 26.6 GB) | This workspace: 500 GB but 1 vCPU / 1 GB RAM; GitHub-hosted runner: ~14 GB usable SSD |
| RAM | 8 GB min, "more than 16 GB highly recommended" | This workspace: 1 GB; GitHub runner: 16 GB |
| CPU/time | Cromite's own CI runs on self-hosted runners with 24 h job timeouts (`.github/workflows/build_cromite.yaml`: `runs-on: ${{ inputs.type }}` = `ci`, `timeout-minutes: 1440`) | GitHub-hosted job cap: 6 h (360 min) |
| Cloud trials | GCP/AWS/Azure signups all failed on 2026-11-30 (virtual card rejected / billing errors) | — |

**Conclusion:** no legitimately free environment available to this project today can
compile Chromium. This is a measured blocker, not an assumption.

**Options to unblock (owner decision required):**

1. Paid build VM for ~a day (e.g. 16–32 vCPU cloud instance; roughly $20–60 per build
   session). Owner has no working payment card for cloud right now (GCP/AWS rejected
   the virtual Visa on 2026-11-30).
2. Oracle Cloud free tier (4 ARM cores / 24 GB RAM / 200 GB) — needs card verification
   that has rejected virtual cards; ARM host builds of Chromium are possible but slow
   and less tested. Unverified.
3. Wait for a machine the owner gets access to (his own PC/laptop with Linux +
   Docker can build Cromite directly with the documented commands in BUILD_GUIDE.md).

## 2. VPN module is a separate APK until then

Owner-approved as a *temporary milestone only* (2026-12-03). The architecture keeps
integration possible: the VPN module is plain Kotlin + VpnService with no WebView and
no browser code, so it can be merged into the Cromite tree as a feature module (see
`patches/` for the integration design).

## 3. Build 0.1 protocol coverage

- WireGuard: works (imported configs from providers the user is authorized to use —
  VPN Gate does not offer WireGuard).
- OpenVPN (VPN Gate): engine (ics-openvpn) lands in build 0.2; the UI says so instead
  of faking connections.
- Browser-level proxy (HTTP/HTTPS/SOCKS5) for the browser app: Cromite ships a real
  proxy configuration page (`build/patches/Add-a-proxy-configuration-page.patch` in
  the Cromite repo), which the Nova Browser rebrand keeps. The Nova VPN app manages
  proxy profiles but does not itself proxy the browser in 0.1.

## 4. Testing limits

No physical Android device is available in the build environment. Runtime VPN
behavior (tunnel establishment, per-app routing, IP change) must be verified on the
owner's phone; what was and wasn't tested is recorded in TEST_REPORT.md.

## 5. VPN Gate is not a no-logs VPN

VPN Gate keeps connection logs 3+ months; volunteer relay servers keep packet-header
logs 2+ weeks; logs may be disclosed to authorities (vpngate.net/en/about_abuse.aspx,
read 2026-12-03). The app discloses this. Do not market Nova as anonymous or no-logs.
