#!/bin/bash
# Runs the phone app's checks on the translated code, in Node. Run build.sh and web/build.sh first.
# The last block of test/T.java is left out: it tests the phone's own connection code, which the browser does not use.
set -eo pipefail
cd "$(dirname "$0")/.."
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
X=; for p in api code tree util; do X="$X --add-exports jdk.compiler/com.sun.tools.javac.$p=ALL-UNNAMED"; done
mkdir -p out/tj
(grep -B999 'final List<String> got=new ArrayList' test/T.java | head -n -1; echo ' System.out.println(bad==0?"ALL PASS":"FAILED "+bad);}}') > out/tj/T.java
# two calls newer than the Android version the translator reads
sed -i -e 's/String\.join(",",it)/it.toString().substring(1,it.toString().length()-1)/' -e 's/long\[\] nd=need\.computeIfAbsent(a\.battle,k->new long\[\]{-1,-1});/long[] nd=need.get(a.battle);if(nd==null){nd=new long[]{-1,-1};need.put(a.battle,nd);}/' out/tj/T.java
"$JAVA_HOME/bin/java" $X web/ToJs.java out/tj/t.js out/tj/used.txt /usr/lib/android-sdk/platforms/android-23/android.jar:/usr/share/java/com.android.json.jar AlarmReceiver,BackupJob,BootReceiver,LoadJob,Widget,Net.get,Core.counted $(find src gen -name '*.java' | sort) out/tj/T.java
cat web/runtime.js web/test-extra.js out/tj/t.js > out/tj/all.js
echo '(async () => { await T.main$1([]); })().catch(e => { console.log("CRASH", e.stack, e.said); });' >> out/tj/all.js
node out/tj/all.js > out/tj/js.txt
grep -v "^ok" out/tj/js.txt | cut -c1-500 | head -40; echo "$(grep -c '^ok' out/tj/js.txt) ok"
grep -q "ALL PASS" out/tj/js.txt
