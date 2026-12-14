# Phase 4 - Accounting service (report)

## What was built
- `accounting-service` (Java/Spring Boot, own PostgreSQL schema): fiscal years (overlap-protected, closable), chart of accounts (typed ASSET/LIABILITY/EQUITY/INCOME/EXPENSE, unique codes per fiscal year), journal entries (draft → post with balance validation, per-year sequential numbering, fiscal-year range guards), sales/purchase invoices with automatic balanced postings (AR/SALES/TAX and EXPENSE/TAX/AP), receipts & payments with automatic postings and invoice settlement, cheques (received/issued with deposit → clear → journal posting, bounce, guards), banks & cash drawers linked to GL accounts, reports: trial balance (per account debit/credit/balances), general ledger (running balance) and party subsidiary ledger (تفصیلی) using the party dimension on journal lines.
- REST: `/api/v1/accounting/{fiscal-years,accounts,journal-entries,invoices,payments,cheques,bank-accounts,reports/...}` with RBAC route rules (`accounting.read`/`accounting.write`), OpenAPI, shared error shape.
- Compose wiring + Dockerfile.

## How to run
- alone: `mvn -f services/pom.xml -pl accounting-service -am spring-boot:run` (H2 default, PG in compose)
- example flow: create fiscal year → create accounts (1101/2101/2103/4001/5101/1102/2102) → create bank account → sales invoice → receipt → cheque deposit/clear → trial balance.

## Test results (real)
- accounting-service: 31 tests passed (fiscal years 4, accounts 3, journal 6, invoices 4, payments 4, cheques 6, reports 4).
- Full reactor: 152 Java tests, 0 failures, BUILD SUCCESS. Core pytest: 24.

## Known limitations
- Invoice lines exist in trade-service; accounting invoices post as single subtotal/tax lines (documented simplification for phase 5 to resolve via cross-service invoicing).
- No closing-entry automation; no cost centers; no FX.
- Repos exercised through H2/mocks in this sandbox (no Docker).

## Next phase
Phase 5 - inventory-service + trade-service with cross-service effects (invoice confirm → accounting journal via REST + stock movements via REST) and remote import sinks.
