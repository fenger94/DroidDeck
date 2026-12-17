#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
sdk=${ANDROID_HOME:-${ANDROID_SDK_ROOT:?Set ANDROID_HOME to your Android SDK}}
bt="$sdk/build-tools/35.0.0"
jar="$sdk/platforms/android-35/android.jar"
mkdir -p build/classes
java -m jdk.compiler/com.sun.tools.javac.Main -source 8 -target 8 -Xlint:-options -encoding UTF-8 -bootclasspath "$jar:$bt/core-lambda-stubs.jar" -d build/classes MainActivity.java
"$bt/d8" --lib "$jar" --min-api 26 --output build build/classes/dev/fenger94/odinkeys/MainActivity.class
"$bt/aapt2" link -I "$jar" --manifest AndroidManifest.xml -o build/base.apk
(cd build && zip -q base.apk classes.dex)
"$bt/zipalign" -f 4 build/base.apk build/aligned.apk
if [[ ! -f build/debug.p12 ]]; then
    keytool -genkeypair -keystore build/debug.p12 -storetype PKCS12 -storepass android \
        -alias debug -keyalg RSA -keysize 2048 -validity 3650 -dname "CN=Odin Keys Debug"
fi
"$bt/apksigner" sign --ks build/debug.p12 --ks-pass pass:android --out build/OdinKeys.apk build/aligned.apk
"$bt/apksigner" verify --verbose build/OdinKeys.apk
