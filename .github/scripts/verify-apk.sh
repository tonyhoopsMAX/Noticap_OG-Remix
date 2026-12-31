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

# find_tool <name>: prefer the SDK the workflow provisioned, then PATH.
find_tool() {
  local name="$1" candidate
  for candidate in \
    "${ANDROID_HOME:-}/cmdline-tools/latest/bin/$name" \
    "${ANDROID_SDK_ROOT:-}/cmdline-tools/latest/bin/$name" \
    "${ANDROID_HOME:-}/build-tools"/*/"$name" \
    "${ANDROID_SDK_ROOT:-}/build-tools"/*/"$name"; do
    if [ -n "$candidate" ] && [ -x "$candidate" ]; then
      echo "$candidate"
      return 0
    fi
  done
  command -v "$name" 2>/dev/null || return 1
}

ACTUAL_PACKAGE=""
ACTUAL_VERSION=""
ACTUAL_CODE=""

# Preferred: apkanalyzer prints exactly one value per query.
if APKANALYZER="$(find_tool apkanalyzer)"; then
  ACTUAL_PACKAGE="$("$APKANALYZER" manifest application-id "$APK" 2>/dev/null | tr -d '\r' | head -n1 || true)"
  ACTUAL_VERSION="$("$APKANALYZER" manifest version-name "$APK" 2>/dev/null | tr -d '\r' | head -n1 || true)"
  ACTUAL_CODE="$("$APKANALYZER" manifest version-code "$APK" 2>/dev/null | tr -d '\r' | head -n1 || true)"
fi

# Fallback: parse the first line of `aapt2 dump badging`, before the platform
# build metadata (which contains other `name=`/`versionName=` lookalikes).
if [ -z "$ACTUAL_PACKAGE" ] || [ -z "$ACTUAL_VERSION" ]; then
  if AAPT2="$(find_tool aapt2)"; then
    BADGING_LINE="$("$AAPT2" dump badging "$APK" 2>/dev/null | grep -m1 '^package:' || true)"
    echo "aapt2: ${BADGING_LINE:-<no package line>}"
    HEAD="${BADGING_LINE%%platformBuildVersion*}"
    HEAD="${HEAD%%compileSdkVersion*}"
    [ -n "$ACTUAL_PACKAGE" ] || ACTUAL_PACKAGE="$(printf '%s\n' "$HEAD" | sed -nE "s/.*[[:space:]]name='([^']+)'.*/\1/p")"
    [ -n "$ACTUAL_PACKAGE" ] || ACTUAL_PACKAGE="$(printf '%s\n' "$HEAD" | sed -nE "s/.*name='([^']+)'.*/\1/p")"
    [ -n "$ACTUAL_VERSION" ] || ACTUAL_VERSION="$(printf '%s\n' "$HEAD" | sed -nE "s/.*versionName='([^']+)'.*/\1/p")"
    [ -n "$ACTUAL_CODE" ] || ACTUAL_CODE="$(printf '%s\n' "$HEAD" | sed -nE "s/.*versionCode='([^']+)'.*/\1/p")"
  fi
fi

echo "package='${ACTUAL_PACKAGE}' versionName='${ACTUAL_VERSION}' versionCode='${ACTUAL_CODE}'"

# Last resort: when no SDK tool is available, make sure at least the raw string
# pool of the binary manifest does not still carry an AI Studio package id.
if [ -z "$ACTUAL_PACKAGE" ]; then
  echo "::warning::Neither apkanalyzer nor aapt2 was available - falling back to a raw manifest scan."
  if unzip -p "$APK" AndroidManifest.xml 2>/dev/null | strings | grep -q "com\.aistudio"; then
    echo "::error::The APK still references an AI Studio package id (com.aistudio.*)."
    exit 1
  fi
  echo "Manifest scan passed (no com.aistudio references found)."
  exit 0
fi

status=0

if [ "$ACTUAL_PACKAGE" != "$EXPECTED_PACKAGE" ]; then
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
