# Phase 8 - Periodic jobs (report)

## What was built
- `app/jobs` package in core: `BaseJob` (async loop, interval from env-derived settings, graceful per-iteration error handling with logging, stop signal); `JobContext` (registry, settings, snapshot store, HTTP client factory carrying the internal service token).
- Six standalone class-based jobs, all auto-discovered by `JobLoader` via pkgutil package scanning and launched as asyncio tasks when core starts (stopped cleanly on shutdown):
  - `ServiceHealthCheckJob` - probes all services, updates the registry snapshots used by `/api/v1/system/status`.
  - `StatisticsCollectorJob` - record counts from trade/inventory/crm/hr into a snapshot.
  - `StockAlertJob` - low-stock detection (balance < threshold) firing `stock.low` automation events.
  - `OverdueReminderJob` - unpaid invoices older than 30 days firing `invoice.overdue` events (feeds the phase-7 automation engine).
  - `CacheWarmJob` - pre-fetches hot read endpoints.
  - `ImportProfileSyncJob` - snapshots the available import adapters.
- Events fired by jobs go through the core `/api/v1/events` endpoint, so automations can react to scheduled findings.

## How to run
- intervals come from `.env` (`SCHEDULER_*` variables); core start auto-launches everything, logs under `job.<name>`.
- `GET /api/v1/system/status` reflects health-check job results even between manual probes.

## Test results (real)
- core pytest: 67 passed (9 new job tests: loop resilience, discovery list, health/statistics/stock/overdue/cache/profile logic with mocked HTTP).
- Full runner: `scripts/run-all-tests.sh` → ALL TEST SUITES PASSED (67 pytest + 178 Java).
- Bug found and fixed during TDD: statistics job passed settings where the URL helper expected the job context.

## Known limitations
- Snapshots are in-memory (reset on restart); persistence via Mongo in phase 12.
- Stock/overdue scans use the internal service token and are capped (first 200 products) to keep cycles short.
- Multi-tenant scanning iterates what internal endpoints return (single-tenant dev default); true per-tenant fan-out is documented for phase 12.

## Next phase
Phase 9 - billing-service (plans, subscriptions, platform invoices, Zarinpal gateway behind an interface), reporting-service (cross-module dashboards/exports), support-service (tickets + chat history) and the agentic support chat in core.
