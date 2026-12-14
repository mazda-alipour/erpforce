"""The single source of truth for host → upstream mapping.

Both `ops.setup` (create DNS/TLS/nginx once) and `ops.periodic.dns_sync` (keep it
true every hour) derive everything from here, so the domain only lives in .env.
"""
from __future__ import annotations

from dataclasses import dataclass

from ops.lib.cloudflare import Record
from ops.lib.env import EnvFile


@dataclass(frozen=True)
class HostPlan:
    env_key: str          # APP_HOST, BLOG_HOST, ...
    proxy_key: str        # CF_PROXY_APP, ...
    upstream: str         # docker-compose service:port that nginx proxies to
    purpose: str
    indexable: bool

    @property
    def upstream_url(self) -> str:
        service, _, port = self.upstream.partition(":")
        return f"http://{service}:{port}"


HOSTS: tuple[HostPlan, ...] = (
    HostPlan("APP_HOST", "CF_PROXY_APP", "frontend:3000", "پنل کاربری و مدیریت بلاگ", False),
    HostPlan("BLOG_HOST", "CF_PROXY_BLOG", "frontend:3000", "بلاگ عمومی (سئو اصلی)", True),
    HostPlan("API_HOST", "CF_PROXY_API", "core:8080", "درگاه API", False),
    HostPlan("CDN_HOST", "CF_PROXY_CDN", "minio:9000", "فایل‌های عمومی/CDN", False),
    HostPlan("SEARCH_HOST", "CF_PROXY_SEARCH", "kibana:5601", "کاوش ایندکس جستجو (خصوصی)", False),
    HostPlan("ANALYTICS_HOST", "CF_PROXY_ANALYTICS", "umami:3000", "آنالیتیکس بدون کوکی", False),
)

HOSTS_BY_KEY = {host.env_key: host for host in HOSTS}


def proxy_enabled(env: EnvFile, host: HostPlan) -> bool:
    return env.get(host.proxy_key, "1").strip() not in {"0", "false", "no"}


def desired_records(env: EnvFile, tunnel_id: str | None = None) -> list[Record]:
    """DNS records the zone must contain, for the current DOMAIN_MODE."""
    mode = (env.get("DOMAIN_MODE", "local") or "local").lower()
    if mode == "local":
        return []
    records: list[Record] = []
    for host in HOSTS:
        name = env.host(host.env_key)
        if not name:
            continue
        records.append(_record_for(env, mode, name, proxy_enabled(env, host), tunnel_id, host.purpose))
    wildcard = env.get("ROOT_DOMAIN")
    if wildcard and mode == "a-record":
        records.append(_record_for(env, mode, f"*.{wildcard}", True, tunnel_id, "وایلدکارد برای ساب‌دامین‌های آینده"))
    return records


def _record_for(env: EnvFile, mode: str, name: str, proxied: bool, tunnel_id: str | None,
                comment: str) -> Record:
    if mode == "tunnel":
        if not tunnel_id:
            raise ValueError("DOMAIN_MODE=tunnel needs a CLOUDFLARE_TUNNEL_ID")
        return Record("CNAME", name, f"{tunnel_id}.cfargotunnel.com", proxied=True, comment=comment)
    ip = env.get("DEPLOY_SERVER_IP")
    if not ip:
        raise ValueError("DOMAIN_MODE=a-record needs DEPLOY_SERVER_IP")
    return Record("A", name, ip, proxied=proxied, comment=comment)


def record_diff(env: EnvFile, existing: list[dict], tunnel_id: str | None = None) -> list[Record]:
    """Returns the desired records whose current state differs (drift to fix)."""
    desired = desired_records(env, tunnel_id)
    current: dict[tuple[str, str], dict] = {(r["type"], r["name"]): r for r in existing}
    drifted: list[Record] = []
    for record in desired:
        found = current.get((record.type, record.name))
        if found is None or found.get("content") != record.content:
            drifted.append(record)
    return drifted


def nginx_context(env: EnvFile) -> dict[str, str]:
    """Values the nginx template needs, all derived from .env."""
    context = {
        "ROOT_DOMAIN": env.get("ROOT_DOMAIN", "localhost"),
        "CERT_MODE": env.get("CERT_MODE", "origin-ca"),
        "ACME_EMAIL": env.get("ACME_EMAIL", ""),
    }
    for host in HOSTS:
        context[host.env_key] = env.host(host.env_key)
        context[f"{host.env_key}_UPSTREAM"] = host.upstream_url
    context["APP_HOST_UPSTREAM"] = HOSTS_BY_KEY["APP_HOST"].upstream_url
    return context
