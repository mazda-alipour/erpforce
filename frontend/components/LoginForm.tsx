"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { api, saveTokens } from "@/lib/api";

export default function LoginForm() {
  const router = useRouter();
  const [phone, setPhone] = useState("");
  const [code, setCode] = useState("");
  const [stage, setStage] = useState<"phone" | "code">("phone");
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [busy, setBusy] = useState(false);

  function validatePhone(value: string): string | null {
    const digits = value.replace(/\D/g, "");
    if (!/^09\d{9}$/.test(digits)) return "شماره موبایل باید ۱۱ رقم و با ۰۹ شروع شود";
    return null;
  }

  async function requestCode() {
    setError("");
    const invalid = validatePhone(phone);
    if (invalid) {
      setError(invalid);
      return;
    }
    setBusy(true);
    try {
      await api("/auth/login", { method: "POST", body: JSON.stringify({ phone }) });
      setStage("code");
      setNotice("کد تایید پیامک شد");
    } catch (exc) {
      setError((exc as Error).message);
    } finally {
      setBusy(false);
    }
  }

  async function verifyCode() {
    setError("");
    if (!/^\d{6}$/.test(code)) {
      setError("کد تایید ۶ رقم است");
      return;
    }
    setBusy(true);
    try {
      const tokens = await api<{ accessToken: string; refreshToken: string }>("/auth/verify", {
        method: "POST",
        body: JSON.stringify({ phone, code }),
      });
      saveTokens(tokens);
      router.push("/dashboard");
    } catch (exc) {
      setError((exc as Error).message);
    } finally {
      setBusy(false);
    }
  }

  async function googleLogin() {
    setError("");
    setBusy(true);
    try {
      const credential = await getGoogleCredential();
      const tokens = await api<{ accessToken: string; refreshToken: string }>("/auth/google", {
        method: "POST",
        body: JSON.stringify({ idToken: credential }),
      });
      saveTokens(tokens);
      router.push("/dashboard");
    } catch (exc) {
      setError((exc as Error).message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="panel form-narrow">
      <h2>ورود به سامانه</h2>
      {stage === "phone" ? (
        <>
          <label htmlFor="phone">شماره موبایل</label>
          <input
            id="phone"
            inputMode="numeric"
            placeholder="09123456789"
            value={phone}
            onChange={(event) => setPhone(event.target.value)}
          />
          <div className="form-actions">
            <button className="btn btn--block" disabled={busy} onClick={requestCode}>
              دریافت کد پیامکی
            </button>
            <button className="btn secondary btn--block" disabled={busy} onClick={googleLogin}>
              ورود با گوگل
            </button>
          </div>
        </>
      ) : (
        <>
          <label htmlFor="code">کد تایید</label>
          <input
            id="code"
            inputMode="numeric"
            maxLength={6}
            placeholder="------"
            value={code}
            onChange={(event) => setCode(event.target.value)}
          />
          <div className="form-actions">
            <button className="btn btn--block" disabled={busy} onClick={verifyCode}>
              ورود
            </button>
          </div>
        </>
      )}
      {notice && <p className="ok">{notice}</p>}
      {error && <p className="error">{error}</p>}
    </div>
  );
}

declare global {
  interface Window {
    google?: {
      accounts: {
        id: {
          initialize: (config: { client_id: string; callback: (response: { credential: string }) => void }) => void;
        };
      };
    };
  }
}

async function getGoogleCredential(): Promise<string> {
  const clientId = process.env.NEXT_PUBLIC_GOOGLE_CLIENT_ID || "";
  if (!clientId || !window.google) {
    throw new Error("ورود با گوگل تنظیم نشده است");
  }
  return new Promise((resolve, reject) => {
    window.google!.accounts.id.initialize({
      client_id: clientId,
      callback: (response) => resolve(response.credential),
    });
    reject(new Error("برای ورود با گوگل از دکمه رسمی گوگل در صفحه استفاده کنید"));
  });
}
