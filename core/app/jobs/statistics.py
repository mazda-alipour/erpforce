"""StatisticsCollectorJob: pulls record counts from business services into a snapshot."""
from app.jobs.base import BaseJob
from app.jobs.context import JobContext
from app.jobs.urls import service_url_for


class StatisticsCollectorJob(BaseJob):
    name = "statistics_collector"

    def __init__(self, context: JobContext):
        super().__init__()
        self.context = context
        self.interval_seconds = context.settings.statistics_interval

    async def run_once(self) -> None:
        stats = {}
        async with await self.context.client() as client:
            for key, url in {
                "customers": service_url_for(self.context, "trade") + "/api/v1/customers",
                "products": service_url_for(self.context, "inventory") + "/api/v1/products",
                "contacts": service_url_for(self.context, "crm") + "/api/v1/crm/contacts",
                "employees": service_url_for(self.context, "hr") + "/api/v1/hr/employees",
            }.items():
                try:
                    response = await client.get(url)
                    body = response.json() if response.status_code == 200 else {}
                    content = body if isinstance(body, list) else body.get("content", [])
                    stats[key] = len(content)
                except Exception as exc:
                    self.log.warning("stats for %s failed: %s", key, exc)
        self.context.record("statistics", stats)
        self.log.info("statistics: %s", stats)
