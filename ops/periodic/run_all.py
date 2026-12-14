"""run_all — the cron entry point: `python3 -m ops.periodic.run_all <task|all>`.

    --list    show every task with its schedule hint
    --dry-run print what the tasks would do

Exit code is 0 only when every executed task succeeded, so cron/monitoring sees it.
"""
from __future__ import annotations

import argparse
import importlib
import sys

from ops.lib.env import EnvFile
from ops.periodic.common import log

TASKS = {
    "publish_scheduled": ("every minute", "انتشار پست‌های زمان‌بندی‌شده"),
    "search_sync": ("every 15 minutes", "هم‌گام‌سازی ایندکس Elasticsearch بلاگ"),
    "dns_sync": ("hourly", "بازگردانی رکوردهای DNS به حالت .env"),
    "sitemap_ping": ("daily 04:00", "بررسی/اعلام sitemap و robots"),
    "tls_watch": ("daily 05:00", "پایش انقضای گواهی TLS"),
    "backup_watch": ("daily 06:00", "بررسی تازگی آخرین پشتیبان"),
}


def run_task(task: str, env: EnvFile, dry_run: bool) -> int:
    module = importlib.import_module(f"ops.periodic.{task}")
    return module.run(env, dry_run)


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(prog="ops.periodic.run_all", description=__doc__,
                                     formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("task", nargs="?", default="all", choices=[*TASKS, "all"])
    parser.add_argument("--dry-run", action="store_true")
    parser.add_argument("--list", action="store_true")
    args = parser.parse_args(argv)

    if args.list:
        for name, (schedule, description) in TASKS.items():
            print(f"{name:20} {schedule:18} {description}")
        return 0

    env = EnvFile()
    selected = list(TASKS) if args.task == "all" else [args.task]
    failures = 0
    for name in selected:
        code = run_task(name, env, args.dry_run)
        if code != 0:
            failures += 1
    log("run_all", f"{len(selected) - failures}/{len(selected)} tasks ok")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())