# ERP Platform (سامانه یکپارچه ایرانی)

A microservice ERP for Iranian businesses: accounting, inventory, trade, CRM, HR, office automation,
import from other Iranian software (Excel/CSV adapters for 36 named products), safe AI agents and
automations, billing with an Iranian payment gateway, and a Persian RTL frontend.

## Architecture

```mermaid
flowchart LR
    U[User] --> FE[frontend Next.js RTL]
    FE --> CORE[core FastAPI gateway]
    CORE --> AUTH[auth-service]
    CORE --> FILE[file-service]
    CORE --> NOTIF[notification-service]
    CORE --> ACC[accounting-service]
    CORE --> INV[inventory-service]
    CORE --> TRD[trade-service]
    CORE --> CRM[crm-service]
    CORE --> HR[hr-service]
    CORE --> OFF[automation-office-service]
    CORE --> INT[integration-service]
    CORE --> BIL[billing-service]
    CORE --> REP[reporting-service]
    CORE --> SUP[support-service]
    TRD --> ACC
    TRD --> INV
    INT --> TRD
    INT --> INV
    AGENTS[agent runtime + automation engine in core] --> LLM[AI_BASE_URL OpenAI-compatible]
    AUTH --> PG[(PostgreSQL own DB each)]
    ACC --> PG
    INV --> PG
    TRD --> PG
    INT --> MG[(MongoDB staging)]
    CORE --> MG
    AUTH --> RD[(Redis OTP/rate limit)]
    FILE --> MIO[(MinIO CDN + private docs)]
    NGINX[nginx] --> MIO
    LOKI[Loki + Promtail] --> GRAF[Grafana]
```

- **core** (Python/FastAPI): gateway `/api/v1/gateway/{service}/...`, service registry + status,
  agent runtime (tool allowlists, permission checks, dry-run, human approval for critical actions,
  step/cost/rate limits, kill switch, full audit), automation engine (event/manual/webhook triggers,
  conditions, pluggable actions), 6 auto-discovered periodic jobs, agentic support chat.
- **13 business services** (Java 21 / Spring Boot, Maven reactor in `services/`): database-per-service,
  REST + `/api/v1`, shared `common-security` (JWT verify, RBAC route rules, correlation id, error shape).
- **Observability**: JSON logs (service/level/tenant/requestId) → Loki → provisioned Grafana dashboard.
- **frontend** (Next.js/TypeScript): 15 RTL pages (landing, login, dashboard, 6 module screens, import
  wizard, agents, automations, status, support chat, billing), talks only to core.

## Run

```bash
cp .env.example .env      # fill JWT_SECRET, MINIO keys, FARAZSMS_*, GOOGLE_*, ZARINPAL_*, AI_*
scripts/dev-up.sh         # docker compose up -d --build
```

Frontend dev: `cd frontend && npm install && npm run dev` (http://localhost:3000).
Core alone: `cd core && uvicorn app.main:app --port 8080`.
A service alone: `mvn -f services/pom.xml -pl auth-service -am spring-boot:run` (H2 default; set
`SPRING_DATASOURCE_URL` for PostgreSQL, `REDIS_URL`, `MINIO_ENDPOINT` as needed).

All tests (Java + Python + frontend): `scripts/run-all-tests.sh`.

## Key endpoints

| Area | Endpoint |
| --- | --- |
| Login | `POST /api/v1/auth/login` → OTP → `POST /api/v1/auth/verify`; `POST /api/v1/auth/google` |
| Gateway | `ANY /api/v1/gateway/{service}/{path}` (caller token forwarded) |
| Import wizard | `POST /api/v1/gateway/integration/imports/sessions` → `/mapping` → `/preview` → `/validate` → `/commit` |
| Agents | `POST /api/v1/agents`, `POST /api/v1/agents/{id}/run`, `GET/POST /api/v1/agents/approvals` |
| Automations | `POST /api/v1/automations`, `POST /api/v1/events`, `/api/v1/automations/webhook/{secret}` |
| Status | `GET /api/v1/system/status` |
| Support chat | `POST /api/v1/support/chat` |
| Billing | `/api/v1/gateway/billing/subscribe`, `/gateway/billing/pay` (Zarinpal) |

## Extension guides

### Add a service
1. Generate the scaffold: `python3 scripts/gen_service_scaffold.py '[{"artifact":"x-service","package":"x","app_class":"XServiceApplication","security_class":"XSecurityConfig","description":"...","db":"xdb","port":"8114","permission":"x.read"}]'`
2. Add entities/repositories/services/controllers; append `x_db` to `deploy/postgres/init.sql`; add the
   module to `services/pom.xml`, a Dockerfile `COPY` line, a compose block, and a core route in
   `core/app/main.py#build_registry`. JWT, RBAC, error shape and logging are inherited.

### Add an import adapter (named software)
1. Add `services/integration-service/src/main/resources/profiles/<product>-<entity>.json`
   (code, displayName, entityType, filenameHints, headerHints, columns).
2. Add a fixture `src/test/resources/fixtures/<code>.csv`; `ProfileAdaptersTest` verifies it.
No code changes needed — see `docs/adapters.md`.

### Add an agent tool
Implement `Tool` (name, description, input schema, required permission, risk read/write/critical) in
`core/app/agents/tools_erp.py` and register it in `register_all()`. Critical tools automatically
require human approval; the tool appears in `/api/v1/agents/tools` for per-agent allowlists.

### Add an automation action
Subclass `Action` with a `type` and `execute(params, event)` in `core/app/automations/actions.py`
using `@register_action`; it is instantly usable in automation rules.

## Docs

- `docs/phase-reports/phase-00.md … phase-12.md` — per-phase build log with real test results
- `docs/adapters.md` — supported software matrix (file-based vs direct)
- `docs/BACKUPS.md` — backup/restore notes
