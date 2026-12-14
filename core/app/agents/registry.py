"""ToolRegistry: collects Tool classes automatically and enforces allowlists and permissions."""
from __future__ import annotations

from app.agents.tools import Tool, ToolRisk, ToolResult


class ToolRegistry:
    _tools: dict[str, Tool] = {}

    @classmethod
    def register(cls, tool: Tool) -> None:
        cls._tools[tool.name] = tool

    @classmethod
    def all(cls) -> list[Tool]:
        return list(cls._tools.values())

    @classmethod
    def get(cls, name: str) -> Tool | None:
        return cls._tools.get(name)

    @classmethod
    def specs(cls, allowed_names: list[str] | None = None) -> list[dict]:
        return [tool.spec() for name, tool in cls._tools.items()
                if allowed_names is None or name in allowed_names]

    @classmethod
    def reset(cls) -> None:
        cls._tools = {}

    @classmethod
    def execute(cls, tool_name: str, context, args: dict, allowed_tools: list[str] | None = None) -> ToolResult:
        tool = cls._tools.get(tool_name)
        if tool is None:
            return ToolResult(ok=False, error=f"unknown tool '{tool_name}'")
        if allowed_tools is not None and tool_name not in allowed_tools:
            return ToolResult(ok=False, error=f"tool '{tool_name}' is not in the agent allowlist")
        validation_error = tool.validate_args(args or {})
        if validation_error:
            return ToolResult(ok=False, error=validation_error)
        if context is not None and tool.required_permission:
            if not context.has_permission(tool.required_permission):
                return ToolResult(ok=False, error=f"missing permission '{tool.required_permission}'")
        if context is not None and context.dry_run and tool.risk != ToolRisk.READ:
            return ToolResult(ok=True, data={"dry_run": True, "tool": tool_name, "args": args})
        try:
            return tool.execute(context, args or {})
        except Exception as exc:
            return ToolResult(ok=False, error=str(exc))


def register_tool(tool_cls):
    ToolRegistry.register(tool_cls())
    return tool_cls
