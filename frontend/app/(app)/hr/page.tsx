"use client";

import ResourcePage from "@/components/ResourcePage";

export default function HrPage() {
  return (
    <ResourcePage
      title="منابع انسانی — کارکنان"
      service="hr"
      listPath="/employees"
      columns={[
        { key: "fullName", label: "نام" },
        { key: "status", label: "وضعیت" },
        { key: "baseSalary", label: "حقوق پایه" },
      ]}
    />
  );
}
