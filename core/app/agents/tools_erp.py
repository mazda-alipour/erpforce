"""Built-in ERP tools: thin HTTP clients over backend services, treated as data-bound capabilities."""
import os

import httpx

from app.agents.registry import ToolRegistry
from app.agents.tools import Tool, ToolContext, ToolResult, ToolRisk


def service_url(name: str) -> str:
    return os.environ.get(f"{name.upper()}_SERVICE_URL", "http://localhost:8081").rstrip("/")


def register_all() -> None:
    for tool_cls in [CustomersListTool, StockLevelTool, DraftJournalEntryTool, SendSmsTool]:
        ToolRegistry.register(tool_cls())


def service_url(name: str) -> str:
    return os.environ.get(f"{name.upper()}_SERVICE_URL", "http://localhost:8081").rstrip("/")


def _request(context: ToolContext | None, method: str, url: str, json_body: dict | None = None) -> ToolResult:
    headers = {}
    if context is not None and context.access_token:
        headers["Authorization"] = f"Bearer {context.access_token}"
        headers["X-Tenant-Id"] = context.tenant_id
    try:
        response = httpx.request(method, url, headers=headers, json=json_body, timeout=15.0)
        if response.status_code >= 400:
            return ToolResult(ok=False, error=f"HTTP {response.status_code}: {response.text[:200]}")
        return ToolResult(ok=True, data=response.json() if response.content else None)
    except httpx.HTTPError as exc:
        return ToolResult(ok=False, error=str(exc))


class CustomersListTool(Tool):
    name = "customers_list"
    description = "List customers of the current tenant from the trade service."
    required_permission = "trade.read"
    risk = ToolRisk.READ
    input_schema = {"type": "object", "required": []}

    def execute(self, context: ToolContext, args: dict) -> ToolResult:
        return _request(context, "GET", service_url("trade") + "/api/v1/customers")


class StockLevelTool(Tool):
    name = "stock_level"
    description = "Read the stock balance of one product, optionally in one warehouse."
    required_permission = "inventory.read"
    risk = ToolRisk.READ
    input_schema = {"type": "object", "required": ["product_id"],
                    "properties": {"product_id": {"type": "string"},
                                   "warehouse_id": {"type": "string"}}}

    def execute(self, context: ToolContext, args: dict) -> ToolResult:
        url = service_url("inventory") + f"/api/v1/stock/levels?productId={args['product_id']}"
        if args.get("warehouse_id"):
            url += f"&warehouseId={args['warehouse_id']}"
        return _request(context, "GET", url)


class DraftJournalEntryTool(Tool):
    name = "draft_journal_entry"
    description = "Create a draft journal entry (debit/credit lines) in accounting. Posting needs approval."
    required_permission = "accounting.write"
    risk = ToolRisk.CRITICAL
    input_schema = {"type": "object",
                    "required": ["fiscal_year_id", "date", "lines"],
                    "properties": {"fiscal_year_id": {"type": "string"},
                                   "date": {"type": "string"},
                                   "description": {"type": "string"},
                                   "lines": {"type": "array"}}}

    def execute(self, context: ToolContext, args: dict) -> ToolResult:
        body = {"fiscalYearId": args["fiscal_year_id"], "date": args["date"],
                "description": args.get("description", "agent draft"), "lines": args["lines"]}
        return _request(context, "POST", service_url("accounting") + "/api/v1/accounting/journal-entries", body)


class SendSmsTool(Tool):
    name = "send_sms"
    description = "Send one SMS notification through the notification service."
    required_permission = "notification.write"
    risk = ToolRisk.WRITE
    input_schema = {"type": "object", "required": ["recipient", "body"],
                    "properties": {"recipient": {"type": "string"}, "body": {"type": "string"}}}

    def execute(self, context: ToolContext, args: dict) -> ToolResult:
        body = {"channel": "SMS", "recipient": args["recipient"], "body": args["body"]}
        return _request(context, "POST", service_url("notification") + "/api/v1/notifications", body)
