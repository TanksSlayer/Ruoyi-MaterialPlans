#!/usr/bin/env bash
set -Eeuo pipefail

if [[ -r /etc/purchase-plan/purchase-plan.env ]]; then
  set -a
  . /etc/purchase-plan/purchase-plan.env
  set +a
fi
if [[ $# -ne 1 ]]; then
  echo "Usage: $0 backup.sql.gz" >&2
  exit 2
fi
: "${DB_USERNAME:?DB_USERNAME is required}"
: "${DB_PASSWORD:?DB_PASSWORD is required}"
: "${DB_NAME:=purchase_plan}"
: "${DB_HOST:=127.0.0.1}"
: "${DB_PORT:=3306}"

backup="$1"
[[ -r "$backup" ]] || { echo "Backup is not readable: $backup" >&2; exit 1; }
read -r -p "Restore $backup into $DB_NAME? Type RESTORE to continue: " confirmation
[[ "$confirmation" == "RESTORE" ]] || { echo "Cancelled" >&2; exit 1; }
MYSQL_PWD="$DB_PASSWORD" gzip -dc "$backup" | MYSQL_PWD="$DB_PASSWORD" mysql \
  --host="$DB_HOST" --port="$DB_PORT" --user="$DB_USERNAME" "$DB_NAME"
echo "Restored $backup"
