#!/usr/bin/env bash
# Equili 构建脚本（通用版）
# 用法：bash build.sh
# 需要：JDK 17+、Android SDK（build-tools 34+、platform android-34+）
set -e

# ---------- 1. 找 JDK ----------
pick_jdk() {
  for c in "$JAVA_HOME" \
           $(dirname "$(dirname "$(readlink -f "$(command -v java 2>/dev/null)" 2>/dev/null)")" 2>/dev/null) \
           "$HOME"/jdk-17* "$HOME"/jdk-2[1-9]* /usr/lib/jvm/*17* /usr/lib/jvm/*2[1-9]* \
           /opt/jdk-17* /opt/jdk-2* /usr/local/opt/openjdk@17; do
    if [ -n "$c" ] && [ -x "$c/bin/javac" ]; then
      echo "$c"
      return 0
    fi
  done
  return 1
}
JAVA_HOME=$(pick_jdk) || {
  echo "找不到 JDK 17+，请安装 JDK 或手动 export JAVA_HOME=/你的/jdk 路径"
  exit 1
}
export JAVA_HOME
export PATH="$JAVA_HOME/bin:$PATH"

# ---------- 2. 找 Android SDK ----------
if [ -z "$ANDROID_SDK_ROOT" ] && [ -z "$ANDROID_HOME" ]; then
  for c in "$HOME/android-sdk" "$HOME/Android/Sdk" "$HOME/Library/Android/sdk" /usr/lib/android-sdk; do
    [ -d "$c" ] && ANDROID_SDK_ROOT="$c" && break
  done
fi
SDK="${ANDROID_SDK_ROOT:-$ANDROID_HOME}"
if [ -z "$SDK" ] || [ ! -d "$SDK" ]; then
  echo "找不到 Android SDK，请 export ANDROID_SDK_ROOT=/你的/sdk 路径"
  exit 1
fi

# 取版本最高的 build-tools 和 platform
BT=$(ls -d "$SDK"/build-tools/* 2>/dev/null | sort -V | tail -1)
AJAR=$(ls "$SDK"/platforms/android-*/android.jar 2>/dev/null | sort -V | tail -1)
if [ -z "$BT" ] || [ -z "$AJAR" ]; then
  echo "SDK 里缺少 build-tools 或 platforms，请用 sdkmanager 安装"
  exit 1
fi
echo "JDK: $JAVA_HOME"
echo "SDK: $SDK"
echo "build-tools: $BT"
echo "android.jar: $AJAR"

# ---------- 3. 版本号（从清单读，输出名跟着变） ----------
VNAME=$(grep -o 'android:versionName="[^"]*"' AndroidManifest.xml | head -1 | cut -d'"' -f2)
OUT="Equili_${VNAME}.apk"

rm -rf build && mkdir -p build/gen build/classes build/dex

echo "[1/5] 编译资源"
"$BT/aapt2" compile --dir res -o build/res.zip

echo "[2/5] 链接资源与清单"
"$BT/aapt2" link -o build/base.apk -I "$AJAR" \
  --manifest AndroidManifest.xml \
  --min-sdk-version 21 --target-sdk-version 34 \
  --java build/gen build/res.zip

echo "[3/5] 编译 Java"
javac -source 8 -target 8 -bootclasspath "$AJAR" -encoding UTF-8 \
  -d build/classes $(find src build/gen -name "*.java")

echo "[4/5] dex 转换"
"$BT/d8" --release --min-api 21 --lib "$AJAR" --output build/dex $(find build/classes -name "*.class")

echo "[5/5] 打包 + 对齐 + 签名"
cp build/base.apk build/unaligned.apk
cp build/dex/classes.dex build/classes.dex
(cd build && zip -q unaligned.apk classes.dex)
"$BT/zipalign" -p -f 4 build/unaligned.apk build/aligned.apk

# 没有 keystore 就生成一份（首次构建）
if [ ! -f keystore.jks ]; then
  echo "未找到 keystore.jks，自动生成一份新的签名密钥"
  keytool -genkeypair -keystore keystore.jks -alias anti -keyalg RSA -keysize 2048 \
    -validity 10000 -storepass android -keypass android \
    -dname "CN=Equili, OU=Dev, O=Dev, L=Weining, ST=Guizhou, C=CN" >/dev/null 2>&1
fi

# 签名口令从环境变量读取（不要写进仓库）：EQK_PASS=库口令，EQK_KEYPASS=密钥口令（默认同库口令）
SIGNPASS="${EQK_PASS:-android}"
SIGNKEYPASS="${EQK_KEYPASS:-$SIGNPASS}"
"$BT/apksigner" sign --ks keystore.jks --ks-pass pass:$SIGNPASS --key-pass pass:$SIGNKEYPASS \
  --out "$OUT" build/aligned.apk

echo "构建完成：$OUT"
