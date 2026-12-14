"""Notification actions for the automation engine, calling the notification service."""
import os

import httpx

from app.automations.engine import register_action, Action


def notification_url() -> str:
    return os.environ.get("NOTIFICATION_SERVICE_URL", "http://localhost:8103").rstrip("/")


@register_action
class SendNotificationAction(Action):
    type = "send_notification"

    def execute(self, params: dict, event: dict) -> dict:
        headers = {}
        token = params.get("access_token") or ""
        if token:
            headers["Authorization"] = f"Bearer {token}"
        body = {
            "channel": params.get("channel", "SMS"),
            "recipient": params.get("recipient", ""),
            "subject": params.get("subject", "ERP automation"),
            "body": str(params.get("body", "")).format(event=event),
        }
        response = httpx.post(notification_url() + "/api/v1/notifications", json=body,
                              headers=headers, timeout=15.0)
        return {"status_code": response.status_code}
