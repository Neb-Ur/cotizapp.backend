#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"

cd "${PROJECT_ROOT}"

mvn -q -DskipTests compile exec:java \
  -Dexec.mainClass=com.appconstruct.backendjava.tools.UpsertCpUsuarioCli \
  -Dexec.args="${*:-admin}"
