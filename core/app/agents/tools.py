"""Tool framework: every agent capability is a Tool class declaring permission and risk level."""
from abc import ABC, abstractmethod
from dataclasses import dataclass, field
from typing import Any


class ToolRisk:
    READ = "read"
    WRITE = "write"
    CRITICAL = "critical"


@dataclass
class ToolResult:
    ok: bool
    data: Any = None
    error: str | None = None

    def to_dict(self) -> dict:
        return {"ok": self.ok, "data": self.data, "error": self.error}


@dataclass
class ToolContext:
    tenant_id: str
    user_id: str
    permissions: set[str]
    access_token: str
    dry_run: bool = False

    def has_permission(self, permission: str) -> bool:
        return "*" in self.permissions or permission in self.permissions


class Tool(ABC):
    name: str = ""
    description: str = ""
    required_permission: str = ""
    risk: str = ToolRisk.READ
    input_schema: dict = field(default_factory=dict)

    @abstractmethod
    def execute(self, context: ToolContext, args: dict) -> ToolResult:
        raise NotImplementedError

    def validate_args(self, args: dict) -> str | None:
        required = self.input_schema.get("required", [])
        for key in required:
            if key not in args:
                return f"missing required argument '{key}'"
        return None

    def spec(self) -> dict:
        return {
            "name": self.name,
            "description": self.description,
            "input_schema": self.input_schema,
            "required_permission": self.required_permission,
            "risk": self.risk,
        }
