#!/usr/bin/env bash
# Recurring tasks (see ops/periodic/run_all.py). Same as cron runs them.
#   scripts/periodic.sh --list           → tasks and their schedules
#   scripts/periodic.sh dns_sync         → run one task now
#   scripts/periodic.sh all --dry-run    → rehearse everything
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
exec python3 -m ops.periodic.run_all "$@"
