"""Shared helpers for jobs to resolve service URLs from settings."""
from app.jobs.context import JobContext

SERVICE_SETTING_MAP = {
    "auth": "auth_service_url",
    "file": "file_service_url",
    "notification": "notification_service_url",
    "accounting": "accounting_service_url",
    "inventory": "inventory_service_url",
    "trade": "trade_service_url",
    "crm": "crm_service_url",
    "hr": "hr_service_url",
    "office": "office_service_url",
    "integration": "integration_service_url",
    "billing": "billing_service_url",
    "reporting": "reporting_service_url",
    "support": "support_service_url",
}


def service_url_for(context: JobContext, service: str) -> str:
    return getattr(context.settings, SERVICE_SETTING_MAP[service]).rstrip("/")
