#!/usr/bin/env bash
set -e

BASE_DIR="${MCNDK_HOME:-/storage/emulated/0/MC-NDK}"
TOOL_DIR="$BASE_DIR/toolchains"
ENV_DIR="$BASE_DIR/environments"
OUT_DIR="$BASE_DIR/output"
mkdir -p "$TOOL_DIR" "$ENV_DIR" "$OUT_DIR"

# 1. Verify /storage/emulated/0 access (Termux fallback if available)
probe="/storage/emulated/0/.mcndk_probe"
if [ ! -d "/storage/emulated/0" ] || ! ( : > "$probe" ) 2>/dev/null; then
  if command -v termux-setup-storage >/dev/null 2>&1; then
    echo "[*] Requesting Termux storage permission..."
    termux-setup-storage
    sleep 3
  fi
fi
rm -f "$probe" 2>/dev/null || true

# 2. Enforce matched JRE + JDK version (URL or local .zip)
read -r -p "Enter matching Java version (8, 11, 17, 21, 25): " JAVA_VER
read -r -p "JRE $JAVA_VER (URL or /storage/emulated/0/.../*.zip): " JRE_SRC
read -r -p "JDK $JAVA_VER (URL or /storage/emulated/0/.../*.zip): " JDK_SRC

if [[ "$JRE_SRC" != *"$JAVA_VER"* || "$JDK_SRC" != *"$JAVA_VER"* ]]; then
  echo "[!] Version mismatch: both JRE and JDK must match Java $JAVA_VER."
  exit 1
fi

unpack_src() {
  local src="$1" dest="$2"
  rm -rf "$dest" && mkdir -p "$dest"
  if [[ "$src" == http://* || "$src" == https://* ]]; then
    wget -q --show-progress "$src" -O "$dest/pkg.archive"
    src="$dest/pkg.archive"
  fi
  if [[ "$src" == *.zip ]]; then
    unzip -q -o "$src" -d "$dest"
  else
    tar -xf "$src" -C "$dest"
  fi
  rm -f "$dest/pkg.archive"
}

unpack_src "$JRE_SRC" "$TOOL_DIR/jre-$JAVA_VER"
unpack_src "$JDK_SRC" "$TOOL_DIR/jdk-$JAVA_VER"

REAL_JRE="$(find "$TOOL_DIR/jre-$JAVA_VER" -type f -path '*/bin/java' | head -n 1 | xargs -r dirname | xargs -r dirname)"
REAL_JDK="$(find "$TOOL_DIR/jdk-$JAVA_VER" -type f -path '*/bin/javac' | head -n 1 | xargs -r dirname | xargs -r dirname)"
export JRE_HOME="${REAL_JRE:-$TOOL_DIR/jre-$JAVA_VER}"
export JAVA_HOME="${REAL_JDK:-$TOOL_DIR/jdk-$JAVA_VER}"
export PATH="$JAVA_HOME/bin:$JRE_HOME/bin:$PATH"

# 3. Signal MainActivity.kt to switch to the JRE Boot tab + ASCII banner
echo "MCNDK_JRE_BOOT_READY"
cat << "EOF"
  __  __  ____ _   _ ____  _  __
 |  \/  |/ ___| \ | |  _ \| |/ /
 | |\/| | |   |  \| | | | | ' /
 | |  | | |___| |\  | |_| | . \
 |_|  |_|\____|_| \_|____/|_|\_\
EOF
echo "Matched Pair Active: Java $JAVA_VER"

# 4. Require a mod .zip and compile into output/<ModName>.jar
read -r -p "Path to mod .zip (mandatory): " MOD_ZIP
if [[ "$MOD_ZIP" != *.zip ]] || [ ! -f "$MOD_ZIP" ]; then
  echo "[!] A valid .zip file is mandatory."
  exit 1
fi

MOD_NAME="$(basename "$MOD_ZIP" .zip)"
WORK_DIR="$ENV_DIR/work_${MOD_NAME}"
rm -rf "$WORK_DIR" && mkdir -p "$WORK_DIR"
unzip -q -o "$MOD_ZIP" -d "$WORK_DIR"

cd "$WORK_DIR"
if [ -f "./gradlew" ]; then
  chmod +x ./gradlew
  ./gradlew build
else
  gradle build
fi

BUILT_JAR="$(find "$WORK_DIR/build/libs" -maxdepth 1 -name '*.jar' ! -name '*-sources.jar' ! -name '*-dev.jar' | head -n 1)"
if [ -n "$BUILT_JAR" ]; then
  cp "$BUILT_JAR" "$OUT_DIR/${MOD_NAME}.jar"
  echo "[OK] Compiled to: $OUT_DIR/${MOD_NAME}.jar"
else
  echo "[!] No distributable .jar found in build/libs."
  exit 1
fi
