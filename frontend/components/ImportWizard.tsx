"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import { api, gateway } from "@/lib/api";

interface AdapterInfo {
  code: string;
  name: string;
}

interface SessionView {
  id: string;
  filename: string;
  adapterCode: string;
  entityType: string | null;
  status: string;
  totalRows: number;
  validRows: number;
  errorRows: number;
}

const STEPS = ["بارگذاری فایل", "انتخاب نگاشت", "پیش‌نمایش", "اعتبارسنجی", "ثبت نهایی"];
const ENTITY_TYPES = ["PRODUCT", "CUSTOMER", "SUPPLIER", "EMPLOYEE", "CONTACT"];

export default function ImportWizard() {
  const [step, setStep] = useState(0);
  const [adapters, setAdapters] = useState<AdapterInfo[]>([]);
  const [adapter, setAdapter] = useState("");
  const [entityType, setEntityType] = useState("CUSTOMER");
  const [file, setFile] = useState<File | null>(null);
  const [session, setSession] = useState<SessionView | null>(null);
  const [preview, setPreview] = useState<Record<string, unknown>[]>([]);
  const [validation, setValidation] = useState<Record<string, unknown> | null>(null);
  const [mappings, setMappings] = useState<Record<string, string>>({});
  const [headers, setHeaders] = useState<string[]>([]);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [result, setResult] = useState("");
  const fileInput = useRef<HTMLInputElement>(null);

  useEffect(() => {
    gateway<{ tools: string[] }>("integration", "/imports/adapters")
      .then(() => undefined)
      .catch(() => undefined);
    api<{ adapters?: AdapterInfo[] }>(`/gateway/integration/imports/adapters`)
      .then((body) => setAdapters(Array.isArray(body as unknown as AdapterInfo[]) ? (body as unknown as AdapterInfo[]) : []))
      .catch(() => undefined);
  }, []);

  const upload = useCallback(async () => {
    if (!file) {
      setError("ابتدا فایل را انتخاب کنید");
      return;
    }
    setBusy(true);
    setError("");
    try {
      const form = new FormData();
      form.append("file", file);
      const token = localStorage.getItem("erp.accessToken");
      const response = await fetch(
        `${process.env.NEXT_PUBLIC_API_BASE || "http://localhost:8080/api/v1"}/gateway/integration/imports/sessions`,
        { method: "POST", headers: token ? { Authorization: `Bearer ${token}` } : {}, body: form },
      );
      if (!response.ok) throw new Error(`HTTP ${response.status}`);
      const created = (await response.json()) as SessionView;
      setSession(created);
      setAdapter(created.adapterCode);
      setStep(1);
    } catch (exc) {
      setError((exc as Error).message);
    } finally {
      setBusy(false);
    }
  }, [file]);

  const loadPreview = useCallback(async () => {
    if (!session) return;
    setBusy(true);
    setError("");
    try {
      const rows = await gateway<Record<string, unknown>[]>(
        "integration", `/imports/sessions/${session.id}/preview?limit=5`);
      setPreview(rows);
      const rawKeys = rows.length > 0 && rows[0].raw
        ? Object.keys(rows[0].raw as Record<string, unknown>)
        : [];
      setHeaders(rawKeys);
      setStep(2);
    } catch (exc) {
      setError((exc as Error).message);
    } finally {
      setBusy(false);
    }
  }, [session]);

  const applyMapping = useCallback(async () => {
    if (!session) return;
    setBusy(true);
    setError("");
    try {
      const columns = Object.entries(mappings).map(([sourceColumn, targetField]) => ({ sourceColumn, targetField }));
      const updated = await gateway<SessionView>("integration", `/imports/sessions/${session.id}/mapping`, {
        method: "POST",
        body: JSON.stringify({ entityType, columns }),
      });
      setSession(updated);
      await loadPreview();
      setStep(3);
    } catch (exc) {
      setError((exc as Error).message);
    } finally {
      setBusy(false);
    }
  }, [session, mappings, entityType, loadPreview]);

  const validate = useCallback(async () => {
    if (!session) return;
    setBusy(true);
    setError("");
    try {
      const report = await gateway<Record<string, unknown>>(
        "integration", `/imports/sessions/${session.id}/validate`, { method: "POST" });
      setValidation(report);
      setStep(4);
    } catch (exc) {
      setError((exc as Error).message);
    } finally {
      setBusy(false);
    }
  }, [session]);

  const commit = useCallback(async () => {
    if (!session) return;
    setBusy(true);
    setError("");
    try {
      const report = await gateway<{ committed: number; failed: number }>(
        "integration", `/imports/sessions/${session.id}/commit`, { method: "POST" });
      setResult(`${report.committed} ردیف ثبت شد، ${report.failed} ردیف ناموفق`);
    } catch (exc) {
      setError((exc as Error).message);
    } finally {
      setBusy(false);
    }
  }, [session]);

  return (
    <div className="panel">
      <h2>درون‌ریزی اطلاعات</h2>
      <div className="wizard-steps">
        {STEPS.map((label, index) => (
          <span key={label} className={index === step ? "active" : ""}>{label}</span>
        ))}
      </div>
      {error && <p className="error">{error}</p>}
      {result && <p className="ok">{result}</p>}

      {step === 0 && (
        <div className="field-grid">
          <div>
            <label htmlFor="file">فایل اکسل یا CSV</label>
            <input
              id="file"
              ref={fileInput}
              type="file"
              accept=".csv,.xlsx,.xls"
              onChange={(event) => setFile(event.target.files?.[0] || null)}
            />
          </div>
          <div>
            <label htmlFor="entity-type">نوع داده</label>
            <select id="entity-type" value={entityType} onChange={(event) => setEntityType(event.target.value)}>
              {ENTITY_TYPES.map((type) => (
                <option key={type} value={type}>{type}</option>
              ))}
            </select>
          </div>
          <div className="form-actions">
            <button className="btn" disabled={busy} onClick={upload}>
              بارگذاری و تشخیص قالب
            </button>
          </div>
        </div>
      )}

      {step === 1 && session && (
        <div>
          <p>فایل تشخیص داده شد: <strong>{session.adapterCode}</strong> ({session.totalRows} ردیف)</p>
          <div className="form-actions">
            <button className="btn" disabled={busy} onClick={loadPreview}>ادامه به نگاشت ستون‌ها</button>
          </div>
        </div>
      )}

      {step === 2 && (
        <div>
          <p>ستون فایل را به فیلد استاندارد متصل کنید:</p>
          <div className="field-grid">
            {headers.map((header) => (
              <div key={header}>
                <label htmlFor={`map-${header}`}>{header}</label>
                <input
                  id={`map-${header}`}
                  placeholder="مثلا name یا sale_price (خالی = نادیده)"
                  value={mappings[header] || ""}
                  onChange={(event) => setMappings({ ...mappings, [header]: event.target.value })}
                />
              </div>
            ))}
          </div>
          <div className="form-actions">
            <button className="btn" disabled={busy} onClick={applyMapping}>
              اعمال نگاشت
            </button>
          </div>
        </div>
      )}

      {step === 3 && (
        <div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr><th>ردیف</th><th>داده تبدیل‌شده</th><th>خطا</th></tr>
              </thead>
              <tbody>
                {preview.map((row, index) => (
                  <tr key={index}>
                    <td>{String(row.rowIndex)}</td>
                    <td style={{ whiteSpace: "pre-wrap" }}>{JSON.stringify(row.canonical ?? {}, null, 0)}</td>
                    <td style={{ whiteSpace: "pre-wrap" }}>{JSON.stringify(row.errors ?? {}, null, 0)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <div className="form-actions">
            <button className="btn" disabled={busy} onClick={validate}>
              اعتبارسنجی همه ردیف‌ها
            </button>
          </div>
        </div>
      )}

      {step === 4 && validation && (
        <div>
          <p>
            معتبر: {String(validation.valid)} — نامعتبر: {String(validation.invalid)}
          </p>
          <div className="form-actions">
            <button
              className="btn"
              disabled={busy || Number(validation.invalid) > 0 || !session}
              onClick={commit}
            >
              ثبت نهایی در سرویس مقصد
            </button>
          </div>
        </div>
      )}
    </div>
  );
}
