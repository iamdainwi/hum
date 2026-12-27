#!/bin/bash
# Runs the tests for the player's rules (names, library, queue, playback, playlists). Needs a JDK and JUnit 4.
set -e; cd "$(dirname "$0")"; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
J=/usr/share/java; CP=$J/junit4.jar:$J/hamcrest-core.jar:$J/hamcrest.jar; S=${CODE:-app/src/main/java/in/dainwi/hum}; O=out/unit
rm -rf $O; mkdir -p $O; RULES=""; for f in Song Group Tidy Times Name Shelf Library Queue Playback Playlists Renamed Pull; do [ -f $S/$f.java ] && RULES="$RULES $S/$f.java"; done
javac -encoding UTF-8 -nowarn -d $O -cp $CP $RULES app/src/test/java/in/dainwi/hum/*.java
java -cp $O:$CP org.junit.runner.JUnitCore $(cd app/src/test/java && ls in/dainwi/hum/*Test.java | sed 's/\.java//; s#/#.#g')
