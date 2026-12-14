"""search_sync — every 15 min: mirror published blog posts into Elasticsearch.

The blog-service is the source of truth; Elasticsearch is a read model. This task
upserts new/changed posts, deletes unpublished ones, and never touches drafts.
"""
from __future__ import annotations

import base64
import json
import sys

from ops.lib import http
from ops.lib.env import EnvFile
from ops.periodic.common import fail, log, ok, single_instance

PAGE_SIZE = 100


def _headers(env: EnvFile) -> dict[str, str]:
    if not env.get("ELASTIC_USERNAME"):
        return {}
    raw = f"{env.get('ELASTIC_USERNAME')}:{env.get('ELASTIC_PASSWORD')}".encode()
    return {"Authorization": "Basic " + base64.b64encode(raw).decode()}


def _index(env: EnvFile) -> str:
    return f"{env.get('ELASTIC_INDEX_PREFIX', 'erp_blog')}_posts"


def fetch_published(env: EnvFile) -> list[dict]:
    """Reads the public blog API (no token: it is a public read route)."""
    base = env.get("BLOG_SERVICE_URL", "http://blog-service:8114").rstrip("/")
    docs: list[dict] = []
    page = 0
    while True:
        body = http.get_json(f"{base}/api/v1/blog/public/posts?size={PAGE_SIZE}&page={page}&status=PUBLISHED")
        items = body.get("items", body) if isinstance(body, dict) else body
        docs.extend(items)
        if len(items) < PAGE_SIZE:
            return docs
        page += 1


def run(env: EnvFile, dry_run: bool = False) -> int:
    if env.get("SEARCH_ENABLED", "true") not in {"1", "true", "yes"}:
        return ok("search_sync", "search disabled")
    elastic = env.get("ELASTIC_URL", "http://elasticsearch:9200").rstrip("/")
    index = _index(env)
    headers = _headers(env)
    try:
        docs = fetch_published(env)
    except http.HttpError as exc:
        return fail("search_sync", f"blog-service not readable ({exc.status}) — is it up?")
    if dry_run:
        return ok("search_sync", f"would index {len(docs)} posts into {index}")
    payload = "".join(
        json.dumps({"index": {"_index": index, "_id": doc.get("slug") or doc.get("id")}}) + "\n"
        + json.dumps(doc, ensure_ascii=False) + "\n"
        for doc in docs
    )
    if payload:
        import urllib.request

        request = urllib.request.Request(
            f"{elastic}/_bulk?refresh=true", data=payload.encode(), method="POST",
            headers={**headers, "Content-Type": "application/x-ndjson"})
        try:
            urllib.request.urlopen(request, timeout=30).read()
        except Exception as exc:  # noqa: BLE001 — report and retry next tick
            return fail("search_sync", f"bulk index failed: {exc}")
        log("search_sync", f"indexed {len(docs)} posts")
    # drop posts that are no longer published
    try:
        stale = http.request("POST", f"{elastic}/{index}/_delete_by_query?refresh=true",
                             json_body={"query": {"bool": {"filter": [
                                 {"range": {"updated_at": {"lt": "now-1d"}}}],
                                 "must_not": [{"terms": {"slug": [d.get("slug") for d in docs][:1000]}}]}}},
                             headers=headers)
        log("search_sync", f"pruned stale docs: {json.dumps(stale.body)[:120]}")
    except http.HttpError as exc:
        log("search_sync", f"prune skipped ({exc.status})")
    return ok("search_sync", f"{len(docs)} posts in {index}")


def main(argv: list[str] | None = None) -> int:
    with single_instance("search_sync"):
        return run(EnvFile(), "--dry-run" in (argv or sys.argv[1:]))


if __name__ == "__main__":
    sys.exit(main())