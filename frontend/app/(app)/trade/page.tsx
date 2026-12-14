"use client";

import ResourcePage from "@/components/ResourcePage";

export default function TradePage() {
  return (
    <div>
      <ResourcePage
        title="بازرگانی — مشتریان"
        service="trade"
        listPath="/customers"
        columns={[
          { key: "name", label: "نام" },
          { key: "phone", label: "تلفن" },
          { key: "email", label: "ایمیل" },
        ]}
        createPath="/customers"
        createFields={[
          { key: "name", label: "نام" },
          { key: "phone", label: "تلفن" },
          { key: "email", label: "ایمیل" },
        ]}
      />
      <ResourcePage
        title="فاکتور فروش"
        service="trade"
        listPath="/sales-invoices"
        columns={[
          { key: "number", label: "شماره" },
          { key: "customerName", label: "مشتری" },
          { key: "total", label: "مبلغ" },
          { key: "status", label: "وضعیت" },
        ]}
      />
    </div>
  );
}
