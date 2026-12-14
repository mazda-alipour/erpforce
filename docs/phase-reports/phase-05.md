# Phase 5 - Inventory + Trade (report)

## What was built
- `inventory-service`: products (per-tenant unique SKU, price, barcode), warehouses, stock moves (IN/OUT with insufficient-stock guard), transfers (paired out+in), computed balances (per product, optionally per warehouse), stocktaking adjustments to counted quantities, movement history; `POST /api/v1/products/import-row` sink for the import pipeline (idempotent by SKU).
- `trade-service`: customers & suppliers (+`import-row` sinks), quotations (DRAFT→SENT→ACCEPTED/REJECTED with totals), sales invoices and purchase invoices with line items and sequential numbers; **confirmation triggers cross-service effects over REST**: per-line stock OUT (sales) / stock IN (purchase) in inventory-service and a balanced journal invoice in accounting-service; effect failures mark the invoice (effectsStatus=FAILED) and keep it DRAFT; internal service token (`INTERNAL_SERVICE_TOKEN`) authorizes the server-to-server calls.
- `integration-service`: `RemoteCommitSink` + wiring so import commit now delivers CUSTOMER/SUPPLIER rows to trade-service and PRODUCT rows to inventory-service over REST (with the caller's bearer token or the internal token), closing the loop from phase 3.
- RBAC rules (`inventory.read/write`, `trade.read/write/confirm`), compose wiring for both services, `INTERNAL_SERVICE_TOKEN` in `.env.example`.

## How to run
- alone: `mvn -f services/pom.xml -pl inventory-service -am spring-boot:run` (same for trade-service)
- flow: create product+warehouse → create customer → sales invoice draft → confirm (with fiscalYearId) → stock decremented + accounting journal created.

## Test results (real)
- inventory-service: 8 tests passed (stock rules 6, product uniqueness 2).
- trade-service: 7 tests passed (sales confirm effects incl. failure path 3, purchase confirm 1, quotation lifecycle 3).
- Full reactor: 167 Java tests, 0 failures, BUILD SUCCESS. Core pytest: 24.

## Known limitations
- Accounting invoice is posted as subtotal+tax summary (no line-level posting) - acceptable for phase 1 product goal; line-level GL mapping is a future extension.
- Confirmation is a two-call saga without automatic compensation (stock out succeeds, accounting fails → invoice FAILED with error, repair by retry endpoint in a later phase).
- Cross-service calls use a static `INTERNAL_SERVICE_TOKEN`; a dedicated service-account issuance flow is future work (documented in phase 12 security review).

## Next phase
Phase 6 - CRM, HR and office automation services (minimal but working).
