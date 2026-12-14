"""ServiceHealthCheckJob: probes every registered service and records snapshots."""
import time

from app.jobs.base import BaseJob
from app.jobs.context import JobContext
from app.registry import probe_all


class ServiceHealthCheckJob(BaseJob):
    name = "service_health_check"

    def __init__(self, context: JobContext):
        super().__init__()
        self.context = context
        self.interval_seconds = context.settings.health_check_interval

    async def run_once(self) -> None:
        async with await self.context.client() as client:
            snapshots = await probe_all(self.context.registry, client)
        for snapshot in snapshots:
            self.context.registry.record(snapshot)
        self.context.record("health", {
            "checked_at": time.time(),
            "services": {s.name: s.status for s in snapshots},
        })
        down = [s.name for s in snapshots if s.status != "UP"]
        if down:
            self.log.warning("services down: %s", ", ".join(down))
        else:
            self.log.info("all %d services up", len(snapshots))
