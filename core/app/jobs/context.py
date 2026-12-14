"""Job context passed to every job: service registry, HTTP client factory and settings."""
import os
from dataclasses import dataclass, field
from typing import Any

import httpx


def internal_token() -> str:
    return os.environ.get("INTERNAL_SERVICE_TOKEN", "")


def auth_headers() -> dict:
    token = internal_token()
    return {"Authorization": f"Bearer {token}"} if token else {}


@dataclass
class JobContext:
    registry: Any
    settings: Any
    snapshots: dict = field(default_factory=dict)

    async def client(self) -> httpx.AsyncClient:
        return httpx.AsyncClient(headers=auth_headers(), timeout=10.0)

    def record(self, key: str, value: Any) -> None:
        self.snapshots[key] = value
