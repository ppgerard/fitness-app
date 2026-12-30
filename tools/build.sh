#!/usr/bin/env bash
# Runs Gradle without risk for the rest of the computer: tools/build.sh assembleDebug
# Refuses while a flight simulation runs. Above 4 GB, the system stops the build and nothing else.
set -euo pipefail
cd "$(dirname "$0")/.."
if pgrep -x 'px4|gz|gzserver' > /dev/null; then echo "A flight simulation is running: build later." >&2; exit 3; fi
export MALLOC_ARENA_MAX=2 # the native memory of Java grows much less
exec systemd-run --user --scope -q -p MemoryMax=4G -p MemorySwapMax=0 nice -n 10 ./gradlew "$@"
