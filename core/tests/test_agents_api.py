"""Tests for the agents and automations management APIs."""
import jwt
import pytest
from fastapi.testclient import TestClient

import app.main as main_module
from app.agents.registry import ToolRegistry
from app.config import Settings
from app.main import create_app

SECRET = "test-secret-key-at-least-32-bytes!!"


def bearer(tid="tenant-1", perms=None):
    import time

    claims = {"iss": "erp-auth", "sub": "user-1", "tid": tid,
              "roles": [], "perms": perms or ["*"], "exp": int(time.time()) + 3600}
    return jwt.encode(claims, SECRET, algorithm="HS256")


class ScriptedLlm:
    def __init__(self):
        self.script = []

    @property
    def configured(self):
        return True

    def chat(self, messages, tools=None, temperature=0.2):
        return self.script.pop(0)


@pytest.fixture()
def client(monkeypatch):
    settings = Settings(log_level="WARNING", jwt_secret=SECRET, jwt_issuer="erp-auth")
    app = create_app(settings)
    return TestClient(app), main_module


def auth_headers(token):
    return {"Authorization": f"Bearer {token}"}


def test_agent_crud_and_tool_listing(client):
    tc, _ = client
    tools = tc.get("/api/v1/agents/tools").json()
    assert any(tool["name"] == "customers_list" for tool in tools["tools"])
    agent = tc.post("/api/v1/agents", json={"name": "helper", "tools": ["customers_list"]},
                    headers=auth_headers(bearer())).json()
    assert agent["name"] == "helper"
    agents = tc.get("/api/v1/agents", headers=auth_headers(bearer())).json()
    assert len(agents["agents"]) == 1


def test_agent_run_requires_auth(client):
    tc, _ = client
    response = tc.post("/api/v1/agents/a1/run", json={"input": "x"})
    assert response.status_code == 401


def test_run_without_llm_config_fails_run(client):
    tc, _ = client
    agent = tc.post("/api/v1/agents", json={"name": "a"}, headers=auth_headers(bearer())).json()
    response = tc.post(f"/api/v1/agents/{agent['id']}/run", json={"input": "hi"},
                       headers=auth_headers(bearer()))
    assert response.status_code == 200
    assert response.json()["status"] == "FAILED"
    assert "AI_BASE_URL" in response.json()["error"]


def test_full_run_with_approval_flow(client, monkeypatch):
    tc, module = client

    from app.agents.tools import Tool as ToolBase

    class LookTool(ToolBase):
        name = "api_look"
        description = "read"
        required_permission = "api.read"
        risk = "read"
        input_schema = {"type": "object", "required": []}

        def execute(self, context, args):
            from app.agents.tools import ToolResult

            return ToolResult(ok=True, data={"ok": 1})

    class CriticalTool(ToolBase):
        name = "api_critical"
        description = "critical"
        required_permission = "api.read"
        risk = "critical"
        input_schema = {"type": "object", "required": []}

        def execute(self, context, args):
            from app.agents.tools import ToolResult

            return ToolResult(ok=True, data={"critical": True})

    monkeypatch.setattr(ToolRegistry, "_tools", {})
    ToolRegistry.register(LookTool())
    ToolRegistry.register(CriticalTool())

    scripted = ScriptedLlm()
    scripted.script = [
        {"message": {"tool_calls": [{"function": {"name": "api_critical", "arguments": {}}}]}},
        {"message": {"content": "all done"}, "prompt_tokens": 10, "completion_tokens": 5},
    ]
    main_module.RUNTIME.llm = scripted

    agent = tc.post("/api/v1/agents", json={"name": "a", "tools": ["api_critical", "api_look"]},
                    headers=auth_headers(bearer())).json()
    run = tc.post(f"/api/v1/agents/{agent['id']}/run", json={"input": "x"},
                  headers=auth_headers(bearer())).json()
    assert run["status"] == "WAITING_APPROVAL"
    pending = tc.get("/api/v1/agents/approvals", headers=auth_headers(bearer())).json()["approvals"]
    assert pending and pending[0]["status"] == "PENDING"
    resumed = tc.post(f"/api/v1/agents/approvals/{pending[0]['id']}/approve",
                      headers=auth_headers(bearer())).json()
    assert resumed["status"] == "COMPLETED"
    assert resumed["answer"] == "all done"
    audit = tc.get(f"/api/v1/agents/runs/{run['id']}/audit", headers=auth_headers(bearer())).json()
    types = [event["type"] for event in audit["audit"]]
    assert "approval_required" in types and "approval_decided" in types


def test_kill_endpoint(client, monkeypatch):
    tc, _ = client
    agent = tc.post("/api/v1/agents", json={"name": "a"}, headers=auth_headers(bearer())).json()
    from app.agents.store import AgentStore as S

    run = main_module.AGENT_STORE.save_run({"agent_id": agent["id"], "tenant_id": "tenant-1",
                                            "user_id": "user-1", "status": "RUNNING", "dry_run": False,
                                            "steps": 0, "prompt_tokens": 0, "completion_tokens": 0,
                                            "messages": []})
    response = tc.post(f"/api/v1/agents/runs/{run['id']}/kill", headers=auth_headers(bearer()))
    assert response.json() == {"killed": True}


def test_automation_api_and_webhook(client):
    tc, _ = client
    types = tc.get("/api/v1/automations/action-types").json()
    assert "log_event" in types["types"]
    rule = tc.post("/api/v1/automations", json={
        "name": "hook rule",
        "trigger": {"type": "webhook"},
        "actions": [{"type": "log_event", "params": {}}],
    }, headers=auth_headers(bearer())).json()
    assert rule["secret"]
    fired = tc.post(f"/api/v1/automations/webhook/{rule['secret']}", json={"a": 1}).json()
    assert fired["status"] == "DONE"
    assert tc.post("/api/v1/automations/webhook/no-such-secret", json={}).status_code == 404
    manual = tc.post(f"/api/v1/automations/{rule['id']}/run", json={}, headers=auth_headers(bearer())).json()
    assert manual["status"] == "DONE"


def test_events_endpoint_fires_automation(client):
    tc, _ = client
    rule = tc.post("/api/v1/automations", json={
        "name": "on event",
        "trigger": {"type": "event", "name": "invoice.overdue"},
        "actions": [{"type": "log_event", "params": {}}],
    }, headers=auth_headers(bearer())).json()
    fired = tc.post("/api/v1/events", json={"name": "invoice.overdue", "payload": {"status": "OVERDUE"}})
    assert fired.status_code == 200
    assert fired.json()["fired"] == "invoice.overdue"
    runs = tc.get(f"/api/v1/automations/{rule['id']}/runs", headers=auth_headers(bearer())).json()
    assert runs["runs"] and runs["runs"][-1]["status"] == "DONE"
