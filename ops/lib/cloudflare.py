"""Cloudflare API client: DNS records, zone settings, origin certificates, tunnels."""
from __future__ import annotations

from dataclasses import dataclass
from typing import Any

from ops.lib.http import HttpError, request

API = "https://api.cloudflare.com/client/v4"


class CloudflareError(RuntimeError):
    pass


@dataclass
class Record:
    type: str
    name: str
    content: str
    proxied: bool | None = None
    ttl: int = 1
    comment: str | None = None

    def api_body(self) -> dict[str, Any]:
        body: dict[str, Any] = {"type": self.type, "name": self.name,
                                "content": self.content, "ttl": self.ttl}
        if self.proxied is not None:
            body["proxied"] = self.proxied
        if self.comment:
            body["comment"] = self.comment
        return body


class Cloudflare:
    def __init__(self, token: str, account_id: str = "", zone_id: str = "", dry_run: bool = False):
        self.token = token
        self.account_id = account_id
        self.zone_id = zone_id
        self.dry_run = dry_run

    # -- plumbing -----------------------------------------------------------
    def call(self, method: str, path: str, body: object | None = None,
             *, auth: str | None = None, form: dict[str, str] | None = None) -> Any:
        url = path if path.startswith("http") else API + path
        if self.dry_run and method in {"POST", "PUT", "PATCH", "DELETE"}:
            return {"dry_run": True, "method": method, "path": path, "body": body}
        headers = {"Authorization": auth or f"Bearer {self.token}"}
        response = request(method, url, json_body=body, headers=headers, form=form)
        payload = response.body if isinstance(response.body, dict) else {}
        if not payload.get("success", True):
            raise CloudflareError(f"{method} {path}: {payload.get('errors')}")
        return payload.get("result")

    def verify(self) -> dict:
        return self.call("GET", "/user/tokens/verify") or {}

    def resolve_zone_id(self, root_domain: str) -> str:
        if self.zone_id:
            return self.zone_id
        zones = self.call("GET", f"/zones?name={root_domain}") or []
        if not zones:
            raise CloudflareError(f"zone for {root_domain} not found — check the API token scopes")
        self.zone_id = zones[0]["id"]
        return self.zone_id

    # -- DNS ----------------------------------------------------------------
    def list_records(self, name: str | None = None) -> list[dict]:
        query = f"?name={name}" if name else ""
        return self.call("GET", f"/zones/{self.zone_id}/dns_records{query}") or []

    def upsert_record(self, record: Record) -> str:
        """Creates the record or updates it in place; returns 'created'|'updated'|'unchanged'."""
        existing = [r for r in self.list_records(record.name)
                    if r["type"] == record.type and (record.type != "TXT" or r["content"] == record.content)]
        if not existing:
            self.call("POST", f"/zones/{self.zone_id}/dns_records", record.api_body())
            return "created"
        current = existing[0]
        drifted = (current["content"] != record.content
                   or (record.proxied is not None and bool(current.get("proxied")) != record.proxied))
        if not drifted:
            return "unchanged"
        self.call("PUT", f"/zones/{self.zone_id}/dns_records/{current['id']}", record.api_body())
        return "updated"

    def delete_records(self, name: str, record_type: str) -> int:
        removed = 0
        for item in self.list_records(name):
            if item["type"] == record_type:
                self.call("DELETE", f"/zones/{self.zone_id}/dns_records/{item['id']}")
                removed += 1
        return removed

    # -- zone settings ------------------------------------------------------
    def get_setting(self, name: str) -> Any:
        result = self.call("GET", f"/zones/{self.zone_id}/settings/{name}")
        return result.get("value") if isinstance(result, dict) else result

    def set_setting(self, name: str, value: Any) -> str:
        if self.dry_run:
            return "dry-run"
        if self.get_setting(name) == value:
            return "unchanged"
        self.call("PATCH", f"/zones/{self.zone_id}/settings/{name}", {"value": value})
        return "updated"

    def set_hsts(self, max_age: int = 31536000, include_subdomains: bool = True) -> str:
        value = {"strict_transport_security": {"enabled": True, "max_age": max_age,
                                              "include_subdomains": include_subdomains,
                                              "preload": True, "nosniff": True}}
        return self.set_setting("security_header", value["strict_transport_security"])

    # -- origin certificate (Cloudflare, 15 years, used by nginx) ------------
    def create_origin_certificate(self, hosts: list[str]) -> tuple[str, str]:
        """Requires an Origin CA key (env ORIGIN_CA_KEY), not the API token."""
        import os

        key = os.environ.get("ORIGIN_CA_KEY", "")
        if not key:
            raise CloudflareError("ORIGIN_CA_KEY is required for CERT_MODE=origin-ca")
        result = self.call("POST", "/certificates", {
            "hostnames": hosts,
            "requested_validity": 5475,
            "request_type": "origin-rsa",
            "csr": os.environ.get("ORIGIN_CA_CSR", ""),
        }, auth=f"Bearer {key}")
        return result["certificate"], result["private_key"]

    # -- tunnel -------------------------------------------------------------
    def ensure_tunnel(self, name: str) -> dict:
        tunnels = self.call("GET", f"/accounts/{self.account_id}/cfd_tunnel?name={name}") or []
        if tunnels:
            return tunnels[0]
        return self.call("POST", f"/accounts/{self.account_id}/cfd_tunnel",
                         {"name": name, "config_src": "cloudflare"})

    def tunnel_token(self, tunnel_id: str) -> str:
        result = self.call("GET", f"/accounts/{self.account_id}/cfd_tunnel/{tunnel_id}/token")
        return result if isinstance(result, str) else result.get("token", "")

    def tunnel_ingress(self, tunnel_id: str, rules: list[dict]) -> Any:
        return self.call("PUT", f"/accounts/{self.account_id}/cfd_tunnel/{tunnel_id}/configurations",
                         {"config": {"ingress": rules}})
