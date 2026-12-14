"""backup_watch — daily: the newest database dump must be fresh.

A backup that silently stops running is worse than no backup. This task only
reports: it never deletes or re-runs backups on its own.
"""
from __future__ import annotations

import pathlib
import sys
import time

from ops.lib.env import EnvFile
from ops.periodic.common import fail, log, ok, single_instance

DEFAULT_DIR = "backups"
DUMP_SUFFIXES = {".sql", ".dump", ".gz", ".tar", ".zip", ".bak", ".rdb"}


def run(env: EnvFile, dry_run: bool = False) -> int:
    directory = pathlib.Path(env.get("BACKUP_DIR", DEFAULT_DIR))
    max_age_hours = float(env.get("BACKUP_MAX_AGE_HOURS", "26"))
    if not directory.exists():
        return fail("backup_watch", f"directory {directory} does not exist "
                                    f"(set BACKUP_DIR or create it)")
    dumps = sorted((p for p in directory.iterdir() if p.is_file() and p.suffix in DUMP_SUFFIXES),
                   key=lambda p: p.stat().st_mtime)
    if not dumps:
        return fail("backup_watch", f"no backup files in {directory}")
    newest = dumps[-1]
    age_hours = (time.time() - newest.stat().st_mtime) / 3600
    size_mb = newest.stat().st_size / 1_048_576
    log("backup_watch", f"newest: {newest.name} — {age_hours:.1f}h old, {size_mb:.1f} MB")
    if age_hours > max_age_hours:
        return fail("backup_watch", f"newest backup is older than {max_age_hours}h — check the backup job")
    if size_mb < 0.001:
        return fail("backup_watch", f"{newest.name} looks empty")
    return ok("backup_watch", f"{len(dumps)} backups, newest is fresh")


def main(argv: list[str] | None = None) -> int:
    with single_instance("backup_watch"):
        return run(EnvFile(), "--dry-run" in (argv or sys.argv[1:]))


if __name__ == "__main__":
    sys.exit(main())