"""Mock images: fetched from the public internet, then re-hosted on the stack's own CDN.

Nothing image-ish is committed: `picsum.photos` (photos by seed) and `randomuser.me`
(avatars) are downloaded into a local cache, uploaded through file-service into MinIO
and referenced by the returned public CDN URL. When the CDN is unreachable the original
internet URL is used instead, so the site still renders.
"""
from __future__ import annotations

import pathlib
import urllib.error
import urllib.request

from ops.lib import http
from ops.mock import catalog
from ops.mock.client import Api, multipart

CACHE = pathlib.Path("/tmp/opencode/erp-mock-images")
USER_AGENT = "Mozilla/5.0 (compatible; erp-mock-seeder)"


class Images:
    def __init__(self, cache: pathlib.Path = CACHE, dry_run: bool = False, timeout: int = 30):
        self.cache = cache
        self.dry_run = dry_run
        self.timeout = timeout
        self.report: list[str] = []

    # ── sources ──────────────────────────────────────────────────────────────
    def cover(self, seed: str) -> str:
        return catalog.RANDOM_SOURCE.format(seed=seed, width=1200, height=630)

    def avatar(self, index: int) -> str:
        gender = "women" if index % 2 == 0 else "men"
        return catalog.AVATAR_SOURCE.format(gender=gender, index=10 + index * 7)

    # ── internet → cache → CDN ───────────────────────────────────────────────
    def publish(self, api: Api, source: str, name: str) -> str:
        """Uploads `name` (fetched from `source`) to the CDN; returns the URL to store."""
        if self.dry_run:
            print(f"    would download {source} → CDN {name}")
            return source
        try:
            payload = self._download(source, name)
        except (urllib.error.URLError, OSError) as exc:
            self.report.append(f"  download failed ({source}): {exc} — keeping the internet URL")
            return source
        body, content_type = multipart("file", name, payload, self._content_type(name),
                                       extra={"purpose": "asset"})
        try:
            result = api.upload("file", "assets", body, content_type)
        except http.HttpError as exc:
            self.report.append(f"  CDN upload failed for {name}: HTTP {exc.status} — keeping the internet URL")
            return source
        url = result.get("url") if isinstance(result, dict) else None
        if not url:
            self.report.append(f"  CDN returned no url for {name} — keeping the internet URL")
            return source
        self.report.append(f"  CDN: {name} ({len(payload) // 1024} KB) → {url}")
        return url

    def _download(self, url: str, name: str) -> bytes:
        self.cache.mkdir(parents=True, exist_ok=True)
        cached = self.cache / name
        if cached.exists() and cached.stat().st_size > 1024:  # already fetched: offline re-runs stay cheap
            return cached.read_bytes()
        request = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
        with urllib.request.urlopen(request, timeout=self.timeout) as response:
            payload = response.read()
        cached.write_bytes(payload)
        return payload

    @staticmethod
    def _content_type(name: str) -> str:
        suffix = pathlib.Path(name).suffix.lower()
        return {".png": "image/png", ".jpg": "image/jpeg", ".jpeg": "image/jpeg",
                ".webp": "image/webp", ".svg": "image/svg+xml"}.get(suffix, "application/octet-stream")
