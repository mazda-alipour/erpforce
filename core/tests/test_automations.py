"""Tests for the automation engine: triggers, conditions, actions and webhook routing."""
from app.automations.engine import Action, ActionRegistry, AutomationEngine, conditions_match, register_action
from app.automations.store import AutomationStore


class CollectingAction(Action):
    type = "collect_test"
    executed = []

    def execute(self, params, event):
        CollectingAction.executed.append({"params": params, "event": event})
        return {"collected": len(CollectingAction.executed)}


class ExplodingAction(Action):
    type = "explode_test"

    def execute(self, params, event):
        raise RuntimeError("boom")


def make_engine():
    store = AutomationStore()
    engine = AutomationEngine(store)
    return store, engine


def setup_function(function):
    ActionRegistry.reset()
    ActionRegistry.register(CollectingAction())
    ActionRegistry.register(ExplodingAction())
    CollectingAction.executed = []


def test_conditions_match_field_paths():
    payload = {"invoice": {"status": "OVERDUE", "amount": 100}}
    assert conditions_match([{"field": "invoice.status", "equals": "OVERDUE"}], payload)
    assert not conditions_match([{"field": "invoice.status", "equals": "PAID"}], payload)
    assert conditions_match([{"field": "invoice.amount", "contains": "0"}], payload)
    assert not conditions_match([{"field": "missing.path", "equals": "x"}], payload)
    assert conditions_match([], payload)


def test_event_trigger_executes_actions():
    store, engine = make_engine()
    store.save_automation({
        "name": "overdue alarm",
        "trigger": {"type": "event", "name": "invoice.overdue"},
        "conditions": [{"field": "status", "equals": "OVERDUE"}],
        "actions": [{"type": "collect_test", "params": {"channel": "SMS"}}],
    })
    store.save_automation({
        "name": "other event",
        "trigger": {"type": "event", "name": "invoice.paid"},
        "actions": [{"type": "collect_test", "params": {}}],
    })
    results = engine.fire_event("invoice.overdue", {"status": "OVERDUE", "amount": 100})
    assert len(results) == 1
    assert results[0]["status"] == "DONE"
    assert len(CollectingAction.executed) == 1
    assert CollectingAction.executed[0]["event"]["payload"]["status"] == "OVERDUE"


def test_condition_mismatch_skips_rule():
    store, engine = make_engine()
    store.save_automation({
        "name": "only overdue",
        "trigger": {"type": "event", "name": "invoice.overdue"},
        "conditions": [{"field": "status", "equals": "OVERDUE"}],
        "actions": [{"type": "collect_test", "params": {}}],
    })
    results = engine.fire_event("invoice.overdue", {"status": "PAID"})
    assert results == []
    assert CollectingAction.executed == []
    runs = store.list_automation_runs()
    assert runs[-1]["status"] == "SKIPPED"


def test_manual_trigger():
    store, engine = make_engine()
    rule = store.save_automation({
        "name": "manual job",
        "trigger": {"type": "manual"},
        "actions": [{"type": "collect_test", "params": {"x": 1}}],
    })
    result = engine.run_manual(rule["id"], {"hello": True})
    assert result["status"] == "DONE"
    assert CollectingAction.executed[0]["event"]["payload"]["hello"] is True


def test_manual_run_of_unknown_rule_is_error():
    _, engine = make_engine()
    assert engine.run_manual("missing", {})["ok"] is False


def test_webhook_trigger_uses_secret():
    store, engine = make_engine()
    rule = store.save_automation({
        "name": "hooked",
        "trigger": {"type": "webhook"},
        "actions": [{"type": "collect_test", "params": {}}],
    })
    assert rule["secret"]
    result = engine.run_webhook(rule["secret"], {"form": "x"})
    assert result["status"] == "DONE"
    assert engine.run_webhook("wrong-secret", {})["ok"] is False


def test_action_failure_marks_run():
    store, engine = make_engine()
    rule = store.save_automation({
        "name": "broken",
        "trigger": {"type": "manual"},
        "actions": [{"type": "explode_test", "params": {}}],
    })
    result = engine.run_manual(rule["id"])
    assert result["status"] == "ACTION_FAILED"


def test_disabled_rules_do_not_fire():
    store, engine = make_engine()
    store.save_automation({
        "name": "off",
        "enabled": False,
        "trigger": {"type": "event", "name": "invoice.overdue"},
        "actions": [{"type": "collect_test", "params": {}}],
    })
    assert engine.fire_event("invoice.overdue", {"status": "OVERDUE"}) == []
    assert CollectingAction.executed == []
