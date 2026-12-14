# Phase 3 - Integration service (report)

## What was built
- Generic import pipeline in `integration-service` (Java): upload → detect adapter → parse → stage in MongoDB → apply mapping → validate → preview → commit → history.
- Parsers: delimiter-sniffing CSV (`,`, `;`, tab; quoted values; empty lines) and Excel `xls/xlsx` via Apache POI with merged-cell value propagation and multi-sheet support. ParserRegistry picks by extension.
- Normalization: `TextNormalizer` (Persian/Arabic digits ۰-۹/٠-٩ → ASCII, Arabic Yeh/Kaf/Teh-marbuta → Persian forms, zero-width removal, Arabic punctuation) and `JalaliDateConverter` (exact port of the jalaali algorithm, verified against the reference `jdatetime` library on 2000 random dates plus known Nowruz/leap-year dates).
- Canonical model: EntityType (PRODUCT/CUSTOMER/SUPPLIER/EMPLOYEE/CONTACT) with typed schemas; `ValueConverter` (text, decimal, integer, ISO and Jalali dates, boolean) with per-field error messages.
- Mapping: `MappingProfile` (source column → canonical field, header matching runs through the normalizer so Arabic/Persian header variants match), `MappingApplier` producing per-row canonical values, errors, unmapped columns and missing-required-fields report.
- Adapters: `ImportAdapter` plugin interface + `AdapterRegistry` (auto-detect or explicit code); `GenericCsvAdapter` and `GenericExcelAdapter` fully implemented; product adapters are thin profile-based subclasses (phase 11).
- Staging: MongoDB `import_sessions` + `import_rows` documents with status flow PARSED → MAPPED(_WITH_ERRORS) → COMMITTED/PARTIALLY_COMMITTED.
- Commit: pluggable `CommitSink` registry (one sink per entity type; trade/inventory sinks land in phase 5); commit forwards the caller's bearer token so target services enforce permissions; committing without a mapping or without a registered sink is a clear 409.
- RBAC: `import.read`, `import.write`, `import.commit` route rules; compose + Dockerfile wiring.

## How to run
- alone: `mvn -f services/pom.xml -pl integration-service -am spring-boot:run` (H2 + embedded-mongo absent → set MONGO_URI; tests use mocks)
- wizard flow: `POST /api/v1/imports/sessions` (multipart) → `POST .../mapping` → `GET .../preview` → `POST .../validate` → `POST .../commit`; adapters list at `GET /api/v1/imports/adapters`.

## Test results (real)
- integration-service: 47 tests passed (CSV 6, Excel 3, normalizer 8, Jalali 6, ValueConverter 9, MappingApplier 5, pipeline 6, adapter registry 4).
- Full reactor: 121 Java tests, 0 failures, BUILD SUCCESS. Core pytest still 24.
- Bugs found and fixed during TDD: CSV mark/reset bug, merged-cell propagation bug (row-scoped keying + row width), and a wrong remembered constant in the Jalali algorithm (caught by reference-library cross-check).

## Known limitations
- MongoDB is exercised through mocks in this sandbox (no Docker); real Mongo round-trip happens under compose.
- Named product adapters and their mapping profiles come in phase 11; only the generic adapters exist now.
- Import profiles are stored inline on the session; a saved-profile library is added with phase 11.

## Next phase
Phase 4 - accounting-service: fiscal years, chart of accounts, journal entries with balanced posting, invoices, receipts/payments, cheques, banks/cash, trial balance / general ledger / subsidiary ledger reports.
