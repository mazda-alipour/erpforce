"""AutomationStore: in-memory store for automation rules and their run history."""
import secrets
import time


class AutomationStore:
    def __init__(self):
        self._rules: dict[str, dict] = {}
        self._runs: list[dict] = []
        self._sequence = 0

    def save_automation(self, rule: dict) -> dict:
        self._sequence += 1
        rule = dict(rule)
        rule["id"] = rule.get("id") or f"auto-{self._sequence}"
        rule.setdefault("enabled", True)
        if rule.get("trigger", {}).get("type") == "webhook" and "secret" not in rule:
            rule["secret"] = secrets.token_hex(16)
        self._rules[rule["id"]] = rule
        return rule

    def get_automation(self, automation_id: str) -> dict | None:
        return self._rules.get(automation_id)

    def get_automation_by_secret(self, secret: str) -> dict | None:
        for rule in self._rules.values():
            if rule.get("secret") == secret:
                return rule
        return None

    def list_automations(self, event_name: str | None = None) -> list[dict]:
        rules = list(self._rules.values())
        if event_name is not None:
            rules = [r for r in rules
                     if r.get("trigger", {}).get("type") == "event"
                     and r.get("trigger", {}).get("name") == event_name]
        return rules

    def delete_automation(self, automation_id: str) -> bool:
        return self._rules.pop(automation_id, None) is not None

    def save_automation_run(self, run: dict) -> dict:
        run["id"] = f"auto-run-{len(self._runs) + 1}"
        run["at"] = time.time()
        self._runs.append(run)
        return run

    def list_automation_runs(self, automation_id: str | None = None) -> list[dict]:
        if automation_id is None:
            return list(self._runs)
        return [r for r in self._runs if r.get("automation_id") == automation_id]
