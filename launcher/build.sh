#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
# Reproducible input versions. Tools are not distributed with this project.
TOOLDIR="$PWD/toolchain"
PLATFORM="${ANDROID_JAR:-$TOOLDIR/platforms/android-10/android.jar}"
TOOLS="${ANDROID_BUILD_TOOLS:-$TOOLDIR/build-tools/android-15}"
ECJ="${ECJ_JAR:-$TOOLDIR/ecj.jar}"
[[ -f "$PLATFORM" && -x "$TOOLS/aapt" && -f "$ECJ" ]] || {
  echo "Need API 29 android.jar, API 35.0.0 Linux build-tools and ECJ 3.39.0; see README.md"; exit 1; }
mkdir -p build/classes build/dex
rm -rf build/classes build/dex
mkdir -p build/classes build/dex
java -jar "$ECJ" -1.8 -encoding UTF-8 -proc:none -bootclasspath "$PLATFORM" -classpath "$PLATFORM" -d build/classes $(find src/main/java -name '*.java')
"$TOOLS/d8" --min-api 23 --lib "$PLATFORM" --output build/dex $(find build/classes -name '*.class')
"$TOOLS/aapt" package -f -M AndroidManifest.xml -S src/main/res -A src/main/assets -I "$PLATFORM" -F build/unsigned.apk
(cd build/dex && zip -q -X ../unsigned.apk classes.dex)
"$TOOLS/zipalign" -f 4 build/unsigned.apk build/aligned.apk
KEYSTORE="${DEMO_KEYSTORE:-$PWD/build/demo-signing.jks}"
if [[ ! -f "$KEYSTORE" ]]; then
  keytool -genkeypair -alias scubydrive-demo -keyalg RSA -keysize 2048 -validity 3650     -dname "CN=ScubyDrive Demo" -keystore "$KEYSTORE"     -storepass android -keypass android -noprompt
fi
"$TOOLS/apksigner" sign --ks "$KEYSTORE" --ks-key-alias scubydrive-demo --ks-pass pass:android --key-pass pass:android --out build/ScubyDrive-v0.7.0-bench.apk build/aligned.apk
"$TOOLS/apksigner" verify --verbose --print-certs build/ScubyDrive-v0.7.0-bench.apk > build/signature.txt
"$TOOLS/aapt" dump badging build/ScubyDrive-v0.7.0-bench.apk > build/badging.txt
"$TOOLS/aapt" dump permissions build/ScubyDrive-v0.7.0-bench.apk > build/permissions.txt
"$TOOLS/aapt" dump xmltree build/ScubyDrive-v0.7.0-bench.apk AndroidManifest.xml > build/manifest.txt
sha256sum build/ScubyDrive-v0.7.0-bench.apk > build/SHA256SUMS.txt
echo "Built and statically verified:"
cat build/SHA256SUMS.txt

