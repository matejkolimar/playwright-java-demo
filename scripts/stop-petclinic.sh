#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
if [ -f .petclinic/petclinic.pid ]; then
  kill "$(cat .petclinic/petclinic.pid)" 2>/dev/null || true
  rm -f .petclinic/petclinic.pid
  echo "PetClinic stopped."
else
  echo "No PID file, nothing to stop."
fi
