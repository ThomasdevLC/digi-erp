#!/bin/sh
# Downloads the dependencies, trying again after a network failure: Maven gives up at once when a connection is lost.
# Nothing is built nor tested here, so that a retry never hides a failing test.
# Usage: ./download-dependencies.sh <maven command>
set -u

max_attempts=3
attempt=1
until "$@" -B -ntp dependency:go-offline; do
    if [ "$attempt" -ge "$max_attempts" ]; then
        echo "Dependencies could not be downloaded after $max_attempts attempts" >&2
        exit 1
    fi
    delay=$((attempt * 10))
    echo "Download failed (attempt $attempt of $max_attempts), trying again in $delay s" >&2
    sleep "$delay"
    attempt=$((attempt + 1))
done
