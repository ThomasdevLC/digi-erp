#!/usr/bin/env bash
# Runs the project checks in parallel and fails if one of them fails.
# Usage: ./check.sh [backend] [frontend] [image]   (everything by default)
set -uo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

# Formatting, style, tests and coverage. Needs Docker for Testcontainers.
check_backend() {
    cd "$root/backend" && ./mvnw -B -ntp verify
}

check_frontend() {
    cd "$root/frontend" &&
        npm ci --no-audit --no-fund &&
        npm run format:check &&
        npm run lint &&
        npm run typecheck &&
        npm test &&
        npm run build &&
        npm run test:e2e
}

# The production image must build without any database.
check_image() {
    docker build --progress plain --output type=cacheonly -f "$root/backend/build.Dockerfile" "$root/backend"
}

checks=("$@")
[ ${#checks[@]} -eq 0 ] && checks=(backend frontend image)

for check in "${checks[@]}"; do
    case "$check" in
        backend | frontend | image) ;;
        *)
            echo "Unknown check: $check (expected: backend, frontend, image)" >&2
            exit 2
            ;;
    esac
done

logs="$(mktemp -d)"
trap 'rm -rf "$logs"' EXIT

pids=()
for check in "${checks[@]}"; do
    "check_$check" >"$logs/$check.log" 2>&1 &
    pids+=($!)
done

failed=()
for i in "${!checks[@]}"; do
    if wait "${pids[$i]}"; then
        echo "OK    ${checks[$i]}"
    else
        echo "FAIL  ${checks[$i]}"
        failed+=("${checks[$i]}")
    fi
done

for check in ${failed[@]+"${failed[@]}"}; do
    echo
    echo "===== $check ====="
    tail -n 150 "$logs/$check.log"
    if [ "${GITHUB_ACTIONS:-}" = true ]; then
        # Shows the end of the log in the annotations of the run.
        message="$(tail -n 30 "$logs/$check.log" | cut -c1-300 | sed 's/%/%25/g' | awk '{ printf "%s%%0A", $0 }')"
        echo "::error title=$check::$message"
    fi
done

[ ${#failed[@]} -eq 0 ]
