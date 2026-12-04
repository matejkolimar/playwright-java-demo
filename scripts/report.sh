#!/usr/bin/env bash
# Builds the Allure HTML report from target/allure-results.
# Downloads Allure CLI (free, open source) from Maven Central into .tools/ on first run. Needs Java 8+.
#   scripts/report.sh          -> target/allure-report/index.html (single file, opens without a server)
#   scripts/report.sh serve    -> starts a local server and opens the browser
set -euo pipefail
cd "$(dirname "$0")/.."

ALLURE_VERSION="${ALLURE_VERSION:-2.46.2}"
ALLURE_HOME=".tools/allure-${ALLURE_VERSION}"
RESULTS="target/allure-results"
REPORT="target/allure-report"

if [ ! -x "${ALLURE_HOME}/bin/allure" ]; then
  echo "Downloading Allure ${ALLURE_VERSION}..."
  mkdir -p .tools
  curl -fsSL -o ".tools/allure.zip" \
    "https://repo1.maven.org/maven2/io/qameta/allure/allure-commandline/${ALLURE_VERSION}/allure-commandline-${ALLURE_VERSION}.zip"
  unzip -q -o ".tools/allure.zip" -d .tools && rm ".tools/allure.zip"
fi

if [ ! -d "${RESULTS}" ]; then
  echo "No ${RESULTS}. Run the tests first: ./mvnw test" >&2
  exit 1
fi

# keep history (trend graphs) between local runs
if [ -d "${REPORT}/history" ]; then
  cp -r "${REPORT}/history" "${RESULTS}/" || true
fi

# environment.properties (Environment widget) is written by the tests themselves (BaseTest)

if [ "${1:-}" = "serve" ]; then
  exec "${ALLURE_HOME}/bin/allure" serve "${RESULTS}"
fi

# single file opens without a server (local use); CI sets ALLURE_SINGLE_FILE=0 for Pages, because it keeps the history folder
if [ "${ALLURE_SINGLE_FILE:-1}" = "1" ]; then SINGLE="--single-file"; else SINGLE=""; fi
"${ALLURE_HOME}/bin/allure" generate "${RESULTS}" -o "${REPORT}" --clean ${SINGLE}
echo "Report: ${REPORT}/index.html"
