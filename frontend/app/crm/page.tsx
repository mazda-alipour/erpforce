"use client";

import ResourcePage from "@/components/ResourcePage";

export default function CrmPage() {
  return (
    <ResourcePage
      title="CRM — سرنخ‌ها"
      service="crm"
      listPath="/leads"
      columns={[
        { key: "name", label: "نام" },
        { key: "source", label: "منبع" },
        { key: "phone", label: "تلفن" },
        { key: "status", label: "وضعیت" },
      ]}
      createPath="/leads"
      createFields={[
        { key: "name", label: "نام سرنخ" },
        { key: "source", label: "منبع" },
        { key: "phone", label: "تلفن" },
      ]}
    />
  );
}
