#!/usr/bin/env bash
# Verifies the presence, checksums and 16 KB page compatibility of built TDLib libraries.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
LIB_DIR="${TDLIB_LIB_DIR:-$ROOT/native/tdlib/libs}"
ABIS="${TDLIB_ABIS:-arm64-v8a armeabi-v7a x86_64}"
EXPECTED_SO="${TDLIB_SO_NAME:-libtdjsonjava.so}"

status=0
for abi in $ABIS; do
    so="$LIB_DIR/$abi/$EXPECTED_SO"
    if [ ! -f "$so" ]; then
        echo "MISSING $so" >&2
        status=1
        continue
    fi

    size="$(stat -c %s "$so")"
    sha="$(sha256sum "$so" | awk '{print $1}')"
    echo "$abi  $EXPECTED_SO  ${size} bytes  sha256=$sha"

    if command -v readelf >/dev/null 2>&1; then
        aligns="$(readelf -lW "$so" | awk '/^[[:space:]]*LOAD/{print $NF}' | sort -u)"
        for align in $aligns; do
            if [ $((align)) -lt 16384 ]; then
                echo "  WARNING: LOAD segment alignment $align is below 16 KB in $so" >&2
                status=1
            fi
        done
        echo "  LOAD alignments: $(echo "$aligns" | tr '\n' ' ')"
    else
        echo "  readelf not available; 16 KB alignment not verified"
    fi
done

exit "$status"
