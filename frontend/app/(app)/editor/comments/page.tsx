"use client";

import { useCallback, useEffect, useState } from "react";
import { formatJalali } from "@/lib/jalali";
import { blogAdmin, type ModeratedComment } from "@/lib/blogAdmin";

const STATUSES = ["PENDING", "APPROVED", "REJECTED", "SPAM"];

export default function CommentModerationPage() {
  const [status, setStatus] = useState("PENDING");
  const [comments, setComments] = useState<ModeratedComment[]>([]);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  const load = useCallback(async (current: string) => {
    setError("");
    try {
      const page = await blogAdmin.commentQueue(current);
      setComments(page.content);
    } catch (exc) {
      setError((exc as Error).message);
      setComments([]);
    }
  }, []);

  useEffect(() => {
    load(status);
  }, [load, status]);

  async function moderate(id: string, next: string) {
    setBusy(true);
    setError("");
    try {
      await blogAdmin.moderate(id, next);
      await load(status);
    } catch (exc) {
      setError((exc as Error).message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="panel">
      <h2>مدیریت دیدگاه‌ها</h2>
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
          <thead><tr><th>نویسنده</th><th>متن</th><th>تاریخ</th><th>اقدام</th></tr></thead>
          <tbody>
            {comments.length === 0 && <tr><td colSpan={4}>دیدگاهی در این وضعیت نیست.</td></tr>}
            {comments.map((comment) => (
              <tr key={comment.id}>
                <td>{comment.authorName}<br /><span className="post-meta">{comment.authorEmail}</span></td>
                <td>{comment.body}</td>
                <td>{formatJalali(comment.createdAt)}</td>
                <td>
                  <div className="row-actions">
                    <button className="btn small" disabled={busy} onClick={() => moderate(comment.id, "APPROVED")}>تایید</button>
                    <button className="btn secondary small" disabled={busy} onClick={() => moderate(comment.id, "REJECTED")}>رد</button>
                    <button className="btn secondary small" disabled={busy} onClick={() => moderate(comment.id, "SPAM")}>هرزنامه</button>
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