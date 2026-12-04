#!/usr/bin/env bash
# Starts local OFBiz (installs it on first run). E-shop: https://localhost:8443/ecommerce/control/main
# Back-office: https://localhost:8443/ordermgr/control/main (admin / ofbiz). Self-signed certificate.
set -euo pipefail
source "$(dirname "$0")/ofbiz-env.sh"

if ofbiz_up; then echo "OFBiz already runs: ${OFBIZ_URL}"; exit 0; fi
if [ ! -d "${OFBIZ_DIR}/runtime/data/derby/ofbiz" ]; then "$(dirname "$0")/install-ofbiz.sh"; fi
write_derby_properties

cd "${OFBIZ_DIR}"
echo "Starting OFBiz (log: ${OFBIZ_LOG})..."
nohup ./gradlew --no-daemon ofbiz > "${OFBIZ_LOG}" 2>&1 &

for i in $(seq 1 120); do
  if ofbiz_up; then echo "OFBiz is up: ${OFBIZ_URL}/ecommerce/control/main"; exit 0; fi
  sleep 5
done
echo "OFBiz did not start in 10 minutes, see ${OFBIZ_LOG}" >&2
exit 1
