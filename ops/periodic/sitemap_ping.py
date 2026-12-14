"""sitemap_ping — daily: verify robots/sitemap/rss are reachable and tell the
search engines about the sitemap.

Catches the classic silent SEO failure: sitemap returns 500, is behind auth, or
points at localhost because an env value was never replaced.
"""
from __future__ import annotations

import sys

from ops.lib import http
from ops.lib.env import EnvFile
from ops.periodic.common import fail, log, ok, single_instance

PATHS = ("/robots.txt", "/sitemap.xml", "/rss.xml")


def run(env: EnvFile, dry_run: bool = False) -> int:
    base = env.get("NEXT_PUBLIC_BLOG_URL") or env.get("NEXT_PUBLIC_SITE_URL")
    if not base:
        return fail("sitemap_ping", "NEXT_PUBLIC_SITE_URL is empty")
    problems: list[str] = []
    for path in PATHS:
        url = base.rstrip("/") + path
        try:
            response = http.request("GET", url, timeout=15)
        except http.HttpError as exc:
            problems.append(f"{path}: HTTP {exc.status}")
            continue
        body = response.body if isinstance(response.body, str) else ""
        if path != "/robots.txt" and "<" not in body[:200]:
            problems.append(f"{path}: not XML")
        if "localhost" in body or "http://" in body and path != "/robots.txt":
            problems.append(f"{path}: contains a non-public absolute URL")
        log("sitemap_ping", f"{path}: HTTP {response.status} ({len(body)} bytes)")
    if not base.startswith("https://"):
        problems.append("public URL is not https")
    pings = [p for p in env.get("SITEMAP_PING_URLS", "").split(",") if p.strip()]
    if problems:
        return fail("sitemap_ping", "; ".join(problems))
    if dry_run or not pings:
        return ok("sitemap_ping", "all public SEO endpoints healthy")
    sitemap = base.rstrip("/") + "/sitemap.xml"
    for target in pings:
        try:
            http.request("GET", target.strip().replace("{sitemap}", sitemap), timeout=15)
            log("sitemap_ping", f"pinged {target.strip()}")
        except http.HttpError as exc:
            log("sitemap_ping", f"ping failed ({exc.status}) {target.strip()}")
    return ok("sitemap_ping", "sitemap submitted")


def main(argv: list[str] | None = None) -> int:
    with single_instance("sitemap_ping"):
        return run(EnvFile(), "--dry-run" in (argv or sys.argv[1:]))


if __name__ == "__main__":
    sys.exit(main())