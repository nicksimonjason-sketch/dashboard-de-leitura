#!/bin/sh
# Compila o APK sem Gradle. Precisa de: aapt2, zipalign, apksigner, javac,
# ANDROID_JAR (android.jar) e R8_JAR (r8.jar).
set -e
cd "$(dirname "$0")"
OUT=${OUT:-build}; rm -rf "$OUT"; mkdir -p "$OUT/classes" "$OUT/dex"
M=app/src/main
sed 's/<manifest /<manifest package="br.com.salomao.dashboardleitura" /' $M/AndroidManifest.xml > "$OUT/AndroidManifest.xml"
aapt2 compile --dir $M/res -o "$OUT/res.zip"
aapt2 link -A $M/assets -o "$OUT/base.apk" -I "$ANDROID_JAR" --manifest "$OUT/AndroidManifest.xml" \
  --min-sdk-version 24 --target-sdk-version 34 --version-code 7 --version-name 1.6 "$OUT/res.zip"
javac -nowarn -encoding UTF-8 --release 8 -cp "$ANDROID_JAR" -d "$OUT/classes" $M/java/br/com/salomao/dashboardleitura/*.java
java -cp "$R8_JAR" com.android.tools.r8.D8 --release --min-api 24 --lib "$ANDROID_JAR" --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')
(cd "$OUT/dex" && zip -q ../base.apk classes.dex)
zipalign -f 4 "$OUT/base.apk" "$OUT/aligned.apk"
apksigner sign --ks "${KEYSTORE:-chave.keystore}" --ks-pass pass:android --out "$OUT/DashboardLeitura-1.6.apk" "$OUT/aligned.apk"
apksigner verify "$OUT/DashboardLeitura-1.6.apk"
echo "OK: $OUT/DashboardLeitura-1.6.apk"
