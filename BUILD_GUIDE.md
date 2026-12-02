# Build guide

## A. VPN module APK (works on any normal machine and on GitHub Actions)

Requirements: JDK 17, Android SDK (platform 35, build-tools 35.0.0).

```
./gradlew :app:assembleDebug     # debug APK -> app/build/outputs/apk/debug/
./gradlew :app:assembleRelease   # release APK (minified)
```

CI: `.github/workflows/build.yml` builds both APKs on GitHub-hosted runners and
attaches them to a GitHub Release with SHA-256 checksums.

## B. Nova Browser foundation APK (Cromite rebrand)

`browser/rebrand.sh` (runs in CI): downloads the official Cromite
v153.0.8010.37 arm64 APK, applies Nova branding (app name, icon, Tsuki Studio
legal/privacy links, update check pointing at this repo's releases) with apktool,
zipaligns and signs. Branding only — it does NOT add VPN functionality to the APK
(owner requirement #13: real integration requires a source build).

## C. Full Cromite source build (required for the single-app Nova Browser)

Blocked in free environments (see KNOWN_LIMITATIONS.md). On a suitable machine
(x86-64 Linux, 16 GB+ RAM — more recommended — 100 GB+ disk, Docker):

```
SHA=11507ac1061b5ea227806f5e84db5a57df6ccf6a
VERSION=153.0.8010.37
docker create --name nova -e WORKSPACE=/home/lg/working_dir -e TARGET_ISDEBUG=false \
    --entrypoint tail uazo/cromite-build:$VERSION-$SHA -f /dev/null
docker start nova
docker exec -ti nova bash
# inside:
PATH=$WORKSPACE/chromium/src/third_party/llvm-build/Release+Asserts/bin:$WORKSPACE/depot_tools/:/usr/local/go/bin:$WORKSPACE/mtool/bin:$PATH
export HOME=/home/lg/working_dir
cd $HOME/chromium/src
# apply Cromite patches (build/cromite_patches_list.txt order) + Nova patches from patches/
# then: gn gen out/Release_arm64 --args="$(cat ../cromite/build/cromite.gn_args)"
# then: autoninja -C out/Release_arm64 chrome_public_apk
```

Reference: https://github.com/uazo/cromite/blob/master/docs/HOW_TO_BUILD.md

## Signing

- VPN module debug APK: debug key (CI-generated) — for testing only.
- Browser foundation APK: signed with `browser/nova-browser.keystore`
  (self-signed sideload key, committed so updates keep a stable signature; replace
  with a proper upload key + Play App Signing before any Play submission — see
  PLAY_COMPLIANCE.md).
