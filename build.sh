#!/bin/bash
# Builds "out/Loot Alerts.apk". Needs Ubuntu 24.04 with the packages listed in README.md.
set -eo pipefail
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
# Always the same Java version, so everyone gets the same code fingerprint.
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH" LC_ALL=C.UTF-8
J=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf out gen; mkdir -p out/c gen
aapt package -f -m -J gen -M AndroidManifest.xml -S res -I $J --target-sdk-version 34 --min-sdk-version 26 -0 arsc -F out/a.apk
javac -Xlint:-options -source 8 -target 8 -bootclasspath $J:/usr/share/java/com.android.json.jar -encoding UTF-8 -d out/c $(find src gen -name '*.java' | sort)
dalvik-exchange --dex --min-sdk-version=26 --output=out/classes.dex out/c
(cd out && aapt add a.apk classes.dex >/dev/null)
zipalign -f 4 out/a.apk out/b.apk
# Your own signing key. Created on the first build, never committed.
test -f key.jks || keytool -genkeypair -keystore key.jks -storepass lootalerts -alias k -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Loot Alerts"
apksigner sign --ks key.jks --ks-pass pass:lootalerts --min-sdk-version 26 --out "out/Loot Alerts.apk" out/b.apk
apksigner verify --min-sdk-version 26 "out/Loot Alerts.apk"
echo "Code fingerprint (SHA-256 of classes.dex):"
sha256sum out/classes.dex | cut -d' ' -f1
