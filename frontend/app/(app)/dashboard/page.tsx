"use client";

import { useEffect, useState } from "react";
import { api } from "@/lib/api";
import { formatJalali, toPersianDigits } from "@/lib/jalali";
import { IconBox, IconCart, IconCard, IconUsers } from "@/components/Icons";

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

  const stats = overview
    ? [
        { label: "مشتریان", value: overview.customers, Icon: IconUsers },
        { label: "کالاها", value: overview.products, Icon: IconBox },
        { label: "فاکتورها", value: overview.invoices, Icon: IconCart },
        { label: "فروش کل", value: overview.sales_revenue, unit: "تومان", Icon: IconCard },
      ]
    : [];

  return (
    <div>
      <div className="panel">
        <h2>داشبورد</h2>
        <p className="muted">
          امروز: {formatJalali(new Date())} — {toPersianDigits(new Date().getFullYear())}
        </p>
        {error && <p className="error">{error}</p>}
      </div>

      {overview && (
        <div className="stat-grid">
          {stats.map(({ label, value, unit, Icon }) => (
            <div className="stat-card" key={label}>
              <div>
                <p className="stat-card__label">{label}</p>
                <p className="stat-card__value">
                  {toPersianDigits(value)}
                  {unit && <small> {unit}</small>}
                </p>
              </div>
              <span className="tile tile--soft" aria-hidden="true"><Icon /></span>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
