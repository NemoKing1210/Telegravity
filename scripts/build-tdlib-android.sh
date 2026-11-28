#!/usr/bin/env bash
# Builds TDLib for Android from the pinned revision and copies artifacts into native/tdlib.
#
# Requirements (Linux or WSL2): bash, git, cmake, ninja-build, make, gperf, php, perl,
# openjdk-17-jdk, zip, unzip, curl/wget, and the Android SDK with the selected NDK and
# cmake;3.22.1 installed.
#
# Usage:
#   ANDROID_SDK_ROOT=/mnt/c/Users/<user>/AppData/Local/Android/Sdk \
#     scripts/build-tdlib-android.sh
#
# Optional environment:
#   ANDROID_NDK_VERSION  NDK version (default 27.2.12479018)
#   TDLIB_ABIS           space-separated ABIs (default "arm64-v8a armeabi-v7a x86_64")
#   TDLIB_MIN_API        minimum Android API level (default 26)
#   TDLIB_INTERFACE      Java interface to build (default JSONJava)
#   TDLIB_OPENSSL_VERSION OpenSSL tag to build (default OpenSSL_1_1_1w)
#   TDLIB_ANDROID_STL    C++ runtime ("c++_static" or "c++_shared", default c++_static)
set -euo pipefail

ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
ANDROID_NDK_VERSION="${ANDROID_NDK_VERSION:-27.2.12479018}"
TDLIB_ABIS="${TDLIB_ABIS:-arm64-v8a armeabi-v7a x86_64}"
TDLIB_MIN_API="${TDLIB_MIN_API:-26}"
TDLIB_INTERFACE="${TDLIB_INTERFACE:-JSONJava}"
TDLIB_OPENSSL_VERSION="${TDLIB_OPENSSL_VERSION:-OpenSSL_1_1_1w}"
TDLIB_ANDROID_STL="${TDLIB_ANDROID_STL:-c++_static}"

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
WORK_ROOT="${TDLIB_WORK_ROOT:-$ROOT/native/tdlib/build}"
SRC_DIR="$WORK_ROOT/src"
WORK_DIR="$WORK_ROOT/work"
EXAMPLE_DIR="$SRC_DIR/example/android"
OUT_DIR="$ROOT/native/tdlib"

if [ -z "$ANDROID_SDK_ROOT" ]; then
    echo "Error: set ANDROID_SDK_ROOT (or ANDROID_HOME) to the Android SDK directory." >&2
    exit 1
fi
if [ ! -d "$ANDROID_SDK_ROOT" ]; then
    echo "Error: Android SDK directory does not exist: $ANDROID_SDK_ROOT" >&2
    exit 1
fi
if [ ! -d "$ANDROID_SDK_ROOT/ndk/$ANDROID_NDK_VERSION" ]; then
    echo "Error: NDK $ANDROID_NDK_VERSION is not installed in $ANDROID_SDK_ROOT/ndk." >&2
    echo "Install it with: sdkmanager \"ndk;$ANDROID_NDK_VERSION\" \"cmake;3.22.1\"" >&2
    exit 1
fi

TDLIB_SRC_DIR="$SRC_DIR" "$ROOT/scripts/fetch-tdlib-android.sh"
if [ ! -x "$EXAMPLE_DIR/build-tdlib.sh" ]; then
    echo "Error: the pinned TDLib revision has no official Android build scripts in" >&2
    echo "$EXAMPLE_DIR. Update TDLIB_COMMIT to a revision that ships example/android." >&2
    exit 1
fi
mkdir -p "$WORK_DIR"

cd "$EXAMPLE_DIR"

if [ ! -d "$WORK_DIR/openssl" ]; then
    echo "Building OpenSSL $TDLIB_OPENSSL_VERSION for Android (one-time, several minutes)..."
    ./build-openssl.sh \
        "$ANDROID_SDK_ROOT" \
        "$ANDROID_NDK_VERSION" \
        "$WORK_DIR/openssl" \
        "$TDLIB_OPENSSL_VERSION"
fi

echo "Building TDLib ($TDLIB_INTERFACE) for: $TDLIB_ABIS (API $TDLIB_MIN_API)"
./build-tdlib.sh \
    "$ANDROID_SDK_ROOT" \
    "$ANDROID_NDK_VERSION" \
    "$WORK_DIR/openssl" \
    "$TDLIB_ANDROID_STL" \
    "$TDLIB_INTERFACE" \
    "$TDLIB_MIN_API" \
    "$TDLIB_ABIS"

rm -rf "$OUT_DIR/libs" "$OUT_DIR/java"
cp -R "$EXAMPLE_DIR/tdlib/libs" "$OUT_DIR/libs"
if [ -d "$EXAMPLE_DIR/tdlib/java" ]; then
    cp -R "$EXAMPLE_DIR/tdlib/java" "$OUT_DIR/java"
fi

TDLIB_ABIS="$TDLIB_ABIS" "$ROOT/scripts/verify-tdlib-artifacts.sh"
echo "TDLib artifacts copied to $OUT_DIR/libs"
