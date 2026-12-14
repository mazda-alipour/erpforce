# Import adapters — supported Iranian business software

Every adapter implements the common `ImportAdapter` interface (detect → parse → map → validate → report).
Named products are **file-based only**: they work with the file formats each software exports (Excel/CSV),
driven by a mapping profile in `services/integration-service/src/main/resources/profiles/*.json`.
No undocumented APIs were invented; where a vendor publishes no import API, direct connectors are marked
"not available" and file import is the supported path.

| Software (فارسی) | Entities covered | Method | Adapter code |
| --- | --- | --- | --- |
| هلو Holoo | مشتریان, کالاها | file (Excel/CSV export) | `holoo-customer`, `holoo-product` |
| سپیدار Sepidar System | مشتریان, کالاها, کارکنان | file | `sepidar-*` |
| دشت همکاران Dasht | مشتریان, کالاها | file | `dasht-hamkaran-*` |
| ماهک Mahak | مشتریان, کالاها | file | `mahak-*` |
| شایگان Shayegan | مشتریان | file | `shayegan-customer` |
| همراه سیستم / رایورز Rahkaran Hamkaran System | مشتریان, کالاها | file | `rahkaran-hamkaran-*` |
| پارسیان Parsian | مشتریان | file | `parsian-customer` |
| ترازنگار Tarazneghar | مشتریان | file | `tarazneghar-customer` |
| قیاس Qiyas | مشتریان, کالاها | file | `qiyas-*` |
| آرپا Arpa | مشتریان | file | `arpa-customer` |
| فرداد Fardad | مشتریان | file | `fardad-customer` |
| رایورز Raiwerz | مشتریان | file | `raiwerz-customer` |
| امیر ERP Amir ERP | مشتریان, کالاها | file | `amir-erp-*` |
| راهکاران Rahkaran | کالاها, مشتریان, کارکنان | file | `rahkaran-*` |
| ژانا / زنا ERP Zana | کالاها, مشتریان | file | `zana-erp-*` |
| مگاپرداز Megapardaz | کالاها, مشتریان | file | `megapardaz-*` |
| رپ ERP Rap ERP | کالاها, مشتریان | file | `rap-erp-*` |
| سمیتیس Samitis | کالاها, مشتریان | file | `samitis-*` |
| ERPNext (Persian localized) | مشتریان, کالاها | **direct + file** | direct: `ErpNextCustomerDirectConnector` (documented Frappe REST `/api/resource` with token auth); file: `erpnext-*` |
| دیدار Didar | مخاطبین, مشتریان | file | `didar-*` |
| پیام‌گستر Payamgostar | مخاطبین, مشتریان | file | `payamgostar-*` |
| سروو Servo | مخاطبین | file | `servo-contact` |
| چگون Chargoon | مخاطبین, کارکنان | file | `chargoon-*` |
| سرخه دانا Sorkhe Dana | مخاطبین | file | `sorkhe-dana-contact` |
| راهکاران CRM Rahkaran CRM | مخاطبین, مشتریان | file | `rahkaran-crm-*` |
| سپیدار CRM Sepidar CRM | مخاطبین, مشتریان | file | `sepidar-crm-*` |
| سپیدار حقوق و دستمزد | کارکنان | file | `sepidar-payroll-employee` |
| راهکاران منابع انسانی | کارکنان | file | `rahkaran-hr-employee` |
| چگون منابع انسانی | کارکنان | file | `chargoon-hr-employee` |
| شناس Shenas | کارکنان | file | `shenas-employee` |
| تدبیر Tadbir | کارکنان | file | `tadbir-employee` |
| فرادید Faradid | کارکنان | file | `faradid-employee` |
| نرم‌افزار تحت وب حضور و غیاب | کارکنان | file | `web-attendance-employee` |
| دیدگاه Didgah | مخاطبین | file | `didgah-contact` |
| فراگستر Faragostar | مخاطبین, مشتریان | file | `faragostar-*` |
| آریان سیستم Arian System | مخاطبین | file | `arian-system-contact` |

Plus always available: `generic_csv`, `generic_excel` (any layout via the wizard's column mapping).

## How it works

1. Profile JSONs (code, displayName, entityType, filenameHints, headerHints, columns) are loaded at boot by
   `ProfileAdapterLoader` and become `ProfileBasedFileAdapter` instances registered in `AdapterRegistry`.
2. Detection: filename hint match first, then header matching after Persian/Arabic normalization
   (ی/ي، ک/ك، digits), so exports with Arabic-encoded headers still match.
3. Adding a product = adding one JSON file (plus a fixture for tests). No code changes.
4. Column mapping, preview, validation and commit are shared with the generic wizard; commit targets the
   owning service through remote sinks (trade/inventory).
5. Test fixtures live in `src/test/resources/fixtures/<code>.csv`; `ProfileAdaptersTest` verifies all 57
   profiles detect + map their fixtures with zero row errors.

## Direct connectors

Only ERPNext ships a documented public REST API among the products above
(`GET /api/resource/Customer` with `Authorization: token key:secret`), implemented in
`ErpNextCustomerDirectConnector` (configure `ERPNext base URL`, `API key`, `API secret` in `.env`).
All other vendors publish no open import API; per this project's rules no undocumented API was guessed.
