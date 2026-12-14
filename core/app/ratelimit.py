"""Sliding-window rate limiter used by the gateway middleware (in-memory, per client key)."""
import time


class RateLimiter:

    def __init__(self, requests_per_minute: int = 120):
        self._requests_per_minute = requests_per_minute
        self._hits: dict[str, list[float]] = {}

    def allow(self, key: str) -> bool:
        now = time.monotonic()
        window_start = now - 60.0
        hits = [t for t in self._hits.get(key, []) if t > window_start]
        if len(hits) >= self._requests_per_minute:
            self._hits[key] = hits
            return False
        hits.append(now)
        self._hits[key] = hits
        return True

    def reset(self) -> None:
        self._hits.clear()
