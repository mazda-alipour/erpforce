#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cp -n "$ROOT/.env.example" "$ROOT/.env" 2>/dev/null || true
docker compose -f "$ROOT/docker-compose.yml" up -d --build
docker compose -f "$ROOT/docker-compose.yml" ps
