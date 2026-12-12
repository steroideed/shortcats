set -e
cd "$(dirname "$0")/.."
rm -rf /tmp/t && mkdir -p /tmp/t
FILES="Codec Engine Flow Res Pipe Info Extra Qr QrKit Order IconSet IconData Palette ScanMath CrashText Vault RunGate Cat Drafts"
[ -f src/app/shortcats/Acts.java ] && FILES="$FILES Acts"
[ -f src/app/shortcats/Swipe.java ] && FILES="$FILES Swipe"
SRC=""; for f in $FILES; do SRC="$SRC src/app/shortcats/$f.java"; done
SP=""
if [ -n "$LIBSRC" ]; then SP="-sourcepath $LIBSRC"; elif [ -d lib/bc ]; then SP="-sourcepath lib/bc:lib/zxing"; fi
javac -nowarn -encoding UTF-8 -cp /usr/share/java/json-android.jar $SP -d /tmp/t $SRC tests/*.java 2>&1 | grep -v -E "JAVA_TOOL|^Note:" || true
test -f /tmp/t/app/shortcats/CoreTest.class
SUM=""
for c in CoreTest PipeTest FlowTest SwipeTest OrderTest ToolsTest MoreToolsTest SettingsTest HashTest PwTest QrTest ScanTest VaultTest CrashTest AesRoundsTest RunGateTest ListIconTest DraftTest WiringTest; do
  if [ -f tests/$c.java ]; then
    r=$(java -cp /tmp/t:/usr/share/java/json-android.jar app.shortcats.$c 2>&1 | grep -v JAVA_TOOL | tail -1)
    case "$r" in *" 0 failed") ;; *) echo "$c: $r"; exit 1;; esac
    SUM="$SUM $c $(echo $r | sed 's/ passed, 0 failed//'),"
  fi
done
UNSIGNED=1 bash build.sh >/tmp/build.log 2>&1 || { tail -20 /tmp/build.log; exit 1; }
for c in CoreTest PipeTest FlowTest SwipeTest OrderTest ToolsTest MoreToolsTest SettingsTest HashTest PwTest QrTest ScanTest VaultTest CrashTest AesRoundsTest RunGateTest ListIconTest DraftTest WiringTest; do
  if [ -f tests/$c.java ]; then
    r=$(java -cp out/shrunk:/tmp/t:/usr/share/java/json-android.jar app.shortcats.$c 2>&1 | grep -v JAVA_TOOL | tail -1)
    case "$r" in *" 0 failed") ;; *) echo "shrunk $c: $r"; exit 1;; esac
  fi
done
echo "$SUM build OK"
