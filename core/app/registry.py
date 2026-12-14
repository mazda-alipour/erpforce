"""In-memory service registry with health probing used by the gateway and the status API."""
import time
from dataclasses import dataclass, field

import httpx


@dataclass(frozen=True)
class ServiceDefinition:
    name: str
    base_url: str


@dataclass
class HealthSnapshot:
    name: str
    base_url: str
    status: str
    latency_ms: float | None
    checked_at: float
    detail: str | None = None


class ServiceRegistry:
    def __init__(self, definitions: list[ServiceDefinition]):
        self._definitions: dict[str, ServiceDefinition] = {d.name: d for d in definitions}
        self._snapshots: dict[str, HealthSnapshot] = {}

    def definitions(self) -> list[ServiceDefinition]:
        return list(self._definitions.values())

    def get(self, name: str) -> ServiceDefinition | None:
        return self._definitions.get(name)

    def record(self, snapshot: HealthSnapshot) -> None:
        self._snapshots[snapshot.name] = snapshot

    def snapshot(self, name: str) -> HealthSnapshot | None:
        return self._snapshots.get(name)

    def all_snapshots(self) -> list[HealthSnapshot]:
        return list(self._snapshots.values())

    async def probe(self, client: httpx.AsyncClient, name: str) -> HealthSnapshot:
        definition = self._definitions[name]
        started = time.monotonic()
        try:
            response = await client.get(definition.base_url + "/api/v1/health", timeout=3.0)
            latency = (time.monotonic() - started) * 1000.0
            body = response.json() if response.status_code == 200 else None
            status = "UP" if response.status_code == 200 and body and body.get("status") == "UP" else "DOWN"
            return HealthSnapshot(definition.name, definition.base_url, status, round(latency, 1), time.time(), None if status == "UP" else f"HTTP {response.status_code}")
        except Exception as exc:
            latency = (time.monotonic() - started) * 1000.0
            return HealthSnapshot(definition.name, definition.base_url, "DOWN", round(latency, 1), time.time(), str(exc))


async def probe_all(registry: ServiceRegistry, client: httpx.AsyncClient) -> list[HealthSnapshot]:
    results = []
    for definition in registry.definitions():
        results.append(await registry.probe(client, definition.name))
    return results
