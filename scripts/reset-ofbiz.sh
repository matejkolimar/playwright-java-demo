#!/usr/bin/env bash
# Puts the local OFBiz DB back to fresh demo data. With a snapshot it takes seconds, without one it runs loadAll.
set -euo pipefail
source "$(dirname "$0")/ofbiz-env.sh"
SCRIPTS="$(dirname "$0")"

if [ ! -d "${OFBIZ_DIR}" ]; then exec "${SCRIPTS}/start-ofbiz.sh"; fi   # nothing to reset yet: install + start
"${SCRIPTS}/stop-ofbiz.sh"
if [ -d "${OFBIZ_SNAPSHOT}" ]; then
  rm -rf "${OFBIZ_DIR}/runtime/data/derby"
  cp -r "${OFBIZ_SNAPSHOT}" "${OFBIZ_DIR}/runtime/data/derby"
  echo "DB restored from ${OFBIZ_SNAPSHOT}"
else
  (cd "${OFBIZ_DIR}" && ./gradlew --no-daemon -q cleanAll loadAll)
  write_derby_properties
  cp -r "${OFBIZ_DIR}/runtime/data/derby" "${OFBIZ_SNAPSHOT}"
fi
"${SCRIPTS}/start-ofbiz.sh"
