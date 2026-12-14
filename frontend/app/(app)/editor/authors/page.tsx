"use client";

import { useCallback, useEffect, useState } from "react";
import { blogAdmin, type AuthorViewShape } from "@/lib/blogAdmin";

export default function AuthorsAdminPage() {
  const [pending, setPending] = useState<AuthorViewShape[]>([]);
  const [all, setAll] = useState<AuthorViewShape[]>([]);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    setError("");
    try {
      const [waiting, everyone] = await Promise.all([blogAdmin.pendingAuthors(), blogAdmin.authors()]);
      setPending(waiting);
      setAll(everyone);
    } catch (exc) {
      setError((exc as Error).message);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  async function act(run: () => Promise<unknown>) {
    setBusy(true);
    setError("");
    try {
      await run();
      await load();
    } catch (exc) {
      setError((exc as Error).message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <div className="panel">
        <h2>درخواست‌های نویسندگی</h2>
        {error && <p className="error">{error}</p>}
        <div className="table-wrap">
          <table>
            <thead><tr><th>نام</th><th>شناسه</th><th>اقدام</th></tr></thead>
            <tbody>
              {pending.length === 0 && <tr><td colSpan={3}>درخواست تازه‌ای نیست.</td></tr>}
              {pending.map((author) => (
                <tr key={author.userId}>
                  <td>{author.displayName}</td>
                  <td><span className="post-meta">{author.userId}</span></td>
                  <td>
                    <button className="btn" disabled={busy} onClick={() => act(() => blogAdmin.approveAuthor(author.userId))}>تایید</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <div className="panel">
        <h2>همه‌ی نویسندگان</h2>
        <div className="table-wrap">
          <table>
            <thead><tr><th>نام</th><th>نوع</th><th>وضعیت</th><th>اقدام</th></tr></thead>
            <tbody>
              {all.map((author) => (
                <tr key={author.userId}>
                  <td>{author.displayName}</td>
                  <td>{author.kind}</td>
                  <td><span className="badge">{author.status}</span></td>
                  <td>
                    <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
                      <button className="btn secondary" disabled={busy} onClick={() => act(() => blogAdmin.approveAuthor(author.userId))}>تایید</button>
                      <button className="btn secondary" disabled={busy} onClick={() => act(() => blogAdmin.promoteAuthor(author.userId))}>ارتقا به کارمند</button>
                      <button className="btn secondary" disabled={busy} onClick={() => act(() => blogAdmin.suspendAuthor(author.userId))}>تعلیق</button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </>
  );
}