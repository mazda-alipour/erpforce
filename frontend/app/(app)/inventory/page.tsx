"use client";

import ResourcePage from "@/components/ResourcePage";

export default function InventoryPage() {
  return (
    <ResourcePage
      title="انبار — کالاها"
      service="inventory"
      listPath="/products"
      columns={[
        { key: "sku", label: "کد" },
        { key: "name", label: "نام" },
        { key: "unit", label: "واحد" },
        { key: "salePrice", label: "قیمت فروش" },
      ]}
      createPath="/products"
      createFields={[
        { key: "sku", label: "کد کالا" },
        { key: "name", label: "نام کالا" },
        { key: "unit", label: "واحد" },
        { key: "salePrice", label: "قیمت فروش", type: "number" },
      ]}
    />
  );
}
