#!/usr/bin/env bash
# Source this to put the LOCAL (no-sudo) Android toolchain on your PATH.
#   source ./env.sh
# Everything lives under ./tools so we never touch system dirs / need sudo.
export TGR_ROOT="/home/dev/git/tigernoroar"
export JAVA_HOME="$TGR_ROOT/tools/jdk"
export ANDROID_HOME="$TGR_ROOT/tools/android-sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH"
