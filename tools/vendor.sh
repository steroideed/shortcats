set -e
cd "$(dirname "$0")/.."
BC=${BC:?path to bc-java core/src/main}
ZX=${ZX:?path to zxing core/src/main/java}
OV=$BC/jdk1.5
MAIN=$BC/java
rm -rf /tmp/vend && mkdir -p /tmp/vend
FILES=$(ls src/app/shortcats/*.java)
javac -nowarn -encoding UTF-8 -source 8 -target 8 -bootclasspath /usr/lib/android-sdk/platforms/android-23/android.jar -sourcepath $OV:$MAIN:$ZX -d /tmp/vend $FILES 2>&1 | grep -v -E "JAVA_TOOL|^Note:|warning" || true
rm -rf lib/bc lib/zxing && mkdir -p lib/bc lib/zxing
(cd /tmp/vend && find org com -name '*.class') | sed 's/\$.*//; s/\.class$//' | sort -u | while read c; do
  case "$c" in
    com/google/zxing/*) mkdir -p lib/zxing/$(dirname $c); cp "$ZX/$c.java" lib/zxing/$c.java ;;
    org/bouncycastle/*)
      if [ -f "$OV/$c.java" ]; then src="$OV/$c.java"; else src="$MAIN/$c.java"; fi
      mkdir -p lib/bc/$(dirname $c)
      cp "$src" lib/bc/$c.java ;;
  esac
done
cp "$(dirname $MAIN)/../../LICENSE.md" lib/bc-LICENSE.md 
cp "$ZX/../../../../LICENSE" lib/zxing-LICENSE.txt
echo "bc $(find lib/bc -name '*.java' | wc -l), zxing $(find lib/zxing -name '*.java' | wc -l)"
