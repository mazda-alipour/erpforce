"use client";

import { useCallback, useEffect, useState } from "react";
import { api } from "@/lib/api";
import { toPersianDigits } from "@/lib/jalali";

interface PlanView {
  code: string;
  name: string;
  monthlyPrice: string;
  features: string[];
}

interface SubscriptionView {
  id: string;
  planCode: string;
  status: string;
  renewsAt: string;
}

interface InvoiceView {
  id: string;
  amount: string;
  status: string;
  paymentRef: string | null;
}

export default function BillingPage() {
  const [plans, setPlans] = useState<PlanView[]>([]);
  const [subscription, setSubscription] = useState<SubscriptionView | null>(null);
  const [invoices, setInvoices] = useState<InvoiceView[]>([]);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    try {
      const [plansBody, invoicesBody] = await Promise.all([
        api<{ plans: PlanView[] }>("/gateway/billing/plans"),
        api<InvoiceView[]>("/gateway/billing/invoices"),
      ]);
      setPlans(Array.isArray(plansBody) ? plansBody as unknown as PlanView[] : plansBody.plans || []);
      setInvoices(invoicesBody);
      try {
        setSubscription(await api<SubscriptionView>("/gateway/billing/subscription"));
      } catch {
        setSubscription(null);
      }
    } catch (exc) {
      setError((exc as Error).message);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  async function subscribe(planCode: string) {
    setBusy(true);
    setError("");
    try {
      await api("/gateway/billing/subscribe", { method: "POST", body: JSON.stringify({ planCode }) });
      await load();
    } catch (exc) {
      setError((exc as Error).message);
    } finally {
      setBusy(false);
    }
  }

  async function issueAndPay() {
    setBusy(true);
    setError("");
    try {
      const invoice = await api<InvoiceView>("/gateway/billing/invoices", { method: "POST" });
      const origin = typeof window !== "undefined" ? window.location.origin : "";
      const initiation = await api<{ ok: boolean; redirectUrl?: string; error?: string }>(
        "/gateway/billing/pay",
        { method: "POST", body: JSON.stringify({ invoiceId: invoice.id, callbackUrl: `${origin}/billing` }) },
      );
      if (initiation.ok && initiation.redirectUrl) {
        window.location.href = initiation.redirectUrl;
      } else {
        setError(initiation.error || "دروازه پرداخت پاسخ نداد");
        await load();
      }
    } catch (exc) {
      setError((exc as Error).message);
      await load();
    } finally {
      setBusy(false);
    }
  }

  return (
    <div>
      <div className="panel">
        <h2>اشتراک شما</h2>
        {error && <p className="error">{error}</p>}
        {subscription ? (
          <p>
            طرح <strong>{subscription.planCode}</strong> — وضعیت: {subscription.status}
          </p>
        ) : (
          <p style={{ color: "var(--muted)" }}>اشتراک فعالی ندارید؛ یکی از طرح‌های زیر را انتخاب کنید.</p>
        )}
        <button className="btn" disabled={busy || !subscription} onClick={issueAndPay}>
          صدور فاکتور و پرداخت
        </button>
      </div>

      <div className="panel">
        <h2>طرح‌ها</h2>
        <div className="pricing">
          {plans.map((plan) => (
            <div className="card" key={plan.code}>
              <h3>{plan.name}</h3>
              <div className="price">{toPersianDigits(plan.monthlyPrice)}</div>
              <button className="btn secondary" disabled={busy} onClick={() => subscribe(plan.code)}>
                انتخاب
              </button>
            </div>
          ))}
          {plans.length === 0 && <p style={{ color: "var(--muted)" }}>طرحی بارگذاری نشد</p>}
        </div>
      </div>

      <div className="panel">
        <h2>فاکتورهای سامانه</h2>
        <div className="table-wrap">
          <table>
            <thead>
              <tr><th>مبلغ</th><th>وضعیت</th></tr>
            </thead>
            <tbody>
              {invoices.map((invoice) => (
                <tr key={invoice.id}>
                  <td>{toPersianDigits(invoice.amount)}</td>
                  <td>
                    <span className={`badge ${invoice.status === "PAID" ? "" : "pending"}`}>{invoice.status}</span>
                  </td>
                </tr>
              ))}
              {invoices.length === 0 && (
                <tr><td colSpan={2} style={{ color: "var(--muted)" }}>فاکتوری صادر نشده است</td></tr>
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
