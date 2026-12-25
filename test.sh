#!/bin/bash
# Runs the app in a simulated Android 9 and saves its screens in tests/shots. Run ./setup.sh and ./build.sh first.
set -euo pipefail
cd "$(dirname "$0")"; R=$PWD; C=tests/src/test/resources/com/android/tools; mkdir -p $C tests/shots
printf '%s\n' "android_merged_manifest=$R/app/AndroidManifest.xml" "android_merged_assets=$R/app/assets" "android_resource_apk=$R/out/a.apk" android_custom_package=car.e46.home > $C/test_config.properties
cd tests; gradle test --console=plain
