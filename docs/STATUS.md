# Build status — ALL 15 PHASES COMPLETE

Final verification: `scripts/run-all-tests.sh` → **ALL TEST SUITES PASSED**
(74 core pytest + ops pytest 14 + Java across 16 modules + 24 frontend vitest; `next build` also
compiles all routes).

| Phase | Scope | Report |
| --- | --- | --- |
| 0 | Foundation: monorepo, compose, observability, shared lib | phase-00.md |
| 1 | Core gateway + auth (RBAC, JWT, SMS OTP simple/pattern, Google) | phase-01.md |
| 2 | file-service (MinIO/CDN) + notification-service | phase-02.md |
| 3 | Integration: CSV/Excel, Persian normalization, Jalali, canonical models, staging | phase-03.md |
| 4 | Accounting (journals, invoices, payments, cheques, reports) | phase-04.md |
| 5 | Inventory + trade with cross-service effects + import sinks | phase-05.md |
| 6 | CRM, HR, office automation | phase-06.md |
| 7 | Agents (tools/approvals/limits/audit) + automation engine | phase-07.md |
| 8 | Periodic jobs with auto-discovery | phase-08.md |
| 9 | Billing (Zarinpal), reporting, support + agentic chat | phase-09.md |
| 10 | Next.js frontend: 15 RTL pages, wizard, agents panel, chat | phase-10.md |
| 11 | 57 named product adapters / 36 products + ERPNext direct connector | phase-11.md |
| 12 | Rate limiting, README architecture + extension guides, backups | phase-12.md |
| 13 | blog-service + SEO overhaul + provisioning/periodic ops | phase-13.md |
| 14 | Soft-glass design system: tokens, light/dark theme, RTL components, brand | phase-14.md |

## Environment caveats (documented honestly)
- This sandbox could not run the full `docker-compose` bring-up: the root filesystem is nearly full and
  the configured registry mirror cannot serve `minio/minio`, `grafana/promtail`, `grafana/grafana`.
  `docker compose config -q` is valid; run `scripts/dev-up.sh` on a real Docker machine.
- `AI_BASE_URL` / `AI_API_KEY` are left empty (owner-provided); agents fail with a clear error until set.
- farazsms endpoint paths follow the vendor's published scheme and should be confirmed against the
  owner's account docs (isolated in `common-security/.../FarazSmsClient.java`).
- Agent/automation stores are in-memory (swap point: `core/app/agents/store.py`); rate limiter is
  per-process (Redis upgrade point: `core/app/ratelimit.py`).
- Elasticsearch/Kibana (search) and Umami (analytics) are wired but were not exercised live here.

## How to continue
- Live stack: `cp .env.example .env` (fill secrets) → `scripts/setup.sh all` (DNS/TLS/nginx/search/mail/
  analytics) → `scripts/dev-up.sh` → open http://localhost:3300
- Periodic tasks: `scripts/install-periodic.sh` (or `scripts/periodic.sh`).
- Tests: `scripts/run-all-tests.sh`
- Pushes use the repo-local deploy key (`~/.ssh/id_ed25519_erpforce_deploy`, write access); `git push` works.
