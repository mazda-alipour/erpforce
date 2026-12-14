import Link from "next/link";

const FEATURES = [
  { title: "حسابداری کامل", text: "سال مالی، کدینگ، سند حسابداری، فاکتور، چک و گزارش‌های تراز و دفاتر" },
  { title: "انبار و موجودی", text: "کالا، انبارها، رسید و حواله، انتقال و شمارش انبار" },
  { title: "بازرگانی", text: "مشتری، تامین‌کننده، استعلام، فاکتور فروش و خرید با اثر خودکار در حسابداری و انبار" },
  { title: "درون‌ریزی آسان", text: "ورود اطلاعات از نرم‌افزارهای دیگر با اکسل/CSV و تشخیص خودکار قالب" },
  { title: "ایجنت‌های هوشمند", text: "دستیارهای هوش مصنوعی امن با مجوز، تایید انسانی و ردپای کامل" },
  { title: "اتوماسیون‌ها", text: "قاعده‌ساخت رویداد، زمان‌بندی و وب‌هوک برای کارهای تکراری" },
];

const PLANS = [
  { name: "پایه", price: "۴۹۰,۰۰۰ تومان / ماه", features: ["حسابداری", "انبار", "بازرگانی"] },
  { name: "حرفه‌ای", price: "۱,۴۹۰,۰۰۰ تومان / ماه", features: ["همه امکانات", "ایجنت‌ها و اتوماسیون‌ها", "درون‌ریزی نامحدود"] },
];

export default function LandingPage() {
  return (
    <div>
      <section className="hero">
        <h1>ERP یکپارچه برای کسب‌وکارهای ایرانی</h1>
        <p>
          حسابداری، انبار، بازرگانی، CRM، منابع انسانی و اتوماسیون اداری در یک سامانه؛
          همراه با درون‌ریزی از نرم‌افزارهای رایج و ایجنت‌های هوشمند امن.
        </p>
        <Link href="/login" className="btn">شروع کنید</Link>
      </section>

      <section className="cards" aria-label="امکانات">
        {FEATURES.map((feature) => (
          <div className="card" key={feature.title}>
            <h3>{feature.title}</h3>
            <p>{feature.text}</p>
          </div>
        ))}
      </section>

      <section className="panel" style={{ marginTop: 24 }}>
        <h2>تعرفه اشتراک</h2>
        <div className="pricing">
          {PLANS.map((plan) => (
            <div className="card" key={plan.name}>
              <h3>{plan.name}</h3>
              <div className="price">{plan.price}</div>
              <ul>
                {plan.features.map((feature) => (
                  <li key={feature}>{feature}</li>
                ))}
              </ul>
              <Link href="/billing" className="btn secondary">انتخاب و پرداخت</Link>
            </div>
          ))}
        </div>
      </section>
    </div>
  );
}
