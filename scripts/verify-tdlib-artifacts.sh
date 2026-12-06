#!/usr/bin/env bash
# Verifies the presence, checksums and ELF page alignment of built TDLib libraries.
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
        # Android's 16 KiB page-size requirement applies to 64-bit ABIs.
        case "$abi" in
            armeabi-v7a|x86) min_alignment=4096 ;;
            *) min_alignment=16384 ;;
        esac
        aligns="$(readelf -lW "$so" | awk '/^[[:space:]]*LOAD/{print $NF}' | sort -u)"
        if [ -z "$aligns" ]; then
            echo "  No LOAD segments found in $so" >&2
            status=1
            continue
        fi
        for align in $aligns; do
            if [ $((align)) -lt "$min_alignment" ]; then
                echo "  WARNING: LOAD segment alignment $align is below $min_alignment bytes in $so" >&2
                status=1
            fi
        done
        echo "  LOAD alignments: $(echo "$aligns" | tr '\n' ' ')"
    else
        echo "  readelf not available; ELF alignment not verified"
    fi
done

exit "$status"
