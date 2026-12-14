import Link from "next/link";
import DashboardPreview from "@/components/DashboardPreview";
import {
  IconArrowLeft,
  IconBot,
  IconBox,
  IconCart,
  IconDownload,
  IconLedger,
  IconShare,
} from "@/components/Icons";

const FEATURES = [
  { Icon: IconLedger, title: "حسابداری کامل", text: "سند، فاکتور، چک و گزارش‌های مالی و دفاتر؛ با تراز و سال مالی." },
  { Icon: IconBox, title: "انبار و موجودی", text: "کالا، انبار، رسید و حواله، انتقال و شمارش انبار." },
  { Icon: IconCart, title: "بازرگانی", text: "مشتری، تامین‌کننده، استعلام، فاکتور فروش و خرید." },
  { Icon: IconDownload, title: "درون‌ریزی آسان", text: "ورود اطلاعات از اکسل، CSV و نرم‌افزارهای رایج." },
  { Icon: IconShare, title: "اتوماسیون‌ها", text: "فرایندهای خودکار، یادآوری و وب‌هوک‌های کاری." },
  { Icon: IconBot, title: "ایجنت‌های هوشمند", text: "دستیارهای هوش مصنوعی با دسترسی مجاز و ردپای کامل." },
];

const PLANS = [
  { name: "پایه", price: "۴۹۰,۰۰۰ تومان / ماه", features: ["حسابداری", "انبار", "بازرگانی"] },
  { name: "حرفه‌ای", price: "۱,۴۹۰,۰۰۰ تومان / ماه", features: ["همه امکانات", "ایجنت‌ها و اتوماسیون‌ها", "درون‌ریزی نامحدود"] },
];

export default function LandingPage() {
  return (
    <div>
      <section className="hero">
        <div className="hero-grid">
          <div className="fade-up">
            <span className="hero-badge">ERP یکپارچه · فارسی · ابری</span>
            <h1>
              ERP یکپارچه برای <span className="mark">کسب‌وکارهای ایرانی</span>
            </h1>
            <p className="lead">
              حسابداری، انبار، بازرگانی، CRM، منابع انسانی و اتوماسیون اداری در یک سامانه؛
              همراه با درون‌ریزی از نرم‌افزارهای رایج و ایجنت‌های هوشمند امن.
            </p>
            <div className="hero-actions">
              <Link href="/login" className="btn">
                شروع کنید
                <IconArrowLeft />
              </Link>
              <Link href="#features" className="btn secondary">مشاهده امکانات</Link>
            </div>
          </div>

          <div className="fade-up"><DashboardPreview /></div>
        </div>
      </section>

      <section id="features" aria-label="امکانات" style={{ paddingTop: 12 }}>
        <div className="features">
          {FEATURES.map(({ Icon, title, text }) => (
            <div className="feature" key={title}>
              <span className="tile tile--soft" aria-hidden="true"><Icon /></span>
              <div>
                <h3>{title}</h3>
                <p>{text}</p>
              </div>
            </div>
          ))}
        </div>
      </section>

      <section className="panel" style={{ marginTop: 28 }}>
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
              <Link href="/billing" className="btn secondary" style={{ alignSelf: "flex-start" }}>انتخاب و پرداخت</Link>
            </div>
          ))}
        </div>
      </section>
    </div>
  );
}
