"""Tiny {{PLACEHOLDER}} renderer — enough for nginx configs, no dependencies."""
from __future__ import annotations

import re

TOKEN = re.compile(r"\{\{([A-Z0-9_]+)\}\}")


def render(template: str, context: dict[str, str]) -> str:
    def replace(match: re.Match) -> str:
        key = match.group(1)
        if key not in context:
            raise KeyError(f"missing template value {key}")
        return str(context[key])

    return TOKEN.sub(replace, template)


def remaining_tokens(text: str) -> list[str]:
    return sorted({match.group(1) for match in TOKEN.finditer(text)})
