"""Seeds a running stack with mock data: `python3 -m ops.mock [step] [--dry-run]`.

    blog    authors, categories, tags, posts, comments, newsletter, view/like counters
    erp     inventory, accounting, trade, CRM, HR, office, support, billing, notifications
    search  mirror the published posts into Elasticsearch (calls ops.periodic.search_sync)
    all     blog → erp → search

It refuses to run unless `.env` sets `MOC_DATA=true` (or `MOCK_DATA=true`), so no production
stack is ever seeded by accident. It needs nothing but a running stack (`scripts/dev-up.sh`)
and the `JWT_SECRET` already in `.env`: the token is minted locally, images come from the
public internet and are re-hosted on the stack's own CDN.

All mock content lives in `ops/mock/catalog.py`.
"""
from __future__ import annotations

import argparse
import pathlib
import sys

from ops.lib import http
from ops.lib.env import EnvFile
from ops.mock import seed_blog, seed_erp
from ops.mock.client import Api, Seed, mint_token
from ops.mock.images import Images
from ops.periodic import search_sync

ROOT = pathlib.Path(__file__).resolve().parents[2]
SEED_USER = "mock-seeder"
TRUTHY = {"1", "true", "yes", "on"}


def enabled(env: EnvFile) -> bool:
    return (env.get("MOC_DATA") or env.get("MOCK_DATA")).strip().lower() in TRUTHY


def step_blog(env: EnvFile, api: Api, images: Images, dry_run: bool) -> list[str]:
    seed = Seed(api)
    slugs = seed_blog.seed(env, seed, images, dry_run)
    return [*images.report, *seed.lines, f"published posts: {len(slugs)}"]


def step_erp(env: EnvFile, api: Api, images: Images, dry_run: bool) -> list[str]:
    seed = Seed(api)
    seed_erp.seed(seed, dry_run)
    return seed.lines


def step_search(env: EnvFile, api: Api, images: Images, dry_run: bool) -> list[str]:
    return [f"exit code {search_sync.run(env, dry_run)}"]


STEPS = {"blog": step_blog, "erp": step_erp, "search": step_search}


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(prog="ops.mock", description=__doc__,
                                     formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("step", nargs="?", default="all", choices=[*STEPS, "all"])
    parser.add_argument("--dry-run", action="store_true", help="print the calls without sending them")
    parser.add_argument("--env", default=str(ROOT / ".env"), help="path to the .env file")
    args = parser.parse_args(argv)

    env = EnvFile(args.env)
    if not enabled(env):
        print("MOC_DATA is not true in .env — nothing seeded (set MOC_DATA=true to enable)")
        return 0

    api = Api(env, mint_token(env, SEED_USER), args.dry_run)
    images = Images(dry_run=args.dry_run)
    order = list(STEPS) if args.step == "all" else [args.step]
    print(f"mock data steps: {', '.join(order)}{' (dry-run)' if args.dry_run else ''}")

    failures = 0
    for name in order:
        print(f"\n== {name} ==")
        try:
            lines = STEPS[name](env, api, images, args.dry_run)
        except (SystemExit, http.HttpError, ValueError) as exc:
            failures += 1
            lines = [f"  FAILED: {exc}"]
        failures += sum(1 for line in lines if "FAILED" in line)
        for line in lines:
            print(line if line.startswith("  ") else f"  {line}")
    print(f"\nmock data: {'failed' if failures else 'ok'} ({failures} failed call(s))")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
