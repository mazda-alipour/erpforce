"""publish_scheduled — every minute: ask blog-service to publish due posts.

blog-service also has an internal scheduler; this is the watchdog that guarantees
scheduled posts go live even if that thread died or the container was restarted.
"""
from __future__ import annotations

import sys

from ops.lib import http
from ops.lib.env import EnvFile
from ops.periodic.common import fail, log, ok, single_instance


def run(env: EnvFile, dry_run: bool = False) -> int:
    base = env.get("BLOG_SERVICE_URL", "http://blog-service:8114").rstrip("/")
    token = env.get("INTERNAL_SERVICE_TOKEN")
    if not token:
        return fail("publish_scheduled", "INTERNAL_SERVICE_TOKEN is empty")
    if dry_run:
        return ok("publish_scheduled", f"would POST {base}/api/v1/blog/internal/publish-due")
    try:
        body = http.request("POST", f"{base}/api/v1/blog/internal/publish-due", json_body={},
                            headers={"X-Internal-Token": token}).body
    except http.HttpError as exc:
        return fail("publish_scheduled", f"blog-service unavailable ({exc.status})")
    published = body.get("published", 0) if isinstance(body, dict) else 0
    log("publish_scheduled", f"{published} post(s) published")
    return ok("publish_scheduled", "done")


def main(argv: list[str] | None = None) -> int:
    with single_instance("publish_scheduled"):
        return run(EnvFile(), "--dry-run" in (argv or sys.argv[1:]))


if __name__ == "__main__":
    sys.exit(main())