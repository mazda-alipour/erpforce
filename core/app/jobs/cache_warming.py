"""CacheWarmJob: pre-fetches frequently-read endpoints to warm service caches."""
from app.jobs.base import BaseJob
from app.jobs.context import JobContext
from app.jobs.urls import service_url_for


class CacheWarmJob(BaseJob):
    name = "cache_warming"

    def __init__(self, context: JobContext):
        super().__init__()
        self.context = context
        self.interval_seconds = context.settings.cache_warm_interval

    async def run_once(self) -> None:
        warmed = []
        async with await self.context.client() as client:
            endpoints = [
                service_url_for(self.context, "trade") + "/api/v1/customers",
                service_url_for(self.context, "inventory") + "/api/v1/products",
                service_url_for(self.context, "integration") + "/api/v1/imports/adapters",
            ]
            for url in endpoints:
                try:
                    response = await client.get(url)
                    warmed.append({"url": url, "status": response.status_code})
                except Exception as exc:
                    self.log.warning("warm failed for %s: %s", url, exc)
        self.context.record("cache_warming", warmed)
        self.log.info("warmed %d endpoints", len(warmed))
