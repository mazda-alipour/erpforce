"""Structured JSON logging with correlation context vars and optional direct shipping to Grafana Loki."""
import json
import logging
import os
import threading
import time
from contextvars import ContextVar

import httpx

request_id_var: ContextVar[str | None] = ContextVar("request_id", default=None)
tenant_var: ContextVar[str | None] = ContextVar("tenant", default=None)


class JsonFormatter(logging.Formatter):
    def format(self, record: logging.LogRecord) -> str:
        payload = {
            "timestamp": self.formatTime(record, "%Y-%m-%dT%H:%M:%S%z"),
            "service": os.environ.get("SERVICE_NAME", "core"),
            "level": record.levelname,
            "logger": record.name,
            "message": record.getMessage(),
            "tenant": tenant_var.get(),
            "requestId": request_id_var.get(),
        }
        if record.exc_info:
            payload["exception"] = self.formatException(record.exc_info)
        return json.dumps(payload, ensure_ascii=False)


class LokiHandler(logging.Handler):
    def __init__(self, loki_url: str, service: str):
        super().__init__()
        self._url = loki_url.rstrip("/") + "/loki/api/v1/push"
        self._service = service
        self._lock = threading.Lock()

    def emit(self, record: logging.LogRecord) -> None:
        line = self.format(record)
        payload = {
            "streams": [
                {
                    "stream": {"service": self._service, "level": record.levelname},
                    "values": [[str(int(time.time() * 1e9)), line]],
                }
            ]
        }
        try:
            with self._lock:
                httpx.post(self._url, json=payload, timeout=3.0)
        except Exception:
            pass


def configure_logging(service_name: str, log_level: str = "INFO", loki_url: str | None = None) -> None:
    os.environ.setdefault("SERVICE_NAME", service_name)
    root = logging.getLogger()
    root.setLevel(log_level)
    root.handlers.clear()
    handler = logging.StreamHandler()
    handler.setFormatter(JsonFormatter())
    root.addHandler(handler)
    if loki_url:
        loki = LokiHandler(loki_url, service_name)
        loki.setFormatter(JsonFormatter())
        root.addHandler(loki)
