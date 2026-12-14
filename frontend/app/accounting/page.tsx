"use client";

import ResourcePage from "@/components/ResourcePage";

export default function AccountingPage() {
  return (
    <ResourcePage
      title="حسابداری — فاکتورها"
      service="accounting"
      listPath="/invoices"
      columns={[
        { key: "number", label: "شماره" },
        { key: "invoiceType", label: "نوع" },
        { key: "partyName", label: "طرف حساب" },
        { key: "total", label: "مبلغ کل" },
        { key: "status", label: "وضعیت" },
      ]}
    />
  );
}
