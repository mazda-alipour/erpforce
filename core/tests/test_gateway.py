"""Tests for the gateway proxy behavior: forwarding, auth edge checks and error mapping."""
import httpx
import jwt
import pytest
from fastapi.testclient import TestClient

import app.main as main_module
from app.config import Settings
from app.main import create_app

SECRET = "test-secret-key-at-least-32-bytes!!"


def bearer(sub="user-1", tid="tenant-1") -> str:
    import time

    claims = {"iss": "erp-auth", "sub": sub, "tid": tid, "roles": [], "perms": [],
              "exp": int(time.time()) + 3600}
    return jwt.encode(claims, SECRET, algorithm="HS256")


def settings() -> Settings:
    return Settings(
        log_level="WARNING",
        jwt_secret=SECRET,
        jwt_issuer="erp-auth",
        auth_service_url="http://auth-backend",
        trade_service_url="http://trade-backend",
        blog_service_url="http://blog-backend",
    )


@pytest.fixture()
def client(monkeypatch):
    handler_calls = []

    def handler(request: httpx.Request) -> httpx.Response:
        handler_calls.append(request)
        if request.url.host == "trade-backend":
            return httpx.Response(200, json={"items": [{"id": "c-1"}], "seen_tenant": request.headers.get("X-Tenant-Id")})
        if request.url.host == "auth-backend":
            return httpx.Response(200, json={"sent": True})
        if request.url.host == "blog-backend":
            return httpx.Response(200, json={"items": [], "sent_auth": request.headers.get("Authorization")})
        return httpx.Response(500)

    def fake_client() -> httpx.AsyncClient:
        return httpx.AsyncClient(transport=httpx.MockTransport(handler))

    monkeypatch.setattr(main_module, "make_async_client", fake_client)
    return TestClient(create_app(settings())), handler_calls


def test_gateway_forwards_request_and_headers(client):
    tc, calls = client
    response = tc.get("/api/v1/trade/customers", headers={"Authorization": "Bearer " + bearer()})
    assert response.status_code == 200
    assert response.json()["items"] == [{"id": "c-1"}]
    request = calls[0]
    assert request.url == "http://trade-backend/api/v1/customers"
    assert request.headers["Authorization"].startswith("Bearer ")
    assert request.headers["X-Tenant-Id"] == "tenant-1"


def test_gateway_forwards_query_and_body(client):
    tc, calls = client
    response = tc.post("/api/v1/trade/customers?page=0&size=5", json={"name": "shop"})
    assert response.status_code == 200
    request = calls[0]
    assert request.url.params["page"] == "0"
    # Spring rejects a body without its media type, so the caller's Content-Type must survive
    assert request.headers["Content-Type"].startswith("application/json")
    body = json_of(request)
    assert body == {"name": "shop"}


def json_of(request: httpx.Request) -> dict:
    import json

    return json.loads(request.content.decode("utf-8"))


def test_gateway_rejects_invalid_token_at_edge(client):
    tc, _ = client
    response = tc.get("/api/v1/trade/customers", headers={"Authorization": "Bearer not-a-token"})
    assert response.status_code == 401


def test_gateway_unknown_service_is_404(client):
    tc, _ = client
    response = tc.get("/api/v1/nonexistent/thing", headers={"Authorization": "Bearer " + bearer()})
    assert response.status_code == 404


def test_gateway_reserved_names_are_404(client):
    tc, _ = client
    response = tc.get("/api/v1/system/health", headers={"Authorization": "Bearer " + bearer()})
    assert response.status_code == 404


def test_gateway_without_token_passes_through_for_service_level_auth(client):
    tc, calls = client
    response = tc.post("/api/v1/auth/login", json={"phone": "0912"})
    assert response.status_code == 200
    assert response.json() == {"sent": True}


def test_gateway_serves_public_blog_reads_without_token(client):
    tc, calls = client
    response = tc.get("/api/v1/blog/public/posts?page=0")
    assert response.status_code == 200
    assert response.json()["sent_auth"] is None

def test_gateway_ignores_stale_token_on_public_blog_reads(client):
    """Public blog reads must not fail because a browser sent an expired token."""
    tc, _ = client
    response = tc.get("/api/v1/blog/public/posts", headers={"Authorization": "Bearer not-a-token"})
    assert response.status_code == 200

def test_gateway_rejects_invalid_token_on_protected_blog_paths(client):
    tc, _ = client
    response = tc.get("/api/v1/blog/posts", headers={"Authorization": "Bearer not-a-token"})
    assert response.status_code == 401

def test_gateway_maps_unreachable_service_to_502(monkeypatch):
    def handler(request: httpx.Request) -> httpx.Response:
        raise httpx.ConnectError("down")

    def fake_client() -> httpx.AsyncClient:
        return httpx.AsyncClient(transport=httpx.MockTransport(handler))

    monkeypatch.setattr(main_module, "make_async_client", fake_client)
    tc = TestClient(create_app(settings()))
    response = tc.get("/api/v1/trade/customers")
    assert response.status_code == 502
