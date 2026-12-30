#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
PLAN_FILE="$SCRIPT_DIR/fixtures/synthetic_plan_api29_2000x1200.json"
SYNTHETIC_FLAG="--synthetic"

while [[ $# -gt 0 ]]; do
  case "$1" in
    --plan)
      PLAN_FILE="$2"
      SYNTHETIC_FLAG=""
      shift 2
      ;;
    --synthetic)
      SYNTHETIC_FLAG="--synthetic"
      shift
      ;;
    *)
      echo "Unknown option: $1" >&2
      exit 1
      ;;
  esac
done

SDK_ROOT="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-/opt/android-sdk}}"
[[ -d "$SDK_ROOT" ]] || { echo "Android SDK not found at $SDK_ROOT" >&2; exit 1; }
[[ -f "$PLAN_FILE" ]] || { echo "Plan file not found: $PLAN_FILE" >&2; exit 1; }

BUILD_DIR="$SCRIPT_DIR/build"
GEN_DIR="$BUILD_DIR/generated"
rm -rf "$BUILD_DIR"
mkdir -p "$GEN_DIR/java/com/scubydrive/launcher/config" "$BUILD_DIR/res_compiled" "$BUILD_DIR/classes" "$BUILD_DIR/dex" "$BUILD_DIR/rjava"

# 1. Configure PlanConfig.java and AndroidManifest.xml strictly from launcher-plan.json
python3 "$REPO_ROOT/scripts/configure_launcher_v8.py" "$PLAN_FILE" \
  --manifest-template "$SCRIPT_DIR/src/main/AndroidManifest.template.xml" \
  --out-manifest "$GEN_DIR/AndroidManifest.xml" \
  --out-java "$GEN_DIR/java/com/scubydrive/launcher/config/PlanConfig.java" \
  --out-env "$BUILD_DIR/plan.env" \
  ${SYNTHETIC_FLAG:+$SYNTHETIC_FLAG}

# shellcheck source=/dev/null
source "$BUILD_DIR/plan.env"

# 2. Pick installed build-tools (prefer newest >= 34.0.0) and compileSdk (>= max(targetSdk, 30) for <queries>)
TOOLS="${ANDROID_BUILD_TOOLS:-}"
if [[ -z "$TOOLS" ]]; then
  for cand in "$SDK_ROOT/build-tools/35.0.0" "$SDK_ROOT/build-tools/34.0.0" "$SDK_ROOT/build-tools/33.0.2"; do
    if [[ -x "$cand/aapt2" && -x "$cand/d8" && -x "$cand/zipalign" && -x "$cand/apksigner" ]]; then
      TOOLS="$cand"
      break
    fi
  done
fi
[[ -n "$TOOLS" && -x "$TOOLS/aapt2" ]] || { echo "Compatible build-tools not found under $SDK_ROOT" >&2; exit 1; }

MIN_COMPILE_API="$PLAN_COMPILE_SDK_MIN"
if (( MIN_COMPILE_API < 30 )); then
  MIN_COMPILE_API=30
fi
PLATFORM="${ANDROID_JAR:-}"
if [[ -z "$PLATFORM" ]]; then
  for api in 30 31 32 33 34 35 36 37; do
    if (( api >= MIN_COMPILE_API )) && [[ -f "$SDK_ROOT/platforms/android-$api/android.jar" ]]; then
      PLATFORM="$SDK_ROOT/platforms/android-$api/android.jar"
      COMPILE_API="$api"
      break
    fi
  done
fi
[[ -n "$PLATFORM" && -f "$PLATFORM" ]] || { echo "Installed platform >= API $MIN_COMPILE_API not found under $SDK_ROOT" >&2; exit 1; }

echo "Using build-tools=$TOOLS compileSdk=${COMPILE_API:-custom} minSdk=$PLAN_MIN_SDK targetSdk=$PLAN_TARGET_SDK"

# 3. Verify zero WebView / forbidden APIs in V8 source
if grep -rnE 'android\.webkit\.WebView|SYSTEM_ALERT_WINDOW|BOOT_COMPLETED|VehicleHal|canbus|obd' "$SCRIPT_DIR/src/main/java" "$GEN_DIR/AndroidManifest.xml"; then
  echo "ERROR: Forbidden component or WebView reference detected in V8 launcher!" >&2
  exit 1
fi

# 4. Compile resources with aapt2 & generate R.java
"$TOOLS/aapt2" compile --dir "$SCRIPT_DIR/src/main/res" -o "$BUILD_DIR/res_compiled.zip"
"$TOOLS/aapt2" link \
  -o "$BUILD_DIR/unsigned.apk" \
  -I "$PLATFORM" \
  -A "$SCRIPT_DIR/src/main/assets" \
  --manifest "$GEN_DIR/AndroidManifest.xml" \
  --java "$BUILD_DIR/rjava" \
  --min-sdk-version "$PLAN_MIN_SDK" \
  --target-sdk-version "$PLAN_TARGET_SDK" \
  "$BUILD_DIR/res_compiled.zip"

# 5. Compile pure Java 8 sources (zero third-party runtime dependencies, zero .so native libs)
mapfile -t JAVA_FILES < <(find "$SCRIPT_DIR/src/main/java" "$GEN_DIR/java" "$BUILD_DIR/rjava" -name '*.java' | sort)
javac --release 8 -encoding UTF-8 -Xlint:deprecation -classpath "$PLATFORM" -d "$BUILD_DIR/classes" "${JAVA_FILES[@]}"

# 6. DEX with d8 targeting plan minSdk
mapfile -t CLASS_FILES < <(find "$BUILD_DIR/classes" -name '*.class' | sort)
"$TOOLS/d8" --min-api "$PLAN_MIN_SDK" --lib "$PLATFORM" --output "$BUILD_DIR/dex" "${CLASS_FILES[@]}"

# 7. Package classes.dex, zipalign, and sign (ephemeral demo key never committed to Git)
(cd "$BUILD_DIR/dex" && zip -q -X "$BUILD_DIR/unsigned.apk" classes.dex)
"$TOOLS/zipalign" -f -p 4 "$BUILD_DIR/unsigned.apk" "$BUILD_DIR/aligned.apk"

KEYSTORE="${DEMO_KEYSTORE:-$BUILD_DIR/v8-demo-signing.jks}"
if [[ ! -f "$KEYSTORE" ]]; then
  keytool -genkeypair -alias scubydrive-v8-bench -keyalg RSA -keysize 2048 -validity 3650 \
    -dname "CN=ScubyDrive V8 Bench Demo" -keystore "$KEYSTORE" \
    -storepass android -keypass android -noprompt
fi

OUT_APK="$BUILD_DIR/ScubyDrive-v0.8.0-bench.apk"
"$TOOLS/apksigner" sign \
  --ks "$KEYSTORE" --ks-key-alias scubydrive-v8-bench \
  --ks-pass pass:android --key-pass pass:android \
  --out "$OUT_APK" "$BUILD_DIR/aligned.apk"

# 8. Static verification reports
"$TOOLS/apksigner" verify --verbose --print-certs "$OUT_APK" > "$BUILD_DIR/signature.txt"
"$TOOLS/aapt2" dump badging "$OUT_APK" > "$BUILD_DIR/badging.txt"
"$TOOLS/aapt2" dump permissions "$OUT_APK" > "$BUILD_DIR/permissions.txt"
"$TOOLS/aapt2" dump xmltree "$OUT_APK" --file AndroidManifest.xml > "$BUILD_DIR/manifest.txt"
(cd "$BUILD_DIR" && sha256sum "ScubyDrive-v0.8.0-bench.apk" > "SHA256SUMS.txt")

# 9. Hard verification assertions
grep -F "package: name='com.scubydrive.launcher'" "$BUILD_DIR/badging.txt"
grep -F "versionName='0.8.0-bench'" "$BUILD_DIR/badging.txt"
grep -Eq "^(minS|s)dkVersion:'$PLAN_MIN_SDK'$" "$BUILD_DIR/badging.txt"
grep -F "targetSdkVersion:'$PLAN_TARGET_SDK'" "$BUILD_DIR/badging.txt"
for font in GoogleSans-Regular.ttf GoogleSans-Medium.ttf GoogleSans-Bold.ttf; do
  unzip -l "$OUT_APK" | grep -q "assets/fonts/$font" || { echo "ERROR: Missing $font inside APK!" >&2; exit 1; }
done
if grep -Eq 'native-code:' "$BUILD_DIR/badging.txt"; then
  echo "ERROR: Unexpected native .so library in pure Java APK!" >&2; exit 1
fi
# Tire values, Bluetooth list, network icon and call buttons; READ_LOGS and ANSWER_PHONE_CALLS need an adb grant.
if grep -E 'uses-permission' "$BUILD_DIR/permissions.txt" | grep -Evq "name='android\.permission\.(READ_LOGS|BLUETOOTH|BLUETOOTH_ADMIN|ACCESS_FINE_LOCATION|ACCESS_NETWORK_STATE|ACCESS_WIFI_STATE|ANSWER_PHONE_CALLS)'"; then
  echo "ERROR: Unexpected requested permission!" >&2; cat "$BUILD_DIR/permissions.txt" >&2; exit 1
fi
if grep -Eq 'BOOT_COMPLETED|E: receiver|E: provider|SYSTEM_ALERT_WINDOW' "$BUILD_DIR/manifest.txt"; then
  echo "ERROR: Forbidden background component found in manifest!" >&2; exit 1
fi
# Two services allowed: the CarPlay/Android Auto notification listener and the call box shrinker.
if [[ "$(grep -c 'E: service' "$BUILD_DIR/manifest.txt")" != 2 ]] \
  || ! grep -q 'android.permission.BIND_ACCESSIBILITY_SERVICE' "$BUILD_DIR/manifest.txt" \
  || ! grep -q 'android.permission.BIND_NOTIFICATION_LISTENER_SERVICE' "$BUILD_DIR/manifest.txt"; then
  echo "ERROR: Unexpected service in manifest!" >&2; exit 1
fi

echo "SUCCESS: Built and statically verified ScubyDrive V8 Native Bench APK:"
ls -lh "$OUT_APK"
cat "$BUILD_DIR/SHA256SUMS.txt"
