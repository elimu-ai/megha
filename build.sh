#!/bin/sh
set -e
JAR=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf build && mkdir -p build/classes
javac -nowarn -source 8 -target 8 -classpath $JAR -d build/classes src/ai/elimu/megha/*.java
dalvik-exchange --dex --min-sdk-version=26 --output=build/classes.dex build/classes
aapt package -f -M AndroidManifest.xml -S res -A assets -I $JAR -0 ogg -F build/unaligned.apk
(cd build && aapt add unaligned.apk classes.dex >/dev/null)
zipalign -f -p 4 build/unaligned.apk build/aligned.apk
[ -f debug.keystore ] || keytool -genkeypair -keystore debug.keystore -storepass android -keypass android -alias debug -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=elimu.ai debug"
apksigner sign --ks debug.keystore --ks-pass pass:android --out build/megha-0.4.apk build/aligned.apk
apksigner verify --verbose build/megha-0.4.apk | head -5
