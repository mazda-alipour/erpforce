#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
# Local maven/JDK only when present; the Java build needs JDK 21 (Mockito/ByteBuddy)
if [ -d /usr/lib/jvm/java-21-openjdk-amd64 ]; then export JAVA_HOME=${JAVA_HOME:-/usr/lib/jvm/java-21-openjdk-amd64}; fi

echo "== Python core tests =="
(cd "$ROOT/core" && python3 -m pytest -q)

echo "== Python ops tests (provisioning + periodic tasks) =="
python3 -m pytest "$ROOT/ops/tests" -q

echo "== Java services tests =="
mvn \
    -f "$ROOT/services/pom.xml" test

if [ -d "$ROOT/frontend/node_modules" ]; then
  echo "== Frontend tests =="
  (cd "$ROOT/frontend" && npx vitest run)
fi

echo "ALL TEST SUITES PASSED"
