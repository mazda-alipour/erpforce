"use client";

import ResourcePage from "@/components/ResourcePage";

export default function OfficePage() {
  return (
    <ResourcePage
      title="اتوماسیون اداری — نامه‌ها"
      service="office"
      listPath="/letters"
      columns={[
        { key: "number", label: "شماره" },
        { key: "title", label: "عنوان" },
        { key: "direction", label: "نوع" },
        { key: "status", label: "وضعیت" },
      ]}
      createPath="/letters"
      createFields={[
        { key: "title", label: "عنوان" },
        { key: "body", label: "متن" },
        { key: "direction", label: "نوع (INCOMING/OUTGOING/INTERNAL)" },
      ]}
    />
  );
}
