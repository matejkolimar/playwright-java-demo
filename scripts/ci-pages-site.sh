#!/usr/bin/env bash
# CI only: builds the GitHub Pages site from two Allure reports, so neither workflow overwrites the other one.
#   /                 main report      (artifact "allure-report" of ui-tests.yml, branch main)
#   /demo-zlyhanie/   failure demo     (artifact "demo-zlyhanie-report" of demo-zlyhanie.yml)
# Usage: scripts/ci-pages-site.sh <main|demo> <dir with this run's report> <site dir>
# The other report is taken from the newest artifact of the other workflow. Needs gh and GH_TOKEN.
set -euo pipefail
MODE="$1"; OWN="$2"; SITE="$3"
REPO="${GITHUB_REPOSITORY}"
mkdir -p "${SITE}"

fetch() {   # <artifact name> <target dir>
  local id
  id="$(gh api "repos/${REPO}/actions/artifacts?name=$1&per_page=50" \
        --jq '[.artifacts[] | select(.expired == false and .workflow_run.head_branch == "main")][0].id // empty')"
  [ -n "${id}" ] || return 1
  mkdir -p "$2"
  gh api "repos/${REPO}/actions/artifacts/${id}/zip" > /tmp/report.zip
  unzip -q -o /tmp/report.zip -d "$2"
}

placeholder() {   # <target dir> <text>
  mkdir -p "$1"
  printf '<!doctype html><meta charset="utf-8"><title>Allure</title><p>%s</p>\n' "$2" > "$1/index.html"
}

if [ "${MODE}" = "main" ]; then
  cp -r "${OWN}/." "${SITE}/"
  fetch demo-zlyhanie-report "${SITE}/demo-zlyhanie" \
    || placeholder "${SITE}/demo-zlyhanie" "Demo report ešte nie je. Spusti workflow „Demo – zámerne padajúci test“ (Actions, Run workflow)."
else
  fetch allure-report "${SITE}" || placeholder "${SITE}" "Hlavný report ešte nie je."
  rm -rf "${SITE}/demo-zlyhanie"
  mkdir -p "${SITE}/demo-zlyhanie"
  cp -r "${OWN}/." "${SITE}/demo-zlyhanie/"
fi
echo "Pages site:"; ls "${SITE}"
