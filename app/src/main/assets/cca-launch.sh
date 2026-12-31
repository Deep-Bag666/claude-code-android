#!/bin/sh
# Claude Code Android (CCA) — Zero-Core-Modification Launch Wrapper
# Runs unmodified Claude Code Desktop inside the Base PRoot/X11 environment.

set -eu

export DISPLAY="${DISPLAY:-:0}"
export GDK_SCALE="${GDK_SCALE:-1.5}"
export QT_SCALE_FACTOR="${QT_SCALE_FACTOR:-1.5}"
export DBUS_SESSION_BUS_ADDRESS="${DBUS_SESSION_BUS_ADDRESS:-unix:path=/tmp/dbus-cca.sock}"

# Start D-Bus session daemon if not running
if ! pgrep -x dbus-daemon >/dev/null 2>&1; then
    dbus-daemon --session --address="$DBUS_SESSION_BUS_ADDRESS" --fork
fi

# Launch unmodified Claude Code Desktop with mobile-safe Chromium/V8 flags
CLAUDE_BIN="${CLAUDE_BIN:-/opt/claude-desktop/claude-desktop}"

exec "$CLAUDE_BIN" \
    --no-sandbox \
    --disable-dev-shm-usage \
    --disable-gpu-sandbox \
    --js-flags="--max-old-space-size=1536" \
    "$@"
