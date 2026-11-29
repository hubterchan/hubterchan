#!/usr/bin/env bash
# Installs the Android SDK into ~/android-sdk for building this repo's app.
# Run from the repository root. Safe to re-run.
set -euo pipefail

SDK="$HOME/android-sdk"
TOOLS_ZIP="commandlinetools-linux-13114758_latest.zip"

if [ ! -x "$SDK/cmdline-tools/latest/bin/sdkmanager" ]; then
  mkdir -p "$SDK/cmdline-tools"
  tmp="$(mktemp -d)"
  curl -sSL -o "$tmp/tools.zip" "https://dl.google.com/android/repository/$TOOLS_ZIP"
  unzip -q "$tmp/tools.zip" -d "$tmp"
  rm -rf "$SDK/cmdline-tools/latest"
  mv "$tmp/cmdline-tools" "$SDK/cmdline-tools/latest"
  rm -rf "$tmp"
fi

export ANDROID_HOME="$SDK"
SDKMANAGER="$SDK/cmdline-tools/latest/bin/sdkmanager"

# `yes` is killed by SIGPIPE when sdkmanager exits; don't let pipefail treat that as an error.
{ yes || true; } | "$SDKMANAGER" --licenses >/dev/null
"$SDKMANAGER" "platforms;android-35" "build-tools;35.0.0" "platform-tools" >/dev/null

echo "sdk.dir=$SDK" > local.properties
echo "Android SDK ready at $SDK"
