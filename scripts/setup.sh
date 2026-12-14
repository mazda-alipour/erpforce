#!/usr/bin/env bash
# Initial provisioning of a deployment. Idempotent: safe to run again after any change.
#   scripts/setup.sh                → every step that applies to DOMAIN_MODE
#   scripts/setup.sh dns --dry-run  → one step, printing what it would do
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
exec python3 -m ops.setup "$@"
