#!/bin/bash
# Runs the checks on the app's rules. Run build.sh first.
set -e
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
CP=/usr/share/java/com.android.json.jar
mkdir -p out/t
javac -nowarn -d out/t -cp $CP src/com/rog/lootalerts/Core.java test/T.java
java -cp out/t:$CP com.rog.lootalerts.T | tee out/test.txt
grep -q "ALL PASS" out/test.txt
