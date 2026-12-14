"""FastAPI application factory of the core service: health, status aggregation and correlation middleware."""
import os
import uuid
from contextlib import asynccontextmanager

import httpx
from fastapi import FastAPI, Request, Response

from app.agents.llm import LlmClient
from app.agents.runtime import AgentRuntime
from app.agents.store import AgentStore
from app.automations.engine import AutomationEngine
from app.automations.store import AutomationStore
from app.config import Settings, load_settings
from app.gateway import GatewayProxy
from app.jobs.context import JobContext
from app.jobs.loader import launch_all
from app.logging_setup import configure_logging, request_id_var
from app.ratelimit_middleware import RateLimitMiddleware
from app.registry import ServiceDefinition, ServiceRegistry, probe_all
from app.security import TokenVerifier

REGISTRY: ServiceRegistry | None = None
VERIFIER: TokenVerifier | None = None
PROXY: GatewayProxy | None = None
AGENT_STORE: AgentStore | None = None
RUNTIME: AgentRuntime | None = None
AUTOMATION_STORE: AutomationStore | None = None
ENGINE: AutomationEngine | None = None


def make_async_client() -> httpx.AsyncClient:
    return httpx.AsyncClient()


def build_registry(settings: Settings) -> ServiceRegistry:
    definitions = [
        ServiceDefinition("auth", settings.auth_service_url),
        ServiceDefinition("file", settings.file_service_url),
        ServiceDefinition("notification", settings.notification_service_url),
        ServiceDefinition("accounting", settings.accounting_service_url),
        ServiceDefinition("inventory", settings.inventory_service_url),
        ServiceDefinition("trade", settings.trade_service_url),
        ServiceDefinition("crm", settings.crm_service_url),
        ServiceDefinition("hr", settings.hr_service_url),
        ServiceDefinition("office", settings.office_service_url),
        ServiceDefinition("integration", settings.integration_service_url),
        ServiceDefinition("billing", settings.billing_service_url),
        ServiceDefinition("reporting", settings.reporting_service_url),
        ServiceDefinition("support", settings.support_service_url),
        ServiceDefinition("blog", settings.blog_service_url),
    ]
    return ServiceRegistry(definitions)


class CorrelationMiddleware:
    def __init__(self, app: FastAPI):
        self.app = app

    async def __call__(self, scope, receive, send):
        if scope["type"] != "http":
            await self.app(scope, receive, send)
            return
        headers = dict(scope.get("headers", []))
        incoming = headers.get(b"x-request-id")
        request_id = incoming.decode("ascii") if incoming else uuid.uuid4().hex
        token = request_id_var.set(request_id)

        async def send_wrapper(message):
            if message["type"] == "http.response.start":
                message["headers"].append((b"x-request-id", request_id.encode("ascii")))
            await send(message)

        try:
            await self.app(scope, receive, send_wrapper)
        finally:
            request_id_var.reset(token)


def create_app(settings: Settings | None = None) -> FastAPI:
    global REGISTRY, VERIFIER, PROXY, AGENT_STORE, RUNTIME, AUTOMATION_STORE, ENGINE
    settings = settings or load_settings()
    configure_logging(settings.service_name, settings.log_level, None)
    REGISTRY = build_registry(settings)
    VERIFIER = TokenVerifier(settings.jwt_secret, settings.jwt_issuer)
    PROXY = GatewayProxy(REGISTRY, VERIFIER, settings.public_route_map())
    AGENT_STORE = AgentStore()
    RUNTIME = AgentRuntime(AGENT_STORE, LlmClient(settings.ai_base_url, settings.ai_api_key, settings.ai_model),
                           max_steps=settings.agent_max_steps,
                           max_cost_usd=settings.agent_max_cost_usd,
                           rate_limit_per_hour=settings.agent_rate_limit_per_hour)
    AUTOMATION_STORE = AutomationStore()
    ENGINE = AutomationEngine(AUTOMATION_STORE)
    JOB_CONTEXT = JobContext(REGISTRY, settings)

    @asynccontextmanager
    async def lifespan(app: FastAPI):
        job_tasks = await launch_all(JOB_CONTEXT)
        yield
        for task in job_tasks:
            task.cancel()

    app = FastAPI(title="ERP Core Gateway", version="1.0.0", lifespan=lifespan)
    app.add_middleware(CorrelationMiddleware)
    app.add_middleware(RateLimitMiddleware, requests_per_minute=settings.rate_limit_per_minute)

    from app.agents import tools_erp
    from app.api.agents_api import (build_agents_router, build_automations_router,
                                    build_webhook_router)
    from app.api.support_chat import build_support_chat_router, register_support_tools
    tools_erp.register_all()
    register_support_tools()
    app.include_router(build_agents_router(AGENT_STORE, RUNTIME, VERIFIER))
    app.include_router(build_automations_router(AUTOMATION_STORE, ENGINE, VERIFIER))
    app.include_router(build_webhook_router(AUTOMATION_STORE, ENGINE, VERIFIER))
    app.include_router(build_support_chat_router(AGENT_STORE, RUNTIME, VERIFIER))

    @app.post("/api/v1/events")
    async def fire_event(request: Request):
        body = await request.json()
        name = body.get("name", "")
        if not name:
            from fastapi import HTTPException

            raise HTTPException(status_code=400, detail="event name required")
        results = ENGINE.fire_event(name, body.get("payload", {}))
        return {"fired": name, "runs": results}

    @app.get("/api/v1/health")
    async def health() -> dict:
        return {"status": "UP", "service": settings.service_name}

    @app.get("/api/v1/system/status")
    async def status() -> dict:
        async with httpx.AsyncClient() as client:
            snapshots = await probe_all(REGISTRY, client)
        services = [
            {
                "name": s.name,
                "status": s.status,
                "latency_ms": s.latency_ms,
                "checked_at": s.checked_at,
                "detail": s.detail,
            }
            for s in snapshots
        ]
        overall = "UP" if all(s["status"] == "UP" for s in services) else "DEGRADED"
        return {"status": overall, "services": services}

    @app.api_route("/api/v1/{service}/{path:path}", methods=["GET", "POST", "PUT", "PATCH", "DELETE"])
    async def gateway(service: str, path: str, request: Request) -> Response:
        async with make_async_client() as client:
            return await PROXY.forward(client, service, request, path)

    return app


app = create_app()
