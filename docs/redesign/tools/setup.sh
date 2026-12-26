#!/usr/bin/env bash
# Prepares a fresh cloud container for building and testing this repository. Safe to run again.
set -euo pipefail
export ANDROID_HOME=${ANDROID_HOME:-/opt/android-sdk}
if ! ls -d /usr/lib/jvm/*25* >/dev/null 2>&1; then apt-get update -qq || true; apt-get install -y -qq openjdk-25-jdk-headless >/dev/null; fi
if [ ! -d "$ANDROID_HOME/platforms/android-37.0" ]; then
  mkdir -p "$ANDROID_HOME/cmdline-tools"; t=$(mktemp -d)
  curl -fsSL -o "$t/t.zip" https://dl.google.com/android/repository/commandlinetools-linux-13114758_latest.zip
  (cd "$t" && unzip -q t.zip && rm -rf "$ANDROID_HOME/cmdline-tools/latest" && mv cmdline-tools "$ANDROID_HOME/cmdline-tools/latest"); rm -rf "$t"
  m="$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager"
  (yes || true) | "$m" --licenses >/dev/null 2>&1 || true
  "$m" "platform-tools" "platforms;android-37.0" "build-tools;37.0.0" >/dev/null
fi
echo "ready: ANDROID_HOME=$ANDROID_HOME"
