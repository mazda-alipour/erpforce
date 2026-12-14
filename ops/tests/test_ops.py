"""Tests for the ops package: .env handling, host map, drift detection, dispatch.

Run: python3 -m pytest ops/tests -q
"""
from __future__ import annotations

import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[2]))

import pytest

from ops.lib.domain import HOSTS, desired_records, nginx_context, record_diff
from ops.lib.env import EnvFile
from ops.lib.render import remaining_tokens, render
from ops.periodic import backup_watch, run_all

SAMPLE = """# comment kept
ROOT_DOMAIN=example.com
DOMAIN_MODE=a-record
APP_HOST=app.example.com
BLOG_HOST=blog.example.com
API_HOST=api.example.com
CDN_HOST=cdn.example.com
SEARCH_HOST=search.example.com
ANALYTICS_HOST=analytics.example.com
DEPLOY_SERVER_IP=203.0.113.10
CF_PROXY_SEARCH=0
JWT_SECRET=
"""


@pytest.fixture()
def env(tmp_path) -> EnvFile:
    path = tmp_path / ".env"
    path.write_text(SAMPLE)
    return EnvFile(path)


def test_env_reads_plain_and_default_values(env):
    assert env.get("ROOT_DOMAIN") == "example.com"
    assert env.get("MISSING_KEY", "fallback") == "fallback"
    assert env.host("APP_HOST") == "app.example.com"


def test_env_fill_only_writes_empty_keys(env):
    assert env.fill("JWT_SECRET", "abc") is True
    assert env.fill("JWT_SECRET", "xyz") is False
    assert env.get("JWT_SECRET") == "abc"


def test_env_set_keeps_comments_and_order(env, tmp_path):
    env.set("DEPLOY_SERVER_IP", "198.51.100.7")
    env.save()
    text = (tmp_path / ".env").read_text()
    assert "# comment kept" in text
    assert "DEPLOY_SERVER_IP=198.51.100.7" in text
    assert text.splitlines()[0] == "# comment kept"


def test_desired_records_empty_in_local_mode(env):
    env.set("DOMAIN_MODE", "local")
    assert desired_records(env) == []


def test_desired_records_a_record_mode(env):
    records = desired_records(env)
    names = {record.name for record in records}
    assert "app.example.com" in names and "blog.example.com" in names
    assert all(record.type == "A" for record in records)
    assert all(record.content == "203.0.113.10" for record in records)


def test_desired_records_tunnel_mode_uses_cname(env):
    env.set("DOMAIN_MODE", "tunnel")
    records = desired_records(env, tunnel_id="tun-123")
    assert {record.type for record in records} == {"CNAME"}
    assert records[0].content == "tun-123.cfargotunnel.com"


def test_a_record_mode_requires_server_ip(env):
    env.set("DEPLOY_SERVER_IP", "")
    with pytest.raises(ValueError, match="DEPLOY_SERVER_IP"):
        desired_records(env)


def test_record_diff_reports_only_drifted_entries(env):
    desired = desired_records(env)
    in_sync = [{"type": r.type, "name": r.name, "content": r.content, "proxied": r.proxied}
               for r in desired]
    assert record_diff(env, in_sync) == []
    in_sync[0] = {**in_sync[0], "content": "192.0.2.1"}
    assert [record.name for record in record_diff(env, in_sync)] == [desired[0].name]


def test_nginx_context_covers_every_host(env):
    context = nginx_context(env)
    for host in HOSTS:
        assert context[host.env_key]
        assert context[f"{host.env_key}_UPSTREAM"].startswith("http://")


def test_render_replaces_and_reports_missing_tokens():
    assert render("server_name {{HOST}};", {"HOST": "blog.example.com"}) == \
        "server_name blog.example.com;"
    with pytest.raises(KeyError):
        render("x {{UNKNOWN}}", {})
    assert remaining_tokens("ok {{A}} {{B}}") == ["A", "B"]


def test_backup_watch_passes_for_fresh_dump(tmp_path, env):
    (tmp_path / "dump.sql").write_text("x" * 2048)
    env.set("BACKUP_DIR", str(tmp_path))
    assert backup_watch.run(env) == 0


def test_backup_watch_fails_without_backups(tmp_path, env):
    env.set("BACKUP_DIR", str(tmp_path))
    assert backup_watch.run(env) == 1


def test_run_all_lists_tasks(capsys):
    assert run_all.main(["--list"]) == 0
    output = capsys.readouterr().out
    assert "search_sync" in output and "dns_sync" in output


def test_run_all_unknown_task_is_rejected():
    with pytest.raises(SystemExit):
        run_all.main(["does_not_exist"])