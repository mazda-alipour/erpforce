"use client";

import { useEffect, useState } from "react";
import { api } from "@/lib/api";
import { formatJalali, toPersianDigits } from "@/lib/jalali";

interface Overview {
  customers: number;
  products: number;
  invoices: number;
  sales_revenue: number;
}

export default function DashboardPage() {
  const [overview, setOverview] = useState<Overview | null>(null);
  const [error, setError] = useState("");

  useEffect(() => {
    api<Overview>("/gateway/reporting/reports/overview")
      .then(setOverview)
      .catch((exc) => setError((exc as Error).message));
  }, []);

  return (
    <div>
      <div className="panel">
        <h2>داشبورد</h2>
        <p style={{ color: "var(--muted)" }}>
          امروز: {formatJalali(new Date())} — {toPersianDigits(new Date().getFullYear())}
        </p>
        {error && <p className="error">{error}</p>}
      </div>
      {overview && (
        <div className="cards">
          <div className="card"><h3>مشتریان</h3><p>{toPersianDigits(overview.customers)}</p></div>
          <div className="card"><h3>کالاها</h3><p>{toPersianDigits(overview.products)}</p></div>
          <div className="card"><h3>فاکتورها</h3><p>{toPersianDigits(overview.invoices)}</p></div>
          <div className="card"><h3>فروش کل</h3><p>{toPersianDigits(overview.sales_revenue)}</p></div>
        </div>
      )}
    </div>
  );
}
