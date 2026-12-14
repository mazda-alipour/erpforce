# Phase 7 - Agents and automations (report)

## What was built
- Tool framework in core (`app/agents`): `Tool` abstract class declaring name/description/JSON schema/required permission/risk (read|write|critical); `ToolRegistry` with class-based registration (`register_tool` decorator / explicit), allowlist enforcement per agent, argument validation, permission checks (wildcard `*` supported), dry-run mode (read tools execute, write/critical tools return a simulated result).
- Built-in ERP tools (`tools_erp.py`, auto-registered at boot): `customers_list` (read), `stock_level` (read), `draft_journal_entry` (CRITICAL), `send_sms` (write) - all call the owning services over REST with the caller's bearer token.
- Agent runtime: OpenAI-compatible LLM client (`AI_BASE_URL`/`AI_API_KEY`/`AI_MODEL` from env only; clear failure when unset); loop with per-step allowlist checks, critical-tool human approval pause (`WAITING_APPROVAL` + resume after approve/reject), step limit, cost limit (token-based estimate), per-agent+tenant hourly rate limit, kill switch, prompt-injection-aware system prompt (file data is data), full audit trail (run_started, tool_call, tool_result, approval_required/decided, final_answer, limits, kills).
- Stores: `AgentStore` (agents, runs, approvals, audit, hourly counters) - in-memory now, same interface ready for Mongo swap in phase 12.
- Automations (`app/automations`): rules trigger->conditions->actions; triggers event (via `POST /api/v1/events`), manual, webhook (per-rule secret), schedule (phase 8 wires intervals); condition matcher (dot-path equals/contains); pluggable `Action` registry with `log_event`, `webhook_call`, `send_notification` (calls notification-service); per-rule run history.
- Management APIs: agents CRUD, run, list runs, kill, audit, approvals approve/reject, tool catalog; automations CRUD/manual run/run history/delete/webhook endpoint; RBAC via the same JWT verification as the gateway.
- Event ingest endpoint `POST /api/v1/events` for services to fire automation events.

## How to run
- configure `AI_BASE_URL`, `AI_API_KEY`, `AI_MODEL` in `.env`; without them agent runs fail with a clear error (automations still work).
- `POST /api/v1/agents {name, tools, dry_run}` -> `POST /api/v1/agents/{id}/run {input}` -> approve at `/api/v1/agents/approvals` for critical tools.
- automations: `POST /api/v1/automations` (trigger/conditions/actions) -> fire via event/webhook/manual.

## Test results (real)
- core pytest: 58 passed (tools 9, runtime 10, automations 8, agents API 7, gateway/security/registry/status/health 24).
- Full reactor: 178 Java tests, BUILD SUCCESS. One command (`scripts/run-all-tests.sh`) runs everything: ALL TEST SUITES PASSED.
- Bugs found and fixed during TDD: missing `global` declarations for app-level singletons, allowlist now checked before critical-pause decision, tolerant LLM usage parsing, engine return-shape bugs.

## Known limitations
- Stores are in-memory (restart loses agent/automation definitions); Mongo persistence lands with phase 12 hardening. Rate limiting/counters are per-process.
- Critical-action resume uses the approver's bearer token; token expiry mid-approval requires re-running.
- LLM tool-call loop executes one tool call per step (conservative; multi-call batching is future work).

## Next phase
Phase 8 - periodic jobs in core with auto-discovery and graceful error handling.
