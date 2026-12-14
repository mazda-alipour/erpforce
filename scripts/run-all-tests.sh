#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
source /home/z/my-project/tools/env.sh 2>/dev/null || true

echo "== Python core tests =="
(cd "$ROOT/core" && python3 -m pytest -q)

echo "== Java services tests =="
mvn -s /home/z/my-project/tools/maven-settings.xml \
    -Dmaven.repo.local=/home/z/my-project/tools/.m2 \
    -f "$ROOT/services/pom.xml" test

if [ -d "$ROOT/frontend/node_modules" ]; then
  echo "== Frontend tests =="
  (cd "$ROOT/frontend" && npx vitest run)
fi

echo "ALL TEST SUITES PASSED"
