#!/bin/sh
# Updates controlcenter on the Raspberry Pi: downloads the linux-aarch64 executable of a GitHub
# release, points DAEMON in the init script to it and restarts the service.
# The data directory (.cc) is copied to a backup first, the new version continues with the existing data.
#
# Usage: sudo ./update-controlcenter.sh                  latest release
#        sudo ./update-controlcenter.sh --snapshot       latest build of master
#        sudo ./update-controlcenter.sh --branch <name>  latest build of a branch
#
# Branches other than master are only built when the "Native Build" workflow is run for them.
set -eu

REPO=DanielTuerk/controlcenter
SERVICE=controlcenter
SERVICE_USER=${SERVICE_USER:-moba}
INSTALL_DIR=${INSTALL_DIR:-/home/moba}
INIT_SCRIPT=${INIT_SCRIPT:-/etc/init.d/controlcenter}
DATA_DIR=${DATA_DIR:-$INSTALL_DIR/.cc}

die() {
    echo "ERROR: $*" >&2
    exit 1
}

# waits for a single key press, only y (or j) continues
confirm() {
    [ -t 0 ] || die "no terminal to confirm the update"
    printf '%s [y/N] ' "$1"
    tty_settings=$(stty -g)
    trap 'stty "$tty_settings"; exit 130' INT TERM
    stty -icanon min 1 time 0
    key=$(dd bs=1 count=1 2>/dev/null)
    stty "$tty_settings"
    trap - INT TERM
    echo
    case "$key" in
        y | Y | j | J) ;;
        *) echo "Aborted, nothing was changed."; exit 1 ;;
    esac
}

usage="Usage: sudo $0                  latest release
       sudo $0 --snapshot       latest build of master
       sudo $0 --branch <name>  latest build of a branch"
echo "$usage"
echo

branch=
case "${1:-}" in
    '') [ "$#" -eq 0 ] || die "invalid parameters" ;;
    --snapshot) [ "$#" -eq 1 ] || die "invalid parameters"; branch=master ;;
    --branch) [ "$#" -eq 2 ] && [ -n "$2" ] || die "invalid parameters"; branch=$2 ;;
    *) die "invalid parameters" ;;
esac

if [ -n "$branch" ]; then
    # same replacement of special characters as in .github/workflows/native-build.yml
    tag=snapshot-$(printf '%s' "$branch" | tr -c 'A-Za-z0-9._-' '-')
    release_path=tags/$tag
    description="the build of branch $branch"
else
    release_path=latest
    description="the latest release"
fi

[ "$(id -u)" -eq 0 ] || die "please run as root (sudo $0)"
[ -f "$INIT_SCRIPT" ] || die "$INIT_SCRIPT not found"
grep -q '^DAEMON=' "$INIT_SCRIPT" || die "no DAEMON= line in $INIT_SCRIPT"

echo "Looking up $description of $REPO"
release=$(curl -fsSL "https://api.github.com/repos/$REPO/releases/$release_path") \
    || die "could not get $description from GitHub"
url=$(printf '%s\n' "$release" \
    | grep -o '"browser_download_url": *"[^"]*-linux-aarch64"' \
    | head -n 1 \
    | cut -d '"' -f 4) || true
[ -n "$url" ] || die "$description has no linux-aarch64 artifact (yet?), check https://github.com/$REPO/releases"

file=${url##*/}
target=$INSTALL_DIR/$file
current=$(sed -n 's/^DAEMON=//p' "$INIT_SCRIPT" | head -n 1)

if [ "$current" = "$target" ] && [ -x "$target" ]; then
    echo "Already up to date: $file"
    exit 0
fi

echo
echo "Action:    update to $description"
echo "Installed: ${current##*/}"
echo "New:       $file"
if [ -d "$DATA_DIR" ]; then
    echo "Data:      $DATA_DIR is copied to a backup, the new version continues with the existing data"
fi
confirm "Continue?"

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

backup=
if [ -d "$DATA_DIR" ]; then
    backup=$DATA_DIR.backup-$(date +%Y%m%d-%H%M%S)
    echo "Copying $DATA_DIR to $backup"
    cp -a "$DATA_DIR" "$backup" || {
        rm -rf "$backup"
        start_and_check || true
        die "could not back up $DATA_DIR"
    }
fi

# gives the previous version the data from before the update (the new one may have migrated the
# database), keeping what the failed one has written
restore_data() {
    [ -n "$backup" ] || return 0
    if [ -e "$DATA_DIR" ]; then
        mv "$DATA_DIR" "$DATA_DIR.failed-${backup##*.backup-}"
    fi
    mv "$backup" "$DATA_DIR"
}

set_daemon "$target"

if ! start_and_check; then
    service "$SERVICE" stop
    restore_data
    [ -x "$current" ] || die "$file did not start, see $INSTALL_DIR/$SERVICE.out"
    echo "$file did not start, going back to $current" >&2
    set_daemon "$current"
    start_and_check || die "the previous version did not start either, see $INSTALL_DIR/$SERVICE.out"
    die "update failed, the previous version is running again, see $INSTALL_DIR/$SERVICE.out"
fi

echo "Updated to $file"
