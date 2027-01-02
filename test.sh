#!/bin/bash
# Runs the checks on the app's rules. Run build.sh first.
set -e
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
export PATH="/usr/lib/jvm/java-21-openjdk-amd64/bin:$PATH"
CP=/usr/share/java/com.android.json.jar
mkdir -p out/t
javac -nowarn -d out/t -cp $CP src/com/rog/lootalerts/Books.java src/com/rog/lootalerts/Bonus.java src/com/rog/lootalerts/Bounty.java src/com/rog/lootalerts/Crew.java src/com/rog/lootalerts/Core.java src/com/rog/lootalerts/Trainer.java src/com/rog/lootalerts/Builder.java src/com/rog/lootalerts/Lang.java src/com/rog/lootalerts/Pt.java test/T.java
java -cp out/t:$CP com.rog.lootalerts.T | tee out/test.txt
grep -q "ALL PASS" out/test.txt
