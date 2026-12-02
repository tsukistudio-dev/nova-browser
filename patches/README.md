# Nova patches for Cromite (the single-app integration)

These patches are the design for merging the Nova VPN module into the Cromite source
tree, producing the final single-app Nova Browser. **They are not compiled yet** —
no free build environment can build Chromium (see ../KNOWN_LIMITATIONS.md). Each
patch is written against Cromite v153.0.8010.37 (Chromium 153) and must be validated
by a real build before any "integrated" claim is made (owner requirement #13).

Patch order (applied with `git am` after Cromite's own `cromite_patches_list.txt`):

1. `0001-nova-branding.patch` — strings, launcher icon, Tsuki Studio legal links,
   update-check URL. (Source-level equivalent of browser/rebrand.sh.)
2. `0002-nova-vpn-module.patch` — imports the VPN module (app/ in this repo,
   package dev.tsukistudio.nova) as chrome/android/features/nova_vpn with a GN
   target; wires it into chrome_public_apk dependencies. Arabic + English resources
   ride along.
3. `0003-nova-toolbar-vpn-button.patch` — adds the VPN button to the browser toolbar
   (ChromeToolbarManager / toolbar button registrar); opens the Nova connection panel
   (bottom sheet) without leaving the page: status, country, IP, connect/disconnect,
   mode switch (proxy/VPN, browser-only/device-wide).
4. `0004-nova-proxy-page-link.patch` — toolbar panel "Proxy" mode opens Cromite's
   existing proxy configuration page with the Nova-selected profile prefilled.

State after a successful build + device verification: the owner requirements #1–#5
(single app, integrated UI, toolbar VPN button, no separate app) are met.

Until then, per owner requirement #18 the deliverables are: the working VPN module
APK, this source, these patches, CI workflows, reproducible build scripts, exact
build-attempt logs, and the documented infrastructure blocker.
