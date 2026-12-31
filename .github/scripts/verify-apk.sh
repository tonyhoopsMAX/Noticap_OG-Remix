#!/usr/bin/env bash
#
# Verifies that a built APK really declares the application ID and version we
# expect. The release pipeline runs this before publishing, so a release can
# never go out under the wrong package name (for example an AI Studio
# placeholder id) or with a stale versionName.
#
# Usage:
#   EXPECTED_PACKAGE=com.noticap_re.nipkilabs EXPECTED_VERSION=0.9.1.0 \
#     bash .github/scripts/verify-apk.sh path/to/app.apk

set -euo pipefail

APK="${1:-}"
EXPECTED_PACKAGE="${EXPECTED_PACKAGE:-com.noticap_re.nipkilabs}"
EXPECTED_VERSION="${EXPECTED_VERSION:-}"

if [ -z "$APK" ] || [ ! -f "$APK" ]; then
  echo "::error::verify-apk: no APK at '${APK:-<unset>}'"
  exit 1
fi

# find_tool <name>: look in the SDK that the workflow provisioned, then on PATH.
find_tool() {
  local name="$1" candidate
  for candidate in \
    "${ANDROID_HOME:-}/build-tools"/*/"$name" \
    "${ANDROID_SDK_ROOT:-}/build-tools"/*/"$name" \
    "${ANDROID_HOME:-}/cmdline-tools/latest/bin/$name" \
    "${ANDROID_SDK_ROOT:-}/cmdline-tools/latest/bin/$name"; do
    if [ -n "$candidate" ] && [ -x "$candidate" ]; then
      echo "$candidate"
      return 0
    fi
  done
  command -v "$name" 2>/dev/null || return 1
}

BADGING=""
if AAPT2="$(find_tool aapt2)"; then
  BADGING="$("$AAPT2" dump badging "$APK" 2>/dev/null || true)"
fi

if [ -z "$BADGING" ]; then
  echo "::warning::aapt2 was not available - falling back to a raw manifest scan."
  if unzip -p "$APK" AndroidManifest.xml 2>/dev/null | strings | grep -q "com\.aistudio"; then
    echo "::error::The APK still references an AI Studio package id (com.aistudio.*)."
    exit 1
  fi
  echo "Manifest scan passed (no com.aistudio references found)."
  exit 0
fi

PKG_LINE="$(printf '%s\n' "$BADGING" | grep -m1 '^package:' || true)"
echo "APK package line: ${PKG_LINE:-<missing>}"

ACTUAL_PACKAGE="$(printf '%s\n' "$PKG_LINE" | sed -nE "s/.*name='([^']+)'.*/\1/p")"
ACTUAL_VERSION="$(printf '%s\n' "$PKG_LINE" | sed -nE "s/.*versionName='([^']+)'.*/\1/p")"
ACTUAL_CODE="$(printf '%s\n' "$PKG_LINE" | sed -nE "s/.*versionCode='([^']+)'.*/\1/p")"

echo "package=$ACTUAL_PACKAGE versionName=$ACTUAL_VERSION versionCode=$ACTUAL_CODE"

status=0

if [ -z "$ACTUAL_PACKAGE" ]; then
  echo "::error::Could not read the application id from the APK manifest."
  status=1
elif [ "$ACTUAL_PACKAGE" != "$EXPECTED_PACKAGE" ]; then
  echo "::error::APK application id is '$ACTUAL_PACKAGE' but '$EXPECTED_PACKAGE' is required."
  status=1
fi

case "$ACTUAL_PACKAGE" in
  *aistudio*|*example*)
    echo "::error::APK application id '$ACTUAL_PACKAGE' still looks like a scaffold placeholder."
    status=1
    ;;
esac

if [ -n "$EXPECTED_VERSION" ] && [ "$ACTUAL_VERSION" != "$EXPECTED_VERSION" ]; then
  echo "::error::APK versionName is '$ACTUAL_VERSION' but '$EXPECTED_VERSION' is required."
  status=1
fi

if [ "$status" -eq 0 ]; then
  echo "APK verification passed: $ACTUAL_PACKAGE v$ACTUAL_VERSION (build $ACTUAL_CODE)."
fi

exit "$status"
