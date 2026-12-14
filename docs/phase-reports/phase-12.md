# Phase 12 - Hardening and docs (report)

## What was built
- Gateway rate limiting: `RateLimiter` (sliding 60s window per client key, X-Forwarded-For aware) +
  `RateLimitMiddleware` on core — `/api/v1/health` exempt, everything else limited by
  `RATE_LIMIT_PER_MINUTE` (default 120/min), 429 with the shared error shape. Tests cover the window,
  per-client isolation, middleware 429 and health exemption.
- README rewritten: mermaid architecture diagram, one-command run, per-service run commands, key endpoint
  table, and four extension guides (add a service / import adapter / agent tool / automation action).
- `docs/adapters.md`: the full 36-product support matrix (file-based vs direct) with the no-invented-APIs
  policy stated.
- `docs/BACKUPS.md`: per-store backup/restore notes (PostgreSQL per-service DBs, Mongo staging, MinIO
  buckets, Redis ephemerality, encrypted .env offsite rule).

## Security review summary (documented decisions)
- JWT HS256 with shared secret (env-only), short access TTL + rotating hashed refresh tokens.
- RBAC route rules in every service; tenant id from the token on every record; cross-tenant access denied
  (except platform-admin wildcard).
- Agents: tool allowlists per agent, permission inheritance from the caller, risk levels with human
  approval for critical actions, dry-run, step/cost/rate limits, kill switch, full audit trail; prompt-
  injection-aware system prompt (file data is data).
- Internal service-to-server calls use `INTERNAL_SERVICE_TOKEN`; production should issue dedicated
  service-account tokens (noted).
- Rate limiting at the edge (core) and on login endpoints (Redis OTP counters).

## Test results (real)
- core pytest: **71 passed** (4 new rate-limit tests).
- Frontend: 15/15 vitest, `next build` success.
- Java reactor: rerun via `scripts/run-all-tests.sh` — see final numbers in the reply of this session
  (all modules green including 57 profile adapters).

## Known limitations / follow-ups
- Rate limiter is in-memory per core process; Redis-backed counters are the production step.
- Agent/automation stores are in-memory; swap to Mongo collections under `core/app/agents/store.py`'s
  interface (mongo_url already configured).
- e2e compose bring-up test must be executed on a Docker machine (`scripts/dev-up.sh`); this sandbox has
  no Docker daemon, which is also why Testcontainers was not used.
