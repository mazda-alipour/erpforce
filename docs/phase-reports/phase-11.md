# Phase 11 - Named software adapters (report)

## What was built
- `ImportProfile` (Jackson record) + `ProfileBasedFileAdapter`: a named-product adapter built purely from
  a JSON mapping profile — detection by filename hints (case-insensitive) or by header matching AFTER
  Persian/Arabic normalization (so Arabic-encoded exports like ي/ك match Persian headers).
- `ProfileAdapterLoader`: scans `classpath*:profiles/*.json` at boot and registers one adapter per file.
  Adding a product = adding one JSON file + one fixture, zero code changes.
- `AdapterRegistry` updated: profile adapters take detection priority, generic CSV/Excel adapters remain
  the fallback; `/api/v1/imports/adapters` now lists all named adapters.
- **57 mapping profiles across 36 named products** (see `docs/adapters.md` for the full matrix):
  Holoo, Sepidar (System/CRM/payroll), Dasht Hamkaran, Mahak, Shayegan, Rahkaran Hamkaran System,
  Parsian, Tarazneghar, Qiyas, Arpa, Fardad, Raiwerz, Amir ERP, Rahkaran (ERP/CRM/HR), Zana, Megapardaz,
  Rap ERP, Samitis, ERPNext, Didar, Payamgostar, Servo, Chargoon (CRM/HR), Sorkhe Dana, Sepidar CRM,
  Shenas, Tadbir, Faradid, web attendance, Didgah, Faragostar, Arian System — covering customer, supplier,
  product, employee and contact imports with Persian headers and Iranian data patterns.
- 57 CSV fixtures (Persian data, Persian digits, Jalali dates) under `src/test/resources/fixtures/`.
- **Direct connector**: `DirectConnector` interface + `ErpNextCustomerDirectConnector` using ERPNext's
  documented Frappe REST API (`/api/resource/Customer`, token auth) — the only vendor in the list with an
  open API; all others are file-based and `docs/adapters.md` states this explicitly per the
  no-invented-APIs rule.

## How to run
- Wizard: upload a product's export file → the correct named adapter is auto-detected (or pick its code
  explicitly) → preview/validate/commit targets trade/inventory through the remote sinks.
- ERPNext direct: set `ERP_NEXT` base URL + api key/secret in `.env` (see profile docs), then fetch rows.

## Test results (real)
- integration-service: **54/54 passed** including new `ProfileAdaptersTest` (5 tests run over ALL 57
  profiles: unique codes, every mapped target field exists in the canonical schema, every fixture parses,
  detects and maps with zero row errors, filename-hint priority, registry resolution) and
  `ErpNextDirectConnectorTest` (2 tests, documented request/response contract + unconfigured rejection).
- Bugs found and fixed during TDD: generics on the Frappe REST call, registry constructor compatibility.

## Known limitations
- Profiles encode representative export layouts; a vendor changing their export columns needs a profile
  edit (one JSON field) rather than code.
- Direct connectors: only ERPNext (documented API). For the other vendors no open API exists — nothing
  was invented; if a vendor publishes one, implement `DirectConnector`.

## Next phase
Phase 12 - hardening and documentation.
