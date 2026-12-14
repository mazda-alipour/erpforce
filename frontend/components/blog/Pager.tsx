// Pager: prev/next links for a page-based listing. Server component.
import Link from "next/link";
import { toPersianDigits } from "@/lib/jalali";

export default function Pager({ base, page, totalPages }: { base: string; page: number; totalPages: number }) {
  if (totalPages <= 1) return null;
  const join = base.includes("?") ? "&" : "?";
  return (
    <nav className="pager" aria-label="صفحه‌بندی">
      {page > 0 && <Link className="btn secondary" href={`${base}${join}page=${page - 1}`}>جدیدتر</Link>}
      <span className="post-meta">صفحه {toPersianDigits(page + 1)} از {toPersianDigits(totalPages)}</span>
      {page + 1 < totalPages && <Link className="btn secondary" href={`${base}${join}page=${page + 1}`}>قدیمی‌تر</Link>}
    </nav>
  );
}
