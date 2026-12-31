#!/bin/bash
# Translates the app into docs/app.js, for the web version. Run ../build.sh first.
set -eo pipefail
cd "$(dirname "$0")/.."
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
X=; for p in api code tree util; do X="$X --add-exports jdk.compiler/com.sun.tools.javac.$p=ALL-UNNAMED"; done
SKIP=AlarmReceiver,BackupJob,BootReceiver,LoadJob,Widget,Net.get,Core.counted
mkdir -p out docs
"$JAVA_HOME/bin/java" $X web/ToJs.java out/app.js out/used.txt /usr/lib/android-sdk/platforms/android-23/android.jar:/usr/share/java/com.android.json.jar $SKIP $(find src gen -name '*.java' | sort)
V=$(grep -o 'versionCode="[0-9]*"' AndroidManifest.xml | tr -dc 0-9).$(cat web/{runtime,page}.js web/style.css out/app.js | sha256sum | cut -c1-8)
cat web/runtime.js out/app.js web/page.js > docs/app.js
sed "s/VERSION/$V/g" web/index.html > docs/index.html
cp web/style.css web/manifest.webmanifest web/icon.png web/tip.html docs/
node --check docs/app.js && echo "web version ready: docs/ ($V)"
