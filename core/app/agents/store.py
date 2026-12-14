"""AgentStore: persists agents, runs, approvals, audit events and hourly counters (Mongo or in-memory)."""
import time
from typing import Any


class AgentStore:
    def __init__(self):
        self._agents: dict[str, dict] = {}
        self._runs: dict[str, dict] = {}
        self._approvals: dict[str, dict] = {}
        self._audit: dict[str, list[dict]] = {}
        self._counters: dict[tuple, tuple[int, int]] = {}

    def save_agent(self, agent: dict) -> dict:
        agent_id = agent.get("id") or f"agent-{len(self._agents) + 1}"
        agent["id"] = agent_id
        self._agents[agent_id] = agent
        return agent

    def get_agent(self, agent_id: str) -> dict | None:
        return self._agents.get(agent_id)

    def list_agents(self, tenant_id: str | None = None) -> list[dict]:
        agents = list(self._agents.values())
        if tenant_id:
            agents = [a for a in agents if a.get("tenant_id") in (None, tenant_id)]
        return agents

    def save_run(self, run: dict) -> dict:
        run_id = run.get("id") or f"run-{len(self._runs) + 1}"
        run["id"] = run_id
        self._runs[run_id] = run
        return run

    def get_run(self, run_id: str) -> dict | None:
        return self._runs.get(run_id)

    def list_runs(self, agent_id: str) -> list[dict]:
        return [r for r in self._runs.values() if r.get("agent_id") == agent_id]

    def append_audit(self, run_id: str, event: dict) -> None:
        event = dict(event, at=time.time())
        self._audit.setdefault(run_id, []).append(event)

    def audit_of(self, run_id: str) -> list[dict]:
        return list(self._audit.get(run_id, []))

    def save_approval(self, approval: dict) -> dict:
        approval_id = approval.get("id") or f"appr-{len(self._approvals) + 1}"
        approval["id"] = approval_id
        self._approvals[approval_id] = approval
        return approval

    def get_approval(self, approval_id: str) -> dict | None:
        return self._approvals.get(approval_id)

    def list_approvals(self, status: str | None = None) -> list[dict]:
        approvals = list(self._approvals.values())
        if status:
            approvals = [a for a in approvals if a.get("status") == status]
        return approvals

    def increment_hourly(self, key: tuple) -> int:
        current_window = int(time.time() // 3600)
        stored_window, count = self._counters.get(key, (current_window, 0))
        if stored_window != current_window:
            stored_window, count = current_window, 0
        count += 1
        self._counters[key] = (stored_window, count)
        return count

    def request_kill(self, run_id: str) -> bool:
        run = self._runs.get(run_id)
        if run is None:
            return False
        run["kill_requested"] = True
        return True

    def kill_requested(self, run_id: str) -> bool:
        run = self._runs.get(run_id)
        return bool(run and run.get("kill_requested"))

    def to_mongo_document(self, doc: dict[str, Any]) -> dict:
        return doc
