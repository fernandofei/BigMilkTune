#!/usr/bin/env bash
set -euo pipefail

# Helper script to build and install BigMilkTune on a Wear OS watch via ADB Wi-Fi.
# Usage:
#   1) First-time pairing: ./scripts/install-watch.sh pair <IP:PAIR_PORT> <6_DIGIT_CODE>
#   2) Connect & install : ./scripts/install-watch.sh install <IP:CONNECT_PORT>

export JAVA_HOME="${JAVA_HOME:-/opt/homebrew/opt/openjdk@21}"
export PATH="$JAVA_HOME/bin:$PATH"

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
APK_PATH="$ROOT_DIR/app/build/outputs/apk/debug/app-debug.apk"
APP_ID="com.bigmilk.guitar"

case "${1:-}" in
  pair)
    if [ $# -lt 3 ]; then
      echo "Usage: $0 pair <IP:PAIR_PORT> <6_DIGIT_CODE>"
      exit 1
    fi
    adb pair "$2" "$3"
    ;;
  install)
    if [ $# -ge 2 ]; then
      adb connect "$2"
    fi
    cd "$ROOT_DIR"
    ./gradlew :app:assembleDebug
    if [ $# -ge 2 ]; then
      adb -s "$2" install -r "$APK_PATH"
      adb -s "$2" shell am start -n "$APP_ID/com.fernando.wearguitar.MainActivity"
    else
      adb install -r "$APK_PATH"
      adb shell am start -n "$APP_ID/com.fernando.wearguitar.MainActivity"
    fi
    echo "BigMilkTune installed and launched on watch!"
    ;;
  *)
    echo "Usage:"
    echo "  $0 pair <IP:PAIR_PORT> <6_DIGIT_CODE>"
    echo "  $0 install [IP:CONNECT_PORT]"
    exit 1
    ;;
esac
