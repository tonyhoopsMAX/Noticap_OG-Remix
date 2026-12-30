#!/usr/bin/env bash
#
# Runs a Gradle invocation, tees the full output to a log file, and re-emits the
# interesting error lines as GitHub Actions annotations.
#
# Full step logs are huge and are served from a signed blob URL, which makes a
# failed build hard to diagnose programmatically. Annotations are small and are
# always readable through the checks API, so surfacing the compiler and Gradle
# errors here turns an opaque "Process completed with exit code 1" into an
# actionable message on the run page.
#
# Usage:
#   GRADLE_LOG_FILE=gradle-test.log bash .github/scripts/gradle-log.sh ./gradlew :app:testDebugUnitTest

set +e

LOG_FILE="${GRADLE_LOG_FILE:-gradle-build.log}"

"$@" 2>&1 | tee "$LOG_FILE"
status=${PIPESTATUS[0]}

if [ "$status" -ne 0 ]; then
  echo "::group::Gradle failure summary"

  # Kotlin compiler diagnostics start with "e: ". Gradle wraps the underlying
  # cause in FAILURE: / What went wrong / Caused by: blocks.
  grep -aE '^e: |error:|FAILURE:|What went wrong|Caused by:|Execution failed|> Task .*FAILED|Unresolved reference|Type mismatch|Cannot access|None of the following|Script compilation errors|Compilation error' "$LOG_FILE" \
    | head -n 60 \
    | sed -e 's/%/%25/g' -e 's/\r/%0D/g' \
    | while IFS= read -r line; do
        echo "::error::${line}"
      done

  echo "::endgroup::"

  echo "----- last 80 lines of ${LOG_FILE} -----"
  tail -n 80 "$LOG_FILE"
fi

exit "$status"
