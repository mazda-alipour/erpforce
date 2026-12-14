# Phase 6 - CRM, HR, Office automation (report)

## What was built
- `crm-service`: contacts, leads (NEW/CONTACTED/QUALIFIED/LOST with guarded transitions), opportunities (amount + stage pipeline NEW/PROPOSAL/NEGOTIATION/WON/LOST), follow-ups (open list, completion) - tenant-scoped queries, guarded enum transitions.
- `hr-service`: employees (hire/terminate), attendance (per-day check-in/out with before/after validation and worked duration), leave requests (PENDING with single-decision approve/reject), monthly payslips (net = base + overtime - deductions, one per employee/month).
- `automation-office-service`: letters (INCOMING/OUTGOING/INTERNAL with sequential numbering, send/archive), referrals between users (receiver-only completion, per-user inbox), workflow definitions (ordered steps) and instances (advance until DONE, guard against finished runs).
- Scaffolding generator script (`scripts/gen_service_scaffold.py`) used for all three; compose wiring; RBAC route rules per service.

## How to run
- alone: `mvn -f services/pom.xml -pl crm-service -am spring-boot:run` (same for hr-service, automation-office-service)
- endpoints under `/api/v1/crm/...`, `/api/v1/hr/...`, `/api/v1/office/...`

## Test results (real)
- crm-service 6, hr-service 6, automation-office-service 5 tests passed.
- Full reactor: 178 Java tests, 0 failures, BUILD SUCCESS. Core pytest: 24.
- Fixed during TDD: missing `erp.jwt.secret` in generated service YAMLs (scaffold template updated), missing Map import, tenant-scoped list mock.

## Known limitations
- CRM is contact/lead/opportunity tracking only (no email campaigns); HR has no payroll tax rules (flat net calculation); office workflows are linear steps without conditions/approvals.
- No events published to core yet (automation event triggers wired in phase 7).

## Next phase
Phase 7 - agents and automation engine in core: tool registry, agent runtime with LLM, safety controls, approvals, audit trail, management API.
