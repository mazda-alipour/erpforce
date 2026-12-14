# Phase 9 - Billing, reporting, support (report - PARTIALLY VERIFIED)

## What was built
- `billing-service`: plans (seeded `basic`/`pro` at startup), subscriptions per tenant (single active, cancel/re-subscribe), platform invoices issued from plan price, `PaymentGateway` interface with a `ZarinpalGateway` implementation of the documented zarinpal v4 REST API (request + verify, merchant id from env; clear error when unconfigured), pay flow (initiate -> store paymentRef -> callback verify -> mark PAID), RBAC route rules, compose wiring.
- `reporting-service`: cross-module overview (customers/products/invoices counts + sales revenue) pulled from trade/inventory/accounting with the CALLER's bearer token forwarded, CSV export endpoint for customers/products/invoices, RBAC rules, compose wiring.
- `support-service`: tickets (subject/priority/status OPEN->ANSWERED->CLOSED), ticket messages (USER/AGENT/Support), per-user ownership guards, history ordering, RBAC rules, compose wiring.
- core: agentic support chat - `POST /api/v1/support/chat` runs a built-in `support-assistant` agent (read-only tools + `create_ticket` tool that opens a ticket in support-service and posts the user's message into it). Uses the same runtime, limits and audit as phase 7.

## Test results (real)
- billing-service: 6/6 passed (subscription lifecycle, cancel/re-subscribe, invoice from plan price, pay + callback verification incl. failed-verification path).
- support-service: 5/5 passed (ownership guard, message history ordering, close, per-user listing).
- reporting-service: 5/5 passed (the earlier failing assertion was fixed).
- Final full-suite verification (phase 12): `scripts/run-all-tests.sh` → ALL TEST SUITES PASSED (293 tests).

## Known limitations
- Single payment gateway (Zarinpal, documented API) behind the interface; selection-by-name via config is a small addition.
- Reporting aggregates counts/revenue only (no charts or date filters yet).
- Support chat history lives in support-service; agent conversation state remains in the in-memory store until phase 12 persistence.

## Next phase (NOT STARTED)
Phase 10 - Next.js frontend (all pages from the spec, RTL, tests).
