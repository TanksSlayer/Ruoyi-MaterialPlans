#!/usr/bin/env bash
set -Eeuo pipefail

if [[ -r /etc/purchase-plan/purchase-plan.env ]]; then
  set -a
  . /etc/purchase-plan/purchase-plan.env
  set +a
fi
: "${DB_USERNAME:?DB_USERNAME is required}"
: "${DB_PASSWORD:?DB_PASSWORD is required}"
: "${DB_NAME:=purchase_plan}"
: "${DB_HOST:=127.0.0.1}"
: "${DB_PORT:=3306}"
: "${BACKUP_DIR:=/var/backups/purchase-plan}"

umask 077
mkdir -p "$BACKUP_DIR"
timestamp="$(date +%Y%m%d_%H%M%S)"
output="$BACKUP_DIR/${DB_NAME}_${timestamp}.sql.gz"
MYSQL_PWD="$DB_PASSWORD" mysqldump \
  --host="$DB_HOST" --port="$DB_PORT" --user="$DB_USERNAME" \
  --single-transaction --routines --triggers --hex-blob "$DB_NAME" | gzip -c > "$output"
echo "Created $output"
