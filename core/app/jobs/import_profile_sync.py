"""ImportProfileSyncJob: keeps a snapshot of available import adapters and profiles."""
from app.jobs.base import BaseJob
from app.jobs.context import JobContext
from app.jobs.urls import service_url_for


class ImportProfileSyncJob(BaseJob):
    name = "import_profile_sync"

    def __init__(self, context: JobContext):
        super().__init__()
        self.context = context
        self.interval_seconds = context.settings.import_profile_sync_interval

    async def run_once(self) -> None:
        async with await self.context.client() as client:
            response = await client.get(service_url_for(self.context, "integration") + "/api/v1/imports/adapters")
            if response.status_code == 200:
                self.context.record("import_adapters", response.json())
                self.log.info("adapters synced: %s", response.json())
            else:
                self.log.warning("adapters unavailable: HTTP %d", response.status_code)
