// DashboardPreview: the decorative product mock in the landing hero.
// Static and presentational — real numbers come from the app once signed in.
import {
  IconBox,
  IconCart,
  IconChart,
  IconLedger,
  IconOrg,
  IconReceipt,
  IconShare,
  IconUsers,
} from "@/components/Icons";

const STATS = [
  { label: "فاکتور فروش", value: "۱۲۸", unit: "میلیارد", delta: "+۱۲٪", up: true, Icon: IconCart },
  { label: "فاکتور خرید", value: "۷۴", unit: "میلیارد", delta: "+۹٪", up: true, Icon: IconReceipt },
  { label: "موجودی کالا", value: "۳٬۸۵۰", unit: "قلم", delta: "+۴٪", up: true, Icon: IconBox },
  { label: "مانده دریافتی", value: "۲۱٫۶", unit: "میلیارد", delta: "−۳٪", up: false, Icon: IconLedger },
];

const BARS = [
  { label: "کالاهای موجود", pct: 78, tone: "" },
  { label: "موجودی کم", pct: 15, tone: "warn" },
  { label: "ناموجود", pct: 7, tone: "bad" },
];

export default function DashboardPreview() {
  return (
    <div className="preview" aria-hidden="true">
      <div className="preview__head">
        <div className="preview__dots"><span /><span /><span /></div>
        <div className="preview__brand">
          {/* eslint-disable-next-line @next/next/no-img-element */}
          <img src="/erpforce-icon.png" alt="" width={22} height={22} />
          ERPForce
        </div>
      </div>

      <div className="preview__body">
        <div className="preview__rail">
          <span className="on"><IconLedger /></span>
          <span><IconChart /></span>
          <span><IconBox /></span>
          <span><IconCart /></span>
          <span><IconUsers /></span>
          <span><IconShare /></span>
          <span><IconOrg /></span>
        </div>

        <div className="preview__main">
          <div className="mini-stats">
            {STATS.map(({ label, value, unit, delta, up, Icon }) => (
              <div className="mini-stat" key={label}>
                <div className="mini-stat__top">
                  <span className="mini-stat__label">{label}</span>
                  <span className="mini-stat__icon"><Icon /></span>
                </div>
                <div className="mini-stat__value">
                  {value} <small>{unit}</small>
                  <span className={`delta delta--${up ? "up" : "down"}`}>{delta}</span>
                </div>
              </div>
            ))}
          </div>

          <div className="preview__cols">
            <div className="chart-card">
              <h4>روند فروش (۳۰ روز اخیر)</h4>
              <svg viewBox="0 0 320 92" preserveAspectRatio="none">
                <defs>
                  <linearGradient id="spark" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="0%" stopColor="rgba(245,158,11,.42)" />
                    <stop offset="100%" stopColor="rgba(245,158,11,0)" />
                  </linearGradient>
                </defs>
                <path
                  d="M0 78 L26 66 L52 72 L78 52 L104 58 L130 40 L156 46 L182 30 L208 38 L234 22 L260 30 L286 14 L320 20 L320 92 L0 92 Z"
                  fill="url(#spark)"
                />
                <path
                  d="M0 78 L26 66 L52 72 L78 52 L104 58 L130 40 L156 46 L182 30 L208 38 L234 22 L260 30 L286 14 L320 20"
                  fill="none"
                  stroke="var(--brand-2)"
                  strokeWidth="2.4"
                  strokeLinecap="round"
                  strokeLinejoin="round"
                />
              </svg>
            </div>

            <div className="bars-card">
              <h4><IconBox /> وضعیت انبار</h4>
              <div className="bars">
                {BARS.map(({ label, pct, tone }) => (
                  <div className={`bar-row ${tone}`} key={label}>
                    <span>{label}</span>
                    <span className="bar-track"><span className="bar-fill" style={{ width: `${pct}%` }} /></span>
                    <span>{pct}٪</span>
                  </div>
                ))}
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
