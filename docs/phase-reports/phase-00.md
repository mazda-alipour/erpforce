# Phase 0 - Foundation (report)

## What was built
- Monorepo layout: `core/` (Python), `services/` (Maven reactor), `frontend/` (phase 10), `deploy/`, `scripts/`, `docs/`.
- `docker-compose.yml` wiring PostgreSQL (13 per-service databases via init.sql), MongoDB, Redis, MinIO (+public/private buckets + CDN seeding), Loki, Promtail (docker SD + json pipeline), Grafana (provisioned datasource + dashboard), nginx (CDN cache proxy), core, auth-service. One-command startup: `scripts/dev-up.sh`.
- `.env.example` with every configuration variable required by the product spec (DBs per service, Redis, Mongo, MinIO, JWT, farazsms, Google OAuth, payment gateway, Loki, service URLs, scheduler intervals, AI_* , agent limits). Dev `.env` generated from it.
- Java shared library `common-security`: `ErrorResponse`, `PageResponse`, `ApiException` + typed exceptions, `GlobalExceptionHandler` (uniform error shape with request id), `CorrelationFilter` (X-Request-Id/X-Tenant-Id + MDC), `JwtVerifier` (HS256, shared claims sub/tid/roles/perms), `AuthFilter` (route rules, permission enforcement, AuthContext thread-local), `SecurityConfigSupport`, shared `logback-spring.xml` (JSON logs, labels: service/level/tenant/requestId).
- core (Python/FastAPI) skeleton: config from env only, JSON logging with Loki push handler, `ServiceRegistry` with health probing, correlation middleware, `/api/v1/health`, `/api/v1/system/status`, OpenAPI docs.
- auth-service skeleton: Spring Boot app, health endpoint, datasource (H2 local / PG in compose), Redis config, JWT config, Dockerfile (multi-stage Maven), shared test runner `scripts/run-all-tests.sh`.

## How to run
- Full platform: `cp .env.example .env` then `scripts/dev-up.sh` (requires Docker).
- core alone: `cd core && uvicorn app.main:app --port 8080`
- auth alone: `source tools/env.sh && mvn -f services/pom.xml -pl auth-service -am spring-boot:run`
- All tests: `scripts/run-all-tests.sh`

## Test results (real)
- core (pytest): 11 passed.
- Java (Maven reactor): common-security 15 passed (JwtVerifier 5, AuthFilter 5, CorrelationFilter 3, GlobalExceptionHandler 2), auth-service 2 passed (health contract + context boot on H2). BUILD SUCCESS.

## Known limitations
- Docker is not available inside this sandbox: compose/orchestration was authored but not executed here; services are tested standalone (unit/web-layer, H2/mocks). End-to-end compose bring-up is documented for any Docker machine and re-checked in phase 12.
- Loki shipping is implemented per the documented Loki HTTP push API and enabled when `LOKI_URL` is set; it was not exercised against a live Loki in this sandbox.
- Testcontainers not used (no Docker in sandbox); repository-level tests use H2 where applicable.

## Next phase
Phase 1 - core gateway proxying with JWT verification + full auth-service (tenants, RBAC roles/users, SMS OTP simple & pattern, Google login, refresh rotation, rate limiting).
