"""Tests for the mock seeder: gate, token minting, image mapping, HTML rule, dry-run.

Run: python3 -m pytest ops/tests -q
"""
from __future__ import annotations

import base64
import hashlib
import hmac
import json
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[2]))

import pytest

from ops.lib import http
from ops.lib.env import EnvFile
from ops.mock import __main__ as mock
from ops.mock import catalog, seed_blog
from ops.mock.client import Api, Seed, mint_token
from ops.mock.images import Images

SAMPLE = "MOC_DATA=true\nJWT_SECRET=test-secret\nJWT_ISSUER=erp-auth\nCORE_HOST_PORT=8080\n"


@pytest.fixture()
def env(tmp_path) -> EnvFile:
    path = tmp_path / ".env"
    path.write_text(SAMPLE)
    return EnvFile(path)


def test_gate_requires_moc_data(env):
    assert mock.enabled(env) is True
    env.set("MOC_DATA", "false")
    assert mock.enabled(env) is False
    env.set("MOC_DATA", "")
    env.set("MOCK_DATA", "1")
    assert mock.enabled(env) is True


def test_token_is_a_signed_hs256_jwt(env):
    token = mint_token(env, "mock-seeder")
    header, claims, signature = token.split(".")
    pad = lambda part: part + "=" * (-len(part) % 4)  # noqa: E731 — base64url padding
    payload = json.loads(base64.urlsafe_b64decode(pad(claims)))
    assert payload["iss"] == "erp-auth" and payload["sub"] == "mock-seeder"
    assert payload["perms"] == ["*"] and payload["exp"] > payload["iat"]
    expected = hmac.new(b"test-secret", f"{header}.{claims}".encode(), hashlib.sha256).digest()
    assert base64.urlsafe_b64encode(expected).rstrip(b"=").decode() == signature


def test_missing_jwt_secret_stops_the_run(tmp_path):
    env = EnvFile(tmp_path / ".env")
    env.set("MOC_DATA", "true")
    with pytest.raises(SystemExit, match="JWT_SECRET"):
        mint_token(env, "mock-seeder")


def test_image_sources_are_internet_urls():
    images = Images(dry_run=True)
    assert images.cover("fiscal-close").startswith("https://picsum.photos/seed/fiscal-close/")
    assert "randomuser.me" in images.avatar(0) and "randomuser.me" in images.avatar(1)


def test_post_body_gives_every_inline_image_alt_text():
    html = seed_blog._body_html(0, "عنوان", "http://cdn/cover.jpg", "تصویر شاخص")
    assert "<img" in html and 'alt="تصویر شاخص"' in html and "<figure>" in html


def test_newsletter_confirm_token_is_the_services_hmac(env):
    token = seed_blog._confirm_token(env, " Sara.Mohammadi@Example.com ")
    expected = base64.urlsafe_b64encode(
        hmac.new(b"dev-blog-token-secret", b"sara.mohammadi@example.com", hashlib.sha256).digest()
    ).rstrip(b"=").decode()
    assert token == expected


def test_seed_call_reports_http_errors_and_continues(env, monkeypatch, capsys):
    def boom(*args, **kwargs):
        raise http.HttpError(400, "http://172.18.0.4:8114/api/v1/posts", "bad request")

    monkeypatch.setattr(http, "request", boom)
    api = Api(env, mint_token(env, "mock-seeder"))
    monkeypatch.setattr(api, "base", lambda service: "http://172.18.0.4:8114")
    seed = Seed(api)
    assert seed.call("post x: create", "blog", "posts", {}) == {}
    assert "FAILED post x: create" in seed.lines[0]
    assert "HTTP 400" in seed.lines[0]


def test_dry_run_sends_nothing_and_succeeds(env, tmp_path, capsys):
    path = tmp_path / ".env"
    path.write_text(SAMPLE)
    assert mock.main(["erp", "--dry-run", "--env", str(path)]) == 0
    output = capsys.readouterr().out
    assert "would POST" in output and "mock data: ok" in output


def test_catalog_content_is_internally_consistent():
    products = {row[0] for row in catalog.PRODUCTS}
    assert {sku for sku, _ in catalog.PRICE_LIST[1]} <= products
    assert len(catalog.BLOG_AUTHORS) == 6 and len(catalog.BLOG_POSTS) >= 10
    assert all(post[4] < len(catalog.BLOG_AUTHORS) for post in catalog.BLOG_POSTS)
    assert all(post[2] < len(catalog.BLOG_CATEGORIES) for post in catalog.BLOG_POSTS)
