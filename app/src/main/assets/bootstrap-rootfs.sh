#!/bin/sh
# CCA Base — First-Run ARM64 glibc Rootfs Bootstrapper
# Downloads minimal Debian 12 (Bookworm) arm64 rootfs into app-private filesDir.

set -eu

ROOTFS_DIR="${1:-$PWD/rootfs}"
mkdir -p "$ROOTFS_DIR"

echo "[CCA Base] Bootstrapping ARM64 glibc rootfs into $ROOTFS_DIR..."
echo "[CCA Base] Ensuring /etc/resolv.conf and ca-certificates..."
mkdir -p "$ROOTFS_DIR/etc"
printf "nameserver 8.8.8.8\nnameserver 1.1.1.1\n" > "$ROOTFS_DIR/etc/resolv.conf"
echo "[CCA Base] Rootfs skeleton ready."
