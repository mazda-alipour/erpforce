"""API access for the mock seeder: JWT minting, direct service calls and a report helper.

Calls go straight to each service on the compose network (its `*_SERVICE_URL` from `.env`,
with the container's IP instead of its DNS name) rather than through the core gateway: the
seeder needs a per-comment `X-Forwarded-For` (the gateway forwards only
`Authorization`/`X-Tenant-Id`) and then works even when core is not running.
"""
from __future__ import annotations

import base64
import hashlib
import hmac
import json
import pathlib
import subprocess
import time
import urllib.parse
import uuid

from ops.lib import http
from ops.lib.env import EnvFile

ROOT = pathlib.Path(__file__).resolve().parents[2]
PUBLISHED_PORTS = {"auth": "AUTH_SERVICE_HOST_PORT", "blog": "BLOG_SERVICE_HOST_PORT"}


def _b64(raw: bytes) -> str:
    return base64.urlsafe_b64encode(raw).rstrip(b"=").decode()


def mint_token(env: EnvFile, user_id: str, perms: tuple[str, ...] = ("*",),
               tenant: str = "default", ttl: int = 3600) -> str:
    """Signs the HS256 JWT the auth-service issues, so seeding needs no SMS round-trip."""
    secret = env.get("JWT_SECRET")
    if not secret:
        raise SystemExit("JWT_SECRET is empty — run `scripts/setup.sh secrets` first")
    now = int(time.time())
    header = {"alg": "HS256", "typ": "JWT"}
    claims = {"iss": env.get("JWT_ISSUER", "erp-auth"), "sub": user_id, "tid": tenant,
              "roles": ["admin"], "perms": list(perms), "iat": now, "exp": now + ttl}
    signing_input = f"{_b64(json.dumps(header).encode())}.{_b64(json.dumps(claims).encode())}"
    signature = hmac.new(secret.encode(), signing_input.encode(), hashlib.sha256).digest()
    return f"{signing_input}.{_b64(signature)}"


def multipart(field: str, filename: str, data: bytes, content_type: str = "application/octet-stream",
              extra: dict[str, str] | None = None) -> tuple[bytes, str]:
    """Encodes one file part (plus optional text fields) for a multipart/form-data POST."""
    boundary = "----erp-mock-" + uuid.uuid4().hex
    parts: list[bytes] = []
    for key, value in (extra or {}).items():
        parts.append(f"--{boundary}\r\nContent-Disposition: form-data; name=\"{key}\"\r\n\r\n{value}\r\n".encode())
    parts.append(
        f"--{boundary}\r\nContent-Disposition: form-data; name=\"{field}\"; filename=\"{filename}\"\r\n"
        f"Content-Type: {content_type}\r\n\r\n".encode() + data + b"\r\n")
    parts.append(f"--{boundary}--\r\n".encode())
    return b"".join(parts), f"multipart/form-data; boundary={boundary}"


class Api:
    """POST/PUT/GET against a compose service: `/api/v1/<service prefix>/<path>`."""

    def __init__(self, env: EnvFile, token: str, dry_run: bool = False):
        self.env = env
        self.token = token
        self.dry_run = dry_run
        self._bases: dict[str, str] = {}

    def service(self, service: str, path: str, body: object | None = None, method: str = "POST",
                headers: dict[str, str] | None = None) -> dict:
        """Calls `/api/v1/<path>` on <service>; in dry-run it prints the call instead."""
        if self.dry_run:
            payload = f" {json.dumps(body, ensure_ascii=False)[:100]}" if body else ""
            print(f"    would {method} {service}/api/v1/{path.lstrip('/')}{payload}")
            return {}
        url = f"{self.base(service)}/api/v1/{path.lstrip('/')}"
        response = http.request(method, url, json_body=body, headers={**self._auth(), **(headers or {})})
        return response.body if isinstance(response.body, dict) else {}

    def upload(self, service: str, path: str, body: bytes, content_type: str) -> dict:
        if self.dry_run:
            print(f"    would POST {service}/api/v1/{path.lstrip('/')} ({len(body)} bytes)")
            return {}
        url = f"{self.base(service)}/api/v1/{path.lstrip('/')}"
        response = http.request("POST", url, raw=body, content_type=content_type,
                                headers=self._auth(), timeout=60)
        return response.body if isinstance(response.body, dict) else {}

    def base(self, service: str) -> str:
        """`INVENTORY_SERVICE_URL=http://inventory-service:8105` → `http://172.18.0.7:8105`."""
        if service not in self._bases:
            self._bases[service] = self._resolve(service)
        return self._bases[service]

    def _resolve(self, service: str) -> str:
        configured = self.env.get(f"{service.upper()}_SERVICE_URL")
        if not configured:
            raise SystemExit(f"{service.upper()}_SERVICE_URL is not set in .env")
        parts = urllib.parse.urlsplit(configured)
        container = self._container_ip(parts.hostname or service)
        if container:
            return f"http://{container}:{parts.port or 80}"
        host_port = self.env.get(PUBLISHED_PORTS.get(service, ""))
        if host_port:
            return f"http://localhost:{host_port}"
        raise SystemExit(f"{service} is not reachable — is the stack up? (docker compose ps)")

    @staticmethod
    def _container_ip(name: str) -> str | None:
        cwd = str(ROOT)
        ids = subprocess.run(["docker", "compose", "ps", "-q", name], cwd=cwd,
                             capture_output=True, text=True, check=False).stdout.split()
        if not ids:
            return None
        inspect = subprocess.run(
            ["docker", "inspect", "-f", "{{range .NetworkSettings.Networks}}{{.IPAddress}} {{end}}", ids[0]],
            cwd=cwd, capture_output=True, text=True, check=False).stdout.split()
        return inspect[0] if inspect else None

    def _auth(self) -> dict[str, str]:
        return {"Authorization": f"Bearer {self.token}"}


class Seed:
    """Runs API calls one by one, keeps a readable report and never dies on the first 4xx/5xx."""

    def __init__(self, api: Api):
        self.api = api
        self.lines: list[str] = []

    def call(self, label: str, service: str, path: str, body: object | None = None,
             method: str = "POST", headers: dict[str, str] | None = None) -> dict:
        try:
            return self.api.service(service, path, body, method, headers)
        except http.HttpError as exc:
            self.lines.append(f"  FAILED {label}: HTTP {exc.status} {str(exc.body)[:120]}")
            return {}

    def note(self, message: str) -> None:
        self.lines.append(f"  {message}")
