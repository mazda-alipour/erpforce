"""Tests for the agent runtime: scripted LLM loops, limits, approvals, kill and audit."""
import pytest

from app.agents.llm import LlmClient, LlmError
from app.agents.registry import ToolRegistry
from app.agents.runtime import AgentRuntime, AgentRuntimeError
from app.agents.store import AgentStore
from app.agents.tools import Tool, ToolResult, ToolRisk


class FakeLlm:
    def __init__(self, script):
        self.script = list(script)
        self.calls = 0

    @property
    def configured(self):
        return True

    def chat(self, messages, tools=None, temperature=0.2):
        self.calls += 1
        return self.script.pop(0)


class LookupTool(Tool):
    name = "lookup"
    description = "read tool"
    required_permission = "lookup.read"
    risk = ToolRisk.READ
    input_schema = {"type": "object", "required": []}

    def execute(self, context, args):
        return ToolResult(ok=True, data={"found": True})


class DangerousTool(Tool):
    name = "dangerous"
    description = "critical tool"
    required_permission = "dangerous.use"
    risk = ToolRisk.CRITICAL
    input_schema = {"type": "object", "required": []}

    def execute(self, context, args):
        return ToolResult(ok=True, data={"danger_done": True})


@pytest.fixture(autouse=True)
def tools(monkeypatch):
    monkeypatch.setattr(ToolRegistry, "_tools", {})
    ToolRegistry.register(LookupTool())
    ToolRegistry.register(DangerousTool())


def make_runtime(script, **kwargs):
    store = AgentStore()
    runtime = AgentRuntime(store, FakeLlm(script), **kwargs)
    return store, runtime


AGENT = {"id": "a1", "tenant_id": "t1", "tools": ["lookup", "dangerous"]}
PERMS = {"lookup.read", "dangerous.use"}


def tool_call(name, args=None):
    return {"message": {"tool_calls": [{"function": {"name": name, "arguments": args or {}}}]},
            "prompt_tokens": 10, "completion_tokens": 5}


def final(answer):
    return {"message": {"content": answer}, "prompt_tokens": 10, "completion_tokens": 5}


def test_read_tool_loop_completes_with_answer():
    store, runtime = make_runtime([tool_call("lookup"), final("done")])
    run = runtime.run_agent(AGENT, "t1", "u1", PERMS, "token", "find things")
    assert run["status"] == "COMPLETED"
    assert run["answer"] == "done"
    types = [e["type"] for e in store.audit_of(run["id"])]
    assert types == ["run_started", "tool_call", "tool_result", "final_answer"]


def test_tool_errors_are_reported_to_llm_not_raised():
    store, runtime = make_runtime([tool_call("dangerous"), final("ok")])
    run = runtime.run_agent({"id": "a1", "tools": ["lookup"]}, "t1", "u1", PERMS, "token", "x")
    audit = store.audit_of(run["id"])
    result_event = next(event for event in audit if event["type"] == "tool_result")
    assert result_event["result"]["ok"] is False
    assert run["status"] == "COMPLETED"


def test_critical_tool_pauses_for_approval_then_resumes():
    store, runtime = make_runtime([tool_call("dangerous"), final("after approval")])
    run = runtime.run_agent(AGENT, "t1", "u1", PERMS, "token", "do it")
    assert run["status"] == "WAITING_APPROVAL"
    assert run["pending_approval_id"]
    approvals = store.list_approvals("PENDING")
    assert approvals[0]["tool"] == "dangerous"
    run2 = runtime.resume(run["id"], approvals[0]["id"], True, "token")
    assert run2["status"] == "COMPLETED"
    audit = store.audit_of(run["id"])
    assert any(event["type"] == "approval_decided" and event["approved"] for event in audit)


def test_rejected_critical_action_continues_without_execution():
    store, runtime = make_runtime([tool_call("dangerous"), final("fine")])
    run = runtime.run_agent(AGENT, "t1", "u1", PERMS, "token", "do it")
    approval = store.list_approvals("PENDING")[0]
    run2 = runtime.resume(run["id"], approval["id"], False, "")
    assert run2["status"] == "COMPLETED"
    audit = store.audit_of(run["id"])
    assert not any(event["type"] == "tool_result" and event["tool"] == "dangerous" for event in audit)


def test_step_limit_stops_loop():
    scripted = [tool_call("lookup") for _ in range(10)]
    store, runtime = make_runtime(scripted + [final("never")], max_steps=2)
    run = runtime.run_agent(AGENT, "t1", "u1", PERMS, "token", "loop")
    assert run["status"] == "STEP_LIMIT_REACHED"


def test_cost_limit_stops_loop():
    scripted = [tool_call("lookup"), tool_call("lookup"), final("never")]
    store, runtime = make_runtime(scripted, max_cost_usd=0.000001)
    run = runtime.run_agent(AGENT, "t1", "u1", PERMS, "token", "x")
    assert run["status"] == "COST_LIMIT_REACHED"


def test_rate_limit_blocks_run_start():
    store, runtime = make_runtime([final("ok")] * 3, rate_limit_per_hour=2)
    runtime.run_agent(AGENT, "t1", "u1", PERMS, "token", "1")
    runtime.run_agent(AGENT, "t1", "u1", PERMS, "token", "2")
    with pytest.raises(AgentRuntimeError):
        runtime.run_agent(AGENT, "t1", "u1", PERMS, "token", "3")


def test_kill_marks_run_killed():
    store, runtime = make_runtime([tool_call("lookup")])
    run = store.save_run({"agent_id": "a1", "tenant_id": "t1", "user_id": "u1", "status": "RUNNING",
                          "permissions": ["lookup.read"], "dry_run": False, "steps": 0,
                          "prompt_tokens": 0, "completion_tokens": 0, "messages": [],
                          "kill_requested": True})
    result = runtime._loop(run, AGENT, ["lookup"], "u1", "token")
    assert result["status"] == "KILLED"
    assert any(event["type"] == "killed" for event in store.audit_of(run["id"]))


def test_unconfigured_llm_fails_run():
    store = AgentStore()
    runtime = AgentRuntime(store, LlmClient(None, None, None))
    run = runtime.run_agent(AGENT, "t1", "u1", PERMS, "token", "x")
    assert run["status"] == "FAILED"
    assert "AI_BASE_URL" in run["error"]


def test_allowlist_limits_tools_from_agent_spec():
    store, runtime = make_runtime([tool_call("dangerous"), final("ok")])
    run = runtime.run_agent({"id": "a2", "tools": ["lookup"]}, "t1", "u1", PERMS, "token", "x")
    audit = store.audit_of(run["id"])
    result_event = next(event for event in audit if event["type"] == "tool_result")
    assert result_event["result"]["ok"] is False
    assert "allowlist" in result_event["result"]["error"]
