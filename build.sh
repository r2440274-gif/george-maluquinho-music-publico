#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
SDK="${ANDROID_HOME:-/home/daytona/android-sdk}"
BT="$SDK/build-tools/35.0.0"
JAR="$SDK/platforms/android-35/android.jar"
rm -rf build
mkdir -p build/classes build/dex
"$BT/aapt" package -f -M AndroidManifest.xml -S res -I "$JAR" -F build/base.apk
javac --release 8 -encoding UTF-8 -classpath "$JAR" -d build/classes $(find src -name '*.java' -print)
"$BT/d8" --min-api 23 --lib "$JAR" --output build/dex $(find build/classes -name '*.class' -print)
cp build/base.apk build/unsigned.apk
(cd build/dex && zip -q -u ../unsigned.apk classes.dex)
"$BT/zipalign" -f -p 4 build/unsigned.apk build/aligned.apk
KEY="${HOME}/.android/george-maluquinho-music-debug.keystore"
if [ ! -f "$KEY" ]; then mkdir -p "$(dirname "$KEY")"; keytool -genkeypair -keystore "$KEY" -storepass android -keypass android -alias androiddebugkey -dname 'CN=Android Debug,O=Android,C=US' -keyalg RSA -keysize 2048 -validity 10000 >/dev/null 2>&1; fi
"$BT/apksigner" sign --ks "$KEY" --ks-key-alias androiddebugkey --ks-pass pass:android --key-pass pass:android --out George-Maluquinho-Music-debug.apk build/aligned.apk
"$BT/apksigner" verify --verbose George-Maluquinho-Music-debug.apk
"$BT/zipalign" -c 4 George-Maluquinho-Music-debug.apk
