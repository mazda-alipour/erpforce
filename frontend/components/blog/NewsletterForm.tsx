// NewsletterForm: double opt-in subscribe. The API mails a confirmation link;
// nothing is stored as subscribed until the reader clicks it.
"use client";

import { useState } from "react";
import { API_BASE } from "@/lib/api";

export default function NewsletterForm({ compact = false }: { compact?: boolean }) {
  const [email, setEmail] = useState("");
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function submit(event: React.FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError("");
    setMessage("");
    try {
      const response = await fetch(`${API_BASE}/blog/public/newsletter/subscribe`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ email }),
      });
      const payload = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(payload?.error?.message || `HTTP ${response.status}`);
      setMessage(payload.message || "برای تکمیل اشتراک، ایمیل خود را بررسی کنید.");
      setEmail("");
    } catch (exc) {
      setError((exc as Error).message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <form className="newsletter" onSubmit={submit}>
      <input
        aria-label="ایمیل خبرنامه"
        type="email"
        required
        placeholder="ایمیل شما"
        value={email}
        onChange={(event) => setEmail(event.target.value)}
      />
      <button className="btn" disabled={busy}>{busy ? "..." : "عضویت در خبرنامه"}</button>
      {!compact && message && <p className="ok" style={{ flexBasis: "100%" }}>{message}</p>}
      {!compact && error && <p className="error" style={{ flexBasis: "100%" }}>{error}</p>}
    </form>
  );
}
