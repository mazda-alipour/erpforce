"""HTTP gateway proxying requests to backend services with auth and correlation headers."""
from urllib.parse import urlencode

import httpx
from fastapi import HTTPException, Request, Response

from app.registry import ServiceRegistry
from app.security import AuthContext, TokenVerifier, UnauthorizedError

RESERVED_SERVICE_NAMES = {"system", "gateway", "agents", "automations"}


class GatewayProxy:
    def __init__(self, registry: ServiceRegistry, verifier: TokenVerifier,
                 public_routes: dict[str, tuple[str, ...]] | None = None):
        self._registry = registry
        self._verifier = verifier
        self._public_routes = public_routes or {}

    def _is_public(self, service_name: str, request: Request, path: str) -> bool:
        """Public read routes: GET only, no token needed (blog landing/feed data)."""
        if request.method != "GET":
            return False
        return any(path.startswith(prefix) for prefix in self._public_routes.get(service_name, ()))

    async def forward(self, client: httpx.AsyncClient, service_name: str, request: Request, path: str) -> Response:
        if service_name in RESERVED_SERVICE_NAMES:
            raise HTTPException(status_code=404, detail=f"unknown service '{service_name}'")
        definition = self._registry.get(service_name)
        if definition is None:
            raise HTTPException(status_code=404, detail=f"unknown service '{service_name}'")

        auth = None if self._is_public(service_name, request, path) else self._authenticate(request)

        target = f"{definition.base_url}/api/v1/{path}"
        query = dict(request.query_params)
        if query:
            target += "?" + urlencode(query)

        headers = self._forward_headers(request, auth)

        body = await request.body()
        try:
            response = await client.request(request.method, target, headers=headers, content=body, timeout=30.0)
        except httpx.HTTPError as exc:
            raise HTTPException(status_code=502, detail=f"service '{service_name}' unavailable") from exc

        return Response(
            content=response.content,
            status_code=response.status_code,
            media_type=response.headers.get("content-type", "application/json"),
        )

    def _authenticate(self, request: Request) -> AuthContext | None:
        try:
            return self._verifier.verify_header(request.headers.get("Authorization"))
        except UnauthorizedError as exc:
            raise HTTPException(status_code=401, detail=str(exc)) from exc

    def _forward_headers(self, request: Request, auth: AuthContext | None) -> dict[str, str]:
        from app.logging_setup import request_id_var

        headers = {"X-Request-Id": request_id_var.get() or ""}
        # without this the services see a body with no Content-Type and reject it (415)
        content_type = request.headers.get("Content-Type")
        if content_type:
            headers["Content-Type"] = content_type
        if auth is not None:
            headers["Authorization"] = request.headers.get("Authorization", "")
            if auth.tenant_id:
                headers["X-Tenant-Id"] = auth.tenant_id
        return headers
