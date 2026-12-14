"""Automation framework: rules of trigger -> conditions -> actions with pluggable action classes."""
from abc import ABC, abstractmethod
from typing import Any


class Action(ABC):
    type: str = ""

    @abstractmethod
    def execute(self, params: dict, event: dict) -> dict:
        raise NotImplementedError


class ActionRegistry:
    _actions: dict[str, Action] = {}

    @classmethod
    def register(cls, action: Action) -> None:
        cls._actions[action.type] = action

    @classmethod
    def get(cls, action_type: str) -> Action | None:
        return cls._actions.get(action_type)

    @classmethod
    def types(cls) -> list[str]:
        return list(cls._actions.keys())

    @classmethod
    def reset(cls) -> None:
        cls._actions = {}

    @classmethod
    def dispatch(cls, action_type: str, params: dict, event: dict) -> dict:
        action = cls._actions.get(action_type)
        if action is None:
            return {"ok": False, "error": f"unknown action type '{action_type}'"}
        try:
            return {"ok": True, "result": action.execute(params or {}, event or {})}
        except Exception as exc:
            return {"ok": False, "error": str(exc)}


def register_action(action_cls):
    ActionRegistry.register(action_cls())
    return action_cls


def conditions_match(conditions: list[dict], event: dict) -> bool:
    for condition in conditions or []:
        value = event
        for part in str(condition.get("field", "")).split("."):
            if isinstance(value, dict):
                value = value.get(part)
            else:
                value = None
                break
        expected = condition.get("equals")
        if expected is not None and value != expected:
            return False
        contains = condition.get("contains")
        if contains is not None and (value is None or contains not in str(value)):
            return False
    return True


class AutomationEngine:
    def __init__(self, store, action_executor=None):
        self.store = store
        self.action_executor = action_executor or ActionRegistry.dispatch

    def fire_event(self, event_name: str, payload: dict) -> list[dict]:
        event = {"name": event_name, "payload": payload or {}}
        results = []
        for rule in self.store.list_automations(event_name=event_name):
            if not rule.get("enabled", True):
                continue
            if not conditions_match(rule.get("conditions"), event["payload"]):
                self.store.save_automation_run({
                    "automation_id": rule["id"], "trigger": "event", "event": event,
                    "status": "SKIPPED", "action_results": [],
                })
                continue
            results.append(self._execute_rule(rule, "event", event))
        return results

    def run_manual(self, automation_id: str, payload: dict | None = None) -> dict:
        rule = self.store.get_automation(automation_id)
        if rule is None:
            return {"ok": False, "error": "automation not found"}
        if not rule.get("enabled", True):
            return {"ok": False, "error": "automation disabled"}
        return self._execute_rule(rule, "manual", {"name": "manual", "payload": payload or {}})

    def run_webhook(self, rule_secret: str, payload: dict) -> dict:
        rule = self.store.get_automation_by_secret(rule_secret)
        if rule is None:
            return {"ok": False, "error": "unknown webhook"}
        return self._execute_rule(rule, "webhook", {"name": "webhook", "payload": payload or {}})

    def run_scheduled(self, rule: dict) -> dict:
        return self._execute_rule(rule, "schedule", {"name": "schedule", "payload": {}})

    def _execute_rule(self, rule: dict, trigger: str, event: dict) -> dict:
        action_results = []
        for action in rule.get("actions", []):
            action_results.append({
                "type": action.get("type"),
                "outcome": self.action_executor(action.get("type"), action.get("params", {}), event),
            })
        status = "DONE" if all(r["outcome"].get("ok") for r in action_results) else "ACTION_FAILED"
        return self.store.save_automation_run({
            "automation_id": rule["id"], "trigger": trigger, "event": event,
            "status": status, "action_results": action_results,
        })


@register_action
class LogEventAction(Action):
    type = "log_event"

    def execute(self, params: dict, event: dict) -> dict:
        return {"logged": {"event": event.get("name"), "params": params}}


@register_action
class WebhookAction(Action):
    type = "webhook_call"

    def execute(self, params: dict, event: dict) -> dict:
        import httpx

        response = httpx.post(params["url"], json={"event": event}, timeout=15.0)
        return {"status_code": response.status_code}
