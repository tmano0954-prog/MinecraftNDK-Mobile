#!/usr/bin/env bash
set -e

BASE_DIR="${MCNDK_HOME:-/storage/emulated/0/MC-NDK}"
GRADLE_DIR="$BASE_DIR/toolchains/gradle"
ENV_DIR="$BASE_DIR/environments"
OUT_DIR="$BASE_DIR/output"
REPO_FILE="$(cd "$(dirname "$0")/.." && pwd)/repo.json"

mkdir -p "$GRADLE_DIR" "$ENV_DIR" "$OUT_DIR"

usage() {
  cat << "EOF"
Commands:
  @/: install -gradle repo [version]     Download & unpack Gradle into toolchains/gradle
  @/: install -env <loader> [zip|url]    Install Forge, Fabric, NeoForge, or Legacy Fabric kit
  @/: status                             Show workspace & output paths
EOF
}

case "${1:-}" in
  "install")
    case "${2:-}" in
      "-gradle")
        if [ "${3:-}" = "repo" ]; then
          ver="${4:-8.14.3}"
          url="https://services.gradle.org/distributions/gradle-${ver}-bin.zip"
          archive="$GRADLE_DIR/gradle-${ver}-bin.zip"
          echo "[*] Fetching Gradle ${ver}..."
          wget -q --show-progress "$url" -O "$archive"
          unzip -q -o "$archive" -d "$GRADLE_DIR"
          rm -f "$archive"
          echo "[OK] Installed to $GRADLE_DIR/gradle-${ver}"
        else
          usage
          exit 1
        fi
        ;;
      "-env")
        loader="${3:-}"
        src="${4:-}"
        if [ -z "$loader" ]; then
          usage
          exit 1
        fi
        dest="$ENV_DIR/$loader"
        mkdir -p "$dest"
        if [[ "$src" == http://* || "$src" == https://* ]]; then
          echo "[*] Downloading $loader kit..."
          wget -q --show-progress "$src" -O "$dest/kit.zip"
          unzip -q -o "$dest/kit.zip" -d "$dest"
          rm -f "$dest/kit.zip"
        elif [ -n "$src" ] && [ -f "$src" ]; then
          echo "[*] Unpacking local $loader kit..."
          unzip -q -o "$src" -d "$dest"
        else
          echo "[!] Provide a local .zip path or URL for $loader."
          exit 1
        fi
        echo "[OK] Environment ready at $dest"
        ;;
      *)
        usage
        exit 1
        ;;
    esac
    ;;
  "status")
    echo "Base:    $BASE_DIR"
    echo "Gradle:  $GRADLE_DIR"
    echo "Envs:    $ENV_DIR"
    echo "Output:  $OUT_DIR"
    echo "Repo:    $REPO_FILE"
    ;;
  *)
    usage
    ;;
esac
