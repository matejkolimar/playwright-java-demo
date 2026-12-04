#!/usr/bin/env bash
# Clones, builds and starts Spring PetClinic locally (in-memory H2 DB, fresh data on every start).
#   scripts/start-petclinic.sh          -> http://localhost:8081
#   PETCLINIC_PORT=9090 scripts/start-petclinic.sh
# Needs Java 17+ and git. Stop it with scripts/stop-petclinic.sh
set -euo pipefail
cd "$(dirname "$0")/.."

PORT="${PETCLINIC_PORT:-8081}"
DIR=".petclinic"

if [ ! -d "${DIR}" ]; then
  git clone --depth 1 https://github.com/spring-projects/spring-petclinic.git "${DIR}"
fi

JAR=$(ls ${DIR}/target/spring-petclinic-*.jar 2>/dev/null | head -1 || true)
if [ -z "${JAR}" ]; then
  echo "Building PetClinic (first run takes a few minutes)..."
  (cd "${DIR}" && ./mvnw -q -DskipTests package)
  JAR=$(ls ${DIR}/target/spring-petclinic-*.jar | head -1)
fi

if curl -fs "http://localhost:${PORT}" >/dev/null 2>&1; then
  echo "Something already runs on port ${PORT}, assuming it is PetClinic."
  exit 0
fi

nohup java -jar "${JAR}" --server.port="${PORT}" > "${DIR}/petclinic.log" 2>&1 &
echo $! > "${DIR}/petclinic.pid"

for i in $(seq 1 60); do
  if curl -fs "http://localhost:${PORT}" >/dev/null 2>&1; then
    echo "PetClinic is up: http://localhost:${PORT}"
    exit 0
  fi
  sleep 2
done
echo "PetClinic did not start, see ${DIR}/petclinic.log" >&2
exit 1
