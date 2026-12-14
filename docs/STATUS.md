# Build status — ALL 13 PHASES COMPLETE

Final verification: `scripts/run-all-tests.sh` → **ALL TEST SUITES PASSED**
(71 core pytest + 207 Java across 15 modules + 15 frontend vitest = 293 tests, 0 failures;
`next build` also compiles all 15 routes).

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

## Environment caveats (documented honestly)
- This sandbox has no Docker daemon: `docker-compose.yml` is authored but was not executed here; every
  service was verified standalone via unit/web-layer tests (H2, mocks, in-memory stores). Run
  `scripts/dev-up.sh` on any Docker machine for the live bring-up.
- `AI_BASE_URL` / `AI_API_KEY` are left empty (owner-provided); agents fail with a clear error until set.
- farazsms endpoint paths follow the vendor's published scheme and should be confirmed against the
  owner's account docs (isolated in `common-security/.../FarazSmsClient.java`).
- Agent/automation stores are in-memory (swap point: `core/app/agents/store.py`); rate limiter is
  per-process (Redis upgrade point: `core/app/ratelimit.py`).

## How to continue
- Live stack: `cp .env.example .env` (fill secrets) → `scripts/dev-up.sh` → open http://localhost:3000
- Tests: `scripts/run-all-tests.sh`
