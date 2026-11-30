#!/usr/bin/env bash
# Vendor (or verify) a ShenOSKernel release, byte for byte, after checking the
# archive's SHA-256.
#
#   scripts/fetch-kernel.sh VERSION [ARCHIVE]          vendor
#   scripts/fetch-kernel.sh --check VERSION [ARCHIVE]  compare the tree with it
#
# Without ARCHIVE the release asset is downloaded.  To add a kernel: add its
# hash below, run this script, then add the version to Kernels.java and write
# the pass counts with and without the standard library to EXPECTED_PASSES and
# EXPECTED_PASSES_BARE in src/test/resources/kernel-tests/<version>/.
set -euo pipefail

sha_of() {
  case "$1" in
    43.4) echo 15e7972e6bf0cd65d37c2eba85750b8839d2dbadda41027eae0c88e5017a2756 ;;
    43.7) echo 55911dd95b719aa0eaeff8fbd926fcbbb9cfafab04dc01f6e283750b9461e487 ;;
    *) return 1 ;;
  esac
}

CHECK=0
if [[ "${1:-}" == "--check" ]]; then CHECK=1; shift; fi
VERSION=${1:?usage: fetch-kernel.sh [--check] VERSION [ARCHIVE]}
EXPECTED=$(sha_of "$VERSION") || { echo "no recorded SHA-256 for kernel $VERSION" >&2; exit 1; }
ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT

ARCHIVE=${2:-}
if [[ -z "$ARCHIVE" ]]; then
  ARCHIVE="$WORK/ShenOSKernel-$VERSION.tar.gz"
  curl -sSfL --max-time 120 -o "$ARCHIVE" \
    "https://github.com/Shen-Language/shen-sources/releases/download/shen-$VERSION/ShenOSKernel-$VERSION.tar.gz"
fi
if command -v sha256sum >/dev/null; then ACTUAL=$(sha256sum "$ARCHIVE"); else ACTUAL=$(shasum -a 256 "$ARCHIVE"); fi
ACTUAL=${ACTUAL%% *}
[[ "$ACTUAL" == "$EXPECTED" ]] || { echo "SHA-256 mismatch: expected $EXPECTED, got $ACTUAL" >&2; exit 1; }
tar -xzf "$ARCHIVE" -C "$WORK"
SRC="$WORK/ShenOSKernel-$VERSION"

STAGE="$WORK/stage"
mkdir -p "$STAGE/klambda" "$STAGE/stlib" "$STAGE/tests"
cp "$SRC"/klambda/*.kl "$STAGE/klambda/"
cp -R "$SRC/lib/stlib/." "$STAGE/stlib/"
cp "$SRC/lib/LICENSE" "$SRC/lib/README.txt" "$STAGE/stlib/"
cp -R "$SRC/tests/." "$STAGE/tests/"

KL="$ROOT/src/main/resources/klambda/$VERSION"
STLIB="$ROOT/src/main/resources/stlib/$VERSION"
TESTS="$ROOT/src/test/resources/kernel-tests/$VERSION"

if (( CHECK )); then
  status=0
  diff -r "$STAGE/klambda" "$KL" || status=1
  diff -r "$STAGE/stlib" "$STLIB" || status=1
  # VERSION and EXPECTED_PASSES* belong to the port, not to the release.
  diff -r -x VERSION -x 'EXPECTED_PASSES*' "$STAGE/tests" "$TESTS" || status=1
  if (( status )); then echo "kernel $VERSION differs from the release" >&2; else echo "kernel $VERSION matches the release"; fi
  exit $status
fi

for pair in "klambda:$KL" "stlib:$STLIB" "tests:$TESTS"; do
  from="$STAGE/${pair%%:*}"; to=${pair#*:}
  # Keep the port's pass counts across a re-vendor.
  keep="$WORK/keep"; rm -rf "$keep"; mkdir -p "$keep"
  for counts in "$to"/EXPECTED_PASSES*; do
    if [[ -f "$counts" ]]; then cp "$counts" "$keep/"; fi
  done
  rm -rf "$to"; mkdir -p "$to"; cp -R "$from/." "$to/"; cp -R "$keep/." "$to/"
done
echo "$VERSION" > "$TESTS/VERSION"
echo "vendored ShenOSKernel $VERSION"
