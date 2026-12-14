// CommentForm: public comment submission. Moderation is server-side; this just
// posts and refreshes so the new state (usually "pending") shows immediately.
//
// The `website` field is a honeypot: it is hidden from people and filled only by
// bots, which the API drops silently.
"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import { API_BASE } from "@/lib/api";

export default function CommentForm({ slug }: { slug: string }) {
  const router = useRouter();
  const [authorName, setName] = useState("");
  const [authorEmail, setEmail] = useState("");
  const [body, setBody] = useState("");
  const [website, setWebsite] = useState("");
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function submit(event: React.FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError("");
    setMessage("");
    try {
      const response = await fetch(`${API_BASE}/blog/public/posts/${encodeURIComponent(slug)}/comments`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ authorName, authorEmail, body, website }),
      });
      const payload = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(payload?.error?.message || `HTTP ${response.status}`);
      setMessage(payload.message || "دیدگاه شما ثبت شد.");
      setBody("");
      router.refresh();
    } catch (exc) {
      setError((exc as Error).message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <form className="comment-form" onSubmit={submit}>
      <h3>دیدگاه خود را بنویسید</h3>
      <input aria-label="نام" placeholder="نام" value={authorName} required onChange={(e) => setName(e.target.value)} />
      <input aria-label="ایمیل" type="email" placeholder="ایمیل (منتشر نمی‌شود)" value={authorEmail} onChange={(e) => setEmail(e.target.value)} />
      <textarea aria-label="متن دیدگاه" rows={4} placeholder="متن دیدگاه..." value={body} required onChange={(e) => setBody(e.target.value)} />
      <label className="hp" aria-hidden="true">
        وب‌سایت
        <input tabIndex={-1} autoComplete="off" value={website} onChange={(e) => setWebsite(e.target.value)} />
      </label>
      <div><button className="btn" disabled={busy || body.trim().length < 2}>{busy ? "در حال ارسال..." : "ارسال دیدگاه"}</button></div>
      {message && <p className="ok">{message}</p>}
      {error && <p className="error">{error}</p>}
    </form>
  );
}
