import type { Metadata } from "next";
import Link from "next/link";
import "./globals.css";

export const metadata: Metadata = {
  title: "سامانه ERP ایرانی",
  description: "ERP یکپارچه برای کسب‌وکارهای ایرانی: حسابداری، انبار، بازرگانی، CRM، منابع انسانی و اتوماسیون",
};

function signOut() {
  localStorage.removeItem("erp.accessToken");
  localStorage.removeItem("erp.refreshToken");
  window.location.href = "/login";
}

export default function RootLayout({ children }: { children: React.ReactNode }) {
  const isClient = typeof window !== "undefined";
  const hasToken = isClient && !!localStorage.getItem("erp.accessToken");
  return (
    <html lang="fa" dir="rtl">
      <body>
        <header className="topbar">
          <Link href="/"><strong>ERP ایرانی</strong></Link>
          <nav>
            <Link href="/dashboard">داشبورد</Link>
            <Link href="/accounting">حسابداری</Link>
            <Link href="/inventory">انبار</Link>
            <Link href="/trade">بازرگانی</Link>
            <Link href="/crm">CRM</Link>
            <Link href="/hr">منابع انسانی</Link>
            <Link href="/office">اتوماسیون</Link>
            <Link href="/import">درون‌ریزی</Link>
            <Link href="/agents">ایجنت‌ها</Link>
            <Link href="/automations">اتوماسیون‌ها</Link>
            <Link href="/status">وضعیت سرویس‌ها</Link>
            <Link href="/support">پشتیبانی</Link>
            <Link href="/billing">اشتراک</Link>
            {hasToken ? (
              <button className="btn secondary" onClick={signOut}>خروج</button>
            ) : (
              <Link href="/login" className="btn">ورود</Link>
            )}
          </nav>
        </header>
        <main className="container">{children}</main>
        <footer className="site">سامانه یکپارچه مدیریت کسب‌وکار ایرانی</footer>
      </body>
    </html>
  );
}
