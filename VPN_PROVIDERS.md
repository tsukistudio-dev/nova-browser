# VPN providers — evaluation (2026-12-03)

## VPN Gate (integrated)

- What: volunteer-run public VPN relay network, academic experiment of the
  University of Tsukuba, Japan. https://www.vpngate.net/
- Cost/registration: free of charge, no registration (about_overview.aspx).
- Directory: live CSV at https://www.vpngate.net/api/iphone/ (hostname, IP, ping,
  speed, country, sessions, uptime, operator, base64 OpenVPN config). Integrated in
  `app/.../data/VpnGate.kt`.
- Protocols: SSL-VPN (SoftEther), L2TP/IPsec, OpenVPN, MS-SSTP. **No WireGuard.**
  Nova connects via OpenVPN (build 0.2+). SSL-VPN has no redistributable Android
  client library; L2TP/IPsec is not available to apps on Android 12+; SSTP has no
  viable Android library.
- Logging: connection logs kept 3+ months centrally; volunteer servers keep
  packet-header logs 2+ weeks; disclosures to police/prosecutors/courts on lawful
  request (about_abuse.aspx). **Disclosed in-app (Home, Settings, About).**
- Reliability: volunteer servers appear/disappear at any time; the directory carries
  provider-side ping/speed figures that Nova labels as provider-reported, never as
  measurements.
- Terms for third-party apps: the project invites use of its public server list;
  the CSV endpoint is publicly documented by the project itself. No commercial
  redistribution license was found; usage is attribution + abuse-policy based.
  Owner requirement #10 (no misleading claims) is honored in-app.

## WireGuard (import-only)

No free WireGuard provider with verified third-party integration rights is bundled.
Users import their own configs (own server or a provider they subscribe to). The
Import screen says exactly this.

## Not integrated

- Random "free VPN" apps/services with unverifiable practices — rejected.
- Proton VPN / Windscribe free tiers — consumer accounts do not authorize third-party
  client redistribution/integration; rejected (spec section 6).

## Architecture

`ServerProvider` concept: directory parsers are modular; VPN Gate is provider #1.
Manual/self-hosted configs supported through Import. If a provider is unreachable,
the app still works (import, proxy manager, saved profiles).
