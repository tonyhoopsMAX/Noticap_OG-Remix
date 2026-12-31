#!/usr/bin/env bash
#
# Builds the release-notes markdown for a NotiCap OG GitHub Release.
#
# The notes are the changelog section for the version being shipped, followed by
# the concrete build facts (application id, versionCode, size, SHA-256) and the
# commits that went into the build. Because the changelog is the source of truth,
# every release automatically tells users what the new app and its updates have.
#
# Usage (all values can come from the environment):
#   VERSION=0.9.1.0 TAG=v0.9.1.0 APK_PATH=dist/NotiCap-OG.apk \
#   APPLICATION_ID=com.noticap_re.nipkilabs VERSION_CODE=131 PREVIOUS_TAG=v0.9.0 \
#     bash .github/scripts/release-notes.sh build/release-notes.md

set -euo pipefail

OUTPUT="${1:-release-notes.md}"
VERSION="${VERSION:?VERSION is required}"
TAG="${TAG:-v$VERSION}"
APK_PATH="${APK_PATH:-}"
APPLICATION_ID="${APPLICATION_ID:-com.noticap_re.nipkilabs}"
VERSION_CODE="${VERSION_CODE:-unknown}"
CHANGELOG="${CHANGELOG:-CHANGELOG.md}"
PREVIOUS_TAG="${PREVIOUS_TAG:-}"

extract_changelog_section() {
  local file="$1" version="$2"
  [ -f "$file" ] || return 1
  # Everything from "## <version>" up to (but excluding) the next "## " heading.
  awk -v ver="$version" '
    BEGIN { capture = 0; found = 0 }
    /^## / {
      if (capture) { exit }
      if (!found && $0 ~ ("(^|[^0-9.])" ver "($|[^0-9])")) { capture = 1; found = 1; next }
    }
    capture { print }
  ' "$file"
}

mkdir -p "$(dirname "$OUTPUT")"

{
  echo "## NotiCap OG v${VERSION}"
  echo
  echo "**Application ID:** \`${APPLICATION_ID}\` · **Version name:** \`${VERSION}\` · **Build:** \`${VERSION_CODE}\`"
  echo

  SECTION="$(extract_changelog_section "$CHANGELOG" "$VERSION" || true)"
  if [ -n "${SECTION//[$' \t\n']/}" ]; then
    printf '%s\n' "$SECTION"
  else
    echo "### What's new"
    echo
    echo "- See [\`CHANGELOG.md\`](https://github.com/${GITHUB_REPOSITORY:-tonyhoopsMAX/Noticap_OG-Remix}/blob/main/CHANGELOG.md) for the full history of this build."
  fi

  echo
  echo "---"
  echo
  echo "### Build details"
  echo
  echo "| | |"
  echo "| :--- | :--- |"
  echo "| Application ID | \`${APPLICATION_ID}\` |"
  echo "| Version name | \`${VERSION}\` |"
  echo "| Version code | \`${VERSION_CODE}\` |"
  echo "| Min / target SDK | 24 / 37 |"
  echo "| Commit | \`${GITHUB_SHA:-local}\` |"

  if [ -n "$APK_PATH" ] && [ -f "$APK_PATH" ]; then
    SIZE="$(du -h "$APK_PATH" | cut -f1)"
    SHA="$(sha256sum "$APK_PATH" | cut -d' ' -f1)"
    echo "| APK | \`$(basename "$APK_PATH")\` (${SIZE}) |"
    echo "| SHA-256 | \`${SHA}\` |"
  fi

  echo
  echo "### How to install"
  echo
  echo "1. Download the \`.apk\` below and tap it. Allow **Install unknown apps** if Android asks."
  echo "2. Play Protect may show *Unverified app* — tap **More details → Install anyway**."
  echo "3. Open NotiCap OG and grant **Notification Access** (the single core permission)."
  echo
  echo "> [!IMPORTANT]"
  echo "> This build installs as \`${APPLICATION_ID}\`. If you are coming from a **0.9.0** build,"
  echo "> that copy used a different application ID, so Android will install this as a separate app:"
  echo "> uninstall the old one (or set your rules up again) the first time. Every 0.9.1.0 build"
  echo "> onward updates in place."

  if [ -n "$PREVIOUS_TAG" ]; then
    COMMITS="$(git log --no-merges --pretty='- %s (`%h`)' "${PREVIOUS_TAG}..HEAD" 2>/dev/null | head -40 || true)"
    HEADING="### Commits since ${PREVIOUS_TAG}"
  else
    COMMITS="$(git log --no-merges --pretty='- %s (`%h`)' -n 10 HEAD 2>/dev/null || true)"
    HEADING="### Commits in this build"
  fi
  if [ -n "${COMMITS//[$' \t\n']/}" ]; then
    echo
    echo "$HEADING"
    echo
    printf '%s\n' "$COMMITS"
  fi

  echo
  echo "<sub>Built by [\`.github/workflows/release.yml\`](https://github.com/${GITHUB_REPOSITORY:-tonyhoopsMAX/Noticap_OG-Remix}/blob/main/.github/workflows/release.yml) from \`CHANGELOG.md\`.</sub>"
} > "$OUTPUT"

echo "Wrote release notes to $OUTPUT ($(wc -l < "$OUTPUT") lines)."
