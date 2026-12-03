# Security update workflow (owner requirement #20)

## GeckoView
- Pinned exact build in app/build.gradle.kts
  (`org.mozilla.geckoview:geckoview:<version>`).
- A weekly GitHub Actions job (security-updates.yml) diffs the pin against
  the newest release on Mozilla Maven and opens one issue when behind.
- Bumping: edit the pin, push, let CI build, verify the signed release APK
  (checksum + apksigner cert CN=Nova), tag a patch release.
- MAJOR bumps (e.g. 160 -> 161): read the GeckoView changelog first; the
  compileSdk minor API level and Android Components versions may need to move
  together. GeckoView javadoc on mozilla.github.io tracks nightly, not the
  pinned release — trust compile errors over javadoc.

## ics-openvpn engine
- Fork: tsukistudio-dev/ics-openvpn, branch nova-lib, based on upstream tag
  v0.7.69 (schwabe/ics-openvpn).
- To update: check upstream tags, rebase/merge the nova-lib changes
  (library conversion: no flavors, no swig/OpenVPN3, skeleton sourceset,
  FLAVOR+openvpn3 BuildConfig fields, app-level manifest attributes stripped,
  CMake SKIP_OPENVPN3 flag), push the fork, bump the submodule pin in
  nova-browser, let CI verify.

## Mozilla Android Components
- Not yet a dependency. When added (e.g. feature-readerview), keep its version
  in lockstep with the GeckoView major version.

## Release signing key
- Keystore lives in GitHub Actions secrets; password backed up in the owner's
  Instinct vault. Never commit the keystore. Same key signs every release;
  losing it means users must uninstall/reinstall to update.
