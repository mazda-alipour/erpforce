"""Management APIs for agents, runs, approvals, audit and automation rules."""
from fastapi import APIRouter, HTTPException, Request

from app.agents.llm import LlmError
from app.agents.registry import ToolRegistry
from app.agents.runtime import AgentRuntime, AgentRuntimeError
from app.security import AuthContext, TokenVerifier


def require_auth(request: Request, verifier: TokenVerifier) -> AuthContext:
    try:
        context = verifier.verify_header(request.headers.get("Authorization"))
    except Exception as exc:
        raise HTTPException(status_code=401, detail=f"invalid token: {exc}") from exc
    if context is None:
        raise HTTPException(status_code=401, detail="missing bearer token")
    return context


def build_agents_router(store, runtime: AgentRuntime, verifier: TokenVerifier) -> APIRouter:
    router = APIRouter(prefix="/api/v1/agents", tags=["agents"])

    @router.get("/tools")
    def list_tools():
        return {"tools": ToolRegistry.specs()}

    @router.post("")
    def create_agent(request: Request, body: dict):
        context = require_auth(request, verifier)
        agent = store.save_agent({
            "tenant_id": context.tenant_id,
            "name": body.get("name", "unnamed agent"),
            "description": body.get("description", ""),
            "tools": body.get("tools"),
            "dry_run": bool(body.get("dry_run", False)),
            "enabled": body.get("enabled", True),
        })
        return agent

    @router.get("")
    def list_agents(request: Request):
        context = require_auth(request, verifier)
        return {"agents": store.list_agents(context.tenant_id)}

    @router.post("/{agent_id}/run")
    def run_agent(agent_id: str, request: Request, body: dict):
        context = require_auth(request, verifier)
        agent = store.get_agent(agent_id)
        if agent is None:
            raise HTTPException(status_code=404, detail="agent not found")
        if not agent.get("enabled", True):
            raise HTTPException(status_code=409, detail="agent disabled")
        access_token = (request.headers.get("Authorization") or "").removeprefix("Bearer ").strip()
        try:
            run = runtime.run_agent(agent, context.tenant_id, context.user_id,
                                    set(context.permissions), access_token,
                                    body.get("input", ""), dry_run=body.get("dry_run"))
        except AgentRuntimeError as exc:
            raise HTTPException(status_code=429, detail=str(exc)) from exc
        except LlmError as exc:
            raise HTTPException(status_code=503, detail=str(exc)) from exc
        return run

    @router.get("/{agent_id}/runs")
    def agent_runs(agent_id: str, request: Request):
        require_auth(request, verifier)
        return {"runs": store.list_runs(agent_id)}

    @router.get("/runs/{run_id}")
    def get_run(run_id: str, request: Request):
        require_auth(request, verifier)
        run = store.get_run(run_id)
        if run is None:
            raise HTTPException(status_code=404, detail="run not found")
        return run

    @router.post("/runs/{run_id}/kill")
    def kill_run(run_id: str, request: Request):
        require_auth(request, verifier)
        if not store.request_kill(run_id):
            raise HTTPException(status_code=404, detail="run not found")
        return {"killed": True}

    @router.get("/runs/{run_id}/audit")
    def run_audit(run_id: str, request: Request):
        require_auth(request, verifier)
        if store.get_run(run_id) is None:
            raise HTTPException(status_code=404, detail="run not found")
        return {"audit": store.audit_of(run_id)}

    @router.get("/approvals")
    def approvals(request: Request, status: str = "PENDING"):
        require_auth(request, verifier)
        return {"approvals": store.list_approvals(status)}

    @router.post("/approvals/{approval_id}/approve")
    def approve(approval_id: str, request: Request):
        context = require_auth(request, verifier)
        approval = store.get_approval(approval_id)
        if approval is None or approval["status"] != "PENDING":
            raise HTTPException(status_code=404, detail="pending approval not found")
        access_token = (request.headers.get("Authorization") or "").removeprefix("Bearer ").strip()
        return runtime.resume(approval["run_id"], approval_id, True, access_token)

    @router.post("/approvals/{approval_id}/reject")
    def reject(approval_id: str, request: Request):
        require_auth(request, verifier)
        approval = store.get_approval(approval_id)
        if approval is None or approval["status"] != "PENDING":
            raise HTTPException(status_code=404, detail="pending approval not found")
        return runtime.resume(approval["run_id"], approval_id, False, "")

    return router


def build_automations_router(store, engine, verifier: TokenVerifier) -> APIRouter:
    from app.automations.engine import ActionRegistry

    router = APIRouter(prefix="/api/v1/automations", tags=["automations"])

    @router.get("/action-types")
    def action_types():
        return {"types": ActionRegistry.types()}

    @router.post("")
    def create_automation(request: Request, body: dict):
        require_auth(request, verifier)
        rule = dict(body)
        rule["tenant_id"] = require_auth(request, verifier).tenant_id
        return store.save_automation(rule)

    @router.get("")
    def list_automations(request: Request):
        require_auth(request, verifier)
        return {"automations": store.list_automations()}

    @router.post("/{automation_id}/run")
    def run_manual(automation_id: str, request: Request, body: dict | None = None):
        require_auth(request, verifier)
        result = engine.run_manual(automation_id, body or {})
        if not result.get("ok", True) and result.get("error"):
            raise HTTPException(status_code=404, detail=result["error"])
        return result

    @router.get("/{automation_id}/runs")
    def automation_runs(automation_id: str, request: Request):
        require_auth(request, verifier)
        return {"runs": store.list_automation_runs(automation_id)}

    @router.delete("/{automation_id}")
    def delete_automation(automation_id: str, request: Request):
        require_auth(request, verifier)
        if not store.delete_automation(automation_id):
            raise HTTPException(status_code=404, detail="automation not found")
        return {"deleted": True}

    return router


def build_webhook_router(store, engine, verifier: TokenVerifier) -> APIRouter:
    router = APIRouter(prefix="/api/v1/automations", tags=["automations"])

    @router.post("/webhook/{secret}")
    def webhook(secret: str, body: dict | None = None):
        result = engine.run_webhook(secret, body or {})
        if result.get("error"):
            raise HTTPException(status_code=404, detail=result["error"])
        return result

    return router
