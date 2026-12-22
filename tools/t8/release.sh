#!/bin/bash
# Fabrique l'APK T8 prête à installer. Usage : tools/t8/release.sh v10   -> ~/Downloads/OpenHeadunit-T8-v10.apk
set -euo pipefail
V="${1:?donne la version, par exemple v10}"
cd "$(dirname "$0")/../.."
export JAVA_HOME="$(ls -d ~/android-tools/jdk-17*/Contents/Home | sed -n 1p)" ANDROID_HOME=~/android-tools/sdk
BT="$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -1)"
OUT=~/Downloads/OpenHeadunit-T8-$V.apk
CERT=$("$BT/apksigner" verify --print-certs ~/Downloads/OpenHeadunit-T8-v9.apk | grep 'SHA-256' | sed -n 1p)
[ -e "$OUT" ] && { echo "$OUT existe déjà : choisis une autre version"; exit 1; }
rm -rf app/build/outputs/apk/github/release # jamais l'APK d'une fabrication précédente
./gradlew :app:testGithubDebugUnitTest --tests '*T8*' --tests '*UnresponsivePeer*' :app:assembleGithubRelease \
  -PabiOnly=armeabi-v7a -PlocalesOnly=fr -Pt8VersionCode=130 -Pt8Version="$V"
TMP=$(mktemp -d)
"$BT/zipalign" -p 4 app/build/outputs/apk/github/release/*.apk "$TMP/a.apk"
"$BT/apksigner" sign --ks ~/.android/debug.keystore --ks-pass pass:android "$TMP/a.apk"
# une autre signature obligerait à désinstaller, donc à perdre les réglages
[ "$("$BT/apksigner" verify --print-certs "$TMP/a.apk" | grep 'SHA-256' | sed -n 1p)" = "$CERT" ] || { echo "Certificat différent de la v9 : APK refusée"; exit 1; }
mv "$TMP/a.apk" "$OUT"
ls -l "$OUT"; shasum -a 256 "$OUT"; "$BT/aapt2" dump badging "$OUT" | sed -n 1p
