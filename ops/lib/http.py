"""stdlib-only JSON HTTP client (urllib) used by the setup and periodic tasks."""
from __future__ import annotations

import json
import socket
import ssl
import urllib.error
import urllib.request
from dataclasses import dataclass


class HttpError(RuntimeError):
    def __init__(self, status: int, url: str, body: str):
        super().__init__(f"HTTP {status} {url}: {body[:300]}")
        self.status = status
        self.url = url
        self.body = body


@dataclass
class Response:
    status: int
    body: object
    headers: dict[str, str]

    def json(self) -> object:
        return self.body


def request(method: str, url: str, *, json_body: object | None = None,
            headers: dict[str, str] | None = None, form: dict[str, str] | None = None,
            raw: bytes | None = None, content_type: str | None = None,
            timeout: int = 20) -> Response:
    data: bytes | None = None
    merged = {"Accept": "application/json", **(headers or {})}
    if json_body is not None:
        data = json.dumps(json_body).encode()
        merged.setdefault("Content-Type", "application/json")
    elif form is not None:
        data = urllib.parse.urlencode(form).encode()
        merged.setdefault("Content-Type", "application/x-www-form-urlencoded")
    elif raw is not None:
        data = raw
        merged["Content-Type"] = content_type or "application/octet-stream"

    req = urllib.request.Request(url, data=data, method=method, headers=merged)
    try:
        with urllib.request.urlopen(req, timeout=timeout) as response:
            raw = response.read().decode("utf-8", "replace")
            return Response(response.status, _maybe_json(raw), dict(response.headers))
    except urllib.error.HTTPError as exc:
        raise HttpError(exc.code, url, exc.read().decode("utf-8", "replace")) from exc
    except urllib.error.URLError as exc:
        raise HttpError(0, url, str(exc.reason)) from exc


def _maybe_json(raw: str) -> object:
    try:
        return json.loads(raw)
    except json.JSONDecodeError:
        return raw


def get_json(url: str, **kwargs) -> object:
    return request("GET", url, **kwargs).body


def cert_expiry_days(host: str, port: int = 443, timeout: int = 10) -> int:
    """Days until the TLS certificate of `host` expires (negative when expired)."""
    context = ssl.create_default_context()
    with socket.create_connection((host, port), timeout=timeout) as sock:
        with context.wrap_socket(sock, server_hostname=host) as tls:
            cert = tls.getpeercert()
    not_after = ssl.cert_time_to_seconds(cert["notAfter"])
    import time

    return int((not_after - time.time()) // 86400)
