"use client";

import { useCallback, useEffect, useState } from "react";
import { api } from "@/lib/api";

interface AutomationView {
  id: string;
  name: string;
  trigger: { type: string; name?: string };
  conditions: { field: string; equals?: string; contains?: string }[];
  actions: { type: string }[];
  enabled: boolean;
  secret?: string;
}

interface RunView {
  id: string;
  automation_id: string;
  status: string;
}

const TRIGGER_LABEL: Record<string, string> = {
  event: "رویداد",
  manual: "دستی",
  webhook: "وب‌هوک",
  schedule: "زمان‌بندی",
};

export default function AutomationsPage() {
  const [rules, setRules] = useState<AutomationView[]>([]);
  const [error, setError] = useState("");
  const [name, setName] = useState("");
  const [eventType, setEventType] = useState("invoice.overdue");
  const [actionType, setActionType] = useState("log_event");
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    try {
      const body = await api<{ automations: AutomationView[] }>("/automations");
      setRules(body.automations);
    } catch (exc) {
      setError((exc as Error).message);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  async function create() {
    if (!name) {
      setError("نام قاعده را وارد کنید");
      return;
    }
    setBusy(true);
    setError("");
    try {
      await api("/automations", {
        method: "POST",
        body: JSON.stringify({
          name,
          trigger: { type: "event", name: eventType },
          actions: [{ type: actionType, params: {} }],
        }),
      });
      setName("");
      await load();
    } catch (exc) {
      setError((exc as Error).message);
    } finally {
      setBusy(false);
    }
  }

  async function runManually(id: string) {
    setBusy(true);
    setError("");
    try {
      await api(`/automations/${id}/run`, { method: "POST", body: "{}" });
      await load();
    } catch (exc) {
      setError((exc as Error).message);
    } finally {
      setBusy(false);
    }
  }

  async function remove(id: string) {
    try {
      await api(`/automations/${id}`, { method: "DELETE" });
      await load();
    } catch (exc) {
      setError((exc as Error).message);
    }
  }

  return (
    <div className="panel">
      <h2>اتوماسیون‌ها</h2>
      {error && <p className="error">{error}</p>}
      <div className="table-wrap">
        <table>
          <thead>
            <tr><th>نام</th><th>تریگر</th><th>اقدام</th><th>وضعیت</th><th>عملیات</th></tr>
          </thead>
          <tbody>
            {rules.map((rule) => (
              <tr key={rule.id}>
                <td>{rule.name}</td>
                <td>{TRIGGER_LABEL[rule.trigger.type]} {rule.trigger.name || ""}</td>
                <td>{rule.actions.map((action) => action.type).join(", ")}</td>
                <td>
                  <span className={`badge ${rule.enabled ? "" : "down"}`}>
                    {rule.enabled ? "فعال" : "غیرفعال"}
                  </span>
                </td>
                <td>
                  <div className="row-actions">
                    <button className="btn secondary small" disabled={busy} onClick={() => runManually(rule.id)}>اجرا</button>
                    <button className="btn danger small" onClick={() => remove(rule.id)}>حذف</button>
                  </div>
                </td>
              </tr>
            ))}
            {rules.length === 0 && (
              <tr><td colSpan={5} className="muted">قاعده‌ای تعریف نشده است</td></tr>
            )}
          </tbody>
        </table>
      </div>

      <div className="form-section">
        <h3>قاعده جدید</h3>
        <div className="field-grid">
          <label htmlFor="rule-name">نام</label>
          <input id="rule-name" value={name} onChange={(event) => setName(event.target.value)} />
          <label htmlFor="rule-event">رویداد</label>
          <input id="rule-event" value={eventType} onChange={(event) => setEventType(event.target.value)} />
          <label htmlFor="rule-action">اقدام</label>
          <select id="rule-action" value={actionType} onChange={(event) => setActionType(event.target.value)}>
            <option value="log_event">ثبت رویداد</option>
            <option value="send_notification">ارسال اطلاع‌رسانی</option>
            <option value="webhook_call">فراخوانی وب‌هوک</option>
          </select>
        </div>
        <div className="form-actions">
          <button className="btn" disabled={busy} onClick={create}>ایجاد قاعده</button>
        </div>
      </div>
    </div>
  );
}
