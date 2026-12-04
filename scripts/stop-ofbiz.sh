#!/usr/bin/env bash
set -euo pipefail
source "$(dirname "$0")/ofbiz-env.sh"

PIDS=$(ofbiz_pids)
if [ -z "${PIDS}" ]; then echo "OFBiz is not running."; exit 0; fi
echo "Stopping OFBiz..."
kill ${PIDS} 2>/dev/null || true           # SIGTERM -> OFBiz shuts down cleanly (Derby closes the DB)
for i in $(seq 1 30); do
  [ -z "$(ofbiz_pids)" ] && break
  sleep 2
done
PIDS=$(ofbiz_pids)
if [ -n "${PIDS}" ]; then kill -9 ${PIDS} 2>/dev/null || true; fi
pkill -f "${OFBIZ_DIR}/gradle/wrapper" 2>/dev/null || true   # the gradlew process that launched it
echo "OFBiz stopped."
