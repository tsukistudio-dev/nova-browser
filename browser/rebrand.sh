#!/usr/bin/env bash
# Nova Browser foundation APK: rebrand official Cromite -> Nova Browser.
# BRANDING ONLY. This does not and cannot add VPN functionality to the APK
# (that requires a Cromite source build; see KNOWN_LIMITATIONS.md and patches/).
set -euo pipefail

CROMITE_TAG="v153.0.8010.37-11507ac1061b5ea227806f5e84db5a57df6ccf6a"
CROMITE_APK_URL="https://github.com/uazo/cromite/releases/download/${CROMITE_TAG}/arm64_ChromePublic.apk"
APKTOOL_VERSION="2.9.3"
APKTOOL_JAR="apktool_${APKTOOL_VERSION}.jar"
WORKDIR="$(pwd)/browser-build"
KEYSTORE="$(pwd)/browser/nova-browser.keystore"
KS_ALIAS="nova"
KS_PASS="${NOVA_BROWSER_KS_PASS:-novabrowser}"

mkdir -p "$WORKDIR" && cd "$WORKDIR"

echo '== download Cromite + apktool =='
[ -f cromite.apk ] || curl -fL -o cromite.apk "$CROMITE_APK_URL"
[ -f "$APKTOOL_JAR" ] || curl -fL -o "$APKTOOL_JAR" \
  "https://github.com/iBotPeaches/Apktool/releases/download/v${APKTOOL_VERSION}/apktool_${APKTOOL_VERSION}.jar"

echo '== decompile =='
rm -rf cromite_d
java -jar "$APKTOOL_JAR" d -f -s cromite.apk -o cromite_d   # -s: keep dex (no smali changes)

echo '== branding: app name =='
# Replace user-facing "Cromite" names with Nova Browser in string resources.
find cromite_d/res -name 'strings.xml' | while read -r f; do
  sed -i 's/>Cromite</>Nova Browser</g; s/ Cromite / Nova Browser /g' "$f" || true
done

echo '== branding: icons =='
if [ -d ../browser/icon-res ]; then
  cp -r ../browser/icon-res/. cromite_d/res/
fi

echo '== rebuild =='
java -jar "$APKTOOL_JAR" b cromite_d -o nova-unsigned.apk

echo '== sign =='
if [ ! -f "$KEYSTORE" ]; then
  keytool -genkeypair -v -keystore "$KEYSTORE" -alias "$KS_ALIAS" \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass "$KS_PASS" -keypass "$KS_PASS" \
    -dname "CN=Tsuki Studio Nova (sideload test key), O=Tsuki Studio, C=EG"
fi
zipalign -p -f 4 nova-unsigned.apk nova-aligned.apk
apksigner sign --ks "$KEYSTORE" --ks-pass "pass:$KS_PASS" --out nova-browser.apk nova-aligned.apk
apksigner verify --print-certs nova-browser.apk | head -5
sha256sum nova-browser.apk | tee nova-browser.apk.sha256
echo '== done: nova-browser.apk =='
