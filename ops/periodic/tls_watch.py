"""tls_watch — daily: warn when a certificate is close to expiry and renew it.

Cloudflare proxied setups usually renew on the edge, but the origin certificate
(nginx) is the one that actually expires and breaks Full (strict).
"""
from __future__ import annotations

import sys

from ops.lib.domain import HOSTS
from ops.lib.env import EnvFile
from ops.lib.http import cert_expiry_days
from ops.periodic.common import fail, log, ok, single_instance

WARN_DAYS = 30
CRITICAL_DAYS = 7


def run(env: EnvFile, dry_run: bool = False) -> int:
    if env.is_local():
        return ok("tls_watch", "DOMAIN_MODE=local — no certificates to watch")
    renew_days = int(env.get("TLS_RENEW_DAYS", str(WARN_DAYS)))
    soonest = 999
    problems: list[str] = []
    for host in HOSTS:
        name = env.host(host.env_key)
        if not name or name == "localhost":
            continue
        try:
            days = cert_expiry_days(name)
        except Exception as exc:  # network/TLS failure: report, keep going
            problems.append(f"{name}: unreachable ({exc})")
            continue
        soonest = min(soonest, days)
        log("tls_watch", f"{name}: {days} days left")
        if days < CRITICAL_DAYS:
            problems.append(f"{name}: expires in {days} days")
    if not problems:
        return ok("tls_watch", f"soonest expiry {soonest} days — renewal not needed")
    if soonest > renew_days:
        return fail("tls_watch", "; ".join(problems))
    if env.get("CERT_MODE", "origin-ca") == "origin-ca":
        log("tls_watch", "origin certificate needs a re-issue: run `python3 -m ops.setup tls` "
                         "(Cloudflare Origin CA, 15 years)")
        return fail("tls_watch", "; ".join(problems))
    from ops.setup.__main__ import _letsencrypt_wildcard  # single implementation of the ACME call

    for line in _letsencrypt_wildcard(env):
        log("tls_watch", line)
    return ok("tls_watch", "wildcard certificate renewed")


def main(argv: list[str] | None = None) -> int:
    with single_instance("tls_watch"):
        return run(EnvFile(), "--dry-run" in (argv or sys.argv[1:]))


if __name__ == "__main__":
    sys.exit(main())