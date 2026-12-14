"use client";

// Topbar: the signed-in application chrome. Client-only because the session
// lives in localStorage; the blog chrome is separate and server-rendered.
import Link from "next/link";
import { usePathname } from "next/navigation";
import { useEffect, useState } from "react";
import Brand from "@/components/Brand";
import ThemeToggle from "@/components/ThemeToggle";
import {
  IconBot,
  IconBox,
  IconCard,
  IconCart,
  IconClose,
  IconDownload,
  IconHeadset,
  IconHome,
  IconLedger,
  IconMenu,
  IconNews,
  IconOrg,
  IconPen,
  IconPulse,
  IconShare,
  IconUsers,
} from "@/components/Icons";
import { clearTokens } from "@/lib/api";

const NAV = [
  { href: "/dashboard", label: "داشبورد", Icon: IconHome },
  { href: "/accounting", label: "حسابداری", Icon: IconLedger },
  { href: "/inventory", label: "انبار", Icon: IconBox },
  { href: "/trade", label: "بازرگانی", Icon: IconCart },
  { href: "/crm", label: "CRM", Icon: IconUsers },
  { href: "/hr", label: "منابع انسانی", Icon: IconOrg },
  { href: "/office", label: "اتوماسیون", Icon: IconShare },
  { href: "/import", label: "درون‌ریزی", Icon: IconDownload },
  { href: "/agents", label: "ایجنت‌ها", Icon: IconBot },
  { href: "/automations", label: "اتوماسیون‌ها", Icon: IconPulse },
  { href: "/status", label: "وضعیت سرویس‌ها", Icon: IconPulse },
  { href: "/support", label: "پشتیبانی", Icon: IconHeadset },
  { href: "/billing", label: "اشتراک", Icon: IconCard },
  { href: "/editor", label: "مدیریت وبلاگ", Icon: IconPen },
  { href: "/blog", label: "وبلاگ", Icon: IconNews },
] as const;

export default function Topbar() {
  const pathname = usePathname();
  const [signedIn, setSignedIn] = useState(false);
  const [open, setOpen] = useState(false);

  // Read the token after mount: reading it during render would make the server
  // and client markup disagree.
  useEffect(() => {
    setSignedIn(!!localStorage.getItem("erp.accessToken"));
  }, []);

  // A route change should always close the mobile drawer.
  useEffect(() => {
    setOpen(false);
  }, [pathname]);

  // Escape closes the drawer.
  useEffect(() => {
    if (!open) return;
    const onKey = (event: KeyboardEvent) => {
      if (event.key === "Escape") setOpen(false);
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [open]);

  function signOut() {
    clearTokens();
    window.location.href = "/login";
  }

  const current = (href: string) => (pathname === href ? "page" : undefined);

  return (
    <>
      <header className="topbar">
        <Brand />

        <nav aria-label="ناوبری اصلی">
          {NAV.map(({ href, label }) => (
            <Link key={href} href={href} aria-current={current(href)}>
              {label}
            </Link>
          ))}
        </nav>

        <div className="topbar__end">
          <ThemeToggle />
          {signedIn ? (
            <button className="btn secondary small" onClick={signOut}>خروج</button>
          ) : (
            <Link href="/login" className="btn small">ورود</Link>
          )}
          <button
            type="button"
            className="nav-toggle"
            aria-label="منو"
            aria-expanded={open}
            onClick={() => setOpen(true)}
          >
            <IconMenu />
          </button>
        </div>
      </header>

      {open && (
        <>
          <div className="nav-scrim" onClick={() => setOpen(false)} aria-hidden="true" />
          <aside className="nav-drawer sg-glass sg-glass--strong" role="dialog" aria-modal="true" aria-label="منو">
            <div className="nav-drawer__head">
              <Brand />
              <button type="button" className="nav-toggle" aria-label="بستن" onClick={() => setOpen(false)}>
                <IconClose />
              </button>
            </div>
            <nav className="sg-nav">
              {NAV.map(({ href, label, Icon }) => (
                <Link key={href} href={href} aria-current={current(href)}>
                  <span className="tile tile--soft tile--sm" aria-hidden="true"><Icon /></span>
                  {label}
                </Link>
              ))}
            </nav>
            <div style={{ marginTop: 16 }}>
              {signedIn ? (
                <button className="btn secondary" style={{ width: "100%" }} onClick={signOut}>خروج</button>
              ) : (
                <Link href="/login" className="btn" style={{ width: "100%" }}>ورود</Link>
              )}
            </div>
          </aside>
        </>
      )}
    </>
  );
}
