"use client";

// Topbar: the signed-in application chrome (client-only because the session
// lives in localStorage). The blog chrome is separate and server-rendered.
import Link from "next/link";
import { useEffect, useState } from "react";
import { clearTokens } from "@/lib/api";

const NAV = [
  ["/dashboard", "داشبورد"],
  ["/accounting", "حسابداری"],
  ["/inventory", "انبار"],
  ["/trade", "بازرگانی"],
  ["/crm", "CRM"],
  ["/hr", "منابع انسانی"],
  ["/office", "اتوماسیون"],
  ["/import", "درون‌ریزی"],
  ["/agents", "ایجنت‌ها"],
  ["/automations", "اتوماسیون‌ها"],
  ["/status", "وضعیت سرویس‌ها"],
  ["/support", "پشتیبانی"],
  ["/billing", "اشتراک"],
  ["/editor", "مدیریت وبلاگ"],
  ["/blog", "وبلاگ"],
] as const;

export default function Topbar() {
  const [signedIn, setSignedIn] = useState(false);

  // Read the token after mount: reading it during render would make the server
  // and client markup disagree.
  useEffect(() => {
    setSignedIn(!!localStorage.getItem("erp.accessToken"));
  }, []);

  function signOut() {
    clearTokens();
    window.location.href = "/login";
  }

  return (
    <header className="topbar">
      <Link href="/"><strong>ERP ایرانی</strong></Link>
      <nav>
        {NAV.map(([href, label]) => (
          <Link key={href} href={href}>{label}</Link>
        ))}
        {signedIn ? (
          <button className="btn secondary" onClick={signOut}>خروج</button>
        ) : (
          <Link href="/login" className="btn">ورود</Link>
        )}
      </nav>
    </header>
  );
}