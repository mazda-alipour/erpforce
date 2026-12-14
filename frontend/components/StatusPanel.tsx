"use client";

import { useEffect, useState } from "react";
import { api } from "@/lib/api";
import { formatJalali } from "@/lib/jalali";

interface ServiceStatus {
  name: string;
  status: string;
  latency_ms: number | null;
  checked_at: number;
  detail: string | null;
}

const LABELS: Record<string, string> = {
  auth: "احراز هویت",
  file: "فایل",
  notification: "اطلاع‌رسانی",
  accounting: "حسابداری",
  inventory: "انبار",
  trade: "بازرگانی",
  crm: "CRM",
  hr: "منابع انسانی",
  office: "اتوماسیون اداری",
  integration: "درون‌ریزی",
  billing: "اشتراک",
  reporting: "گزارش",
  support: "پشتیبانی",
};

export default function StatusPanel({ autoRefresh = true }: { autoRefresh?: boolean }) {
  const [services, setServices] = useState<ServiceStatus[]>([]);
  const [overall, setOverall] = useState("");
  const [error, setError] = useState("");
  const [checkedAt, setCheckedAt] = useState<number | null>(null);

  useEffect(() => {
    let timer: ReturnType<typeof setInterval> | undefined;
    async function load() {
      try {
        const body = await api<{ status: string; services: ServiceStatus[] }>("/system/status");
        setServices(body.services);
        setOverall(body.status);
        setCheckedAt(body.services[0]?.checked_at ?? Date.now() / 1000);
        setError("");
      } catch (exc) {
        setError((exc as Error).message);
      }
    }
    load();
    if (autoRefresh) timer = setInterval(load, 30000);
    return () => {
      if (timer) clearInterval(timer);
    };
  }, [autoRefresh]);

  return (
    <div className="panel">
      <h2>وضعیت سرویس‌ها</h2>
      <p>
        وضعیت کلی:{" "}
        <span className={`badge ${overall === "UP" ? "" : "down"}`}>
          {overall === "UP" ? "سالم" : overall === "DEGRADED" ? "مختل" : "..."}
        </span>
        {checkedAt && <span style={{ color: "var(--muted)" }}> — آخرین بررسی: {formatJalali(new Date(checkedAt * 1000))}</span>}
      </p>
      {error && <p className="error">{error}</p>}
      <div className="table-wrap">
        <table>
          <thead>
            <tr><th>سرویس</th><th>وضعیت</th><th>تاخیر</th></tr>
          </thead>
          <tbody>
            {services.map((service) => (
              <tr key={service.name}>
                <td>{LABELS[service.name] || service.name}</td>
                <td>
                  <span className={`badge ${service.status === "UP" ? "" : "down"}`}>
                    {service.status === "UP" ? "فعال" : "غیرفعال"}
                  </span>
                </td>
                <td>{service.latency_ms != null ? `${Math.round(service.latency_ms)} ms` : "-"}</td>
              </tr>
            ))}
            {services.length === 0 && !error && (
              <tr><td colSpan={3} style={{ color: "var(--muted)" }}>در حال بررسی...</td></tr>
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
