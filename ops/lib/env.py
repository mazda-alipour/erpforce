"""Minimal .env reader/writer: KEY=VALUE lines, comments and blanks preserved."""
from __future__ import annotations

import os
import pathlib
import re
import secrets

DEFAULT_PATH = pathlib.Path(__file__).resolve().parents[2] / ".env"


class EnvFile:
    """Reads .env, keeps comments/order, can rewrite single keys in place."""

    def __init__(self, path: pathlib.Path | str = DEFAULT_PATH):
        self.path = pathlib.Path(path)
        self._lines = self.path.read_text().splitlines() if self.path.exists() else []

    def get(self, key: str, default: str = "") -> str:
        for line in self._lines:
            match = re.match(rf"^{re.escape(key)}=(.*)$", line)
            if match:
                value = match.group(1).strip()
                # strip one layer of optional quotes
                if len(value) >= 2 and value[0] == value[-1] and value[0] in "\"'":
                    value = value[1:-1]
                return value
        return os.environ.get(key, default)

    def require(self, keys: list[str]) -> list[str]:
        """Returns the missing (empty) keys, so callers can fail early and clearly."""
        return [key for key in keys if not self.get(key)]

    def set(self, key: str, value: str) -> None:
        pattern = re.compile(rf"^{re.escape(key)}=.*$")
        for index, line in enumerate(self._lines):
            if pattern.match(line):
                self._lines[index] = f"{key}={value}"
                return
        self._lines.append(f"{key}={value}")

    def fill(self, key: str, value: str) -> bool:
        """Sets the key only when it is empty; returns True when it was written."""
        if self.get(key):
            return False
        self.set(key, value)
        return True

    def as_dict(self) -> dict[str, str]:
        out: dict[str, str] = {}
        for line in self._lines:
            match = re.match(r"^([A-Z0-9_]+)=(.*)$", line)
            if match:
                out[match.group(1)] = match.group(2).strip()
        return out

    def save(self) -> None:
        self.path.write_text("\n".join(self._lines) + "\n")

    # convenience -----------------------------------------------------------
    def host(self, key: str) -> str:
        """Returns a configured host, falling back to ROOT_DOMAIN when unset."""
        return self.get(key) or self.get("ROOT_DOMAIN")

    def url(self, host_key: str, scheme_key: str = "SITE_SCHEME") -> str:
        return f"{self.get(scheme_key, 'https') or 'https'}://{self.host(host_key)}"

    def is_local(self) -> bool:
        mode = (self.get("DOMAIN_MODE", "local") or "local").lower()
        return mode == "local"


def random_hex(bytes_count: int) -> str:
    return secrets.token_hex(bytes_count)
