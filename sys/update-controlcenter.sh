#!/bin/sh
# Updates controlcenter on the Raspberry Pi: downloads the linux-aarch64 executable of the latest
# GitHub release, points DAEMON in the init script to it and restarts the service.
#
# Usage: sudo ./update-controlcenter.sh
set -eu

REPO=DanielTuerk/controlcenter
SERVICE=controlcenter
SERVICE_USER=${SERVICE_USER:-moba}
INSTALL_DIR=${INSTALL_DIR:-/home/moba}
INIT_SCRIPT=${INIT_SCRIPT:-/etc/init.d/controlcenter}

die() {
    echo "ERROR: $*" >&2
    exit 1
}

[ "$(id -u)" -eq 0 ] || die "please run as root (sudo $0)"
[ -f "$INIT_SCRIPT" ] || die "$INIT_SCRIPT not found"
grep -q '^DAEMON=' "$INIT_SCRIPT" || die "no DAEMON= line in $INIT_SCRIPT"

echo "Looking up the latest release of $REPO"
release=$(curl -fsSL "https://api.github.com/repos/$REPO/releases/latest") \
    || die "could not query GitHub"
url=$(printf '%s\n' "$release" \
    | grep -o '"browser_download_url": *"[^"]*-linux-aarch64"' \
    | head -n 1 \
    | cut -d '"' -f 4) || true
[ -n "$url" ] || die "the latest release has no linux-aarch64 artifact (yet?), check https://github.com/$REPO/releases"

file=${url##*/}
target=$INSTALL_DIR/$file
current=$(sed -n 's/^DAEMON=//p' "$INIT_SCRIPT" | head -n 1)

if [ "$current" = "$target" ] && [ -x "$target" ]; then
    echo "Already up to date: $file"
    exit 0
fi

# download before stopping the service, so a failed download changes nothing
echo "Downloading $file"
curl -fL --progress-bar -o "$target.part" "$url" || {
    rm -f "$target.part"
    die "download failed"
}
chmod 755 "$target.part"
chown "$SERVICE_USER" "$target.part"
mv "$target.part" "$target"

set_daemon() {
    sed -i "s|^DAEMON=.*|DAEMON=$1|" "$INIT_SCRIPT"
    if command -v systemctl >/dev/null 2>&1; then
        systemctl daemon-reload
    fi
}

# the process is started in the background, so give it a moment before checking it's still alive
start_and_check() {
    service "$SERVICE" start && sleep 5 && "$INIT_SCRIPT" status
}

service "$SERVICE" stop
set_daemon "$target"

if ! start_and_check; then
    [ -x "$current" ] || die "$file did not start, see $INSTALL_DIR/$SERVICE.out"
    echo "$file did not start, going back to $current" >&2
    service "$SERVICE" stop
    set_daemon "$current"
    start_and_check || die "the previous version did not start either, see $INSTALL_DIR/$SERVICE.out"
    die "update failed, the previous version is running again, see $INSTALL_DIR/$SERVICE.out"
fi

echo "Updated to $file"
