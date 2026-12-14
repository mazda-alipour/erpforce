"""Tests for the service registry health probing."""
import httpx
import pytest

from app.registry import HealthSnapshot, ServiceDefinition, ServiceRegistry, probe_all


def make_registry() -> ServiceRegistry:
    return ServiceRegistry(
        [
            ServiceDefinition("auth", "http://auth-test"),
            ServiceDefinition("file", "http://file-test"),
        ]
    )


@pytest.mark.asyncio
async def test_probe_reports_up_when_service_healthy():
    def handler(request: httpx.Request) -> httpx.Response:
        assert request.url.path == "/api/v1/health"
        return httpx.Response(200, json={"status": "UP", "service": "auth"})

    transport = httpx.MockTransport(handler)
    registry = make_registry()
    async with httpx.AsyncClient(transport=transport) as client:
        snapshot = await registry.probe(client, "auth")
    assert snapshot.status == "UP"
    assert snapshot.latency_ms is not None


@pytest.mark.asyncio
async def test_probe_reports_down_on_connection_error():
    def handler(request: httpx.Request) -> httpx.Response:
        raise httpx.ConnectError("connection refused")

    transport = httpx.MockTransport(handler)
    registry = make_registry()
    async with httpx.AsyncClient(transport=transport) as client:
        snapshot = await registry.probe(client, "file")
    assert snapshot.status == "DOWN"
    assert snapshot.detail


@pytest.mark.asyncio
async def test_probe_all_covers_every_registered_service():
    def handler(request: httpx.Request) -> httpx.Response:
        return httpx.Response(200, json={"status": "UP"})

    transport = httpx.MockTransport(handler)
    registry = make_registry()
    async with httpx.AsyncClient(transport=transport) as client:
        snapshots = await probe_all(registry, client)
    assert sorted(s.name for s in snapshots) == ["auth", "file"]


@pytest.mark.asyncio
async def test_probe_reports_down_on_unhealthy_body():
    def handler(request: httpx.Request) -> httpx.Response:
        return httpx.Response(500)

    transport = httpx.MockTransport(handler)
    registry = make_registry()
    async with httpx.AsyncClient(transport=transport) as client:
        snapshot = await registry.probe(client, "auth")
    assert snapshot.status == "DOWN"


def test_registry_records_snapshots():
    registry = make_registry()
    registry.record(HealthSnapshot("auth", "http://auth-test", "UP", 1.0, 123.0))
    assert registry.snapshot("auth").status == "UP"
    assert registry.snapshot("missing") is None
