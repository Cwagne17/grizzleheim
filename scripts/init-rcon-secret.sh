#!/bin/sh
set -eu

umask 077
mkdir -p .local
secret=.local/rcon-password

if [ ! -s "$secret" ]; then
    temporary=$(mktemp .local/rcon-password.XXXXXXXX)
    trap 'rm -f "$temporary"' EXIT
    openssl rand -hex 32 > "$temporary"
    # Publish a complete password and preserve the winner of a concurrent invocation.
    if ! ln "$temporary" "$secret" && [ ! -s "$secret" ]; then
        exit 1
    fi
fi
