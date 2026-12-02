# Notice and credits

Nova is a Tsuki Studio project. It is not made or endorsed by the Cromite project,
the Chromium project, Google, WireGuard LLC, the OpenVPN project, or the VPN Gate
Academic Experiment Project (University of Tsukuba).

## Browser foundation

Nova Browser is based on [Cromite](https://github.com/uazo/cromite)
(v153.0.8010.37, GPL-3.0), a fork of Chromium and Bromite. Chromium is licensed under
its own BSD-style and third-party licenses; see `chrome://credits` in the app.
Cromite patches and license: https://github.com/uazo/cromite/tree/master/build

Changes by Tsuki Studio in the foundation APK: app name, icons, Tsuki Studio
legal/privacy links, update check pointing at this repository's releases. The
corresponding source is Cromite at the matching tag; the branding procedure is in
`browser/rebrand.sh`.

## VPN module

- [wireguard-android](https://github.com/WireGuard/wireguard-android) — Apache-2.0,
  © WireGuard LLC.
- [ics-openvpn / OpenVPN for Android](https://github.com/schwabe/ics-openvpn) —
  GPL-2.0, © Arne Schwabe (integrated from build 0.2). OpenVPN is a trademark of
  OpenVPN Inc.; this project is not affiliated with OpenVPN Inc.
- [VPN Gate](https://www.vpngate.net/) public VPN relay directory — University of
  Tsukuba academic experiment. VPN Gate keeps connection and packet-header logs;
  see VPN_PROVIDERS.md and the in-app disclosure.

## Icons

The Nova crescent-and-star mark is an original Tsuki Studio vector asset
(`app/src/main/res/drawable/ic_launcher_foreground.xml`).
