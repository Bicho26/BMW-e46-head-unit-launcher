#!/bin/bash
# Downloads the libraries needed to build and test (about 120 MB) into lib/.
set -euo pipefail
cd "$(dirname "$0")"; mkdir -p lib/test
V=9-robolectric-4913185-2
[ -f lib/android-9.jar ] || { curl -fL -o lib/tmp https://maven-central.storage-download.googleapis.com/maven2/org/robolectric/android-all/$V/android-all-$V.jar; mv lib/tmp lib/android-9.jar; }
for x in androidx/test/monitor/1.7.2/monitor-1.7.2 androidx/test/espresso/espresso-idling-resource/3.6.1/espresso-idling-resource-3.6.1 androidx/tracing/tracing/1.1.0/tracing-1.1.0; do
  n=lib/test/$(basename $x); [ -f $n.jar ] && continue
  curl -sfL -o $n.aar https://dl.google.com/dl/android/maven2/$x.aar; unzip -qpo $n.aar classes.jar > $n.jar; rm $n.aar
done
echo ready
