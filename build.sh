#!/data/data/com.termux/files/usr/bin/bash
# 小安卓构建器：./build.sh <app 目录>
# 流程 javac → aapt2 → d8 → 塞 dex → zipalign → apksigner
set -e

APP="${1:-apps/finder}"
[ -f "$APP/AndroidManifest.xml" ] || { echo "用法: ./build.sh apps/<名称>"; exit 1; }

# android.jar：优先环境变量，其次常见位置
AJ="${ANDROID_JAR:-$HOME/dhterm/libs/android.jar}"
[ -f "$AJ" ] || AJ="$PREFIX/share/java/android.jar"
[ -f "$AJ" ] || { echo "❌ 找不到 android.jar，请设置 ANDROID_JAR=/path/to/android.jar"; exit 1; }

OUT="$APP/$(basename "$APP").apk"
B="build/$(basename "$APP")"

# 首次构建自动生成调试密钥（不入库）
if [ ! -f debug.keystore ]; then
  keytool -genkeypair -keystore debug.keystore -alias debug -keyalg RSA -keysize 2048 \
    -validity 10000 -storepass android -keypass android \
    -dname "CN=SmallAndroid, O=NormalWang, C=CN" >/dev/null 2>&1
  echo "🔑 已生成 debug.keystore"
fi

rm -rf "$B" && mkdir -p "$B/classes"

# 1. 编译 Java（JDK 9+ 不支持 -bootclasspath，用 classpath）
javac -nowarn -source 8 -target 8 -classpath "$AJ" -d "$B/classes" \
  $(find "$APP/src" -name '*.java')

# 2. 打包清单与资源（targetSdk 必须显式给，否则 Android 12+ 拒跑）
aapt2 link -o "$B/base.apk" --manifest "$APP/AndroidManifest.xml" -I "$AJ" \
  --min-sdk-version 21 --target-sdk-version 34

# 3. 编 dex
d8 --lib "$AJ" --min-api 21 --output "$B" $(find "$B/classes" -name '*.class')

# 4. 合并 dex（Termux 没有 zip，用 python）
B="$B" python3 - <<'PY'
import os, shutil, zipfile
b = os.environ['B']
shutil.copy(f'{b}/base.apk', f'{b}/unsigned.apk')
with zipfile.ZipFile(f'{b}/unsigned.apk', 'a', zipfile.ZIP_DEFLATED) as z:
    z.write(f'{b}/classes.dex', 'classes.dex')
PY

# 5. 对齐 + 签名
zipalign -f 4 "$B/unsigned.apk" "$B/aligned.apk"
apksigner sign --ks debug.keystore --ks-pass pass:android --key-pass pass:android \
  --out "$OUT" "$B/aligned.apk"
echo "✅ $OUT ($(stat -c%s "$OUT") 字节)"
