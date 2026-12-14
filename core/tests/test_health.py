"""Tests for the core health endpoint and correlation middleware."""
from fastapi.testclient import TestClient

from app.config import Settings
from app.main import create_app


def make_client() -> TestClient:
    settings = Settings(service_name="core", log_level="WARNING")
    return TestClient(create_app(settings))


def test_health_reports_up():
    client = make_client()
    response = client.get("/api/v1/health")
    assert response.status_code == 200
    assert response.json() == {"status": "UP", "service": "core"}


def test_correlation_middleware_generates_request_id():
    client = make_client()
    response = client.get("/api/v1/health")
    assert response.headers["x-request-id"]


def test_correlation_middleware_echoes_incoming_request_id():
    client = make_client()
    response = client.get("/api/v1/health", headers={"X-Request-Id": "req-123"})
    assert response.headers["x-request-id"] == "req-123"


def test_openapi_document_is_served():
    client = make_client()
    response = client.get("/openapi.json")
    assert response.status_code == 200
    assert "ERP Core Gateway" in response.json()["info"]["title"]
