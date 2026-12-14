"""Support chat: agentic assistant over the user's allowed data with ticket creation."""
import os

from fastapi import APIRouter, HTTPException, Request

from app.agents.llm import LlmError
from app.agents.registry import ToolRegistry
from app.agents.tools import Tool, ToolResult, ToolRisk
from app.agents.tools_erp import service_url

SUPPORT_AGENT_NAME = "support-assistant"


class CreateTicketTool(Tool):
    name = "create_ticket"
    description = "Create a support ticket for the current user describing their problem."
    required_permission = "support.write"
    risk = ToolRisk.WRITE
    input_schema = {"type": "object", "required": ["subject"],
                    "properties": {"subject": {"type": "string"}, "body": {"type": "string"}}}

    def execute(self, context, args):
        headers = {}
        if context.access_token:
            headers["Authorization"] = f"Bearer {context.access_token}"
            headers["X-Tenant-Id"] = context.tenant_id
        body = {"subject": args["subject"], "priority": "NORMAL"}
        ticket = httpx_post(service_url("support") + "/api/v1/support/tickets", headers, body)
        if not ticket.get("ok"):
            return ticket
        ticket_body = args.get("body")
        if ticket_body:
            ticket_id = (ticket.get("data") or {}).get("id")
            httpx_post(service_url("support") + f"/api/v1/support/tickets/{ticket_id}/messages",
                       headers, {"body": ticket_body, "authorType": "USER"})
        return ticket


def httpx_post(url, headers, body):
    import httpx

    try:
        response = httpx.post(url, headers=headers, json=body, timeout=15.0)
        if response.status_code >= 400:
            return ToolResult(ok=False, error=f"HTTP {response.status_code}")
        return ToolResult(ok=True, data=response.json())
    except httpx.HTTPError as exc:
        return ToolResult(ok=False, error=str(exc))


def register_support_tools() -> None:
    ToolRegistry.register(CreateTicketTool())


def build_support_chat_router(store, runtime, verifier) -> APIRouter:
    router = APIRouter(prefix="/api/v1/support", tags=["support-chat"])

    @router.post("/chat")
    def chat(request: Request, body: dict):
        from app.api.agents_api import require_auth

        context = require_auth(request, verifier)
        agent = store.get_agent("support-assistant")
        if agent is None:
            agent = store.save_agent({
                "id": "support-assistant",
                "tenant_id": None,
                "name": SUPPORT_AGENT_NAME,
                "description": "ERP usage helper with read-only tools and ticket creation",
                "tools": ["customers_list", "stock_level", "create_ticket"],
                "dry_run": False,
                "enabled": True,
            })
        if not agent.get("enabled", True):
            raise HTTPException(status_code=409, detail="support assistant disabled")
        access_token = (request.headers.get("Authorization") or "").removeprefix("Bearer ").strip()
        try:
            return runtime.run_agent(agent, context.tenant_id, context.user_id,
                                     set(context.permissions), access_token,
                                     body.get("message", ""))
        except LlmError as exc:
            raise HTTPException(status_code=503, detail=str(exc)) from exc

    return router
