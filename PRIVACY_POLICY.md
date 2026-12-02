# Nova — Privacy policy (draft, 2026-12-03)

Nova is a Tsuki Studio project ("we"). This draft covers the Nova VPN module and the
Nova Browser foundation builds published from this repository.

## What the app does

- Fetches the list of free VPN relay servers from VPN Gate
  (vpngate.net, University of Tsukuba). VPN Gate sees your IP when you fetch the
  list and when you connect to a relay. **VPN Gate keeps connection logs for 3+
  months and volunteer relay servers keep packet-header logs for 2+ weeks; logs may
  be disclosed to authorities.** Nova does not control that.
- Checks your public IP through ipinfo.io only when you tap refresh or right after a
  VPN connection starts. You can change this endpoint in Settings.
- Stores your imported VPN configs and proxy passwords encrypted with the Android
  Keystore, on your device only.

## What we collect

Nothing. No account, no analytics, no ads, no crash reporting service, no sale or
sharing of data. We do not run VPN servers and see none of your traffic.

## What we do not claim

Nova is not an anonymity product. A VPN changes your IP address, not your GPS
location. Plain proxies do not encrypt traffic. Free volunteer servers are run by
strangers; treat them accordingly.

Contact: Tsuki Studio via this repository's issue tracker.
