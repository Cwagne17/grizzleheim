#!/bin/sh
set -eu

response=$(docker compose exec -T minecraft rcon-cli grizzleheim status)
# The pinned RCON client appends an ANSI reset even without a TTY.
response=$(printf '%s\n' "$response" | sed "s/$(printf '\033')\[0m$//")
if [ "$response" != 'Grizzleheim ready (GeckoLib loaded)' ]; then
    printf 'Unexpected response from grizzleheim status: %s\n' "$response" >&2
    exit 1
fi

printf '%s\n' "$response"

response=$(docker compose exec -T minecraft rcon-cli grizzleheim check_bear_guard)
response=$(printf '%s\n' "$response" | sed "s/$(printf '\033')\[0m$//")
if [ "$response" != 'Bear Guard dedicated spawn verified' ]; then
    printf 'Bear Guard smoke test failed: %s\n' "$response" >&2
    exit 1
fi
printf '%s\n' "$response"
