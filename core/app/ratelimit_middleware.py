"""Gateway middleware: applies client rate limiting on top of correlation tracking."""
from app.ratelimit import RateLimiter


class RateLimitMiddleware:
    def __init__(self, app, limiter: RateLimiter | None = None, requests_per_minute: int = 120):
        self.app = app
        self.limiter = limiter or RateLimiter(requests_per_minute)

    async def __call__(self, scope, receive, send):
        if scope["type"] != "http":
            await self.app(scope, receive, send)
            return
        path = scope.get("path", "")
        if path == "/api/v1/health":
            await self.app(scope, receive, send)
            return
        client_ip = next(
            (value.decode("ascii") for header, value in scope.get("headers", [])
             if header == b"x-forwarded-for"), None) or "anonymous"
        if not self.limiter.allow(client_ip):
            response = b'{"error":{"code":"RATE_LIMITED","message":"too many requests"}}'
            await send({
                "type": "http.response.start",
                "status": 429,
                "headers": [(b"content-type", b"application/json"), (b"content-length", str(len(response)).encode())],
            })
            await send({"type": "http.response.body", "body": response})
            return
        await self.app(scope, receive, send)
