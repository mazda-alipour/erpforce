"""JobLoader: discovers every BaseJob subclass in the jobs package and launches it as a task."""
import asyncio
import importlib
import inspect
import pkgutil


from app.jobs import base as base_module
from app.jobs.base import BaseJob
from app.jobs.context import JobContext


def discover_job_classes() -> list[type]:
    package = importlib.import_module("app.jobs")
    classes = []
    for module_info in pkgutil.iter_modules(package.__path__):
        if module_info.name in ("base", "context", "loader", "urls"):
            continue
        module = importlib.import_module(f"app.jobs.{module_info.name}")
        for _, member in inspect.getmembers(module, inspect.isclass):
            if issubclass(member, BaseJob) and member is not BaseJob and member.__module__ == module.__name__:
                classes.append(member)
    return classes


def _make_event_fire(context: JobContext):
    import os

    core_url = os.environ.get("CORE_SELF_URL", "http://localhost:8080").rstrip("/")

    def fire(name: str, payload: dict) -> None:
        async def post() -> None:
            async with await context.client() as client:
                await client.post(core_url + "/api/v1/events", json={"name": name, "payload": payload})

        asyncio.ensure_future(post())

    return fire


def instantiate(job_cls, context: JobContext) -> BaseJob:
    signature = inspect.signature(job_cls.__init__)
    kwargs = {}
    if "fire_event" in signature.parameters:
        kwargs["fire_event"] = _make_event_fire(context)
    return job_cls(context, **kwargs)


async def launch_all(context: JobContext) -> list[asyncio.Task]:
    tasks = []
    for job_cls in discover_job_classes():
        job = instantiate(job_cls, context)
        tasks.append(asyncio.ensure_future(job.run_forever()))
        job.log.info("launched with interval %ss", job.interval_seconds)
    return tasks
