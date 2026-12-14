"""Tests for the tool registry: discovery, allowlists, permissions and dry-run safety."""
import pytest

from app.agents.registry import ToolRegistry, register_tool
from app.agents.tools import Tool, ToolContext, ToolResult, ToolRisk
from app.security import AuthContext


class EchoTool(Tool):
    name = "echo_test"
    description = "echoes input"
    required_permission = "echo.use"
    risk = ToolRisk.READ
    input_schema = {"type": "object", "required": ["text"]}

    def execute(self, context, args):
        return ToolResult(ok=True, data={"echo": args["text"]})


class CriticalTool(Tool):
    name = "critical_test"
    description = "does something critical"
    required_permission = "critical.use"
    risk = ToolRisk.CRITICAL
    input_schema = {"type": "object", "required": []}

    def execute(self, context, args):
        return ToolResult(ok=True, data={"executed": True})


@pytest.fixture(autouse=True)
def clean_registry(monkeypatch):
    monkeypatch.setattr(ToolRegistry, "_tools", {})


def test_registered_tools_are_discoverable():
    register_tool(EchoTool)
    register_tool(CriticalTool)
    names = [tool.name for tool in ToolRegistry.all()]
    assert names == ["echo_test", "critical_test"]


def test_unknown_tool_is_rejected():
    context = ToolContext("t", "u", {"echo.use", "critical.use"}, "token")
    result = ToolRegistry.execute("nope", context, {})
    assert not result.ok


def test_allowlist_blocks_unlisted_tools():
    register_tool(EchoTool)
    register_tool(CriticalTool)
    context = ToolContext("t", "u", {"echo.use", "critical.use"}, "token")
    result = ToolRegistry.execute("critical_test", context, {}, allowed_tools=["echo_test"])
    assert not result.ok
    assert "allowlist" in result.error


def test_required_args_validated():
    register_tool(EchoTool)
    context = ToolContext("t", "u", {"echo.use", "critical.use"}, "token")
    result = ToolRegistry.execute("echo_test", context, {})
    assert not result.ok
    assert "missing required argument" in result.error


def test_permission_is_enforced():
    register_tool(EchoTool)
    no_perm = ToolContext("t", "u", set(), "token")
    result = ToolRegistry.execute("echo_test", no_perm, {"text": "hi"})
    assert not result.ok
    assert "missing permission" in result.error
    with_perm = ToolContext("t", "u", {"echo.use"}, "token")
    result = ToolRegistry.execute("echo_test", with_perm, {"text": "hi"})
    assert result.ok and result.data == {"echo": "hi"}


def test_wildcard_permission_grants_tool():
    register_tool(EchoTool)
    admin = ToolContext("t", "u", {"*"}, "token")
    assert ToolRegistry.execute("echo_test", admin, {"text": "x"}).ok


def test_dry_run_skips_non_read_tools():
    register_tool(CriticalTool)
    context = ToolContext("t", "u", {"echo.use", "critical.use"}, "token", dry_run=True)
    result = ToolRegistry.execute("critical_test", context, {})
    assert result.ok
    assert result.data["dry_run"] is True


def test_dry_run_still_executes_read_tools():
    register_tool(EchoTool)
    context = ToolContext("t", "u", {"echo.use", "critical.use"}, "token", dry_run=True)
    result = ToolRegistry.execute("echo_test", context, {"text": "hi"})
    assert result.ok and result.data == {"echo": "hi"}


def test_specs_expose_metadata():
    register_tool(CriticalTool)
    specs = ToolRegistry.specs()
    assert specs[0]["risk"] == ToolRisk.CRITICAL
    assert specs[0]["required_permission"] == "critical.use"
