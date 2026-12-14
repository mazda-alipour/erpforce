"""Shared helpers for the periodic tasks: locking, logging and exit codes."""
from __future__ import annotations

import contextlib
import datetime
import fcntl
import pathlib
import sys

LOCK_DIR = pathlib.Path("/tmp/opencode-erp-locks")


def log(task: str, message: str) -> None:
    stamp = datetime.datetime.now().strftime("%Y-%m-%d %H:%M:%S")
    print(f"{stamp} [{task}] {message}", flush=True)


@contextlib.contextmanager
def single_instance(task: str):
    """Prevents two cron runs of the same task from overlapping."""
    LOCK_DIR.mkdir(parents=True, exist_ok=True)
    handle = open(LOCK_DIR / f"{task}.lock", "w")
    try:
        fcntl.flock(handle, fcntl.LOCK_EX | fcntl.LOCK_NB)
    except BlockingIOError:
        log(task, "already running, skipping this tick")
        handle.close()
        sys.exit(0)
    try:
        yield
    finally:
        fcntl.flock(handle, fcntl.LOCK_UN)
        handle.close()


def ok(task: str, message: str) -> int:
    log(task, message)
    return 0


def fail(task: str, message: str) -> int:
    log(task, "ERROR " + message)
    return 1