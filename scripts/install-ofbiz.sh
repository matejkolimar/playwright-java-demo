#!/usr/bin/env bash
# Downloads Apache OFBiz, adds the Derby network server jar, loads demo data and saves a DB snapshot for fast resets.
# Takes ~5 min on a decent machine (download ~70 MB + Gradle build + demo data). Needs JDK 17, curl, unzip.
set -euo pipefail
source "$(dirname "$0")/ofbiz-env.sh"

java -version 2>&1 | head -1
mkdir -p "${OFBIZ_HOME}"

if [ ! -d "${OFBIZ_DIR}" ]; then
  ZIP="apache-ofbiz-${OFBIZ_VERSION}.zip"
  echo "Downloading ${ZIP}..."
  curl -fSL -o "${OFBIZ_HOME}/${ZIP}" "https://downloads.apache.org/ofbiz/${ZIP}" \
    || curl -fSL -o "${OFBIZ_HOME}/${ZIP}" "https://archive.apache.org/dist/ofbiz/${ZIP}"
  unzip -q "${OFBIZ_HOME}/${ZIP}" -d "${OFBIZ_HOME}"
  rm "${OFBIZ_HOME}/${ZIP}"
fi

cd "${OFBIZ_DIR}"

# derbynet = Derby network server (not in OFBiz by default)
if ! grep -q "derbynet" dependencies.gradle; then
  DERBY_VER=$(grep -oE "org.apache.derby:derby:[0-9.]+" dependencies.gradle | head -1 | cut -d: -f3)
  sed -i.bak "s|^\(\s*runtimeOnly 'org.apache.derby:derbytools:.*\)$|\1\n    runtimeOnly 'org.apache.derby:derbynet:${DERBY_VER}' // local demo: JDBC access for the desktop app|" dependencies.gradle
fi

[ -f gradle/wrapper/gradle-wrapper.jar ] || sh gradle/init-gradle-wrapper.sh

echo "Building OFBiz and loading demo data (a few minutes)..."
./gradlew --no-daemon -q cleanAll loadAll

write_derby_properties
rm -rf "${OFBIZ_SNAPSHOT}"
cp -r "${OFBIZ_DIR}/runtime/data/derby" "${OFBIZ_SNAPSHOT}"
echo "OFBiz installed in ${OFBIZ_DIR}, demo data snapshot in ${OFBIZ_SNAPSHOT}"
