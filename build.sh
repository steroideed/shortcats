set -e
cd "$(dirname "$0")"

J=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
SDK_DIR=${SDK:-${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}}

D8=$(command -v d8 || true)
if [ -z "$D8" ] && [ -n "$SDK_DIR" ]; then
  D8=$(ls -d "$SDK_DIR"/build-tools/*/d8 2>/dev/null | sort -V | tail -n 1 || true)
fi
DX=$(command -v dx || command -v dalvik-exchange || true)
[ -z "$DX" ] && [ -x /usr/lib/android-sdk/build-tools/debian/dx ] && DX=/usr/lib/android-sdk/build-tools/debian/dx
if [ -z "$D8" ] && [ -z "$DX" ]; then echo "need d8 (Android SDK build-tools) or dx" >&2; exit 1; fi

rm -rf out
mkdir -p out/cls out/shrunk

javac -nowarn -encoding UTF-8 -source 8 -target 8 -bootclasspath "$J" -sourcepath lib/bc:lib/zxing -d out/cls src/app/shortcats/*.java 2>&1 | grep -v -E "JAVA_TOOL|^Note:|warning" || true
test -f out/cls/app/shortcats/MainActivity.class
(cd out/cls && jar cf ../in.jar .)

cat > out/pg.cfg <<PG
-injars in.jar
-outjars shrunk.jar
-libraryjars $J
-dontoptimize
-dontobfuscate
-dontwarn **
-keep class app.shortcats.** { *; }
-keepclassmembers enum * { public static **[] values(); public static ** valueOf(java.lang.String); }
PG
(cd out && proguard @pg.cfg 2>&1 | grep -i -E "error|exception" || true)
test -f out/shrunk.jar
(cd out/shrunk && unzip -q ../shrunk.jar)

if [ -n "$D8" ]; then
  mkdir -p out/dex
  "$D8" --release --min-api 24 --lib "$J" --output out/dex out/shrunk.jar
  cp out/dex/classes.dex out/classes.dex
else
  "$DX" --dex --output=out/classes.dex out/shrunk
fi
test -f out/classes.dex

aapt package -f -M AndroidManifest.xml -S res -0 arsc -I "$J" -F out/base.apk
(cd out && aapt add base.apk classes.dex >/dev/null && zipalign -f 4 base.apk aligned.apk)

if [ -n "$UNSIGNED" ]; then
  cp out/aligned.apk out/Shortcats-unsigned.apk
  echo "out/Shortcats-unsigned.apk"
  exit 0
fi

[ -f debug.jks ] || keytool -genkeypair -keystore debug.jks -storepass android -keypass android -alias k -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Shortcats"
apksigner sign --ks debug.jks --ks-pass pass:android --out Shortcats.apk out/aligned.apk
echo "Shortcats.apk"
