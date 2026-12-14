"""Tests for the aggregated system status API."""
import pytest
from fastapi.testclient import TestClient

import app.main as main_module
from app.config import Settings
from app.main import create_app
from app.registry import HealthSnapshot


@pytest.mark.asyncio
async def test_status_aggregates_all_services(monkeypatch):
    async def fake_probe_all(registry, client):
        return [
            HealthSnapshot("auth", "http://auth", "UP", 12.0, 1.0),
            HealthSnapshot("file", "http://file", "DOWN", 0.0, 1.0, "HTTP 500"),
        ]

    monkeypatch.setattr(main_module, "probe_all", fake_probe_all)
    client = TestClient(create_app(Settings(log_level="WARNING")))
    response = client.get("/api/v1/system/status")
    body = response.json()
    assert body["status"] == "DEGRADED"
    by_name = {s["name"]: s for s in body["services"]}
    assert by_name["auth"]["status"] == "UP"
    assert by_name["file"]["detail"] == "HTTP 500"


@pytest.mark.asyncio
async def test_status_reports_up_when_all_healthy(monkeypatch):
    async def fake_probe_all(registry, client):
        return [HealthSnapshot("auth", "http://auth", "UP", 1.0, 1.0)]

    monkeypatch.setattr(main_module, "probe_all", fake_probe_all)
    client = TestClient(create_app(Settings(log_level="WARNING")))
    body = client.get("/api/v1/system/status").json()
    assert body["status"] == "UP"
