#!/bin/sh
set -eu
OUT_DIR="${1:-./backups}"
mkdir -p "$OUT_DIR"
STAMP="$(date -u +%Y%m%dT%H%M%SZ)"
docker compose exec -T db pg_dump -U happywork -d happywork -Fc > "$OUT_DIR/happywork-$STAMP.dump"
printf 'Backup written: %s\n' "$OUT_DIR/happywork-$STAMP.dump"
