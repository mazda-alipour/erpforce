"""Tests for the periodic job framework: loop behavior, discovery, and job logic."""
import asyncio

import httpx
import pytest

from app.config import Settings
from app.jobs.base import BaseJob
from app.jobs.cache_warming import CacheWarmJob
from app.jobs.context import JobContext
from app.jobs.health_check import ServiceHealthCheckJob
from app.jobs.import_profile_sync import ImportProfileSyncJob
from app.jobs.loader import discover_job_classes, instantiate
from app.jobs.overdue_reminders import OverdueReminderJob
from app.jobs.statistics import StatisticsCollectorJob
from app.jobs.stock_alerts import StockAlertJob
from app.registry import ServiceDefinition, ServiceRegistry


def make_context(settings=None) -> JobContext:
    settings = settings or Settings(
        log_level="WARNING",
        auth_service_url="http://auth-test",
        trade_service_url="http://trade-test",
        inventory_service_url="http://inventory-test",
        crm_service_url="http://crm-test",
        hr_service_url="http://hr-test",
        integration_service_url="http://integration-test",
        accounting_service_url="http://accounting-test",
    )
    registry = ServiceRegistry([ServiceDefinition("auth", "http://auth-test")])
    return JobContext(registry, settings)


class CountingJob(BaseJob):
    name = "counting"
    runs = 0

    async def run_once(self):
        CountingJob.runs += 1
        if CountingJob.runs >= 2:
            self.stop()


def test_loop_runs_until_stopped_and_survives_errors():
    class FlakyJob(BaseJob):
        name = "flaky"
        attempts = 0

        async def run_once(self):
            FlakyJob.attempts += 1
            if FlakyJob.attempts == 1:
                raise RuntimeError("boom")
            self.stop()

    job = FlakyJob()
    job.interval_seconds = 0.01
    asyncio.get_event_loop().run_until_complete(job.run_forever())
    assert FlakyJob.attempts == 2


def test_run_once_abstract():
    job = BaseJob()
    with pytest.raises(NotImplementedError):
        asyncio.get_event_loop().run_until_complete(job.run_once())


def test_discover_finds_all_six_jobs():
    classes = discover_job_classes()
    names = sorted(cls.__name__ for cls in classes)
    assert names == ["CacheWarmJob", "ImportProfileSyncJob", "OverdueReminderJob",
                     "ServiceHealthCheckJob", "StatisticsCollectorJob", "StockAlertJob"]


def test_instantiate_passes_fire_event_when_supported():
    context = make_context()
    job = instantiate(ServiceHealthCheckJob, context)
    assert job.name == "service_health_check"
    job2 = instantiate(StockAlertJob, context)
    assert callable(job2.fire_event)


@pytest.mark.asyncio
async def test_health_job_updates_registry_and_snapshot():
    context = make_context()

    def handler(request: httpx.Request) -> httpx.Response:
        return httpx.Response(200, json={"status": "UP"})

    async def fake_client():
        return httpx.AsyncClient(transport=httpx.MockTransport(handler))

    context.client = fake_client
    job = ServiceHealthCheckJob(context)
    await job.run_once()
    assert context.registry.snapshot("auth").status == "UP"
    assert context.snapshots["health"]["services"]["auth"] == "UP"


@pytest.mark.asyncio
async def test_statistics_job_counts_records():
    context = make_context()

    def handler(request: httpx.Request) -> httpx.Response:
        return httpx.Response(200, json=[{"id": "1"}, {"id": "2"}])

    async def fake_client():
        return httpx.AsyncClient(transport=httpx.MockTransport(handler))

    context.client = fake_client
    job = StatisticsCollectorJob(context)
    await job.run_once()
    assert context.snapshots["statistics"]["customers"] == 2
    assert context.snapshots["statistics"]["products"] == 2


@pytest.mark.asyncio
async def test_stock_alert_job_fires_event_for_low_stock():
    context = make_context()
    fired = []

    def handler(request: httpx.Request) -> httpx.Response:
        if "/products" in str(request.url):
            return httpx.Response(200, json=[{"id": "p1", "sku": "S1", "name": "item"}])
        return httpx.Response(200, json={"balance": 2})

    async def fake_client():
        return httpx.AsyncClient(transport=httpx.MockTransport(handler))

    context.client = fake_client
    job = StockAlertJob(context, fire_event=lambda name, payload: fired.append((name, payload)))
    await job.run_once()
    assert fired and fired[0][0] == "stock.low"
    assert context.snapshots["stock_alerts"][0]["sku"] == "S1"


@pytest.mark.asyncio
async def test_overdue_reminder_job_flags_old_unpaid_invoices():
    import datetime

    context = make_context()
    fired = []
    old_date = (datetime.date.today() - datetime.timedelta(days=60)).isoformat()

    def handler(request: httpx.Request) -> httpx.Response:
        return httpx.Response(200, json=[
            {"number": 1, "status": "ISSUED", "date": old_date, "partyName": "a", "total": 10},
            {"number": 2, "status": "ISSUED", "date": datetime.date.today().isoformat(),
             "partyName": "b", "total": 5},
        ])

    async def fake_client():
        return httpx.AsyncClient(transport=httpx.MockTransport(handler))

    context.client = fake_client
    job = OverdueReminderJob(context, fire_event=lambda name, payload: fired.append((name, payload)))
    await job.run_once()
    assert len(context.snapshots["overdue_invoices"]) == 1
    assert fired[0][0] == "invoice.overdue"


@pytest.mark.asyncio
async def test_cache_warm_and_profile_sync_record_snapshots():
    context = make_context()

    def handler(request: httpx.Request) -> httpx.Response:
        if "adapters" in str(request.url):
            return httpx.Response(200, json=[{"code": "generic_csv"}])
        return httpx.Response(200, json=[])

    async def fake_client():
        return httpx.AsyncClient(transport=httpx.MockTransport(handler))

    context.client = fake_client
    await CacheWarmJob(context).run_once()
    await ImportProfileSyncJob(context).run_once()
    assert context.snapshots["import_adapters"] == [{"code": "generic_csv"}]
    assert all(entry["status"] == 200 for entry in context.snapshots["cache_warming"])
