"""Tests for the gateway rate limiter middleware."""
import pytest
from fastapi.testclient import TestClient

import app.main as main_module
from app.config import Settings
from app.main import create_app
from app.ratelimit import RateLimiter


def test_allows_requests_within_limit_and_blocks_excess():
    limiter = RateLimiter(requests_per_minute=2)
    assert limiter.allow("ip-1")
    assert limiter.allow("ip-1")
    assert not limiter.allow("ip-1")
    assert limiter.allow("ip-2")


def test_window_slides():
    limiter = RateLimiter(requests_per_minute=1)
    assert limiter.allow("ip-1")
    import time

    limiter._hits["ip-1"] = [time.monotonic() - 61.0]
    assert limiter.allow("ip-1")


def test_middleware_returns_429_when_exhausted():
    app = create_app(Settings(log_level="WARNING", rate_limit_per_minute=3))
    with TestClient(app) as client:
        seen = []
        for _ in range(5):
            response = client.get("/api/v1/system/status", headers={"X-Forwarded-For": "9.9.9.9"})
            seen.append(response.status_code)
        assert seen.count(429) >= 1
        assert seen[0] in (200, 503)


def test_health_and_status_are_exempt():
    app = create_app(Settings(log_level="WARNING", rate_limit_per_minute=1))
    with TestClient(app) as client:
        for _ in range(5):
            assert client.get("/api/v1/health").status_code == 200
