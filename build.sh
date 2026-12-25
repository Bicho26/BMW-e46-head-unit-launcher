#!/bin/bash
# Builds e46-home.apk. Run ./setup.sh first.
# Signing: put signing.p12 here and its password in signing.pass (or SIGNING_PASS). Without them a new key is made,
# and an app signed with a new key only installs after the old one is uninstalled.
set -euo pipefail
cd "$(dirname "$0")"; J=lib/android-9.jar; [ -f $J ] || { echo "Run ./setup.sh first"; exit 1; }
rm -rf out; mkdir -p out/gen out/cls
aapt package -f -m -J out/gen -M app/AndroidManifest.xml -S app/res -A app/assets -I $J -F out/a.apk
javac -nowarn --release 8 -encoding UTF-8 -cp $J -d out/cls $(find app/src out/gen -name '*.java')
dalvik-exchange --dex --min-sdk-version=26 --output=out/classes.dex out/cls
(cd out && aapt add a.apk classes.dex >/dev/null)
zipalign -f 4 out/a.apk out/b.apk
if [ ! -f signing.p12 ]; then
  echo "No signing.p12: making a new key"
  [ -f signing.pass ] || (umask 077; head -c 24 /dev/urandom | base64 | tr -d '/+=' > signing.pass)
  export SIGNING_PASS=${SIGNING_PASS:-$(cat signing.pass)}
  keytool -genkeypair -keystore signing.p12 -storetype PKCS12 -storepass:env SIGNING_PASS -alias e46 -keyalg RSA -keysize 2048 -validity 10000 -dname CN=E46
fi
export SIGNING_PASS=${SIGNING_PASS:-$(cat signing.pass)}
apksigner sign --ks signing.p12 --ks-pass env:SIGNING_PASS --out e46-home.apk out/b.apk
apksigner verify e46-home.apk && ls -l e46-home.apk
