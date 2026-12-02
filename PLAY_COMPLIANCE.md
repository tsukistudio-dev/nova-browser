# Google Play compliance checklist (draft, 2026-12-03)

Verify every item against the CURRENT policy pages before any submission.

- [ ] VpnService policy (support.google.com/googleplay/android-developer/answer/12564964):
      Nova's VPN exists to route the user's browsing at their request — confirm the
      use case is in the allowed list; prepare the required declaration.
- [ ] Prominent disclosure + consent: Android's own VpnService.prepare() dialog is
      always shown; in-app text explains what is routed and where.
- [ ] Foreground service: persistent notification while connected (implemented).
- [ ] Data Safety: directory fetches from vpngate.net; IP checks to ipinfo.io
      (one request per verification); no account, no ads, no analytics, no sale of data.
- [ ] Privacy policy hosted publicly (draft in PRIVACY_POLICY.md; host on the repo
      site before submission).
- [ ] No "no-logs"/anonymity claims (VPN Gate logging disclosed in-app and in listing).
- [ ] Encryption: WireGuard/OpenVPN only for VPN traffic; never route unencrypted
      proxy traffic through VpnService (proxy stays a browser-level setting).
- [ ] targetSdk: verify the current Play requirement at submission time
      (build 0.1 targets SDK 35).
- [ ] Signing: Play App Signing + new upload key (replace the sideload test key).
- [ ] No Google proprietary services/branding/keys; Cromite base already strips them.

Sources to re-check at submission time:
- https://developer.android.com/develop/connectivity/vpn
- https://support.google.com/googleplay/android-developer/answer/12564964
