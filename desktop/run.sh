#!/bin/bash
# Runs the real, compiled player on a desktop stand-in for Android. "run.sh" runs the behaviour tests; "run.sh Pictures out" draws the screens.
# Needs a JDK, aapt2 and android.jar files for Android 15 and 14, found the same way as in build.sh.
set -e; cd "$(dirname "$0")/.."; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
P=${PLATFORMS:-${ANDROID_HOME:-$HOME/Android/Sdk}/platforms}; SDK_JAR=$P/android-35/android.jar; LINK_JAR=$P/android-34/android.jar; O=${OUT:-out/desktop}; APP=${APP:-app}; rm -rf $O; mkdir -p $O/src $O/stand $O/app $O/gen
cat desktop/view.bundle desktop/rest.bundle desktop/music.bundle | awk -v o=$O/src '/^\/\/\/\/ /{f=o"/"$2; d=f; sub("/[^/]*$","",d); system("mkdir -p " d); next} {print > f}'
javac -encoding UTF-8 -nowarn --release 21 -d $O/stand $(find $O/src -name '*.java') 2>&1 | grep -v '^Note' || true
aapt2 compile --dir $APP/src/main/res -o $O/res.zip
aapt2 link -o $O/base.apk -I $LINK_JAR --manifest $APP/src/main/AndroidManifest.xml --min-sdk-version 31 --target-sdk-version 35 --java $O/gen $O/res.zip
# The app itself is compiled against the real Android 15 jar, so a call that Android doesn't have cannot slip through.
javac -encoding UTF-8 -nowarn -source 8 -target 8 -bootclasspath $SDK_JAR -d $O/app $(find $O/gen $APP/src/main/java -name '*.java') 2>&1 | grep -v -E '^Note|warning' || true
javac -encoding UTF-8 -nowarn -d $O/app -cp $O/stand:$O/app desktop/*.java
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -Djava.awt.headless=true -Xshare:auto -cp $O/stand:$O/app:$SDK_JAR ${1:-Scenarios} $APP/src/main/res "${@:2}"
