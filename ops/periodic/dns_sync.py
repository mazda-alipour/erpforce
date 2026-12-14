"""dns_sync — hourly: Cloudflare records must match .env; repair drift.

Catches: a subdomain deleted by hand, an IP change after a server move, a record
that lost its proxy flag, or a new subdomain added to the host map.
"""
from __future__ import annotations

import sys

from ops.lib.cloudflare import Cloudflare, CloudflareError
from ops.lib.domain import desired_records, record_diff
from ops.lib.env import EnvFile
from ops.periodic.common import fail, log, ok, single_instance


def run(env: EnvFile, dry_run: bool = False) -> int:
    if env.is_local():
        return ok("dns_sync", "DOMAIN_MODE=local — nothing to sync")
    token = env.get("CLOUDFLARE_API_TOKEN")
    if not token:
        return fail("dns_sync", "CLOUDFLARE_API_TOKEN is empty")
    client = Cloudflare(token, env.get("CLOUDFLARE_ACCOUNT_ID"), env.get("CLOUDFLARE_ZONE_ID"), dry_run)
    client.resolve_zone_id(env.get("ROOT_DOMAIN"))
    existing = client.list_records()
    drifted = record_diff(env, existing, env.get("CLOUDFLARE_TUNNEL_ID"))
    if not drifted:
        return ok("dns_sync", f"{len(desired_records(env, env.get('CLOUDFLARE_TUNNEL_ID')))} records in sync")
    for record in drifted:
        action = client.upsert_record(record)
        log("dns_sync", f"fixed {record.type} {record.name} → {record.content} ({action})")
    return ok("dns_sync", f"{len(drifted)} record(s) repaired")


def main(argv: list[str] | None = None) -> int:
    env = EnvFile()
    with single_instance("dns_sync"):
        try:
            return run(env, "--dry-run" in (argv or sys.argv[1:]))
        except (CloudflareError, ValueError) as exc:
            return fail("dns_sync", str(exc))


if __name__ == "__main__":
    sys.exit(main())