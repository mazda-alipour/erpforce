#!/usr/bin/env bash
# Fills the running stack with mock/demo data (services, databases, CDN, blog, search).
# Only acts when .env sets MOC_DATA=true (or MOCK_DATA=true); otherwise it says so and exits 0.
#
#   scripts/mock-data.sh                  → every seed step (blog, erp, search)
#   scripts/mock-data.sh blog             → one step (blog|erp|search|all)
#   scripts/mock-data.sh all --dry-run    → print the calls without sending them
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
exec python3 -m ops.mock "$@"
