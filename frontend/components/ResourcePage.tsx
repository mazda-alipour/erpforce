"use client";

import { useCallback, useEffect, useState } from "react";
import { api } from "@/lib/api";

export interface Column {
  key: string;
  label: string;
}

interface ResourcePageProps {
  title: string;
  service: string;
  listPath: string;
  columns: Column[];
  createPath?: string;
  createFields?: { key: string; label: string; type?: string }[];
  extraRowActions?: { label: string; path: (row: Record<string, unknown>) => string; method?: string }[];
}

export default function ResourcePage({
  title,
  service,
  listPath,
  columns,
  createPath,
  createFields,
  extraRowActions,
}: ResourcePageProps) {
  const [rows, setRows] = useState<Record<string, unknown>[]>([]);
  const [error, setError] = useState("");
  const [form, setForm] = useState<Record<string, string>>({});
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    setError("");
    try {
      const body = await api<Record<string, unknown>[]>(`/gateway/${service}${listPath}`);
      setRows(Array.isArray(body) ? body : (body as { content?: Record<string, unknown>[] }).content || []);
    } catch (exc) {
      setError((exc as Error).message);
    }
  }, [service, listPath]);

  useEffect(() => {
    load();
  }, [load]);

  async function create() {
    setBusy(true);
    setError("");
    try {
      await api(`/gateway/${service}${createPath}`, { method: "POST", body: JSON.stringify(form) });
      setForm({});
      await load();
    } catch (exc) {
      setError((exc as Error).message);
    } finally {
      setBusy(false);
    }
  }

  async function rowAction(path: string, method: string) {
    setError("");
    try {
      await api(path, { method });
      await load();
    } catch (exc) {
      setError((exc as Error).message);
    }
  }

  return (
    <div className="panel">
      <h2>{title}</h2>
      {error && <p className="error">{error}</p>}
      <div className="table-wrap">
        <table>
          <thead>
            <tr>
              {columns.map((column) => (
                <th key={column.key}>{column.label}</th>
              ))}
              {extraRowActions && <th>عملیات</th>}
            </tr>
          </thead>
          <tbody>
            {rows.map((row, index) => (
              <tr key={index}>
                {columns.map((column) => (
                  <td key={column.key}>{String(row[column.key] ?? "-")}</td>
                ))}
                {extraRowActions && (
                  <td>
                    <div className="row-actions">
                      {extraRowActions.map((action) => (
                        <button
                          key={action.label}
                          className="btn secondary small"
                          onClick={() => rowAction(`/gateway/${service}${action.path(row)}`, action.method || "POST")}
                        >
                          {action.label}
                        </button>
                      ))}
                    </div>
                  </td>
                )}
              </tr>
            ))}
            {rows.length === 0 && (
              <tr>
                <td colSpan={columns.length + (extraRowActions ? 1 : 0)} className="muted">
                  موردی ثبت نشده است
                </td>
              </tr>
            )}
          </tbody>
        </table>
      </div>

      {createPath && createFields && (
        <div className="form-section">
          <h3>ثبت جدید</h3>
          <div className="field-grid">
            {createFields.map((field) => (
              <div key={field.key}>
                <label htmlFor={`field-${field.key}`}>{field.label}</label>
                <input
                  id={`field-${field.key}`}
                  type={field.type || "text"}
                  value={form[field.key] || ""}
                  onChange={(event) => setForm({ ...form, [field.key]: event.target.value })}
                />
              </div>
            ))}
          </div>
          <div className="form-actions">
            <button className="btn" disabled={busy} onClick={create}>
              ذخیره
            </button>
          </div>
        </div>
      )}
    </div>
  );
}
