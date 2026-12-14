"use client";

import { useEffect, useRef, useState } from "react";
import { api } from "@/lib/api";

interface RunResult {
  status: string;
  answer?: string;
  error?: string;
}

export default function SupportChat() {
  const [messages, setMessages] = useState<{ role: "me" | "bot"; text: string }[]>([
    { role: "bot", text: "سلام! در مورد کار با سامانه چه سوالی دارید؟" },
  ]);
  const [input, setInput] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const chatRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    chatRef.current?.scrollTo({ top: chatRef.current.scrollHeight });
  }, [messages]);

  async function send() {
    const text = input.trim();
    if (!text || busy) return;
    setInput("");
    setMessages((current) => [...current, { role: "me", text }]);
    setBusy(true);
    setError("");
    try {
      const run = await api<RunResult>("/support/chat", { method: "POST", body: JSON.stringify({ message: text }) });
      const answer = run.status === "COMPLETED" ? run.answer || "پاسخی دریافت نشد" : run.error || `وضعیت: ${run.status}`;
      setMessages((current) => [...current, { role: "bot", text: answer }]);
    } catch (exc) {
      setError((exc as Error).message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="panel">
      <h2>گفتگو با پشتیبان هوشمند</h2>
      <div className="chat" ref={chatRef}>
        {messages.map((message, index) => (
          <div key={index} className={`bubble ${message.role === "me" ? "me" : "bot"}`}>
            {message.text}
          </div>
        ))}
        {busy && <div className="bubble bot">در حال نوشتن...</div>}
      </div>
      <div style={{ display: "flex", gap: 8, marginTop: 12 }}>
        <input
          aria-label="پیام"
          value={input}
          placeholder="سوال خود را بنویسید..."
          onChange={(event) => setInput(event.target.value)}
          onKeyDown={(event) => {
            if (event.key === "Enter") send();
          }}
        />
        <button className="btn" disabled={busy} onClick={send}>ارسال</button>
      </div>
      {error && <p className="error">{error}</p>}
    </div>
  );
}
