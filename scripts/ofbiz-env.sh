#!/usr/bin/env bash
# Shared settings for the OFBiz scripts. Sourced, not executed.
#   OFBIZ_HOME       where OFBiz is installed      (default: <repo>/.ofbiz, git-ignored)
#   OFBIZ_VERSION    release to download            (default: 24.09.09, latest stable on 2026-12-04)
#   OFBIZ_JAVA_HOME  JDK 17 for OFBiz               (default: $JAVA_HOME)
REPO_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
OFBIZ_VERSION="${OFBIZ_VERSION:-24.09.09}"
OFBIZ_HOME="${OFBIZ_HOME:-${REPO_DIR}/.ofbiz}"
OFBIZ_DIR="${OFBIZ_HOME}/apache-ofbiz-${OFBIZ_VERSION}"
OFBIZ_SNAPSHOT="${OFBIZ_HOME}/derby-snapshot-${OFBIZ_VERSION}"
OFBIZ_LOG="${OFBIZ_HOME}/ofbiz.log"
OFBIZ_URL="https://localhost:8443"

if [ -n "${OFBIZ_JAVA_HOME:-}" ]; then
  export JAVA_HOME="${OFBIZ_JAVA_HOME}"
  export PATH="${JAVA_HOME}/bin:${PATH}"
fi

ofbiz_up() {
  curl -ks -o /dev/null -w '%{http_code}' "${OFBIZ_URL}/ecommerce/control/main" 2>/dev/null | grep -q '^200$'
}

# PIDs of the OFBiz JVM started from THIS install (other Java processes on the machine are left alone)
ofbiz_pids() {
  local pid
  for pid in $(pgrep -f "org.apache.ofbiz.base.start.Start" || true); do
    if tr '\0' ' ' < "/proc/${pid}/cmdline" 2>/dev/null | grep -q "${OFBIZ_DIR}"; then echo "${pid}"; fi
  done
  return 0
}

write_derby_properties() {
  # Derby network server inside the OFBiz JVM, so the desktop app can use the same DB over JDBC (localhost only)
  mkdir -p "${OFBIZ_DIR}/runtime/data/derby"
  cat > "${OFBIZ_DIR}/runtime/data/derby/derby.properties" <<'PROPS'
derby.drda.startNetworkServer=true
derby.drda.host=localhost
derby.drda.portNumber=1527
PROPS
}
