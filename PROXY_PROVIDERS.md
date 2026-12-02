# Proxy providers — evaluation (2026-12-03)

## Decision: no bundled proxy provider in v1

The spec requires legitimate, explicitly authorized public proxy providers only, and
forbids scanning or unverified public proxies. Public "free proxy lists" are largely
unverifiable (unknown operators, often compromised machines, frequent interception).
No provider was found whose terms verifiably authorize third-party app integration
for free. Therefore:

- Nova ships a **custom proxy manager** (HTTP/HTTPS/SOCKS5, auth, Keystore-stored
  credentials, reachability test) — the user adds proxies they are authorized to use.
- The in-app text warns that plain proxies do not encrypt traffic and are not a VPN.
- Browser-level proxying uses Cromite's built-in proxy configuration page (present in
  Cromite: `build/patches/Add-a-proxy-configuration-page.patch`), which applies
  Chromium's real network-stack proxying to the browser only.

## Candidates re-checked periodically

- VPN Gate is a VPN network, not a proxy provider.
- Commercial proxy networks (Bright Data, Oxylabs, …) are paid — out of scope without
  owner approval (requirement #16).
