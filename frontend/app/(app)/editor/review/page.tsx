"use client";

import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { formatJalali } from "@/lib/jalali";
import { blogAdmin, type AdminPost } from "@/lib/blogAdmin";

const STATUSES = ["IN_REVIEW", "APPROVED", "SCHEDULED", "CHANGES_REQUESTED"];

export default function ReviewQueuePage() {
  const [status, setStatus] = useState("IN_REVIEW");
  const [posts, setPosts] = useState<AdminPost[]>([]);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  const load = useCallback(async (current: string) => {
    setError("");
    try {
      const page = await blogAdmin.reviewQueue(current);
      setPosts(page.content);
    } catch (exc) {
      setError((exc as Error).message);
      setPosts([]);
    }
  }, []);

  useEffect(() => {
    load(status);
  }, [load, status]);

  async function decide(id: string, action: string) {
    let note: string | undefined;
    let scheduledAt: string | null = null;
    if (action === "request-changes" || action === "reject") {
      note = window.prompt("دلیل/توضیح برای نویسنده") || undefined;
    }
    if (action === "schedule") {
      const value = window.prompt("زمان انتشار (YYYY-MM-DDTHH:MM)");
      if (!value) return;
      scheduledAt = new Date(value).toISOString();
    }
    setBusy(true);
    setError("");
    try {
      await blogAdmin.decide(id, action, note, scheduledAt);
      await load(status);
    } catch (exc) {
      setError((exc as Error).message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="panel">
      <h2>صف بازبینی</h2>
      <div className="filter-bar">
        <label>وضعیت
          <select aria-label="وضعیت" value={status} onChange={(event) => setStatus(event.target.value)}>
            {STATUSES.map((value) => <option key={value} value={value}>{value}</option>)}
          </select>
        </label>
      </div>
      {error && <p className="error">{error}</p>}
      <div className="table-wrap">
        <table>
          <thead><tr><th>عنوان</th><th>نویسنده</th><th>به‌روزرسانی</th><th>اقدام</th></tr></thead>
          <tbody>
            {posts.length === 0 && <tr><td colSpan={4}>موردی در این صف نیست.</td></tr>}
            {posts.map((post) => (
              <tr key={post.id}>
                <td><Link href={`/editor/${post.id}`}>{post.title}</Link></td>
                <td>{post.authorName}</td>
                <td>{formatJalali(post.updatedAt)}</td>
                <td>
                  <div className="row-actions">
                    <button className="btn small" disabled={busy} onClick={() => decide(post.id, "approve")}>تایید</button>
                    <button className="btn small" disabled={busy} onClick={() => decide(post.id, "publish")}>انتشار</button>
                    <button className="btn secondary small" disabled={busy} onClick={() => decide(post.id, "schedule")}>زمان‌بندی</button>
                    <button className="btn secondary small" disabled={busy} onClick={() => decide(post.id, "request-changes")}>نیاز به اصلاح</button>
                    <button className="btn secondary small" disabled={busy} onClick={() => decide(post.id, "reject")}>رد</button>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}