#!/usr/bin/env bash
# Clones the pinned TDLib revision into the ignored native build directory.
set -euo pipefail

# TDLib 1.8.71 release commit. v1.8.0 predates the official Android build scripts
# and the JSONJava binding, so it cannot produce libtdjsonjava.so. See
# docs/development/native-tdlib.md.
TDLIB_COMMIT="${TDLIB_COMMIT:-f10611ee1f03f91ddae8185483a1ccfd3d664668}"
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SRC_DIR="${TDLIB_SRC_DIR:-${TDLIB_WORK_ROOT:-$ROOT/native/tdlib/build}/src}"
# /mnt/c checkouts are owned by the Windows user, which recent git rejects as dubious.
GIT_SAFE=(-c "safe.directory=$SRC_DIR")

if [ -d "$SRC_DIR/.git" ]; then
    echo "Updating TDLib checkout at $SRC_DIR"
    git "${GIT_SAFE[@]}" -C "$SRC_DIR" fetch --depth 1 origin "$TDLIB_COMMIT"
else
    echo "Cloning TDLib into $SRC_DIR"
    mkdir -p "$(dirname "$SRC_DIR")"
    git clone https://github.com/tdlib/td.git "$SRC_DIR"
    git "${GIT_SAFE[@]}" -C "$SRC_DIR" fetch --depth 1 origin "$TDLIB_COMMIT"
fi

git "${GIT_SAFE[@]}" -C "$SRC_DIR" checkout --detach "$TDLIB_COMMIT"
mkdir -p "$(dirname "$SRC_DIR")"
printf '%s\n' "$TDLIB_COMMIT" > "$(dirname "$SRC_DIR")/tdlib-commit.txt"
echo "Pinned TDLib revision: $TDLIB_COMMIT"
