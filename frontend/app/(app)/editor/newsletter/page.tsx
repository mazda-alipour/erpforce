"use client";

import { useCallback, useEffect, useState } from "react";
import { formatJalali, toPersianDigits } from "@/lib/jalali";
import { API_BASE } from "@/lib/api";
import { blogAdmin, type Subscriber } from "@/lib/blogAdmin";

const STATUSES = ["", "PENDING", "CONFIRMED", "UNSUBSCRIBED"];

export default function NewsletterAdminPage() {
  const [status, setStatus] = useState("");
  const [subscribers, setSubscribers] = useState<Subscriber[]>([]);
  const [error, setError] = useState("");

  const load = useCallback(async (current: string) => {
    setError("");
    try {
      const page = await blogAdmin.subscribers(current || undefined);
      setSubscribers(page.content);
    } catch (exc) {
      setError((exc as Error).message);
      setSubscribers([]);
    }
  }, []);

  useEffect(() => {
    load(status);
  }, [load, status]);

  /** CSV needs the bearer token, so it is fetched and saved by hand. */
  async function exportCsv() {
    try {
      const response = await fetch(`${API_BASE}${blogAdmin.subscribersCsvUrl()}`, {
        headers: { Authorization: `Bearer ${localStorage.getItem("erp.accessToken") || ""}` },
      });
      if (!response.ok) throw new Error(`HTTP ${response.status}`);
      const url = URL.createObjectURL(await response.blob());
      const link = document.createElement("a");
      link.href = url;
      link.download = "newsletter.csv";
      link.click();
      URL.revokeObjectURL(url);
    } catch (exc) {
      setError((exc as Error).message);
    }
  }

  return (
    <div className="panel">
      <h2>خبرنامه</h2>
      <div style={{ display: "flex", gap: 10, alignItems: "flex-end", flexWrap: "wrap" }}>
        <label>وضعیت
          <select aria-label="وضعیت" value={status} onChange={(event) => setStatus(event.target.value)}>
            {STATUSES.map((value) => <option key={value || "all"} value={value}>{value || "همه"}</option>)}
          </select>
        </label>
        <button className="btn secondary" onClick={exportCsv}>دریافت CSV</button>
      </div>
      {error && <p className="error">{error}</p>}
      <div className="table-wrap">
        <table>
          <thead><tr><th>ایمیل</th><th>وضعیت</th><th>عضویت</th><th>تایید</th></tr></thead>
          <tbody>
            {subscribers.length === 0 && <tr><td colSpan={4}>عضوی یافت نشد.</td></tr>}
            {subscribers.map((subscriber) => (
              <tr key={subscriber.email}>
                <td>{subscriber.email}</td>
                <td><span className="badge">{subscriber.status}</span></td>
                <td>{formatJalali(subscriber.createdAt)}</td>
                <td>{subscriber.confirmedAt ? formatJalali(subscriber.confirmedAt) : toPersianDigits("—")}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}