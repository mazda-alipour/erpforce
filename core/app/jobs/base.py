"""BaseJob: standalone class-based periodic loop with graceful error handling and logging."""
import asyncio
import logging


class BaseJob:
    name = "base"
    interval_seconds = 60

    def __init__(self):
        self._stop = asyncio.Event()
        self.log = logging.getLogger(f"job.{self.name}")

    def stop(self) -> None:
        self._stop.set()

    async def run_forever(self) -> None:
        self.log.info("job started interval=%ss", self.interval_seconds)
        while not self._stop.is_set():
            try:
                await self.run_once()
            except Exception as exc:
                self.log.error("job run failed: %s", exc, exc_info=True)
            try:
                await asyncio.wait_for(self._stop.wait(), timeout=self.interval_seconds)
            except asyncio.TimeoutError:
                pass
        self.log.info("job stopped")

    async def run_once(self) -> None:
        raise NotImplementedError
