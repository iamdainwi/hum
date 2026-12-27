#!/bin/bash
# Builds and signs Hum. Needs a JDK, aapt2, dalvik-exchange, zipalign and apksigner (all in Ubuntu's archive),
# and android.jar files for Android 15, 14 and 12. Android Studio keeps them in its SDK's platforms folder; PLATFORMS points anywhere else.
set -e; cd "$(dirname "$0")"; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
P=${PLATFORMS:-${ANDROID_HOME:-$HOME/Android/Sdk}/platforms}; SDK_JAR=$P/android-35/android.jar; LINK_JAR=$P/android-34/android.jar; MIN_JAR=$P/android-31/android.jar
V=$(sed -n 's/.*versionName="\([^"]*\)".*/\1/p' app/src/main/AndroidManifest.xml); O=out/apk; rm -rf $O; mkdir -p $O/gen $O/cls $O/min
aapt2 compile --dir app/src/main/res -o $O/res.zip
aapt2 link -o $O/base.apk -I $LINK_JAR --manifest app/src/main/AndroidManifest.xml --min-sdk-version 31 --target-sdk-version 35 --java $O/gen -A app/src/main/assets $O/res.zip
SRC=$(find $O/gen app/src/main/java -name '*.java'); NEWER=$(find app/src/main/java -name Newer.java)
# Compiling against the oldest supported Android first proves that no newer call is used outside Newer.java, which checks the version itself.
javac -encoding UTF-8 -Xlint:-options -nowarn -source 8 -target 8 -bootclasspath $SDK_JAR -d $O/min $NEWER
javac -encoding UTF-8 -Xlint:-options -Werror -nowarn -source 8 -target 8 -bootclasspath $MIN_JAR -cp $O/min -d $O/min ${SRC//$NEWER/}
javac -encoding UTF-8 -Xlint:-options -nowarn -source 8 -target 8 -bootclasspath $SDK_JAR -d $O/cls $SRC 2>&1 | grep -v '^Note' || true
dalvik-exchange --dex --min-sdk-version=26 --output=$O/classes.dex $O/cls
(cd $O && zip -q -X base.apk classes.dex); zipalign -f 4 $O/base.apk $O/aligned.apk
if [ ! -f key/hum.p12 ]; then mkdir -p key; python3 -c "import secrets;print(secrets.token_hex(16),end='')" > key/password.txt
  keytool -genkeypair -storetype PKCS12 -keystore key/hum.p12 -alias hum -keyalg RSA -keysize 3072 -validity 10950 -dname "CN=Hum" -storepass:file key/password.txt; fi
apksigner sign --ks key/hum.p12 --ks-key-alias hum --ks-pass file:key/password.txt --v1-signing-enabled false --v2-signing-enabled true --v3-signing-enabled true --v4-signing-enabled false --min-sdk-version 31 --out Hum-$V.apk $O/aligned.apk
echo "built Hum-$V.apk, $(stat -c %s Hum-$V.apk) bytes"
