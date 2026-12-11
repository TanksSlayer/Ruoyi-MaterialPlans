#!/usr/bin/env bash
set -Eeuo pipefail

APP_ROOT="${APP_ROOT:-/opt/purchase-plan}"
RELEASE_DIR="$APP_ROOT/releases"
JAR_SOURCE="${1:?Usage: deploy.sh /path/to/purchase-plan-backend-1.0.0.jar}"
JAR_NAME="$(basename "$JAR_SOURCE")"
[[ "$JAR_NAME" == purchase-plan-backend-*.jar ]] || { echo "Unexpected JAR name: $JAR_NAME" >&2; exit 1; }
install -d -o purchase -g purchase "$RELEASE_DIR" "$APP_ROOT/current"
install -o purchase -g purchase -m 0644 "$JAR_SOURCE" "$RELEASE_DIR/$JAR_NAME"
ln -sfn "$RELEASE_DIR/$JAR_NAME" "$APP_ROOT/current/app.jar"
systemctl restart purchase-plan
curl --fail --silent --show-error http://127.0.0.1:8080/actuator/health
printf '\nDeployed %s\n' "$JAR_NAME"
