# Security report — Nova (2026-12-03, build 0.1.0)

## What is real

- VPN uses Android VpnService with the official WireGuard for Android backend
  (wireguard-go; no custom cryptography). Android shows its own consent dialog before
  the first connection; Nova cannot start a VPN without it.
- Browser-only routing uses the OS per-app VPN mechanism
  (`VpnService.Builder.addAllowedApplication`), not URL tricks.
- Secrets (proxy passwords, imported WireGuard private keys) are stored encrypted
  with an Android Keystore AES-256-GCM key (`CredentialVault`).
- The connection notification offers an explicit Disconnect action; the state machine
  never silently falls back to a direct connection.

## Known risks / honest limits

- **No leak testing on a real device yet** (no device in the build environment).
  DNS/IPv6/WebRTC leak claims are therefore NOT made. wireguard-go routes DNS per the
  imported config; kill-switch behavior requires Android "Always-on VPN + block
  connections without VPN" (the app links to that setting).
- **VPN Gate logging**: central connection logs 3+ months, volunteer packet-header
  logs 2+ weeks, lawful disclosure (vpngate.net/en/about_abuse.aspx). Disclosed in-app.
- **Proxies are not encryption.** The proxy manager UI says so.
- The browser foundation APK is Cromite with branding edits (apktool). Binary edits
  carry a small risk of breaking signature-scoped behavior; the APK keeps Cromite's
  sandboxing and Chromium security architecture untouched (no smali changes in 0.x
  branding builds).
- ipinfo.io sees one IP-check request per user tap / post-connect verification. The
  endpoint is user-configurable in Settings.

## Supply chain

- Dependencies: androidx (Google), OkHttp (Square), wireguard-android (WireGuard LLC,
  Apache-2.0), Room/DataStore, and (from 0.2) ics-openvpn (GPL-2.0). All from Maven
  Central / Google Maven, pinned versions.
- Cromite base: uazo/cromite v153.0.8010.37, GPL-3.0; upstream Chromium licenses apply
  (`chrome://credits`). Attribution in NOTICE.md and in-app About.

## Update security

- In-app update check points to this repo's GitHub Releases. No self-update bypassing
  package signature verification (spec section 29).
