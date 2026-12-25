#!/usr/bin/env bash
# Runs the project checks in parallel and fails if one of them fails.
# Usage: ./check.sh [backend] [frontend] [image] [e2e]   (everything by default)
set -uo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

# Formatting, style, tests and coverage. Needs Docker for Testcontainers.
check_backend() {
    cd "$root/backend" && ./download-dependencies.sh ./mvnw && ./mvnw -B -ntp verify
}

# Shared by the frontend and e2e checks, which run at the same time.
install_frontend() {
    cd "$root/frontend" && npm ci --no-audit --no-fund >"$logs/npm.log" 2>&1
    echo $? >"$logs/npm.status"
}

wait_for_frontend_install() {
    until [ -s "$logs/npm.status" ]; do sleep 0.2; done
    cat "$logs/npm.log"
    [ "$(cat "$logs/npm.status")" -eq 0 ]
}

check_frontend() {
    wait_for_frontend_install &&
        cd "$root/frontend" &&
        npm run format:check &&
        npm run lint &&
        npm run typecheck &&
        npm test &&
        npm run build
}

# Browser tests against the real application, in throwaway containers with their own project name and port.
check_e2e() (
    export E2E_PORT="${E2E_PORT:-15173}"
    E2E_JWT_SECRET_KEY="$(head -c 48 /dev/urandom | base64 | tr -d '\n')"
    export E2E_JWT_SECRET_KEY
    export E2E_ADMIN_EMAIL=admin@example.com
    E2E_ADMIN_PASSWORD="Aa1!$(head -c 18 /dev/urandom | base64 | tr -d '\n')"
    export E2E_ADMIN_PASSWORD
    export E2E_PRODUCTION_PORT="${E2E_PRODUCTION_PORT:-15180}" E2E_MAILBOX_PORT="${E2E_MAILBOX_PORT:-15125}"
    export E2E_BASE_URL="http://localhost:$E2E_PORT"
    export E2E_PRODUCTION_URL="http://localhost:$E2E_PRODUCTION_PORT"
    export E2E_MAILBOX_URL="http://localhost:$E2E_MAILBOX_PORT"
    stack=(docker compose --env-file /dev/null -p digicheese-e2e -f "$root/docker-compose.e2e.yml")

    trap '"${stack[@]}" down --volumes --remove-orphans --rmi local' EXIT
    if ! "${stack[@]}" up --build --wait --wait-timeout 180; then
        "${stack[@]}" logs --tail 60
        exit 1
    fi
    wait_for_frontend_install || exit 1
    cd "$root/frontend" || exit 1
    if ! npm run test:e2e; then
        "${stack[@]}" logs --tail 40 backend production
        exit 1
    fi
)

# The production image must build without any database.
check_image() {
    docker build --progress plain --output type=cacheonly -f "$root/backend/build.Dockerfile" "$root/backend"
}

checks=("$@")
[ ${#checks[@]} -eq 0 ] && checks=(backend frontend image e2e)

for check in "${checks[@]}"; do
    case "$check" in
        backend | frontend | image | e2e) ;;
        *)
            echo "Unknown check: $check (expected: backend, frontend, image, e2e)" >&2
            exit 2
            ;;
    esac
done

logs="$(mktemp -d)"
trap 'rm -rf "$logs"' EXIT

case " ${checks[*]} " in
    *" frontend "* | *" e2e "*) install_frontend & ;;
esac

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
